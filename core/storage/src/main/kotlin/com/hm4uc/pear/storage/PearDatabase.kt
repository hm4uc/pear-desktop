package com.hm4uc.pear.storage

import androidx.room.Dao
import androidx.room.ColumnInfo
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction

@Entity(tableName = "playback_queue")
internal data class QueueRow(
  @PrimaryKey val entryId: String,
  val ordinal: Int,
  val trackId: String,
  val sourceId: String,
  val title: String,
  val artist: String,
  val artworkUrl: String?,
  val durationMs: Long?,
)

@Entity(tableName = "playback_session")
internal data class SessionRow(
  @PrimaryKey val id: Int = 0,
  val currentEntryId: String?,
  val positionMs: Long,
  val shuffle: Boolean,
  val repeatMode: String,
  @ColumnInfo(defaultValue = "1.0") val speed: Float = 1f,
  @ColumnInfo(defaultValue = "1.0") val volumeLevel: Float = 1f,
  @ColumnInfo(defaultValue = "0") val skipSilence: Boolean = false,
)

internal data class StoredSession(val entries: List<QueueRow>, val state: SessionRow?)

@Dao
internal abstract class PlaybackDao {
  @Query("SELECT * FROM playback_queue ORDER BY ordinal")
  abstract suspend fun entries(): List<QueueRow>

  @Query("SELECT * FROM playback_session WHERE id = 0")
  abstract suspend fun state(): SessionRow?

  @Query("DELETE FROM playback_queue")
  abstract suspend fun clearEntries()

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  abstract suspend fun insertEntries(entries: List<QueueRow>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  abstract suspend fun insertState(state: SessionRow)

  @Transaction
  open suspend fun load(): StoredSession = StoredSession(entries(), state())

  @Transaction
  open suspend fun replace(replacement: List<QueueRow>, state: SessionRow) {
    if (entries() != replacement) {
      clearEntries()
      insertEntries(replacement)
    }
    insertState(state)
  }
}

@Database(entities = [QueueRow::class, SessionRow::class, LibraryTrackRow::class, FavoriteRow::class,
  HistoryRow::class, PlaylistRow::class, PlaylistEntryRow::class], version = 3, exportSchema = true)
internal abstract class PearDatabase : RoomDatabase() {
  abstract fun playback(): PlaybackDao
  abstract fun library(): LibraryDao
}
