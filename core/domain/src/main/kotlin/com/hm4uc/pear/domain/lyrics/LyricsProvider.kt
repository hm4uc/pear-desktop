package com.hm4uc.pear.domain.lyrics

import com.hm4uc.pear.domain.music.SourceFailure
import com.hm4uc.pear.domain.music.Track

data class SongLyrics(val synced: Lyrics? = null, val plainText: String? = null, val instrumental: Boolean = false, val provider: String = "LRCLIB")
sealed interface LyricsResult {
  data class Found(val lyrics: SongLyrics) : LyricsResult
  data object NotFound : LyricsResult
  data class Failure(val reason: SourceFailure) : LyricsResult
}
fun interface LyricsProvider {
  suspend fun lyrics(track: Track): LyricsResult
}
