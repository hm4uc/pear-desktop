package com.hm4uc.pear.app

import android.app.Application
import android.net.ConnectivityManager
import androidx.appcompat.app.AppCompatDelegate
import java.util.Locale
import com.hm4uc.pear.data.lyrics.LrcLyricsParser
import com.hm4uc.pear.domain.lyrics.LyricsParser
import com.hm4uc.pear.data.segments.SponsorBlockSegments
import com.hm4uc.pear.data.source.NewPipeStreamResolver
import com.hm4uc.pear.data.source.YouTubeMusicSource
import com.hm4uc.pear.domain.music.MusicBrowse
import com.hm4uc.pear.domain.music.MusicCatalog
import com.hm4uc.pear.domain.playback.PlaybackController
import com.hm4uc.pear.domain.playback.SkipSegmentProvider
import com.hm4uc.pear.playback.Media3PlaybackController
import com.hm4uc.pear.playback.PlaybackDependencies
import com.hm4uc.pear.playback.PlaybackSource
import com.hm4uc.pear.playback.PlaybackSourceResolver
import com.hm4uc.pear.domain.playback.PlaybackSessionStore
import com.hm4uc.pear.storage.AndroidStorage
import com.hm4uc.pear.domain.library.MusicLibrary
import com.hm4uc.pear.domain.settings.AudioQuality
import com.hm4uc.pear.domain.settings.UserPreferencesStore
import com.hm4uc.pear.domain.lyrics.LyricsProvider
import com.hm4uc.pear.data.lyrics.LrcLibLyricsProvider
import com.hm4uc.pear.playback.Media3Downloads
import com.hm4uc.pear.domain.downloads.MusicDownloads
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class PearApplication : Application(), PlaybackDependencies {
  val lyricsParser: LyricsParser by lazy { LrcLyricsParser() }
  /** The language the UI is showing, limited to the two the app is translated into. */
  val contentLanguage: () -> String = {
    val locale = AppCompatDelegate.getApplicationLocales()[0] ?: Locale.getDefault()
    if (locale.language == "vi") "vi" else "en"
  }
  private val source by lazy { YouTubeMusicSource(language = contentLanguage) }
  val musicCatalog: MusicCatalog get() = source
  val musicBrowse: MusicBrowse get() = source
  val playbackController: PlaybackController by lazy { Media3PlaybackController(this) }
  private val streamResolver by lazy { NewPipeStreamResolver() }
  private val storage by lazy { AndroidStorage(this) }
  override val playbackSessionStore: PlaybackSessionStore get() = storage.playback
  override val musicLibrary: MusicLibrary get() = storage.library
  override val userPreferences: UserPreferencesStore get() = storage.preferences
  override val skipSegments: SkipSegmentProvider by lazy { SponsorBlockSegments() }
  val lyricsProvider: LyricsProvider by lazy { LrcLibLyricsProvider() }
  override val offlineMedia: Media3Downloads by lazy { Media3Downloads(this, playbackSourceResolver, userPreferences) }
  val musicDownloads: MusicDownloads get() = offlineMedia

  override val playbackSourceResolver = object : PlaybackSourceResolver {
    override fun resolve(trackId: String): PlaybackSource {
      val audio = streamResolver.resolveBlocking(trackId, lowBitrate = prefersLowBitrate())
      return PlaybackSource(audio.uri, audio.headers)
    }
    override fun invalidate(trackId: String) = streamResolver.invalidate(trackId)
  }

  /** Runs on Media3's loader thread; DataStore answers from memory after the first read. */
  private fun prefersLowBitrate(): Boolean {
    val quality = runCatching { runBlocking { userPreferences.preferences.first().audioQuality } }.getOrDefault(AudioQuality.AUTO)
    return when (quality) {
      AudioQuality.HIGH -> false
      AudioQuality.DATA_SAVER -> true
      AudioQuality.AUTO -> getSystemService(ConnectivityManager::class.java)?.isActiveNetworkMetered ?: false
    }
  }
}
