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
import com.example.core.LevelHint
import com.example.core.PlatformDef
import com.example.core.SwitchDef
import com.example.core.SwitchType
import com.example.core.Vec2
import com.example.core.WorldTheme

/**
 * 10 handcrafted introductory campaign levels showcasing every dual-dimension mechanic
 * across all 7 themed chapters. Also serves as the guaranteed fallback library.
 */
object HandcraftedCampaign {

    val levels: List<LevelDefinition> by lazy {
        listOf(
            level1Awakening(),
            level2MirrorBridge(),
            level3EchoSwitch(),
            level4SplitAscent(),
            level5CryoConduits(),
            level6TwinPlates(),
            level7ZeroDrift(),
            level8TimedVault(),
            level9ShadowSentinel(),
            level10HarmonicRift()
        )
    }

    fun getLevel(number: Int): LevelDefinition? =
        levels.firstOrNull { it.levelNumber == number }

    private fun floorBase() = 520f

    private fun level1Awakening(): LevelDefinition {
        val y = floorBase()
        return LevelDefinition(
            id = "campaign_1",
            levelNumber = 1,
            title = "First Echo",
            chapter = 0,
            theme = WorldTheme.FORGOTTEN_FOREST,
            seed = 1001L,
            worldWidth = 1180f,
            worldHeight = 700f,
            spawnReal = Vec2(90f, y - 48f),
            spawnShadow = Vec2(90f, y - 48f),
            exitReal = ExitPortalDef(1020f, y - 84f, requiredSwitchIds = listOf("dp_real", "dp_shadow")),
            exitShadow = ExitPortalDef(1020f, y - 84f, requiredSwitchIds = listOf("dp_real", "dp_shadow")),
            platforms = listOf(
                PlatformDef("p1", 0f, y, 1180f, 180f, null),
                PlatformDef("p_shadow_ledge", 585f, y - 86f, 175f, 24f, Dimension.SHADOW, isOneWay = true)
            ),
            switches = listOf(
                SwitchDef("dp_real", 455f, y - 18f, 58f, 18f, Dimension.REAL, SwitchType.DUAL_PLATE, listOf("gate_first"), dualPairId = "dp_shadow", tintColorHex = 0xFFF5B64C),
                SwitchDef("dp_shadow", 644f, y - 86f - 18f, 58f, 18f, Dimension.SHADOW, SwitchType.DUAL_PLATE, listOf("gate_first"), dualPairId = "dp_real", tintColorHex = 0xFF39E2F5)
            ),
            doors = listOf(
                DoorDef("gate_first", 860f, y - 290f, 36f, 290f, null, DoorKind.GATE, requiredSwitchIds = listOf("dp_real", "dp_shadow"), tintColorHex = 0xFF39E2F5)
            ),
            hazards = emptyList(),
            gravityZones = emptyList(),
            collectibles = listOf(
                CollectibleDef("c1", 320f, y - 54f, Dimension.REAL),
                CollectibleDef("c2", 673f, y - 150f, Dimension.SHADOW),
                CollectibleDef("c3", 940f, y - 54f, null)
            ),
            parTimeSec = 18f,
            hints = listOf(
                LevelHint(220f, y - 40f, null, "Stand REAL on the amber plate, then switch to SHADOW."),
                LevelHint(485f, y - 40f, Dimension.REAL, "Step on the amber plate & tap Switch to hold it!"),
                LevelHint(670f, y - 100f, Dimension.SHADOW, "Step on the cyan plate to open the Barrier!")
            ),
            isHandcrafted = true,
            difficultyTier = 1
        )
    }

