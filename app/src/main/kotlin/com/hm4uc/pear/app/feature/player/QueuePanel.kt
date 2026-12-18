package com.hm4uc.pear.app.feature.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hm4uc.pear.app.R
import com.hm4uc.pear.app.feature.common.MediaRow
import com.hm4uc.pear.app.feature.common.Message
import com.hm4uc.pear.app.feature.common.ScreenPadding
import com.hm4uc.pear.app.feature.settings.PreferencesViewModel
import com.hm4uc.pear.domain.playback.PlaybackController
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Composable
fun QueuePanel(controller: PlaybackController, preferences: PreferencesViewModel, modifier: Modifier = Modifier) {
  val queueState = remember(controller) { controller.state.map { it.queue to it.currentEntryId }.distinctUntilChanged() }
  val state by queueState.collectAsStateWithLifecycle(initialValue = controller.state.value.let { it.queue to it.currentEntryId })
  val settings by preferences.state.collectAsStateWithLifecycle()
  val list = rememberLazyListState()
  LaunchedEffect(Unit) {
    val current = state.first.indexOfFirst { it.id == state.second }
    if (current > 0) list.scrollToItem(current)
  }
  Column(modifier) {
    Row(
      Modifier.fillMaxWidth()
        .toggleable(settings.preferences.autoplay, enabled = !settings.saving, role = Role.Switch, onValueChange = preferences::setAutoplay)
        .heightIn(min = 56.dp).padding(horizontal = ScreenPadding, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Column(Modifier.weight(1f)) {
        Text(stringResource(R.string.queue_count, state.first.size), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.autoplay), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Switch(settings.preferences.autoplay, onCheckedChange = null, enabled = !settings.saving)
    }
    LazyColumn(state = list) {
      if (state.first.isEmpty()) item { Message(stringResource(R.string.queue_empty)) }
      itemsIndexed(state.first, key = { _, entry -> entry.id.value }) { index, entry ->
        var menu by remember(entry.id) { mutableStateOf(false) }
        MediaRow(
          entry.track.title, entry.track.artist, entry.track.artworkUrl,
          onClick = { controller.selectEntry(entry.id) }, highlighted = entry.id == state.second,
          trailing = {
            Box {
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
          },
        )
      }
      item { Spacer(Modifier.height(24.dp)) }
    }
  }
}
