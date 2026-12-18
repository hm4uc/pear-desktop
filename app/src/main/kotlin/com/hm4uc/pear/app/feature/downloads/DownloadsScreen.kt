package com.hm4uc.pear.app.feature.downloads

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hm4uc.pear.app.R
import com.hm4uc.pear.app.feature.common.Artwork
import com.hm4uc.pear.domain.downloads.DownloadStatus
import com.hm4uc.pear.domain.music.Track

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DownloadsScreen(model: DownloadsViewModel, onPlay: (Track) -> Unit, modifier: Modifier = Modifier, header: @Composable () -> Unit = {}) {
  val state by model.state.collectAsStateWithLifecycle()
  val error by model.actionError.collectAsStateWithLifecycle()
  var removing by rememberSaveable { mutableStateOf<String?>(null) }
  val context = LocalContext.current
  val side = Modifier.padding(horizontal = 16.dp)
  LazyColumn(modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
    item { header() }
    item {
      Column(side) {
        if (state.storageError || error) {
          Text(stringResource(R.string.download_error), color = MaterialTheme.colorScheme.error)
          TextButton(onClick = model::refresh) { Text(stringResource(R.string.retry)) }
        }
        if (state.waitingForNetwork) Text(stringResource(R.string.download_waiting_network))
        if (state.items.isEmpty()) Text(stringResource(R.string.no_downloads))
      }
    }
    items(state.items, key = { it.id }) { item ->
      Column(side, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          Artwork(item.track?.artworkUrl, Modifier.size(48.dp))
          Column(Modifier.weight(1f)) {
            Text(item.track?.title ?: stringResource(R.string.unknown_download), style = MaterialTheme.typography.bodyLarge)
            item.track?.artist?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
          }
        }
        Text(stringResource(when (item.status) {
          DownloadStatus.QUEUED -> R.string.download_queued
          DownloadStatus.DOWNLOADING -> R.string.download_active
          DownloadStatus.PAUSED -> R.string.download_paused
          DownloadStatus.COMPLETED -> R.string.download_complete
          DownloadStatus.FAILED -> R.string.download_failed
          DownloadStatus.REMOVING -> R.string.download_removing
        }), color = if (item.status == DownloadStatus.FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
        val total = item.totalBytes
        Text(if (total == null) Formatter.formatShortFileSize(context, item.bytesDownloaded)
          else stringResource(R.string.download_bytes, Formatter.formatShortFileSize(context, item.bytesDownloaded), Formatter.formatShortFileSize(context, total)),
          style = MaterialTheme.typography.bodySmall)
        if (item.status == DownloadStatus.DOWNLOADING) {
          if (total != null) LinearProgressIndicator(progress = { (item.bytesDownloaded.toFloat() / total).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
          else LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          if (item.status == DownloadStatus.COMPLETED) TextButton(onClick = { item.track?.let(onPlay) }, enabled = item.track != null) { Text(stringResource(R.string.play)) }
          if (item.status == DownloadStatus.DOWNLOADING || item.status == DownloadStatus.QUEUED) TextButton(onClick = { model.pause(item.id) }) { Text(stringResource(R.string.pause)) }
          if (item.status == DownloadStatus.PAUSED || item.status == DownloadStatus.FAILED || item.status == DownloadStatus.QUEUED) {
            TextButton(onClick = { model.resume(item.id) }, enabled = item.track != null) { Text(stringResource(R.string.resume_download)) }
          }
          TextButton(onClick = { removing = item.id }, enabled = item.status != DownloadStatus.REMOVING) { Text(stringResource(R.string.remove_download)) }
        }
        HorizontalDivider()
      }
    }
    item { Spacer(Modifier.height(16.dp)) }
  }
  if (removing != null) AlertDialog(
    onDismissRequest = { removing = null }, title = { Text(stringResource(R.string.remove_download)) },
    text = { Text(stringResource(R.string.remove_download_confirm)) },
    confirmButton = { TextButton(onClick = { removing?.let(model::remove); removing = null }) { Text(stringResource(R.string.delete)) } },
    dismissButton = { TextButton(onClick = { removing = null }) { Text(stringResource(R.string.cancel)) } },
  )
}
