package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.game.engine.SoundEventType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * 100% offline procedural cartoon sound effect synthesizer using AudioTrack.
 */
class SoundSynthesizer {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  @Volatile var enabled: Boolean = true
  private val sampleRate = 22050

  fun play(type: SoundEventType) {
    if (!enabled) return
    scope.launch {
      runCatching {
        val samples = when (type) {
          SoundEventType.EAT_SMALL -> toneSweep(520f, 840f, 0.08f, 0.25f)
          SoundEventType.EAT_BIG -> toneSweep(640f, 1280f, 0.16f, 0.32f)
          SoundEventType.ITEM_USE -> toneSweep(340f, 700f, 0.14f, 0.3f)
          SoundEventType.COMBO -> chordArpeggio(listOf(523f, 659f, 784f, 1046f), 0.07f)
          SoundEventType.KO -> toneSweep(440f, 920f, 0.22f, 0.35f)
          SoundEventType.PLAYER_DIE -> toneSweep(360f, 110f, 0.35f, 0.36f)
          SoundEventType.EVENT_START -> chordArpeggio(listOf(440f, 554f, 659f), 0.08f)
          SoundEventType.SLIP -> toneSweep(760f, 260f, 0.18f, 0.28f)
          SoundEventType.SHIELD_BREAK -> toneSweep(920f, 320f, 0.15f, 0.28f)
          SoundEventType.PUNCH -> toneSweep(220f, 75f, 0.14f, 0.4f)
          SoundEventType.TREASURE -> chordArpeggio(listOf(587f, 740f, 880f, 1175f), 0.08f)
        }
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
          .setBufferSizeInBytes(samples.size * 2)
          .setTransferMode(AudioTrack.MODE_STATIC)
          .build()
        track.write(samples, 0, samples.size)
        track.play()
        kotlinx.coroutines.delay(((samples.size.toFloat() / sampleRate) * 1000L).toLong() + 40L)
        track.release()
      }
    }
  }

  fun playRevenge(type: com.example.game.revenge.RevengeSoundType) {
    if (!enabled) return
    scope.launch {
      runCatching {
        val samples = when (type) {
          com.example.game.revenge.RevengeSoundType.BELL -> chordArpeggio(listOf(1046f, 1318f, 1046f), 0.09f)
          com.example.game.revenge.RevengeSoundType.PUNCH -> toneSweep(240f, 65f, 0.12f, 0.42f)
          com.example.game.revenge.RevengeSoundType.COUNTER -> chordArpeggio(listOf(659f, 988f, 1318f), 0.06f)
          com.example.game.revenge.RevengeSoundType.BOUNCE -> toneSweep(320f, 760f, 0.12f, 0.25f)
          com.example.game.revenge.RevengeSoundType.CHEER -> chordArpeggio(listOf(523f, 659f, 784f, 988f, 1046f), 0.07f)
          com.example.game.revenge.RevengeSoundType.KO -> toneSweep(520f, 95f, 0.42f, 0.40f)
          com.example.game.revenge.RevengeSoundType.FLEE -> toneSweep(420f, 1180f, 0.24f, 0.25f)
          com.example.game.revenge.RevengeSoundType.BLOCK -> toneSweep(180f, 120f, 0.07f, 0.28f)
          com.example.game.revenge.RevengeSoundType.TAUNT -> chordArpeggio(listOf(440f, 392f, 440f), 0.07f)
        }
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
          .setBufferSizeInBytes(samples.size * 2)
          .setTransferMode(AudioTrack.MODE_STATIC)
          .build()
        track.write(samples, 0, samples.size)
        track.play()
        kotlinx.coroutines.delay(((samples.size.toFloat() / sampleRate) * 1000L).toLong() + 40L)
        track.release()
      }
    }
  }

  private fun toneSweep(fStart: Float, fEnd: Float, durationSec: Float, amp: Float): ShortArray {
    val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
    val out = ShortArray(count)
    var phase = 0.0
    for (i in 0 until count) {
      val t = i.toFloat() / count
      val freq = fStart + (fEnd - fStart) * t
      val env = (1f - t) * (1f - (1f - t) * 0.2f)
      phase += 2.0 * PI * freq / sampleRate
      out[i] = (sin(phase) * amp * env * Short.MAX_VALUE).toInt().toShort()
    }
    return out
  }

  private fun chordArpeggio(freqs: List<Float>, noteSec: Float): ShortArray {
    val perNote = (sampleRate * noteSec).toInt().coerceAtLeast(1)
    val out = ShortArray(perNote * freqs.size)
    freqs.forEachIndexed { idx, freq ->
      var phase = 0.0
      val offset = idx * perNote
      for (i in 0 until perNote) {
        val t = i.toFloat() / perNote
        val env = 1f - t * 0.7f
        phase += 2.0 * PI * freq / sampleRate
        out[offset + i] = (sin(phase) * 0.26f * env * Short.MAX_VALUE).toInt().toShort()
      }
    }
    return out
  }
}
