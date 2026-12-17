package com.hm4uc.pear.storage

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.hm4uc.pear.domain.music.Track
import com.hm4uc.pear.domain.playback.QueueEntry
import com.hm4uc.pear.domain.playback.QueueEntryId
import com.hm4uc.pear.domain.playback.RepeatMode
import com.hm4uc.pear.domain.playback.SavedPlaybackSession
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomPlaybackSessionStoreTest {
  @Test
  fun orderedDuplicateSongsSurviveDatabaseReopenAndClearing() = runBlocking {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    val name = "session-test-${UUID.randomUUID()}.db"
    var database = Room.databaseBuilder(context, PearDatabase::class.java, name).build()
    try {
      val track = Track("abcdefghijk", "Unicode — bài hát", "Nghệ sĩ", "https://example.com/art.jpg", 180_000)
      val entries = listOf(QueueEntry(QueueEntryId("second"), track), QueueEntry(QueueEntryId("first"), track))
      val saved = SavedPlaybackSession(entries, entries.last().id, 12_345, true, RepeatMode.ALL)
      RoomPlaybackSessionStore(database).save(saved)
      database.close()
      database = Room.databaseBuilder(context, PearDatabase::class.java, name).build()
      val reopened = RoomPlaybackSessionStore(database)
      assertEquals(saved, reopened.load())
      reopened.save(SavedPlaybackSession())
      assertEquals(SavedPlaybackSession(), reopened.load())
    } finally {
      database.close()
      context.deleteDatabase(name)
    }
  }
}
