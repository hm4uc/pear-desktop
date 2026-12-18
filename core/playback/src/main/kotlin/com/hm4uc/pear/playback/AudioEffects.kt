package com.hm4uc.pear.playback

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Low-shelf biquad with the Web Audio "lowshelf" formula (Audio EQ Cookbook, shelf slope 1; Q is unused).
 * Defaults are the desktop "bass-booster" preset: pear-desktop src/plugins/equalizer/presets.ts at 5ef196ff050c.
 */
internal class LowShelfFilter(sampleRate: Int, private val channels: Int, frequencyHz: Double = 80.0, gainDb: Double = 12.0) {
  private val b0: Double
  private val b1: Double
  private val b2: Double
  private val a1: Double
  private val a2: Double
  private val state = DoubleArray(channels * 4)

  init {
    val a = 10.0.pow(gainDb / 40)
    val w0 = 2 * PI * frequencyHz / sampleRate
    val cosW = cos(w0)
    val alpha = sin(w0) / 2 * sqrt(2.0)
    val twoSqrtAAlpha = 2 * sqrt(a) * alpha
    val a0 = (a + 1) + (a - 1) * cosW + twoSqrtAAlpha
    b0 = a * ((a + 1) - (a - 1) * cosW + twoSqrtAAlpha) / a0
    b1 = 2 * a * ((a - 1) - (a + 1) * cosW) / a0
    b2 = a * ((a + 1) - (a - 1) * cosW - twoSqrtAAlpha) / a0
    a1 = -2 * ((a - 1) + (a + 1) * cosW) / a0
    a2 = ((a + 1) + (a - 1) * cosW - twoSqrtAAlpha) / a0
  }

  fun process(sample: Float, channel: Int): Float {
    val i = channel * 4
    val x = sample.toDouble()
    val y = b0 * x + b1 * state[i] + b2 * state[i + 1] - a1 * state[i + 2] - a2 * state[i + 3]
    state[i + 1] = state[i]; state[i] = x
    state[i + 3] = state[i + 2]; state[i + 2] = y
    return y.toFloat()
  }

  fun reset() = state.fill(0.0)
}

/**
 * Feed-forward peak compressor with the parameters of pear-desktop src/plugins/audio-compressor.ts at 5ef196ff050c:
 * threshold -50 dB, knee 40 dB, ratio 12, attack 0 s, release 0.25 s. Like Web Audio's DynamicsCompressorNode it
 * applies makeup gain of (1 / curve(0 dBFS))^0.6. The knee is a quadratic curve from threshold to threshold + knee.
 */
internal class DynamicsCompressor(
  sampleRate: Int,
  private val thresholdDb: Double = -50.0,
  private val kneeDb: Double = 40.0,
  private val ratio: Double = 12.0,
  releaseSeconds: Double = 0.25,
) {
  private val release = exp(-1.0 / (releaseSeconds * sampleRate))
  private val makeupDb = -0.6 * curve(0.0)
  private var reductionDb = 0.0

  /** Output level in dB for a steady input level, before makeup gain. */
  fun curve(inputDb: Double): Double {
    val over = inputDb - thresholdDb
    val slope = 1 / ratio - 1
    return when {
      over <= 0 -> inputDb
      over <= kneeDb -> inputDb + slope * over * over / (2 * kneeDb)
      else -> inputDb + slope * (over - kneeDb / 2)
    }
  }

  /** Linear gain for one frame whose loudest channel has absolute value [peak]. */
  fun gain(peak: Float): Float {
    val inputDb = if (peak > 1e-9f) 20 * log10(peak.toDouble()) else -180.0
    val target = curve(inputDb) - inputDb
    // Attack is 0 s: more reduction applies at once; less reduction recovers over the release time.
    reductionDb = if (target < reductionDb) target else target + (reductionDb - target) * release
    return 10.0.pow((reductionDb + makeupDb) / 20).toFloat()
  }

  fun reset() { reductionDb = 0.0 }
}

/** Keeps boosted peaks inside full scale; samples below 0.9 pass unchanged. */
internal fun softClip(sample: Float): Float {
  val magnitude = abs(sample)
  if (magnitude <= KNEE) return sample
  val shaped = KNEE + (1 - KNEE) * tanh((magnitude - KNEE) / (1 - KNEE))
  return if (sample < 0) -shaped else shaped
}

private const val KNEE = 0.9f
