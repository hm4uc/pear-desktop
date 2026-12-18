package com.hm4uc.pear.app.feature.browse

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hm4uc.pear.app.R
import com.hm4uc.pear.app.feature.common.MediaCard
import com.hm4uc.pear.app.feature.common.MediaRow
import com.hm4uc.pear.app.feature.common.ScreenPadding
import com.hm4uc.pear.app.feature.common.ShelfHeader
import com.hm4uc.pear.domain.music.BrowseItem
import com.hm4uc.pear.domain.music.BrowseShelf
import com.hm4uc.pear.domain.music.BrowseTarget
import com.hm4uc.pear.domain.music.CategoryIcon
import com.hm4uc.pear.domain.music.CollectionKind
import com.hm4uc.pear.domain.music.Track

class BrowseHandlers(
  /** A song picked on its own: play it and follow with similar songs. */
  val playSong: (Track) -> Unit,
  /** A song picked inside an ordered list: queue the whole list. */
  val playList: (List<Track>, Int) -> Unit,
  val open: (BrowseTarget.Page, String) -> Unit,
  val menu: (Track) -> Unit,
)

fun BrowseShelf.songs(): List<Track> = items.mapNotNull { (it as? BrowseItem.Song)?.track }

/** [numbered] shows track positions instead of artwork, as on album pages. */
fun LazyListScope.shelves(key: String, shelves: List<BrowseShelf>, handlers: BrowseHandlers, numberedFirst: Boolean = false) {
  shelves.forEachIndexed { shelfIndex, shelf ->
    if (shelf.title.isNotBlank()) item(key = "$key-title-$shelfIndex") {
      ShelfHeader(shelf.title, shelf.more?.let { target -> { handlers.open(target, shelf.title) } })
    }
    if (shelf.isList) {
      val songs = shelf.songs()
      var nextPosition = 0
      val positions = IntArray(shelf.items.size) { i ->
        if (shelf.items[i] is BrowseItem.Song) nextPosition++ else -1
      }
      val numbered = numberedFirst && shelfIndex == 0
      itemsIndexed(shelf.items, key = { index, _ -> "$key-$shelfIndex-$index" }) { index, item ->
        when (item) {
          is BrowseItem.Song -> {
            val position = positions[index]
            MediaRow(item.track.title, item.track.artist, item.track.artworkUrl,
              onClick = { handlers.playList(songs, position) }, onMore = { handlers.menu(item.track) },
              number = if (numbered) position + 1 else null)
          }
          is BrowseItem.Collection -> MediaRow(item.title, item.subtitle, item.artworkUrl,
            onClick = { handlers.open(item.target, item.title) }, round = item.kind == CollectionKind.ARTIST)
        }
      }
    } else item(key = "$key-$shelfIndex") { ShelfRow(shelf, handlers) }
  }
}

@Composable
private fun ShelfRow(shelf: BrowseShelf, handlers: BrowseHandlers) {
  val categories = shelf.items.filterIsInstance<BrowseItem.Collection>().filter { it.kind == CollectionKind.CATEGORY }
  when {
    categories.size == shelf.items.size -> CategoryShelf(categories, handlers, stacked = shelf.title.isBlank() && categories.size <= 4)
    shelf.items.all { it is BrowseItem.Song } && shelf.items.size > 4 -> SongColumns(shelf.songs(), handlers)
    else -> CardRow(shelf.items, handlers)
  }
}

/** Four songs per page, swiped sideways, the way quick picks are laid out. */
@Composable
private fun SongColumns(songs: List<Track>, handlers: BrowseHandlers) {
  val state = rememberLazyListState()
  LazyRow(state = state, flingBehavior = rememberSnapFlingBehavior(state)) {
    val columns = songs.chunked(4)
    itemsIndexed(columns) { _, column ->
      Column(Modifier.fillParentMaxWidth(0.9f).widthIn(max = 420.dp)) {
        column.forEach { track ->
          MediaRow(track.title, track.artist, track.artworkUrl, onClick = { handlers.playSong(track) }, onMore = { handlers.menu(track) })
        }
      }
    }
  }
}

@Composable
fun CardRow(items: List<BrowseItem>, handlers: BrowseHandlers) {
  LazyRow(contentPadding = PaddingValues(horizontal = ScreenPadding), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
    itemsIndexed(items) { _, item ->
      when (item) {
        is BrowseItem.Song -> MediaCard(item.track.title, item.track.artist, item.track.artworkUrl, { handlers.playSong(item.track) })
        is BrowseItem.Collection -> MediaCard(item.title, item.subtitle, item.artworkUrl, { handlers.open(item.target, item.title) },
          round = item.kind == CollectionKind.ARTIST)
      }
    }
  }
}

@Composable
private fun CategoryShelf(categories: List<BrowseItem.Collection>, handlers: BrowseHandlers, stacked: Boolean) {
  if (stacked) Column(Modifier.padding(horizontal = ScreenPadding, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    categories.forEach { CategoryButton(it, handlers, Modifier.fillMaxWidth()) }
  } else LazyRow(contentPadding = PaddingValues(horizontal = ScreenPadding), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    itemsIndexed(categories.chunked(3)) { _, column ->
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        column.forEach { CategoryButton(it, handlers, Modifier.width(168.dp)) }
      }
    }
  }
}

@Composable
private fun CategoryButton(category: BrowseItem.Collection, handlers: BrowseHandlers, modifier: Modifier) {
  val icon = when (category.icon) {
    CategoryIcon.NEW_RELEASES -> R.drawable.ic_new_releases
    CategoryIcon.CHARTS -> R.drawable.ic_trending_up
    CategoryIcon.MOODS -> R.drawable.ic_mood
    null -> null
  }
  Surface(modifier.clip(RoundedCornerShape(8.dp)).clickable { handlers.open(category.target, category.title) },
    color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(8.dp)) {
    // The source's mood colour as a stripe on the leading edge, as YouTube Music shows it.
    Row(Modifier.height(IntrinsicSize.Min).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
      category.accentArgb?.let { Box(Modifier.width(6.dp).fillMaxHeight().background(Color(it.toInt()))) }
      if (icon != null) Icon(painterResource(icon), null, Modifier.padding(start = 16.dp).size(24.dp))
      Text(category.title, Modifier.padding(horizontal = 16.dp, vertical = 12.dp), maxLines = 2, overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.titleSmall)
    }
  }
}
