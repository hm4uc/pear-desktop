package com.hm4uc.pear.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.hm4uc.pear.app.designsystem.PearTheme
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.hm4uc.pear.app.feature.search.MusicScreen
import com.hm4uc.pear.app.feature.search.SearchViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    val dependencies = application as PearApplication
    setContent {
      PearTheme {
        val model: SearchViewModel = viewModel(factory = viewModelFactory {
          initializer { SearchViewModel(dependencies.musicCatalog) }
        })
        MusicScreen(model, dependencies.playbackController)
      }
    }
  }
}
