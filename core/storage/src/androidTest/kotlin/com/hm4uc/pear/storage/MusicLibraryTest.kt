package com.hm4uc.pear.storage

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.hm4uc.pear.domain.music.Track
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MusicLibraryTest {
  @Test
  fun favoritesHistoryAndDuplicatePlaylistEntriesHaveIndependentLifecycles() = runBlocking {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    val name = "library-test-${UUID.randomUUID()}.db"
    val database = Room.databaseBuilder(context, PearDatabase::class.java, name).build()
    try {
      val library = RoomMusicLibrary(database.library())
      val track = Track("abcdefghijk", "Bài hát", "Artist")
      library.setFavorite(track, true)
      library.recordPlayed(track)
      library.recordPlayed(track.copy(title = "Updated title"))
      val snapshot = library.snapshots.first()
      assertEquals("Updated title", snapshot.favorites.single().title)
      assertEquals(2, snapshot.history.single().playCount)
      val id = library.createPlaylist("  My playlist  ")
      library.addToPlaylist(id, track)
      library.addToPlaylist(id, track)
      val playlist = library.playlist(id).first()!!
      assertEquals("My playlist", playlist.summary.name)
      assertEquals(2, playlist.entries.map { it.id }.distinct().size)
      library.movePlaylistEntry(id, playlist.entries.last().id, 0)
      assertEquals(playlist.entries.last().id, library.playlist(id).first()!!.entries.first().id)
      library.removeFromPlaylist(id, playlist.entries.first().id)
      assertEquals(1, library.playlist(id).first()!!.entries.size)
      library.renamePlaylist(id, "Renamed")
      assertEquals("Renamed", library.playlist(id).first()!!.summary.name)
      library.deletePlaylist(id)
      assertNull(library.playlist(id).first())
      assertEquals(0, database.library().entries(id).size)
      assertEquals(1, library.snapshots.first().favorites.size)
      library.setFavorite(track, false)
      assertEquals(0, library.snapshots.first().favorites.size)
      assertEquals(1, library.snapshots.first().history.size)
      val other = track.copy(sourceId = "another-source")
      library.setFavorites(listOf(track, track, other), true)
      library.setFavorites(listOf(track, other), true)
      assertEquals(setOf(track.sourceId, other.sourceId), library.snapshots.first().favorites.map { it.sourceId }.toSet())
      library.setFavorites(listOf(track, track), false)
      assertEquals(other, library.snapshots.first().favorites.single())
      library.clearHistory()
      assertEquals(0, library.snapshots.first().history.size)
    } finally {
      database.close()
      context.deleteDatabase(name)
    }
  }

  @Test
  fun versionOneQueueSurvivesAddingTheLibrarySchema() = runBlocking {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    val name = "migration-test-${UUID.randomUUID()}.db"
    val legacy = context.openOrCreateDatabase(name, 0, null)
    legacy.execSQL("CREATE TABLE playback_queue (entryId TEXT NOT NULL PRIMARY KEY, ordinal INTEGER NOT NULL, trackId TEXT NOT NULL, sourceId TEXT NOT NULL, title TEXT NOT NULL, artist TEXT NOT NULL, artworkUrl TEXT, durationMs INTEGER)")
    legacy.execSQL("CREATE TABLE playback_session (id INTEGER NOT NULL PRIMARY KEY, currentEntryId TEXT, positionMs INTEGER NOT NULL, shuffle INTEGER NOT NULL, repeatMode TEXT NOT NULL)")
    legacy.execSQL("INSERT INTO playback_queue VALUES ('saved', 0, 'abcdefghijk', 'youtube-music', 'Saved title', 'Artist', NULL, 180000)")
    legacy.execSQL("INSERT INTO playback_session VALUES (0, 'saved', 42000, 1, 'ALL')")
    legacy.version = 1
    legacy.close()
    val database = Room.databaseBuilder(context, PearDatabase::class.java, name).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build()
    try {
      val restored = RoomPlaybackSessionStore(database).load()
      assertEquals("Saved title", restored.entries.single().track.title)
      assertEquals(42_000L, restored.positionMs)
      assertEquals(true, restored.shuffle)
      assertEquals(0, RoomMusicLibrary(database.library()).snapshots.first().favorites.size)
    } finally {
      database.close()
      context.deleteDatabase(name)
    }
  }
}
