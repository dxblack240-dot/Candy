package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight 100% offline synthesized PCM sound effects engine.
 * Runs off the main thread so the 60 FPS Compose render loop stays uninterrupted.
 */
class CandySoundEngine {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private val sampleRate = 22050
  @Volatile var enabled: Boolean = true

  fun playSwap() {
    if (!enabled) return
    playTone(startFreq = 380.0, endFreq = 540.0, durationMs = 70, gain = 0.22)
  }

  fun playInvalidSwap() {
    if (!enabled) return
    playTone(startFreq = 260.0, endFreq = 170.0, durationMs = 110, gain = 0.25)
  }

  fun playMatch(comboStep: Int) {
    if (!enabled) return
    val baseFreq = 440.0 * Math.pow(1.12246, (comboStep.coerceIn(1, 8) - 1).toDouble())
    playTone(startFreq = baseFreq, endFreq = baseFreq * 1.25, durationMs = 110, gain = 0.28)
  }

  fun playSpecialBlast() {
    if (!enabled) return
    playSequence(listOf(620.0 to 70, 880.0 to 90, 1180.0 to 130), gain = 0.30)
  }

  fun playWinFanfare() {
    if (!enabled) return
    playSequence(
      listOf(523.25 to 90, 659.25 to 90, 783.99 to 100, 1046.5 to 220),
      gain = 0.30,
    )
  }

  fun playFail() {
    if (!enabled) return
    playSequence(listOf(392.0 to 130, 349.23 to 130, 293.66 to 210), gain = 0.25)
  }

  private fun playTone(startFreq: Double, endFreq: Double, durationMs: Int, gain: Double) {
    scope.launch {
      try {
        val count = (sampleRate * durationMs) / 1000
        val samples = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
          val t = i.toDouble() / count
          val freq = startFreq + (endFreq - startFreq) * t
          val env = (1.0 - t) * exp(-2.5 * t)
          phase += 2.0 * PI * freq / sampleRate
          samples[i] = (sin(phase) * env * gain * Short.MAX_VALUE).toInt().toShort()
        }
        writePcm(samples)
      } catch (_: Throwable) {
      }
    }
  }

  private fun playSequence(notes: List<Pair<Double, Int>>, gain: Double) {
    scope.launch {
      try {
        val totalSamples = notes.sumOf { (sampleRate * it.second) / 1000 }
        val samples = ShortArray(totalSamples)
        var offset = 0
        for ((freq, ms) in notes) {
          val count = (sampleRate * ms) / 1000
          var phase = 0.0
          for (i in 0 until count) {
            val t = i.toDouble() / count
            val env = (1.0 - t * 0.85) * exp(-1.8 * t)
            phase += 2.0 * PI * freq / sampleRate
            if (offset + i < totalSamples) {
              samples[offset + i] = (sin(phase) * env * gain * Short.MAX_VALUE).toInt().toShort()
            }
          }
          offset += count
        }
        writePcm(samples)
      } catch (_: Throwable) {
      }
    }
  }

  private fun writePcm(samples: ShortArray) {
    val bufferBytes = samples.size * 2
    val track = AudioTrack.Builder()
      .setAudioAttributes(
        AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_GAME)
          .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
          .build(),
      )
      .setAudioFormat(
        AudioFormat.Builder()
          .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
          .setSampleRate(sampleRate)
          .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
          .build(),
      )
      .setTransferMode(AudioTrack.MODE_STATIC)
      .setBufferSizeInBytes(bufferBytes)
      .build()

    try {
      track.write(samples, 0, samples.size)
      track.play()
      Thread.sleep((samples.size * 1000L / sampleRate) + 30L)
    } finally {
      runCatching {
        track.stop()
        track.release()
      }
    }
  }
}
