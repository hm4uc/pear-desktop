package com.hm4uc.pear.playback

import androidx.media3.common.util.UnstableApi

import android.app.Notification
import android.app.PendingIntent
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadService
import androidx.media3.exoplayer.scheduler.PlatformScheduler
import androidx.media3.exoplayer.scheduler.Scheduler

@androidx.annotation.OptIn(UnstableApi::class)
class PearDownloadService : DownloadService(1002, 1_000, "music_downloads", R.string.download_channel_name, 0) {
  override fun getDownloadManager(): DownloadManager = (application as PlaybackDependencies).offlineMedia.manager
  override fun getScheduler(): Scheduler = PlatformScheduler(this, 1003)
  override fun getForegroundNotification(downloads: List<Download>, notMetRequirements: Int): Notification {
    val active = downloads.filter { it.state == Download.STATE_DOWNLOADING || it.state == Download.STATE_QUEUED }
    val known = active.isNotEmpty() && active.all { it.contentLength > 0 }
    val percent = if (known) (active.sumOf { it.bytesDownloaded } * 100 / active.sumOf { it.contentLength }).toInt().coerceIn(0, 100) else 0
    val builder = NotificationCompat.Builder(this, "music_downloads")
      .setSmallIcon(android.R.drawable.stat_sys_download).setContentTitle(getString(R.string.download_channel_name))
      .setContentText(getString(R.string.download_progress, active.size)).setOnlyAlertOnce(true).setOngoing(true)
      .setProgress(100, percent, !known)
    packageManager.getLaunchIntentForPackage(packageName)?.let { intent ->
      intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
      builder.setContentIntent(PendingIntent.getActivity(this, 1, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
    }
    return builder.build()
  }
}
