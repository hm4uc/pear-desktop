package com.hm4uc.pear.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioEffectsTest {
  private val rate = 48_000

  private fun peakGainDb(filter: LowShelfFilter, frequencyHz: Double): Double {
    var peak = 0.0
    for (i in 0 until rate) {
      val out = filter.process((0.01 * sin(2 * PI * frequencyHz * i / rate)).toFloat(), 0)
      if (i > rate / 2) peak = maxOf(peak, abs(out.toDouble()))
    }
    return 20 * log10(peak / 0.01)
  }

  @Test fun bassBoosterRaisesLowsByTwelveDecibelsAndLeavesHighs() {
    assertEquals(12.0, peakGainDb(LowShelfFilter(rate, 1), 10.0), 0.3)
    assertEquals(0.0, peakGainDb(LowShelfFilter(rate, 1), 5_000.0), 0.2)
  }

  @Test fun compressorCurveMatchesDesktopParameters() {
    val compressor = DynamicsCompressor(rate)
    assertEquals(-60.0, compressor.curve(-60.0), 1e-9)
    assertEquals(-27.5, compressor.curve(0.0), 1e-9)
    // Full-scale input settles at curve(0) + makeup = -27.5 + 16.5 dB.
    var gain = 0f
    repeat(rate) { gain = compressor.gain(1f) }
    assertEquals(10.0.pow(-11.0 / 20), gain.toDouble(), 1e-4)
  }

  @Test fun compressorReactsAtOnceAndReleasesGradually() {
    val compressor = DynamicsCompressor(rate)
    val quiet = compressor.gain(0.0001f)
    val loud = compressor.gain(1f)
    assertTrue(loud < quiet / 10)
    val afterOneSample = compressor.gain(0.0001f)
    assertTrue(afterOneSample < quiet / 10)
    repeat(rate * 4) { compressor.gain(0.0001f) }
    assertEquals(quiet, compressor.gain(0.0001f), quiet * 1e-3f)
  }

  @Test fun softClipKeepsPeaksInFullScale() {
    assertEquals(0.5f, softClip(0.5f), 0f)
    assertTrue(softClip(4f) <= 1f && softClip(4f) > 0.9f && softClip(0.95f) < 0.95f)
    assertEquals(-softClip(4f), softClip(-4f), 0f)
  }

  @Test fun disabledProcessorPassesAudioThroughUnchanged() {
    val processor = AudioEffectsProcessor()
    processor.configure(AudioFormat(rate, 2, C.ENCODING_PCM_16BIT))
    processor.flush()
    val samples = shortArrayOf(0, 1, -1, 32767, -32768, 1234)
    val input = ByteBuffer.allocateDirect(samples.size * 2).order(ByteOrder.nativeOrder())
    samples.forEach { input.putShort(it) }
    input.flip()
    processor.queueInput(input)
    val output = processor.output
    assertArrayEquals(samples, ShortArray(samples.size) { output.getShort() })
  }

  @Test fun enabledBassBoostChangesLowFrequencyPcm() {
    val processor = AudioEffectsProcessor()
    processor.configure(AudioFormat(rate, 1, C.ENCODING_PCM_16BIT))
    processor.flush()
    processor.bassBoost = true
    val input = ByteBuffer.allocateDirect(rate * 2).order(ByteOrder.nativeOrder())
    repeat(rate) { input.putShort((1000 * sin(2 * PI * 40 * it / rate)).toInt().toShort()) }
    input.flip()
    processor.queueInput(input)
    val output = processor.output
    var peak = 0
    while (output.hasRemaining()) peak = maxOf(peak, abs(output.getShort().toInt()))
    assertTrue("peak $peak", peak > 3_000)
  }
}
