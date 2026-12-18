package com.hm4uc.pear.playback

import com.hm4uc.pear.domain.playback.PlaybackSessionStore
import com.hm4uc.pear.domain.library.MusicLibrary
import com.hm4uc.pear.domain.playback.SkipSegmentProvider
import com.hm4uc.pear.domain.settings.UserPreferencesStore

/** Adapter contract. HTTP headers and temporary URLs stay outside domain and UI. */
data class PlaybackSource(val uri: String, val headers: Map<String, String> = emptyMap()) {
  override fun toString(): String = "PlaybackSource(uri=[redacted], headers=[redacted])"
}

fun interface PlaybackSourceResolver {
  /** Called by Media3's loader, never by the main/UI thread. */
  fun resolve(trackId: String): PlaybackSource
  fun invalidate(trackId: String) {}
}

interface PlaybackDependencies {
  val playbackSourceResolver: PlaybackSourceResolver
  val playbackSessionStore: PlaybackSessionStore
  val musicLibrary: MusicLibrary
  val offlineMedia: Media3Downloads
  val userPreferences: UserPreferencesStore
  val skipSegments: SkipSegmentProvider
}
