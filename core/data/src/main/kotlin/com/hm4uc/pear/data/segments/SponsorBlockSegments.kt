package com.hm4uc.pear.data.segments

import com.hm4uc.pear.domain.playback.SkipSegment
import com.hm4uc.pear.domain.playback.SkipSegmentProvider
import com.hm4uc.pear.domain.playback.SkipSegments
import java.io.Closeable
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

/**
 * SponsorBlock client, the Android counterpart of pear-desktop src/plugins/sponsorblock at 5ef196ff050c.
 * Uses the hash-prefix endpoint so the service never learns which video is playing.
 */
class SponsorBlockSegments(baseUrl: String = "https://sponsor.ajay.app/") : SkipSegmentProvider, Closeable {
  private val base = baseUrl.toHttpUrl()
  private val client = OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS).readTimeout(10, TimeUnit.SECONDS).callTimeout(15, TimeUnit.SECONDS).build()
  private val mutex = Mutex()
  private val cache = LinkedHashMap<String, List<SkipSegment>>()

  /** Throws IOException on network or server failure so callers can tell "none" from "unknown". */
  override suspend fun segments(trackId: String): List<SkipSegment> {
    if (!VIDEO_ID.matches(trackId)) return emptyList()
    mutex.withLock { cache[trackId] }?.let { return it }
    val url = base.resolve("api/skipSegments/${sha256(trackId).take(4)}")!!.newBuilder()
      .addQueryParameter("categories", CATEGORIES)
      .addQueryParameter("actionTypes", """["skip"]""")
      .build()
    val (code, body) = request(Request.Builder().url(url).header("User-Agent", USER_AGENT).build())
    val segments = when (code) {
      404 -> emptyList()
      in 200..299 -> try {
        parse(body, trackId)
      } catch (error: IllegalArgumentException) {
        throw IOException("SponsorBlock returned an unreadable response.", error)
      }
      else -> throw IOException("SponsorBlock request failed with HTTP $code.")
    }
    mutex.withLock {
      cache[trackId] = segments
      if (cache.size > 32) cache.remove(cache.keys.first())
    }
    return segments
  }

  private fun parse(body: String, trackId: String): List<SkipSegment> {
    val video = Json.parseToJsonElement(body).jsonArray.filterIsInstance<JsonObject>()
      .firstOrNull { (it["videoID"] as? JsonPrimitive)?.content == trackId } ?: return emptyList()
    val segments = (video["segments"] as? JsonArray).orEmpty().filterIsInstance<JsonObject>().mapNotNull { item ->
      val range = item["segment"] as? JsonArray ?: return@mapNotNull null
      val start = (range.getOrNull(0) as? JsonPrimitive)?.doubleOrNull ?: return@mapNotNull null
      val end = (range.getOrNull(1) as? JsonPrimitive)?.doubleOrNull ?: return@mapNotNull null
      if (!start.isFinite() || !end.isFinite() || start < 0) return@mapNotNull null
      SkipSegment((start * 1000).toLong(), (end * 1000).toLong())
    }
    return SkipSegments.merge(segments)
  }

  private suspend fun request(request: Request): Pair<Int, String> = suspendCancellableCoroutine { continuation ->
    val call = client.newCall(request)
    continuation.invokeOnCancellation { call.cancel() }
    call.enqueue(object : Callback {
      override fun onFailure(call: Call, e: IOException) { if (continuation.isActive) continuation.resumeWithException(e) }
      override fun onResponse(call: Call, response: Response) {
        response.use {
          try {
            val reply = response.code to response.body?.string().orEmpty()
            if (continuation.isActive) continuation.resume(reply)
          } catch (error: IOException) { if (continuation.isActive) continuation.resumeWithException(error) }
        }
      }
    })
  }

  override fun close() {
    client.dispatcher.executorService.shutdown()
    client.connectionPool.evictAll()
  }

  private companion object {
    val VIDEO_ID = Regex("[A-Za-z0-9_-]{11}")
    /** The desktop plugin's default category list. */
    const val CATEGORIES = """["sponsor","intro","outro","interaction","selfpromo","music_offtopic"]"""
    const val USER_AGENT = "PearMusic/0.1.0 (https://github.com/hm4uc/pear-desktop)"

    fun sha256(value: String): String =
      MessageDigest.getInstance("SHA-256").digest(value.toByteArray()).joinToString("") { "%02x".format(it) }
  }
}
