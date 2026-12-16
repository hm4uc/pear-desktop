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

class PearApplication : Application(), PlaybackDependencies {
  val lyricsParser: LyricsParser by lazy { LrcLyricsParser() }
  val musicCatalog: MusicCatalog by lazy { YouTubeMusicSource() }
  val playbackController: PlaybackController by lazy { Media3PlaybackController(this) }
  private val streamResolver by lazy { NewPipeStreamResolver() }

  override val playbackSourceResolver = PlaybackSourceResolver { trackId ->
    val audio = streamResolver.resolveBlocking(trackId)
    PlaybackSource(audio.uri, audio.headers)
  }
}
