package com.hm4uc.pear.app.feature.player

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hm4uc.pear.app.R
import com.hm4uc.pear.app.designsystem.PlaybackRed
import com.hm4uc.pear.app.designsystem.rememberArtworkTint
import com.hm4uc.pear.app.feature.browse.BrowseHandlers
import com.hm4uc.pear.app.feature.browse.shelves
import com.hm4uc.pear.app.feature.common.Artwork
import com.hm4uc.pear.app.feature.common.LoadingRows
import com.hm4uc.pear.app.feature.common.Message
import com.hm4uc.pear.app.feature.common.PlaylistPicker
import com.hm4uc.pear.app.feature.common.shareTrack
import com.hm4uc.pear.app.feature.library.LibraryViewModel
import com.hm4uc.pear.app.feature.settings.PreferencesViewModel
import com.hm4uc.pear.domain.music.Track
import com.hm4uc.pear.domain.playback.PlaybackController
import com.hm4uc.pear.domain.playback.PlaybackSnapshot
import com.hm4uc.pear.domain.playback.PlaybackStatus
import com.hm4uc.pear.domain.playback.RepeatMode

private const val UP_NEXT = 0
private const val LYRICS = 1
private const val RELATED = 2
private val PanelLabels = listOf(R.string.up_next, R.string.lyrics, R.string.related)

