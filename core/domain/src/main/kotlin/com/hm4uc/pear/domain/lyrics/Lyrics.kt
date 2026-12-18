package com.hm4uc.pear.domain.lyrics

data class LyricWord(val timeMs: Long, val text: String, val startIndex: Int? = null)

data class LyricLine(
  val timeMs: Long,
  val durationMs: Long?,
  val text: String,
  val words: List<LyricWord> = emptyList(),
)

data class Lyrics(
  val metadata: Map<String, String> = emptyMap(),
  val lines: List<LyricLine> = emptyList(),
)

fun interface LyricsParser {
  fun parse(text: String): Lyrics
}
