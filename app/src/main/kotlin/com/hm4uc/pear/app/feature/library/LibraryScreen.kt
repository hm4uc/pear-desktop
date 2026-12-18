package com.hm4uc.pear.app.feature.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hm4uc.pear.app.R
import com.hm4uc.pear.app.feature.common.ChipRow
import com.hm4uc.pear.app.feature.common.MediaRow
import com.hm4uc.pear.app.feature.common.Message
import com.hm4uc.pear.app.feature.common.PlaylistNameDialog
import com.hm4uc.pear.app.feature.common.RowAction
import com.hm4uc.pear.app.feature.common.ScreenPadding
import com.hm4uc.pear.app.feature.common.SongMenuRequest
import com.hm4uc.pear.domain.music.Track
import com.hm4uc.pear.domain.playback.PlaybackController
import kotlin.random.Random

private const val PLAYLISTS = 0
private const val SONGS = 1
private const val DOWNLOADS = 2
private const val HISTORY = 3

private val PlaylistGradient = Brush.linearGradient(listOf(Color(0xFF7B2FF7), Color(0xFF1F9D55)))

@Composable
private fun Tile(color: Color, icon: @Composable () -> Unit) = Tile(Modifier.background(color), icon)

@Composable
private fun Tile(brush: Brush, icon: @Composable () -> Unit) = Tile(Modifier.background(brush), icon)

@Composable
private fun Tile(background: Modifier, icon: @Composable () -> Unit) {
  Box(Modifier.size(48.dp).clip(RoundedCornerShape(4.dp)).then(background), contentAlignment = Alignment.Center) { icon() }
}

