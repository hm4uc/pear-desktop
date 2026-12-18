package com.hm4uc.pear.playback

import androidx.media3.common.util.UnstableApi
import android.content.Context
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import com.hm4uc.pear.domain.playback.SkipSegments
import kotlinx.coroutines.flow.catch

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import android.os.Bundle
import android.os.SystemClock
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.google.common.util.concurrent.SettableFuture
import com.hm4uc.pear.domain.playback.RepeatMode
import com.hm4uc.pear.domain.playback.SavedPlaybackSession
import com.hm4uc.pear.domain.playback.VolumeCurve
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.receiveAsFlow

@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(FlowPreview::class)
class PlaybackSessionService : MediaSessionService() {
  private var session: MediaSession? = null
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val writes = Channel<SavedPlaybackSession>(Channel.CONFLATED)
  private val ready = SettableFuture.create<Unit>()
  private var restored = false
  private var saveJob: Job? = null
  private var restoreJob: Job? = null
  private var checkpointJob: Job? = null
  private var lastRecordedEntry: String? = null
  private var playbackStorageFailed = false
  private var historyStorageFailed = false
  private var sleepJob: Job? = null
  private val effects = AudioEffectsProcessor()
  private var preferencesJob: Job? = null
  private var skipNonMusic = false
  private var segmentsJob: Job? = null

