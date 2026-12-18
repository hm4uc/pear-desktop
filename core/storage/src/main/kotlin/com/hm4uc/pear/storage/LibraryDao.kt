package com.hm4uc.pear.storage

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "library_tracks", primaryKeys = ["sourceId", "trackId"])
internal data class LibraryTrackRow(
  val sourceId: String, val trackId: String, val title: String, val artist: String,
  val artworkUrl: String?, val durationMs: Long?,
)

@Entity(tableName = "favorites", primaryKeys = ["sourceId", "trackId"], foreignKeys = [
  ForeignKey(entity = LibraryTrackRow::class, parentColumns = ["sourceId", "trackId"], childColumns = ["sourceId", "trackId"], onDelete = ForeignKey.CASCADE),
])
internal data class FavoriteRow(val sourceId: String, val trackId: String, val likedAtMs: Long)

@Entity(tableName = "history", primaryKeys = ["sourceId", "trackId"], foreignKeys = [
  ForeignKey(entity = LibraryTrackRow::class, parentColumns = ["sourceId", "trackId"], childColumns = ["sourceId", "trackId"], onDelete = ForeignKey.CASCADE),
])
internal data class HistoryRow(val sourceId: String, val trackId: String, val lastPlayedAtMs: Long, val playCount: Int)

@Entity(tableName = "playlists")
internal data class PlaylistRow(@PrimaryKey val id: String, val name: String, val createdAtMs: Long)

@Entity(tableName = "playlist_entries", indices = [Index("playlistId"), Index(value = ["sourceId", "trackId"])], foreignKeys = [
  ForeignKey(entity = PlaylistRow::class, parentColumns = ["id"], childColumns = ["playlistId"], onDelete = ForeignKey.CASCADE),
  ForeignKey(entity = LibraryTrackRow::class, parentColumns = ["sourceId", "trackId"], childColumns = ["sourceId", "trackId"], onDelete = ForeignKey.CASCADE),
])
internal data class PlaylistEntryRow(@PrimaryKey val entryId: String, val playlistId: String, val sourceId: String, val trackId: String, val ordinal: Int)
internal data class HistoryWithTrack(@Embedded val track: LibraryTrackRow, val lastPlayedAtMs: Long, val playCount: Int)
internal data class PlaylistSummaryRow(@Embedded val playlist: PlaylistRow, val songCount: Int)
internal data class PlaylistTrackRow(@Embedded val track: LibraryTrackRow, val entryId: String)

@Dao
internal abstract class LibraryDao {
  @Query("SELECT t.* FROM library_tracks t JOIN favorites f ON t.sourceId=f.sourceId AND t.trackId=f.trackId ORDER BY f.likedAtMs DESC")
  abstract fun favorites(): Flow<List<LibraryTrackRow>>
  @Query("SELECT t.*, h.lastPlayedAtMs, h.playCount FROM library_tracks t JOIN history h ON t.sourceId=h.sourceId AND t.trackId=h.trackId ORDER BY h.lastPlayedAtMs DESC")
  abstract fun history(): Flow<List<HistoryWithTrack>>
  @Query("SELECT p.*, COUNT(e.entryId) AS songCount FROM playlists p LEFT JOIN playlist_entries e ON p.id=e.playlistId GROUP BY p.id ORDER BY p.createdAtMs DESC")
  abstract fun playlists(): Flow<List<PlaylistSummaryRow>>
  @Query("SELECT t.*, e.entryId FROM playlist_entries e JOIN library_tracks t ON t.sourceId=e.sourceId AND t.trackId=e.trackId WHERE e.playlistId=:id ORDER BY e.ordinal")
  abstract fun playlistTracks(id: String): Flow<List<PlaylistTrackRow>>
  @Query("SELECT * FROM playlists WHERE id=:id")
  abstract fun playlist(id: String): Flow<PlaylistRow?>
  @Upsert abstract suspend fun putTrack(track: LibraryTrackRow)
  @Insert(onConflict = OnConflictStrategy.IGNORE) abstract suspend fun putFavorite(favorite: FavoriteRow)
  @Query("DELETE FROM favorites WHERE sourceId=:source AND trackId=:track")
  abstract suspend fun removeFavorite(source: String, track: String)
  @Query("SELECT playCount FROM history WHERE sourceId=:source AND trackId=:track")
  abstract suspend fun playCount(source: String, track: String): Int?
  @Upsert abstract suspend fun putHistory(history: HistoryRow)
  @Query("DELETE FROM history") abstract suspend fun clearHistory()
  @Insert abstract suspend fun putPlaylist(playlist: PlaylistRow)
  @Query("UPDATE playlists SET name=:name WHERE id=:id") abstract suspend fun renamePlaylist(id: String, name: String)
  @Query("DELETE FROM playlists WHERE id=:id") abstract suspend fun deletePlaylist(id: String)
  @Query("SELECT * FROM playlist_entries WHERE playlistId=:id ORDER BY ordinal")
  abstract suspend fun entries(id: String): List<PlaylistEntryRow>
  @Insert abstract suspend fun putEntry(entry: PlaylistEntryRow)
  @Query("DELETE FROM playlist_entries WHERE playlistId=:id AND entryId=:entryId")
  abstract suspend fun removeEntry(id: String, entryId: String)
  @Query("UPDATE playlist_entries SET ordinal=:ordinal WHERE playlistId=:id AND entryId=:entryId")
  abstract suspend fun updateOrdinal(id: String, entryId: String, ordinal: Int)

  @Transaction
  open suspend fun favorite(tracks: List<LibraryTrackRow>, selected: Boolean, now: Long) {
    for (track in tracks) {
      if (selected) {
        putTrack(track)
        putFavorite(FavoriteRow(track.sourceId, track.trackId, now))
      } else {
        removeFavorite(track.sourceId, track.trackId)
      }
    }
  }
  @Transaction
  open suspend fun played(track: LibraryTrackRow, now: Long) {
    putTrack(track)
    putHistory(HistoryRow(track.sourceId, track.trackId, now, (playCount(track.sourceId, track.trackId) ?: 0) + 1))
  }
  @Transaction
  open suspend fun addTrack(id: String, entryId: String, track: LibraryTrackRow) {
    putTrack(track)
    putEntry(PlaylistEntryRow(entryId, id, track.sourceId, track.trackId, (entries(id).maxOfOrNull { it.ordinal } ?: -1) + 1))
  }
  @Transaction
  open suspend fun move(id: String, entryId: String, toIndex: Int) {
    val rows = entries(id).toMutableList()
    val from = rows.indexOfFirst { it.entryId == entryId }
    if (from < 0) return
    val entry = rows.removeAt(from)
    rows.add(toIndex.coerceIn(0, rows.size), entry)
    rows.forEachIndexed { index, row -> updateOrdinal(id, row.entryId, index) }
  }
}
