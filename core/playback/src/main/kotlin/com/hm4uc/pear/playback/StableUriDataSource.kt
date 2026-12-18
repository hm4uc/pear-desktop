package com.hm4uc.pear.playback

import androidx.media3.common.util.UnstableApi

import android.net.Uri
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec

/** Cache metadata must retain the stable request URI, never the resolved signed HTTP URL. */
@androidx.annotation.OptIn(UnstableApi::class)
internal class StableUriDataSource(private val upstream: DataSource) : DataSource by upstream {
  private var requestedUri: Uri? = null
  override fun open(dataSpec: DataSpec): Long {
    requestedUri = dataSpec.uri
    return upstream.open(dataSpec)
  }
  override fun getUri(): Uri? = requestedUri
  override fun close() {
    try { upstream.close() } finally { requestedUri = null }
  }
}
