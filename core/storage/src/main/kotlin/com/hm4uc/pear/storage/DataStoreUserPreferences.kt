package com.hm4uc.pear.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.hm4uc.pear.domain.settings.AppLanguage
import com.hm4uc.pear.domain.settings.AudioQuality
import com.hm4uc.pear.domain.settings.ThemeMode
import com.hm4uc.pear.domain.settings.UserPreferences
import com.hm4uc.pear.domain.settings.UserPreferencesStore
import kotlinx.coroutines.flow.map

internal class DataStoreUserPreferences(private val store: DataStore<Preferences>) : UserPreferencesStore {
  override val preferences = store.data.map { values -> UserPreferences(
    theme = ThemeMode.entries.firstOrNull { it.name == values[THEME] } ?: ThemeMode.DARK,
    language = AppLanguage.entries.firstOrNull { it.name == values[LANGUAGE] } ?: AppLanguage.SYSTEM,
    downloadsWifiOnly = values[WIFI_ONLY] ?: true,
    autoplay = values[AUTOPLAY] ?: true,
    audioQuality = AudioQuality.entries.firstOrNull { it.name == values[AUDIO_QUALITY] } ?: AudioQuality.AUTO,
    bassBoost = values[BASS_BOOST] ?: false,
    audioCompressor = values[AUDIO_COMPRESSOR] ?: false,
    skipNonMusicSegments = values[SKIP_SEGMENTS] ?: false,
  ) }
  override suspend fun setTheme(theme: ThemeMode) { store.edit { it[THEME] = theme.name } }
  override suspend fun setLanguage(language: AppLanguage) { store.edit { it[LANGUAGE] = language.name } }
  override suspend fun setDownloadsWifiOnly(enabled: Boolean) { store.edit { it[WIFI_ONLY] = enabled } }
  override suspend fun setAutoplay(enabled: Boolean) { store.edit { it[AUTOPLAY] = enabled } }
  override suspend fun setAudioQuality(quality: AudioQuality) { store.edit { it[AUDIO_QUALITY] = quality.name } }
  override suspend fun setBassBoost(enabled: Boolean) { store.edit { it[BASS_BOOST] = enabled } }
  override suspend fun setAudioCompressor(enabled: Boolean) { store.edit { it[AUDIO_COMPRESSOR] = enabled } }
  override suspend fun setSkipNonMusicSegments(enabled: Boolean) { store.edit { it[SKIP_SEGMENTS] = enabled } }
  private companion object {
    val THEME = stringPreferencesKey("theme")
    val LANGUAGE = stringPreferencesKey("language")
    val WIFI_ONLY = booleanPreferencesKey("downloads_wifi_only")
    val AUTOPLAY = booleanPreferencesKey("autoplay")
    val AUDIO_QUALITY = stringPreferencesKey("audio_quality")
    val BASS_BOOST = booleanPreferencesKey("bass_boost")
    val AUDIO_COMPRESSOR = booleanPreferencesKey("audio_compressor")
    val SKIP_SEGMENTS = booleanPreferencesKey("skip_non_music_segments")
  }
}
