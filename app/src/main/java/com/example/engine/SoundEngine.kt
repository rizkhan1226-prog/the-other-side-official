package com.example.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.core.Dimension
import com.example.core.WorldTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh

enum class SoundEffect {
    JUMP_REAL,
    JUMP_SHADOW,
    LAND,
    FOOTSTEP_REAL,
    FOOTSTEP_SHADOW,
    SWITCH_TO_SHADOW,
    SWITCH_TO_REAL,
    SWITCH_ACTIVATE,
    SEAL_LOCK,
    ANCHOR_ON,
    ANCHOR_OFF,
    DOOR_OPEN,
    COLLECT_SHARD,
    DEATH,
    VICTORY,
    UI_TAP
}

enum class SoundScene {
    TITLE,
    MAP,
    PLAYING
}

/**
 * Adaptive procedural dual-dimension soundtrack & SFX synthesizer running on AudioTrack.
 *
 * Features:
 * - Seamless crossfading between Title dreamscape, Real World (warm harp arpeggio, flute melody,
 *   analog bass, soft frame drum) and Shadow World (crystalline celesta echoes, deep sub drone,
 *   mystical pulse) — all harmonized in the same key so switching dimensions feels magical.
 * - Per-chapter world theme pitch transposition & tempo variation.
 * - Smooth music ducking during pause/victory and clean pause/resume on app lifecycle events.
 * - Punchy layered SFX with soft-clipping tanh limiting so output stays warm and distortion-free.
 */
class SoundEngine {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var audioJob: Job? = null
    private var audioTrack: AudioTrack? = null

    @Volatile var sfxEnabled: Boolean = true
    @Volatile var musicEnabled: Boolean = true
    @Volatile private var isPaused: Boolean = false
    @Volatile private var targetShadowBlend: Float = 0f
    @Volatile private var targetScene: SoundScene = SoundScene.TITLE
    @Volatile private var targetDuck: Float = 1f
    @Volatile private var semitoneOffset: Float = 0f
    @Volatile private var tempoBpm: Float = 94f

    private var currentShadowBlend: Float = 0f
    private var currentTitleBlend: Float = 1f
    private var currentDuck: Float = 1f
    private var musicTimeSec: Double = 0.0
    private var noiseSeed: Long = 1337L

    // Simple mono delay buffer for crystalline celesta & shard echo tail (~260ms at 22050Hz)
    private val delaySize = 5733
    private val delayBuffer = FloatArray(delaySize)
    private var delayIndex = 0

    // One-pole low-pass filter state for warm organic tone shaping
    private var padLpState = 0f
    private var bassLpState = 0f

    private class ActiveVoice(
        val effect: SoundEffect,
        var ageSec: Float = 0f,
        val durationSec: Float
    )

    private val pendingVoices = ConcurrentLinkedQueue<SoundEffect>()
    private val activeVoices = mutableListOf<ActiveVoice>()

