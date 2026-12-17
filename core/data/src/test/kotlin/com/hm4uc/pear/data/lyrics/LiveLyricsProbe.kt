package com.hm4uc.pear.data.lyrics

import com.hm4uc.pear.domain.lyrics.LyricsResult
import com.hm4uc.pear.domain.music.Track
import kotlinx.coroutines.runBlocking

object LiveLyricsProbe {
  @JvmStatic fun main(args: Array<String>) = runBlocking {
    LrcLibLyricsProvider().use { provider ->
      val result = provider.lyrics(Track("probe", "Never Gonna Give You Up", "Rick Astley", durationMs = 213_000))
      check(result is LyricsResult.Found) { "The live lyrics request did not find a matching recording." }
      println("Live lyrics: provider=${result.lyrics.provider}, syncedLines=${result.lyrics.synced?.lines?.count { it.text.isNotBlank() } ?: 0}, plainAvailable=${!result.lyrics.plainText.isNullOrBlank()}")
    }
  }
}