@Composable
fun LibraryScreen(
  model: LibraryViewModel,
  playback: PlaybackController,
  onPlay: (Track) -> Unit,
  onMenu: (SongMenuRequest) -> Unit,
  topBar: @Composable () -> Unit,
  downloads: @Composable (header: @Composable () -> Unit, Modifier) -> Unit,
  modifier: Modifier = Modifier,
) {
  val state by model.state.collectAsStateWithLifecycle()
  var tab by rememberSaveable { mutableIntStateOf(PLAYLISTS) }
  var creating by rememberSaveable { mutableStateOf(false) }
  var confirmClearHistory by rememberSaveable { mutableStateOf(false) }
  BackHandler(state.selectedPlaylistId != null) { model.openPlaylist(null) }
  if (state.selectedPlaylistId != null) {
    PlaylistDetail(model, playback, onMenu, modifier)
    return
  }
  fun row(track: Track): @Composable () -> Unit = {
    MediaRow(track.title, track.artist, track.artworkUrl, onClick = { onPlay(track) }, onMore = { onMenu(SongMenuRequest(track)) })
  }
  // The top bar and chips scroll with the list, so short windows keep room for the content.
  val header: @Composable () -> Unit = {
    Column {
      topBar()
      ChipRow(listOf(R.string.playlists, R.string.songs, R.string.downloads, R.string.history).map { stringResource(it) }, tab, { tab = it })
    }
  }
  if (tab == DOWNLOADS) downloads(header, modifier)
  else LazyColumn(modifier.fillMaxSize()) {
    item { header() }
    item {
      Text(stringResource(R.string.library_local), Modifier.padding(horizontal = ScreenPadding, vertical = 12.dp),
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      if (state.loading) CircularProgressIndicator(Modifier.padding(ScreenPadding))
    }
    when (tab) {
      PLAYLISTS -> {
        item {
          MediaRow(stringResource(R.string.new_playlist), "", null, onClick = { creating = true },
            leading = { Tile(MaterialTheme.colorScheme.surfaceContainerHigh) { Icon(Icons.Default.Add, null) } })
        }
        item {
          MediaRow(stringResource(R.string.liked_songs),
            pluralStringResource(R.plurals.playlist_song_count, state.library.favorites.size, state.library.favorites.size), null,
            onClick = { tab = SONGS }, leading = { Tile(PlaylistGradient) { Icon(Icons.Default.Favorite, null, tint = Color.White) } })
        }
        items(state.library.playlists, key = { it.id }) { playlist ->
          MediaRow(playlist.name, pluralStringResource(R.plurals.playlist_song_count, playlist.songCount, playlist.songCount), null,
            onClick = { model.openPlaylist(playlist.id) },
            leading = { Tile(MaterialTheme.colorScheme.surfaceContainerHigh) { Icon(painterResource(R.drawable.ic_queue), null) } })
        }
      }
      SONGS -> {
        if (!state.loading && state.library.favorites.isEmpty()) item { Message(stringResource(R.string.no_favorites)) }
        // The liked list plays as a playlist from the song that was picked.
        itemsIndexed(state.library.favorites, key = { _, it -> "${it.sourceId}:${it.id}" }) { index, track ->
          MediaRow(track.title, track.artist, track.artworkUrl,
            onClick = { playback.setShuffle(false); playback.playQueue(state.library.favorites, index) },
            onMore = { onMenu(SongMenuRequest(track)) })
        }
      }
      HISTORY -> {
        if (!state.loading && state.library.history.isEmpty()) item { Message(stringResource(R.string.no_history)) }
        else item {
          TextButton(onClick = { confirmClearHistory = true }, modifier = Modifier.padding(horizontal = 4.dp)) {
            Text(stringResource(R.string.clear_history))
          }
        }
        items(state.library.history, key = { "${it.track.sourceId}:${it.track.id}" }) { row(it.track)() }
      }
    }
    item { Spacer(Modifier.height(24.dp)) }
  }
  if (creating) PlaylistNameDialog("", { creating = false }) { name ->
    model.createPlaylist(name) { model.openPlaylist(it) }
    creating = false
  }
  if (confirmClearHistory) AlertDialog(
    onDismissRequest = { confirmClearHistory = false }, title = { Text(stringResource(R.string.clear_history)) },
    text = { Text(stringResource(R.string.clear_history_confirm)) },
    confirmButton = { TextButton(onClick = { model.clearHistory(); confirmClearHistory = false }) { Text(stringResource(R.string.delete)) } },
    dismissButton = { TextButton(onClick = { confirmClearHistory = false }) { Text(stringResource(R.string.cancel)) } },
  )
}

@Composable
private fun PlaylistDetail(model: LibraryViewModel, playback: PlaybackController, onMenu: (SongMenuRequest) -> Unit, modifier: Modifier) {
  val state by model.state.collectAsStateWithLifecycle()
  val playlist = state.selectedPlaylist
  val id = state.selectedPlaylistId ?: return
  val entries = playlist?.entries.orEmpty()
  val tracks = entries.map { it.track }
  var renaming by rememberSaveable { mutableStateOf(false) }
  var confirmDelete by rememberSaveable { mutableStateOf(false) }
  var menu by remember { mutableStateOf(false) }
  Column(modifier.fillMaxSize()) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
      IconButton(onClick = { model.openPlaylist(null) }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
      Spacer(Modifier.weight(1f))
      Box {
        IconButton(onClick = { menu = true }, enabled = playlist != null) { Icon(Icons.Default.MoreVert, stringResource(R.string.playlist_actions)) }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
          DropdownMenuItem(text = { Text(stringResource(R.string.rename_playlist)) }, onClick = { menu = false; renaming = true })
          DropdownMenuItem(text = { Text(stringResource(R.string.delete_playlist)) }, onClick = { menu = false; confirmDelete = true })
        }
      }
    }
    LazyColumn(Modifier.fillMaxSize()) {
      item {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
          Box(Modifier.size(180.dp).clip(RoundedCornerShape(12.dp)).background(PlaylistGradient), contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ic_queue), null, Modifier.size(72.dp), tint = Color.White)
          }
          Text(playlist?.summary?.name ?: stringResource(R.string.playlists), Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp),
            style = MaterialTheme.typography.headlineSmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
          Text(stringResource(R.string.local_playlist) + " • " + pluralStringResource(R.plurals.playlist_song_count, tracks.size, tracks.size),
            Modifier.padding(horizontal = 24.dp, vertical = 4.dp), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
          if (tracks.isNotEmpty()) Row(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(onClick = {
              playback.setShuffle(true)
              playback.playQueue(tracks, Random.nextInt(tracks.size))
            }, modifier = Modifier.size(52.dp)) { Icon(painterResource(R.drawable.ic_shuffle), stringResource(R.string.shuffle_all)) }
            FilledIconButton(onClick = {
              playback.setShuffle(false)
              playback.playQueue(tracks)
            }, modifier = Modifier.size(64.dp)) { Icon(Icons.Default.PlayArrow, stringResource(R.string.play_all), Modifier.size(32.dp)) }
          }
          if (playlist != null && entries.isEmpty()) Message(stringResource(R.string.playlist_empty))
        }
      }
      itemsIndexed(entries, key = { _, entry -> entry.id }) { index, entry ->
        val extras = buildList {
          if (index > 0) add(RowAction.MOVE_UP to { model.movePlaylistEntry(id, entry.id, index - 1) })
          if (index < entries.lastIndex) add(RowAction.MOVE_DOWN to { model.movePlaylistEntry(id, entry.id, index + 1) })
          add(RowAction.REMOVE_FROM_PLAYLIST to { model.removeFromPlaylist(id, entry.id) })
        }
        MediaRow(entry.track.title, entry.track.artist, entry.track.artworkUrl,
          onClick = { playback.playQueue(tracks, index) }, onMore = { onMenu(SongMenuRequest(entry.track, extras)) })
      }
      item { Spacer(Modifier.height(24.dp)) }
    }
  }
  if (renaming) PlaylistNameDialog(playlist?.summary?.name.orEmpty(), { renaming = false }) { name ->
    model.renamePlaylist(id, name)
    renaming = false
  }
  if (confirmDelete) AlertDialog(
    onDismissRequest = { confirmDelete = false },
    title = { Text(stringResource(R.string.delete_playlist)) }, text = { Text(stringResource(R.string.delete_playlist_confirm)) },
    confirmButton = { TextButton(onClick = { model.deletePlaylist(id); confirmDelete = false }) { Text(stringResource(R.string.delete)) } },
    dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
  )
}
