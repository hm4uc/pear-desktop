package com.hm4uc.pear.app.feature.browse

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.hm4uc.pear.app.R
import com.hm4uc.pear.app.designsystem.rememberArtworkTint
import com.hm4uc.pear.app.feature.common.Artwork
import com.hm4uc.pear.app.feature.common.ChipRow
import com.hm4uc.pear.app.feature.common.LoadingRows
import com.hm4uc.pear.app.feature.common.Message
import com.hm4uc.pear.app.feature.common.ScreenPadding
import com.hm4uc.pear.app.feature.common.ShelfHeader
import com.hm4uc.pear.app.feature.common.sourceError
import com.hm4uc.pear.app.feature.library.LibraryViewModel
import com.hm4uc.pear.domain.music.BrowseHeader
import com.hm4uc.pear.domain.music.BrowseItem
import com.hm4uc.pear.domain.music.BrowseTarget
import com.hm4uc.pear.domain.music.CollectionKind
import com.hm4uc.pear.domain.music.Track
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(model: BrowseViewModel, library: LibraryViewModel, handlers: BrowseHandlers, topBar: @Composable () -> Unit, modifier: Modifier = Modifier) {
  val pages by model.pages.collectAsStateWithLifecycle()
  val libraryState by library.state.collectAsStateWithLifecycle()
  var mood by rememberSaveable { mutableStateOf<String?>(null) }
  val base = pages[BrowseTarget.Home]
  val filters = base?.page?.filters.orEmpty()
  val selected = filters.indexOfFirst { it.target.params == mood }.takeIf { mood != null && it >= 0 }
  val target: BrowseTarget = selected?.let { filters[it].target } ?: BrowseTarget.Home
  val state = pages[target] ?: PageState(loading = true)
  LaunchedEffect(Unit) { model.load(BrowseTarget.Home) }
  LaunchedEffect(target) { model.load(target) }
  // Taken when the page loads or refreshes, not on every play, so the list never shifts under the user's finger.
  val history = remember(state.page, libraryState.loading) { libraryState.library.history.take(12).map { BrowseItem.Song(it.track) } }
  PullToRefreshBox(isRefreshing = state.loading && state.page != null, onRefresh = { model.load(target, force = true) }, modifier = modifier.fillMaxSize()) {
    LazyColumn(Modifier.fillMaxSize()) {
      item(key = "top") { topBar() }
      if (filters.isNotEmpty()) item(key = "moods") {
        ChipRow(filters.map { it.title }, selected, { index ->
          mood = if (index == selected) null else filters[index].target.params
        })
      }
      if (selected == null && history.isNotEmpty()) {
        item(key = "again-title") { ShelfHeader(stringResource(R.string.listen_again)) }
        item(key = "again") { CardRow(history, handlers) }
      }
      pageBody("home", state, handlers) { model.load(target, force = true) }
      item(key = "end") { Spacer(Modifier.height(24.dp)) }
    }
  }
}

@Composable
fun ExploreScreen(model: BrowseViewModel, handlers: BrowseHandlers, topBar: @Composable () -> Unit, modifier: Modifier = Modifier) {
  val pages by model.pages.collectAsStateWithLifecycle()
  val state = pages[BrowseTarget.Explore] ?: PageState(loading = true)
  LaunchedEffect(Unit) { model.load(BrowseTarget.Explore) }
  LazyColumn(modifier.fillMaxSize()) {
    item(key = "top") { topBar() }
    pageBody("explore", state, handlers) { model.load(BrowseTarget.Explore, force = true) }
    item(key = "end") { Spacer(Modifier.height(24.dp)) }
  }
}

/** Album, playlist, artist and category pages. */
@Composable
fun BrowsePageScreen(model: BrowseViewModel, target: BrowseTarget.Page, fallbackTitle: String, handlers: BrowseHandlers,
  library: LibraryViewModel, onBack: () -> Unit, modifier: Modifier = Modifier) {
  val pages by model.pages.collectAsStateWithLifecycle()
  val state = pages[target] ?: PageState(loading = true)
  LaunchedEffect(target) { model.load(target) }
  val header = state.page?.header
  val trackList = state.page?.shelves?.firstOrNull { it.isList }
  val songs = remember(trackList) { trackList?.songs().orEmpty() }
  val kind = state.page?.kind
  val isAlbum = kind == CollectionKind.ALBUM
  val listState = rememberLazyListState()
  Column(modifier.fillMaxSize()) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
      IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
      if (header == null || listState.firstVisibleItemIndex > 0) {
        Text(header?.title ?: fallbackTitle, Modifier.weight(1f).padding(horizontal = 8.dp), maxLines = 1,
          overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleLarge)
      }
    }
    LazyColumn(Modifier.fillMaxSize(), state = listState) {
      if (header != null) item(key = "header") {
        CollectionHeader(header, songs, handlers) {
          if ((isAlbum || kind == CollectionKind.PLAYLIST) && trackList?.nextSongs == null) FavoriteSongsButton(songs, library)
        }
      }
      pageBody("page", state, handlers, numberedFirst = isAlbum) { model.load(target, force = true) }
      if (trackList?.nextSongs != null) item(key = "more-songs") {
        if (state.moreFailure != null) Message(sourceError(state.moreFailure), isError = true, onRetry = { model.loadMoreSongs(target) })
        else TextButton(onClick = { model.loadMoreSongs(target) }, enabled = !state.loading, modifier = Modifier.fillMaxWidth()) {
          Text(stringResource(R.string.load_more))
        }
      }
      item(key = "end") { Spacer(Modifier.height(24.dp)) }
    }
  }
}

