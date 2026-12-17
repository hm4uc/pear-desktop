package com.hm4uc.pear.storage

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.hm4uc.pear.domain.library.MusicLibrary
import com.hm4uc.pear.domain.playback.PlaybackSessionStore
import androidx.datastore.preferences.preferencesDataStore
import com.hm4uc.pear.domain.settings.UserPreferencesStore

private val Context.preferencesDataStore by preferencesDataStore(name = "user_preferences")

/** One database instance per application, shared by storage adapters. */
class AndroidStorage(context: Context) {
  private val database = Room.databaseBuilder(context.applicationContext, PearDatabase::class.java, "pear.db")
    .addMigrations(MIGRATION_1_2, MIGRATION_2_3).build()
  val playback: PlaybackSessionStore = RoomPlaybackSessionStore(database)
  val library: MusicLibrary = RoomMusicLibrary(database.library())
  val preferences: UserPreferencesStore = DataStoreUserPreferences(context.applicationContext.preferencesDataStore)
}

internal val MIGRATION_1_2 = object : Migration(1, 2) {
  override fun migrate(db: SupportSQLiteDatabase) {
    db.execSQL("CREATE TABLE IF NOT EXISTS library_tracks (sourceId TEXT NOT NULL, trackId TEXT NOT NULL, title TEXT NOT NULL, artist TEXT NOT NULL, artworkUrl TEXT, durationMs INTEGER, PRIMARY KEY(sourceId, trackId))")
    db.execSQL("CREATE TABLE IF NOT EXISTS favorites (sourceId TEXT NOT NULL, trackId TEXT NOT NULL, likedAtMs INTEGER NOT NULL, PRIMARY KEY(sourceId, trackId), FOREIGN KEY(sourceId, trackId) REFERENCES library_tracks(sourceId, trackId) ON UPDATE NO ACTION ON DELETE CASCADE)")
    db.execSQL("CREATE TABLE IF NOT EXISTS history (sourceId TEXT NOT NULL, trackId TEXT NOT NULL, lastPlayedAtMs INTEGER NOT NULL, playCount INTEGER NOT NULL, PRIMARY KEY(sourceId, trackId), FOREIGN KEY(sourceId, trackId) REFERENCES library_tracks(sourceId, trackId) ON UPDATE NO ACTION ON DELETE CASCADE)")
    db.execSQL("CREATE TABLE IF NOT EXISTS playlists (id TEXT NOT NULL, name TEXT NOT NULL, createdAtMs INTEGER NOT NULL, PRIMARY KEY(id))")
    db.execSQL("CREATE TABLE IF NOT EXISTS playlist_entries (entryId TEXT NOT NULL, playlistId TEXT NOT NULL, sourceId TEXT NOT NULL, trackId TEXT NOT NULL, ordinal INTEGER NOT NULL, PRIMARY KEY(entryId), FOREIGN KEY(playlistId) REFERENCES playlists(id) ON UPDATE NO ACTION ON DELETE CASCADE, FOREIGN KEY(sourceId, trackId) REFERENCES library_tracks(sourceId, trackId) ON UPDATE NO ACTION ON DELETE CASCADE)")
    db.execSQL("CREATE INDEX IF NOT EXISTS index_playlist_entries_playlistId ON playlist_entries(playlistId)")
    db.execSQL("CREATE INDEX IF NOT EXISTS index_playlist_entries_sourceId_trackId ON playlist_entries(sourceId, trackId)")
  }
}

internal val MIGRATION_2_3 = object : Migration(2, 3) {
  override fun migrate(db: SupportSQLiteDatabase) {
    db.execSQL("ALTER TABLE playback_session ADD COLUMN speed REAL NOT NULL DEFAULT 1.0")
    db.execSQL("ALTER TABLE playback_session ADD COLUMN volumeLevel REAL NOT NULL DEFAULT 1.0")
    db.execSQL("ALTER TABLE playback_session ADD COLUMN skipSilence INTEGER NOT NULL DEFAULT 0")
  }
}
