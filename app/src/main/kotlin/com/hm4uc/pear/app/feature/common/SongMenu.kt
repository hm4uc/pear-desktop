package com.hm4uc.pear.app.feature.common

import android.content.Context
import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hm4uc.pear.app.R
import com.hm4uc.pear.app.feature.library.LibraryViewModel
import com.hm4uc.pear.domain.music.Track

/** Extra menu entries that only make sense where the song is shown. */
enum class RowAction(@param:StringRes val label: Int) {
  MOVE_UP(R.string.move_up), MOVE_DOWN(R.string.move_down), REMOVE_FROM_PLAYLIST(R.string.remove_from_playlist),
}

data class SongMenuRequest(val track: Track, val extras: List<Pair<RowAction, () -> Unit>> = emptyList())

class SongMenuHandlers(
  val startRadio: (Track) -> Unit,
  val playNext: (Track) -> Unit,
  val enqueue: (Track) -> Unit,
  val download: (Track) -> Unit,
  val openArtist: (Track) -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongMenu(request: SongMenuRequest, library: LibraryViewModel, handlers: SongMenuHandlers, onDismiss: () -> Unit) {
  val track = request.track
  val state by library.state.collectAsStateWithLifecycle()
  val favorite = state.library.favorites.any { it.id == track.id && it.sourceId == track.sourceId }
  val context = LocalContext.current
  var picking by remember { mutableStateOf(false) }
  if (picking) {
    PlaylistPicker(track, library, onDismiss)
    return
  }
  fun run(action: () -> Unit) { onDismiss(); action() }
  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
    LazyColumn(Modifier.fillMaxWidth()) {
      item { MediaRow(track.title, track.artist, track.artworkUrl, onClick = onDismiss) }
      item { HorizontalDivider() }
      item { MenuRow(stringResource(R.string.start_radio), R.drawable.ic_radio) { run { handlers.startRadio(track) } } }
      item { MenuRow(stringResource(R.string.play_next), R.drawable.ic_play_next) { run { handlers.playNext(track) } } }
      item { MenuRow(stringResource(R.string.add_to_queue), R.drawable.ic_queue) { run { handlers.enqueue(track) } } }
      item {
        MenuRow(stringResource(if (favorite) R.string.remove_favorite else R.string.add_favorite),
          icon = { Icon(if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null) }) {
          run { library.setFavorite(track, !favorite) }
        }
      }
      item { MenuRow(stringResource(R.string.add_to_playlist), R.drawable.ic_playlist_add) { picking = true } }
      item { MenuRow(stringResource(R.string.download_song), R.drawable.ic_download) { run { handlers.download(track) } } }
      if (track.artist.isNotBlank()) item {
        MenuRow(stringResource(R.string.go_to_artist), icon = { Icon(Icons.Default.Person, null) }) { run { handlers.openArtist(track) } }
      }
      item { MenuRow(stringResource(R.string.share), icon = { Icon(Icons.Default.Share, null) }) { run { shareTrack(context, track) } } }
      items(request.extras) { (action, perform) ->
        MenuRow(stringResource(action.label), icon = {
          Icon(when (action) {
            RowAction.MOVE_UP -> Icons.Default.KeyboardArrowUp
            RowAction.MOVE_DOWN -> Icons.Default.KeyboardArrowDown
            RowAction.REMOVE_FROM_PLAYLIST -> Icons.Default.Delete
          }, null)
        }) { run(perform) }
      }
    }
  }
}

@Composable
private fun MenuRow(label: String, @DrawableRes icon: Int, onClick: () -> Unit) =
  MenuRow(label, { Icon(painterResource(icon), null, Modifier.size(24.dp)) }, onClick)

@Composable
private fun MenuRow(label: String, icon: @Composable () -> Unit, onClick: () -> Unit) {
  Row(Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 52.dp).padding(horizontal = 20.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
    icon()
    Text(label, style = MaterialTheme.typography.bodyLarge)
  }
}

fun shareTrack(context: Context, track: Track) {
  val send = Intent(Intent.ACTION_SEND).setType("text/plain")
    .putExtra(Intent.EXTRA_TEXT, "https://music.youtube.com/watch?v=" + android.net.Uri.encode(track.id))
  context.startActivity(Intent.createChooser(send, null))
}

@Composable
fun PlaylistPicker(track: Track, library: LibraryViewModel, onDismiss: () -> Unit) {
  val state by library.state.collectAsStateWithLifecycle()
  var creating by remember { mutableStateOf(false) }
  if (creating) {
    PlaylistNameDialog("", { creating = false }) { name ->
      library.createPlaylist(name) { id -> library.addToPlaylist(id, track) }
      onDismiss()
    }
  } else AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.add_to_playlist)) },
    text = {
      LazyColumn {
        if (state.library.playlists.isEmpty()) item { Text(stringResource(R.string.no_playlists)) }
        items(state.library.playlists, key = { it.id }) { playlist ->
          TextButton(onClick = { library.addToPlaylist(playlist.id, track); onDismiss() }, modifier = Modifier.fillMaxWidth()) { Text(playlist.name) }
        }
      }
    },
    confirmButton = { TextButton(onClick = { creating = true }) { Text(stringResource(R.string.create_playlist)) } },
    dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
  )
}

@Composable
fun PlaylistNameDialog(initial: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
  var name by remember { mutableStateOf(initial) }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(if (initial.isEmpty()) R.string.create_playlist else R.string.rename_playlist)) },
    text = { OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.playlist_name)) }, singleLine = true, isError = name.length > 120) },
    confirmButton = { TextButton(onClick = { onConfirm(name.trim()) }, enabled = name.isNotBlank() && name.trim().length <= 120) { Text(stringResource(R.string.save)) } },
    dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
  )
}
