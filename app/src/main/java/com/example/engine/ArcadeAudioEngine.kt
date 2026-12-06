package com.example.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight zero-asset procedural arcade sound synthesizer + tactile haptics controller.
 */
class ArcadeAudioEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 22050
    private val pcmCache = mutableMapOf<SoundCue, ShortArray>()

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var hapticsEnabled: Boolean = true

    private val vibrator: Vibrator? by lazy {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                mgr?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull()
    }

    init {
        // Pre-synthesize compact arcade waveforms in background
        scope.launch {
            SoundCue.entries.forEach { cue ->
                pcmCache[cue] = synthesizeCue(cue)
            }
        }
    }

    fun play(cue: SoundCue) {
        if (!soundEnabled) return
        val samples = pcmCache[cue] ?: return
        scope.launch {
            runCatching {
                val byteCount = samples.size * 2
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
                    .setBufferSizeInBytes(byteCount.coerceAtLeast(1024))
                    .build()

                track.write(samples, 0, samples.size)
                track.play()
                val durationMs = (samples.size * 1000L) / sampleRate + 40L
                kotlinx.coroutines.delay(durationMs)
                track.stop()
                track.release()
            }
        }
    }

    fun vibrateLight() {
        if (!hapticsEnabled) return
        vibrate(durationMs = 14L, amplitude = 70)
    }

    fun vibrateHeavy() {
        if (!hapticsEnabled) return
        vibrate(durationMs = 34L, amplitude = 175)
    }

    private fun vibrate(durationMs: Long, amplitude: Int) {
        runCatching {
            val vib = vibrator ?: return
            if (!vib.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
        }
    }

    fun release() {
        scope.cancel()
    }

    private fun synthesizeCue(cue: SoundCue): ShortArray = when (cue) {
        SoundCue.FLIPPER -> synthSweep(180f, 340f, 0.045f, 0.28f)
        SoundCue.PLUNGER -> synthSweep(160f, 520f, 0.14f, 0.32f)
        SoundCue.BUMPER -> synthSweep(520f, 960f, 0.075f, 0.34f)
        SoundCue.SLINGSHOT -> synthSweep(390f, 680f, 0.06f, 0.3f)
        SoundCue.TARGET -> synthSweep(640f, 880f, 0.07f, 0.3f)
        SoundCue.ROLLOVER -> synthSweep(820f, 1180f, 0.06f, 0.26f)
        SoundCue.BANK_CLEAR -> synthArpeggio(floatArrayOf(523f, 659f, 784f, 1046f), 0.055f, 0.32f)
        SoundCue.POWER_ORB -> synthArpeggio(floatArrayOf(587f, 880f, 1175f), 0.06f, 0.34f)
        SoundCue.MULTIBALL -> synthArpeggio(floatArrayOf(440f, 659f, 880f, 1318f), 0.065f, 0.36f)
        SoundCue.BOSS_HIT -> synthSweep(240f, 110f, 0.12f, 0.42f)
        SoundCue.BOSS_DEFEAT -> synthArpeggio(floatArrayOf(262f, 392f, 523f, 784f, 1046f), 0.08f, 0.4f)
        SoundCue.CRIT -> synthSweep(940f, 1480f, 0.09f, 0.34f)
        SoundCue.AEGIS_SAVE -> synthArpeggio(floatArrayOf(494f, 740f), 0.07f, 0.34f)
        SoundCue.DRAIN -> synthSweep(320f, 95f, 0.26f, 0.36f)
        SoundCue.FLOOR_CLEAR -> synthArpeggio(floatArrayOf(523f, 659f, 784f, 1046f, 1318f), 0.075f, 0.36f)
        SoundCue.RELIC_PICK -> synthArpeggio(floatArrayOf(440f, 554f, 659f, 880f), 0.06f, 0.32f)
        SoundCue.NUDGE -> synthSweep(140f, 90f, 0.06f, 0.28f)
        SoundCue.TILT -> synthSweep(210f, 130f, 0.22f, 0.38f)
    }

    private fun synthSweep(startHz: Float, endHz: Float, durationSec: Float, volume: Float): ShortArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-4.5 * t).toFloat() * (1f - t * 0.2f)
            val sample = (sin(phase).toFloat() * 0.75f + sin(phase * 2.0).toFloat() * 0.25f) * env * volume
            out[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthArpeggio(notes: FloatArray, noteDurSec: Float, volume: Float): ShortArray {
        val noteSamples = (sampleRate * noteDurSec).toInt().coerceAtLeast(1)
        val out = ShortArray(noteSamples * notes.size)
        for (nIdx in notes.indices) {
            val freq = notes[nIdx]
            val offset = nIdx * noteSamples
            for (i in 0 until noteSamples) {
                val t = i.toFloat() / noteSamples
                val phase = 2.0 * PI * freq * i / sampleRate
                val env = exp(-3.2 * t).toFloat()
                val sample = sin(phase).toFloat() * env * volume
                out[offset + i] = (sample * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
            }
        }
        return out
    }
}
