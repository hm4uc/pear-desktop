package com.hm4uc.pear.domain.settings

import kotlinx.coroutines.flow.Flow

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class AppLanguage { SYSTEM, ENGLISH, VIETNAMESE }

/** AUTO picks the higher bitrate on unmetered networks and the lower one on metered networks. */
enum class AudioQuality { AUTO, HIGH, DATA_SAVER }

data class UserPreferences(
  val theme: ThemeMode = ThemeMode.DARK,
  val language: AppLanguage = AppLanguage.SYSTEM,
  val downloadsWifiOnly: Boolean = true,
  val autoplay: Boolean = true,
  val audioQuality: AudioQuality = AudioQuality.AUTO,
  val bassBoost: Boolean = false,
  val audioCompressor: Boolean = false,
  val skipNonMusicSegments: Boolean = false,
)

interface UserPreferencesStore {
  val preferences: Flow<UserPreferences>
  suspend fun setTheme(theme: ThemeMode)
  suspend fun setLanguage(language: AppLanguage)
  suspend fun setDownloadsWifiOnly(enabled: Boolean)
  suspend fun setAutoplay(enabled: Boolean)
  suspend fun setAudioQuality(quality: AudioQuality)
  suspend fun setBassBoost(enabled: Boolean)
  suspend fun setAudioCompressor(enabled: Boolean)
  suspend fun setSkipNonMusicSegments(enabled: Boolean)
}
