package com.hm4uc.pear.playback

import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import android.net.Uri
import com.hm4uc.pear.domain.music.Track

internal fun Track.toMediaItem(): MediaItem = MediaItem.Builder()
  .setMediaId(id)
  .setUri(Uri.Builder().scheme("pear").authority(sourceId).appendPath(id).build())
  .setMediaMetadata(
    MediaMetadata.Builder()
      .setTitle(title)
      .setArtist(artist)
      .setArtworkUri(artworkUrl?.let(Uri::parse))
      .build(),
  )
  .build()