class PlayerModels(
  val play: PlayViewModel,
  val lyrics: LyricsViewModel,
  val library: LibraryViewModel,
  val preferences: PreferencesViewModel,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlaying(
  controller: PlaybackController,
  models: PlayerModels,
  handlers: BrowseHandlers,
  onDownload: (Track) -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val state by controller.state.collectAsStateWithLifecycle()
  val track = state.track
  var panel by rememberSaveable { mutableIntStateOf(-1) }
  var audioOpen by rememberSaveable { mutableStateOf(false) }
  var picking by rememberSaveable { mutableStateOf(false) }
  BackHandler(onBack = onClose)
  val background = MaterialTheme.colorScheme.background
  val tint = rememberArtworkTint(track?.artworkUrl, background)
  val dismissByDrag = Modifier.pointerInput(Unit) {
    var dragged = 0f
    detectVerticalDragGestures(onDragStart = { dragged = 0f }, onDragEnd = { if (dragged > 96.dp.toPx()) onClose() }) { _, amount -> dragged += amount }
  }
  // An opaque surface also stops touches from reaching the screen underneath.
  Surface(modifier.fillMaxSize(), color = background) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(tint, background))).safeDrawingPadding()) {
      val wide = maxWidth > maxHeight && maxWidth >= 480.dp
      val fontScale = LocalDensity.current.fontScale
      val screenWidth = maxWidth
      val screenHeight = maxHeight
      val short = maxHeight < 280.dp
      Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().then(dismissByDrag).heightIn(min = 56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = onClose) { Icon(Icons.Default.KeyboardArrowDown, stringResource(R.string.close_player)) }
          Text(stringResource(R.string.now_playing), Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleSmall)
          IconButton(onClick = { track?.let(handlers.menu) }, enabled = track != null) { Icon(Icons.Default.MoreVert, stringResource(R.string.more)) }
        }
        if (track == null) {
          Message(stringResource(R.string.player_empty))
          return@Column
        }
        val controls: @Composable () -> Unit = {
          PlayerControls(controller, state, track, models.library, { picking = true }, { audioOpen = true }, onDownload, models.play, transportFirst = short)
        }
        if (wide) Row(Modifier.weight(1f).fillMaxWidth()) {
          val size = min(screenHeight - 80.dp, screenWidth * 0.42f)
          Box(Modifier.fillMaxHeight().padding(start = 24.dp).then(dismissByDrag), contentAlignment = Alignment.Center) {
            Artwork(track.artworkUrl, Modifier.size(size.coerceAtLeast(96.dp)), RoundedCornerShape(12.dp))
          }
          Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            controls()
            PanelTabs { panel = it }
          }
        } else {
          BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val available = maxHeight
            // Controls grow with the font; the cover takes whatever height is left.
            val cover: Dp = min(min(available - (170.dp + 130.dp * fontScale), maxWidth - 48.dp), 420.dp)
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = available),
              horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
              if (cover >= 96.dp) Box(dismissByDrag) { Artwork(track.artworkUrl, Modifier.size(cover), RoundedCornerShape(12.dp)) }
              controls()
            }
          }
          PanelTabs { panel = it }
        }
      }
    }
  }
  if (panel >= 0) ModalBottomSheet(onDismissRequest = { panel = -1 }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
    Column(Modifier.fillMaxWidth().fillMaxHeight(0.92f)) {
      ScrollableTabRow(selectedTabIndex = panel, edgePadding = 8.dp, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        PanelLabels.forEachIndexed { index, label ->
          Tab(selected = panel == index, onClick = { panel = index }, text = { Text(stringResource(label), maxLines = 1) })
        }
      }
      when (panel) {
        UP_NEXT -> QueuePanel(controller, models.preferences, Modifier.fillMaxSize())
        LYRICS -> LyricsPanel(controller, models.lyrics, Modifier.fillMaxSize())
        RELATED -> RelatedPanel(track, models.play, handlers, Modifier.fillMaxSize())
      }
    }
  }
  if (audioOpen) ModalBottomSheet(onDismissRequest = { audioOpen = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
    AudioSettingsPanel(controller, models.preferences, Modifier.fillMaxWidth().fillMaxHeight(0.85f))
  }
  if (picking && track != null) PlaylistPicker(track, models.library) { picking = false }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerControls(
  controller: PlaybackController, state: PlaybackSnapshot, track: Track, library: LibraryViewModel,
  onSave: () -> Unit, onAudio: () -> Unit, onDownload: (Track) -> Unit, play: PlayViewModel, transportFirst: Boolean,
) {
  val libraryState by library.state.collectAsStateWithLifecycle()
  val favorite = libraryState.library.favorites.any { it.id == track.id && it.sourceId == track.sourceId }
  val context = LocalContext.current
  Column(Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
    if (transportFirst) Transport(controller, state)
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
      Text(track.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.headlineSmall)
      Text(track.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (state.persistenceError) Text(stringResource(R.string.session_storage_error), Modifier.padding(horizontal = 24.dp),
      color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      ActionChip(stringResource(if (favorite) R.string.liked else R.string.like), { library.setFavorite(track, !favorite) }) {
        Icon(if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null, Modifier.size(18.dp))
      }
      ActionChip(stringResource(R.string.save), onSave) { ChipIcon(R.drawable.ic_playlist_add) }
      ActionChip(stringResource(R.string.download_song), { onDownload(track) }) { ChipIcon(R.drawable.ic_download) }
      ActionChip(stringResource(R.string.start_radio), { play.startRadio(track) }) { ChipIcon(R.drawable.ic_radio) }
      ActionChip(stringResource(R.string.audio_settings), onAudio) { ChipIcon(R.drawable.ic_tune) }
      ActionChip(stringResource(R.string.share), { shareTrack(context, track) }) { Icon(Icons.Default.Share, null, Modifier.size(18.dp)) }
    }
    var scrubbing by remember(state.currentEntryId) { mutableStateOf<Float?>(null) }
    val duration = state.durationMs.coerceAtLeast(1).toFloat()
    val seekLabel = stringResource(R.string.seek)
    val sliderColors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary,
      inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant)
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
      Slider(
        modifier = Modifier.semantics { contentDescription = seekLabel },
        value = (scrubbing ?: state.positionMs.toFloat()).coerceIn(0f, duration),
        onValueChange = { scrubbing = it },
        onValueChangeFinished = {
          scrubbing?.let { controller.seekTo(it.toLong()) }
          scrubbing = null
        },
        valueRange = 0f..duration,
        enabled = state.canSeek && state.durationMs > 0,
        thumb = { Box(Modifier.size(14.dp).background(MaterialTheme.colorScheme.primary, CircleShape)) },
        track = { SliderDefaults.Track(it, Modifier.height(3.dp), colors = sliderColors, drawStopIndicator = null, thumbTrackGapSize = 0.dp) },
      )
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        val muted = MaterialTheme.colorScheme.onSurfaceVariant
        Text(formatTime((scrubbing ?: state.positionMs.toFloat()).toLong()), style = MaterialTheme.typography.bodySmall, color = muted)
        Text(formatTime(state.durationMs), style = MaterialTheme.typography.bodySmall, color = muted)
      }
    }
    if (state.status == PlaybackStatus.ERROR) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 24.dp)) {
      Text(stringResource(R.string.playback_failed), Modifier.weight(1f), color = MaterialTheme.colorScheme.error)
      TextButton(onClick = controller::retry) { Text(stringResource(R.string.retry)) }
    }
    if (!transportFirst) Transport(controller, state)
  }
}

