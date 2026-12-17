package com.hm4uc.pear.app.feature.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.hm4uc.pear.domain.playback.PlaybackController
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Composable
fun QueuePanel(controller: PlaybackController, modifier: Modifier = Modifier) {
  val queueState = remember(controller) { controller.state.map { it.queue to it.currentEntryId }.distinctUntilChanged() }
  val state by queueState.collectAsStateWithLifecycle(initialValue = controller.state.value.let { it.queue to it.currentEntryId })
  Column(modifier.padding(horizontal = 16.dp)) {
    Text(stringResource(R.string.queue_count, state.first.size), style = MaterialTheme.typography.titleLarge)
    Spacer(Modifier.height(16.dp))
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      if (state.first.isEmpty()) item { Text(stringResource(R.string.queue_empty)) }
      itemsIndexed(state.first, key = { _, entry -> entry.id.value }) { index, entry ->
        var menu by remember(entry.id) { mutableStateOf(false) }
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = if (entry.id == state.second) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
        ) {
          Row(
            Modifier.fillMaxWidth().clickable(onClickLabel = stringResource(R.string.play)) { controller.selectEntry(entry.id) }.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            AsyncImage(entry.track.artworkUrl, null, Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
            Column(Modifier.weight(1f)) {
              Text(entry.track.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
              Text(entry.track.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
            }
            Column {
              IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, stringResource(R.string.queue_actions)) }
              DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                  text = { Text(stringResource(R.string.move_up)) }, enabled = index > 0,
                  onClick = { menu = false; controller.moveEntry(entry.id, index - 1) },
                )
                DropdownMenuItem(
                  text = { Text(stringResource(R.string.move_down)) }, enabled = index < state.first.lastIndex,
                  onClick = { menu = false; controller.moveEntry(entry.id, index + 1) },
                )
                DropdownMenuItem(text = { Text(stringResource(R.string.remove_from_queue)) }, onClick = { menu = false; controller.removeEntry(entry.id) })
              }
            }
          }
        }
      }
      item { Spacer(Modifier.height(24.dp)) }
    }
  }
}
