package com.hm4uc.pear.app.feature.search

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hm4uc.pear.app.R
import com.hm4uc.pear.app.feature.library.LibraryError
import com.hm4uc.pear.app.feature.library.LibraryScreen
import com.hm4uc.pear.app.feature.library.LibraryTrackRow
import com.hm4uc.pear.app.feature.library.LibraryViewModel
import com.hm4uc.pear.app.feature.player.MiniPlayer
import com.hm4uc.pear.app.feature.player.PlayerPanel
import com.hm4uc.pear.app.feature.player.LyricsViewModel
import com.hm4uc.pear.app.feature.settings.PreferencesViewModel
import com.hm4uc.pear.app.feature.settings.SettingsScreen
import com.hm4uc.pear.app.feature.downloads.DownloadsViewModel
import com.hm4uc.pear.app.feature.downloads.DownloadsScreen
import com.hm4uc.pear.domain.music.SourceFailure
import com.hm4uc.pear.domain.music.Track
import com.hm4uc.pear.domain.playback.PlaybackController
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private enum class Destination(val label: Int, val icon: ImageVector) {
  SEARCH(R.string.search_tab, Icons.Default.Search),
  LIBRARY(R.string.library, Icons.Default.Favorite),
  DOWNLOADS(R.string.downloads, Icons.AutoMirrored.Filled.List),
  SETTINGS(R.string.settings, Icons.Default.Settings),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicScreen(model: SearchViewModel, playback: PlaybackController, library: LibraryViewModel, preferences: PreferencesViewModel, lyrics: LyricsViewModel,
  downloads: DownloadsViewModel, onDownload: (Track) -> Unit) {
  var expanded by rememberSaveable { mutableStateOf(false) }
  var destination by rememberSaveable { mutableStateOf(Destination.SEARCH) }
  val snackbars = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val context = LocalContext.current
  val downloadError by downloads.actionError.collectAsStateWithLifecycle()
  val enqueue: (Track) -> Unit = { track ->
    val id = playback.enqueue(track)
    scope.launch {
      val added = withTimeoutOrNull(10_000) { playback.state.first { it.queue.any { entry -> entry.id == id } } } != null
      snackbars.showSnackbar(context.getString(if (added) R.string.queued else R.string.queue_failed))
    }
  }
  BackHandler(destination != Destination.SEARCH) { destination = Destination.SEARCH }
  Surface(Modifier.fillMaxSize()) {
    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
      val rail = maxWidth >= 600.dp
      val playerPane = maxWidth >= 840.dp
      val showNavigationLabels = LocalDensity.current.fontScale <= 1.3f
      Row(Modifier.fillMaxSize()) {
        if (rail) NavigationRail(Modifier.verticalScroll(rememberScrollState())) {
          Destination.entries.forEach { item ->
            NavigationRailItem(selected = destination == item, onClick = { destination = item },
              icon = { Icon(item.icon, if (showNavigationLabels) null else stringResource(item.label)) },
              label = if (showNavigationLabels) { { Text(stringResource(item.label), maxLines = 1, overflow = TextOverflow.Ellipsis) } } else null)
          }
        }
        Column(Modifier.weight(1f).fillMaxHeight()) {
          LibraryErrorBanner(library)
          if (downloadError) Row(Modifier.fillMaxWidth().padding(12.dp)) {
            Text(stringResource(R.string.download_error), Modifier.weight(1f), color = MaterialTheme.colorScheme.error)
            TextButton(onClick = downloads::dismissError) { Text(stringResource(R.string.dismiss)) }
          }
          AppContent(destination, model, library, preferences, downloads, playback, enqueue, onDownload, Modifier.weight(1f))
          if (!playerPane) MiniPlayer(playback) { expanded = true }
          if (!rail) NavigationBar {
            Destination.entries.forEach { item ->
              NavigationBarItem(selected = destination == item, onClick = { destination = item },
                icon = { Icon(item.icon, if (showNavigationLabels) null else stringResource(item.label)) },
                label = if (showNavigationLabels) { { Text(stringResource(item.label), maxLines = 1, overflow = TextOverflow.Ellipsis) } } else null)
            }
          }
        }
        if (playerPane) PlayerPanel(playback, lyrics, Modifier.width(360.dp).fillMaxHeight())
      }
      SnackbarHost(snackbars, Modifier.align(Alignment.BottomCenter).padding(bottom = if (playerPane) 16.dp else if (rail) 88.dp else 160.dp))
      if (expanded && !playerPane) {
        ModalBottomSheet(onDismissRequest = { expanded = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
          PlayerPanel(playback, lyrics, Modifier.fillMaxWidth().fillMaxHeight(0.9f))
        }
      }
    }
  }
}

@Composable
private fun AppContent(
  destination: Destination, search: SearchViewModel, library: LibraryViewModel, preferences: PreferencesViewModel, downloads: DownloadsViewModel,
  playback: PlaybackController, onEnqueue: (Track) -> Unit, onDownload: (Track) -> Unit, modifier: Modifier,
) {
  when (destination) {
    Destination.SEARCH -> SearchContent(search, library, playback::play, onEnqueue, onDownload, modifier)
    Destination.LIBRARY -> LibraryScreen(library, playback, onEnqueue, onDownload, modifier)
    Destination.DOWNLOADS -> DownloadsScreen(downloads, playback::play, modifier)
    Destination.SETTINGS -> SettingsScreen(preferences, modifier)
  }
}

@Composable
private fun LibraryErrorBanner(model: LibraryViewModel) {
  val state by model.state.collectAsStateWithLifecycle()
  if (state.error != null) Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
    Text(stringResource(if (state.error == LibraryError.INVALID_NAME) R.string.playlist_name_error else R.string.library_error),
      Modifier.weight(1f), color = MaterialTheme.colorScheme.error)
    TextButton(onClick = model::dismissError) { Text(stringResource(R.string.dismiss)) }
  }
}

