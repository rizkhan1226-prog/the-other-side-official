package com.example.core

import androidx.compose.ui.graphics.Color

enum class Dimension {
    REAL,
    SHADOW;

    fun opposite(): Dimension = if (this == REAL) SHADOW else REAL
}

enum class GameMode {
    CAMPAIGN,
    INFINITE,
    DAILY,
    TIME_TRIAL
}

enum class WorldTheme(
    val displayName: String,
    val subtitle: String,
    val chapterIndex: Int
) {
    FORGOTTEN_FOREST("Forgotten Forest", "Sunlit arches & mossy echoes", 0),
    ABANDONED_LAB("Abandoned Lab", "Rust girders & cryo conduits", 1),
    SHADOW_KINGDOM("Shadow Kingdom", "Obsidian spires & void crowns", 2),
    CRYSTAL_CAVERNS("Crystal Caverns", "Prism vaults & singing stone", 3),
    FLOATING_RUINS("Floating Ruins", "Sky monoliths & drift bridges", 4),
    ANCIENT_TEMPLE("Ancient Temple", "Sun dials & twin sanctuaries", 5),
    QUANTUM_DIMENSION("Quantum Dimension", "Phase lattices & rift cores", 6)
}

enum class PlayerAnimState {
    IDLE,
    WALK,
    RUN,
    JUMP,
    FALL,
    LAND,
    SHIFT,
    DEAD,
    VICTORY
}

enum class SwitchType {
    /** Toggle switch triggered by Interact button when nearby (stays toggled). */
    LEVER,
    /** Pressure plate held down while either character stands on it. */
    PRESSURE_PLATE,
    /** Toggle switch triggered by Interact button that opens linked objects for a timed window. */
    TIMED_SWITCH,
    /** Paired plate: requires both Real and Shadow characters simultaneously on matching plates. */
    DUAL_PLATE
}

enum class HazardType {
    SPIKES,
    VOID_ORB,
    ENERGY_BEAM,
    SHADOW_CREATURE
}

enum class DoorKind {
    /** Solid wall barrier that opens/retracts when activated. */
    GATE,
    /** Horizontal bridge platform that materializes when activated. */
    BRIDGE,
    /** Shadow obstacle crystal that dissolves when activated (revealing real/shadow passage). */
    OBSTACLE
}

enum class ParticleKind {
    DUST,
    SPARK,
    RIFT,
    SHARD,
    AMBIENT,
    DEATH,
    LANDING,
    VICTORY
}

data class Vec2(val x: Float, val y: Float)

data class PlatformDef(
    val id: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    /** Null means the platform exists solidly in BOTH dimensions. */
    val dimension: Dimension? = null,
    val isMoving: Boolean = false,
    val moveDx: Float = 0f,
    val moveDy: Float = 0f,
    val moveSpeed: Float = 0f,
    val movePhase: Float = 0f,
    val isOneWay: Boolean = false
)

data class SwitchDef(
    val id: String,
    val x: Float,
    val y: Float,
    val width: Float = 44f,
    val height: Float = 26f,
    val dimension: Dimension,
    val type: SwitchType,
    val targetIds: List<String>,
    val timedDurationSec: Float = 0f,
    val dualPairId: String? = null,
    val tintColorHex: Long = 0xFF39E2F5
)

data class DoorDef(
    val id: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val dimension: Dimension?,
    val kind: DoorKind,
    val startsOpen: Boolean = false,
    val requiredSwitchIds: List<String> = emptyList(),
    val tintColorHex: Long = 0xFF39E2F5
)

data class HazardDef(
    val id: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val dimension: Dimension?,
    val type: HazardType,
    val patrolDx: Float = 0f,
    val patrolDy: Float = 0f,
    val patrolSpeed: Float = 0f,
    val patrolPhase: Float = 0f
)

data class GravityZoneDef(
    val id: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val dimension: Dimension,
    /** Multiplier relative to normal gravity. e.g. 0.45f = low gravity float, -0.7f = upward lift. */
    val gravityScale: Float
)

data class CollectibleDef(
    val id: String,
    val x: Float,
    val y: Float,
    val dimension: Dimension?
)

data class ExitPortalDef(
    val x: Float,
    val y: Float,
    val width: Float = 56f,
    val height: Float = 84f,
    val requiresBothAligned: Boolean = false,
    val requiredSwitchIds: List<String> = emptyList()
)

data class LevelHint(
    val x: Float,
    val y: Float,
    val dimension: Dimension?,
    val text: String
)

