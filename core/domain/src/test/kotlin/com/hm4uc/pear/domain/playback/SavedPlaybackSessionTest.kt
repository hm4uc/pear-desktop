package com.hm4uc.pear.domain.playback

import com.hm4uc.pear.domain.music.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SavedPlaybackSessionTest {
  private val song = Track("abcdefghijk", "Song", "Artist")

  @Test
  fun `duplicate songs keep independent queue identities and selected occurrence`() {
    val first = QueueEntry(QueueEntryId("first"), song)
    val second = QueueEntry(QueueEntryId("second"), song)
    val saved = SavedPlaybackSession(listOf(first, second), second.id, 42_000, true, RepeatMode.ALL).validated()
    assertEquals(listOf(first, second), saved.entries)
    assertEquals(second.id, saved.currentEntryId)
    assertEquals(42_000L, saved.positionMs)
  }

  @Test
  fun `removed selection falls back to first entry at the beginning`() {
    val entry = QueueEntry(QueueEntryId("remaining"), song)
    val restored = SavedPlaybackSession(listOf(entry), QueueEntryId("missing"), 99_000).validated()
    assertEquals(entry.id, restored.currentEntryId)
    assertEquals(0L, restored.positionMs)
  }

  @Test
  fun `damaged entries cannot retain an invalid selected position`() {
    val invalid = QueueEntry(QueueEntryId(""), song)
    val restored = SavedPlaybackSession(listOf(invalid), invalid.id, -1).validated()
    assertEquals(emptyList<QueueEntry>(), restored.entries)
    assertNull(restored.currentEntryId)
    assertEquals(0L, restored.positionMs)
  }

  @Test
  fun `negative position is clamped without discarding selection`() {
    val entry = QueueEntry(QueueEntryId("valid"), song)
    assertEquals(0L, SavedPlaybackSession(listOf(entry), entry.id, -100).validated().positionMs)
  }
}
