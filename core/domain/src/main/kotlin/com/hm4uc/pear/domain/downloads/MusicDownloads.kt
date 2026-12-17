package com.hm4uc.pear.domain.downloads

import com.hm4uc.pear.domain.music.Track
import kotlinx.coroutines.flow.StateFlow

enum class DownloadStatus { QUEUED, DOWNLOADING, PAUSED, COMPLETED, FAILED, REMOVING }
data class MusicDownload(val id: String, val track: Track?, val status: DownloadStatus, val bytesDownloaded: Long, val totalBytes: Long?)
data class DownloadsSnapshot(val items: List<MusicDownload> = emptyList(), val storageError: Boolean = false, val waitingForNetwork: Boolean = false)
interface MusicDownloads {
  val state: StateFlow<DownloadsSnapshot>
  fun add(track: Track): String
  fun pause(id: String)
  fun resume(id: String)
  fun remove(id: String)
  fun refresh()
}
