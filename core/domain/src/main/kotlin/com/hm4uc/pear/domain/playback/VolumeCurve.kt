package com.hm4uc.pear.domain.playback

import kotlin.math.pow

// Adapted from pear-devs/pear-desktop, src/plugins/exponential-volume/index.ts (MIT).
object VolumeCurve {
  fun toAmplitude(level: Float): Float {
    require(level.isFinite() && level in 0f..1f) { "Volume must be between 0 and 1." }
    return level * level * level
  }

  fun toLevel(amplitude: Float): Float {
    require(amplitude.isFinite() && amplitude in 0f..1f) { "Amplitude must be between 0 and 1." }
    return amplitude.toDouble().pow(1.0 / 3.0).toFloat()
  }
}