// Spread across the width so every target stays 48dp even on a 320dp screen.
@Composable
private fun Transport(controller: PlaybackController, state: PlaybackSnapshot) {
  Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceEvenly) {
    IconButton(onClick = { controller.setShuffle(!state.shuffle) }) {
      Icon(painterResource(R.drawable.ic_shuffle), stringResource(if (state.shuffle) R.string.shuffle_on else R.string.shuffle_off),
        tint = if (state.shuffle) PlaybackRed else MaterialTheme.colorScheme.onSurfaceVariant)
    }
    IconButton(onClick = controller::previous, enabled = state.canGoPrevious, modifier = Modifier.size(56.dp)) {
      Icon(painterResource(R.drawable.ic_skip_previous), stringResource(R.string.previous_song), Modifier.size(36.dp))
    }
    Box(contentAlignment = Alignment.Center) {
      PlayButton(state, controller, large = true)
      if (state.status == PlaybackStatus.CONNECTING || state.status == PlaybackStatus.BUFFERING) {
        CircularProgressIndicator(Modifier.size(80.dp), color = PlaybackRed, strokeWidth = 2.dp)
      }
    }
    IconButton(onClick = controller::next, enabled = state.canGoNext, modifier = Modifier.size(56.dp)) {
      Icon(painterResource(R.drawable.ic_skip_next), stringResource(R.string.next_song), Modifier.size(36.dp))
    }
    IconButton(onClick = { controller.setRepeatMode(when (state.repeatMode) {
      RepeatMode.OFF -> RepeatMode.ALL
      RepeatMode.ALL -> RepeatMode.ONE
      RepeatMode.ONE -> RepeatMode.OFF
    }) }) {
      Icon(painterResource(if (state.repeatMode == RepeatMode.ONE) R.drawable.ic_repeat_one else R.drawable.ic_repeat),
        stringResource(when (state.repeatMode) {
          RepeatMode.OFF -> R.string.repeat_off
          RepeatMode.ALL -> R.string.repeat_all
          RepeatMode.ONE -> R.string.repeat_one
        }),
        tint = if (state.repeatMode == RepeatMode.OFF) MaterialTheme.colorScheme.onSurfaceVariant else PlaybackRed)
    }
  }
}

@Composable
private fun ActionChip(label: String, onClick: () -> Unit, icon: @Composable () -> Unit) {
  FilledTonalButton(onClick = onClick, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp)) {
    icon()
    Spacer(Modifier.width(8.dp))
    Text(label, maxLines = 1)
  }
}

@Composable
private fun ChipIcon(@DrawableRes icon: Int) = Icon(painterResource(icon), null, Modifier.size(18.dp))

// Labels wrap to a second row instead of truncating at large font sizes or on narrow screens.
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PanelTabs(onSelect: (Int) -> Unit) {
  FlowRow(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
    PanelLabels.forEachIndexed { index, label ->
      TextButton(onClick = { onSelect(index) }) {
        Text(stringResource(label).uppercase(), maxLines = 1, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
  }
}

@Composable
private fun RelatedPanel(track: Track?, play: PlayViewModel, handlers: BrowseHandlers, modifier: Modifier) {
  val state by play.related.collectAsStateWithLifecycle()
  LaunchedEffect(track?.id) { track?.let { play.loadRelated(it) } }
  LazyColumn(modifier) {
    val page = state.page
    if (page != null) {
      if (page.shelves.isEmpty()) item { Message(stringResource(R.string.no_related)) }
      else shelves("related", page.shelves, handlers)
    } else if (state.failure != null) item {
      Message(stringResource(R.string.no_related), onRetry = { track?.let { play.loadRelated(it, force = true) } })
    } else item { Column(Modifier.padding(top = 16.dp)) { LoadingRows() } }
    item { Spacer(Modifier.height(24.dp)) }
  }
}

internal fun formatTime(milliseconds: Long): String {
  val seconds = milliseconds.coerceAtLeast(0) / 1000
  return "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
}
