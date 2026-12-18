package com.hm4uc.pear.app.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hm4uc.pear.domain.library.LibrarySnapshot
import com.hm4uc.pear.domain.library.LocalPlaylist
import com.hm4uc.pear.domain.library.MusicLibrary
import com.hm4uc.pear.domain.music.Track
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

enum class LibraryError { STORAGE, INVALID_NAME }
data class LibraryUiState(
  val library: LibrarySnapshot = LibrarySnapshot(),
  val selectedPlaylist: LocalPlaylist? = null,
  val selectedPlaylistId: String? = null,
  val loading: Boolean = true,
  val busy: Boolean = false,
  val error: LibraryError? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModel(private val repository: MusicLibrary) : ViewModel() {
  private val mutableState = MutableStateFlow(LibraryUiState())
  val state = mutableState.asStateFlow()
  private val selected = MutableStateFlow<String?>(null)
  private var operations = 0
  init {
    viewModelScope.launch {
      repository.snapshots.catch { mutableState.value = mutableState.value.copy(loading = false, error = LibraryError.STORAGE) }
        .collect { mutableState.value = mutableState.value.copy(library = it, loading = false) }
    }
    viewModelScope.launch {
      selected.flatMapLatest { id -> if (id == null) flowOf(null) else repository.playlist(id) }
        .catch { mutableState.value = mutableState.value.copy(error = LibraryError.STORAGE) }
        .collect { playlist ->
          mutableState.value = mutableState.value.copy(selectedPlaylist = playlist)
        }
    }
  }
  fun openPlaylist(id: String?) {
    mutableState.value = mutableState.value.copy(selectedPlaylistId = id, selectedPlaylist = null)
    selected.value = id
  }
  fun dismissError() { mutableState.value = mutableState.value.copy(error = null) }
  fun setFavorite(track: Track, favorite: Boolean) = perform { repository.setFavorite(track, favorite) }
  fun setFavorites(tracks: List<Track>, favorite: Boolean) = perform { repository.setFavorites(tracks, favorite) }
  fun clearHistory() = perform { repository.clearHistory() }
  fun createPlaylist(name: String, onCreated: (String) -> Unit = {}) = perform {
    val id = repository.createPlaylist(name)
    onCreated(id)
  }
  fun renamePlaylist(id: String, name: String) = perform { repository.renamePlaylist(id, name) }
  fun deletePlaylist(id: String) = perform {
    repository.deletePlaylist(id)
    if (selected.value == id) openPlaylist(null)
  }
  fun addToPlaylist(id: String, track: Track) = perform { repository.addToPlaylist(id, track) }
  fun removeFromPlaylist(id: String, entryId: String) = perform { repository.removeFromPlaylist(id, entryId) }
  fun movePlaylistEntry(id: String, entryId: String, index: Int) = perform { repository.movePlaylistEntry(id, entryId, index) }

  private fun perform(action: suspend () -> Unit) {
    viewModelScope.launch {
      operations++
      mutableState.value = mutableState.value.copy(busy = true, error = null)
      try {
        action()
      } catch (cancelled: CancellationException) {
        throw cancelled
      } catch (_: IllegalArgumentException) {
        mutableState.value = mutableState.value.copy(error = LibraryError.INVALID_NAME)
      } catch (_: Exception) {
        mutableState.value = mutableState.value.copy(error = LibraryError.STORAGE)
      } finally {
        operations--
        mutableState.value = mutableState.value.copy(busy = operations > 0)
      }
    }
  }
}
