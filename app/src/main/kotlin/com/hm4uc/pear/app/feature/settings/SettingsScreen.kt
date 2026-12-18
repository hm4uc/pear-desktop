package com.hm4uc.pear.app.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hm4uc.pear.app.R
import com.hm4uc.pear.app.feature.common.ChoicePreference
import com.hm4uc.pear.app.feature.common.PreferenceSection
import com.hm4uc.pear.app.feature.common.SwitchPreference
import com.hm4uc.pear.domain.settings.AppLanguage
import com.hm4uc.pear.domain.settings.AudioQuality
import com.hm4uc.pear.domain.settings.ThemeMode

@Composable
fun SettingsScreen(model: PreferencesViewModel, onBack: () -> Unit, modifier: Modifier = Modifier) {
  val state by model.state.collectAsStateWithLifecycle()
  val preferences = state.preferences
  val enabled = !state.saving
  Column(modifier.fillMaxSize()) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
      IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
      Text(stringResource(R.string.settings), Modifier.padding(horizontal = 8.dp), maxLines = 1, overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.titleLarge)
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
      if (state.error) Text(stringResource(R.string.settings_error), color = MaterialTheme.colorScheme.error)

      PreferenceSection(stringResource(R.string.settings_playback))
      SwitchPreference(stringResource(R.string.autoplay), preferences.autoplay, enabled, model::setAutoplay,
        stringResource(R.string.autoplay_hint))
      SwitchPreference(stringResource(R.string.skip_non_music), preferences.skipNonMusicSegments, enabled, model::setSkipNonMusicSegments,
        stringResource(R.string.skip_non_music_hint))
      Text(stringResource(R.string.audio_quality), Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyLarge)
      AudioQuality.entries.forEach { quality ->
        val (label, hint) = when (quality) {
          AudioQuality.AUTO -> R.string.audio_quality_auto to R.string.audio_quality_auto_hint
          AudioQuality.HIGH -> R.string.audio_quality_high to R.string.audio_quality_high_hint
          AudioQuality.DATA_SAVER -> R.string.audio_quality_data_saver to R.string.audio_quality_data_saver_hint
        }
        ChoicePreference(stringResource(label), preferences.audioQuality == quality, enabled, { model.setAudioQuality(quality) },
          stringResource(hint))
      }

      PreferenceSection(stringResource(R.string.settings_audio_effects))
      AudioEffectPreferences(model)

      PreferenceSection(stringResource(R.string.settings_downloads))
      SwitchPreference(stringResource(R.string.downloads_wifi_only), preferences.downloadsWifiOnly, enabled, model::setDownloadsWifiOnly)

      PreferenceSection(stringResource(R.string.settings_appearance))
      Text(stringResource(R.string.theme), style = MaterialTheme.typography.bodyLarge)
      ThemeMode.entries.forEach { mode ->
        ChoicePreference(stringResource(when (mode) {
          ThemeMode.SYSTEM -> R.string.follow_system
          ThemeMode.LIGHT -> R.string.theme_light
          ThemeMode.DARK -> R.string.theme_dark
        }), preferences.theme == mode, enabled, { model.setTheme(mode) })
      }
      Text(stringResource(R.string.language), Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyLarge)
      AppLanguage.entries.forEach { language ->
        ChoicePreference(stringResource(when (language) {
          AppLanguage.SYSTEM -> R.string.follow_system
          AppLanguage.ENGLISH -> R.string.language_english
          AppLanguage.VIETNAMESE -> R.string.language_vietnamese
        }), preferences.language == language, enabled, { model.setLanguage(language) })
      }

      PreferenceSection(stringResource(R.string.settings_about))
      Text(stringResource(R.string.guest_mode), style = MaterialTheme.typography.bodyMedium)
      Text(stringResource(R.string.license_notice), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

/** Shared by Settings and the player's Audio panel; both read and write the same stored preferences. */
@Composable
fun AudioEffectPreferences(model: PreferencesViewModel) {
  val state by model.state.collectAsStateWithLifecycle()
  val enabled = !state.saving && !state.loading
  SwitchPreference(stringResource(R.string.bass_boost), state.preferences.bassBoost, enabled, model::setBassBoost,
    stringResource(R.string.bass_boost_hint))
  SwitchPreference(stringResource(R.string.audio_compressor), state.preferences.audioCompressor, enabled, model::setAudioCompressor,
    stringResource(R.string.audio_compressor_hint))
}