data class LevelDefinition(
    val id: String,
    val levelNumber: Int,
    val title: String,
    val chapter: Int,
    val theme: WorldTheme,
    val seed: Long,
    val worldWidth: Float,
    val worldHeight: Float,
    val spawnReal: Vec2,
    val spawnShadow: Vec2,
    val exitReal: ExitPortalDef,
    val exitShadow: ExitPortalDef,
    val platforms: List<PlatformDef>,
    val switches: List<SwitchDef>,
    val doors: List<DoorDef>,
    val hazards: List<HazardDef>,
    val gravityZones: List<GravityZoneDef>,
    val collectibles: List<CollectibleDef>,
    val parTimeSec: Float,
    val hints: List<LevelHint> = emptyList(),
    val isHandcrafted: Boolean = false,
    val difficultyTier: Int = 1
)

/** Runtime snapshot of a character inside one dimension. */
data class CharacterState(
    val dimension: Dimension,
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val width: Float = 28f,
    val height: Float = 46f,
    val facing: Int = 1,
    val onGround: Boolean = false,
    val touchingWallDir: Int = 0,
    val coyoteTimer: Float = 0f,
    val jumpBufferTimer: Float = 0f,
    val squashX: Float = 1f,
    val squashY: Float = 1f,
    val animState: PlayerAnimState = PlayerAnimState.IDLE,
    val animTime: Float = 0f,
    val inGravityZoneScale: Float = 1f,
    val nearSwitchId: String? = null,
    val reachedExit: Boolean = false
)

data class Particle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val size: Float,
    val life: Float,
    val maxLife: Float,
    val color: Color,
    val kind: ParticleKind
)

data class RuntimeDoorState(
    val openProgress: Float = 0f,
    val isOpen: Boolean = false
)

data class RuntimeSwitchState(
    val isActivated: Boolean = false,
    val isPressed: Boolean = false,
    val timerRemaining: Float = 0f
)

data class InputState(
    val left: Boolean = false,
    val right: Boolean = false,
    val jumpHeld: Boolean = false,
    val jumpJustPressed: Boolean = false,
    val interactJustPressed: Boolean = false,
    val switchJustPressed: Boolean = false
)

enum class PlayPhase {
    PLAYING,
    DEAD_RESPAWNING,
    VICTORY
}

data class GameSnapshot(
    val level: LevelDefinition,
    val mode: GameMode,
    val activeDimension: Dimension,
    val realPlayer: CharacterState,
    val shadowPlayer: CharacterState,
    val switches: Map<String, RuntimeSwitchState>,
    val doors: Map<String, RuntimeDoorState>,
    val collectedIds: Set<String>,
    val particles: List<Particle>,
    val elapsedTimeSec: Float,
    val deaths: Int,
    val switchesUsedCount: Int,
    val dimensionSwitchCount: Int,
    val transitionProgress: Float,
    val transitionFrom: Dimension,
    val transitionOrigin: Vec2,
    val cameraX: Float,
    val cameraY: Float,
    val shakeIntensity: Float,
    val worldTime: Float,
    val phase: PlayPhase,
    val deathTimer: Float,
    val activeHintText: String?,
    val echoVisionEnabled: Boolean,
    val exitUnlocked: Boolean,
    val interactionPrompt: String?,
    val realAnchored: Boolean = false,
    val shadowAnchored: Boolean = false,
    val twinLinkMode: Boolean = true,
    val barrierBannerText: String? = null,
    val barrierBannerAccent: Color = Color(0xFF3EE0A5)
)

data class DimensionPalette(
    val skyTop: Color,
    val skyBottom: Color,
    val horizonGlow: Color,
    val mistColor: Color,
    val platformFill: Color,
    val platformEdge: Color,
    val platformTopHighlight: Color,
    val movingPlatformAccent: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val hazardColor: Color,
    val silhouetteFar: Color,
    val silhouetteMid: Color,
    val ambientParticle: Color,
    val characterBody: Color,
    val characterCloak: Color,
    val characterGlow: Color,
    val godRayColor: Color,
    val backdropResId: Int,
    val isDark: Boolean
)

data class SkinDefinition(
    val id: String,
    val name: String,
    val subtitle: String,
    val unlockRule: String,
    val costShards: Int,
    val realBody: Color,
    val realCloak: Color,
    val realGlow: Color,
    val shadowBody: Color,
    val shadowCloak: Color,
    val shadowGlow: Color
)

data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val rewardShards: Int,
    val iconKey: String
)

data class DailyRewardDef(
    val day: Int,
    val title: String,
    val shards: Int,
    val skinUnlockId: String? = null
)

data class LevelCompletionResult(
    val level: LevelDefinition,
    val mode: GameMode,
    val elapsedTimeSec: Float,
    val deaths: Int,
    val collectedShards: Int,
    val totalShards: Int,
    val starsEarned: Int,
    val isNewBestTime: Boolean,
    val newlyUnlockedAchievements: List<AchievementDef>
)

data class ControlSettings(
    val buttonScale: Float = 1.0f,
    val buttonOpacity: Float = 0.85f,
    val swapControls: Boolean = false,
    val sfxEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val echoVisionDefault: Boolean = true
)
