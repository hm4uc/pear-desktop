package com.hm4uc.pear.app.feature.player

import android.media.MediaRouter2
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hm4uc.pear.app.R
import com.hm4uc.pear.app.feature.settings.AudioEffectPreferences
import com.hm4uc.pear.app.feature.settings.PreferencesViewModel
import com.hm4uc.pear.domain.playback.PlaybackController
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AudioSettingsPanel(controller: PlaybackController, preferences: PreferencesViewModel, modifier: Modifier = Modifier) {
  val state by controller.state.collectAsStateWithLifecycle()
  var speed by remember { mutableStateOf<Float?>(null) }
  var volume by remember { mutableStateOf<Float?>(null) }
  val speedLabel = stringResource(R.string.playback_speed)
  val volumeLabel = stringResource(R.string.app_volume)
  Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
    Text(stringResource(R.string.audio_settings), style = MaterialTheme.typography.titleLarge)
    if (Build.VERSION.SDK_INT >= 34) {
      val context = LocalContext.current
      var outputUnavailable by remember { mutableStateOf(false) }
      TextButton(onClick = { outputUnavailable = !MediaRouter2.getInstance(context).showSystemOutputSwitcher() }) {
        Text(stringResource(R.string.choose_audio_output))
      }
      if (outputUnavailable) Text(stringResource(R.string.audio_output_unavailable), color = MaterialTheme.colorScheme.error)
    }
    Text(stringResource(R.string.speed_value, speed ?: state.speed))
    Slider(value = (speed ?: state.speed).coerceIn(0.25f, 3f), onValueChange = { speed = it },
      onValueChangeFinished = { speed?.let { controller.setSpeed((it * 4).roundToInt() / 4f) }; speed = null },
      valueRange = 0.25f..3f, steps = 10, modifier = Modifier.semantics { contentDescription = speedLabel })
    Text(stringResource(R.string.volume_value, ((volume ?: state.volumeLevel) * 100).roundToInt()))
    Slider(value = (volume ?: state.volumeLevel).coerceIn(0f, 1f),
      // 1% resolution without 99 tick marks drawn across the track.
      onValueChange = { level -> ((level * 100).roundToInt() / 100f).let { volume = it; controller.setVolumeLevel(it) } },
      onValueChangeFinished = { volume = null }, modifier = Modifier.semantics { contentDescription = volumeLabel })
    Row(Modifier.fillMaxWidth().toggleable(state.skipSilence, role = Role.Switch, onValueChange = controller::setSkipSilence), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      Text(stringResource(R.string.skip_silence), Modifier.weight(1f))
      Switch(checked = state.skipSilence, onCheckedChange = null)
    }
    Column {
      AudioEffectPreferences(preferences)
    }
    Text(stringResource(R.string.sleep_timer), style = MaterialTheme.typography.titleMedium)
    Text(if (state.sleepTimerRemainingMs == null) stringResource(R.string.sleep_timer_off)
      else stringResource(R.string.sleep_timer_remaining, (state.sleepTimerRemainingMs!! + 59_999) / 60_000))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      listOf(1, 15, 30, 60, 90).forEach { minutes ->
        TextButton(onClick = { controller.setSleepTimer(minutes * 60_000L) }) { Text(stringResource(R.string.timer_minutes, minutes)) }
      }
    }
    TextButton(onClick = { controller.setSleepTimer(null) }, enabled = state.sleepTimerRemainingMs != null) { Text(stringResource(R.string.cancel_timer)) }
  }
}
