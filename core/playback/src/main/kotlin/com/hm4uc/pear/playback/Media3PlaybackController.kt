package com.hm4uc.pear.playback

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.media3.session.SessionCommand
import com.hm4uc.pear.domain.music.SourceFailure
import com.hm4uc.pear.domain.music.Track
import com.hm4uc.pear.domain.playback.PlaybackController
import com.hm4uc.pear.domain.playback.PlaybackSnapshot
import com.hm4uc.pear.domain.playback.PlaybackStatus
import com.hm4uc.pear.domain.playback.QueueEntry
import com.hm4uc.pear.domain.playback.QueueEntryId
import com.hm4uc.pear.domain.playback.RepeatMode
import com.hm4uc.pear.domain.playback.VolumeCurve
import java.io.Closeable
import java.util.UUID
import java.util.concurrent.Executor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Media3 owns the timeline. Pending commands contain no second runtime queue. */
class Media3PlaybackController(context: Context) : PlaybackController, Closeable {
  private val appContext = context.applicationContext
  private val handler = Handler(Looper.getMainLooper())
  private val executor = Executor { handler.post(it) }
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val mutableState = MutableStateFlow(PlaybackSnapshot())
  override val state: StateFlow<PlaybackSnapshot> = mutableState.asStateFlow()
  private var controller: MediaController? = null
  private var connecting = false
  private var closed = false
  private val pendingCommands = ArrayDeque<(MediaController) -> Unit>()
  private var queueSnapshot = emptyList<QueueEntry>()

  private val listener = object : Player.Listener {
    override fun onEvents(player: Player, events: Player.Events) {
      updateState(events.contains(Player.EVENT_TIMELINE_CHANGED) || events.contains(Player.EVENT_MEDIA_METADATA_CHANGED))
    }
  }

  private val progress = object : Runnable {
    override fun run() {
      updateState()
      if (mutableState.subscriptionCount.value > 0) handler.postDelayed(this, 500)
    }
  }

  init {
    scope.launch {
      mutableState.subscriptionCount.collect { count ->
        handler.removeCallbacks(progress)
        if (count > 0) {
          connect()
          handler.post(progress)
        }
      }
    }
  }

  override fun play(track: Track) = playQueue(listOf(track))
  override fun playQueue(tracks: List<Track>, startIndex: Int) = onMain {
    if (closed) return@onMain
    if (tracks.isEmpty()) return@onMain
    val entries = tracks.map(::newEntry)
    val index = startIndex.coerceIn(0, entries.lastIndex)
    val track = entries[index].track
    mutableState.value = mutableState.value.copy(track = track, status = PlaybackStatus.CONNECTING, playWhenReady = true, failure = null)
    command {
      it.setMediaItems(entries.map { entry -> entry.toMediaItem() }, index, 0)
      it.prepare()
      it.play()
    }
  }
  override fun enqueue(track: Track): QueueEntryId {
    val entry = newEntry(track)
    command { it.addMediaItem(entry.toMediaItem()) }
    return entry.id
  }
  override fun playNext(track: Track): QueueEntryId {
    val entry = newEntry(track)
    command {
      val index = if (it.mediaItemCount == 0) 0 else it.currentMediaItemIndex + 1
      it.addMediaItem(index, entry.toMediaItem())
    }
    return entry.id
  }
  override fun appendToQueue(tracks: List<Track>) {
    if (tracks.isEmpty()) return
    val entries = tracks.map(::newEntry)
    command { it.addMediaItems(entries.map { entry -> entry.toMediaItem() }) }
  }
  override fun pause() = command { it.pause() }
  override fun resume() = command {
    if (it.mediaItemCount == 0) return@command
    if (it.playbackState == Player.STATE_ENDED) it.seekToDefaultPosition()
    if (it.playbackState == Player.STATE_IDLE) it.prepare()
    it.play()
  }
  override fun retry() = command {
    if (it.mediaItemCount > 0) {
      it.prepare()
      it.play()
    }
  }
  override fun seekTo(positionMs: Long) = command {
    if (it.isCurrentMediaItemSeekable) it.seekTo(positionMs.coerceIn(0, it.duration.coerceAtLeast(0)))
  }
  override fun selectEntry(id: QueueEntryId) = command { player ->
    val index = player.indexOf(id)
    if (index >= 0) {
      player.seekToDefaultPosition(index)
      if (player.playbackState == Player.STATE_IDLE || player.playerError != null) player.prepare()
      player.play()
    }
  }
  override fun removeEntry(id: QueueEntryId) = command { player ->
    val index = player.indexOf(id)
    if (index >= 0) player.removeMediaItem(index)
  }
  override fun moveEntry(id: QueueEntryId, toIndex: Int) = command { player ->
    val index = player.indexOf(id)
    if (index >= 0) player.moveMediaItem(index, toIndex.coerceIn(0, player.mediaItemCount - 1))
  }
  override fun next() = command { if (it.hasNextMediaItem()) it.seekToNextMediaItem() }
  override fun previous() = command { if (it.mediaItemCount > 0) it.seekToPrevious() }
  override fun setShuffle(enabled: Boolean) = command { it.shuffleModeEnabled = enabled }
  override fun setRepeatMode(mode: RepeatMode) = command { it.repeatMode = when (mode) {
    RepeatMode.OFF -> Player.REPEAT_MODE_OFF
    RepeatMode.ALL -> Player.REPEAT_MODE_ALL
    RepeatMode.ONE -> Player.REPEAT_MODE_ONE
  } }
  override fun setSpeed(speed: Float) {
    require(speed.isFinite() && speed in 0.25f..3f)
    command { it.setPlaybackSpeed(speed) }
  }
  override fun setVolumeLevel(level: Float) {
    val amplitude = VolumeCurve.toAmplitude(level)
    command { it.volume = amplitude }
  }
  override fun setSkipSilence(enabled: Boolean) = command {
    it.sendCustomCommand(SessionCommand(SET_SKIP_SILENCE, Bundle.EMPTY), Bundle().apply { putBoolean("enabled", enabled) })
  }
  override fun setSleepTimer(durationMs: Long?) {
    require(durationMs == null || durationMs in 1..86_400_000)
    command { it.sendCustomCommand(SessionCommand(SET_SLEEP_TIMER, Bundle.EMPTY), Bundle().apply { putLong("durationMs", durationMs ?: 0) }) }
  }

