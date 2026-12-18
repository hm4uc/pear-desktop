package com.hm4uc.pear.domain.library

import com.hm4uc.pear.domain.music.Track
import kotlinx.coroutines.flow.Flow

data class HistoryEntry(val track: Track, val lastPlayedAtMs: Long, val playCount: Int)
data class LocalPlaylistSummary(val id: String, val name: String, val songCount: Int)
data class PlaylistEntry(val id: String, val track: Track)
data class LocalPlaylist(val summary: LocalPlaylistSummary, val entries: List<PlaylistEntry>)
data class LibrarySnapshot(
  val favorites: List<Track> = emptyList(),
  val history: List<HistoryEntry> = emptyList(),
  val playlists: List<LocalPlaylistSummary> = emptyList(),
)

/** This library is local to the app. It never pretends to modify a Google account. */
interface MusicLibrary {
  val snapshots: Flow<LibrarySnapshot>
  fun playlist(id: String): Flow<LocalPlaylist?>
  suspend fun setFavorite(track: Track, favorite: Boolean) = setFavorites(listOf(track), favorite)
  /** Applies one choice to the supplied songs as a single library change. */
  suspend fun setFavorites(tracks: List<Track>, favorite: Boolean)
  suspend fun recordPlayed(track: Track)
  suspend fun clearHistory()
  suspend fun createPlaylist(name: String): String
  suspend fun renamePlaylist(id: String, name: String)
  suspend fun deletePlaylist(id: String)
  suspend fun addToPlaylist(id: String, track: Track)
  suspend fun removeFromPlaylist(id: String, entryId: String)
  suspend fun movePlaylistEntry(id: String, entryId: String, toIndex: Int)
}
