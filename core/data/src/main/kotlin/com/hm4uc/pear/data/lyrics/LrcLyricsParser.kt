package com.hm4uc.pear.data.lyrics

import com.hm4uc.pear.domain.lyrics.LyricLine
import com.hm4uc.pear.domain.lyrics.LyricWord
import com.hm4uc.pear.domain.lyrics.Lyrics
import com.hm4uc.pear.domain.lyrics.LyricsParser

// Adapted from pear-devs/pear-desktop, src/plugins/synced-lyrics/parsers/lrc.ts (MIT).
class LrcLyricsParser : LyricsParser {
  override fun parse(text: String): Lyrics {
    val metadata = linkedMapOf<String, String>()
    val lines = mutableListOf<LyricLine>()
    var offset = 0L

    text.lineSequence().forEach { raw ->
      var content = raw.trim()
      val tag = TAG.matchEntire(content)
      if (tag != null) {
        val (key, value) = tag.destructured
        if (key == "offset") offset = value.toLongOrNull() ?: offset
        else metadata[key] = value
        return@forEach
      }

      val timestamps = mutableListOf<Long>()
      while (true) {
        val match = LINE_TIME.find(content)?.takeIf { it.range.first == 0 } ?: break
        timestamps += timeMs(match)
        content = content.substring(match.range.last + 1)
      }
      if (timestamps.isEmpty()) return@forEach

      val wordMatches = WORD_TIME.findAll(content).toList()
      val untrimmedText = WORD_TIME.replace(content, "")
      val lineText = untrimmedText.trim()
      var removed = 0
      val leading = untrimmedText.takeWhile(Char::isWhitespace).length
      val words = wordMatches.mapIndexed { index, match ->
        val end = wordMatches.getOrNull(index + 1)?.range?.first ?: content.length
        val segment = content.substring(match.range.last + 1, end)
        val start = match.range.first - removed - leading + segment.takeWhile(Char::isWhitespace).length
        removed += match.value.length
        LyricWord(timeMs(match), segment.trim(), start.coerceAtLeast(0))
      }
      timestamps.forEach { time ->
        val repeatedWords = if (time == timestamps.first()) words else words.map { it.copy(timeMs = it.timeMs + time - timestamps.first()) }
        lines += LyricLine(timeMs = time, durationMs = null, text = lineText, words = repeatedWords)
      }
    }

    val shifted = lines.map { line ->
      line.copy(
        timeMs = (line.timeMs + offset).coerceAtLeast(0),
        words = line.words.map { it.copy(timeMs = (it.timeMs + offset).coerceAtLeast(0)) },
      )
    }.sortedBy { it.timeMs }
    val timed = shifted.mapIndexed { index, line ->
      line.copy(durationMs = shifted.getOrNull(index + 1)?.let { it.timeMs - line.timeMs })
    }
    val first = timed.firstOrNull()
    val withIntro = if (first != null && first.timeMs > 300) {
      listOf(LyricLine(0, first.timeMs, "")) + timed
    } else {
      timed
    }
    return Lyrics(metadata, withIntro)
  }

  private fun timeMs(match: MatchResult): Long {
    val minutes = match.groupValues[1].toLong()
    val seconds = match.groupValues[2].toLong()
    val fraction = match.groupValues[3].padEnd(3, '0').toLong()
    return minutes * 60_000 + seconds * 1_000 + fraction
  }

  private companion object {
    val TAG = Regex("""^\[([A-Za-z][A-Za-z0-9_]*):\s*(.*?)\s*]$""")
    val LINE_TIME = Regex("""\[(\d{1,6}):([0-5]\d)(?:\.(\d{1,3}))?]""")
    val WORD_TIME = Regex("""<(\d{1,6}):([0-5]\d)(?:\.(\d{1,3}))?>""")
  }
}
