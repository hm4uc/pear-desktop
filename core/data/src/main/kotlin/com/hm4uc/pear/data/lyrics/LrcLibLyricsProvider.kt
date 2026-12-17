package com.hm4uc.pear.data.lyrics

import com.hm4uc.pear.domain.lyrics.LyricsProvider
import com.hm4uc.pear.domain.lyrics.LyricsResult
import com.hm4uc.pear.domain.lyrics.SongLyrics
import com.hm4uc.pear.domain.music.SourceFailure
import com.hm4uc.pear.domain.music.Track
import java.io.Closeable
import java.io.IOException
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs
import kotlin.random.Random
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

/** Read-only, identified, sequential LRCLIB client; it never publishes lyrics. */
class LrcLibLyricsProvider(
  baseUrl: String = "https://lrclib.net/",
  private val clock: () -> Long = System::currentTimeMillis,
) : LyricsProvider, Closeable {
  private val base = baseUrl.toHttpUrl()
  private val client = OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS).readTimeout(15, TimeUnit.SECONDS).callTimeout(20, TimeUnit.SECONDS).build()
  private val parser = LrcLyricsParser()
  private val mutex = Mutex()
  private val cache = LinkedHashMap<Track, LyricsResult.Found>()
  private var nextRequestMs = 0L
  private var rateLimitedUntilMs = 0L

  override suspend fun lyrics(track: Track): LyricsResult = mutex.withLock {
    cache[track]?.let { return@withLock it }
    if (track.title.isBlank() || track.artist.isBlank()) return@withLock LyricsResult.NotFound
    if (clock() < rateLimitedUntilMs) return@withLock LyricsResult.Failure(SourceFailure.RATE_LIMITED)
    delay((nextRequestMs - clock()).coerceAtLeast(0))
    try {
      val url = base.resolve("api/get")!!.newBuilder().addQueryParameter("track_name", track.title).addQueryParameter("artist_name", track.artist)
      track.durationMs?.div(1000)?.takeIf { it in 1..3600 }?.let { url.addQueryParameter("duration", it.toString()) }
      val request = Request.Builder().url(url.build()).header("User-Agent", "PearMusic/0.1.0 (https://github.com/hm4uc/pear-desktop)").build()
      val response = request(request)
      nextRequestMs = clock() + 250
      when (response.code) {
        404 -> LyricsResult.NotFound
        429 -> {
          val retry = retryDelay(response.retryAfter)
          rateLimitedUntilMs = clock() + retry + Random.nextLong(0, (retry / 4).coerceAtLeast(1))
          LyricsResult.Failure(SourceFailure.RATE_LIMITED)
        }
        in 200..299 -> parse(response.body, track).also { result ->
          if (result is LyricsResult.Found) {
            cache[track] = result
            if (cache.size > 32) cache.remove(cache.keys.first())
          }
        }
        else -> LyricsResult.Failure(SourceFailure.NETWORK)
      }
    } catch (cancelled: CancellationException) {
      throw cancelled
    } catch (_: IOException) {
      LyricsResult.Failure(SourceFailure.NETWORK)
    } catch (_: IllegalArgumentException) {
      LyricsResult.Failure(SourceFailure.INVALID_RESPONSE)
    }
  }

  private fun parse(body: String, track: Track): LyricsResult {
    val value = Json.parseToJsonElement(body).jsonObject
    val duration = (value["duration"] as? JsonPrimitive)?.doubleOrNull?.times(1000)
    val expectedDuration = track.durationMs
    if (duration != null && expectedDuration != null && abs(duration - expectedDuration) > 3_000) return LyricsResult.NotFound
    val instrumental = (value["instrumental"] as? JsonPrimitive)?.booleanOrNull == true
    val plain = value.text("plainLyrics")?.takeIf { it.isNotBlank() }
    val synced = value.text("syncedLyrics")?.let(parser::parse)?.takeIf { it.lines.isNotEmpty() }
    if (plain == null && synced == null && !instrumental) return LyricsResult.NotFound
    return LyricsResult.Found(SongLyrics(synced, plain, instrumental))
  }

  private data class Reply(val code: Int, val body: String, val retryAfter: String?)
  private suspend fun request(request: Request): Reply = suspendCancellableCoroutine { continuation ->
    val call = client.newCall(request)
    continuation.invokeOnCancellation { call.cancel() }
    call.enqueue(object : Callback {
      override fun onFailure(call: Call, e: IOException) { if (continuation.isActive) continuation.resumeWithException(e) }
      override fun onResponse(call: Call, response: Response) {
        response.use {
          try {
            val reply = Reply(response.code, response.body?.string().orEmpty(), response.header("Retry-After"))
            if (continuation.isActive) continuation.resume(reply)
          } catch (error: Exception) { if (continuation.isActive) continuation.resumeWithException(error) }
        }
      }
    })
  }
  private fun retryDelay(value: String?): Long {
    value?.toLongOrNull()?.takeIf { it >= 0 }?.let { return it.coerceAtMost(Int.MAX_VALUE.toLong()) * 1000 }
    return runCatching { (ZonedDateTime.parse(value, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli() - clock()).coerceAtLeast(0) }
      .getOrDefault(60_000)
  }
  private fun JsonObject.text(key: String): String? = (this[key] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content
  override fun close() {
    client.dispatcher.executorService.shutdown()
    client.connectionPool.evictAll()
  }
}
