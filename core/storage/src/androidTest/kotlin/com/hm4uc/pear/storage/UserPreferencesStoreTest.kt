package com.hm4uc.pear.storage

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.hm4uc.pear.domain.settings.AppLanguage
import com.hm4uc.pear.domain.settings.AudioQuality
import com.hm4uc.pear.domain.settings.ThemeMode
import com.hm4uc.pear.domain.settings.UserPreferences
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UserPreferencesStoreTest {
  @Test
  fun themeAndLanguageSurviveDataStoreReopen() = runBlocking {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    val file = File(context.cacheDir, "settings-test-${UUID.randomUUID()}.preferences_pb")
    var scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    try {
      val first = DataStoreUserPreferences(PreferenceDataStoreFactory.create(scope = scope) { file })
      first.setTheme(ThemeMode.DARK)
      first.setLanguage(AppLanguage.VIETNAMESE)
      first.setAudioQuality(AudioQuality.DATA_SAVER)
      first.setBassBoost(true)
      first.setAudioCompressor(true)
      first.setSkipNonMusicSegments(true)
      scope.coroutineContext[Job]!!.cancelAndJoin()
      scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
      val reopened = DataStoreUserPreferences(PreferenceDataStoreFactory.create(scope = scope) { file })
      assertEquals(
        UserPreferences(ThemeMode.DARK, AppLanguage.VIETNAMESE, audioQuality = AudioQuality.DATA_SAVER, bassBoost = true,
          audioCompressor = true, skipNonMusicSegments = true),
        reopened.preferences.first(),
      )
    } finally {
      scope.coroutineContext[Job]!!.cancelAndJoin()
      file.delete()
    }
  }
}
