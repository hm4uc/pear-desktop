package com.hm4uc.pear.app.feature.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.hm4uc.pear.app.R
import com.hm4uc.pear.app.feature.player.MiniPlayer
import com.hm4uc.pear.app.feature.player.PlayerPanel
import com.hm4uc.pear.domain.music.SourceFailure
import com.hm4uc.pear.domain.music.Track
import com.hm4uc.pear.domain.playback.PlaybackController

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicScreen(model: SearchViewModel, playback: PlaybackController) {
  val state by model.state.collectAsStateWithLifecycle()
  var expanded by rememberSaveable { mutableStateOf(false) }
  Surface(Modifier.fillMaxSize()) {
    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
      if (maxWidth >= 840.dp) {
        Row(Modifier.fillMaxSize()) {
          SearchContent(state, model, playback::play, Modifier.weight(1f))
          PlayerPanel(playback, Modifier.width(360.dp).fillMaxHeight())
        }
      } else {
        Column(Modifier.fillMaxSize()) {
          SearchContent(state, model, playback::play, Modifier.weight(1f))
          MiniPlayer(playback) { expanded = true }
        }
        if (expanded) {
          ModalBottomSheet(
            onDismissRequest = { expanded = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
          ) {
            PlayerPanel(playback, Modifier.fillMaxWidth().fillMaxHeight(0.9f))
          }
        }
      }
    }
  }
}

@Composable
private fun SearchContent(state: SearchUiState, model: SearchViewModel, onPlay: (Track) -> Unit, modifier: Modifier) {
  val keyboard = LocalSoftwareKeyboardController.current
  Column(modifier.fillMaxHeight().padding(horizontal = 20.dp)) {
    Spacer(Modifier.height(20.dp))
    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
    Spacer(Modifier.height(16.dp))
    OutlinedTextField(
      value = state.query,
      onValueChange = model::updateQuery,
      modifier = Modifier.fillMaxWidth(),
      label = { Text(stringResource(R.string.search_hint)) },
      leadingIcon = { Icon(Icons.Default.Search, null) },
      trailingIcon = {
        if (state.query.isNotEmpty()) {
          IconButton(onClick = { model.updateQuery("") }) { Icon(Icons.Default.Clear, stringResource(R.string.clear_search)) }
        }
      },
      singleLine = true,
      shape = RoundedCornerShape(16.dp),
      keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
      keyboardActions = KeyboardActions(onSearch = { model.searchNow(); keyboard?.hide() }),
    )
    Spacer(Modifier.height(16.dp))
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      if (state.isLoading) {
        items(6) {
          Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(Modifier.size(56.dp), shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest) {}
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Surface(Modifier.size(180.dp, 16.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest) {}
              Surface(Modifier.size(120.dp, 12.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest) {}
            }
          }
        }
      } else if (state.failure != null) {
        item {
          Text(sourceError(state.failure), color = MaterialTheme.colorScheme.error)
          TextButton(onClick = model::searchNow) { Text(stringResource(R.string.retry)) }
        }
      } else if (state.tracks.isEmpty()) {
        item {
          Text(
            stringResource(if (state.hasSearched) R.string.search_empty else R.string.search_intro),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      items(state.tracks, key = { "${it.sourceId}:${it.id}" }) { track ->
        TrackRow(track, onPlay)
      }
      if (state.pageFailure != null) item { Text(sourceError(state.pageFailure), color = MaterialTheme.colorScheme.error) }
      if (state.isLoadingMore) {
        item { CircularProgressIndicator(Modifier.padding(16.dp).size(24.dp), strokeWidth = 2.dp) }
      } else if (state.nextCursor != null) {
        item { TextButton(onClick = model::loadMore, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.load_more)) } }
      }
      item { Spacer(Modifier.height(16.dp)) }
    }
  }
}

@Composable
private fun TrackRow(track: Track, onPlay: (Track) -> Unit) {
  Column {
    Row(
      Modifier.fillMaxWidth().clickable(onClickLabel = stringResource(R.string.play), onClick = { onPlay(track) }).padding(vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      AsyncImage(track.artworkUrl, null, Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
      Column(Modifier.weight(1f)) {
        Text(track.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
        Text(track.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      IconButton(onClick = { onPlay(track) }) { Icon(Icons.Default.PlayArrow, stringResource(R.string.play)) }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
  }
}

@Composable
private fun sourceError(failure: SourceFailure): String = stringResource(when (failure) {
  SourceFailure.NETWORK -> R.string.error_network
  SourceFailure.AUTHENTICATION_REQUIRED -> R.string.error_auth
  SourceFailure.RATE_LIMITED -> R.string.error_rate_limit
  SourceFailure.INVALID_REQUEST -> R.string.error_request
  SourceFailure.UNAVAILABLE, SourceFailure.UNSUPPORTED -> R.string.error_unavailable
  SourceFailure.INVALID_RESPONSE -> R.string.error_source
})
