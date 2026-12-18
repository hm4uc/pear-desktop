package com.hm4uc.pear.domain.playback

import com.hm4uc.pear.domain.music.SourceFailure
import com.hm4uc.pear.domain.music.Track
import kotlinx.coroutines.flow.StateFlow

enum class PlaybackStatus { IDLE, CONNECTING, BUFFERING, PLAYING, PAUSED, ENDED, ERROR }

enum class RepeatMode { OFF, ALL, ONE }

@JvmInline
value class QueueEntryId(val value: String)

data class QueueEntry(val id: QueueEntryId, val track: Track)

data class PlaybackSnapshot(
  val track: Track? = null,
  val status: PlaybackStatus = PlaybackStatus.IDLE,
  val positionMs: Long = 0,
  val durationMs: Long = 0,
  val canSeek: Boolean = false,
  val failure: SourceFailure? = null,
  val playWhenReady: Boolean = false,
  val queue: List<QueueEntry> = emptyList(),
  val currentEntryId: QueueEntryId? = null,
  val shuffle: Boolean = false,
  val repeatMode: RepeatMode = RepeatMode.OFF,
  val canGoNext: Boolean = false,
  val canGoPrevious: Boolean = false,
  val persistenceError: Boolean = false,
  val speed: Float = 1f,
  val volumeLevel: Float = 1f,
  val skipSilence: Boolean = false,
  val sleepTimerRemainingMs: Long? = null,
)

interface PlaybackController {
  val state: StateFlow<PlaybackSnapshot>
  fun play(track: Track)
  fun playQueue(tracks: List<Track>, startIndex: Int = 0)
  fun pause()
  fun resume()
  fun seekTo(positionMs: Long)
  fun enqueue(track: Track): QueueEntryId
  fun playNext(track: Track): QueueEntryId
  fun appendToQueue(tracks: List<Track>)
  fun selectEntry(id: QueueEntryId)
  fun removeEntry(id: QueueEntryId)
  fun moveEntry(id: QueueEntryId, toIndex: Int)
  fun next()
  fun previous()
  fun setShuffle(enabled: Boolean)
  fun setRepeatMode(mode: RepeatMode)
  fun retry()
  fun setSpeed(speed: Float)
  fun setVolumeLevel(level: Float)
  fun setSkipSilence(enabled: Boolean)
  fun setSleepTimer(durationMs: Long?)
}