    private fun level2MirrorBridge(): LevelDefinition {
        val y = floorBase()
        return LevelDefinition(
            id = "campaign_2",
            levelNumber = 2,
            title = "Phantom Crossing",
            chapter = 0,
            theme = WorldTheme.FORGOTTEN_FOREST,
            seed = 1002L,
            worldWidth = 1320f,
            worldHeight = 700f,
            spawnReal = Vec2(90f, y - 48f),
            spawnShadow = Vec2(90f, y - 48f),
            exitReal = ExitPortalDef(1160f, y - 84f, requiredSwitchIds = listOf("sw1", "sw2")),
            exitShadow = ExitPortalDef(1160f, y - 84f, requiredSwitchIds = listOf("sw1", "sw2")),
            platforms = listOf(
                PlatformDef("p1", 0f, y, 320f, 180f, null),
                PlatformDef("p2", 340f, y - 64f, 170f, 28f, null),
                PlatformDef("p3", 560f, y - 110f, 180f, 28f, null),
                PlatformDef("p4", 770f, y - 54f, 170f, 28f, Dimension.SHADOW),
                PlatformDef("p5", 980f, y, 340f, 180f, null)
            ),
            switches = listOf(
                SwitchDef("sw1", 630f, y - 136f, 44f, 26f, Dimension.REAL, SwitchType.LEVER, listOf("br1", "gate_exit"), tintColorHex = 0xFFF5B64C),
                SwitchDef("sw2", 833f, y - 80f, 44f, 26f, Dimension.SHADOW, SwitchType.LEVER, listOf("gate_exit"), tintColorHex = 0xFF39E2F5)
            ),
            doors = listOf(
                DoorDef("br1", 740f, y - 48f, 230f, 22f, null, DoorKind.BRIDGE, tintColorHex = 0xFFF5B64C),
                DoorDef("gate_exit", 1020f, y - 280f, 34f, 280f, null, DoorKind.GATE, requiredSwitchIds = listOf("sw1", "sw2"), tintColorHex = 0xFF39E2F5)
            ),
            hazards = listOf(
                HazardDef("h1", 430f, y + 60f, 52f, 28f, null, HazardType.SPIKES)
            ),
            gravityZones = emptyList(),
            collectibles = listOf(
                CollectibleDef("c1", 425f, y - 116f, Dimension.REAL),
                CollectibleDef("c2", 855f, y - 126f, Dimension.SHADOW),
                CollectibleDef("c3", 1090f, y - 56f, null)
            ),
            parTimeSec = 22f,
            hints = listOf(
                LevelHint(630f, y - 130f, Dimension.REAL, "Pull the amber lever to forge the bridge & light seal 1/2."),
                LevelHint(855f, y - 80f, Dimension.SHADOW, "Flip the cyan lever to break the final Barrier!")
            ),
            isHandcrafted = true,
            difficultyTier = 1
        )
    }

    private fun level3EchoSwitch(): LevelDefinition {
        val y = floorBase()
        return LevelDefinition(
            id = "campaign_3",
            levelNumber = 3,
            title = "Opposite Gate",
            chapter = 1,
            theme = WorldTheme.ABANDONED_LAB,
            seed = 1003L,
            worldWidth = 1420f,
            worldHeight = 720f,
            spawnReal = Vec2(90f, y - 48f),
            spawnShadow = Vec2(90f, y - 48f),
            exitReal = ExitPortalDef(1250f, y - 84f, requiredSwitchIds = listOf("sw_shadow", "sw_real")),
            exitShadow = ExitPortalDef(1250f, y - 84f, requiredSwitchIds = listOf("sw_shadow", "sw_real")),
            platforms = listOf(
                PlatformDef("p1", 0f, y, 420f, 200f, null),
                PlatformDef("p2", 420f, y - 62f, 180f, 26f, null),
                PlatformDef("p3", 640f, y - 124f, 210f, 26f, null),
                PlatformDef("p4", 890f, y - 62f, 180f, 26f, null),
                PlatformDef("p5", 1080f, y, 340f, 200f, null),
                PlatformDef("p6", 690f, y - 208f, 110f, 24f, Dimension.SHADOW, isOneWay = true)
            ),
            switches = listOf(
                SwitchDef("sw_shadow", 720f, y - 234f, 44f, 26f, Dimension.SHADOW, SwitchType.LEVER, listOf("gate1"), tintColorHex = 0xFF3DF5C8),
                SwitchDef("sw_real", 955f, y - 88f, 44f, 26f, Dimension.REAL, SwitchType.LEVER, listOf("gate1"), tintColorHex = 0xFFF5A33D)
            ),
            doors = listOf(
                DoorDef("gate1", 1095f, y - 280f, 34f, 280f, null, DoorKind.GATE, requiredSwitchIds = listOf("sw_shadow", "sw_real"), tintColorHex = 0xFF3DF5C8)
            ),
            hazards = listOf(
                HazardDef("h1", 510f, y - 90f, 32f, 28f, Dimension.REAL, HazardType.SPIKES)
            ),
            gravityZones = emptyList(),
            collectibles = listOf(
                CollectibleDef("c1", 510f, y - 140f, Dimension.SHADOW),
                CollectibleDef("c2", 745f, y - 266f, Dimension.SHADOW),
                CollectibleDef("c3", 980f, y - 134f, Dimension.REAL)
            ),
            parTimeSec = 24f,
            hints = listOf(
                LevelHint(720f, y - 150f, null, "Pull both the Shadow cryo lever & Real amber lever to open the Barrier.")
            ),
            isHandcrafted = true,
            difficultyTier = 2
        )
    }

