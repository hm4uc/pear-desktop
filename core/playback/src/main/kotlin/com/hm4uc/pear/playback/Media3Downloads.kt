package com.hm4uc.pear.playback

import androidx.media3.common.util.UnstableApi

import android.content.Context
import android.net.Uri
import android.os.Looper
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import androidx.media3.exoplayer.scheduler.Requirements
import com.hm4uc.pear.domain.downloads.DownloadStatus
import com.hm4uc.pear.domain.downloads.DownloadsSnapshot
import com.hm4uc.pear.domain.downloads.MusicDownload
import com.hm4uc.pear.domain.downloads.MusicDownloads
import com.hm4uc.pear.domain.music.Track
import com.hm4uc.pear.domain.settings.UserPreferencesStore
import java.io.File
import java.io.IOException
import java.util.concurrent.Executor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

/** DownloadIndex stores stable IDs and metadata. Signed URLs are resolved only when opening HTTP. */
@androidx.annotation.OptIn(UnstableApi::class)
class Media3Downloads(context: Context, resolver: PlaybackSourceResolver, preferences: UserPreferencesStore) : MusicDownloads {
  private val app = context.applicationContext
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val database = StandaloneDatabaseProvider(app)
  private val cache = SimpleCache(File(app.filesDir, "downloaded_audio"), NoOpCacheEvictor(), database)
  private val resolving = ResolvingDataSource.Factory(DefaultHttpDataSource.Factory().setConnectTimeoutMs(15_000).setReadTimeoutMs(25_000)) { request ->
    if (request.uri.scheme != "pear" || request.uri.host != "youtube-music") throw IOException("Unsupported music source.")
    val id = request.uri.lastPathSegment ?: throw IOException("Missing track identifier.")
    val source = resolver.resolve(id)
    request.withUri(Uri.parse(source.uri)).withRequestHeaders(request.httpRequestHeaders + source.headers)
  }
  private val network = DataSource.Factory { StableUriDataSource(RefreshingDataSource(resolving.createDataSource(), resolver)) }
  val playbackDataSourceFactory: DataSource.Factory = CacheDataSource.Factory().setCache(cache)
    .setUpstreamDataSourceFactory(network).setCacheWriteDataSinkFactory(null)
    .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
  internal val manager = DownloadManager(app, database, cache, network, Executor { it.run() }).apply {
    maxParallelDownloads = 2
    requirements = Requirements(Requirements.NETWORK_UNMETERED)
    pauseDownloads()
  }
  private val mutableState = MutableStateFlow(DownloadsSnapshot())
  override val state = mutableState.asStateFlow()
  private val updates = Channel<Unit>(Channel.CONFLATED)
  private var preferencesFailed = false

  init {
    check(Looper.myLooper() == Looper.getMainLooper()) { "Create the Media3 download adapter on the application thread." }
    manager.addListener(object : DownloadManager.Listener {
      override fun onInitialized(downloadManager: DownloadManager) = refresh()
      override fun onDownloadChanged(downloadManager: DownloadManager, download: Download, finalException: Exception?) {
        if (finalException != null) download.request.uri.lastPathSegment?.let(resolver::invalidate)
        refresh()
      }
      override fun onDownloadRemoved(downloadManager: DownloadManager, download: Download) = refresh()
      override fun onRequirementsStateChanged(downloadManager: DownloadManager, requirements: Requirements, notMetRequirements: Int) = refresh()
    })
    scope.launch {
      preferences.preferences.catch {
        preferencesFailed = true
        mutableState.value = mutableState.value.copy(storageError = true)
      }.collect { settings ->
        manager.requirements = Requirements(if (settings.downloadsWifiOnly) Requirements.NETWORK_UNMETERED else Requirements.NETWORK)
      }
    }
    scope.launch {
      for (ignored in updates) {
        val running = manager.currentDownloads.associateBy { it.request.id }
        try {
          val items = withContext(Dispatchers.IO) {
            val result = mutableListOf<MusicDownload>()
            manager.downloadIndex.getDownloads().use { cursor ->
              while (cursor.moveToNext()) result += describe(running[cursor.download.request.id] ?: cursor.download)
            }
            result
          }
          mutableState.value = DownloadsSnapshot(items, storageError = preferencesFailed, waitingForNetwork = manager.notMetRequirements != 0)
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { mutableState.value = mutableState.value.copy(storageError = true) }
      }
    }
    scope.launch {
      while (isActive) {
        if (manager.currentDownloads.isNotEmpty()) refresh()
        delay(1_000)
      }
    }
    refresh()
  }

  override fun add(track: Track): String {
    val id = "${track.sourceId}:${track.id}"
    val request = DownloadRequest.Builder(id, Uri.Builder().scheme("pear").authority(track.sourceId).appendPath(track.id).build())
      .setCustomCacheKey(id).setData(encode(track)).build()
    DownloadService.sendAddDownload(app, PearDownloadService::class.java, request, false)
    return id
  }
  override fun pause(id: String) = DownloadService.sendSetStopReason(app, PearDownloadService::class.java, id, 1, false)
  override fun resume(id: String) {
    mutableState.value.items.firstOrNull { it.id == id }?.track?.let(::add)
  }
  override fun remove(id: String) = DownloadService.sendRemoveDownload(app, PearDownloadService::class.java, id, false)
  override fun refresh() { updates.trySend(Unit) }

  private fun describe(download: Download): MusicDownload {
    val bytes = download.bytesDownloaded
    val present = download.state != Download.STATE_COMPLETED || (bytes > 0 && cache.isCached(download.request.customCacheKey ?: download.request.id, 0, bytes))
    val status = when (download.state) {
      Download.STATE_COMPLETED -> if (present) DownloadStatus.COMPLETED else DownloadStatus.FAILED
      Download.STATE_DOWNLOADING -> DownloadStatus.DOWNLOADING
      Download.STATE_STOPPED -> DownloadStatus.PAUSED
      Download.STATE_FAILED -> DownloadStatus.FAILED
      Download.STATE_REMOVING, Download.STATE_RESTARTING -> DownloadStatus.REMOVING
      else -> DownloadStatus.QUEUED
    }
    return MusicDownload(download.request.id, decode(download.request.data), status, bytes, download.contentLength.takeIf { it > 0 })
  }
  private fun encode(track: Track): ByteArray = buildJsonObject {
    put("id", track.id); put("source", track.sourceId); put("title", track.title); put("artist", track.artist)
    track.artworkUrl?.let { put("artwork", it) }
    track.durationMs?.let { put("duration", it) }
  }.toString().toByteArray(Charsets.UTF_8)
  private fun decode(bytes: ByteArray): Track? = runCatching {
    val json = Json.parseToJsonElement(bytes.toString(Charsets.UTF_8)).jsonObject
    Track(json.text("id") ?: return null, json.text("title").orEmpty(), json.text("artist").orEmpty(),
      json.text("artwork"), (json["duration"] as? JsonPrimitive)?.longOrNull, json.text("source") ?: return null)
  }.getOrNull()
  private fun JsonObject.text(key: String) = (this[key] as? JsonPrimitive)?.content
}
