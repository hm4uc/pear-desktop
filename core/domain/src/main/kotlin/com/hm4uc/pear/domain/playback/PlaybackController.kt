package com.hm4uc.pear.domain.playback

import com.hm4uc.pear.domain.music.SourceFailure
import com.hm4uc.pear.domain.music.Track
import kotlinx.coroutines.flow.StateFlow

enum class PlaybackStatus { IDLE, CONNECTING, BUFFERING, PLAYING, PAUSED, ENDED, ERROR }

data class PlaybackSnapshot(
  val track: Track? = null,
  val status: PlaybackStatus = PlaybackStatus.IDLE,
  val positionMs: Long = 0,
  val durationMs: Long = 0,
  val canSeek: Boolean = false,
  val failure: SourceFailure? = null,
  val playWhenReady: Boolean = false,
)

interface PlaybackController {
  val state: StateFlow<PlaybackSnapshot>
  fun play(track: Track)
  fun pause()
  fun resume()
  fun seekTo(positionMs: Long)
}
