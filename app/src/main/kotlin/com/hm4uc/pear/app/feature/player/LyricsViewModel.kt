package com.hm4uc.pear.app.feature.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hm4uc.pear.domain.lyrics.LyricsProvider
import com.hm4uc.pear.domain.lyrics.LyricsResult
import com.hm4uc.pear.domain.music.Track
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LyricsUiState(val track: Track? = null, val loading: Boolean = false, val result: LyricsResult? = null)
class LyricsViewModel(private val provider: LyricsProvider) : ViewModel() {
  private val mutableState = MutableStateFlow(LyricsUiState())
  val state = mutableState.asStateFlow()
  private var job: Job? = null
  private var generation = 0
  fun load(track: Track, retry: Boolean = false) {
    if (!retry && mutableState.value.track == track) return
    job?.cancel()
    val request = ++generation
    mutableState.value = LyricsUiState(track, loading = true)
    job = viewModelScope.launch {
      val result = provider.lyrics(track)
      if (request == generation) mutableState.value = LyricsUiState(track, result = result)
    }
  }
}
