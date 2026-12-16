package com.hm4uc.pear.app.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hm4uc.pear.domain.music.CatalogResult
import com.hm4uc.pear.domain.music.MusicCatalog
import com.hm4uc.pear.domain.music.SearchCursor
import com.hm4uc.pear.domain.music.SourceFailure
import com.hm4uc.pear.domain.music.Track
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SearchUiState(
  val query: String = "",
  val tracks: List<Track> = emptyList(),
  val isLoading: Boolean = false,
  val isLoadingMore: Boolean = false,
  val nextCursor: SearchCursor? = null,
  val failure: SourceFailure? = null,
  val pageFailure: SourceFailure? = null,
  val hasSearched: Boolean = false,
)

class SearchViewModel(private val catalog: MusicCatalog) : ViewModel() {
  private val mutableState = MutableStateFlow(SearchUiState())
  val state: StateFlow<SearchUiState> = mutableState.asStateFlow()
  private var searchJob: Job? = null
  private var pageJob: Job? = null
  private var generation = 0

  fun updateQuery(query: String) = search(query, 350)
  fun searchNow() = search(mutableState.value.query, 0)

  private fun search(query: String, debounceMs: Long) {
    searchJob?.cancel()
    pageJob?.cancel()
    val version = ++generation
    val normalized = query.trim()
    mutableState.value = SearchUiState(query = query, isLoading = normalized.isNotEmpty())
    if (normalized.isBlank()) return
    searchJob = viewModelScope.launch {
      delay(debounceMs)
      val result = catalog.search(normalized)
      if (version != generation) return@launch
      mutableState.value = when (result) {
        is CatalogResult.Success -> SearchUiState(
          query = query, tracks = result.page.tracks, nextCursor = result.page.nextCursor, hasSearched = true,
        )
        is CatalogResult.Failure -> SearchUiState(query = query, failure = result.reason, hasSearched = true)
      }
    }
  }

  fun loadMore() {
    val current = mutableState.value
    val cursor = current.nextCursor ?: return
    if (current.isLoading || current.isLoadingMore) return
    val version = generation
    mutableState.value = current.copy(isLoadingMore = true, pageFailure = null)
    pageJob = viewModelScope.launch {
      val result = catalog.search(cursor.query, cursor)
      if (version != generation) return@launch
      val latest = mutableState.value
      mutableState.value = when (result) {
        is CatalogResult.Success -> latest.copy(
          tracks = (latest.tracks + result.page.tracks).distinctBy { it.sourceId to it.id },
          nextCursor = result.page.nextCursor?.takeUnless { it.token == cursor.token },
          isLoadingMore = false,
        )
        is CatalogResult.Failure -> latest.copy(isLoadingMore = false, pageFailure = result.reason)
      }
    }
  }
}