@Composable
private fun SearchContent(model: SearchViewModel, library: LibraryViewModel, onPlay: (Track) -> Unit, onEnqueue: (Track) -> Unit, onDownload: (Track) -> Unit, modifier: Modifier) {
  val state by model.state.collectAsStateWithLifecycle()
  val keyboard = LocalSoftwareKeyboardController.current
  LazyColumn(modifier.fillMaxSize().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
    item(key = "search-input") {
      Spacer(Modifier.height(20.dp))
      Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
      Spacer(Modifier.height(16.dp))
      OutlinedTextField(
        value = state.query, onValueChange = model::updateQuery, modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.search_hint)) },
        leadingIcon = { Icon(Icons.Default.Search, null) },
        trailingIcon = {
          if (state.query.isNotEmpty()) IconButton(onClick = { model.updateQuery("") }) { Icon(Icons.Default.Clear, stringResource(R.string.clear_search)) }
        },
        singleLine = true, shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { model.searchNow(); keyboard?.hide() }),
      )
      Spacer(Modifier.height(16.dp))
    }
    if (state.isLoading) {
      items(6) {
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          Surface(Modifier.size(48.dp), shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest) {}
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(Modifier.fillMaxWidth(0.7f).height(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest) {}
            Surface(Modifier.fillMaxWidth(0.45f).height(12.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest) {}
          }
        }
      }
    } else if (state.failure != null) {
      item {
        Text(sourceError(state.failure!!), color = MaterialTheme.colorScheme.error)
        TextButton(onClick = model::searchNow) { Text(stringResource(R.string.retry)) }
      }
    } else if (state.tracks.isEmpty()) {
      item { Text(stringResource(if (state.hasSearched) R.string.search_empty else R.string.search_intro),
        style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
    items(state.tracks, key = { it.sourceId + ":" + it.id }) { LibraryTrackRow(it, library, onPlay, onEnqueue, onDownload) }
    state.pageFailure?.let { failure -> item { Text(sourceError(failure), color = MaterialTheme.colorScheme.error) } }
    if (state.isLoadingMore) item { CircularProgressIndicator(Modifier.padding(16.dp).size(24.dp), strokeWidth = 2.dp) }
    else if (state.nextCursor != null) item { TextButton(onClick = model::loadMore, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.load_more)) } }
    item { Spacer(Modifier.height(16.dp)) }
  }
}

@Composable
private fun sourceError(failure: SourceFailure): String = stringResource(when (failure) {
  SourceFailure.NETWORK -> R.string.error_network
  SourceFailure.AUTHENTICATION_REQUIRED -> R.string.error_auth
  SourceFailure.RATE_LIMITED -> R.string.error_rate_limit
  SourceFailure.INVALID_REQUEST -> R.string.error_request
  SourceFailure.UNAVAILABLE, SourceFailure.UNSUPPORTED -> R.string.error_unavailable
  SourceFailure.INVALID_RESPONSE -> R.string.error_source
})
