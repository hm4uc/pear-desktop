package com.hm4uc.pear.app.feature.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hm4uc.pear.app.R
import com.hm4uc.pear.domain.lyrics.LyricsResult
import com.hm4uc.pear.domain.playback.PlaybackController

@Composable
fun LyricsPanel(controller: PlaybackController, model: LyricsViewModel, modifier: Modifier = Modifier) {
  val playback by controller.state.collectAsStateWithLifecycle()
  val state by model.state.collectAsStateWithLifecycle()
  val track = playback.track
  LaunchedEffect(track?.id, track?.sourceId, playback.durationMs) {
    track?.let { model.load(it.copy(durationMs = playback.durationMs.takeIf { duration -> duration > 0 } ?: it.durationMs)) }
  }
  val result = state.result
  val lyrics = (result as? LyricsResult.Found)?.lyrics
  val lines = lyrics?.synced?.lines.orEmpty()
  var timestamps by rememberSaveable { mutableStateOf(false) }
  val active = lines.indexOfLast { it.timeMs <= playback.positionMs }
  var follow by remember(track?.sourceId, track?.id, lines) { mutableStateOf(true) }
  val list = rememberLazyListState()
  val gestures = remember(track?.sourceId, track?.id, lines) {
    object : NestedScrollConnection {
      override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source == NestedScrollSource.UserInput && available.y != 0f) follow = false
        return Offset.Zero
      }
    }
  }
  LaunchedEffect(lines, active, follow) {
    if (follow && active >= 0) list.animateScrollToItem((active - 1).coerceAtLeast(0) + 1)
  }
  val seekLabel = stringResource(R.string.seek_lyric)
  Box(modifier.fillMaxSize().padding(horizontal = 24.dp)) {
    LazyColumn(Modifier.fillMaxSize().nestedScroll(gestures), state = list, verticalArrangement = Arrangement.spacedBy(8.dp)) {
      item(key = "header") {
        Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text(track?.title.orEmpty(), style = MaterialTheme.typography.titleMedium)
          if (state.loading) CircularProgressIndicator()
          if (lyrics != null) Text(stringResource(R.string.lyrics_attribution),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          if (lines.isNotEmpty()) FilterChip(selected = timestamps, onClick = { timestamps = !timestamps },
            label = { Text(stringResource(R.string.lyric_timestamps)) })
        }
      }
      when (result) {
        is LyricsResult.Found -> when {
          result.lyrics.instrumental -> item { Text(stringResource(R.string.instrumental)) }
          lines.isNotEmpty() -> itemsIndexed(lines) { index, line ->
            val current = index == active
            val text = buildAnnotatedString {
              if (timestamps) append("[${formatTime(line.timeMs)}] ")
              when {
                line.text.isBlank() -> append(stringResource(R.string.lyric_interlude))
                current && line.words.isNotEmpty() -> {
                  val prefixLength = length
                  append(line.text)
                  val word = line.words.lastOrNull { it.timeMs <= playback.positionMs }
                  val start = word?.startIndex
                  if (start != null && line.text.startsWith(word.text, start)) {
                    addStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary),
                      prefixLength + start, prefixLength + start + word.text.length)
                  }
                }
                else -> append(line.text)
              }
            }
            Text(text,
              Modifier.fillMaxWidth().clickable(enabled = playback.canSeek, onClickLabel = seekLabel) { controller.seekTo(line.timeMs) }
                .semantics { selected = index == active }.padding(vertical = 12.dp),
              style = MaterialTheme.typography.headlineSmall,
              color = if (current && line.words.isEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          else -> item { Text(result.lyrics.plainText.orEmpty(), style = MaterialTheme.typography.bodyLarge) }
        }
        LyricsResult.NotFound -> item { Text(stringResource(R.string.lyrics_missing)) }
        is LyricsResult.Failure -> item {
          Column {
            Text(stringResource(R.string.lyrics_error), color = MaterialTheme.colorScheme.error)
            TextButton(onClick = { state.track?.let { model.load(it, retry = true) } }) { Text(stringResource(R.string.retry)) }
          }
        }
        null -> Unit
      }
      item(key = "bottom-space") { Spacer(Modifier.height(80.dp)) }
    }
    if (!follow && lines.isNotEmpty()) Surface(
      Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
      shape = MaterialTheme.shapes.extraLarge, tonalElevation = 3.dp,
    ) {
      TextButton(onClick = { follow = true }) { Text(stringResource(R.string.follow_lyrics)) }
    }
  }
}
