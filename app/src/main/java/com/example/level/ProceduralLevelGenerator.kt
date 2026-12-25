package com.example.level

import com.example.core.CollectibleDef
import com.example.core.Dimension
import com.example.core.DoorDef
import com.example.core.DoorKind
import com.example.core.ExitPortalDef
import com.example.core.GravityZoneDef
import com.example.core.HazardDef
import com.example.core.HazardType
import com.example.core.LevelDefinition
import com.example.core.PlatformDef
import com.example.core.SwitchDef
import com.example.core.SwitchType
import com.example.core.Vec2
import com.example.core.WorldTheme
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.max
import kotlin.random.Random

/**
 * Deterministic procedural level generator with dependency-aware puzzle synthesis
 * and automatic validation/regeneration retries backed by HandcraftedCampaign fallback.
 *
 * Difficulty Tiers:
 * - 1..10: Basic movement & dimension switching
 * - 11..20: Interconnected switches & bridges
 * - 21..40: Multi-dimensional puzzles & moving platforms
 * - 41..60: Timed mechanisms, gravity zones & hazards
 * - 61..100: Advanced multi-step puzzles
 * - 101+: Complex procedural combinations
 */
object ProceduralLevelGenerator {

    private val adjectives = listOf(
        "Mirrored", "Sunken", "Luminous", "Fractured", "Astral",
        "Silent", "Obsidian", "Harmonic", "Drifting", "Inverted",
        "Quantum", "Amber", "Echoing", "Forgotten", "Hollow"
    )

    private val nouns = listOf(
        "Spire", "Crossing", "Sanctum", "Vault", "Bridge",
        "Threshold", "Corridor", "Monolith", "Rift", "Chamber",
        "Terrace", "Beacon", "Lattice", "Horizon", "Citadel"
    )

    fun dailySeedForToday(): Long {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
        return (year * 1000L + dayOfYear) * 7919L + 424242L
    }

    fun dailyChallengeLabel(): String {
        val cal = Calendar.getInstance()
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return "Daily Rift $month/$day"
    }

    fun tierForLevel(levelNumber: Int): Int = when {
        levelNumber <= 10 -> 1
        levelNumber <= 20 -> 2
        levelNumber <= 40 -> 3
        levelNumber <= 60 -> 4
        levelNumber <= 100 -> 5
        else -> 6
    }

    fun generateLevel(
        levelNumber: Int,
        seed: Long,
        idPrefix: String = "proc",
        customTitle: String? = null
    ): LevelDefinition {
        val tier = tierForLevel(levelNumber)
        val themes = WorldTheme.entries
        val maxAttempts = 12

        for (attempt in 0 until maxAttempts) {
            val attemptSeed = seed + attempt * 9973L
            val rng = Random(attemptSeed)
            val theme = themes[(levelNumber - 1 + rng.nextInt(if (tier <= 1) 2 else themes.size)) % themes.size]
            val candidate = synthesize(
                id = "${idPrefix}_${levelNumber}_${abs(seed % 100000)}",
                levelNumber = levelNumber,
                title = customTitle ?: "${adjectives[rng.nextInt(adjectives.size)]} ${nouns[rng.nextInt(nouns.size)]}",
                theme = theme,
                seed = attemptSeed,
                tier = tier,
                rng = rng
            )
            if (LevelValidator.validate(candidate).isValid) {
                return candidate
            }
        }

        // Guaranteed solvable fallback from handcrafted library
        val fallbackIdx = (abs(levelNumber) - 1) % HandcraftedCampaign.levels.size
        val fallback = HandcraftedCampaign.levels[fallbackIdx]
        return fallback.copy(
            id = "${idPrefix}_${levelNumber}_fb",
            levelNumber = levelNumber,
            title = customTitle ?: fallback.title,
            seed = seed,
            isHandcrafted = false
        )
    }

