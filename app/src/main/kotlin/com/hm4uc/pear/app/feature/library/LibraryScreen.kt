package com.hm4uc.pear.app.feature.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hm4uc.pear.app.R
import com.hm4uc.pear.domain.music.Track
import com.hm4uc.pear.domain.playback.PlaybackController
import kotlin.random.Random

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryScreen(model: LibraryViewModel, playback: PlaybackController, onEnqueue: (Track) -> Unit, onDownload: (Track) -> Unit, modifier: Modifier = Modifier) {
  val state by model.state.collectAsStateWithLifecycle()
  var selectedTab by rememberSaveable { mutableIntStateOf(0) }
  var nameDialog by rememberSaveable { mutableStateOf<String?>(null) }
  var confirmDelete by rememberSaveable { mutableStateOf(false) }
  var confirmClearHistory by rememberSaveable { mutableStateOf(false) }
  val playlist = state.selectedPlaylist
  BackHandler(state.selectedPlaylistId != null) { model.openPlaylist(null) }
  Column(modifier.fillMaxSize().padding(horizontal = 20.dp)) {
    if (state.selectedPlaylistId != null) {
      LazyColumn(Modifier.fillMaxSize()) {
        item {
          TextButton(onClick = { model.openPlaylist(null) }) { Text(stringResource(R.string.back_to_library)) }
          Text(playlist?.summary?.name ?: stringResource(R.string.playlists), style = MaterialTheme.typography.headlineMedium)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = {
              playback.setShuffle(false)
              playback.playQueue(playlist!!.entries.map { it.track })
            }, enabled = !playlist?.entries.isNullOrEmpty()) { Text(stringResource(R.string.play_all)) }
            TextButton(onClick = {
              playback.setShuffle(true)
              playback.playQueue(playlist!!.entries.map { it.track }, Random.nextInt(playlist.entries.size))
            }, enabled = !playlist?.entries.isNullOrEmpty()) { Text(stringResource(R.string.shuffle_all)) }
            TextButton(onClick = { nameDialog = playlist?.summary?.name }, enabled = playlist != null) { Text(stringResource(R.string.rename_playlist)) }
            TextButton(onClick = { confirmDelete = true }, enabled = playlist != null) { Text(stringResource(R.string.delete_playlist)) }
          }
          if (playlist?.entries?.isEmpty() == true) Text(stringResource(R.string.playlist_empty))
        }
        itemsIndexed(playlist?.entries.orEmpty(), key = { _, entry -> entry.id }) { index, entry ->
          val id = state.selectedPlaylistId!!
          LibraryTrackRow(entry.track, model, { playback.playQueue(playlist!!.entries.map { it.track }, index) }, onEnqueue, onDownload,
            onRemove = { model.removeFromPlaylist(id, entry.id) },
            onMoveUp = if (index > 0) ({ model.movePlaylistEntry(id, entry.id, index - 1) }) else null,
            onMoveDown = if (index < playlist!!.entries.lastIndex) ({ model.movePlaylistEntry(id, entry.id, index + 1) }) else null,
          )
        }
      }
    } else {
      ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 0.dp) {
        listOf(R.string.favorites, R.string.playlists, R.string.history).forEachIndexed { index, label ->
          Tab(selected = selectedTab == index, onClick = { selectedTab = index }, text = { Text(stringResource(label)) })
        }
      }
      LazyColumn(Modifier.fillMaxSize()) {
        item {
          Spacer(Modifier.height(16.dp))
          Text(stringResource(R.string.library_local), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Spacer(Modifier.height(8.dp))
          if (state.loading) CircularProgressIndicator()
        }
        when (selectedTab) {
          0 -> {
            if (!state.loading && state.library.favorites.isEmpty()) item { Text(stringResource(R.string.no_favorites)) }
            items(state.library.favorites, key = { "${it.sourceId}:${it.id}" }) { LibraryTrackRow(it, model, playback::play, onEnqueue, onDownload) }
          }
          1 -> {
            item { TextButton(onClick = { nameDialog = "" }) { Text(stringResource(R.string.create_playlist)) } }
            if (!state.loading && state.library.playlists.isEmpty()) item { Text(stringResource(R.string.no_playlists)) }
            items(state.library.playlists, key = { it.id }) { item ->
              Column(Modifier.fillMaxWidth().clickable { model.openPlaylist(item.id) }.padding(vertical = 16.dp)) {
                Text(item.name, style = MaterialTheme.typography.titleMedium)
                Text(pluralStringResource(R.plurals.playlist_song_count, item.songCount, item.songCount), style = MaterialTheme.typography.bodySmall)
              }
            }
          }
          else -> {
            item { TextButton(onClick = { confirmClearHistory = true }, enabled = state.library.history.isNotEmpty()) { Text(stringResource(R.string.clear_history)) } }
            if (!state.loading && state.library.history.isEmpty()) item { Text(stringResource(R.string.no_history)) }
            items(state.library.history, key = { "${it.track.sourceId}:${it.track.id}" }) { LibraryTrackRow(it.track, model, playback::play, onEnqueue, onDownload) }
          }
        }
        item { Spacer(Modifier.height(24.dp)) }
      }
    }
  }
  nameDialog?.let { initial -> PlaylistNameDialog(initial, { nameDialog = null }) { name ->
    val id = state.selectedPlaylistId
    if (id == null) model.createPlaylist(name) { model.openPlaylist(it) } else model.renamePlaylist(id, name)
    nameDialog = null
  } }
  if (confirmDelete) AlertDialog(
    onDismissRequest = { confirmDelete = false },
    title = { Text(stringResource(R.string.delete_playlist)) }, text = { Text(stringResource(R.string.delete_playlist_confirm)) },
    confirmButton = { TextButton(onClick = { state.selectedPlaylistId?.let(model::deletePlaylist); confirmDelete = false }) { Text(stringResource(R.string.delete)) } },
    dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
  )
  if (confirmClearHistory) AlertDialog(
    onDismissRequest = { confirmClearHistory = false }, title = { Text(stringResource(R.string.clear_history)) },
    text = { Text(stringResource(R.string.clear_history_confirm)) },
    confirmButton = { TextButton(onClick = { model.clearHistory(); confirmClearHistory = false }) { Text(stringResource(R.string.delete)) } },
    dismissButton = { TextButton(onClick = { confirmClearHistory = false }) { Text(stringResource(R.string.cancel)) } },
  )
}
