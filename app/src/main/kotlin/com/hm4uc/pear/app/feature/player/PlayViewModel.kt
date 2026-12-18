package com.hm4uc.pear.app.feature.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hm4uc.pear.app.feature.browse.PageState
import com.hm4uc.pear.domain.music.BrowseResult
import com.hm4uc.pear.domain.music.MusicBrowse
import com.hm4uc.pear.domain.music.RadioResult
import com.hm4uc.pear.domain.music.SourceFailure
import com.hm4uc.pear.domain.music.Track
import com.hm4uc.pear.domain.playback.PlaybackController
import com.hm4uc.pear.domain.settings.UserPreferencesStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Starting a single song, the radio that follows it, and what relates to it. */
class PlayViewModel(
  private val controller: PlaybackController,
  private val source: MusicBrowse,
  private val preferences: UserPreferencesStore,
) : ViewModel() {
  private val mutableRadioFailed = MutableStateFlow(false)
  val radioFailed = mutableRadioFailed.asStateFlow()
  private var radioJob: Job? = null

  private val mutableRelated = MutableStateFlow(PageState())
  val related = mutableRelated.asStateFlow()
  private var relatedId: String? = null
  private var relatedJob: Job? = null

  /** Plays one song and, with autoplay on, lines up similar ones behind it. */
  fun play(track: Track) = start(track, requested = false)

  fun startRadio(track: Track) = start(track, requested = true)

  fun dismissRadioFailure() { mutableRadioFailed.value = false }

  private fun start(track: Track, requested: Boolean) {
    radioJob?.cancel()
    mutableRadioFailed.value = false
    controller.play(track)
    radioJob = viewModelScope.launch {
      if (!requested && !autoplayEnabled()) return@launch
      when (val result = source.radio(track)) {
        is RadioResult.Failure -> if (requested) mutableRadioFailed.value = true
        is RadioResult.Success -> {
          // Only extend the queue this call created; a newer choice wins.
          val seeded = withTimeoutOrNull(10_000) {
            controller.state.first { it.queue.singleOrNull()?.track?.id == track.id }
          } != null
          if (seeded) controller.appendToQueue(result.radio.tracks.filter { it.id != track.id })
        }
      }
    }
  }

  private suspend fun autoplayEnabled(): Boolean = try {
    preferences.preferences.first().autoplay
  } catch (cancelled: CancellationException) {
    throw cancelled
  } catch (_: Exception) {
    false
  }

  fun loadRelated(track: Track, force: Boolean = false) {
    if (!force && relatedId == track.id && mutableRelated.value.failure == null) return
    relatedId = track.id
    relatedJob?.cancel()
    mutableRelated.value = PageState(loading = true)
    relatedJob = viewModelScope.launch {
      val result = source.radio(track)
      val target = (result as? RadioResult.Success)?.radio?.related
      mutableRelated.value = if (target == null) {
        PageState(failure = (result as? RadioResult.Failure)?.reason ?: SourceFailure.UNAVAILABLE)
      } else when (val page = source.browse(target)) {
        is BrowseResult.Success -> PageState(page = page.page)
        is BrowseResult.Failure -> PageState(failure = page.reason)
      }
    }
  }
}
