package com.hm4uc.pear.domain.settings

import kotlinx.coroutines.flow.Flow

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class AppLanguage { SYSTEM, ENGLISH, VIETNAMESE }
data class UserPreferences(val theme: ThemeMode = ThemeMode.SYSTEM, val language: AppLanguage = AppLanguage.SYSTEM, val downloadsWifiOnly: Boolean = true)

interface UserPreferencesStore {
  val preferences: Flow<UserPreferences>
  suspend fun setTheme(theme: ThemeMode)
  suspend fun setLanguage(language: AppLanguage)
  suspend fun setDownloadsWifiOnly(enabled: Boolean)
}
