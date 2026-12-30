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
          SoundEventType.RARE_TOILET -> toneSweep(880f, 220f, 0.28f, 0.34f)
          SoundEventType.RARE_CHICKEN -> chordArpeggio(listOf(660f, 920f, 780f, 1120f, 620f), 0.06f)
          SoundEventType.RARE_SANDAL -> toneSweep(1180f, 280f, 0.16f, 0.38f)
          SoundEventType.RARE_ROYAL -> chordArpeggio(listOf(392f, 523f, 659f, 784f, 1046f), 0.08f)
          SoundEventType.RARE_NUKE_FART -> toneSweep(150f, 52f, 0.45f, 0.42f)
          SoundEventType.RARE_DUCK -> chordArpeggio(listOf(720f, 640f, 760f), 0.06f)
          SoundEventType.RARE_GOD_GLOVE -> toneSweep(300f, 58f, 0.26f, 0.45f)
          SoundEventType.RARE_CARPET -> chordArpeggio(listOf(440f, 554f, 659f, 880f), 0.07f)
          SoundEventType.RARE_REMOTE -> toneSweep(1480f, 980f, 0.12f, 0.32f)
          SoundEventType.RARE_HELMET -> toneSweep(320f, 680f, 0.18f, 0.30f)
          SoundEventType.RARE_ICE -> chordArpeggio(listOf(1244f, 1568f, 1976f), 0.06f)
          SoundEventType.RARE_TUYUL -> toneSweep(980f, 1580f, 0.20f, 0.26f)
          SoundEventType.RARE_DANGDUT -> chordArpeggio(listOf(330f, 440f, 494f, 440f, 587f, 494f), 0.065f)
          SoundEventType.RARE_REWIND -> toneSweep(1320f, 320f, 0.32f, 0.32f)
          SoundEventType.RARE_REVIVE -> chordArpeggio(listOf(523f, 659f, 784f, 1046f, 1318f), 0.075f)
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

  fun playChestReveal(rarity: com.example.game.model.ItemRarity) {
    if (!enabled) return
    scope.launch {
      runCatching {
        val samples = when (rarity) {
          com.example.game.model.ItemRarity.COMMON -> toneSweep(440f, 620f, 0.18f, 0.28f)
          com.example.game.model.ItemRarity.RARE -> chordArpeggio(listOf(440f, 554f, 659f), 0.07f)
          com.example.game.model.ItemRarity.EPIC -> chordArpeggio(listOf(494f, 622f, 740f, 988f), 0.07f)
          com.example.game.model.ItemRarity.LEGENDARY -> chordArpeggio(listOf(523f, 659f, 784f, 1046f), 0.08f)
          com.example.game.model.ItemRarity.MYTHIC -> chordArpeggio(listOf(587f, 740f, 880f, 1175f, 1480f), 0.075f)
          com.example.game.model.ItemRarity.DIVINE -> chordArpeggio(listOf(659f, 831f, 988f, 1318f, 1661f), 0.08f)
          com.example.game.model.ItemRarity.FORBIDDEN -> chordArpeggio(listOf(220f, 330f, 440f, 659f, 880f, 1318f), 0.085f)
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