    private fun level4SplitAscent(): LevelDefinition {
        val y = floorBase() + 30f
        return LevelDefinition(
            id = "campaign_4",
            levelNumber = 4,
            title = "Split Ascent",
            chapter = 1,
            theme = WorldTheme.ABANDONED_LAB,
            seed = 1004L,
            worldWidth = 1480f,
            worldHeight = 760f,
            spawnReal = Vec2(90f, y - 48f),
            spawnShadow = Vec2(90f, y - 48f),
            exitReal = ExitPortalDef(1300f, y - 168f - 84f),
            exitShadow = ExitPortalDef(1300f, y - 168f - 84f),
            platforms = listOf(
                PlatformDef("p1", 0f, y, 360f, 200f, null),
                PlatformDef("p2", 390f, y - 66f, 160f, 24f, Dimension.REAL),
                PlatformDef("p3", 580f, y - 132f, 160f, 24f, Dimension.SHADOW),
                PlatformDef("p4", 770f, y - 196f, 170f, 24f, null),
                PlatformDef("p5", 980f, y - 196f, 140f, 24f, Dimension.REAL),
                PlatformDef("p6", 1140f, y - 168f, 340f, 340f, null)
            ),
            switches = listOf(
                SwitchDef("sw_s4", 638f, y - 158f, 44f, 26f, Dimension.SHADOW, SwitchType.LEVER, listOf("obs1"), tintColorHex = 0xFF3DF5C8),
                SwitchDef("sw1", 830f, y - 222f, 44f, 26f, Dimension.REAL, SwitchType.LEVER, listOf("obs1"), tintColorHex = 0xFFFFB240)
            ),
            doors = listOf(
                DoorDef("obs1", 1160f, y - 168f - 260f, 34f, 260f, null, DoorKind.OBSTACLE, requiredSwitchIds = listOf("sw_s4", "sw1"), tintColorHex = 0xFFFFB240)
            ),
            hazards = listOf(
                HazardDef("h1", 650f, y - 164f, 32f, 32f, Dimension.REAL, HazardType.VOID_ORB, patrolDy = -75f, patrolSpeed = 2.1f),
                HazardDef("h2", 1040f, y - 224f, 36f, 28f, Dimension.SHADOW, HazardType.SPIKES)
            ),
            gravityZones = emptyList(),
            collectibles = listOf(
                CollectibleDef("c1", 470f, y - 120f, Dimension.REAL),
                CollectibleDef("c2", 660f, y - 196f, Dimension.SHADOW),
                CollectibleDef("c3", 1050f, y - 262f, Dimension.REAL)
            ),
            parTimeSec = 26f,
            hints = listOf(
                LevelHint(830f, y - 210f, null, "Activate both Shadow and Real levers to dissolve the Barrier.")
            ),
            isHandcrafted = true,
            difficultyTier = 2
        )
    }

