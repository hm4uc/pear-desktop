package com.hm4uc.pear.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.hm4uc.pear.domain.settings.AppLanguage
import com.hm4uc.pear.domain.settings.ThemeMode
import com.hm4uc.pear.domain.settings.UserPreferences
import com.hm4uc.pear.domain.settings.UserPreferencesStore
import kotlinx.coroutines.flow.map

internal class DataStoreUserPreferences(private val store: DataStore<Preferences>) : UserPreferencesStore {
  override val preferences = store.data.map { values -> UserPreferences(
    theme = ThemeMode.entries.firstOrNull { it.name == values[THEME] } ?: ThemeMode.SYSTEM,
    language = AppLanguage.entries.firstOrNull { it.name == values[LANGUAGE] } ?: AppLanguage.SYSTEM,
    downloadsWifiOnly = values[WIFI_ONLY] ?: true,
  ) }
  override suspend fun setTheme(theme: ThemeMode) { store.edit { it[THEME] = theme.name } }
  override suspend fun setLanguage(language: AppLanguage) { store.edit { it[LANGUAGE] = language.name } }
  override suspend fun setDownloadsWifiOnly(enabled: Boolean) { store.edit { it[WIFI_ONLY] = enabled } }
  private companion object {
    val THEME = stringPreferencesKey("theme")
    val LANGUAGE = stringPreferencesKey("language")
    val WIFI_ONLY = booleanPreferencesKey("downloads_wifi_only")
  }
}