    private fun synthesize(
        id: String,
        levelNumber: Int,
        title: String,
        theme: WorldTheme,
        seed: Long,
        tier: Int,
        rng: Random
    ): LevelDefinition {
        val platforms = mutableListOf<PlatformDef>()
        val switches = mutableListOf<SwitchDef>()
        val doors = mutableListOf<DoorDef>()
        val hazards = mutableListOf<HazardDef>()
        val gravityZones = mutableListOf<GravityZoneDef>()
        val collectibles = mutableListOf<CollectibleDef>()
        val requiredExitSwitchIds = mutableListOf<String>()

        val segmentCount = when (tier) {
            1 -> 4 + rng.nextInt(2)
            2 -> 5 + rng.nextInt(2)
            3 -> 6 + rng.nextInt(3)
            4 -> 7 + rng.nextInt(3)
            5 -> 8 + rng.nextInt(3)
            else -> 9 + rng.nextInt(4)
        }

        val startY = 520f
        var cursorX = 0f
        var cursorY = startY

        // Starting solid anchor in both dimensions
        val spawnPlatWidth = 280f
        platforms.add(PlatformDef("p_start", 0f, startY, spawnPlatWidth, 240f, null))
        cursorX = spawnPlatWidth

        val switchColors = listOf(0xFFF5B64C, 0xFF39E2F5, 0xFFCC7AFF, 0xFF3DF5C8, 0xFFFF7AA8)

        for (i in 0 until segmentCount) {
            val isLastMid = i == segmentCount - 1
            val gap = when (tier) {
                1 -> 55f + rng.nextFloat() * 65f
                2 -> 65f + rng.nextFloat() * 75f
                else -> 75f + rng.nextFloat() * 82f
            }
            val dy = when {
                tier == 1 -> if (rng.nextBoolean()) -48f else 0f
                else -> listOf(-72f, -44f, 0f, 36f, 58f)[rng.nextInt(5)]
            }
            val nextY = (cursorY + dy).coerceIn(300f, 560f)
            val width = 160f + rng.nextFloat() * 90f
            val nextX = cursorX + gap

            // Choose puzzle module pattern based on difficulty tier
            val roll = rng.nextFloat()
            val shouldBridge = tier >= 2 && !isLastMid && roll < 0.24f
            val shouldMove = tier >= 3 && !shouldBridge && roll in 0.24f..0.46f
            val shouldGravity = tier >= 4 && !shouldBridge && roll in 0.46f..0.64f
            val shouldDimSplit = !shouldBridge && !shouldMove && rng.nextFloat() < 0.42f

            val platDim: Dimension? = if (shouldDimSplit && i > 0) {
                if (i % 2 == 0) Dimension.REAL else Dimension.SHADOW
            } else null

            if (shouldMove) {
                val moveHoriz = rng.nextBoolean()
                platforms.add(
                    PlatformDef(
                        id = "pm_$i",
                        x = nextX,
                        y = nextY,
                        width = 136f,
                        height = 24f,
                        dimension = null,
                        isMoving = true,
                        moveDx = if (moveHoriz) 85f else 0f,
                        moveDy = if (moveHoriz) 0f else -65f,
                        moveSpeed = 1.25f + rng.nextFloat() * 0.55f,
                        movePhase = rng.nextFloat() * 3.14f
                    )
                )
                cursorX = nextX + 136f + (if (moveHoriz) 85f else 0f)
            } else {
                // Main platform
                platforms.add(PlatformDef("p_$i", nextX, nextY, width, 28f, platDim))
                // Safety twin shadow/real alternate ledge when split so BFS & play always feel fair
                if (platDim != null) {
                    val altY = (nextY - 54f).coerceAtLeast(250f)
                    platforms.add(PlatformDef("p_alt_$i", nextX + 12f, altY, width - 24f, 22f, platDim.opposite()))
                }
                cursorX = nextX + width
            }

            // Interconnected switch -> bridge or exit gate dependency
            if (shouldBridge && platforms.size >= 2) {
                val swDim = if (rng.nextBoolean()) Dimension.REAL else Dimension.SHADOW
                val swId = "sw_$i"
                val gateId = "g_$i"
                val tint = switchColors[i % switchColors.size]
                val swType = if (tier >= 4 && rng.nextFloat() < 0.4f) SwitchType.TIMED_SWITCH else SwitchType.LEVER
                val isGate = rng.nextBoolean()

                switches.add(
                    SwitchDef(
                        id = swId,
                        x = nextX + width * 0.42f,
                        y = nextY - 26f,
                        width = 44f,
                        height = 26f,
                        dimension = swDim,
                        type = swType,
                        targetIds = listOf(gateId),
                        timedDurationSec = if (swType == SwitchType.TIMED_SWITCH) 11f else 0f,
                        tintColorHex = tint
                    )
                )
                if (isGate) {
                    doors.add(
                        DoorDef(
                            id = gateId,
                            x = nextX + width - 30f,
                            y = nextY - 122f,
                            width = 24f,
                            height = 122f,
                            dimension = swDim.opposite(),
                            kind = DoorKind.GATE,
                            tintColorHex = tint
                        )
                    )
                } else {
                    doors.add(
                        DoorDef(
                            id = gateId,
                            x = cursorX + 10f,
                            y = nextY,
                            width = 110f,
                            height = 22f,
                            dimension = swDim.opposite(),
                            kind = DoorKind.BRIDGE,
                            tintColorHex = tint
                        )
                    )
                }
                if (requiredExitSwitchIds.size < 2 && tier >= 5 && rng.nextFloat() < 0.35f) {
                    requiredExitSwitchIds.add(swId)
                }
            }

            // Gravity zone inside Shadow World
            if (shouldGravity) {
                gravityZones.add(
                    GravityZoneDef(
                        id = "gz_$i",
                        x = nextX - 30f,
                        y = nextY - 190f,
                        width = 150f,
                        height = 200f,
                        dimension = Dimension.SHADOW,
                        gravityScale = 0.42f
                    )
                )
            }

            // Add hazards on non-bridge, non-spawn segments
            if (tier >= 2 && !shouldBridge && rng.nextFloat() < (0.28f + tier * 0.08f).coerceAtMost(0.72f)) {
                val hDim = if (rng.nextFloat() < 0.5f) Dimension.REAL else Dimension.SHADOW
                val hType = when {
                    tier >= 4 && rng.nextFloat() < 0.32f -> HazardType.SHADOW_CREATURE
                    tier >= 3 && rng.nextFloat() < 0.45f -> HazardType.VOID_ORB
                    tier >= 5 && rng.nextFloat() < 0.35f -> HazardType.ENERGY_BEAM
                    else -> HazardType.SPIKES
                }
                val isPatrol = hType != HazardType.SPIKES
                hazards.add(
                    HazardDef(
                        id = "hz_$i",
                        x = nextX + width * 0.5f,
                        y = if (isPatrol) nextY - 76f else nextY - 26f,
                        width = if (hType == HazardType.SPIKES) 34f else 30f,
                        height = if (hType == HazardType.SPIKES) 26f else 30f,
                        dimension = hDim,
                        type = hType,
                        patrolDx = if (isPatrol && rng.nextBoolean()) 62f else 0f,
                        patrolDy = if (isPatrol && rng.nextBoolean()) -48f else 0f,
                        patrolSpeed = if (isPatrol) 1.5f + rng.nextFloat() * 0.7f else 0f,
                        patrolPhase = rng.nextFloat() * 3.14f
                    )
                )
            }

            // Place up to 3 collectibles evenly across the level
            if (collectibles.size < 3 && (i == 1 || i == segmentCount / 2 || i == segmentCount - 1)) {
                val cDim = when (collectibles.size) {
                    0 -> Dimension.REAL
                    1 -> Dimension.SHADOW
                    else -> null
                }
                collectibles.add(
                    CollectibleDef(
                        id = "col_${collectibles.size + 1}",
                        x = nextX + width * 0.5f,
                        y = nextY - (if (shouldDimSplit) 108f else 56f),
                        dimension = cDim
                    )
                )
            }

            cursorY = nextY
        }

        // End anchor platform for twin exit portals
        val endGap = 72f
        val endX = cursorX + endGap
        val endY = cursorY.coerceIn(320f, 540f)
        val endWidth = 310f
        platforms.add(PlatformDef("p_end", endX, endY, endWidth, 260f, null))

        val worldWidth = endX + endWidth
        val worldHeight = 760f
        val exitX = endX + endWidth - 130f

        val parTime = max(16f, segmentCount * 4.2f + tier * 2.5f)

        return LevelDefinition(
            id = id,
            levelNumber = levelNumber,
            title = title,
            chapter = theme.chapterIndex,
            theme = theme,
            seed = seed,
            worldWidth = worldWidth,
            worldHeight = worldHeight,
            spawnReal = Vec2(90f, startY - 48f),
            spawnShadow = Vec2(90f, startY - 48f),
            exitReal = ExitPortalDef(exitX, endY - 84f, requiredSwitchIds = requiredExitSwitchIds),
            exitShadow = ExitPortalDef(exitX, endY - 84f, requiredSwitchIds = requiredExitSwitchIds),
            platforms = platforms,
            switches = switches,
            doors = doors,
            hazards = hazards,
            gravityZones = gravityZones,
            collectibles = collectibles,
            parTimeSec = parTime,
            isHandcrafted = false,
            difficultyTier = tier
        )
    }
}