  override fun onCreate() {
    super.onCreate()
    val dependencies = application as PlaybackDependencies
    val renderers = object : DefaultRenderersFactory(this) {
      override fun buildAudioSink(context: Context, enableFloatOutput: Boolean, enableAudioOutputPlaybackParams: Boolean): AudioSink =
        DefaultAudioSink.Builder(context)
          .setEnableFloatOutput(enableFloatOutput)
          .setEnableAudioOutputPlaybackParameters(enableAudioOutputPlaybackParams)
          .setAudioProcessors(arrayOf(effects))
          .build()
    }
    val player = ExoPlayer.Builder(this, renderers)
      .setMediaSourceFactory(DefaultMediaSourceFactory(dependencies.offlineMedia.playbackDataSourceFactory))
      .setAudioAttributes(
        AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
        true,
      )
      .setHandleAudioBecomingNoisy(true)
      .setWakeMode(C.WAKE_MODE_LOCAL)
      .build()
    val sessionBuilder = MediaSession.Builder(this, player)
      .setCallback(object : MediaSession.Callback {
        override fun onCustomCommand(
          mediaSession: MediaSession, controller: MediaSession.ControllerInfo, customCommand: SessionCommand, args: Bundle,
        ): ListenableFuture<SessionResult> {
          when (customCommand.customAction) {
            SET_SKIP_SILENCE -> {
              player.skipSilenceEnabled = args.getBoolean("enabled")
              mediaSession.setSessionExtras(Bundle(mediaSession.sessionExtras).apply { putBoolean("skipSilence", player.skipSilenceEnabled) })
              checkpoint(player)
            }
            SET_SLEEP_TIMER -> {
              val duration = args.getLong("durationMs")
              if (duration !in 0..86_400_000) return Futures.immediateFuture(SessionResult(SessionError.ERROR_BAD_VALUE))
              sleepJob?.cancel()
              mediaSession.setSessionExtras(Bundle(mediaSession.sessionExtras).apply {
                putLong("sleepDeadlineElapsedMs", if (duration == 0L) 0 else SystemClock.elapsedRealtime() + duration)
              })
              if (duration > 0) sleepJob = scope.launch {
                delay(duration)
                player.pause()
                mediaSession.setSessionExtras(Bundle(mediaSession.sessionExtras).apply { putLong("sleepDeadlineElapsedMs", 0) })
              }
            }
            else -> return super.onCustomCommand(mediaSession, controller, customCommand, args)
          }
          return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }
        override fun onAddMediaItems(
          mediaSession: MediaSession,
          controller: MediaSession.ControllerInfo,
          mediaItems: List<MediaItem>,
        ): ListenableFuture<List<MediaItem>> = Futures.transform(ready, { mediaItems }, MoreExecutors.directExecutor())

        override fun onPlaybackResumption(
          mediaSession: MediaSession,
          controller: MediaSession.ControllerInfo,
          isForPlayback: Boolean,
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> = Futures.transform(ready, {
          val current = mediaSession.player
          MediaSession.MediaItemsWithStartPosition(
            (0 until current.mediaItemCount).map(current::getMediaItemAt),
            current.currentMediaItemIndex.coerceAtLeast(0), current.currentPosition.coerceAtLeast(0),
          )
        }, MoreExecutors.directExecutor())

        override fun onConnectAsync(
          session: MediaSession,
          controller: MediaSession.ControllerInfo,
        ): ListenableFuture<MediaSession.ConnectionResult> {
          if (controller.packageName != packageName && !controller.isTrusted) {
            return Futures.immediateFuture(MediaSession.ConnectionResult.reject())
          }
          return Futures.transform(ready, {
            MediaSession.ConnectionResult.AcceptedResultBuilder(session, controller)
              .setAvailablePlayerCommands(MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS)
              .setAvailableSessionCommands(MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                .add(SessionCommand(SET_SLEEP_TIMER, Bundle.EMPTY)).add(SessionCommand(SET_SKIP_SILENCE, Bundle.EMPTY)).build())
              .build()
          }, MoreExecutors.directExecutor())
        }
      })
    packageManager.getLaunchIntentForPackage(packageName)?.let { launchIntent ->
      launchIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
      sessionBuilder.setSessionActivity(PendingIntent.getActivity(
        this, 0, launchIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      ))
    }
    session = sessionBuilder.build()
    player.addListener(object : Player.Listener {
      override fun onEvents(player: Player, events: Player.Events) {
        if (restored) {
          checkpoint(player)
          val entry = player.currentMediaItem?.toQueueEntry()
          if (player.isPlaying && entry != null && entry.id.value != lastRecordedEntry) {
            lastRecordedEntry = entry.id.value
            scope.launch {
              try {
                dependencies.musicLibrary.recordPlayed(entry.track)
                historyStorageFailed = false
              } catch (cancelled: CancellationException) {
                throw cancelled
              } catch (_: Exception) {
                historyStorageFailed = true
              }
              updateStorageError()
            }
          }
        }
      }
      override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT) lastRecordedEntry = null
        watchSkipSegments(player)
      }
      override fun onPlayerError(error: PlaybackException) {
        player.currentMediaItem?.toQueueEntry()?.track?.id?.let(dependencies.playbackSourceResolver::invalidate)
      }
    })
    saveJob = scope.launch {
      writes.receiveAsFlow().debounce(400).collect { snapshot ->
        try {
          withContext(Dispatchers.IO) { dependencies.playbackSessionStore.save(snapshot) }
          storageError(false)
        } catch (cancelled: CancellationException) {
          throw cancelled
        } catch (_: Exception) {
          storageError(true)
        }
      }
    }
    restoreJob = scope.launch {
      try {
        val saved = withContext(Dispatchers.IO) { dependencies.playbackSessionStore.load().validated() }
        if (saved.entries.isNotEmpty()) {
          val index = saved.entries.indexOfFirst { it.id == saved.currentEntryId }.coerceAtLeast(0)
          player.setMediaItems(saved.entries.map { it.toMediaItem() }, index, saved.positionMs)
        }
        player.shuffleModeEnabled = saved.shuffle
        player.repeatMode = when (saved.repeatMode) {
          RepeatMode.OFF -> Player.REPEAT_MODE_OFF
          RepeatMode.ALL -> Player.REPEAT_MODE_ALL
          RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        }
        player.playWhenReady = false
        player.setPlaybackSpeed(saved.speed)
        player.volume = VolumeCurve.toAmplitude(saved.volumeLevel)
        player.skipSilenceEnabled = saved.skipSilence
      } catch (cancelled: CancellationException) {
        throw cancelled
      } catch (_: Exception) {
        storageError(true)
      }
      restored = true
      session?.let { active ->
        active.setSessionExtras(Bundle(active.sessionExtras).apply {
          putBoolean("skipSilence", player.skipSilenceEnabled)
        })
      }
      ready.set(Unit)
    }
    checkpointJob = scope.launch {
      while (isActive) {
        delay(5_000)
        if (player.isPlaying) checkpoint(player)
      }
    }
    // App-wide effect settings, like the desktop plugins' config; unreadable settings leave every effect off.
    preferencesJob = scope.launch {
      dependencies.userPreferences.preferences.catch { }.collect { preferences ->
        effects.bassBoost = preferences.bassBoost
        effects.compressor = preferences.audioCompressor
        if (skipNonMusic != preferences.skipNonMusicSegments) {
          skipNonMusic = preferences.skipNonMusicSegments
          watchSkipSegments(player)
        }
      }
    }
  }

  /**
   * Jumps over community-marked non-music parts of the current track, like the desktop sponsorblock plugin's
   * timeupdate check. Lookup failures (offline, server errors) mean nothing is skipped.
   */
  private fun watchSkipSegments(player: Player) {
    segmentsJob?.cancel()
    val trackId = player.currentMediaItem?.toQueueEntry()?.track?.id
    if (!skipNonMusic || trackId == null) return
    val provider = (application as PlaybackDependencies).skipSegments
    segmentsJob = scope.launch {
      val segments = try {
        provider.segments(trackId)
      } catch (cancelled: CancellationException) {
        throw cancelled
      } catch (_: Exception) {
        emptyList()
      }
      while (isActive && segments.isNotEmpty()) {
        if (player.isPlaying) SkipSegments.skipTarget(segments, player.currentPosition)?.let { target ->
          val duration = player.duration
          player.seekTo(if (duration == C.TIME_UNSET) target else minOf(target, duration))
        }
        delay(250)
      }
    }
  }

  private fun checkpoint(player: Player) {
    if (!restored) return
    writes.trySend(SavedPlaybackSession(
      entries = (0 until player.mediaItemCount).mapNotNull { player.getMediaItemAt(it).toQueueEntry() },
      currentEntryId = player.currentMediaItem?.toQueueEntry()?.id,
      positionMs = player.currentPosition.coerceAtLeast(0),
      shuffle = player.shuffleModeEnabled,
      repeatMode = when (player.repeatMode) {
        Player.REPEAT_MODE_ONE -> RepeatMode.ONE
        Player.REPEAT_MODE_ALL -> RepeatMode.ALL
        else -> RepeatMode.OFF
      },
      speed = player.playbackParameters.speed,
      volumeLevel = VolumeCurve.toLevel(player.volume),
      skipSilence = (player as ExoPlayer).skipSilenceEnabled,
    ))
  }

  private fun storageError(failed: Boolean) {
    playbackStorageFailed = failed
    updateStorageError()
  }

  private fun updateStorageError() {
    val failed = playbackStorageFailed || historyStorageFailed
    val current = session ?: return
    if (current.sessionExtras.getBoolean("storageError") != failed) {
      current.setSessionExtras(Bundle(current.sessionExtras).apply { putBoolean("storageError", failed) })
    }
  }

  override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

  override fun onDestroy() {
    checkpointJob?.cancel()
    sleepJob?.cancel()
    preferencesJob?.cancel()
    segmentsJob?.cancel()
    restoreJob?.cancel()
    ready.cancel(false)
    session?.player?.let(::checkpoint)
    writes.close()
    saveJob?.invokeOnCompletion { scope.cancel() }
    session?.run {
      player.release()
      release()
    }
    session = null
    super.onDestroy()
  }
}