    private fun level5CryoConduits(): LevelDefinition {
        val y = floorBase()
        return LevelDefinition(
            id = "campaign_5",
            levelNumber = 5,
            title = "Obsidian Ferry",
            chapter = 2,
            theme = WorldTheme.SHADOW_KINGDOM,
            seed = 1005L,
            worldWidth = 1560f,
            worldHeight = 720f,
            spawnReal = Vec2(90f, y - 48f),
            spawnShadow = Vec2(90f, y - 48f),
            exitReal = ExitPortalDef(1380f, y - 84f),
            exitShadow = ExitPortalDef(1380f, y - 84f),
            platforms = listOf(
                PlatformDef("p1", 0f, y, 310f, 200f, null),
                PlatformDef("pm1", 340f, y - 20f, 130f, 24f, null, isMoving = true, moveDx = 190f, moveSpeed = 1.35f),
                PlatformDef("p2", 690f, y - 50f, 180f, 28f, null),
                PlatformDef("pm2", 910f, y - 50f, 130f, 24f, Dimension.SHADOW, isMoving = true, moveDy = -90f, moveSpeed = 1.6f),
                PlatformDef("p3", 1080f, y - 120f, 120f, 26f, Dimension.REAL),
                PlatformDef("p4", 1220f, y, 340f, 200f, null)
            ),
            switches = listOf(
                SwitchDef("sw1", 755f, y - 76f, 44f, 26f, Dimension.SHADOW, SwitchType.LEVER, listOf("br1"), tintColorHex = 0xFFCC7AFF)
            ),
            doors = listOf(
                DoorDef("br1", 1080f, y - 34f, 140f, 22f, Dimension.REAL, DoorKind.BRIDGE, tintColorHex = 0xFFCC7AFF)
            ),
            hazards = listOf(
                HazardDef("h1", 760f, y - 170f, 34f, 34f, Dimension.REAL, HazardType.SHADOW_CREATURE, patrolDx = 110f, patrolSpeed = 1.7f),
                HazardDef("h2", 970f, y - 140f, 34f, 34f, Dimension.SHADOW, HazardType.VOID_ORB, patrolDx = 80f, patrolSpeed = 1.9f)
            ),
            gravityZones = emptyList(),
            collectibles = listOf(
                CollectibleDef("c1", 510f, y - 92f, null),
                CollectibleDef("c2", 780f, y - 122f, Dimension.SHADOW),
                CollectibleDef("c3", 1140f, y - 174f, Dimension.REAL)
            ),
            parTimeSec = 27f,
            hints = listOf(
                LevelHint(410f, y - 60f, null, "Moving conduits carry both realities smoothly.")
            ),
            isHandcrafted = true,
            difficultyTier = 3
        )
    }

    private fun level6TwinPlates(): LevelDefinition {
        val y = floorBase()
        return LevelDefinition(
            id = "campaign_6",
            levelNumber = 6,
            title = "Twin Resonance",
            chapter = 2,
            theme = WorldTheme.SHADOW_KINGDOM,
            seed = 1006L,
            worldWidth = 1520f,
            worldHeight = 720f,
            spawnReal = Vec2(90f, y - 48f),
            spawnShadow = Vec2(90f, y - 48f),
            exitReal = ExitPortalDef(1340f, y - 84f, requiredSwitchIds = listOf("dp_real", "dp_shadow")),
            exitShadow = ExitPortalDef(1340f, y - 84f, requiredSwitchIds = listOf("dp_real", "dp_shadow")),
            platforms = listOf(
                PlatformDef("p1", 0f, y, 420f, 200f, null),
                PlatformDef("p2", 440f, y - 40f, 240f, 28f, null),
                PlatformDef("p3", 710f, y - 80f, 240f, 28f, null),
                PlatformDef("p_shadow_hi", 805f, y - 164f, 145f, 24f, Dimension.SHADOW, isOneWay = true),
                PlatformDef("p4", 980f, y - 40f, 200f, 28f, null),
                PlatformDef("p5", 1200f, y, 320f, 200f, null)
            ),
            switches = listOf(
                SwitchDef("dp_real", 738f, y - 98f, 58f, 18f, Dimension.REAL, SwitchType.DUAL_PLATE, listOf("gate_exit"), dualPairId = "dp_shadow", tintColorHex = 0xFFCC7AFF),
                SwitchDef("dp_shadow", 848f, y - 182f, 58f, 18f, Dimension.SHADOW, SwitchType.DUAL_PLATE, listOf("gate_exit"), dualPairId = "dp_real", tintColorHex = 0xFF49E8FF),
                SwitchDef("sw_keep", 1060f, y - 66f, 44f, 26f, Dimension.REAL, SwitchType.LEVER, listOf("gate_final"), tintColorHex = 0xFFF2B680)
            ),
            doors = listOf(
                DoorDef("gate_exit", 1004f, y - 40f - 260f, 34f, 260f, null, DoorKind.GATE, requiredSwitchIds = listOf("dp_real", "dp_shadow"), tintColorHex = 0xFFCC7AFF),
                DoorDef("gate_final", 1220f, y - 260f, 34f, 260f, null, DoorKind.GATE, tintColorHex = 0xFFF2B680)
            ),
            hazards = listOf(
                HazardDef("h1", 540f, y - 68f, 38f, 28f, Dimension.SHADOW, HazardType.SPIKES)
            ),
            gravityZones = emptyList(),
            collectibles = listOf(
                CollectibleDef("c1", 560f, y - 122f, Dimension.REAL),
                CollectibleDef("c2", 875f, y - 224f, Dimension.SHADOW),
                CollectibleDef("c3", 1120f, y - 110f, null)
            ),
            parTimeSec = 30f,
            hints = listOf(
                LevelHint(760f, y - 120f, null, "Hold REAL on the lower plate, then jump SHADOW onto the upper plate!")
            ),
            isHandcrafted = true,
            difficultyTier = 3
        )
    }