private fun androidx.compose.foundation.lazy.LazyListScope.pageBody(
  key: String, state: PageState, handlers: BrowseHandlers, numberedFirst: Boolean = false, onRetry: () -> Unit,
) {
  val failure = state.failure
  if (failure != null) item(key = "$key-error") { Message(sourceError(failure), isError = true, onRetry = onRetry) }
  val page = state.page
  if (page != null) {
    shelves(key, page.shelves, handlers, numberedFirst)
    if (page.shelves.isEmpty() && failure == null) item(key = "$key-empty") { Message(stringResource(R.string.page_empty)) }
  } else if (failure == null) item(key = "$key-loading") { Column(Modifier.padding(top = 16.dp)) { LoadingRows() } }
}

@Composable
private fun CollectionHeader(header: BrowseHeader, songs: List<Track>, handlers: BrowseHandlers, favoriteButton: @Composable () -> Unit) {
  val background = MaterialTheme.colorScheme.background
  val tint = rememberArtworkTint(header.artworkUrl, background)
  BoxWithConstraints(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(tint, background)))) {
    val wide = maxWidth >= 520.dp && !header.isArtist
    val cover: @Composable () -> Unit = {
      Artwork(header.artworkUrl, Modifier.padding(top = 8.dp).size(if (wide) 152.dp else 200.dp), RoundedCornerShape(16.dp))
    }
    val details: @Composable () -> Unit = {
      Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (!header.isArtist) Text(header.title, Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp),
          style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        CollectionActions(header, songs, handlers, favoriteButton)
      }
    }
    if (wide) Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
      cover()
      Column(Modifier.weight(1f)) { details() }
    } else Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
      if (header.isArtist) Box(Modifier.fillMaxWidth().heightIn(max = 280.dp).aspectRatio(4f / 3f, matchHeightConstraintsFirst = false)) {
        AsyncImage(header.artworkUrl, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, MaterialTheme.colorScheme.background))))
        Text(header.title, Modifier.align(Alignment.BottomStart).padding(ScreenPadding), style = MaterialTheme.typography.headlineMedium)
      } else cover()
      details()
    }
  }
}

@Composable
private fun CollectionActions(header: BrowseHeader, songs: List<Track>, handlers: BrowseHandlers, favoriteButton: @Composable () -> Unit) {
    listOf(header.subtitle, header.detail).filter { it.isNotBlank() }.forEach {
      Text(it, Modifier.padding(horizontal = 24.dp, vertical = 2.dp), style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
    if (songs.isNotEmpty()) Row(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(24.dp),
      verticalAlignment = Alignment.CenterVertically) {
      FilledTonalIconButton(onClick = { handlers.playList(songs.shuffled(Random.Default), 0) }, modifier = Modifier.size(52.dp)) {
        Icon(painterResource(R.drawable.ic_shuffle), stringResource(R.string.shuffle_all))
      }
      FilledIconButton(onClick = { handlers.playList(songs, 0) }, modifier = Modifier.size(64.dp)) {
        Icon(Icons.Default.PlayArrow, stringResource(R.string.play_all), Modifier.size(32.dp))
      }
      favoriteButton()
    }
}

@Composable
private fun FavoriteSongsButton(songs: List<Track>, library: LibraryViewModel) {
  val state by library.state.collectAsStateWithLifecycle()
  val tracks = remember(songs) { songs.distinctBy { it.sourceId to it.id } }
  val saved = remember(state.library.favorites) { state.library.favorites.map { it.sourceId to it.id }.toSet() }
  val allSaved = tracks.all { (it.sourceId to it.id) in saved }
  FilledTonalIconButton(
    onClick = { library.setFavorites(tracks, !allSaved) },
    enabled = !state.loading && !state.busy && state.error == null,
    modifier = Modifier.size(52.dp),
  ) {
    Icon(if (allSaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
      stringResource(if (allSaved) R.string.unfavorite_loaded_songs else R.string.favorite_loaded_songs, tracks.size))
  }
}
