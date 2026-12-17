package com.hm4uc.pear.app.feature.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.hm4uc.pear.app.R
import com.hm4uc.pear.domain.playback.PlaybackController
import com.hm4uc.pear.domain.playback.PlaybackSnapshot
import com.hm4uc.pear.domain.playback.PlaybackStatus
import com.hm4uc.pear.domain.playback.RepeatMode

@Composable
fun MiniPlayer(controller: PlaybackController, onExpand: () -> Unit) {
  val state by controller.state.collectAsStateWithLifecycle()
  val track = state.track ?: return
  Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, tonalElevation = 2.dp) {
    Row(
      modifier = Modifier.fillMaxWidth().clickable(onClickLabel = stringResource(R.string.open_player), onClick = onExpand).padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      AsyncImage(track.artworkUrl, null, Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
      Column(Modifier.weight(1f)) {
        Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
        Text(track.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
      }
      if (state.status == PlaybackStatus.CONNECTING || state.status == PlaybackStatus.BUFFERING) {
        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
      }
      PlayButton(state, controller, large = false)
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlayerPanel(controller: PlaybackController, lyrics: LyricsViewModel, modifier: Modifier = Modifier) {
  val state by controller.state.collectAsStateWithLifecycle()
  val track = state.track
  var queueOpen by rememberSaveable { mutableStateOf(false) }
  var lyricsOpen by rememberSaveable { mutableStateOf(false) }
  var audioOpen by rememberSaveable { mutableStateOf(false) }
  BoxWithConstraints(modifier) {
    val compact = maxHeight < 480.dp
    Column(
      modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Text(stringResource(R.string.now_playing), style = MaterialTheme.typography.titleMedium)
      if (state.persistenceError) Text(stringResource(R.string.session_storage_error), color = MaterialTheme.colorScheme.error)
      if (track == null) {
        Text(stringResource(R.string.player_empty), style = MaterialTheme.typography.bodyLarge)
        return@Column
      }
      if (!compact) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest) {
          AsyncImage(
            track.artworkUrl, null,
            Modifier.widthIn(max = 360.dp).fillMaxWidth().aspectRatio(1f),
            contentScale = ContentScale.Crop,
          )
        }
      }
      Text(track.title, style = MaterialTheme.typography.headlineSmall)
      Text(track.artist, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
      var scrubbing by remember(state.currentEntryId) { mutableStateOf<Float?>(null) }
      val duration = state.durationMs.coerceAtLeast(1).toFloat()
      val seekLabel = stringResource(R.string.seek)
      Column(Modifier.fillMaxWidth()) {
        Slider(
          modifier = Modifier.semantics { contentDescription = seekLabel },
          value = (scrubbing ?: state.positionMs.toFloat()).coerceIn(0f, duration),
          onValueChange = { scrubbing = it },
          onValueChangeFinished = {
            scrubbing?.let { controller.seekTo(it.toLong()) }
            scrubbing = null
          },
          valueRange = 0f..duration,
          enabled = state.canSeek && state.durationMs > 0,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text(formatTime((scrubbing ?: state.positionMs.toFloat()).toLong()), style = MaterialTheme.typography.bodySmall)
          Text(formatTime(state.durationMs), style = MaterialTheme.typography.bodySmall)
        }
      }
      if (state.status == PlaybackStatus.CONNECTING || state.status == PlaybackStatus.BUFFERING) {
        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
      }
      if (state.status == PlaybackStatus.ERROR) {
        Text(stringResource(R.string.playback_failed), color = MaterialTheme.colorScheme.error)
        TextButton(onClick = controller::retry) { Text(stringResource(R.string.retry)) }
      } else {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
          IconButton(onClick = controller::previous, enabled = state.canGoPrevious) { Icon(painterResource(R.drawable.ic_skip_previous), stringResource(R.string.previous_song)) }
          PlayButton(state, controller, large = true)
          IconButton(onClick = controller::next, enabled = state.canGoNext) { Icon(painterResource(R.drawable.ic_skip_next), stringResource(R.string.next_song)) }
        }
      }
      FlowRow(horizontalArrangement = Arrangement.Center, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        IconButton(onClick = { controller.setShuffle(!state.shuffle) }) {
          Icon(painterResource(R.drawable.ic_shuffle), stringResource(if (state.shuffle) R.string.shuffle_on else R.string.shuffle_off),
            tint = if (state.shuffle) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
        }
        TextButton(onClick = { controller.setRepeatMode(when (state.repeatMode) {
          RepeatMode.OFF -> RepeatMode.ALL
          RepeatMode.ALL -> RepeatMode.ONE
          RepeatMode.ONE -> RepeatMode.OFF
        }) }) {
          Text(stringResource(when (state.repeatMode) {
            RepeatMode.OFF -> R.string.repeat_off
            RepeatMode.ALL -> R.string.repeat_all
            RepeatMode.ONE -> R.string.repeat_one
          }))
        }
        TextButton(onClick = { queueOpen = true }) { Text(stringResource(R.string.queue_count, state.queue.size)) }
        TextButton(onClick = { lyricsOpen = true }) { Text(stringResource(R.string.lyrics)) }
        TextButton(onClick = { audioOpen = true }) { Text(stringResource(R.string.audio_settings)) }
      }
      Spacer(Modifier.size(8.dp))
    }
  }
  if (queueOpen) {
    ModalBottomSheet(onDismissRequest = { queueOpen = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
      QueuePanel(controller, Modifier.fillMaxWidth().fillMaxHeight(0.85f))
    }
  }
  if (lyricsOpen) {
    ModalBottomSheet(onDismissRequest = { lyricsOpen = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
      LyricsPanel(controller, lyrics, Modifier.fillMaxWidth().fillMaxHeight(0.9f))
    }
  }
  if (audioOpen) {
    ModalBottomSheet(onDismissRequest = { audioOpen = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
      AudioSettingsPanel(controller, Modifier.fillMaxWidth().fillMaxHeight(0.85f))
    }
  }
}

@Composable
private fun PlayButton(state: PlaybackSnapshot, controller: PlaybackController, large: Boolean) {
  val label = stringResource(when {
    state.status == PlaybackStatus.ERROR -> R.string.retry
    state.playWhenReady -> R.string.pause
    else -> R.string.play
  })
  val action = {
    if (state.status == PlaybackStatus.ERROR) controller.retry()
    else if (state.playWhenReady) controller.pause() else controller.resume()
  }
  val icon: @Composable () -> Unit = {
    if (state.playWhenReady && state.status != PlaybackStatus.ERROR) Icon(painterResource(R.drawable.ic_pause), label)
    else Icon(Icons.Default.PlayArrow, label)
  }
  if (large) FilledIconButton(onClick = action, modifier = Modifier.size(64.dp), content = icon)
  else IconButton(onClick = action, modifier = Modifier.size(48.dp), content = icon)
}

private fun formatTime(milliseconds: Long): String {
  val seconds = milliseconds.coerceAtLeast(0) / 1000
  return "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
}
