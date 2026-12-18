package com.hm4uc.pear.app.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val SAMPLE = 16

/** A backdrop tint taken from the cover, pulled towards the theme background so text stays legible. */
@Composable
fun rememberArtworkTint(url: String?, background: Color): Color {
  val context = LocalContext.current
  val foreground = MaterialTheme.colorScheme.onSurfaceVariant
  val tint by produceState(background, url, background, foreground) {
    value = background
    if (url == null) return@produceState
    val request = ImageRequest.Builder(context).data(url).size(SAMPLE).allowHardware(false).build()
    val result = SingletonImageLoader.get(context).execute(request) as? SuccessResult ?: return@produceState
    val average = withContext(Dispatchers.Default) {
      val bitmap = result.image.toBitmap(SAMPLE, SAMPLE)
      val pixels = IntArray(SAMPLE * SAMPLE)
      bitmap.getPixels(pixels, 0, SAMPLE, 0, 0, SAMPLE, SAMPLE)
      Color(
        pixels.sumOf { android.graphics.Color.red(it) } / pixels.size,
        pixels.sumOf { android.graphics.Color.green(it) } / pixels.size,
        pixels.sumOf { android.graphics.Color.blue(it) } / pixels.size,
      )
    }
    var blend = 0.45f
    var candidate = lerp(average, background, blend)
    val ink = foreground.luminance()
    while (blend < 1f) {
      val paper = candidate.luminance()
      if ((maxOf(ink, paper) + 0.05f) / (minOf(ink, paper) + 0.05f) >= 4.5f) break
      blend = (blend + 0.05f).coerceAtMost(1f)
      candidate = lerp(average, background, blend)
    }
    value = candidate
  }
  return animateColorAsState(tint, label = "artwork tint").value
}