    private fun level7ZeroDrift(): LevelDefinition {
        val y = floorBase() + 40f
        return LevelDefinition(
            id = "campaign_7",
            levelNumber = 7,
            title = "Prism Drift",
            chapter = 3,
            theme = WorldTheme.CRYSTAL_CAVERNS,
            seed = 1007L,
            worldWidth = 1580f,
            worldHeight = 760f,
            spawnReal = Vec2(90f, y - 48f),
            spawnShadow = Vec2(90f, y - 48f),
            exitReal = ExitPortalDef(1400f, y - 220f - 84f),
            exitShadow = ExitPortalDef(1400f, y - 220f - 84f),
            platforms = listOf(
                PlatformDef("p1", 0f, y, 360f, 200f, null),
                PlatformDef("p2", 410f, y - 180f, 210f, 28f, null),
                PlatformDef("p3", 680f, y - 120f, 180f, 26f, Dimension.REAL),
                PlatformDef("p4", 910f, y - 210f, 190f, 26f, Dimension.SHADOW),
                PlatformDef("p5", 1160f, y - 220f, 420f, 380f, null)
            ),
            switches = listOf(
                SwitchDef("sw1", 740f, y - 146f, 44f, 26f, Dimension.REAL, SwitchType.LEVER, listOf("br1"), tintColorHex = 0xFF6EECE0)
            ),
            doors = listOf(
                DoorDef("br1", 860f, y - 185f, 300f, 22f, Dimension.SHADOW, DoorKind.BRIDGE, tintColorHex = 0xFF6EECE0)
            ),
            hazards = listOf(
                HazardDef("h1", 500f, y - 210f, 34f, 30f, Dimension.SHADOW, HazardType.ENERGY_BEAM, patrolDy = 100f, patrolSpeed = 2.0f),
                HazardDef("h2", 1020f, y - 244f, 32f, 32f, Dimension.REAL, HazardType.VOID_ORB, patrolDx = 90f, patrolSpeed = 1.8f)
            ),
            gravityZones = listOf(
                GravityZoneDef("gz1", 340f, y - 270f, 180f, 270f, Dimension.SHADOW, 0.36f)
            ),
            collectibles = listOf(
                CollectibleDef("c1", 430f, y - 235f, Dimension.SHADOW),
                CollectibleDef("c2", 770f, y - 190f, Dimension.REAL),
                CollectibleDef("c3", 1230f, y - 278f, null)
            ),
            parTimeSec = 30f,
            hints = listOf(
                LevelHint(410f, y - 70f, null, "Shadow low-gravity zones let you leap far higher.")
            ),
            isHandcrafted = true,
            difficultyTier = 4
        )
    }

