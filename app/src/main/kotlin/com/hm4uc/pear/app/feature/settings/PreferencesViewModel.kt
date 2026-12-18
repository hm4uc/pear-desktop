package com.hm4uc.pear.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hm4uc.pear.domain.settings.AppLanguage
import com.hm4uc.pear.domain.settings.AudioQuality
import com.hm4uc.pear.domain.settings.ThemeMode
import com.hm4uc.pear.domain.settings.UserPreferences
import com.hm4uc.pear.domain.settings.UserPreferencesStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

data class PreferencesUiState(val preferences: UserPreferences = UserPreferences(), val saving: Boolean = false, val error: Boolean = false, val loading: Boolean = true)

class PreferencesViewModel(private val store: UserPreferencesStore) : ViewModel() {
  private val mutableState = MutableStateFlow(PreferencesUiState())
  val state = mutableState.asStateFlow()
  init {
    viewModelScope.launch {
      store.preferences.catch { mutableState.value = mutableState.value.copy(error = true, loading = false) }
        .collect { mutableState.value = mutableState.value.copy(preferences = it, loading = false) }
    }
  }
  fun setTheme(theme: ThemeMode) = save { store.setTheme(theme) }
  fun setLanguage(language: AppLanguage) = save { store.setLanguage(language) }
  fun setDownloadsWifiOnly(enabled: Boolean) = save { store.setDownloadsWifiOnly(enabled) }
  fun setAutoplay(enabled: Boolean) = save { store.setAutoplay(enabled) }
  fun setAudioQuality(quality: AudioQuality) = save { store.setAudioQuality(quality) }
  fun setBassBoost(enabled: Boolean) = save { store.setBassBoost(enabled) }
  fun setAudioCompressor(enabled: Boolean) = save { store.setAudioCompressor(enabled) }
  fun setSkipNonMusicSegments(enabled: Boolean) = save { store.setSkipNonMusicSegments(enabled) }
  private fun save(write: suspend () -> Unit) {
    if (mutableState.value.saving) return
    viewModelScope.launch {
      mutableState.value = mutableState.value.copy(saving = true, error = false)
      try {
        write()
      } catch (cancelled: CancellationException) {
        throw cancelled
      } catch (_: Exception) {
        mutableState.value = mutableState.value.copy(error = true)
      } finally {
        mutableState.value = mutableState.value.copy(saving = false)
      }
    }
  }
}
