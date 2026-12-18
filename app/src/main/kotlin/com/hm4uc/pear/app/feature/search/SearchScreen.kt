package com.hm4uc.pear.app.feature.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hm4uc.pear.app.R
import com.hm4uc.pear.app.feature.browse.BrowseHandlers
import com.hm4uc.pear.app.feature.browse.BrowseViewModel
import com.hm4uc.pear.app.feature.browse.shelves
import com.hm4uc.pear.app.feature.common.ChipRow
import com.hm4uc.pear.app.feature.common.LoadingRows
import com.hm4uc.pear.app.feature.common.MediaRow
import com.hm4uc.pear.app.feature.common.Message
import com.hm4uc.pear.app.feature.common.ScreenPadding
import com.hm4uc.pear.app.feature.common.sourceError
import com.hm4uc.pear.domain.music.SearchKind

/** Typing shows suggestions; submitting shows results grouped by kind. */
@Composable
fun SearchScreen(model: SearchViewModel, browse: BrowseViewModel, handlers: BrowseHandlers, onBack: () -> Unit, modifier: Modifier = Modifier) {
  val state by model.state.collectAsStateWithLifecycle()
  val suggestions by browse.suggestions.collectAsStateWithLifecycle()
  val found by browse.found.collectAsStateWithLifecycle()
  var submitted by rememberSaveable { mutableStateOf(false) }
  var tab by rememberSaveable { mutableIntStateOf(0) }
  val kind = SearchKind.entries.getOrNull(tab - 1)
  val keyboard = LocalSoftwareKeyboardController.current
  val fieldTouches = remember { MutableInteractionSource() }
  val focus = remember { FocusRequester() }
  fun submit(query: String) {
    if (query.isBlank()) return
    model.updateQuery(query)
    model.searchNow()
    submitted = true
    // Focus stays in the field: clearing it would hand a hardware Enter to the Back button.
    keyboard?.hide()
  }
  LaunchedEffect(Unit) { if (!submitted) focus.requestFocus() }
  // Tapping the field again goes back to suggestions.
  LaunchedEffect(fieldTouches) { fieldTouches.interactions.collect { if (it is PressInteraction.Release) submitted = false } }
  LaunchedEffect(state.query, submitted) { if (!submitted) browse.suggest(state.query) }
  LaunchedEffect(submitted, kind, state.query) { if (submitted && kind != null) browse.find(state.query, kind) }
  Column(modifier.fillMaxSize()) {
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
      IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
      TextField(
        value = state.query,
        onValueChange = { submitted = false; model.updateQuery(it) },
        modifier = Modifier.weight(1f).focusRequester(focus),
        interactionSource = fieldTouches,
        placeholder = { Text(stringResource(R.string.search_hint), maxLines = 1) },
        trailingIcon = {
          if (state.query.isNotEmpty()) IconButton(onClick = { model.updateQuery(""); submitted = false; focus.requestFocus() }) {
            Icon(Icons.Default.Clear, stringResource(R.string.clear_search))
          }
        },
        singleLine = true, shape = CircleShape,
        colors = TextFieldDefaults.colors(
          focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
          unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
          focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { submit(state.query) }),
      )
    }
    if (!submitted) {
      LazyColumn(Modifier.fillMaxSize()) {
        items(suggestions) { suggestion ->
          Row(Modifier.fillMaxWidth().clickable { submit(suggestion) }.heightIn(min = 52.dp).padding(horizontal = ScreenPadding, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(suggestion, style = MaterialTheme.typography.bodyLarge)
          }
        }
      }
    } else {
      ChipRow(listOf(R.string.songs, R.string.albums, R.string.artists, R.string.playlists).map { stringResource(it) }, tab, { tab = it })
      LazyColumn(Modifier.fillMaxSize()) {
        if (kind == null) songResults(state, model, handlers)
        else {
          val failure = found.failure
          val page = found.page
          if (failure != null) item { Message(sourceError(failure), isError = true, onRetry = { browse.find(state.query, kind, force = true) }) }
          else if (page == null) item { Column(Modifier.padding(top = 16.dp)) { LoadingRows() } }
          else {
            if (page.shelves.isEmpty()) item { Message(stringResource(R.string.search_empty)) }
            shelves("found", page.shelves, handlers)
          }
        }
        item { Spacer(Modifier.height(24.dp)) }
      }
    }
  }
}

private fun androidx.compose.foundation.lazy.LazyListScope.songResults(state: SearchUiState, model: SearchViewModel, handlers: BrowseHandlers) {
  val failure = state.failure
  if (state.isLoading) item { Column(Modifier.padding(top = 16.dp)) { LoadingRows() } }
  else if (failure != null) item { Message(sourceError(failure), isError = true, onRetry = model::searchNow) }
  else if (state.tracks.isEmpty() && state.hasSearched) item { Message(stringResource(R.string.search_empty)) }
  items(state.tracks, key = { it.sourceId + ":" + it.id }) { track ->
    MediaRow(track.title, track.artist, track.artworkUrl, onClick = { handlers.playSong(track) }, onMore = { handlers.menu(track) })
  }
  state.pageFailure?.let { page -> item { Message(sourceError(page), isError = true) } }
  if (state.isLoadingMore) item { Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
    CircularProgressIndicator(Modifier.padding(16.dp).size(24.dp), strokeWidth = 2.dp)
  } }
  else if (state.nextCursor != null) item { TextButton(onClick = model::loadMore, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.load_more)) } }
}
