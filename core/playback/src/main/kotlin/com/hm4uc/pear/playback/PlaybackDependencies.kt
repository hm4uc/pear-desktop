package com.hm4uc.pear.playback

/** Adapter contract. HTTP headers and temporary URLs stay outside domain and UI. */
data class PlaybackSource(val uri: String, val headers: Map<String, String> = emptyMap()) {
  override fun toString(): String = "PlaybackSource(uri=[redacted], headers=[redacted])"
}

fun interface PlaybackSourceResolver {
  /** Called by Media3's loader, never by the main/UI thread. */
  fun resolve(trackId: String): PlaybackSource
}

interface PlaybackDependencies {
  val playbackSourceResolver: PlaybackSourceResolver
}
