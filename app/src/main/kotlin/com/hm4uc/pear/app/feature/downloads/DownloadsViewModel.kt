package com.hm4uc.pear.app.feature.downloads

import androidx.lifecycle.ViewModel
import com.hm4uc.pear.domain.downloads.MusicDownloads
import com.hm4uc.pear.domain.music.Track
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class DownloadsViewModel(private val repository: MusicDownloads) : ViewModel() {
  val state = repository.state
  private val mutableError = MutableStateFlow(false)
  val actionError = mutableError.asStateFlow()
  private var pendingPermission: Track? = null
  fun deferForNotificationPermission(track: Track) { pendingPermission = track }
  fun completePermissionRequest() { pendingPermission?.let(::add); pendingPermission = null }
  fun dismissError() { mutableError.value = false }
  fun add(track: Track) = perform { repository.add(track) }
  fun pause(id: String) = perform { repository.pause(id) }
  fun resume(id: String) = perform { repository.resume(id) }
  fun remove(id: String) = perform { repository.remove(id) }
  fun refresh() = perform { repository.refresh() }
  private fun perform(action: () -> Unit) {
    mutableError.value = false
    try { action() } catch (_: Exception) { mutableError.value = true }
  }
}
