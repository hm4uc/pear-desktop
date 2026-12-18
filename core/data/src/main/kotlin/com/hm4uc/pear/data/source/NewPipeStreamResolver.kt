package com.hm4uc.pear.data.source

import java.io.IOException
import java.util.concurrent.TimeUnit
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.stream.StreamInfo

/** Temporary transport data. Never persist this object as a song or log its URL. */
data class ResolvedAudio(
  val uri: String,
  val headers: Map<String, String>,
  val mimeType: String?,
  val bitrateKbps: Int,
  val expiresAtMs: Long,
) {
  override fun toString(): String = "ResolvedAudio(mimeType=$mimeType, bitrateKbps=$bitrateKbps, uri=[redacted])"
}

/**
 * Index of the stream to play: the highest bitrate, or for [lowBitrate] the lowest one that reports a bitrate.
 * Streams with an unknown bitrate (<= 0) are a last resort. Returns -1 when the list is empty.
 */
internal fun selectBitrateIndex(bitratesKbps: List<Int>, lowBitrate: Boolean): Int {
  val known = bitratesKbps.indices.filter { bitratesKbps[it] > 0 }
  if (known.isEmpty()) return if (bitratesKbps.isEmpty()) -1 else 0
  return if (lowBitrate) known.minBy { bitratesKbps[it] } else known.maxBy { bitratesKbps[it] }
}

/** NewPipe is confined to the data adapter; no extractor type crosses into domain/UI. */
class NewPipeStreamResolver internal constructor(
  private val clock: () -> Long,
  private val extract: (videoId: String, lowBitrate: Boolean) -> ResolvedAudio,
) {
  constructor() : this(System::currentTimeMillis, ::extractAudio)

  private val cached = LinkedHashMap<String, ResolvedAudio>()
  private val invalidated = ConcurrentHashMap.newKeySet<String>()

  fun invalidate(videoId: String) { invalidated.add(videoId) }

  suspend fun resolve(videoId: String, lowBitrate: Boolean = false): ResolvedAudio = withContext(Dispatchers.IO) {
    resolveBlocking(videoId, lowBitrate)
  }

  /** [lowBitrate] picks the smallest stream (data saver); otherwise the highest bitrate is used. */
  fun resolveBlocking(videoId: String, lowBitrate: Boolean = false): ResolvedAudio {
    require(VIDEO_ID.matches(videoId)) { "Invalid YouTube track identifier." }
    val key = "$videoId|$lowBitrate"
    synchronized(EXTRACTION_LOCK) {
      if (invalidated.remove(videoId)) cached.keys.removeAll { it.startsWith("$videoId|") }
      cached[key]?.takeIf { it.expiresAtMs > clock() + REFRESH_MARGIN_MS }?.let { return it }
      val audio = extract(videoId, lowBitrate)
      val now = clock()
      if (audio.expiresAtMs <= now) throw IOException("The source returned an expired audio stream.")
      return audio.copy(expiresAtMs = minOf(audio.expiresAtMs, now + DEFAULT_CACHE_MS)).also {
        cached[key] = it
        if (cached.size > 32) cached.remove(cached.keys.first())
      }
    }
  }

  private class ExtractorDownloader : Downloader() {
    private val client = OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(25, TimeUnit.SECONDS)
      .callTimeout(35, TimeUnit.SECONDS)
      .build()

    override fun execute(request: Request): Response {
      val builder = okhttp3.Request.Builder().url(request.url()).header("User-Agent", USER_AGENT)
      request.headers().forEach { (name, values) ->
        builder.removeHeader(name)
        values.forEach { builder.addHeader(name, it) }
      }
      val method = request.httpMethod()
      val body = request.dataToSend()?.toRequestBody()
        ?: if (method == "POST" || method == "PUT" || method == "PATCH") ByteArray(0).toRequestBody() else null
      client.newCall(builder.method(method, body).build()).execute().use { response ->
        return Response(
          response.code, response.message, response.headers.toMultimap(),
          response.body?.string(), response.request.url.toString(),
        )
      }
    }
  }

  private companion object {
    val VIDEO_ID = Regex("[A-Za-z0-9_-]{11}")
    val EXTRACTION_LOCK = Any()
    var initialized = false
    const val REFRESH_MARGIN_MS = 60_000L
    const val DEFAULT_CACHE_MS = 5 * 60_000L
    const val USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/140.0.0.0 Safari/537.36"

    fun extractAudio(videoId: String, lowBitrate: Boolean): ResolvedAudio {
      if (!initialized) {
        NewPipe.init(ExtractorDownloader(), Localization("en", "VN"), ContentCountry("VN"))
        initialized = true
      }
      val info = StreamInfo.getInfo(ServiceList.YouTube, "https://www.youtube.com/watch?v=$videoId")
      val usable = info.audioStreams.filter { it.isUrl && it.content.toHttpUrlOrNull()?.scheme == "https" }
      val stream = usable.getOrNull(selectBitrateIndex(usable.map { it.averageBitrate }, lowBitrate))
        ?: throw IOException("The source did not provide a supported audio stream.")
      val uri = stream.content
      val expirySeconds = uri.toHttpUrlOrNull()?.queryParameter("expire")?.toLongOrNull()
      val expires = expirySeconds?.takeIf { it in 0..Long.MAX_VALUE / 1000 }?.times(1000) ?: Long.MAX_VALUE
      return ResolvedAudio(uri, mapOf("User-Agent" to USER_AGENT), stream.format?.mimeType, stream.averageBitrate, expires)
    }
  }
}