    private fun level8TimedVault(): LevelDefinition {
        val y = floorBase()
        return LevelDefinition(
            id = "campaign_8",
            levelNumber = 8,
            title = "Sky Cadence",
            chapter = 4,
            theme = WorldTheme.FLOATING_RUINS,
            seed = 1008L,
            worldWidth = 1660f,
            worldHeight = 740f,
            spawnReal = Vec2(90f, y - 48f),
            spawnShadow = Vec2(90f, y - 48f),
            exitReal = ExitPortalDef(1480f, y - 84f),
            exitShadow = ExitPortalDef(1480f, y - 84f),
            platforms = listOf(
                PlatformDef("p1", 0f, y, 320f, 200f, null),
                PlatformDef("p2", 360f, y - 56f, 200f, 26f, null),
                PlatformDef("p3", 610f, y - 110f, 190f, 26f, Dimension.REAL),
                PlatformDef("pm1", 840f, y - 90f, 140f, 24f, null, isMoving = true, moveDx = 150f, moveSpeed = 1.65f),
                PlatformDef("p4", 1140f, y - 50f, 160f, 26f, null),
                PlatformDef("p5", 1320f, y, 340f, 200f, null)
            ),
            switches = listOf(
                SwitchDef("tm1", 430f, y - 82f, 44f, 26f, Dimension.REAL, SwitchType.TIMED_SWITCH, listOf("gate_t"), timedDurationSec = 10f, tintColorHex = 0xFFF5B84B)
            ),
            doors = listOf(
                DoorDef("gate_t", 1210f, y - 180f, 26f, 130f, null, DoorKind.GATE, tintColorHex = 0xFFF5B84B)
            ),
            hazards = listOf(
                HazardDef("h1", 680f, y - 140f, 36f, 30f, Dimension.SHADOW, HazardType.SHADOW_CREATURE, patrolDx = 95f, patrolSpeed = 2.0f),
                HazardDef("h2", 970f, y - 160f, 32f, 32f, Dimension.REAL, HazardType.VOID_ORB, patrolDy = 80f, patrolSpeed = 2.2f)
            ),
            gravityZones = listOf(
                GravityZoneDef("gz1", 590f, y - 240f, 140f, 180f, Dimension.SHADOW, 0.42f)
            ),
            collectibles = listOf(
                CollectibleDef("c1", 700f, y - 165f, Dimension.REAL),
                CollectibleDef("c2", 940f, y - 150f, Dimension.SHADOW),
                CollectibleDef("c3", 1390f, y - 62f, null)
            ),
            parTimeSec = 28f,
            hints = listOf(
                LevelHint(430f, y - 100f, null, "Trigger the timed switch and cross before it seals!")
            ),
            isHandcrafted = true,
            difficultyTier = 4
        )
    }

    private fun level9ShadowSentinel(): LevelDefinition {
        val y = floorBase()
        return LevelDefinition(
            id = "campaign_9",
            levelNumber = 9,
            title = "Sun Dial Sanctum",
            chapter = 5,
            theme = WorldTheme.ANCIENT_TEMPLE,
            seed = 1009L,
            worldWidth = 1760f,
            worldHeight = 760f,
            spawnReal = Vec2(90f, y - 48f),
            spawnShadow = Vec2(90f, y - 48f),
            exitReal = ExitPortalDef(1580f, y - 84f),
            exitShadow = ExitPortalDef(1580f, y - 84f),
            platforms = listOf(
                PlatformDef("p1", 0f, y, 320f, 220f, null),
                PlatformDef("p2", 360f, y - 40f, 200f, 26f, Dimension.REAL),
                PlatformDef("p3", 590f, y - 104f, 190f, 26f, null),
                PlatformDef("p4", 820f, y - 168f, 190f, 26f, Dimension.SHADOW),
                PlatformDef("p5", 1060f, y - 104f, 200f, 26f, null),
                PlatformDef("p6", 1300f, y - 52f, 140f, 26f, Dimension.REAL),
                PlatformDef("p7", 1460f, y, 300f, 220f, null)
            ),
            switches = listOf(
                SwitchDef("sw1", 650f, y - 130f, 44f, 26f, Dimension.REAL, SwitchType.LEVER, listOf("br1"), tintColorHex = 0xFFFFBD4A),
                SwitchDef("sw2", 1130f, y - 130f, 44f, 26f, Dimension.SHADOW, SwitchType.TIMED_SWITCH, listOf("g1"), timedDurationSec = 9f, tintColorHex = 0xFFFF7AA8)
            ),
            doors = listOf(
                DoorDef("br1", 790f, y - 104f, 260f, 22f, Dimension.SHADOW, DoorKind.BRIDGE, tintColorHex = 0xFFFFBD4A),
                DoorDef("g1", 1480f, y - 132f, 28f, 132f, null, DoorKind.GATE, tintColorHex = 0xFFFF7AA8)
            ),
            hazards = listOf(
                HazardDef("h1", 440f, y - 72f, 32f, 32f, Dimension.SHADOW, HazardType.SHADOW_CREATURE, patrolDx = 90f, patrolSpeed = 2.0f),
                HazardDef("h2", 900f, y - 200f, 36f, 28f, Dimension.REAL, HazardType.SPIKES),
                HazardDef("h3", 1340f, y - 110f, 32f, 32f, Dimension.REAL, HazardType.ENERGY_BEAM, patrolDy = 60f, patrolSpeed = 2.3f)
            ),
            gravityZones = listOf(
                GravityZoneDef("gz1", 1040f, y - 230f, 160f, 150f, Dimension.SHADOW, 0.4f)
            ),
            collectibles = listOf(
                CollectibleDef("c1", 685f, y - 190f, Dimension.REAL),
                CollectibleDef("c2", 915f, y - 220f, Dimension.SHADOW),
                CollectibleDef("c3", 1370f, y - 140f, Dimension.SHADOW)
            ),
            parTimeSec = 34f,
            hints = listOf(
                LevelHint(1130f, y - 150f, null, "Alternate realms to outmaneuver sentinels.")
            ),
            isHandcrafted = true,
            difficultyTier = 5
        )
    }

