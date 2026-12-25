package com.example

import com.example.level.HandcraftedCampaign
import com.example.level.LevelValidator
import com.example.level.ProceduralLevelGenerator
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelGeneratorTest {

    @Test
    fun allHandcraftedCampaignLevelsAreValid() {
        for (level in HandcraftedCampaign.levels) {
            val result = LevelValidator.validate(level)
            assertTrue("Campaign level ${level.levelNumber} (${level.title}) failed: ${result.reasons}", result.isValid)
        }
    }

    @Test
    fun proceduralLevelsAcrossAllDifficultyTiersAreValid() {
        val sampleLevels = listOf(1, 5, 10, 15, 20, 25, 40, 45, 60, 75, 100, 105, 150)
        for (num in sampleLevels) {
            val seed = 777000L + num * 1234L
            val lvl = ProceduralLevelGenerator.generateLevel(num, seed)
            val result = LevelValidator.validate(lvl)
            assertTrue("Procedural level $num (${lvl.title}) failed: ${result.reasons}", result.isValid)
        }
    }

    @Test
    fun dailyChallengeIsDeterministicAndValid() {
        val seed = ProceduralLevelGenerator.dailySeedForToday()
        val a = ProceduralLevelGenerator.generateLevel(24, seed, idPrefix = "daily")
        val b = ProceduralLevelGenerator.generateLevel(24, seed, idPrefix = "daily")
        assertTrue(a.title == b.title)
        assertTrue(a.worldWidth == b.worldWidth)
        assertTrue(LevelValidator.validate(a).isValid)
    }
}
