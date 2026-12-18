package com.hm4uc.pear.app

import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.platform.app.InstrumentationRegistry
import com.hm4uc.pear.app.designsystem.PearTheme
import com.hm4uc.pear.app.feature.browse.BrowseHandlers
import com.hm4uc.pear.app.feature.browse.BrowsePageScreen
import com.hm4uc.pear.app.feature.browse.BrowseViewModel
import com.hm4uc.pear.app.feature.library.LibraryViewModel
import com.hm4uc.pear.domain.music.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CollectionScreenTest {
  @get:Rule val compose = createComposeRule()

  @Test
  fun retryLoadsRemainingSongsBeforeBulkFavoriteAndPlaybackKeepsDuplicates() {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    val repository = (context.applicationContext as PearApplication).musicLibrary
    val library = LibraryViewModel(repository)
    val target = BrowseTarget.Page("collection-test")
    val tracks = listOf("first", "second").map { Track(it, it, "Artist", sourceId = "collection-test") }
    val cursor = BrowseTarget.NextSongs("next")
    var attempts = 0
    val source = object : MusicBrowse {
      override suspend fun browse(target: BrowseTarget): BrowseResult {
        if (target == cursor && attempts++ == 0) return BrowseResult.Failure(SourceFailure.NETWORK)
        val first = target != cursor
        val songs = if (first) tracks.take(1) else tracks
        val shelf = BrowseShelf("", songs.map(BrowseItem::Song), isList = true, nextSongs = cursor.takeIf { first })
        return BrowseResult.Success(BrowsePage(BrowseHeader("Album"), listOf(shelf), kind = CollectionKind.ALBUM))
      }
      override suspend fun find(query: String, kind: SearchKind): BrowseResult = error("unused")
      override suspend fun radio(track: Track): RadioResult = error("unused")
      override suspend fun suggestions(query: String): List<String> = error("unused")
    }
    val browse = BrowseViewModel(source) { "en" }
    var played = emptyList<Track>()
    val handlers = BrowseHandlers({}, { items, _ -> played = items }, { _, _ -> }, {})
    runBlocking { repository.setFavorites(tracks, false) }
    try {
      compose.setContent { PearTheme { BrowsePageScreen(browse, target, "Album", handlers, library, {}) } }
      compose.waitUntil(5_000) { browse.pages.value[target]?.page != null }
      compose.onNodeWithContentDescription(context.getString(R.string.favorite_loaded_songs, 1)).assertDoesNotExist()
      compose.onNode(hasScrollAction()).performScrollToIndex(2)
      compose.onNodeWithText(context.getString(R.string.load_more)).performClick()
      compose.onNodeWithText(context.getString(R.string.retry)).performClick()
      compose.onNode(hasScrollAction()).performScrollToIndex(0)
      compose.onNodeWithContentDescription(context.getString(R.string.favorite_loaded_songs, 2)).performClick()
      compose.waitUntil(5_000) { library.state.value.library.favorites.containsAll(tracks) }
      compose.onNodeWithContentDescription(context.getString(R.string.play_all)).performClick()
      assertEquals(listOf(tracks.first()) + tracks, played)
      compose.onNodeWithContentDescription(context.getString(R.string.unfavorite_loaded_songs, 2)).performClick()
      compose.waitUntil(5_000) { library.state.value.library.favorites.none { it in tracks } }
    } finally {
      runBlocking { repository.setFavorites(tracks, false) }
    }
  }
}
