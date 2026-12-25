package com.example

import com.example.core.Dimension
import com.example.core.WorldTheme
import com.example.engine.SoundEffect
import com.example.engine.SoundEngine
import com.example.engine.SoundScene
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sqrt

class SoundEngineTest {

    private fun rms(buf: ShortArray): Double {
        var sum = 0.0
        for (s in buf) {
            val n = s.toDouble() / Short.MAX_VALUE
            sum += n * n
        }
        return sqrt(sum / buf.size)
    }

    @Test
    fun backgroundMusicIsAudibleAndBoundedAcrossScenesAndThemes() {
        val engine = SoundEngine().apply {
            musicEnabled = true
            sfxEnabled = false
        }
        val buf = ShortArray(4096)

        // Title dreamscape
        engine.setScene(SoundScene.TITLE)
        engine.renderFrames(buf, buf.size)
        val titleRms = rms(buf)
        assertTrue("Title music should be clearly audible (rms=$titleRms)", titleRms > 0.04)

        // Real & Shadow gameplay across all themes
        engine.setScene(SoundScene.PLAYING)
        for (theme in WorldTheme.entries) {
            engine.setTheme(theme)
            engine.setActiveDimension(Dimension.REAL)
            engine.renderFrames(buf, buf.size)
            val realRms = rms(buf)
            assertTrue("Real music for $theme should be audible (rms=$realRms)", realRms > 0.05)

            engine.setActiveDimension(Dimension.SHADOW)
            engine.renderFrames(buf, buf.size)
            val shadowRms = rms(buf)
            assertTrue("Shadow music for $theme should be audible (rms=$shadowRms)", shadowRms > 0.05)

            for (s in buf) {
                assertTrue("Sample must stay strictly within PCM range", abs(s.toInt()) <= Short.MAX_VALUE)
            }
        }
    }

    @Test
    fun everySoundEffectProducesAudibleAudio() {
        val buf = ShortArray(8192)
        for (effect in SoundEffect.entries) {
            val engine = SoundEngine().apply {
                musicEnabled = false
                sfxEnabled = true
            }
            engine.play(effect)
            engine.renderFrames(buf, buf.size)
            val level = rms(buf)
            assertTrue("SoundEffect.$effect should produce audible output (rms=$level)", level > 0.005)
        }
    }

    @Test
    fun muteProducesExactSilenceAndDuckingLowersVolume() {
        val engine = SoundEngine().apply {
            musicEnabled = false
            sfxEnabled = false
        }
        engine.play(SoundEffect.VICTORY)
        val muted = ShortArray(2048)
        engine.renderFrames(muted, muted.size)
        assertEquals(0.0, rms(muted), 0.0)

        val fullEngine = SoundEngine().apply {
            musicEnabled = true
            sfxEnabled = false
            setScene(SoundScene.PLAYING)
            setDucked(false)
        }
        val duckedEngine = SoundEngine().apply {
            musicEnabled = true
            sfxEnabled = false
            setScene(SoundScene.PLAYING)
            setDucked(true)
        }
        val fullBuf = ShortArray(16384)
        val duckBuf = ShortArray(16384)
        fullEngine.renderFrames(fullBuf, fullBuf.size)
        duckedEngine.renderFrames(duckBuf, duckBuf.size)
        assertTrue(
            "Ducked music should be quieter than full volume (duck=${rms(duckBuf)}, full=${rms(fullBuf)})",
            rms(duckBuf) < rms(fullBuf) * 0.72
        )
    }
}
