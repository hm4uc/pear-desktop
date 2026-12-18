package com.hm4uc.pear.playback

import androidx.media3.common.util.UnstableApi

import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import java.io.IOException

/** A rejected temporary URL gets one fresh resolution; further failure goes to Media3/UI. */
@androidx.annotation.OptIn(UnstableApi::class)
internal class RefreshingDataSource(private val upstream: DataSource, private val resolver: PlaybackSourceResolver) : DataSource by upstream {
  override fun open(dataSpec: DataSpec): Long {
    try {
      return upstream.open(dataSpec)
    } catch (failure: HttpDataSource.InvalidResponseCodeException) {
      val id = dataSpec.uri.lastPathSegment
      if (dataSpec.uri.scheme != "pear" || id == null || failure.responseCode !in listOf(403, 410)) throw failure
      try { upstream.close() } catch (_: IOException) { /* Release a failed HTTP connection before retrying. */ }
      resolver.invalidate(id)
      return upstream.open(dataSpec)
    }
  }
}
