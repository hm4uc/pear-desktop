package com.hm4uc.pear.storage

import com.hm4uc.pear.domain.library.HistoryEntry
import com.hm4uc.pear.domain.library.LibrarySnapshot
import com.hm4uc.pear.domain.library.LocalPlaylist
import com.hm4uc.pear.domain.library.LocalPlaylistSummary
import com.hm4uc.pear.domain.library.MusicLibrary
import com.hm4uc.pear.domain.library.PlaylistEntry
import com.hm4uc.pear.domain.music.Track
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

internal class RoomMusicLibrary(private val dao: LibraryDao) : MusicLibrary {
  override val snapshots = combine(dao.favorites(), dao.history(), dao.playlists()) { favorites, history, playlists ->
    LibrarySnapshot(favorites.map { it.toTrack() }, history.map { HistoryEntry(it.track.toTrack(), it.lastPlayedAtMs, it.playCount) },
      playlists.map { LocalPlaylistSummary(it.playlist.id, it.playlist.name, it.songCount) })
  }
  override fun playlist(id: String): Flow<LocalPlaylist?> = combine(dao.playlist(id), dao.playlistTracks(id)) { playlist, entries ->
    playlist?.let { LocalPlaylist(LocalPlaylistSummary(it.id, it.name, entries.size), entries.map { entry -> PlaylistEntry(entry.entryId, entry.track.toTrack()) }) }
  }
  override suspend fun setFavorites(tracks: List<Track>, favorite: Boolean) =
    dao.favorite(tracks.distinctBy { it.sourceId to it.id }.map { it.toRow() }, favorite, System.currentTimeMillis())
  override suspend fun recordPlayed(track: Track) = dao.played(track.toRow(), System.currentTimeMillis())
  override suspend fun clearHistory() = dao.clearHistory()
  override suspend fun createPlaylist(name: String): String {
    val id = UUID.randomUUID().toString()
    dao.putPlaylist(PlaylistRow(id, validName(name), System.currentTimeMillis()))
    return id
  }
  override suspend fun renamePlaylist(id: String, name: String) = dao.renamePlaylist(id, validName(name))
  override suspend fun deletePlaylist(id: String) = dao.deletePlaylist(id)
  override suspend fun addToPlaylist(id: String, track: Track) = dao.addTrack(id, UUID.randomUUID().toString(), track.toRow())
  override suspend fun removeFromPlaylist(id: String, entryId: String) = dao.removeEntry(id, entryId)
  override suspend fun movePlaylistEntry(id: String, entryId: String, toIndex: Int) = dao.move(id, entryId, toIndex)

  private fun validName(name: String): String = name.trim().also { require(it.isNotBlank() && it.length <= 120) }
  private fun Track.toRow() = LibraryTrackRow(sourceId, id, title, artist, artworkUrl, durationMs)
  private fun LibraryTrackRow.toTrack() = Track(trackId, title, artist, artworkUrl, durationMs, sourceId)
}
