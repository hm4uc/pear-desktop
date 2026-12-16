package com.hm4uc.pear.data.source

import com.hm4uc.pear.domain.music.CatalogResult
import com.hm4uc.pear.domain.music.MusicCatalog
import com.hm4uc.pear.domain.music.SearchCursor
import com.hm4uc.pear.domain.music.SearchPage
import com.hm4uc.pear.domain.music.SourceFailure
import com.hm4uc.pear.domain.music.Track
import java.io.IOException
import java.io.Closeable
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response

/** Guest catalog adapter. No account cookies or browser profile are imported. */
class YouTubeMusicSource(
  baseUrl: String = "https://music.youtube.com/",
  private val language: String = "en",
  private val region: String = "VN",
) : MusicCatalog, Closeable {
  private val base = baseUrl.toHttpUrl()
  private val client = OkHttpClient.Builder()
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(20, TimeUnit.SECONDS)
    .callTimeout(30, TimeUnit.SECONDS)
    .build()
  private val json = Json { ignoreUnknownKeys = true }
  private val contextMutex = Mutex()
  private var cachedContext: JsonObject? = null

  override suspend fun search(query: String, cursor: SearchCursor?): CatalogResult {
    val normalized = query.trim()
    if (normalized.isBlank() || (cursor != null &&
        (cursor.query != normalized || cursor.sourceId != SOURCE_ID || cursor.token.isBlank()))) {
      return CatalogResult.Failure(SourceFailure.INVALID_REQUEST)
    }
    return try {
      val context = guestContext()
      val body = buildJsonObject {
        put("context", context)
        if (cursor == null) {
          put("query", normalized)
          put("params", SONG_FILTER)
        } else {
          put("continuation", cursor.token)
        }
      }
      val request = Request.Builder()
        .url(base.resolve("youtubei/v1/search")!!.newBuilder().addQueryParameter("prettyPrint", "false").build())
        .header("User-Agent", USER_AGENT)
        .header("Origin", base.toString().trimEnd('/'))
        .header("X-Youtube-Client-Name", "67")
        .header("X-Youtube-Client-Version", context.obj("client")?.text("clientVersion").orEmpty())
        .post(body.toString().toRequestBody(JSON_MEDIA_TYPE))
        .build()
      val response = requestText(request)
      parseSearch(json.parseToJsonElement(response).jsonObject, normalized)
    } catch (cancelled: CancellationException) {
      throw cancelled
    } catch (failure: SourceRequestException) {
      CatalogResult.Failure(failure.reason)
    } catch (_: SerializationException) {
      CatalogResult.Failure(SourceFailure.INVALID_RESPONSE)
    } catch (_: IllegalArgumentException) {
      CatalogResult.Failure(SourceFailure.INVALID_RESPONSE)
    } catch (_: IOException) {
      CatalogResult.Failure(SourceFailure.NETWORK)
    }
  }

  private suspend fun guestContext(): JsonObject = contextMutex.withLock {
    cachedContext?.let { return@withLock it }
    val html = requestText(Request.Builder().url(base).header("User-Agent", USER_AGENT).build())
    var offset = 0
    while (true) {
      val marker = html.indexOf("ytcfg.set(", offset)
      if (marker == -1) break
      val start = html.indexOf('{', marker + 10)
      if (start == -1) break
      val end = objectEnd(html, start)
      if (end == -1) break
      val config = runCatching { json.parseToJsonElement(html.substring(start, end + 1)).jsonObject }.getOrNull()
      val context = config?.obj("INNERTUBE_CONTEXT")
      val remoteClient = context?.obj("client")
      if (remoteClient?.text("clientVersion")?.isNotBlank() == true) {
        val localized = JsonObject(context + ("client" to buildJsonObject {
          remoteClient.forEach { (key, value) -> put(key, value) }
          put("hl", language)
          put("gl", region)
        }))
        cachedContext = localized
        return@withLock localized
      }
      offset = end + 1
    }
    throw SourceRequestException(SourceFailure.INVALID_RESPONSE)
  }

  private fun parseSearch(root: JsonObject, query: String): CatalogResult {
    root.obj("error")?.let { error ->
      return CatalogResult.Failure(httpFailure(error["code"]?.jsonPrimitive?.intOrNull ?: 500))
    }
    if (root["contents"] == null && root["continuationContents"] == null &&
      root["onResponseReceivedActions"] == null) {
      return CatalogResult.Failure(SourceFailure.INVALID_RESPONSE)
    }
    val items = findObjects(root, "musicResponsiveListItemRenderer")
    val tracks = items.mapNotNull(::parseTrack).distinctBy { it.id }
    val token = findObjects(root, "nextContinuationData").firstOrNull()?.text("continuation")
      ?: findObjects(root, "continuationCommand").firstOrNull()?.text("token")
    return CatalogResult.Success(SearchPage(tracks, token?.let { SearchCursor(query, SOURCE_ID, it) }))
  }

  private fun parseTrack(item: JsonObject): Track? {
    val id = item.obj("playlistItemData")?.text("videoId") ?: return null
    val columns = item.array("flexColumns").mapNotNull {
      (it as? JsonObject)?.obj("musicResponsiveListItemFlexColumnRenderer")?.obj("text")?.array("runs")
    }
    val title = columns.firstOrNull()?.joinToString("") { (it as? JsonObject)?.text("text").orEmpty() }
      ?.takeIf { it.isNotBlank() } ?: return null
    val metadata = columns.getOrNull(1).orEmpty().mapNotNull { it as? JsonObject }
    val artists = metadata.filter {
      it.obj("navigationEndpoint")?.obj("browseEndpoint")?.text("browseId")?.startsWith("UC") == true
    }.mapNotNull { it.text("text") }
    val artist = artists.joinToString(", ").ifBlank {
      metadata.firstOrNull()?.text("text").orEmpty()
    }
    val duration = metadata.mapNotNull { it.text("text") }.lastOrNull { DURATION.matches(it) }
      ?.split(':')?.fold(0L) { seconds, part -> seconds * 60 + part.toLong() }?.times(1000)
    val thumbnails = item.obj("thumbnail")?.obj("musicThumbnailRenderer")?.obj("thumbnail")
      ?.array("thumbnails").orEmpty().mapNotNull { it as? JsonObject }
    val artwork = thumbnails.maxByOrNull { it["width"]?.jsonPrimitive?.intOrNull ?: 0 }?.text("url")
    return Track(id, title, artist, artwork, duration, SOURCE_ID)
  }

  private suspend fun requestText(request: Request): String = suspendCancellableCoroutine { continuation ->
    val call = client.newCall(request)
    continuation.invokeOnCancellation { call.cancel() }
    call.enqueue(object : Callback {
      override fun onFailure(call: Call, e: IOException) {
        if (continuation.isActive) continuation.resumeWithException(e)
      }

      override fun onResponse(call: Call, response: Response) {
        response.use {
          try {
            if (!response.isSuccessful) throw SourceRequestException(httpFailure(response.code))
            val body = response.body?.string() ?: throw SourceRequestException(SourceFailure.INVALID_RESPONSE)
            if (continuation.isActive) continuation.resume(body)
          } catch (error: Exception) {
            if (continuation.isActive) continuation.resumeWithException(error)
          }
        }
      }
    })
  }

  override fun close() {
    client.dispatcher.executorService.shutdown()
    client.connectionPool.evictAll()
  }

  private fun findObjects(element: JsonElement, key: String): List<JsonObject> = when (element) {
    is JsonObject -> listOfNotNull(element[key] as? JsonObject) + element.values.flatMap { findObjects(it, key) }
    is JsonArray -> element.flatMap { findObjects(it, key) }
    else -> emptyList()
  }

  private fun objectEnd(text: String, start: Int): Int {
    var depth = 0
    var quoted = false
    var escaped = false
    for (index in start until text.length) {
      val char = text[index]
      if (quoted) {
        if (escaped) escaped = false
        else if (char == '\\') escaped = true
        else if (char == '"') quoted = false
      } else {
        when (char) {
          '"' -> quoted = true
          '{' -> depth++
          '}' -> if (--depth == 0) return index
        }
      }
    }
    return -1
  }

  private fun JsonObject.obj(key: String): JsonObject? = this[key] as? JsonObject
  private fun JsonObject.array(key: String): List<JsonElement> = (this[key] as? JsonArray).orEmpty()
  private fun JsonObject.text(key: String): String? = (this[key] as? JsonPrimitive)?.content

  private fun httpFailure(code: Int): SourceFailure = when (code) {
    401, 403 -> SourceFailure.AUTHENTICATION_REQUIRED
    429 -> SourceFailure.RATE_LIMITED
    404 -> SourceFailure.UNAVAILABLE
    else -> SourceFailure.NETWORK
  }

  private class SourceRequestException(val reason: SourceFailure) : IOException()

  private companion object {
    const val SOURCE_ID = "youtube-music"
    const val SONG_FILTER = "EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D"
    const val USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/140.0.0.0 Safari/537.36"
    val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    val DURATION = Regex("""\d+(?::[0-5]\d){1,2}""")
  }
}
