package com.hm4uc.pear.app

import android.os.Bundle
import android.os.Build
import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import androidx.activity.SystemBarStyle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.hm4uc.pear.app.designsystem.PearTheme
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.hm4uc.pear.app.feature.browse.BrowseViewModel
import com.hm4uc.pear.app.feature.player.PlayViewModel
import com.hm4uc.pear.app.feature.shell.AppModels
import com.hm4uc.pear.app.feature.shell.PearApp
import com.hm4uc.pear.app.feature.search.SearchViewModel
import com.hm4uc.pear.app.feature.library.LibraryViewModel
import com.hm4uc.pear.app.feature.player.LyricsViewModel
import com.hm4uc.pear.app.feature.downloads.DownloadsViewModel
import com.hm4uc.pear.app.feature.settings.PreferencesViewModel
import com.hm4uc.pear.domain.settings.AppLanguage
import com.hm4uc.pear.domain.settings.ThemeMode
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle

class MainActivity : AppCompatActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    val dependencies = application as PearApplication
    setContent {
      val settings: PreferencesViewModel = viewModel(factory = viewModelFactory { initializer { PreferencesViewModel(dependencies.userPreferences) } })
      val library: LibraryViewModel = viewModel(factory = viewModelFactory { initializer { LibraryViewModel(dependencies.musicLibrary) } })
      val lyrics: LyricsViewModel = viewModel(factory = viewModelFactory { initializer { LyricsViewModel(dependencies.lyricsProvider) } })
      val downloads: DownloadsViewModel = viewModel(factory = viewModelFactory { initializer { DownloadsViewModel(dependencies.musicDownloads) } })
      val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { downloads.completePermissionRequest() }
      val preferences by settings.state.collectAsStateWithLifecycle()
      val dark = when (preferences.preferences.theme) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
      }
      SideEffect {
        if (!preferences.loading) {
          AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(when (preferences.preferences.language) {
            AppLanguage.SYSTEM -> ""
            AppLanguage.ENGLISH -> "en"
            AppLanguage.VIETNAMESE -> "vi"
          }))
          AppCompatDelegate.setDefaultNightMode(when (preferences.preferences.theme) {
            ThemeMode.SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            ThemeMode.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
            ThemeMode.DARK -> AppCompatDelegate.MODE_NIGHT_YES
          })
        }
        enableEdgeToEdge(
          statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
          navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
        )
      }
      PearTheme(dark = dark) {
        val search: SearchViewModel = viewModel(factory = viewModelFactory { initializer { SearchViewModel(dependencies.musicCatalog) } })
        val browse: BrowseViewModel = viewModel(factory = viewModelFactory { initializer { BrowseViewModel(dependencies.musicBrowse, dependencies.contentLanguage) } })
        val play: PlayViewModel = viewModel(factory = viewModelFactory {
          initializer { PlayViewModel(dependencies.playbackController, dependencies.musicBrowse, dependencies.userPreferences) }
        })
        PearApp(AppModels(search, browse, play, library, lyrics, downloads, settings), dependencies.playbackController) { track ->
          if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            downloads.deferForNotificationPermission(track)
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
          } else downloads.add(track)
        }
      }
    }
  }
}
