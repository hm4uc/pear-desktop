package com.hm4uc.pear.playback

import androidx.media3.common.util.UnstableApi

import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import android.net.Uri
import android.os.Bundle
import com.hm4uc.pear.domain.music.Track
import com.hm4uc.pear.domain.playback.QueueEntry
import com.hm4uc.pear.domain.playback.QueueEntryId

@androidx.annotation.OptIn(UnstableApi::class)
internal fun QueueEntry.toMediaItem(): MediaItem = MediaItem.Builder()
  .setMediaId(id.value)
  .setUri(Uri.Builder().scheme("pear").authority(track.sourceId).appendPath(track.id).build())
  .setCustomCacheKey("${track.sourceId}:${track.id}")
  .setMediaMetadata(
    MediaMetadata.Builder()
      .setTitle(track.title)
      .setArtist(track.artist)
      .setArtworkUri(track.artworkUrl?.let(Uri::parse))
      .setExtras(Bundle().apply {
        putString("trackId", track.id)
        putString("sourceId", track.sourceId)
        track.durationMs?.let { putLong("durationMs", it) }
      })
      .build(),
  )
  .build()

internal fun MediaItem.toQueueEntry(): QueueEntry? {
  val extras = mediaMetadata.extras ?: return null
  val trackId = extras.getString("trackId") ?: return null
  val sourceId = extras.getString("sourceId") ?: return null
  return QueueEntry(QueueEntryId(mediaId), Track(
    id = trackId,
    title = mediaMetadata.title?.toString().orEmpty(),
    artist = mediaMetadata.artist?.toString().orEmpty(),
    artworkUrl = mediaMetadata.artworkUri?.toString(),
    durationMs = if (extras.containsKey("durationMs")) extras.getLong("durationMs") else null,
    sourceId = sourceId,
  ))
}
