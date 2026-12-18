package com.hm4uc.pear.app.feature.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
fun PreferenceSection(title: String, modifier: Modifier = Modifier) {
  Text(title, modifier.fillMaxWidth().padding(top = 24.dp, bottom = 4.dp).semantics { heading() },
    style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
fun SwitchPreference(title: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit, hint: String? = null) {
  Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
    .padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
    PreferenceText(title, hint, Modifier.weight(1f))
    Switch(checked, onCheckedChange = null, enabled = enabled)
  }
}

@Composable
fun ChoicePreference(title: String, selected: Boolean, enabled: Boolean, onSelect: () -> Unit, hint: String? = null) {
  Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(selected, enabled, Role.RadioButton, onSelect).padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
    RadioButton(selected, onClick = null, enabled = enabled)
    PreferenceText(title, hint, Modifier.weight(1f))
  }
}

@Composable
private fun PreferenceText(title: String, hint: String?, modifier: Modifier) {
  Column(modifier) {
    Text(title, style = MaterialTheme.typography.bodyLarge)
    if (hint != null) Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
  }
}
