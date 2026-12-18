package com.hm4uc.pear.data.source

import com.hm4uc.pear.domain.music.BrowsePage
import com.hm4uc.pear.domain.music.BrowseResult
import com.hm4uc.pear.domain.music.BrowseShelf
import com.hm4uc.pear.domain.music.BrowseTarget
import com.hm4uc.pear.domain.music.CatalogResult
import com.hm4uc.pear.domain.music.CollectionKind
import com.hm4uc.pear.domain.music.MusicBrowse
import com.hm4uc.pear.domain.music.MusicCatalog
import com.hm4uc.pear.domain.music.RadioResult
import com.hm4uc.pear.domain.music.SearchCursor
import com.hm4uc.pear.domain.music.SearchKind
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
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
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
  private val language: () -> String = { "en" },
  private val region: String = "VN",
) : MusicCatalog, MusicBrowse, Closeable {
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
    return guarded({ CatalogResult.Failure(it) }) {
      val root = post("search") {
        if (cursor == null) {
          put("query", normalized)
          put("params", SONG_FILTER)
        } else {
          put("continuation", cursor.token)
        }
      }
      parseSearch(root, normalized)
    }
  }

  override suspend fun browse(target: BrowseTarget): BrowseResult = guarded({ BrowseResult.Failure(it) }) {
    val root = post("browse") {
      when (target) {
        BrowseTarget.Home -> put("browseId", "FEmusic_home")
        BrowseTarget.Explore -> put("browseId", "FEmusic_explore")
        is BrowseTarget.NextSongs -> put("continuation", target.token)
        is BrowseTarget.Page -> {
          put("browseId", target.id)
          target.params?.let { put("params", it) }
        }
      }
    }
    failureOf(root)?.let { return@guarded BrowseResult.Failure(it) }
    if (target is BrowseTarget.NextSongs) {
      val shelf = BrowseParser.nextSongs(root) ?: return@guarded BrowseResult.Failure(SourceFailure.INVALID_RESPONSE)
      return@guarded BrowseResult.Success(BrowsePage(shelves = listOf(shelf)))
    }
    if (root["contents"] == null && root["header"] == null) return@guarded BrowseResult.Failure(SourceFailure.INVALID_RESPONSE)
    val id = (target as? BrowseTarget.Page)?.id.orEmpty()
    val kind = when {
      id.startsWith("MPRE") -> CollectionKind.ALBUM
      id.startsWith("VL") -> CollectionKind.PLAYLIST
      else -> null
    }
    BrowseResult.Success(BrowseParser.page(root).copy(kind = kind))
  }

  override suspend fun find(query: String, kind: SearchKind): BrowseResult {
    val normalized = query.trim()
    if (normalized.isBlank()) return BrowseResult.Failure(SourceFailure.INVALID_REQUEST)
    return guarded({ BrowseResult.Failure(it) }) {
      val root = post("search") {
        put("query", normalized)
        put("params", when (kind) {
          SearchKind.ALBUMS -> ALBUM_FILTER
          SearchKind.ARTISTS -> ARTIST_FILTER
          SearchKind.PLAYLISTS -> PLAYLIST_FILTER
        })
      }
      failureOf(root)?.let { return@guarded BrowseResult.Failure(it) }
      if (root["contents"] == null) return@guarded BrowseResult.Failure(SourceFailure.INVALID_RESPONSE)
      val items = BrowseParser.page(root).shelves.flatMap { it.items }.distinct()
      BrowseResult.Success(BrowsePage(shelves = if (items.isEmpty()) emptyList() else listOf(BrowseShelf("", items, isList = true))))
    }
  }

  override suspend fun suggestions(query: String): List<String> {
    if (query.isBlank()) return emptyList()
    return guarded({ emptyList() }) {
      BrowseParser.suggestions(post("music/get_search_suggestions") { put("input", query.trim()) })
    }
  }

  override suspend fun radio(track: Track): RadioResult {
    if (track.sourceId != SOURCE_ID || track.id.isBlank()) return RadioResult.Failure(SourceFailure.UNSUPPORTED)
    return guarded({ RadioResult.Failure(it) }) {
      val root = post("next") {
        put("videoId", track.id)
        put("playlistId", "RDAMVM" + track.id)
        put("isAudioOnly", true)
      }
      failureOf(root)?.let { return@guarded RadioResult.Failure(it) }
      val radio = BrowseParser.radio(root)
      if (radio.tracks.isEmpty()) RadioResult.Failure(SourceFailure.UNAVAILABLE) else RadioResult.Success(radio)
    }
  }

  private suspend fun post(endpoint: String, fields: JsonObjectBuilder.() -> Unit): JsonObject {
    val context = localized(guestContext())
    val body = buildJsonObject {
      put("context", context)
      fields()
    }
    val request = Request.Builder()
      .url(base.resolve("youtubei/v1/$endpoint")!!.newBuilder().addQueryParameter("prettyPrint", "false").build())
      .header("User-Agent", USER_AGENT)
      .header("Origin", base.toString().trimEnd('/'))
      .header("X-Youtube-Client-Name", "67")
      .header("X-Youtube-Client-Version", context.obj("client")?.text("clientVersion").orEmpty())
      .post(body.toString().toRequestBody(JSON_MEDIA_TYPE))
      .build()
    return json.parseToJsonElement(requestText(request)).jsonObject
  }

  private suspend fun <T> guarded(failure: (SourceFailure) -> T, block: suspend () -> T): T = try {
    block()
  } catch (cancelled: CancellationException) {
    throw cancelled
  } catch (error: SourceRequestException) {
    failure(error.reason)
  } catch (_: SerializationException) {
    failure(SourceFailure.INVALID_RESPONSE)
  } catch (_: IllegalArgumentException) {
    failure(SourceFailure.INVALID_RESPONSE)
  } catch (_: IOException) {
    failure(SourceFailure.NETWORK)
  }

  private fun failureOf(root: JsonObject): SourceFailure? =
    root.obj("error")?.let { httpFailure(it["code"]?.jsonPrimitive?.intOrNull ?: 500) }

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
        cachedContext = context
        return@withLock context
      }
      offset = end + 1
    }
    throw SourceRequestException(SourceFailure.INVALID_RESPONSE)
  }

  /** Headings and labels follow the language the app is showing now. */
  private fun localized(context: JsonObject) = JsonObject(context + ("client" to buildJsonObject {
    context.obj("client")?.forEach { (key, value) -> put(key, value) }
    put("hl", language())
    put("gl", region)
  }))

  private fun parseSearch(root: JsonObject, query: String): CatalogResult {
    failureOf(root)?.let { return CatalogResult.Failure(it) }
    if (root["contents"] == null && root["continuationContents"] == null &&
      root["onResponseReceivedActions"] == null) {
      return CatalogResult.Failure(SourceFailure.INVALID_RESPONSE)
    }
    val tracks = findObjects(root, "musicResponsiveListItemRenderer").mapNotNull { BrowseParser.song(it) }.distinctBy { it.id }
    val token = findObjects(root, "nextContinuationData").firstOrNull()?.text("continuation")
      ?: findObjects(root, "continuationCommand").firstOrNull()?.text("token")
    return CatalogResult.Success(SearchPage(tracks, token?.let { SearchCursor(query, SOURCE_ID, it) }))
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
    const val ALBUM_FILTER = "EgWKAQIYAWoKEAkQChAFEAMQBA%3D%3D"
    const val ARTIST_FILTER = "EgWKAQIgAWoKEAkQChAFEAMQBA%3D%3D"
    const val PLAYLIST_FILTER = "EgeKAQQoAEABagoQAxAEEAoQCRAF"
    val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
  }
}
