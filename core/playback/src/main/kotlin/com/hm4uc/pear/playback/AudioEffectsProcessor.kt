package com.hm4uc.pear.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.UnhandledAudioFormatException
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.abs

/**
 * Bass booster and compressor in the ExoPlayer audio sink, so they apply to streamed and downloaded audio alike.
 * The flags may change on any thread; the processor stays active and passes audio through unchanged when both are off.
 */
@androidx.annotation.OptIn(UnstableApi::class)
internal class AudioEffectsProcessor : BaseAudioProcessor() {
  @Volatile var bassBoost = false
  @Volatile var compressor = false
  private var filter: LowShelfFilter? = null
  private var dynamics: DynamicsCompressor? = null
  private var appliedBass = false
  private var appliedCompressor = false
  private var frame = FloatArray(0)

  override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
    if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT && inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT) {
      throw UnhandledAudioFormatException(inputAudioFormat)
    }
    return inputAudioFormat
  }

  override fun onFlush() {
    val format = inputAudioFormat
    filter = LowShelfFilter(format.sampleRate, format.channelCount)
    dynamics = DynamicsCompressor(format.sampleRate)
    frame = FloatArray(format.channelCount)
  }

  override fun onReset() {
    filter = null
    dynamics = null
  }

  override fun queueInput(inputBuffer: ByteBuffer) {
    val size = inputBuffer.remaining()
    if (size == 0) return
    val output = replaceOutputBuffer(size)
    val bass = bassBoost
    val compress = compressor
    val filter = filter
    val dynamics = dynamics
    // Switching an effect on starts from a clean state instead of stale history.
    if (bass && !appliedBass) filter?.reset()
    if (compress && !appliedCompressor) dynamics?.reset()
    appliedBass = bass
    appliedCompressor = compress
    if ((!bass && !compress) || filter == null || dynamics == null) {
      output.put(inputBuffer).flip()
      return
    }
    val isFloat = inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT
    val channels = inputAudioFormat.channelCount
    val frameBytes = inputAudioFormat.bytesPerFrame
    while (inputBuffer.remaining() >= frameBytes) {
      var peak = 0f
      for (channel in 0 until channels) {
        var sample = if (isFloat) inputBuffer.getFloat() else inputBuffer.getShort() / 32768f
        if (bass) sample = filter.process(sample, channel)
        frame[channel] = sample
        peak = maxOf(peak, abs(sample))
      }
      val gain = if (compress) dynamics.gain(peak) else 1f
      for (channel in 0 until channels) {
        val sample = softClip(frame[channel] * gain)
        if (isFloat) output.putFloat(sample) else output.putShort((sample * 32767f).toInt().coerceIn(-32768, 32767).toShort())
      }
    }
    inputBuffer.position(inputBuffer.limit())
    output.flip()
  }
}
