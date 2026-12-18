package com.hm4uc.pear.app.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight

/** Brand red used only for playback progress and the active accent. */
val PlaybackRed = Color(0xFFFF4E45)

private val DarkColors = darkColorScheme(
  primary = Color.White, onPrimary = Color.Black,
  primaryContainer = Color(0xFF2B2B2B), onPrimaryContainer = Color.White,
  secondary = Color(0xFFAAAAAA), onSecondary = Color.Black,
  secondaryContainer = Color(0xFF2B2B2B), onSecondaryContainer = Color.White,
  tertiary = PlaybackRed, onTertiary = Color.White,
  background = Color(0xFF030303), onBackground = Color.White,
  surface = Color(0xFF030303), onSurface = Color.White,
  surfaceVariant = Color(0xFF232323), onSurfaceVariant = Color(0xFFAAAAAA),
  surfaceContainerLowest = Color.Black, surfaceContainerLow = Color(0xFF0F0F0F),
  surfaceContainer = Color(0xFF161616), surfaceContainerHigh = Color(0xFF212121),
  surfaceContainerHighest = Color(0xFF2B2B2B),
  outline = Color(0xFF717171), outlineVariant = Color(0xFF303030),
  error = Color(0xFFFF8A80), onError = Color.Black,
)

private val LightColors = lightColorScheme(
  primary = Color(0xFF0F0F0F), onPrimary = Color.White,
  primaryContainer = Color(0xFFE8E8E8), onPrimaryContainer = Color(0xFF0F0F0F),
  secondary = Color(0xFF5F5F5F), onSecondary = Color.White,
  secondaryContainer = Color(0xFFE8E8E8), onSecondaryContainer = Color(0xFF0F0F0F),
  tertiary = Color(0xFFCC0000), onTertiary = Color.White,
  background = Color.White, onBackground = Color(0xFF0F0F0F),
  surface = Color.White, onSurface = Color(0xFF0F0F0F),
  surfaceVariant = Color(0xFFF2F2F2), onSurfaceVariant = Color(0xFF5F5F5F),
  surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFAFAFA),
  surfaceContainer = Color(0xFFF6F6F6), surfaceContainerHigh = Color(0xFFF0F0F0),
  surfaceContainerHighest = Color(0xFFE8E8E8),
  outline = Color(0xFF8A8A8A), outlineVariant = Color(0xFFE0E0E0),
  error = Color(0xFFB3261E), onError = Color.White,
)

private val PearTypography = Typography().run {
  copy(
    headlineMedium = headlineMedium.copy(fontWeight = FontWeight.Bold),
    headlineSmall = headlineSmall.copy(fontWeight = FontWeight.Bold),
    titleLarge = titleLarge.copy(fontWeight = FontWeight.Bold),
  )
}

@Composable
fun PearTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
  MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, typography = PearTypography, content = content)
}
