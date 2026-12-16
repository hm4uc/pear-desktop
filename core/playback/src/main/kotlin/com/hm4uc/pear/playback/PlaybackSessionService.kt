package com.hm4uc.pear.playback

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import java.io.IOException
import android.net.Uri

class PlaybackSessionService : MediaSessionService() {
  private var session: MediaSession? = null

  override fun onCreate() {
    super.onCreate()
    val dependencies = application as PlaybackDependencies
    val sourceFactory = ResolvingDataSource.Factory(DefaultHttpDataSource.Factory()) { request ->
      if (request.uri.scheme != "pear" || request.uri.host != "youtube-music") {
        throw IOException("Unsupported music source.")
      }
      val trackId = request.uri.lastPathSegment ?: throw IOException("Missing track identifier.")
      val source = dependencies.playbackSourceResolver.resolve(trackId)
      request.withUri(Uri.parse(source.uri)).withRequestHeaders(request.httpRequestHeaders + source.headers)
    }
    val player = ExoPlayer.Builder(this)
      .setMediaSourceFactory(DefaultMediaSourceFactory(sourceFactory))
      .setAudioAttributes(
        AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
        true,
      )
      .setHandleAudioBecomingNoisy(true)
      .build()
    val sessionBuilder = MediaSession.Builder(this, player)
      .setCallback(object : MediaSession.Callback {
        override fun onConnect(
          session: MediaSession,
          controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
          return if (controller.packageName == packageName || controller.isTrusted) {
            super.onConnect(session, controller)
          } else {
            MediaSession.ConnectionResult.reject()
          }
        }
      })
    packageManager.getLaunchIntentForPackage(packageName)?.let { launchIntent ->
      launchIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
      sessionBuilder.setSessionActivity(PendingIntent.getActivity(
        this, 0, launchIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      ))
    }
    session = sessionBuilder.build()
  }

  override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

  override fun onDestroy() {
    session?.run {
      player.release()
      release()
    }
    session = null
    super.onDestroy()
  }
}
