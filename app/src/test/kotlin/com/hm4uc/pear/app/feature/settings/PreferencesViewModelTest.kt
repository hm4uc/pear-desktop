package com.hm4uc.pear.app.feature.settings

import com.hm4uc.pear.domain.settings.AppLanguage
import com.hm4uc.pear.domain.settings.AudioQuality
import com.hm4uc.pear.domain.settings.ThemeMode
import com.hm4uc.pear.domain.settings.UserPreferences
import com.hm4uc.pear.domain.settings.UserPreferencesStore
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PreferencesViewModelTest {
  private val dispatcher = StandardTestDispatcher()
  @Before fun setUp() = Dispatchers.setMain(dispatcher)
  @After fun tearDown() = Dispatchers.resetMain()

  @Test
  fun failedWritePreservesTheLastSavedThemeAndReportsAnError() = runTest(dispatcher) {
    val preferences = MutableStateFlow(UserPreferences(theme = ThemeMode.DARK))
    val store = object : UserPreferencesStore {
      override val preferences = preferences
      override suspend fun setTheme(theme: ThemeMode) { throw IOException("Disk failure") }
      override suspend fun setLanguage(language: AppLanguage) { preferences.value = preferences.value.copy(language = language) }
      override suspend fun setDownloadsWifiOnly(enabled: Boolean) { preferences.value = preferences.value.copy(downloadsWifiOnly = enabled) }
      override suspend fun setAutoplay(enabled: Boolean) { preferences.value = preferences.value.copy(autoplay = enabled) }
      override suspend fun setAudioQuality(quality: AudioQuality) { preferences.value = preferences.value.copy(audioQuality = quality) }
      override suspend fun setBassBoost(enabled: Boolean) { preferences.value = preferences.value.copy(bassBoost = enabled) }
      override suspend fun setAudioCompressor(enabled: Boolean) { preferences.value = preferences.value.copy(audioCompressor = enabled) }
      override suspend fun setSkipNonMusicSegments(enabled: Boolean) { preferences.value = preferences.value.copy(skipNonMusicSegments = enabled) }
    }
    val model = PreferencesViewModel(store)
    runCurrent()
    model.setTheme(ThemeMode.LIGHT)
    runCurrent()
    assertEquals(ThemeMode.DARK, model.state.value.preferences.theme)
    assertTrue(model.state.value.error)
    assertFalse(model.state.value.saving)
    model.setLanguage(AppLanguage.VIETNAMESE)
    runCurrent()
    assertEquals(AppLanguage.VIETNAMESE, model.state.value.preferences.language)
    assertFalse(model.state.value.error)
  }
}
