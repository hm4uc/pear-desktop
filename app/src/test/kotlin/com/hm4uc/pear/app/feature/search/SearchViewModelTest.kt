package com.hm4uc.pear.app.feature.search

import com.hm4uc.pear.domain.music.CatalogResult
import com.hm4uc.pear.domain.music.MusicCatalog
import com.hm4uc.pear.domain.music.SearchCursor
import com.hm4uc.pear.domain.music.SearchPage
import com.hm4uc.pear.domain.music.SourceFailure
import com.hm4uc.pear.domain.music.Track
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {
  private val dispatcher = StandardTestDispatcher()

  @Before fun setUp() = Dispatchers.setMain(dispatcher)
  @After fun tearDown() = Dispatchers.resetMain()

  @Test
  fun typingDebouncesAndUsesTheLatestNormalizedQuery() = runTest(dispatcher) {
    val requests = mutableListOf<String>()
    val catalog = object : MusicCatalog {
      override suspend fun search(query: String, cursor: SearchCursor?): CatalogResult {
        requests += query
        return CatalogResult.Success(SearchPage(listOf(Track("a", "A song", "Artist"))))
      }
    }
    val model = SearchViewModel(catalog)
    model.updateQuery("lo")
    advanceTimeBy(200)
    model.updateQuery(" lofi ")
    advanceTimeBy(349)
    assertTrue(requests.isEmpty())
    advanceTimeBy(1)
    runCurrent()

    assertEquals(listOf("lofi"), requests)
    assertEquals("a", model.state.value.tracks.single().id)
    assertFalse(model.state.value.isLoading)
  }

  @Test
  fun aLatePreviousSearchCannotReplaceTheNewSearch() = runTest(dispatcher) {
    val old = CompletableDeferred<CatalogResult>()
    val catalog = object : MusicCatalog {
      override suspend fun search(query: String, cursor: SearchCursor?): CatalogResult =
        if (query == "old") old.await() else CatalogResult.Success(SearchPage(listOf(Track("new", "New", "Artist"))))
    }
    val model = SearchViewModel(catalog)
    model.updateQuery("old")
    model.searchNow()
    runCurrent()
    model.updateQuery("new")
    model.searchNow()
    runCurrent()
    old.complete(CatalogResult.Success(SearchPage(listOf(Track("old", "Old", "Artist")))))
    runCurrent()

    assertEquals("new", model.state.value.tracks.single().id)
  }

  @Test
  fun paginationFailurePreservesResultsAndAllowsRetry() = runTest(dispatcher) {
    val nextCursor = SearchCursor("lofi", "youtube-music", "next")
    var attempts = 0
    val catalog = object : MusicCatalog {
      override suspend fun search(query: String, cursor: SearchCursor?): CatalogResult {
        if (cursor == null) return CatalogResult.Success(SearchPage(listOf(Track("a", "A", "Artist")), nextCursor))
        return if (++attempts == 1) CatalogResult.Failure(SourceFailure.NETWORK)
        else CatalogResult.Success(SearchPage(listOf(Track("a", "A", "Artist"), Track("b", "B", "Artist"))))
      }
    }
    val model = SearchViewModel(catalog)
    model.updateQuery("lofi")
    model.searchNow()
    runCurrent()
    model.loadMore()
    runCurrent()
    assertEquals(listOf("a"), model.state.value.tracks.map { it.id })
    assertEquals(SourceFailure.NETWORK, model.state.value.pageFailure)
    model.loadMore()
    runCurrent()
    assertEquals(listOf("a", "b"), model.state.value.tracks.map { it.id })
  }
}