  private fun command(action: (MediaController) -> Unit) = onMain {
    if (closed) return@onMain
    val connected = controller
    if (connected != null) action(connected)
    else {
      pendingCommands.addLast(action)
      connect()
    }
  }

  private fun connect() {
    if (closed || controller != null || connecting) return
    connecting = true
    val future = MediaController.Builder(appContext, SessionToken(appContext, ComponentName(appContext, PlaybackSessionService::class.java)))
      .setListener(object : MediaController.Listener {
        override fun onDisconnected(controller: MediaController) {
          this@Media3PlaybackController.controller = null
          connecting = false
          if (!closed) mutableState.value = mutableState.value.copy(
            status = PlaybackStatus.ERROR, failure = SourceFailure.UNAVAILABLE, playWhenReady = false,
          )
        }
        override fun onExtrasChanged(controller: MediaController, extras: Bundle) {
          updateState(refreshQueue = true)
        }
      })
      .buildAsync()
    future.addListener({
      connecting = false
      try {
        val connected = future.get()
        if (closed) connected.release()
        else {
          controller = connected
          connected.addListener(listener)
          updateState(refreshQueue = true)
          while (pendingCommands.isNotEmpty()) pendingCommands.removeFirst()(connected)
        }
      } catch (_: Exception) {
        pendingCommands.clear()
        mutableState.value = mutableState.value.copy(status = PlaybackStatus.ERROR, failure = SourceFailure.UNAVAILABLE, playWhenReady = false)
      }
    }, executor)
  }

  private fun updateState(refreshQueue: Boolean = false) {
    val player = controller ?: return
    if (refreshQueue) queueSnapshot = (0 until player.mediaItemCount).mapNotNull { player.getMediaItemAt(it).toQueueEntry() }
    val current = player.currentMediaItem?.toQueueEntry()
    val status = when {
      player.playerError != null -> PlaybackStatus.ERROR
      player.playbackState == Player.STATE_BUFFERING -> PlaybackStatus.BUFFERING
      player.playbackState == Player.STATE_ENDED -> PlaybackStatus.ENDED
      player.isPlaying -> PlaybackStatus.PLAYING
      player.playbackState == Player.STATE_READY || current != null -> PlaybackStatus.PAUSED
      else -> PlaybackStatus.IDLE
    }
    mutableState.value = PlaybackSnapshot(
      track = current?.track,
      status = status,
      positionMs = player.currentPosition.coerceAtLeast(0),
      durationMs = player.duration.takeUnless { it == C.TIME_UNSET }?.coerceAtLeast(0) ?: current?.track?.durationMs ?: 0,
      canSeek = player.isCurrentMediaItemSeekable,
      failure = player.playerError?.let {
        if (it.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
          it.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT) SourceFailure.NETWORK else SourceFailure.UNAVAILABLE
      },
      playWhenReady = player.playWhenReady && status != PlaybackStatus.ENDED,
      queue = queueSnapshot,
      currentEntryId = current?.id,
      shuffle = player.shuffleModeEnabled,
      repeatMode = when (player.repeatMode) {
        Player.REPEAT_MODE_ONE -> RepeatMode.ONE
        Player.REPEAT_MODE_ALL -> RepeatMode.ALL
        else -> RepeatMode.OFF
      },
      canGoNext = player.hasNextMediaItem(),
      canGoPrevious = queueSnapshot.isNotEmpty(),
      persistenceError = player.sessionExtras.getBoolean("storageError"),
      speed = player.playbackParameters.speed,
      volumeLevel = VolumeCurve.toLevel(player.volume),
      skipSilence = player.sessionExtras.getBoolean("skipSilence"),
      sleepTimerRemainingMs = player.sessionExtras.getLong("sleepDeadlineElapsedMs").takeIf { it > 0 }?.let { (it - SystemClock.elapsedRealtime()).coerceAtLeast(0) },
    )
  }

  private fun MediaController.indexOf(id: QueueEntryId) = (0 until mediaItemCount).firstOrNull { getMediaItemAt(it).mediaId == id.value } ?: -1
  private fun newEntry(track: Track) = QueueEntry(QueueEntryId(UUID.randomUUID().toString()), track)
  private fun onMain(action: () -> Unit) {
    if (Looper.myLooper() == Looper.getMainLooper()) action() else handler.post(action)
  }
  override fun close() = onMain {
    closed = true
    handler.removeCallbacks(progress)
    scope.cancel()
    pendingCommands.clear()
    controller?.removeListener(listener)
    controller?.release()
    controller = null
  }
}
