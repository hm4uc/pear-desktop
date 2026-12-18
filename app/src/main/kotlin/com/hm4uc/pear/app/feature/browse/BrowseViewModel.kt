package com.hm4uc.pear.app.feature.browse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hm4uc.pear.domain.music.BrowseItem
import com.hm4uc.pear.domain.music.BrowsePage
import com.hm4uc.pear.domain.music.BrowseResult
import com.hm4uc.pear.domain.music.BrowseTarget
import com.hm4uc.pear.domain.music.CollectionKind
import com.hm4uc.pear.domain.music.MusicBrowse
import com.hm4uc.pear.domain.music.SearchKind
import com.hm4uc.pear.domain.music.SourceFailure
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PageState(val loading: Boolean = false, val page: BrowsePage? = null, val failure: SourceFailure? = null,
  val moreFailure: SourceFailure? = null)

private const val CACHED_PAGES = 30

/** Guest browsing state. A reload keeps the previous content until the new one arrives. */
class BrowseViewModel(private val source: MusicBrowse, private val language: () -> String) : ViewModel() {
  private var cachedLanguage = language()
  private val mutablePages = MutableStateFlow<Map<BrowseTarget, PageState>>(emptyMap())
  val pages = mutablePages.asStateFlow()
  private val pageJobs = HashMap<BrowseTarget, Job>()

  private val mutableFound = MutableStateFlow(PageState())
  val found = mutableFound.asStateFlow()
  private var findKey: Pair<String, SearchKind>? = null
  private var findJob: Job? = null

  private val mutableSuggestions = MutableStateFlow<List<String>>(emptyList())
  val suggestions = mutableSuggestions.asStateFlow()
  private var suggestionJob: Job? = null
  private var artistJob: Job? = null

  fun load(target: BrowseTarget, force: Boolean = false) {
    dropOtherLanguage()
    val previous = mutablePages.value[target]
    if (pageJobs[target]?.isActive == true || (!force && previous?.page != null)) return
    put(target, PageState(loading = true, page = previous?.page))
    pageJobs[target] = viewModelScope.launch {
      put(target, source.browse(target).toState(previous?.page))
    }
  }

  fun loadMoreSongs(target: BrowseTarget.Page) {
    val previous = mutablePages.value[target] ?: return
    val page = previous.page ?: return
    val index = page.shelves.indexOfFirst { it.isList }
    val shelf = page.shelves.getOrNull(index) ?: return
    val next = shelf.nextSongs ?: return
    if (pageJobs[target]?.isActive == true) return
    put(target, previous.copy(loading = true, moreFailure = null))
    pageJobs[target] = viewModelScope.launch {
      when (val result = source.browse(next)) {
        is BrowseResult.Failure -> put(target, previous.copy(moreFailure = result.reason))
        is BrowseResult.Success -> {
          val extra = result.page.shelves.singleOrNull()
          if (extra == null || extra.nextSongs == next) {
            put(target, previous.copy(moreFailure = SourceFailure.INVALID_RESPONSE))
            return@launch
          }
          val shelves = page.shelves.toMutableList()
          shelves[index] = shelf.copy(items = shelf.items + extra.items, nextSongs = extra.nextSongs)
          put(target, PageState(page = page.copy(shelves = shelves)))
        }
      }
    }
  }

  fun find(query: String, kind: SearchKind, force: Boolean = false) {
    dropOtherLanguage()
    val key = query.trim() to kind
    if (!force && key == findKey && mutableFound.value.failure == null) return
    findKey = key
    findJob?.cancel()
    mutableFound.value = PageState(loading = true)
    findJob = viewModelScope.launch { mutableFound.value = source.find(key.first, kind).toState(null) }
  }

  fun suggest(query: String) {
    suggestionJob?.cancel()
    mutableSuggestions.value = emptyList()
    if (query.isBlank()) return
    suggestionJob = viewModelScope.launch {
      delay(200)
      mutableSuggestions.value = source.suggestions(query)
    }
  }

  /** Songs carry an artist name rather than a page id, so the artist page is looked up on demand. */
  fun openArtist(name: String, onResult: (BrowseTarget.Page?) -> Unit) {
    artistJob?.cancel()
    artistJob = viewModelScope.launch {
      val result = source.find(name.substringBefore(", "), SearchKind.ARTISTS)
      val artist = (result as? BrowseResult.Success)?.page?.shelves?.flatMap { it.items }
        ?.filterIsInstance<BrowseItem.Collection>()?.firstOrNull { it.kind == CollectionKind.ARTIST }
      onResult(artist?.target)
    }
  }

  // Headings and labels arrive already translated, so pages from another language are stale.
  private fun dropOtherLanguage() {
    val current = language()
    if (current == cachedLanguage) return
    cachedLanguage = current
    pageJobs.values.forEach { it.cancel() }
    pageJobs.clear()
    mutablePages.value = emptyMap()
    findKey = null
  }

  private fun put(target: BrowseTarget, state: PageState) = mutablePages.update { current ->
    val next = LinkedHashMap(current)
    next[target] = state
    while (next.size > CACHED_PAGES) {
      next.remove(next.keys.first { it != BrowseTarget.Home && it != BrowseTarget.Explore })
    }
    next
  }

  private fun BrowseResult.toState(previous: BrowsePage?) = when (this) {
    is BrowseResult.Success -> PageState(page = page)
    is BrowseResult.Failure -> PageState(page = previous, failure = reason)
  }
}
