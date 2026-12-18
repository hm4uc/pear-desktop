package com.hm4uc.pear.data.lyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LrcLyricsParserTest {
  private val parser = LrcLyricsParser()

  @Test
  fun repeatedTimedLinesKeepPrefixPunctuationAndWordOffsets() {
    val lines = parser.parse("[00:00][00:10]La <00:00.20>la<00:00.40>!").lines
    assertEquals(listOf("La la!", "La la!"), lines.map { it.text })
    assertEquals(listOf(3, 5), lines.last().words.map { it.startIndex })
    assertEquals(listOf(10_200L, 10_400L), lines.last().words.map { it.timeMs })
  }

  @Test
  fun emptyInputHasNoLyrics() {
    assertTrue(parser.parse("").lines.isEmpty())
  }

  @Test
  fun expandsRepeatedChorusAndSortsTimestamps() {
    val lyrics = parser.parse("[00:21.10][00:45.10]Chorus\n[00:12.00]First\n[00:17.20]Second")
    assertEquals(listOf(0L, 12000L, 17200L, 21100L, 45100L), lyrics.lines.map { it.timeMs })
    assertEquals(listOf(12000L, 5200L, 3900L, 24000L, null), lyrics.lines.map { it.durationMs })
    assertEquals(2, lyrics.lines.count { it.text == "Chorus" })
  }

  @Test
  fun preservesMetadataAndUnicodeWords() {
    val lyrics = parser.parse("[ar:Artist]\n[00:00.00]<00:00.04>Thư <00:00.16>viện!")
    assertEquals("Artist", lyrics.metadata["ar"])
    assertEquals("Thư viện!", lyrics.lines.single().text)
    assertEquals(listOf(40L, 160L), lyrics.lines.single().words.map { it.timeMs })
  }

  @Test
  fun appliesLateOffsetToLinesWordsAndDurations() {
    val lyrics = parser.parse("[00:01.00]<00:01.10>First\n[00:02.00]Second\n[offset:500]")
    assertEquals(1500L, lyrics.lines[1].timeMs)
    assertEquals(1600L, lyrics.lines[1].words.single().timeMs)
    assertEquals(1000L, lyrics.lines[1].durationMs)
    assertNull(lyrics.lines.last().durationMs)
  }

  @Test
  fun acceptsFractionalPrecisionAndMissingFraction() {
    val lyrics = parser.parse("[00:00.1]A\n[00:00.12]B\n[00:00.123]C\n[00:01]D")
    assertEquals(listOf(100L, 120L, 123L, 1000L), lyrics.lines.map { it.timeMs })
  }

  @Test
  fun ignoresMalformedLinesAndClampsNegativeOffsets() {
    val lyrics = parser.parse("[mm:ss.xx]Broken\n[00:99.00]Broken\n[00:00.10]Valid\n[offset:-500]")
    assertEquals(1, lyrics.lines.size)
    assertEquals(0L, lyrics.lines.single().timeMs)
    assertEquals("Valid", lyrics.lines.single().text)
  }
}
