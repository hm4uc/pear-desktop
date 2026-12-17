package com.hm4uc.pear.app.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hm4uc.pear.app.R
import com.hm4uc.pear.domain.settings.AppLanguage
import com.hm4uc.pear.domain.settings.ThemeMode

@Composable
fun SettingsScreen(model: PreferencesViewModel, modifier: Modifier = Modifier) {
  val state by model.state.collectAsStateWithLifecycle()
  Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Text(stringResource(R.string.settings), style = MaterialTheme.typography.headlineMedium)
    if (state.error) Text(stringResource(R.string.settings_error), color = MaterialTheme.colorScheme.error)
    Text(stringResource(R.string.theme), style = MaterialTheme.typography.titleMedium)
    ThemeMode.entries.forEach { mode ->
      PreferenceChoice(stringResource(when (mode) {
        ThemeMode.SYSTEM -> R.string.follow_system
        ThemeMode.LIGHT -> R.string.theme_light
        ThemeMode.DARK -> R.string.theme_dark
      }), state.preferences.theme == mode, !state.saving) { model.setTheme(mode) }
    }
    Text(stringResource(R.string.language), style = MaterialTheme.typography.titleMedium)
    AppLanguage.entries.forEach { language ->
      PreferenceChoice(stringResource(when (language) {
        AppLanguage.SYSTEM -> R.string.follow_system
        AppLanguage.ENGLISH -> R.string.language_english
        AppLanguage.VIETNAMESE -> R.string.language_vietnamese
      }), state.preferences.language == language, !state.saving) { model.setLanguage(language) }
    }
    Row(Modifier.fillMaxWidth().toggleable(state.preferences.downloadsWifiOnly, enabled = !state.saving, role = Role.Switch, onValueChange = model::setDownloadsWifiOnly),
      verticalAlignment = Alignment.CenterVertically) {
      Text(stringResource(R.string.downloads_wifi_only), Modifier.weight(1f))
      Switch(state.preferences.downloadsWifiOnly, onCheckedChange = null, enabled = !state.saving)
    }
    Text(stringResource(R.string.guest_mode), style = MaterialTheme.typography.bodyMedium)
    Text(stringResource(R.string.license_notice), style = MaterialTheme.typography.bodySmall)
  }
}

@Composable
private fun PreferenceChoice(label: String, selected: Boolean, enabled: Boolean, onSelect: () -> Unit) {
  Row(Modifier.fillMaxWidth().selectable(selected, enabled, Role.RadioButton, onSelect).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
    RadioButton(selected, onClick = null, enabled = enabled)
    Text(label, Modifier.padding(start = 12.dp))
  }
}
