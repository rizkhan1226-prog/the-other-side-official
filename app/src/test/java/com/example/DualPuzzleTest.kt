package com.example

import com.example.core.Dimension
import com.example.core.GameMode
import com.example.core.GameSnapshot
import com.example.core.InputState
import com.example.core.PlayPhase
import com.example.engine.GameEngine
import com.example.engine.SoundEngine
import com.example.level.HandcraftedCampaign
import com.example.level.LevelValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DualPuzzleTest {

    private fun newEngine(): GameEngine {
        val sound = SoundEngine().apply {
            sfxEnabled = false
            musicEnabled = false
        }
        return GameEngine(sound)
    }

    private fun stepFrames(
        engine: GameEngine,
        frames: Int,
        input: InputState = InputState(),
        dt: Float = 1f / 60f
    ): GameSnapshot {
        var snap: GameSnapshot? = null
        repeat(frames) {
            snap = engine.step(dt, input, viewportWidthWorld = 1280f, viewportHeightWorld = 720f)
        }
        return requireNotNull(snap)
    }

    @Test
    fun allCampaignLevelsPassValidator() {
        val levels = HandcraftedCampaign.levels
        assertEquals(10, levels.size)
        for (lvl in levels) {
            val result = LevelValidator.validate(lvl)
            assertTrue(
                "Level ${lvl.levelNumber} (${lvl.title}) failed validation: ${result.reasons}",
                result.isValid
            )
        }
    }

    @Test
    fun dualSwitchBarriersReferenceBothDimensions() {
        val dualBarriers = HandcraftedCampaign.levels.flatMap { lvl ->
            lvl.doors.filter { it.requiredSwitchIds.size >= 2 }.map { lvl to it }
        }
        assertTrue("Expected multiple dual-switch barriers in campaign", dualBarriers.size >= 5)

        for ((lvl, door) in dualBarriers) {
            val switches = door.requiredSwitchIds.map { id ->
                lvl.switches.firstOrNull { it.id == id }
                    ?: error("Level ${lvl.levelNumber} barrier ${door.id} missing switch $id")
            }
            val dims = switches.map { it.dimension }.toSet()
            assertEquals(
                "Level ${lvl.levelNumber} barrier ${door.id} should require BOTH Real and Shadow",
                setOf(Dimension.REAL, Dimension.SHADOW),
                dims
            )
        }
    }

    @Test
    fun level1DualPlatePuzzleAutoAnchorsOpensBarrierAndCompletes() {
        val engine = newEngine()
        val level1 = requireNotNull(HandcraftedCampaign.getLevel(1))
        var won = false
        engine.loadLevel(
            newLevel = level1,
            newMode = GameMode.CAMPAIGN,
            echoDefault = true,
            onVictory = { won = true },
            onDimensionSwitch = {}
        )

        // Initial settle on spawn
        var snap = stepFrames(engine, 10)
        assertFalse("gate_first must start closed", snap.doors["gate_first"]?.isOpen == true)
        assertFalse("exit must start locked", snap.exitUnlocked)

        // Walk Real right onto dp_real (x=455..513)
        for (frame in 0 until 150) {
            snap = stepFrames(engine, 1, InputState(right = true))
            if (snap.realPlayer.x + snap.realPlayer.width * 0.5f >= 484f) break
        }
        // Let Real stand squarely on dp_real
        snap = stepFrames(engine, 2)
        assertTrue(
            "Real should be on dp_real, was at x=${snap.realPlayer.x}",
            snap.realPlayer.x + snap.realPlayer.width >= 455f && snap.realPlayer.x <= 513f
        )
        assertTrue("dp_real should be pressed", snap.switches["dp_real"]?.isPressed == true)
        assertFalse("gate_first must remain closed with only Real plate held", snap.doors["gate_first"]?.isOpen == true)
        assertNotNull("Banner should prompt switching to Shadow", snap.barrierBannerText)

        // Switch to Shadow — Real should auto-anchor on dp_real!
        snap = stepFrames(engine, 1, InputState(switchJustPressed = true))
        assertEquals(Dimension.SHADOW, snap.activeDimension)
        assertTrue("Real must auto-anchor when switching off dp_real", snap.realAnchored)
        val anchoredRealX = snap.realPlayer.x

        // Move Shadow right to jump onto p_shadow_ledge (x=585..760, y=434)
        var jumped = false
        for (frame in 0 until 160) {
            val sx = snap.shadowPlayer.x + snap.shadowPlayer.width * 0.5f
            val shouldJump = !jumped && sx >= 530f
            if (shouldJump) jumped = true
            snap = stepFrames(
                engine,
                1,
                InputState(
                    right = sx < 673f,
                    jumpJustPressed = shouldJump,
                    jumpHeld = jumped && snap.shadowPlayer.y > 410f
                )
            )
            if (snap.doors["gate_first"]?.isOpen == true) break
        }

        // Verify Real remained held on dp_real until both plates locked
        assertTrue(
            "Real should stay near dp_real while Shadow solves the ledge (was $anchoredRealX -> ${snap.realPlayer.x})",
            kotlin.math.abs(snap.realPlayer.x - anchoredRealX) < 1f
        )
        assertTrue("dp_real must lock activated", snap.switches["dp_real"]?.isActivated == true)
        assertTrue("dp_shadow must lock activated", snap.switches["dp_shadow"]?.isActivated == true)
        assertTrue("gate_first must open when both plates are solved", snap.doors["gate_first"]?.isOpen == true)
        assertTrue("exit must unlock", snap.exitUnlocked)
        assertFalse("Real must un-anchor automatically once dual plate locks", snap.realAnchored)
        assertEquals("BARRIER OPENED • GO FORWARD!", snap.barrierBannerText)

        // Wait for barrier animation to finish opening, then walk straight past x=860 into exit (x=1020)
        snap = stepFrames(engine, 25)
        assertTrue("gate_first openProgress should be > 0.72f", (snap.doors["gate_first"]?.openProgress ?: 0f) > 0.72f)
        for (frame in 0 until 200) {
            snap = stepFrames(engine, 1, InputState(right = true))
            if (won) break
        }
        assertTrue("Player should reach the exit and complete Level 1", won)
        assertEquals(PlayPhase.VICTORY, snap.phase)
    }

    @Test
    fun level2DualLeverBarrierRequiresBothRealAndShadow() {
        val engine = newEngine()
        val level2 = requireNotNull(HandcraftedCampaign.getLevel(2))
        engine.loadLevel(
            newLevel = level2,
            newMode = GameMode.CAMPAIGN,
            echoDefault = true,
            onVictory = {},
            onDimensionSwitch = {}
        )

        var snap = stepFrames(engine, 5)
        assertFalse("gate_exit must start closed", snap.doors["gate_exit"]?.isOpen == true)
        assertFalse("br1 bridge must start closed", snap.doors["br1"]?.isOpen == true)

        // Confirm sw1 (Real lever) and sw2 (Shadow lever) are both required on gate_exit
        val gate = level2.doors.first { it.id == "gate_exit" }
        assertEquals(listOf("sw1", "sw2"), gate.requiredSwitchIds)
        assertTrue("gate_exit must be tall enough not to jump over", gate.height >= 240f)
    }

    @Test
    fun manualAnchorFreezesInactiveTwinIndependently() {
        val engine = newEngine()
        val level1 = requireNotNull(HandcraftedCampaign.getLevel(1))
        engine.loadLevel(
            newLevel = level1,
            newMode = GameMode.CAMPAIGN,
            echoDefault = true,
            onVictory = {},
            onDimensionSwitch = {}
        )

        var snap = stepFrames(engine, 5)
        val initialShadowX = snap.shadowPlayer.x

        // Manually anchor Shadow while controlling Real
        engine.toggleTwinLinkMode()
        snap = stepFrames(engine, 40, InputState(right = true))
        assertTrue("Shadow should be anchored", snap.shadowAnchored)
        assertTrue("Real should have moved right", snap.realPlayer.x > initialShadowX + 80f)
        assertEquals("Anchored Shadow must stay put", initialShadowX, snap.shadowPlayer.x, 0.01f)

        // Un-anchor
        engine.toggleTwinLinkMode()
        snap = stepFrames(engine, 1)
        assertFalse("Shadow should be un-anchored", snap.shadowAnchored)
    }
}
