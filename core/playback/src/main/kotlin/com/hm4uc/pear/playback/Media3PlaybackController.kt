package com.hm4uc.pear.playback

import android.content.ComponentName
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.hm4uc.pear.domain.music.SourceFailure
import com.hm4uc.pear.domain.music.Track
import com.hm4uc.pear.domain.playback.PlaybackController
import com.hm4uc.pear.domain.playback.PlaybackSnapshot
import com.hm4uc.pear.domain.playback.PlaybackStatus
import java.io.Closeable
import java.util.concurrent.Executor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class Media3PlaybackController(context: Context) : PlaybackController, Closeable {
  private val appContext = context.applicationContext
  private val handler = Handler(Looper.getMainLooper())
  private val executor = Executor { handler.post(it) }
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val mutableState = MutableStateFlow(PlaybackSnapshot())
  override val state: StateFlow<PlaybackSnapshot> = mutableState.asStateFlow()
  private var controller: MediaController? = null
  private var connecting = false
  private var pendingTrack: Track? = null
  private var playRequested = false
  private var closed = false
  private val knownTracks = mutableMapOf<String, Track>()

  private val listener = object : Player.Listener {
    override fun onEvents(player: Player, events: Player.Events) = updateState()

    override fun onPlayerError(error: PlaybackException) {
      mutableState.value = mutableState.value.copy(
        status = PlaybackStatus.ERROR,
        failure = if (error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
          error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT) SourceFailure.NETWORK
        else SourceFailure.UNAVAILABLE,
      )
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
        if (count > 0) handler.post(progress)
      }
    }
  }

  override fun play(track: Track) = onMain {
    if (closed) return@onMain
    knownTracks[track.id] = track
    pendingTrack = track
    playRequested = true
    mutableState.value = PlaybackSnapshot(track, PlaybackStatus.CONNECTING, playWhenReady = true)
    val existing = controller
    if (existing != null) {
      startPending(existing)
    } else if (!connecting) {
      connecting = true
      val future = MediaController.Builder(appContext, SessionToken(appContext, ComponentName(appContext, PlaybackSessionService::class.java)))
        .setListener(object : MediaController.Listener {
          override fun onDisconnected(controller: MediaController) {
            this@Media3PlaybackController.controller = null
            connecting = false
            playRequested = false
            if (!closed) mutableState.value = mutableState.value.copy(
              status = PlaybackStatus.ERROR, failure = SourceFailure.UNAVAILABLE, playWhenReady = false,
            )
          }
        })
        .buildAsync()
      future.addListener({
        connecting = false
        try {
          val connected = future.get()
          if (closed) {
            connected.release()
            return@addListener
          }
          controller = connected
          connected.addListener(listener)
          startPending(connected)
        } catch (_: Exception) {
          mutableState.value = mutableState.value.copy(status = PlaybackStatus.ERROR, failure = SourceFailure.UNAVAILABLE)
        }
      }, executor)
    }
  }

  private fun startPending(player: MediaController) {
    pendingTrack?.let { track ->
      pendingTrack = null
      player.setMediaItem(track.toMediaItem())
      player.prepare()
      player.playWhenReady = playRequested
    }
  }

  override fun pause() = onMain {
    playRequested = false
    controller?.pause()
    mutableState.value = mutableState.value.copy(playWhenReady = false)
  }
  override fun resume() = onMain {
    playRequested = true
    controller?.let {
      if (it.playbackState == Player.STATE_ENDED) it.seekToDefaultPosition()
      it.play()
    }
    mutableState.value = mutableState.value.copy(playWhenReady = true)
  }
  override fun seekTo(positionMs: Long) = onMain {
    controller?.takeIf { it.isCurrentMediaItemSeekable }?.let { it.seekTo(positionMs.coerceIn(0, it.duration.coerceAtLeast(0))) }
  }

  private fun updateState() {
    val player = controller ?: return
    val track = player.currentMediaItem?.mediaId?.let(knownTracks::get) ?: mutableState.value.track
    val status = when {
      player.playerError != null -> PlaybackStatus.ERROR
      player.playbackState == Player.STATE_BUFFERING -> PlaybackStatus.BUFFERING
      player.playbackState == Player.STATE_ENDED -> PlaybackStatus.ENDED
      player.isPlaying -> PlaybackStatus.PLAYING
      player.playbackState == Player.STATE_READY -> PlaybackStatus.PAUSED
      else -> PlaybackStatus.IDLE
    }
    mutableState.value = PlaybackSnapshot(
      track = track,
      status = status,
      positionMs = player.currentPosition.coerceAtLeast(0),
      durationMs = player.duration.takeUnless { it == C.TIME_UNSET }?.coerceAtLeast(0) ?: 0,
      canSeek = player.isCurrentMediaItemSeekable,
      failure = if (status == PlaybackStatus.ERROR) mutableState.value.failure ?: SourceFailure.UNAVAILABLE else null,
      playWhenReady = player.playWhenReady && status != PlaybackStatus.ENDED,
    )
  }

  private fun onMain(action: () -> Unit) {
    if (Looper.myLooper() == Looper.getMainLooper()) action() else handler.post(action)
  }

  override fun close() = onMain {
    closed = true
    handler.removeCallbacks(progress)
    scope.cancel()
    controller?.removeListener(listener)
    controller?.release()
    controller = null
  }
}
