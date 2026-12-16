package com.hm4uc.pear.app.feature.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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

@Composable
fun PlayerPanel(controller: PlaybackController, modifier: Modifier = Modifier) {
  val state by controller.state.collectAsStateWithLifecycle()
  val track = state.track
  BoxWithConstraints(modifier) {
    val compact = maxHeight < 480.dp
    Column(
      modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Text(stringResource(R.string.now_playing), style = MaterialTheme.typography.titleMedium)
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
      var scrubbing by remember(track.id) { mutableStateOf<Float?>(null) }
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
        TextButton(onClick = { controller.play(track) }) { Text(stringResource(R.string.retry)) }
      } else {
        PlayButton(state, controller, large = true)
      }
      Spacer(Modifier.size(8.dp))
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
  val track = state.track
  val action = {
    if (state.status == PlaybackStatus.ERROR && track != null) controller.play(track)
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
