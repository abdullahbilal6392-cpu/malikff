package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight, deadlock-free procedural PCM synthesizer.
 * Uses a single serialized playback guard to prevent AudioTrack leaks or main-thread stalls.
 */
class SoundEngine {

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  @Volatile private var sfxEnabled = true
  @Volatile private var musicEnabled = false
  @Volatile private var isForeground = true

  private var musicJob: Job? = null
  private var sfxJob: Job? = null
  @Volatile private var currentOneShotTrack: AudioTrack? = null
  private val lastPlayMs = AtomicLong(0L)

  private val sampleRate = 22050

  fun updateSettings(sfx: Boolean, music: Boolean) {
    sfxEnabled = sfx
    if (musicEnabled != music) {
      musicEnabled = music
      refreshMusicLoop()
    }
  }

  fun onAppForegroundChanged(foreground: Boolean) {
    isForeground = foreground
    refreshMusicLoop()
  }

  fun playTap() {
    if (!sfxEnabled) return
    playToneSequence(freqs = doubleArrayOf(580.0), durationMs = 40, volume = 0.20f)
  }

  fun playRotate() {
    if (!sfxEnabled) return
    playToneSequence(freqs = doubleArrayOf(440.0, 660.0), durationMs = 65, volume = 0.24f)
  }

