package com.hm4uc.pear.app.feature.shell

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hm4uc.pear.app.R
import com.hm4uc.pear.app.feature.browse.BrowseHandlers
import com.hm4uc.pear.app.feature.browse.BrowsePageScreen
import com.hm4uc.pear.app.feature.browse.BrowseViewModel
import com.hm4uc.pear.app.feature.browse.ExploreScreen
import com.hm4uc.pear.app.feature.browse.HomeScreen
import com.hm4uc.pear.app.feature.common.SongMenu
import com.hm4uc.pear.app.feature.common.SongMenuHandlers
import com.hm4uc.pear.app.feature.common.SongMenuRequest
import com.hm4uc.pear.app.feature.downloads.DownloadsScreen
import com.hm4uc.pear.app.feature.downloads.DownloadsViewModel
import com.hm4uc.pear.app.feature.library.LibraryError
import com.hm4uc.pear.app.feature.library.LibraryScreen
import com.hm4uc.pear.app.feature.library.LibraryViewModel
import com.hm4uc.pear.app.feature.player.LyricsViewModel
import com.hm4uc.pear.app.feature.player.MiniPlayer
import com.hm4uc.pear.app.feature.player.NowPlaying
import com.hm4uc.pear.app.feature.player.PlayViewModel
import com.hm4uc.pear.app.feature.player.PlayerModels
import com.hm4uc.pear.app.feature.search.SearchScreen
import com.hm4uc.pear.app.feature.search.SearchViewModel
import com.hm4uc.pear.app.feature.settings.PreferencesViewModel
import com.hm4uc.pear.app.feature.settings.SettingsScreen
import com.hm4uc.pear.domain.music.BrowseTarget
import com.hm4uc.pear.domain.music.Track
import com.hm4uc.pear.domain.playback.PlaybackController
import com.hm4uc.pear.domain.playback.QueueEntryId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class AppModels(
  val search: SearchViewModel,
  val browse: BrowseViewModel,
  val play: PlayViewModel,
  val library: LibraryViewModel,
  val lyrics: LyricsViewModel,
  val downloads: DownloadsViewModel,
  val preferences: PreferencesViewModel,
)

private enum class Tab(@param:StringRes val label: Int, @param:DrawableRes val icon: Int?) {
  HOME(R.string.home, null),
  EXPLORE(R.string.explore, R.drawable.ic_explore),
  LIBRARY(R.string.library, R.drawable.ic_library),
}