    fun start() {
        if (audioJob?.isActive == true) return
        audioJob = scope.launch {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Throwable) {
                return@launch
            }

            audioTrack = track
            try {
                track.play()
            } catch (_: Throwable) {
                track.release()
                audioTrack = null
                return@launch
            }

            val chunkFrames = 512
            val buffer = ShortArray(chunkFrames)

            while (isActive) {
                if (isPaused) {
                    delay(40L)
                    continue
                }
                renderFrames(buffer, chunkFrames)
                try {
                    track.write(buffer, 0, chunkFrames)
                } catch (_: Throwable) {
                    break
                }
            }

            try {
                track.stop()
                track.release()
            } catch (_: Throwable) {
                // Ignore release errors during shutdown
            }
            audioTrack = null
        }
    }

    /** Renders exact PCM frames (also used directly in JVM unit tests for verification). */
    fun renderFrames(outBuffer: ShortArray, frameCount: Int) {
        val dt = 1f / sampleRate

        // Drain newly queued SFX
        while (true) {
            val fx = pendingVoices.poll() ?: break
            activeVoices.add(ActiveVoice(fx, 0f, durationFor(fx)))
            if (activeVoices.size > 14) activeVoices.removeAt(0)
        }

        val pitchMult = 2.0.pow((semitoneOffset / 12.0)).toFloat()
        val beatsPerSec = (tempoBpm / 60f).toDouble()
        val titleTarget = if (targetScene == SoundScene.PLAYING) 0f else 1f
        val duckGoal = targetDuck

        for (i in 0 until frameCount) {
            // Smooth parameter interpolation prevents clicks/zipper noise
            currentShadowBlend += (targetShadowBlend - currentShadowBlend) * 0.00055f
            currentTitleBlend += (titleTarget - currentTitleBlend) * 0.00035f
            currentDuck += (duckGoal - currentDuck) * 0.0006f

            var sample = 0f

            if (musicEnabled) {
                sample += synthMusicFrame(beatsPerSec, pitchMult) * currentDuck
            }

            if (sfxEnabled && activeVoices.isNotEmpty()) {
                var idx = activeVoices.size - 1
                while (idx >= 0) {
                    val v = activeVoices[idx]
                    val wn = nextNoise()
                    sample += synthVoice(v.effect, v.ageSec, wn)
                    v.ageSec += dt
                    if (v.ageSec >= v.durationSec) {
                        activeVoices.removeAt(idx)
                    }
                    idx--
                }
            }

            // Soft limiter keeps output punchy, warm, and strictly bounded
            val limited = tanh(sample.toDouble() * 1.18).toFloat().coerceIn(-0.96f, 0.96f)
            outBuffer[i] = (limited * Short.MAX_VALUE).toInt().toShort()
            musicTimeSec += dt
            if (musicTimeSec > 3600.0) musicTimeSec -= 3600.0
        }
    }

    private fun synthMusicFrame(beatsPerSec: Double, pitchMult: Float): Float {
        val t = musicTimeSec
        val beatPos = t * beatsPerSec
        val barIndex = ((beatPos / 4.0).toInt()) % 4
        val beatInBar = (beatPos % 4.0).toFloat()
        val eighthIdx = ((beatPos * 2.0).toInt()) % 8
        val eighthFrac = ((beatPos * 2.0) % 1.0).toFloat()
        val sixteenthIdx = ((beatPos * 4.0).toInt()) % 16
        val sixteenthFrac = ((beatPos * 4.0) % 1.0).toFloat()
        val secPerEighth = (0.5 / beatsPerSec).toFloat()

        // Harmonically compatible chord roots & intervals for 4-bar loop (key of D minor / F major)
        // Bar 0: Fmaj7 / Dm9, Bar 1: Dm7 / Bbmaj7, Bar 2: Bbmaj7 / Gm7, Bar 3: C6 / Asus4
        val realBass = when (barIndex) {
            0 -> 87.31f  // F2
            1 -> 73.42f  // D2
            2 -> 58.27f  // Bb1
            else -> 65.41f // C2
        } * pitchMult

        val shadowBass = when (barIndex) {
            0 -> 73.42f  // D2
            1 -> 58.27f  // Bb1
            2 -> 49.00f  // G1
            else -> 55.00f // A1
        } * pitchMult

        val realChord = when (barIndex) {
            0 -> REAL_CHORD_F
            1 -> REAL_CHORD_DM
            2 -> REAL_CHORD_BB
            else -> REAL_CHORD_C
        }

        val shadowChord = when (barIndex) {
            0 -> SHADOW_CHORD_DM
            1 -> SHADOW_CHORD_BB
            2 -> SHADOW_CHORD_GM
            else -> SHADOW_CHORD_A
        }

        // === REAL WORLD LAYER ===
        val realPadRaw = chordPad(t, realChord, pitchMult, detune = 1.0035f)
        padLpState += (realPadRaw - padLpState) * 0.08f
        val padSwell = 0.72f + 0.28f * sin(t * 0.42).toFloat()
        val realPad = padLpState * padSwell * 0.145f

        // Plucked harp arpeggio (gentle 8th note pattern)
        val realArpNote = realChord[ARP_PATTERN_REAL[eighthIdx]] * pitchMult * 2f
        val realArpAge = eighthFrac * secPerEighth
        val realArpEnv = exp(-realArpAge * 7.8f) * (1f - exp(-realArpAge * 140f))
        val realArp = (
            sin(2.0 * PI * realArpNote * realArpAge).toFloat() * 0.72f +
                softTri(realArpNote * 2f * realArpAge) * 0.20f +
                sin(2.0 * PI * realArpNote * 3f * realArpAge).toFloat() * 0.08f * exp(-realArpAge * 14f)
            ) * realArpEnv * 0.12f

        // Warm soaring flute-like melody (plays on even 4-bar phrases)
        val phraseBar = ((beatPos / 4.0).toInt()) % 8
        val realMelFreq = REAL_MELODY[phraseBar][eighthIdx] * pitchMult
        val realMelody = if (realMelFreq > 1f) {
            val vib = 1f + sin(t * 5.2).toFloat() * 0.0045f
            val env = exp(-realArpAge * 3.8f) * (1f - exp(-realArpAge * 55f))
            (sin(2.0 * PI * realMelFreq * vib * t).toFloat() * 0.78f +
                sin(2.0 * PI * realMelFreq * 2f * vib * t).toFloat() * 0.16f) * env * 0.095f
        } else 0f

        // Warm bass pulse on beats 1 and 3
        val bassGate = if (beatInBar < 2f) beatInBar else beatInBar - 2f
        val bassSec = (bassGate / beatsPerSec).toFloat()
        val bassEnv = exp(-bassSec * 2.2f) * (1f - exp(-bassSec * 120f))
        val realBassRaw = (sin(2.0 * PI * realBass * t).toFloat() * 0.78f +
            softTri(realBass * 2f * t.toFloat()) * 0.22f) * bassEnv * 0.16f
        bassLpState += (realBassRaw - bassLpState) * 0.12f
        val realBassSig = bassLpState

        // Gentle organic percussion (soft frame-drum kick + airy shaker on off-beats)
        val kickAge = ((beatInBar % 2f) / beatsPerSec).toFloat()
        val kickFreq = 52f + 68f * exp(-kickAge * 26f)
        val kick = sin(2.0 * PI * kickFreq * kickAge).toFloat() * exp(-kickAge * 13f) * 0.13f
        val shakerAge = (sixteenthFrac * (0.25 / beatsPerSec)).toFloat()
        val shakerAmp = if (sixteenthIdx % 2 == 1) 0.022f else 0.009f
        val shaker = nextNoise() * exp(-shakerAge * 45f) * shakerAmp

        val realMix = realPad + realArp + realMelody + realBassSig + kick + shaker

        // === SHADOW WORLD LAYER ===
        val shadowPad = chordPad(t, shadowChord, pitchMult * 0.999f, detune = 1.006f) *
            (0.65f + 0.35f * sin(t * 0.56).toFloat()) * 0.155f

        // Crystalline celesta bell arpeggio with shimmer echo
        val shArpNote = shadowChord[ARP_PATTERN_SHADOW[eighthIdx]] * pitchMult * 2f
        val shArpEnv = exp(-realArpAge * 6.0f) * (1f - exp(-realArpAge * 180f))
        val shBell = (
            sin(2.0 * PI * shArpNote * realArpAge).toFloat() * 0.65f +
                sin(2.0 * PI * shArpNote * 2.002f * realArpAge).toFloat() * 0.25f +
                sin(2.0 * PI * shArpNote * 4.0f * realArpAge).toFloat() * 0.10f * exp(-realArpAge * 18f)
            ) * shArpEnv * 0.115f

        // Deep echoing shadow sub-bass drone
        val subMod = 1f + sin(t * 0.85).toFloat() * 0.004f
        val shadowSub = (sin(2.0 * PI * shadowBass * subMod * t).toFloat() * 0.72f +
            sin(2.0 * PI * shadowBass * 1.5f * t).toFloat() * 0.18f) *
            (0.76f + 0.24f * sin(t * 1.3).toFloat()) * 0.15f

        // Mystical pulse tick on off-beats
        val pulseTick = if (eighthIdx % 2 == 1) {
            sin(2.0 * PI * 980f * realArpAge).toFloat() * exp(-realArpAge * 58f) * 0.032f
        } else 0f

        // Feed celesta + subtle real harp into mono shimmer delay line
        val dryForDelay = (shBell * 0.58f + realArp * 0.24f)
        val delayed = delayBuffer[delayIndex]
        delayBuffer[delayIndex] = dryForDelay + delayed * 0.42f
        delayIndex = (delayIndex + 1) % delaySize

        val shadowMix = shadowPad + shBell + shadowSub + pulseTick + delayed * 0.36f

        // Blend gameplay Real vs Shadow layers
        val gameplayMix = realMix * (1f - currentShadowBlend) + shadowMix * currentShadowBlend

        // Title & Map dreamscape: warm pads + airy harp & celesta sparkles without heavy percussion
        val titleMix = (realPad * 0.92f + shadowPad * 0.45f + realArp * 0.75f + shBell * 0.52f + delayed * 0.28f + realBassSig * 0.42f) * 0.86f

        val blended = gameplayMix * (1f - currentTitleBlend) + titleMix * currentTitleBlend
        return blended * 1.45f
    }

    private fun chordPad(t: Double, notes: FloatArray, pitchMult: Float, detune: Float): Float {
        var sum = 0f
        for (idx in notes.indices) {
            val f = notes[idx] * pitchMult
            val a = sin(2.0 * PI * f * t).toFloat()
            val b = sin(2.0 * PI * f * detune * t + idx * 0.7).toFloat()
            sum += (a + b * 0.45f)
        }
        return sum / (notes.size * 1.45f)
    }

    private fun softTri(phase: Float): Float {
        val frac = phase - phase.toInt().toFloat()
        val f = if (frac < 0f) frac + 1f else frac
        return 1f - 4f * abs(f - 0.5f)
    }

    private fun nextNoise(): Float {
        noiseSeed = noiseSeed * 1664525L + 1013904223L
        return ((noiseSeed ushr 16) and 0xFFFF).toFloat() / 32768f - 1f
    }

    fun setActiveDimension(dimension: Dimension) {
        targetShadowBlend = if (dimension == Dimension.SHADOW) 1f else 0f
    }

    fun setScene(scene: SoundScene) {
        targetScene = scene
        targetDuck = when (scene) {
            SoundScene.TITLE -> 0.88f
            SoundScene.MAP -> 0.78f
            SoundScene.PLAYING -> 1.0f
        }
    }

    fun setDucked(ducked: Boolean) {
        targetDuck = if (ducked) 0.40f else when (targetScene) {
            SoundScene.TITLE -> 0.88f
            SoundScene.MAP -> 0.78f
            SoundScene.PLAYING -> 1.0f
        }
    }

    fun setTheme(theme: WorldTheme) {
        when (theme) {
            WorldTheme.FORGOTTEN_FOREST -> {
                semitoneOffset = 0f; tempoBpm = 94f
            }
            WorldTheme.ABANDONED_LAB -> {
                semitoneOffset = -1f; tempoBpm = 102f
            }
            WorldTheme.SHADOW_KINGDOM -> {
                semitoneOffset = -2f; tempoBpm = 90f
            }
            WorldTheme.CRYSTAL_CAVERNS -> {
                semitoneOffset = 2f; tempoBpm = 96f
            }
            WorldTheme.FLOATING_RUINS -> {
                semitoneOffset = 3f; tempoBpm = 104f
            }
            WorldTheme.ANCIENT_TEMPLE -> {
                semitoneOffset = -3f; tempoBpm = 92f
            }
            WorldTheme.QUANTUM_DIMENSION -> {
                semitoneOffset = 4f; tempoBpm = 108f
            }
        }
    }

    fun setPaused(paused: Boolean) {
        isPaused = paused
        try {
            if (paused) audioTrack?.pause() else audioTrack?.play()
        } catch (_: Throwable) {
            // AudioTrack may not be ready yet
        }
    }

    fun play(effect: SoundEffect) {
        if (!sfxEnabled) return
        pendingVoices.offer(effect)
    }

    fun stop() {
        audioJob?.cancel()
        audioJob = null
    }

    private fun durationFor(effect: SoundEffect): Float = when (effect) {
        SoundEffect.JUMP_REAL -> 0.18f
        SoundEffect.JUMP_SHADOW -> 0.28f
        SoundEffect.LAND -> 0.13f
        SoundEffect.FOOTSTEP_REAL -> 0.055f
        SoundEffect.FOOTSTEP_SHADOW -> 0.08f
        SoundEffect.SWITCH_TO_SHADOW -> 0.42f
        SoundEffect.SWITCH_TO_REAL -> 0.40f
        SoundEffect.SWITCH_ACTIVATE -> 0.28f
        SoundEffect.SEAL_LOCK -> 0.50f
        SoundEffect.ANCHOR_ON -> 0.20f
        SoundEffect.ANCHOR_OFF -> 0.18f
        SoundEffect.DOOR_OPEN -> 0.68f
        SoundEffect.COLLECT_SHARD -> 0.52f
        SoundEffect.DEATH -> 0.58f
        SoundEffect.VICTORY -> 1.35f
        SoundEffect.UI_TAP -> 0.065f
    }

    private fun synthVoice(effect: SoundEffect, age: Float, noise: Float): Float {
        return when (effect) {
            SoundEffect.JUMP_REAL -> {
                val freq = 240f + age * 1620f
                val env = exp(-age * 15f)
                val whoosh = noise * exp(-age * 28f) * 0.08f
                val tone = sin(2.0 * PI * freq * age).toFloat() * 0.78f +
                    sin(2.0 * PI * freq * 1.5f * age).toFloat() * 0.22f
                tone * env * 0.28f + whoosh
            }

            SoundEffect.JUMP_SHADOW -> {
                val freq = 210f + age * 1080f
                val env = exp(-age * 9.5f)
                val tone = sin(2.0 * PI * freq * age).toFloat()
                val echo = sin(2.0 * PI * (freq * 1.5f) * (age - 0.06f).coerceAtLeast(0f)).toFloat() * 0.52f
                val air = noise * exp(-age * 18f) * 0.07f
                (tone + echo) * env * 0.23f + air
            }

            SoundEffect.LAND -> {
                val env = exp(-age * 26f)
                val thump = sin(2.0 * PI * (128f - age * 520f).coerceAtLeast(48f) * age).toFloat()
                (thump * 0.72f + noise * 0.34f) * env * 0.30f
            }

            SoundEffect.FOOTSTEP_REAL -> {
                val env = exp(-age * 62f)
                val tap = sin(2.0 * PI * 145f * age).toFloat() * 0.45f + noise * 0.55f
                tap * env * 0.085f
            }

            SoundEffect.FOOTSTEP_SHADOW -> {
                val env = exp(-age * 42f)
                val tap = sin(2.0 * PI * 280f * age).toFloat() * 0.55f + noise * 0.45f
                tap * env * 0.07f
            }

            SoundEffect.SWITCH_TO_SHADOW -> {
                val freq = 620f * exp(-age * 3.4f) + 95f
                val env = sin((age / 0.42f).coerceIn(0f, 1f) * PI).toFloat()
                val sweep = sin(2.0 * PI * freq * age).toFloat()
                val sub = sin(2.0 * PI * (freq * 0.5f) * age).toFloat() * 0.45f
                val glass = sin(2.0 * PI * 1174.66f * age).toFloat() * exp(-age * 9f) * 0.28f
                (sweep * 0.65f + sub + noise * 0.22f) * env * 0.34f + glass
            }

            SoundEffect.SWITCH_TO_REAL -> {
                val freq = 155f + age * 1120f
                val env = sin((age / 0.40f).coerceIn(0f, 1f) * PI).toFloat()
                val sweep = sin(2.0 * PI * freq * age).toFloat()
                val warm = sin(2.0 * PI * (freq * 1.25f) * age).toFloat() * 0.44f
                val chime = sin(2.0 * PI * 880f * age).toFloat() * exp(-age * 7.5f) * 0.24f
                (sweep + warm + noise * 0.14f) * env * 0.28f + chime
            }

            SoundEffect.SWITCH_ACTIVATE -> {
                val clack = noise * exp(-age * 55f) * 0.20f
                val step = if (age < 0.08f) 440f else 659.25f
                val env = exp(-age * 10.5f)
                val ping = (sin(2.0 * PI * step * age).toFloat() +
                    sin(2.0 * PI * step * 2f * age).toFloat() * 0.24f) * env * 0.28f
                clack + ping
            }

            SoundEffect.SEAL_LOCK -> {
                val env1 = exp(-age * 5.2f)
                val n1 = sin(2.0 * PI * 523.25f * age).toFloat() * env1 * 0.22f
                val n2 = if (age > 0.08f) {
                    val l = age - 0.08f
                    (sin(2.0 * PI * 783.99f * l).toFloat() + sin(2.0 * PI * 1046.5f * l).toFloat() * 0.35f) *
                        exp(-l * 4.5f) * 0.24f
                } else 0f
                n1 + n2
            }

            SoundEffect.ANCHOR_ON -> {
                val f = 320f + (1f - exp(-age * 24f)) * 220f
                val env = exp(-age * 14f)
                val lock = sin(2.0 * PI * f * age).toFloat() * 0.7f + noise * exp(-age * 70f) * 0.3f
                lock * env * 0.26f
            }

            SoundEffect.ANCHOR_OFF -> {
                val f = 540f - (1f - exp(-age * 20f)) * 240f
                val env = exp(-age * 16f)
                sin(2.0 * PI * f * age).toFloat() * env * 0.24f
            }

            SoundEffect.DOOR_OPEN -> {
                // Heavy grinding monolith rumble + ascending victorious chord bloom!
                val env = sin((age / 0.68f).coerceIn(0f, 1f) * PI).toFloat()
                val rumble = (sin(2.0 * PI * (68f + age * 45f) * age).toFloat() * 0.65f +
                    noise * 0.30f) * env * 0.30f
                val chord = (
                    noteBloom(age, 0.04f, 392.00f, 3.6f) +
                        noteBloom(age, 0.14f, 493.88f, 3.4f) +
                        noteBloom(age, 0.24f, 587.33f, 3.0f) +
                        noteBloom(age, 0.32f, 783.99f, 2.8f)
                    ) * 0.16f
                rumble + chord
            }

            SoundEffect.COLLECT_SHARD -> {
                val freqs = floatArrayOf(587.33f, 739.99f, 880.00f, 1174.66f)
                var sum = 0f
                for (idx in freqs.indices) {
                    val start = idx * 0.065f
                    if (age >= start) {
                        val l = age - start
                        val e = exp(-l * 6.0f)
                        sum += (sin(2.0 * PI * freqs[idx] * l).toFloat() +
                            sin(2.0 * PI * freqs[idx] * 2f * l).toFloat() * 0.25f) * e * 0.17f
                    }
                }
                sum
            }

            SoundEffect.DEATH -> {
                val env = exp(-age * 4.5f)
                val drop = sin(2.0 * PI * (280f * exp(-age * 4.8f)) * age).toFloat()
                val shatter = sin(2.0 * PI * (920f - age * 1100f).coerceAtLeast(180f) * age).toFloat() * exp(-age * 11f) * 0.32f
                (drop * 0.62f + noise * 0.38f) * env * 0.36f + shatter
            }

            SoundEffect.VICTORY -> {
                val notes = floatArrayOf(392.0f, 493.88f, 587.33f, 783.99f, 987.77f)
                var sum = 0f
                notes.forEachIndexed { idx, freq ->
                    val start = idx * 0.11f
                    if (age >= start) {
                        val local = age - start
                        val env = exp(-local * 2.8f) * (1f - exp(-local * 90f))
                        val tone = sin(2.0 * PI * freq * local).toFloat() * 0.72f +
                            sin(2.0 * PI * freq * 2f * local).toFloat() * 0.22f +
                            sin(2.0 * PI * freq * 0.5f * local).toFloat() * 0.16f
                        sum += tone * env * 0.16f
                    }
                }
                sum
            }

            SoundEffect.UI_TAP -> {
                val env = exp(-age * 48f)
                (sin(2.0 * PI * 640f * age).toFloat() * 0.72f +
                    sin(2.0 * PI * 960f * age).toFloat() * 0.28f) * env * 0.20f
            }
        }
    }

    private fun noteBloom(age: Float, start: Float, freq: Float, decay: Float): Float {
        if (age < start) return 0f
        val l = age - start
        val env = exp(-l * decay) * (1f - exp(-l * 60f))
        return (sin(2.0 * PI * freq * l).toFloat() + sin(2.0 * PI * freq * 2f * l).toFloat() * 0.2f) * env
    }

    private companion object {
        val REAL_CHORD_F = floatArrayOf(174.61f, 220.00f, 261.63f, 329.63f)  // Fmaj7
        val REAL_CHORD_DM = floatArrayOf(146.83f, 174.61f, 220.00f, 261.63f) // Dm7
        val REAL_CHORD_BB = floatArrayOf(116.54f, 146.83f, 174.61f, 220.00f) // Bbmaj7
        val REAL_CHORD_C = floatArrayOf(130.81f, 164.81f, 196.00f, 220.00f)  // C6

        val SHADOW_CHORD_DM = floatArrayOf(146.83f, 174.61f, 220.00f, 329.63f) // Dm9-ish
        val SHADOW_CHORD_BB = floatArrayOf(116.54f, 146.83f, 174.61f, 261.63f) // Bbmaj9
        val SHADOW_CHORD_GM = floatArrayOf(98.00f, 146.83f, 174.61f, 233.08f)  // Gm7
        val SHADOW_CHORD_A = floatArrayOf(110.00f, 146.83f, 164.81f, 220.00f)  // Asus4

        val ARP_PATTERN_REAL = intArrayOf(0, 1, 2, 3, 2, 1, 3, 2)
        val ARP_PATTERN_SHADOW = intArrayOf(3, 1, 2, 0, 2, 3, 1, 2)

        // Sparse warm pentatonic melody across an 8-bar phrase (0 = rest)
        val REAL_MELODY = arrayOf(
            floatArrayOf(523.25f, 0f, 0f, 587.33f, 659.25f, 0f, 523.25f, 0f),
            floatArrayOf(440.00f, 0f, 0f, 0f, 523.25f, 0f, 0f, 0f),
            floatArrayOf(466.16f, 0f, 440.00f, 0f, 392.00f, 0f, 0f, 0f),
            floatArrayOf(392.00f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
            floatArrayOf(659.25f, 0f, 0f, 587.33f, 523.25f, 0f, 440.00f, 0f),
            floatArrayOf(523.25f, 0f, 587.33f, 0f, 659.25f, 0f, 0f, 0f),
            floatArrayOf(587.33f, 0f, 0f, 523.25f, 440.00f, 0f, 392.00f, 0f),
            floatArrayOf(523.25f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
        )
    }
}