  fun playSlide() {
    if (!sfxEnabled) return
    val now = System.currentTimeMillis()
    if (now - lastPlayMs.getAndSet(now) < 35L) return
    sfxJob?.cancel()
    sfxJob = scope.launch {
      runCatching {
        val count = (sampleRate * 0.14).toInt()
        val buffer = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
          val t = i.toDouble() / count
          val freq = 340.0 + 460.0 * t
          phase += 2.0 * PI * freq / sampleRate
          val env = sin(PI * t) * 0.24
          buffer[i] = (sin(phase) * env * Short.MAX_VALUE).toInt().toShort()
        }
        playSingleBufferSafely(buffer)
      }
    }
  }

  fun playBlocked() {
    if (!sfxEnabled) return
    playToneSequence(freqs = doubleArrayOf(155.0, 115.0), durationMs = 95, volume = 0.28f)
  }

  fun playUnlock() {
    if (!sfxEnabled) return
    playToneSequence(freqs = doubleArrayOf(523.25, 659.25, 783.99), durationMs = 180, volume = 0.28f)
  }

  fun playWin() {
    if (!sfxEnabled) return
    playToneSequence(
      freqs = doubleArrayOf(523.25, 659.25, 783.99, 1046.50),
      durationMs = 380,
      volume = 0.30f,
    )
  }

  private fun refreshMusicLoop() {
    if (musicEnabled && isForeground) {
      if (musicJob?.isActive == true) return
      musicJob = scope.launch {
        runCatching {
          val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
          )
          if (minBuf <= 0) return@runCatching
          val track = AudioTrack.Builder()
            .setAudioAttributes(
              AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            )
            .setAudioFormat(
              AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
            )
            .setBufferSizeInBytes(minBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

          track.play()

          // 8-chord progression (Fmaj7 - G6 - Em7 - Am9 - Dm9 - G13sus - Cmaj7 - Am7)
          // Each chord has [bass, padLow, padMid, padHigh] + 8 eighth-note melody steps (0.0 = rest)
          val chordPads = arrayOf(
            doubleArrayOf(174.61, 261.63, 329.63, 440.00), // Fmaj7
            doubleArrayOf(196.00, 293.66, 392.00, 493.88), // G6
            doubleArrayOf(164.81, 246.94, 329.63, 392.00), // Em7
            doubleArrayOf(220.00, 329.63, 392.00, 493.88), // Am9
            doubleArrayOf(146.83, 261.63, 329.63, 440.00), // Dm9
            doubleArrayOf(196.00, 293.66, 349.23, 440.00), // G13sus
            doubleArrayOf(130.81, 261.63, 329.63, 493.88), // Cmaj7
            doubleArrayOf(220.00, 261.63, 392.00, 523.25), // Am7
          )
          val arpeggios = arrayOf(
            doubleArrayOf(523.25, 659.25, 880.00, 659.25, 783.99, 659.25, 523.25, 0.0),
            doubleArrayOf(587.33, 783.99, 987.77, 783.99, 880.00, 783.99, 587.33, 0.0),
            doubleArrayOf(493.88, 659.25, 783.99, 659.25, 987.77, 783.99, 659.25, 0.0),
            doubleArrayOf(523.25, 659.25, 783.99, 987.77, 880.00, 659.25, 523.25, 0.0),
            doubleArrayOf(587.33, 698.46, 880.00, 1046.50, 880.00, 698.46, 587.33, 0.0),
            doubleArrayOf(587.33, 783.99, 880.00, 783.99, 698.46, 659.25, 587.33, 0.0),
            doubleArrayOf(523.25, 659.25, 783.99, 987.77, 1046.50, 783.99, 659.25, 0.0),
            doubleArrayOf(523.25, 659.25, 783.99, 880.00, 1046.50, 880.00, 783.99, 523.25),
          )
          val shimmerNotes = doubleArrayOf(
            1046.50, 0.0, 1174.66, 1318.51, 1046.50, 1174.66, 1318.51, 1046.50
          )

          val stepSamples = (sampleRate * 0.34).toInt() // ~88 BPM eighth-note grid
          val barSteps = 8
          val totalBars = chordPads.size
          val delayLen = (sampleRate * 0.34).toInt()
          val delayBuf = FloatArray(delayLen)
          var delayIdx = 0
          var delayLp = 0.0

          val chunkSamples = 1024
          val chunk = ShortArray(chunkSamples)

          var sampleCounter = 0L
          var padPhase0 = 0.0
          var padPhase1 = 0.0
          var padPhase2 = 0.0
          var padPhase3 = 0.0
          var melPhase = 0.0
          var shimPhase = 0.0

          var lastStep = -1
          var activeMelFreq = 523.25
          var activeShimFreq = 0.0
          var melElapsed = 0.0
          var shimElapsed = 0.0
          val dt = 1.0 / sampleRate

          try {
            while (isActive && musicEnabled && isForeground) {
              for (i in 0 until chunkSamples) {
                val totalSteps = (sampleCounter / stepSamples).toInt()
                val stepInBar = totalSteps % barSteps
                val barIdx = (totalSteps / barSteps) % totalBars

                if (totalSteps != lastStep) {
                  lastStep = totalSteps
                  val nextMel = arpeggios[barIdx][stepInBar]
                  if (nextMel > 0.0) {
                    activeMelFreq = nextMel
                    melElapsed = 0.0
                  }
                  if (stepInBar == 0) {
                    val shim = shimmerNotes[barIdx]
                    if (shim > 0.0) {
                      activeShimFreq = shim
                      shimElapsed = 0.0
                    }
                  }
                }

                val pad = chordPads[barIdx]
                val barProgress = ((sampleCounter % (stepSamples * barSteps)).toDouble()) /
                  (stepSamples * barSteps)
                val barEnvelope = sin(PI * barProgress).coerceAtLeast(0.18)

                padPhase0 += 2.0 * PI * pad[0] * dt
                padPhase1 += 2.0 * PI * pad[1] * dt
                padPhase2 += 2.0 * PI * pad[2] * dt
                padPhase3 += 2.0 * PI * pad[3] * dt

                if (padPhase0 > 2.0 * PI) padPhase0 -= 2.0 * PI
                if (padPhase1 > 2.0 * PI) padPhase1 -= 2.0 * PI
                if (padPhase2 > 2.0 * PI) padPhase2 -= 2.0 * PI
                if (padPhase3 > 2.0 * PI) padPhase3 -= 2.0 * PI

                val padSignal = (
                  0.45 * sin(padPhase0) +
                    0.24 * sin(padPhase1) +
                    0.18 * sin(padPhase2) +
                    0.13 * sin(padPhase3)
                  ) * barEnvelope * 0.24

                melPhase += 2.0 * PI * activeMelFreq * dt
                if (melPhase > 2.0 * PI) melPhase -= 2.0 * PI
                val melAttack = 1.0 - exp(-melElapsed / 0.014)
                val melDecay = exp(-4.3 * melElapsed)
                val melEnv = melAttack * melDecay
                val melTone = sin(melPhase) +
                  0.28 * sin(2.0 * melPhase) * exp(-6.0 * melElapsed) +
                  0.10 * sin(3.0 * melPhase) * exp(-10.0 * melElapsed)
                val dryMel = melTone * melEnv * 0.22

                var dryShim = 0.0
                if (activeShimFreq > 0.0 && shimElapsed < 1.6) {
                  shimPhase += 2.0 * PI * activeShimFreq * dt
                  if (shimPhase > 2.0 * PI) shimPhase -= 2.0 * PI
                  val sEnv = (1.0 - exp(-shimElapsed / 0.025)) * exp(-2.4 * shimElapsed)
                  dryShim = sin(shimPhase) * sEnv * 0.11
                }

                val delayedRaw = delayBuf[delayIdx].toDouble()
                delayLp += 0.42 * (delayedRaw - delayLp)
                val echoInput = dryMel + dryShim + delayLp * 0.30
                delayBuf[delayIdx] = echoInput.toFloat()
                delayIdx = (delayIdx + 1) % delayLen

                val fadeIn = (sampleCounter.toDouble() / (sampleRate * 0.5)).coerceIn(0.0, 1.0)
                val mixed = (padSignal + dryMel + dryShim + delayLp * 0.28) * fadeIn * 0.62
                val clamped = mixed.coerceIn(-0.92, 0.92)
                chunk[i] = (clamped * Short.MAX_VALUE).toInt().toShort()

                sampleCounter++
                melElapsed += dt
                shimElapsed += dt
              }
              track.write(chunk, 0, chunk.size)
            }
          } finally {
            runCatching {
              track.pause()
              track.flush()
              track.stop()
              track.release()
            }
          }
        }
      }
    } else {
      musicJob?.cancel()
      musicJob = null
    }
  }

  private fun playToneSequence(freqs: DoubleArray, durationMs: Int, volume: Float) {
    val now = System.currentTimeMillis()
    if (now - lastPlayMs.getAndSet(now) < 30L) return
    sfxJob?.cancel()
    sfxJob = scope.launch {
      runCatching {
        val totalSamples = (sampleRate * durationMs / 1000.0).toInt().coerceAtLeast(1)
        val perNote = (totalSamples / freqs.size).coerceAtLeast(1)
        val buffer = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
          val noteIndex = (i / perNote).coerceAtMost(freqs.lastIndex)
          val localIdx = i % perNote
          val t = i.toDouble() / sampleRate
          val localRatio = localIdx.toDouble() / perNote
          val env = exp(-3.5 * localRatio) * volume
          buffer[i] = (sin(2.0 * PI * freqs[noteIndex] * t) * env * Short.MAX_VALUE).toInt().toShort()
        }
        playSingleBufferSafely(buffer)
      }
    }
  }

  private fun playSingleBufferSafely(buffer: ShortArray) {
    runCatching {
      currentOneShotTrack?.let { old ->
        runCatching {
          old.stop()
          old.release()
        }
      }
      val byteLen = buffer.size * 2
      val track = AudioTrack.Builder()
        .setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        )
        .setAudioFormat(
          AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(sampleRate)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        )
        .setBufferSizeInBytes(byteLen)
        .setTransferMode(AudioTrack.MODE_STATIC)
        .build()

      currentOneShotTrack = track
      track.write(buffer, 0, buffer.size)
      track.play()
    }
  }
}
