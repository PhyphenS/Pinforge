package com.example.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

enum class MusicTrack {
    HANGAR,
    PLAYFIELD,
    BOSS,
}

/**
 * Snapshot of live pinball state that continuously modulates the YM2612 FM soundtrack.
 */
data class ReactiveMusicState(
    val comboCount: Int = 0,
    val activeBallCount: Int = 1,
    val overdriveActive: Boolean = false,
    val fireballActive: Boolean = false,
    val chronoActive: Boolean = false,
    val ballWaitingInShooter: Boolean = false,
    val bossHpRatio: Float = 1f,
)

/**
 * Real-time Sega Genesis / Mega Drive-inspired Yamaha YM2612 FM + SN76489 PSG music engine.
 *
 * Features:
 * - Authentic FM Slap Bass (high-index attack transient -> warm sub fundamental, 2-op + feedback)
 * - YM2612 Brassy FM Lead with self-feedback, detuned dual-carrier chorus, and vibrato
 * - High-ratio YM2612 Metallic FM Bell / Electric Piano stabs
 * - SN76489 PSG Square Arpeggio layer that fades in with combo & action energy
 * - Crunchy 8-bit Genesis DAC-style Kick, Metallic FM+Noise Snare, and Sizzling Hi-Hats
 * - Live Pinball Reactivity: key-locked FM stingers on bumpers/targets/rollovers, dynamic stem
 *   layering, tempo & octave shifts on Multiball/Overdrive/Chrono, and drain tension drops.
 */
class ChiptuneMusicEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 22050

    @Volatile
    private var enabled: Boolean = true

    @Volatile
    private var appInForeground: Boolean = true

    @Volatile
    private var ducked: Boolean = false

    @Volatile
    private var currentTrack: MusicTrack = MusicTrack.HANGAR

    @Volatile
    private var trackChanged: Boolean = false

    @Volatile
    private var reactiveState: ReactiveMusicState = ReactiveMusicState()

    // Lock-free reactive triggers written from game loop, read/decayed in synth audio loop
    @Volatile
    private var actionEnergy: Float = 0f

    @Volatile
    private var brightnessBoost: Float = 0f

    @Volatile
    private var drainDropoutSec: Float = 0f

    @Volatile
    private var bossHitPunch: Float = 0f

    @Volatile
    private var plungerSwellSec: Float = 0f

    // Pending key-locked FM stinger event
    @Volatile
    private var stingerSeq: Int = 0

    @Volatile
    private var stingerKind: StingerKind = StingerKind.NONE

    @Volatile
    private var stingerDegreeOffset: Int = 0

    private enum class StingerKind {
        NONE,
        BUMPER_BELL,
        SLING_SLAP,
        TARGET_BRASS,
        BANK_FANFARE,
        ROLLOVER_CHIME,
        POWER_SURGE,
        BOSS_IMPACT,
    }

    private var playbackJob: Job? = null

    fun setEnabled(isEnabled: Boolean) {
        enabled = isEnabled
        syncPlaybackState()
    }

    fun setForeground(inForeground: Boolean) {
        appInForeground = inForeground
        syncPlaybackState()
    }

    fun setDucked(isDucked: Boolean) {
        ducked = isDucked
    }

    fun setTrack(track: MusicTrack) {
        if (currentTrack != track) {
            currentTrack = track
            trackChanged = true
            actionEnergy = 0.15f
            drainDropoutSec = 0f
            bossHitPunch = 0f
        }
        syncPlaybackState()
    }

    fun updateReactiveState(state: ReactiveMusicState) {
        reactiveState = state
    }

    fun onPinballCue(cue: SoundCue, comboCount: Int) {
        when (cue) {
            SoundCue.BUMPER -> {
                actionEnergy = (actionEnergy + 0.22f).coerceAtMost(1f)
                brightnessBoost = (brightnessBoost + 0.35f).coerceAtMost(1f)
                triggerStinger(StingerKind.BUMPER_BELL, comboCount)
            }

            SoundCue.SLINGSHOT -> {
                actionEnergy = (actionEnergy + 0.16f).coerceAtMost(1f)
                brightnessBoost = (brightnessBoost + 0.25f).coerceAtMost(1f)
                triggerStinger(StingerKind.SLING_SLAP, comboCount)
            }

            SoundCue.TARGET -> {
                actionEnergy = (actionEnergy + 0.20f).coerceAtMost(1f)
                brightnessBoost = (brightnessBoost + 0.30f).coerceAtMost(1f)
                triggerStinger(StingerKind.TARGET_BRASS, comboCount)
            }

            SoundCue.BANK_CLEAR, SoundCue.FLOOR_CLEAR, SoundCue.BOSS_DEFEAT -> {
                actionEnergy = 1f
                brightnessBoost = 1f
                triggerStinger(StingerKind.BANK_FANFARE, 0)
            }

            SoundCue.ROLLOVER -> {
                actionEnergy = (actionEnergy + 0.14f).coerceAtMost(1f)
                triggerStinger(StingerKind.ROLLOVER_CHIME, comboCount)
            }

            SoundCue.POWER_ORB, SoundCue.MULTIBALL, SoundCue.CRIT, SoundCue.AEGIS_SAVE -> {
                actionEnergy = 1f
                brightnessBoost = 1f
                triggerStinger(StingerKind.POWER_SURGE, comboCount)
            }

            SoundCue.BOSS_HIT -> {
                actionEnergy = 1f
                bossHitPunch = 1f
                brightnessBoost = 1f
                triggerStinger(StingerKind.BOSS_IMPACT, comboCount)
            }

            SoundCue.PLUNGER -> {
                plungerSwellSec = 0.55f
                actionEnergy = (actionEnergy + 0.35f).coerceAtMost(1f)
            }

            SoundCue.FLIPPER -> {
                actionEnergy = (actionEnergy + 0.04f).coerceAtMost(1f)
            }

            SoundCue.NUDGE -> {
                brightnessBoost = (brightnessBoost + 0.2f).coerceAtMost(1f)
            }

            SoundCue.DRAIN -> {
                drainDropoutSec = 0.65f
                actionEnergy = (actionEnergy * 0.25f)
            }

            SoundCue.RELIC_PICK -> {
                triggerStinger(StingerKind.BANK_FANFARE, 0)
            }

            SoundCue.TILT -> {
                drainDropoutSec = 0.45f
            }
        }
    }

    private fun triggerStinger(kind: StingerKind, degreeOffset: Int) {
        stingerKind = kind
        stingerDegreeOffset = degreeOffset
        stingerSeq++
    }

    fun release() {
        stopPlayback()
        scope.cancel()
    }

    private fun syncPlaybackState() {
        val shouldPlay = enabled && appInForeground
        if (shouldPlay && (playbackJob == null || playbackJob?.isActive != true)) {
            startPlayback()
        } else if (!shouldPlay) {
            stopPlayback()
        }
    }

    private fun startPlayback() {
        playbackJob?.cancel()
        playbackJob = scope.launch {
            runCatching {
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                ).coerceAtLeast(2048)

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setBufferSizeInBytes(minBuf * 2)
                    .build()

                try {
                    track.play()
                    val chunkSize = 768
                    val buffer = ShortArray(chunkSize)
                    val dt = 1.0f / sampleRate

                    // Sequencer phase (continuous floating-point step clock so tempo changes smoothly!)
                    var stepClock = 0.0
                    var lastStepIndex = -1
                    var stepAgeSec = 0f

                    // YM2612 FM Operator Phases & Feedback memory
                    var bassCarPhase = 0.0
                    var bassMod1Phase = 0.0
                    var bassMod2Phase = 0.0
                    var bassPrevMod = 0.0

                    var leadCar1Phase = 0.0
                    var leadCar2Phase = 0.0
                    var leadModPhase = 0.0
                    var leadPrevOut = 0.0

                    var epCarPhase = 0.0
                    var epModPhase = 0.0

                    var psgArpPhase = 0.0

                    // Percussion state
                    var kickPhase = 0.0
                    var snareTonePhase = 0.0
                    var lfsr = 0x5A3D

                    // Interactive FM Stinger Voice (key-locked to active chord!)
                    var seenStingerSeq = stingerSeq
                    var activeStingerKind = StingerKind.NONE
                    var stingerAgeSec = 10f
                    var stingerFreq1 = 440.0
                    var stingerFreq2 = 660.0
                    var stingerCar1Phase = 0.0
                    var stingerMod1Phase = 0.0
                    var stingerCar2Phase = 0.0
                    var stingerMod2Phase = 0.0

                    // Smoothed musical parameters
                    var smoothGain = 0f
                    var smoothTempoScale = 1f
                    var smoothEnergy = 0f
                    var smoothBrightness = 0f
                    var sampleCount = 0L

                    while (isActive && enabled && appInForeground) {
                        if (trackChanged) {
                            trackChanged = false
                            stepClock = 0.0
                            lastStepIndex = -1
                            stepAgeSec = 0f
                        }

                        val pattern = patternFor(currentTrack)
                        val rState = reactiveState

                        // Dynamic tempo modulation: Multiball/Overdrive speeds up, Chrono slows down, Low-HP Boss intensifies!
                        val targetTempoScale = when {
                            rState.chronoActive -> 0.72f
                            rState.activeBallCount >= 3 -> 1.14f
                            rState.activeBallCount == 2 || rState.overdriveActive -> 1.08f
                            currentTrack == MusicTrack.BOSS && rState.bossHpRatio < 0.45f -> 1.07f
                            else -> 1.0f
                        }

                        // Target musical energy derived from live combo + interactions + multiball/overdrive
                        val comboFloor = (rState.comboCount / 10f).coerceIn(0f, 0.85f)
                        val modeBoost = (if (rState.activeBallCount > 1) 0.45f else 0f) +
                            (if (rState.overdriveActive || rState.fireballActive) 0.45f else 0f)
                        val targetEnergy = (actionEnergy + comboFloor * 0.55f + modeBoost).coerceIn(0f, 1f)
                        val targetGain = if (ducked) 0.11f else 0.28f

                        // Decay transient interaction boosts smoothly per buffer
                        val chunkDurSec = chunkSize.toFloat() / sampleRate.toFloat()
                        actionEnergy = (actionEnergy - chunkDurSec * 0.18f).coerceAtLeast(0f)
                        brightnessBoost = (brightnessBoost - chunkDurSec * 1.15f).coerceAtLeast(0f)
                        bossHitPunch = (bossHitPunch - chunkDurSec * 2.4f).coerceAtLeast(0f)
                        if (drainDropoutSec > 0f) {
                            drainDropoutSec = (drainDropoutSec - chunkDurSec).coerceAtLeast(0f)
                        }
                        if (plungerSwellSec > 0f) {
                            plungerSwellSec = (plungerSwellSec - chunkDurSec).coerceAtLeast(0f)
                        }

                        for (i in 0 until chunkSize) {
                            smoothTempoScale += (targetTempoScale - smoothTempoScale) * 0.0008f
                            smoothEnergy += (targetEnergy - smoothEnergy) * 0.0012f
                            smoothBrightness += (brightnessBoost - smoothBrightness) * 0.004f
                            smoothGain += (targetGain - smoothGain) * 0.002f

                            val stepsPerSec = (pattern.bpm * smoothTempoScale * 4.0) / 60.0
                            stepClock += stepsPerSec / sampleRate
                            val totalStep = stepClock.toInt()
                            val stepIdx = totalStep % pattern.length
                            val chord = pattern.chords[(stepIdx / 8) % pattern.chords.size]

                            if (totalStep != lastStepIndex) {
                                lastStepIndex = totalStep
                                stepAgeSec = 0f
                                kickPhase = 0.0
                                snareTonePhase = 0.0
                            }

                            val stepDurSec = (1.0 / stepsPerSec).toFloat()
                            val stepFrac = (stepAgeSec / stepDurSec).coerceIn(0f, 1.5f)

                            // Check if a new pinball interaction triggered a key-locked YM2612 stinger
                            if (seenStingerSeq != stingerSeq) {
                                seenStingerSeq = stingerSeq
                                activeStingerKind = stingerKind
                                stingerAgeSec = 0f
                                stingerCar1Phase = 0.0
                                stingerMod1Phase = 0.0
                                stingerCar2Phase = 0.0
                                stingerMod2Phase = 0.0

                                val scale = pattern.scaleMidi
                                val deg = (stingerDegreeOffset.coerceAtLeast(0)) % scale.size
                                val octaveLift = if (stingerDegreeOffset >= scale.size) 12 else 0
                                val rootMidi = chord[0]

                                when (activeStingerKind) {
                                    StingerKind.BUMPER_BELL -> {
                                        val note = scale[deg] + 12 + octaveLift
                                        stingerFreq1 = midiToHz(note.coerceAtMost(96))
                                        stingerFreq2 = midiToHz((note + 7).coerceAtMost(100))
                                    }

                                    StingerKind.SLING_SLAP -> {
                                        stingerFreq1 = midiToHz(rootMidi - 12)
                                        stingerFreq2 = midiToHz(rootMidi)
                                    }

                                    StingerKind.TARGET_BRASS -> {
                                        val note = chord[deg % chord.size] + 12
                                        stingerFreq1 = midiToHz(note)
                                        stingerFreq2 = midiToHz(note + 7)
                                    }

                                    StingerKind.BANK_FANFARE -> {
                                        stingerFreq1 = midiToHz(chord[0] + 12)
                                        stingerFreq2 = midiToHz(chord[2] + 12)
                                    }

                                    StingerKind.ROLLOVER_CHIME -> {
                                        stingerFreq1 = midiToHz(chord[2] + 24)
                                        stingerFreq2 = midiToHz(chord[1] + 24)
                                    }

                                    StingerKind.POWER_SURGE -> {
                                        stingerFreq1 = midiToHz(chord[0] + 12)
                                        stingerFreq2 = midiToHz(chord[0] + 24)
                                    }

                                    StingerKind.BOSS_IMPACT -> {
                                        stingerFreq1 = midiToHz(chord[0] - 12)
                                        stingerFreq2 = midiToHz(chord[0] - 5)
                                    }

                                    StingerKind.NONE -> Unit
                                }
                            }

                            val isDraining = drainDropoutSec > 0f
                            val pitchDropFactor = if (isDraining) {
                                (1.0 - (0.65 - drainDropoutSec).coerceIn(0.0, 0.5) * 0.45)
                            } else {
                                1.0
                            }
                            val chronoMellow = if (rState.chronoActive) 0.55f else 1.0f

                            // -------------------------------------------------------
                            // CH 1: YM2612 SLAP / METALLIC FM BASS (The Genesis Signature!)
                            // Carrier (1x) modulated by Mod1 (2x) + Feedback Mod2 (1x)
                            // -------------------------------------------------------
                            var bassOut = 0f
                            val bassMidi = pattern.bass[stepIdx]
                            if (bassMidi > 0 && !isDraining) {
                                val bassFreq = midiToHz(bassMidi) * pitchDropFactor
                                bassCarPhase = (bassCarPhase + bassFreq / sampleRate) % 1.0
                                bassMod1Phase = (bassMod1Phase + (bassFreq * 2.0) / sampleRate) % 1.0
                                bassMod2Phase = (bassMod2Phase + bassFreq / sampleRate) % 1.0

                                // Snappy FM slap transient: bright metallic pop on attack -> deep round sub
                                val slapIndex = (2.8f + smoothEnergy * 1.4f + smoothBrightness * 1.6f) *
                                    exp(-14.0f * stepAgeSec) * chronoMellow
                                val bodyIndex = (0.75f + smoothEnergy * 0.45f) * exp(-3.5f * stepAgeSec) * chronoMellow

                                val mod2 = sin(TWO_PI * bassMod2Phase + bassPrevMod * 0.45)
                                bassPrevMod = mod2
                                val mod1 = sin(TWO_PI * bassMod1Phase)
                                val fmSig = sin(TWO_PI * bassCarPhase + mod1 * slapIndex + mod2 * bodyIndex)
                                val ampEnv = (1f - exp(-120f * stepAgeSec)) * exp(-3.0f * stepFrac)
                                bassOut = fmSig.toFloat() * ampEnv * 0.46f
                            }

                            // -------------------------------------------------------
                            // CH 2: YM2612 BRASS / SAW-LEAD FM SYNTH (Detuned Dual-Carrier)
                            // Shifts +1 octave during Overdrive/Fireball & opens FM bite on hits!
                            // -------------------------------------------------------
                            var leadOut = 0f
                            val rawLeadMidi = pattern.lead[stepIdx]
                            if (rawLeadMidi > 0) {
                                val leadShift = when {
                                    rState.overdriveActive || rState.fireballActive -> 12
                                    else -> 0
                                }
                                val vibrato = 1.0 + 0.0055 * sin(TWO_PI * 5.8 * stepAgeSec)
                                val leadFreq = midiToHz(rawLeadMidi + leadShift) * vibrato * pitchDropFactor

                                // Two slightly detuned YM2612 carriers for rich Genesis stereo-style chorus
                                val detune = if (rState.activeBallCount > 1 || rState.overdriveActive) 1.0045 else 1.0022
                                leadCar1Phase = (leadCar1Phase + leadFreq / sampleRate) % 1.0
                                leadCar2Phase = (leadCar2Phase + (leadFreq * detune) / sampleRate) % 1.0
                                leadModPhase = (leadModPhase + (leadFreq * 1.0) / sampleRate) % 1.0

                                // Brassy FM modulation envelope (swells quickly then settles)
                                val brassIndex = (1.35f + smoothEnergy * 1.35f + smoothBrightness * 1.5f + bossHitPunch * 1.6f) *
                                    (0.55f + 0.65f * exp(-6.5f * stepAgeSec)) * chronoMellow
                                val modSignal = sin(TWO_PI * leadModPhase + leadPrevOut * 0.58)
                                val car1 = sin(TWO_PI * leadCar1Phase + modSignal * brassIndex)
                                val car2 = sin(TWO_PI * leadCar2Phase + modSignal * (brassIndex * 0.85))
                                leadPrevOut = car1

                                // Slightly softer lead when ball sits waiting in shooter lane, surges live!
                                val liveLeadPresence = if (currentTrack != MusicTrack.HANGAR && rState.ballWaitingInShooter) 0.55f else 1.0f
                                val leadAmp = (1f - exp(-90f * stepAgeSec)) * exp(-3.4f * stepFrac) * liveLeadPresence
                                leadOut = ((car1 + car2 * 0.72) * 0.5).toFloat() * leadAmp * 0.34f
                            }

                            // -------------------------------------------------------
                            // CH 3: YM2612 FM METALLIC ELECTRIC-PIANO / BELL CHORD STABS
                            // (Modulator ratio 3.0x / 3.5x — classic Streets of Rage / Spinball grit!)
                            // -------------------------------------------------------
                            var epOut = 0f
                            val epActive = (stepIdx % 4 == 0) || (smoothEnergy > 0.35f && stepIdx % 2 == 0)
                            if (epActive && !isDraining) {
                                val chordNote = chord[(stepIdx / 2) % chord.size] + 12
                                val epFreq = midiToHz(chordNote) * pitchDropFactor
                                epCarPhase = (epCarPhase + epFreq / sampleRate) % 1.0
                                epModPhase = (epModPhase + (epFreq * 3.0) / sampleRate) % 1.0
                                val epIndex = (1.6f + smoothBrightness * 1.4f) * exp(-11f * stepAgeSec) * chronoMellow
                                val epSig = sin(TWO_PI * epCarPhase + sin(TWO_PI * epModPhase) * epIndex)
                                val epAmp = exp(-5.2f * stepFrac) * (0.14f + smoothEnergy * 0.14f)
                                epOut = epSig.toFloat() * epAmp
                            }

                            // -------------------------------------------------------
                            // CH 4: SN76489 PSG HIGH-ENERGY SQUARE ARPEGGIO LAYER
                            // Dynamically swells in as Combo / Multiball / Overdrive climb!
                            // -------------------------------------------------------
                            var psgOut = 0f
                            val psgMix = when (currentTrack) {
                                MusicTrack.HANGAR -> 0.08f
                                else -> ((smoothEnergy - 0.18f) * 0.24f).coerceIn(0f, 0.18f)
                            }
                            if (psgMix > 0.005f && !isDraining) {
                                val arpSubIdx = ((stepAgeSec / (stepDurSec / 3f)).toInt()).coerceIn(0, 2)
                                val arpNote = chord[arpSubIdx] + if (smoothEnergy > 0.7f) 24 else 12
                                val arpFreq = midiToHz(arpNote)
                                psgArpPhase = (psgArpPhase + arpFreq / sampleRate) % 1.0
                                val sq = if (psgArpPhase < 0.25) 1f else -1f
                                psgOut = sq * exp(-3.5f * stepFrac) * psgMix
                            }

                            // -------------------------------------------------------
                            // CH 5: SEGA GENESIS CRUNCHY DAC KICK / FM-NOISE SNARE / HI-HAT
                            // Extra ghost hi-hats & snare fills kick in at high combo/energy!
                            // -------------------------------------------------------
                            var drumOut = 0f
                            if (!isDraining) {
                                var drumCode = pattern.drums[stepIdx]
                                // Dynamic percussion fill layer at high combo/energy
                                if (drumCode == 0 && smoothEnergy > 0.42f && stepIdx % 2 == 1) {
                                    drumCode = 3
                                } else if (drumCode == 3 && smoothEnergy > 0.78f && stepIdx == 30) {
                                    drumCode = 2
                                }

                                if (drumCode == 1) {
                                    // Crunchy 8-bit Genesis DAC Kick (fast exponential pitch drop + quantized punch)
                                    val kFreq = 48.0 + 165.0 * exp(-24.0 * stepAgeSec)
                                    kickPhase += TWO_PI * kFreq / sampleRate
                                    val rawKick = sin(kickPhase).toFloat() * exp(-13.5f * stepAgeSec)
                                    // Subtle 6-bit DAC quantization crunch on kick
                                    drumOut = ((rawKick * 24f).roundToInt() / 24f) * (0.54f + bossHitPunch * 0.18f)
                                } else if (drumCode == 2 || drumCode == 3) {
                                    if ((sampleCount and 2L) == 0L) {
                                        val bit = ((lfsr shr 0) xor (lfsr shr 1)) and 1
                                        lfsr = (lfsr shr 1) or (bit shl 14)
                                    }
                                    val noise = if ((lfsr and 1) == 1) 1f else -1f
                                    if (drumCode == 2) {
                                        // Genesis FM+Noise Snare (punchy 195Hz body + gritty DAC snare snap)
                                        snareTonePhase += TWO_PI * (195.0 * exp(-7.0 * stepAgeSec)) / sampleRate
                                        val tone = sin(snareTonePhase).toFloat() * exp(-18f * stepAgeSec) * 0.35f
                                        val snap = noise * exp(-14.5f * stepAgeSec) * 0.36f
                                        drumOut = (tone + snap) * (0.85f + smoothEnergy * 0.25f)
                                    } else {
                                        // Tight sizzling PSG hi-hat
                                        drumOut = noise * exp(-40f * stepAgeSec) * (0.14f + smoothEnergy * 0.08f)
                                    }
                                }
                            }

                            // -------------------------------------------------------
                            // CH 6: KEY-LOCKED REACTIVE YM2612 INTERACTION STINGER VOICE
                            // Blends musical pinball impacts directly into the track's key!
                            // -------------------------------------------------------
                            var stingerOut = 0f
                            if (activeStingerKind != StingerKind.NONE && stingerAgeSec < 0.55f) {
                                stingerOut = when (activeStingerKind) {
                                    StingerKind.BUMPER_BELL -> {
                                        // Sparkling YM2612 FM Bell (mod ratio 3.5x)
                                        stingerCar1Phase = (stingerCar1Phase + stingerFreq1 / sampleRate) % 1.0
                                        stingerMod1Phase = (stingerMod1Phase + (stingerFreq1 * 3.5) / sampleRate) % 1.0
                                        val idx = 3.2f * exp(-14f * stingerAgeSec)
                                        val bell = sin(TWO_PI * stingerCar1Phase + sin(TWO_PI * stingerMod1Phase) * idx)
                                        bell.toFloat() * exp(-8.5f * stingerAgeSec) * 0.32f
                                    }

                                    StingerKind.SLING_SLAP -> {
                                        // Funky octave FM slap accent
                                        stingerCar1Phase = (stingerCar1Phase + stingerFreq1 / sampleRate) % 1.0
                                        stingerMod1Phase = (stingerMod1Phase + (stingerFreq1 * 2.0) / sampleRate) % 1.0
                                        val idx = 4.6f * exp(-22f * stingerAgeSec)
                                        val slap = sin(TWO_PI * stingerCar1Phase + sin(TWO_PI * stingerMod1Phase) * idx)
                                        slap.toFloat() * exp(-11f * stingerAgeSec) * 0.34f
                                    }

                                    StingerKind.TARGET_BRASS -> {
                                        // Punchy FM Synth Brass fifth stab
                                        stingerCar1Phase = (stingerCar1Phase + stingerFreq1 / sampleRate) % 1.0
                                        stingerMod1Phase = (stingerMod1Phase + stingerFreq1 / sampleRate) % 1.0
                                        stingerCar2Phase = (stingerCar2Phase + stingerFreq2 / sampleRate) % 1.0
                                        val idx = 2.6f * exp(-7f * stingerAgeSec)
                                        val v1 = sin(TWO_PI * stingerCar1Phase + sin(TWO_PI * stingerMod1Phase) * idx)
                                        val v2 = sin(TWO_PI * stingerCar2Phase + sin(TWO_PI * stingerMod1Phase) * (idx * 0.7))
                                        ((v1 + v2 * 0.7) * 0.5).toFloat() * exp(-7.5f * stingerAgeSec) * 0.34f
                                    }

                                    StingerKind.BANK_FANFARE -> {
                                        // Sweeping Genesis FM Brass Victory Chord
                                        val arpLift = if (stingerAgeSec > 0.11f) 1.5 else 1.0
                                        val f1 = stingerFreq1 * arpLift
                                        val f2 = stingerFreq2 * arpLift
                                        stingerCar1Phase = (stingerCar1Phase + f1 / sampleRate) % 1.0
                                        stingerMod1Phase = (stingerMod1Phase + f1 / sampleRate) % 1.0
                                        stingerCar2Phase = (stingerCar2Phase + f2 / sampleRate) % 1.0
                                        val idx = 2.8f * exp(-4.5f * stingerAgeSec)
                                        val s1 = sin(TWO_PI * stingerCar1Phase + sin(TWO_PI * stingerMod1Phase) * idx)
                                        val s2 = sin(TWO_PI * stingerCar2Phase + sin(TWO_PI * stingerMod1Phase) * idx)
                                        ((s1 + s2) * 0.5).toFloat() * exp(-4.2f * stingerAgeSec) * 0.38f
                                    }

                                    StingerKind.ROLLOVER_CHIME -> {
                                        // High-ratio crystalline FM chime (ratio 5.0x)
                                        stingerCar1Phase = (stingerCar1Phase + stingerFreq1 / sampleRate) % 1.0
                                        stingerMod1Phase = (stingerMod1Phase + (stingerFreq1 * 5.0) / sampleRate) % 1.0
                                        val idx = 2.4f * exp(-16f * stingerAgeSec)
                                        sin(TWO_PI * stingerCar1Phase + sin(TWO_PI * stingerMod1Phase) * idx).toFloat() *
                                            exp(-10f * stingerAgeSec) * 0.26f
                                    }

                                    StingerKind.POWER_SURGE -> {
                                        // Rising dual-octave FM laser synth sweep
                                        val sweep = 1.0 + stingerAgeSec * 1.4
                                        stingerCar1Phase = (stingerCar1Phase + (stingerFreq1 * sweep) / sampleRate) % 1.0
                                        stingerMod1Phase = (stingerMod1Phase + (stingerFreq2 * sweep) / sampleRate) % 1.0
                                        val idx = 3.6f * exp(-6f * stingerAgeSec)
                                        sin(TWO_PI * stingerCar1Phase + sin(TWO_PI * stingerMod1Phase) * idx).toFloat() *
                                            exp(-5.5f * stingerAgeSec) * 0.36f
                                    }

                                    StingerKind.BOSS_IMPACT -> {
                                        // Heavy metallic FM sub-clang
                                        stingerCar1Phase = (stingerCar1Phase + stingerFreq1 / sampleRate) % 1.0
                                        stingerMod1Phase = (stingerMod1Phase + (stingerFreq2 * 2.71) / sampleRate) % 1.0
                                        val idx = 5.5f * exp(-10f * stingerAgeSec)
                                        sin(TWO_PI * stingerCar1Phase + sin(TWO_PI * stingerMod1Phase) * idx).toFloat() *
                                            exp(-7.5f * stingerAgeSec) * 0.42f
                                    }

                                    StingerKind.NONE -> 0f
                                }
                                stingerAgeSec += dt
                            }

                            // Subtle plunger launch synth riser sweep
                            var swellOut = 0f
                            if (plungerSwellSec > 0f) {
                                val prog = (1f - plungerSwellSec / 0.55f).coerceIn(0f, 1f)
                                val swellFreq = 220.0 + prog * 660.0
                                stingerMod2Phase = (stingerMod2Phase + swellFreq / sampleRate) % 1.0
                                swellOut = sin(TWO_PI * stingerMod2Phase).toFloat() * (1f - prog) * 0.16f
                            }

                            // Master Mix + Warm Genesis YM2612 Saturation + Subtle 10-bit DAC Grit
                            val rawMix = bassOut + leadOut + epOut + psgOut + drumOut + stingerOut + swellOut
                            val saturated = tanh((rawMix * 1.15).toDouble()).toFloat()
                            val dacQuantized = (saturated * 512f).roundToInt() / 512f
                            val outSample = dacQuantized * smoothGain

                            buffer[i] = (outSample * Short.MAX_VALUE).toInt()
                                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                                .toShort()

                            stepAgeSec += dt
                            sampleCount++
                        }

                        track.write(buffer, 0, chunkSize)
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
    }

    private fun stopPlayback() {
        playbackJob?.cancel()
        playbackJob = null
    }

    private fun midiToHz(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    private class GenesisPattern(
        val bpm: Double,
        val lead: IntArray,
        val bass: IntArray,
        val drums: IntArray,
        val chords: List<IntArray>,
        val scaleMidi: IntArray,
    ) {
        val length: Int get() = lead.size
    }

    private fun patternFor(track: MusicTrack): GenesisPattern = when (track) {
        MusicTrack.HANGAR -> hangarPattern
        MusicTrack.PLAYFIELD -> playfieldPattern
        MusicTrack.BOSS -> bossPattern
    }

    companion object {
        private const val TWO_PI = 2.0 * PI

        // Hangar / Relic Forge: Funky Streets-of-Rage style A-minor FM Synthwave (122 BPM)
        private val hangarPattern = GenesisPattern(
            bpm = 122.0,
            lead = intArrayOf(
                69, 0, 72, 0, 76, 0, 74, 72,
                69, 0, 67, 0, 69, 72, 74, 0,
                65, 0, 69, 0, 72, 0, 76, 74,
                72, 0, 71, 69, 67, 0, 71, 0,
            ),
            bass = intArrayOf(
                45, 0, 57, 45, 0, 45, 52, 0,
                45, 0, 57, 45, 48, 0, 43, 45,
                41, 0, 53, 41, 0, 41, 48, 0,
                43, 0, 55, 43, 47, 50, 55, 43,
            ),
            drums = intArrayOf(
                1, 0, 3, 0, 2, 0, 3, 1,
                1, 0, 3, 1, 2, 0, 3, 3,
                1, 0, 3, 0, 2, 0, 3, 1,
                1, 3, 1, 0, 2, 0, 2, 3,
            ),
            chords = listOf(
                intArrayOf(57, 60, 64), // Am
                intArrayOf(57, 60, 67), // Am7
                intArrayOf(53, 57, 60), // F
                intArrayOf(55, 59, 62), // G
            ),
            scaleMidi = intArrayOf(57, 60, 62, 64, 67, 69, 72, 76),
        )

        // Playfield: Driving Sonic-Spinball / Thunder-Force E-minor FM Pinball Groove (140 BPM)
        private val playfieldPattern = GenesisPattern(
            bpm = 140.0,
            lead = intArrayOf(
                76, 0, 79, 76, 83, 0, 81, 79,
                76, 74, 71, 0, 74, 76, 79, 0,
                72, 0, 76, 72, 79, 0, 78, 76,
                74, 0, 78, 74, 81, 79, 78, 74,
            ),
            bass = intArrayOf(
                40, 52, 40, 52, 40, 52, 43, 55,
                40, 52, 40, 52, 47, 45, 43, 42,
                36, 48, 36, 48, 36, 48, 40, 52,
                38, 50, 38, 50, 42, 54, 45, 47,
            ),
            drums = intArrayOf(
                1, 3, 3, 1, 2, 3, 1, 3,
                1, 3, 1, 3, 2, 3, 3, 2,
                1, 3, 3, 1, 2, 3, 1, 3,
                1, 1, 3, 1, 2, 3, 2, 2,
            ),
            chords = listOf(
                intArrayOf(64, 67, 71), // Em
                intArrayOf(64, 67, 74), // Em7
                intArrayOf(60, 64, 67), // C
                intArrayOf(62, 66, 69), // D
            ),
            scaleMidi = intArrayOf(64, 67, 69, 71, 74, 76, 79, 83),
        )

        // Boss Floor: Aggressive Devil's-Crush / Genesis Metal-FM Showdown in D-Phrygian (154 BPM)
        private val bossPattern = GenesisPattern(
            bpm = 154.0,
            lead = intArrayOf(
                74, 75, 74, 72, 74, 0, 77, 0,
                81, 0, 79, 77, 75, 74, 72, 0,
                74, 75, 74, 72, 74, 77, 81, 82,
                86, 0, 84, 82, 81, 79, 77, 75,
            ),
            bass = intArrayOf(
                38, 38, 50, 38, 39, 39, 51, 39,
                38, 38, 50, 38, 36, 36, 48, 36,
                38, 38, 50, 38, 41, 41, 53, 41,
                43, 43, 55, 43, 45, 43, 41, 39,
            ),
            drums = intArrayOf(
                1, 3, 1, 3, 2, 3, 1, 3,
                1, 1, 3, 1, 2, 3, 2, 3,
                1, 3, 1, 3, 2, 3, 1, 1,
                1, 3, 2, 1, 2, 2, 2, 3,
            ),
            chords = listOf(
                intArrayOf(62, 65, 69), // Dm
                intArrayOf(63, 67, 70), // Eb
                intArrayOf(62, 65, 69), // Dm
                intArrayOf(60, 64, 67), // C
            ),
            scaleMidi = intArrayOf(62, 63, 65, 67, 69, 70, 72, 74),
        )
    }
}