    private fun level10HarmonicRift(): LevelDefinition {
        val y = floorBase()
        return LevelDefinition(
            id = "campaign_10",
            levelNumber = 10,
            title = "Quantum Horizon",
            chapter = 6,
            theme = WorldTheme.QUANTUM_DIMENSION,
            seed = 1010L,
            worldWidth = 1900f,
            worldHeight = 760f,
            spawnReal = Vec2(90f, y - 48f),
            spawnShadow = Vec2(90f, y - 48f),
            exitReal = ExitPortalDef(1720f, y - 84f, requiredSwitchIds = listOf("sw_a", "sw_b")),
            exitShadow = ExitPortalDef(1720f, y - 84f, requiredSwitchIds = listOf("sw_a", "sw_b")),
            platforms = listOf(
                PlatformDef("p1", 0f, y, 300f, 220f, null),
                PlatformDef("pm1", 340f, y - 30f, 130f, 24f, Dimension.REAL, isMoving = true, moveDx = 150f, moveSpeed = 1.6f),
                PlatformDef("p2", 650f, y - 92f, 180f, 26f, null),
                PlatformDef("p3", 890f, y - 160f, 210f, 26f, Dimension.SHADOW),
                PlatformDef("pm2", 1140f, y - 100f, 140f, 24f, null, isMoving = true, moveDy = -80f, moveSpeed = 1.75f),
                PlatformDef("p4", 1330f, y - 48f, 190f, 26f, null),
                PlatformDef("p5", 1560f, y, 340f, 220f, null)
            ),
            switches = listOf(
                SwitchDef("sw_a", 715f, y - 118f, 44f, 26f, Dimension.REAL, SwitchType.LEVER, listOf("br_q", "g_final"), tintColorHex = 0xFF5CF2CC),
                SwitchDef("sw_b", 970f, y - 186f, 44f, 26f, Dimension.SHADOW, SwitchType.LEVER, listOf("g_final"), tintColorHex = 0xFF00F5FF)
            ),
            doors = listOf(
                DoorDef("br_q", 860f, y - 92f, 250f, 22f, Dimension.SHADOW, DoorKind.BRIDGE, tintColorHex = 0xFF5CF2CC),
                DoorDef("g_final", 1580f, y - 270f, 36f, 270f, null, DoorKind.GATE, requiredSwitchIds = listOf("sw_a", "sw_b"), tintColorHex = 0xFF00F5FF)
            ),
            hazards = listOf(
                HazardDef("h1", 490f, y - 120f, 34f, 34f, Dimension.SHADOW, HazardType.VOID_ORB, patrolDy = 90f, patrolSpeed = 2.1f),
                HazardDef("h2", 950f, y - 245f, 34f, 34f, Dimension.REAL, HazardType.SHADOW_CREATURE, patrolDx = 120f, patrolSpeed = 2.0f),
                HazardDef("h3", 1410f, y - 78f, 44f, 30f, Dimension.SHADOW, HazardType.SPIKES)
            ),
            gravityZones = listOf(
                GravityZoneDef("gz1", 820f, y - 260f, 160f, 200f, Dimension.SHADOW, 0.38f)
            ),
            collectibles = listOf(
                CollectibleDef("c1", 500f, y - 112f, Dimension.REAL),
                CollectibleDef("c2", 1000f, y - 242f, Dimension.SHADOW),
                CollectibleDef("c3", 1430f, y - 120f, null)
            ),
            parTimeSec = 38f,
            hints = listOf(
                LevelHint(715f, y - 140f, null, "Two harmonic locks seal the Quantum exit.")
            ),
            isHandcrafted = true,
            difficultyTier = 5
        )
    }
}
