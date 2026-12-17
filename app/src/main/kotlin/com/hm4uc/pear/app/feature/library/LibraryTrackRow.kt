package com.hm4uc.pear.app.feature.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.hm4uc.pear.app.R
import com.hm4uc.pear.domain.music.Track

@Composable
fun LibraryTrackRow(
  track: Track,
  library: LibraryViewModel,
  onPlay: (Track) -> Unit,
  onEnqueue: (Track) -> Unit,
  onDownload: (Track) -> Unit,
  onRemove: (() -> Unit)? = null,
  onMoveUp: (() -> Unit)? = null,
  onMoveDown: (() -> Unit)? = null,
) {
  val state by library.state.collectAsStateWithLifecycle()
  val favorite = state.library.favorites.any { it.id == track.id && it.sourceId == track.sourceId }
  var menu by remember(track.id, track.sourceId) { mutableStateOf(false) }
  var playlistPicker by remember { mutableStateOf(false) }
  Column {
    Row(
      Modifier.fillMaxWidth().clickable(onClickLabel = stringResource(R.string.play)) { onPlay(track) }.padding(vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      AsyncImage(track.artworkUrl, null, Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
      Column(Modifier.weight(1f)) {
        Text(track.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
        Text(track.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      IconButton(onClick = { onPlay(track) }) { Icon(Icons.Default.PlayArrow, stringResource(R.string.play)) }
      Column {
        IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, stringResource(R.string.song_actions)) }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
          DropdownMenuItem(text = { Text(stringResource(R.string.add_to_queue)) }, onClick = { menu = false; onEnqueue(track) })
          DropdownMenuItem(
            text = { Text(stringResource(if (favorite) R.string.remove_favorite else R.string.add_favorite)) }, enabled = !state.busy,
            onClick = { menu = false; library.setFavorite(track, !favorite) },
          )
          DropdownMenuItem(text = { Text(stringResource(R.string.add_to_playlist)) }, onClick = { menu = false; playlistPicker = true })
          DropdownMenuItem(text = { Text(stringResource(R.string.download_song)) }, onClick = { menu = false; onDownload(track) })
          if (onMoveUp != null) DropdownMenuItem(text = { Text(stringResource(R.string.move_up)) }, onClick = { menu = false; onMoveUp() })
          if (onMoveDown != null) DropdownMenuItem(text = { Text(stringResource(R.string.move_down)) }, onClick = { menu = false; onMoveDown() })
          if (onRemove != null) DropdownMenuItem(text = { Text(stringResource(R.string.remove_from_playlist)) }, onClick = { menu = false; onRemove() })
        }
      }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
  }
  if (playlistPicker) PlaylistPicker(track, library) { playlistPicker = false }
}

@Composable
private fun PlaylistPicker(track: Track, library: LibraryViewModel, onDismiss: () -> Unit) {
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
