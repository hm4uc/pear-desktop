package com.hm4uc.pear.app.feature.common

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.hm4uc.pear.app.R
import com.hm4uc.pear.domain.music.SourceFailure

val ScreenPadding = 16.dp

@Composable
fun Artwork(url: String?, modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(4.dp)) {
  AsyncImage(url, null, modifier.clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHighest), contentScale = ContentScale.Crop)
}

/** The row used for songs and collections everywhere: square art, two lines, overflow menu. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MediaRow(
  title: String,
  subtitle: String,
  artworkUrl: String?,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  onMore: (() -> Unit)? = null,
  round: Boolean = false,
  number: Int? = null,
  highlighted: Boolean = false,
  leading: (@Composable () -> Unit)? = null,
  trailing: (@Composable () -> Unit)? = null,
) {
  Row(
    modifier.fillMaxWidth()
      .background(if (highlighted) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.background.copy(alpha = 0f))
      .combinedClickable(onClick = onClick, onLongClick = onMore)
      .heightIn(min = 64.dp).padding(start = ScreenPadding, end = if (onMore != null || trailing != null) 4.dp else ScreenPadding, top = 8.dp, bottom = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    if (leading != null) leading()
    else if (number != null) Text(number.toString(), Modifier.width(28.dp), style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    else Artwork(artworkUrl, Modifier.size(48.dp), if (round) CircleShape else RoundedCornerShape(4.dp))
    Column(Modifier.weight(1f)) {
      Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge)
      if (subtitle.isNotBlank()) Text(subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    trailing?.invoke()
    if (onMore != null) IconButton(onClick = onMore) { Icon(Icons.Default.MoreVert, stringResource(R.string.more)) }
  }
}

@Composable
fun MediaCard(title: String, subtitle: String, artworkUrl: String?, onClick: () -> Unit, width: Dp = 152.dp, round: Boolean = false) {
  Column(Modifier.width(width).clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick),
    horizontalAlignment = if (round) Alignment.CenterHorizontally else Alignment.Start) {
    Artwork(artworkUrl, Modifier.fillMaxWidth().aspectRatio(1f), if (round) CircleShape else RoundedCornerShape(8.dp))
    Spacer(Modifier.height(8.dp))
    Text(title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall,
      textAlign = if (round) TextAlign.Center else TextAlign.Start)
    if (subtitle.isNotBlank()) Text(subtitle, maxLines = 2, overflow = TextOverflow.Ellipsis,
      style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = if (round) TextAlign.Center else TextAlign.Start)
  }
}

@Composable
fun ShelfHeader(title: String, onMore: (() -> Unit)? = null) {
  Row(Modifier.fillMaxWidth().padding(start = ScreenPadding, end = 8.dp, top = 24.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
    Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
    if (onMore != null) TextButton(onClick = onMore) { Text(stringResource(R.string.more)) }
  }
}

/** YouTube Music style chips: solid inverted colour when selected. */
@Composable
fun ChipRow(labels: List<String>, selected: Int?, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
  LazyRow(modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = ScreenPadding),
    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    items(labels.size) { index ->
      FilterChip(
        selected = index == selected, onClick = { onSelect(index) }, label = { Text(labels[index]) },
        shape = RoundedCornerShape(8.dp), border = null,
        colors = FilterChipDefaults.filterChipColors(
          containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
          labelColor = MaterialTheme.colorScheme.onSurface,
          selectedContainerColor = MaterialTheme.colorScheme.primary,
          selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
        ),
      )
    }
  }
}

@Composable
fun Message(text: String, modifier: Modifier = Modifier, isError: Boolean = false, onRetry: (() -> Unit)? = null) {
  Column(modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
    Text(text, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge,
      color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
    if (onRetry != null) TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
  }
}

@Composable
fun LoadingRows(count: Int = 6) {
  Column(Modifier.padding(horizontal = ScreenPadding), verticalArrangement = Arrangement.spacedBy(16.dp)) {
    repeat(count) {
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(Modifier.size(48.dp), shape = RoundedCornerShape(4.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {}
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Surface(Modifier.fillMaxWidth(0.7f).height(14.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {}
          Surface(Modifier.fillMaxWidth(0.45f).height(12.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {}
        }
      }
    }
  }
}

@Composable
fun sourceError(failure: SourceFailure): String = stringResource(when (failure) {
  SourceFailure.NETWORK -> R.string.error_network
  SourceFailure.AUTHENTICATION_REQUIRED -> R.string.error_auth
  SourceFailure.RATE_LIMITED -> R.string.error_rate_limit
  SourceFailure.INVALID_REQUEST -> R.string.error_request
  SourceFailure.UNAVAILABLE, SourceFailure.UNSUPPORTED -> R.string.error_unavailable
  SourceFailure.INVALID_RESPONSE -> R.string.error_source
})
