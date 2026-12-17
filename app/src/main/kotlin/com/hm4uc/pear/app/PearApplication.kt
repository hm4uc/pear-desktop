package com.hm4uc.pear.app

import android.app.Application
import com.hm4uc.pear.data.lyrics.LrcLyricsParser
import com.hm4uc.pear.domain.lyrics.LyricsParser
import com.hm4uc.pear.data.source.NewPipeStreamResolver
import com.hm4uc.pear.data.source.YouTubeMusicSource
import com.hm4uc.pear.domain.music.MusicCatalog
import com.hm4uc.pear.domain.playback.PlaybackController
import com.hm4uc.pear.playback.Media3PlaybackController
import com.hm4uc.pear.playback.PlaybackDependencies
import com.hm4uc.pear.playback.PlaybackSource
import com.hm4uc.pear.playback.PlaybackSourceResolver
import com.hm4uc.pear.domain.playback.PlaybackSessionStore
import com.hm4uc.pear.storage.AndroidStorage
import com.hm4uc.pear.domain.library.MusicLibrary
import com.hm4uc.pear.domain.settings.UserPreferencesStore
import com.hm4uc.pear.domain.lyrics.LyricsProvider
import com.hm4uc.pear.data.lyrics.LrcLibLyricsProvider
import com.hm4uc.pear.playback.Media3Downloads
import com.hm4uc.pear.domain.downloads.MusicDownloads

class PearApplication : Application(), PlaybackDependencies {
  val lyricsParser: LyricsParser by lazy { LrcLyricsParser() }
  val musicCatalog: MusicCatalog by lazy { YouTubeMusicSource() }
  val playbackController: PlaybackController by lazy { Media3PlaybackController(this) }
  private val streamResolver by lazy { NewPipeStreamResolver() }
  private val storage by lazy { AndroidStorage(this) }
  override val playbackSessionStore: PlaybackSessionStore get() = storage.playback
  override val musicLibrary: MusicLibrary get() = storage.library
  val userPreferences: UserPreferencesStore get() = storage.preferences
  val lyricsProvider: LyricsProvider by lazy { LrcLibLyricsProvider() }
  override val offlineMedia: Media3Downloads by lazy { Media3Downloads(this, playbackSourceResolver, userPreferences) }
  val musicDownloads: MusicDownloads get() = offlineMedia

  override val playbackSourceResolver = object : PlaybackSourceResolver {
    override fun resolve(trackId: String): PlaybackSource {
      val audio = streamResolver.resolveBlocking(trackId)
      return PlaybackSource(audio.uri, audio.headers)
    }
    override fun invalidate(trackId: String) = streamResolver.invalidate(trackId)
  }
}
