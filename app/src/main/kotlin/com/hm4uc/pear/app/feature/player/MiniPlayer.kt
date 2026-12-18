package com.hm4uc.pear.app.feature.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hm4uc.pear.app.R
import com.hm4uc.pear.app.designsystem.PlaybackRed
import com.hm4uc.pear.app.feature.common.Artwork
import com.hm4uc.pear.domain.playback.PlaybackController
import com.hm4uc.pear.domain.playback.PlaybackStatus

@Composable
fun MiniPlayer(controller: PlaybackController, compact: Boolean, onExpand: () -> Unit) {
  val state by controller.state.collectAsStateWithLifecycle()
  val track = state.track ?: return
  Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
    Column(Modifier.pointerInput(Unit) {
      var dragged = 0f
      detectVerticalDragGestures(onDragStart = { dragged = 0f }, onDragEnd = { if (dragged < -40.dp.toPx()) onExpand() }) { _, amount -> dragged += amount }
    }.clickable(onClickLabel = stringResource(R.string.open_player), onClick = onExpand)) {
      LinearProgressIndicator(
        progress = { if (state.durationMs > 0) (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f },
        modifier = Modifier.fillMaxWidth().height(2.dp), color = PlaybackRed,
        trackColor = MaterialTheme.colorScheme.outlineVariant, gapSize = 0.dp, drawStopIndicator = {},
      )
      Row(
        Modifier.fillMaxWidth().heightIn(min = if (compact) 52.dp else 60.dp).padding(start = 12.dp, end = 4.dp, top = if (compact) 2.dp else 6.dp, bottom = if (compact) 2.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Artwork(track.artworkUrl, Modifier.size(44.dp))
        Column(Modifier.weight(1f)) {
          Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
          if (!compact) Text(track.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (state.status == PlaybackStatus.CONNECTING || state.status == PlaybackStatus.BUFFERING) {
          CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        }
        PlayButton(state, controller, large = false)
        IconButton(onClick = controller::next, enabled = state.canGoNext, modifier = Modifier.size(48.dp)) {
          Icon(painterResource(R.drawable.ic_skip_next), stringResource(R.string.next_song))
        }
      }
    }
  }
}