// Screens stacked over the tabs are stored as strings so they survive rotation and process death.
private const val SEARCH = "search"
private const val SETTINGS = "settings"
private const val SEPARATOR = '\u001F'
private fun pageRoute(target: BrowseTarget.Page, title: String) = listOf("page", target.id, target.params.orEmpty(), title).joinToString(SEPARATOR.toString())

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PearApp(models: AppModels, playback: PlaybackController, onDownload: (Track) -> Unit) {
  var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
  val stack = rememberSaveable(saver = listSaver(save = { it.toList() }, restore = { it.toMutableStateList() })) { mutableStateListOf<String>() }
  val screens = rememberSaveableStateHolder()
  var playerOpen by rememberSaveable { mutableStateOf(false) }
  var menu by remember { mutableStateOf<SongMenuRequest?>(null) }
  val snackbars = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val context = LocalContext.current
  val downloadError by models.downloads.actionError.collectAsStateWithLifecycle()
  val libraryState by models.library.state.collectAsStateWithLifecycle()
  val radioFailed by models.play.radioFailed.collectAsStateWithLifecycle()

  fun notify(message: Int) { scope.launch { snackbars.showSnackbar(context.getString(message)) } }
  fun confirmQueued(id: QueueEntryId, message: Int) {
    scope.launch {
      val added = withTimeoutOrNull(10_000) { playback.state.first { it.queue.any { entry -> entry.id == id } } } != null
      snackbars.showSnackbar(context.getString(if (added) message else R.string.queue_failed))
    }
  }
  fun push(route: String) {
    playerOpen = false
    if (stack.lastOrNull() != route) stack.add(route)
  }
  fun pop() { if (stack.isNotEmpty()) screens.removeState(stack.removeAt(stack.lastIndex)) }
  fun select(target: Tab) {
    while (stack.isNotEmpty()) pop()
    if (tab == Tab.LIBRARY && target == Tab.LIBRARY) models.library.openPlaylist(null)
    tab = target
  }

  val handlers = BrowseHandlers(
    playSong = models.play::play,
    playList = { tracks, index ->
      playback.setShuffle(false)
      playback.playQueue(tracks, index)
    },
    open = { target, title -> push(pageRoute(target, title)) },
    menu = { menu = SongMenuRequest(it) },
  )
  val menuHandlers = SongMenuHandlers(
    startRadio = models.play::startRadio,
    playNext = { confirmQueued(playback.playNext(it), R.string.added_next) },
    enqueue = { confirmQueued(playback.enqueue(it), R.string.queued) },
    download = onDownload,
    openArtist = { track ->
      models.browse.openArtist(track.artist) { target ->
        if (target == null) notify(R.string.artist_not_found) else push(pageRoute(target, track.artist))
      }
    },
  )
  LaunchedEffect(radioFailed) {
    if (radioFailed) {
      snackbars.showSnackbar(context.getString(R.string.radio_failed))
      models.play.dismissRadioFailure()
    }
  }
  BackHandler(stack.isNotEmpty() || tab != Tab.HOME) { if (stack.isNotEmpty()) pop() else tab = Tab.HOME }

  Surface(Modifier.fillMaxSize()) {
    Box(Modifier.fillMaxSize()) {
      BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().then(if (playerOpen) Modifier.clearAndSetSemantics {} else Modifier)) {
        val rail = maxWidth >= 600.dp
        val short = maxHeight < 280.dp
        val labels = LocalDensity.current.fontScale <= 1.3f
        // With the keyboard up there is little height left; give it all to the content.
        val typing = WindowInsets.isImeVisible
        Row(Modifier.fillMaxSize()) {
          if (rail) NavigationRail(Modifier.verticalScroll(rememberScrollState()), containerColor = MaterialTheme.colorScheme.surface) {
            Tab.entries.forEach { item ->
              NavigationRailItem(selected = tab == item, onClick = { select(item) },
                icon = { TabIcon(item, labels) }, label = if (labels) { { TabLabel(item) } } else null)
            }
          }
          Column(Modifier.weight(1f).fillMaxHeight()) {
            if (libraryState.error != null) Banner(
              stringResource(if (libraryState.error == LibraryError.INVALID_NAME) R.string.playlist_name_error else R.string.library_error),
              models.library::dismissError,
            )
            if (downloadError) Banner(stringResource(R.string.download_error), models.downloads::dismissError)
            Box(Modifier.weight(1f).fillMaxWidth()) {
              val route = stack.lastOrNull()
              screens.SaveableStateProvider(route ?: tab.name) {
                val topBar: @Composable () -> Unit = { PearTopBar({ push(SEARCH) }, { push(SETTINGS) }) }
                when {
                  route == SEARCH -> SearchScreen(models.search, models.browse, handlers, ::pop)
                  route == SETTINGS -> SettingsScreen(models.preferences, ::pop)
                  route != null -> {
                    val parts = route.split(SEPARATOR)
                    BrowsePageScreen(models.browse, BrowseTarget.Page(parts[1], parts[2].ifEmpty { null }), parts[3], handlers, models.library, ::pop)
                  }
                  tab == Tab.HOME -> HomeScreen(models.browse, models.library, handlers, topBar)
                  tab == Tab.EXPLORE -> ExploreScreen(models.browse, handlers, topBar)
                  else -> LibraryScreen(models.library, playback, models.play::play, { menu = it }, topBar,
                    { header, size -> DownloadsScreen(models.downloads, playback::play, size, header) })
                }
              }
            }
            if (!typing) {
              MiniPlayer(playback, compact = short) { playerOpen = true }
              if (!rail) NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                Tab.entries.forEach { item ->
                  NavigationBarItem(selected = tab == item, onClick = { select(item) },
                    icon = { TabIcon(item, labels) }, label = if (labels) { { TabLabel(item) } } else null)
                }
              }
            }
          }
        }
      }
      AnimatedVisibility(playerOpen, enter = slideInVertically { it }, exit = slideOutVertically { it }) {
        NowPlaying(playback, PlayerModels(models.play, models.lyrics, models.library, models.preferences), handlers, onDownload,
          onClose = { playerOpen = false })
      }
      SnackbarHost(snackbars, Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(bottom = if (playerOpen) 16.dp else 140.dp))
    }
  }
  menu?.let { SongMenu(it, models.library, menuHandlers) { menu = null } }
}

@Composable
private fun PearTopBar(onSearch: () -> Unit, onSettings: () -> Unit) {
  Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
    Image(painterResource(R.drawable.ic_logo), null, Modifier.size(28.dp))
    Text(stringResource(R.string.app_name), Modifier.weight(1f).padding(start = 8.dp), maxLines = 1,
      overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleLarge)
    IconButton(onClick = onSearch) { Icon(Icons.Default.Search, stringResource(R.string.search_tab)) }
    IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, stringResource(R.string.settings)) }
  }
}

@Composable
private fun TabIcon(tab: Tab, labelled: Boolean) {
  val description = if (labelled) null else stringResource(tab.label)
  if (tab.icon == null) Icon(Icons.Default.Home, description) else Icon(painterResource(tab.icon), description)
}

@Composable
private fun TabLabel(tab: Tab) = Text(stringResource(tab.label), maxLines = 1, overflow = TextOverflow.Ellipsis)

@Composable
private fun Banner(text: String, onDismiss: () -> Unit) {
  Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(text, Modifier.weight(1f), color = MaterialTheme.colorScheme.error)
    TextButton(onClick = onDismiss) { Text(stringResource(R.string.dismiss)) }
  }
}
