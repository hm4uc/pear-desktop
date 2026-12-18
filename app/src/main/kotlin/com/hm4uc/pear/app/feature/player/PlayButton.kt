package com.hm4uc.pear.app.feature.player

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hm4uc.pear.app.R
import com.hm4uc.pear.domain.playback.PlaybackController
import com.hm4uc.pear.domain.playback.PlaybackSnapshot
import com.hm4uc.pear.domain.playback.PlaybackStatus

@Composable
fun PlayButton(state: PlaybackSnapshot, controller: PlaybackController, large: Boolean) {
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
    val size = if (large) Modifier.size(36.dp) else Modifier.size(28.dp)
    if (state.playWhenReady && state.status != PlaybackStatus.ERROR) Icon(painterResource(R.drawable.ic_pause), label, size)
    else Icon(Icons.Default.PlayArrow, label, size)
  }
  if (large) FilledIconButton(onClick = action, modifier = Modifier.size(72.dp), content = icon)
  else IconButton(onClick = action, modifier = Modifier.size(48.dp), content = icon)
}
