package com.example.engine

import androidx.compose.ui.graphics.Color
import com.example.core.CharacterState
import com.example.core.Dimension
import com.example.core.DoorDef
import com.example.core.DoorKind
import com.example.core.GameMode
import com.example.core.GameSnapshot
import com.example.core.HazardDef
import com.example.core.HazardType
import com.example.core.InputState
import com.example.core.LevelDefinition
import com.example.core.Particle
import com.example.core.ParticleKind
import com.example.core.PlatformDef
import com.example.core.PlayPhase
import com.example.core.PlayerAnimState
import com.example.core.RuntimeDoorState
import com.example.core.RuntimeSwitchState
import com.example.core.SwitchDef
import com.example.core.SwitchType
import com.example.core.ThemePalettes
import com.example.core.Vec2
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin
import kotlin.random.Random

/**
 * Shared physics & dual-dimension simulation constants.
 * LevelValidator imports these exact values to guarantee solvability.
 */
object PhysicsConstants {
    const val GRAVITY = 1520f
    const val MAX_FALL_SPEED = 780f
    const val MOVE_ACCEL_GROUND = 2600f
    const val MOVE_DECEL_GROUND = 2400f
    const val MOVE_ACCEL_AIR = 1750f
    const val MOVE_DECEL_AIR = 900f
    const val MAX_RUN_SPEED = 295f
    const val JUMP_SPEED = 605f
    const val JUMP_CUT_MULTIPLIER = 0.48f
    const val COYOTE_TIME = 0.12f
    const val JUMP_BUFFER_TIME = 0.13f
    const val WALL_SLIDE_MAX_SPEED = 185f
    const val PLAYER_WIDTH = 28f
    const val PLAYER_HEIGHT = 46f

    /** Theoretical max jump apex height (world units). */
    const val MAX_JUMP_HEIGHT = (JUMP_SPEED * JUMP_SPEED) / (2f * GRAVITY) // ~120 units
    /** Safe horizontal jump reach on flat terrain (world units). */
    const val MAX_FLAT_JUMP_GAP = 195f
    /** Safe vertical step height for puzzle validation (world units). */
    const val SAFE_JUMP_HEIGHT = 104f
}

/**
 * Complete dual-dimension 2D puzzle-platformer engine.
 * Moves both Real World and Shadow World characters simultaneously from shared inputs
 * while applying per-dimension collision geometry, gravity zones, switches, hazards, and doors.
 */
class GameEngine(
    private val soundEngine: SoundEngine,
    private val onHapticTick: (strong: Boolean) -> Unit = {}
) {
    private var level: LevelDefinition? = null
    private var mode: GameMode = GameMode.CAMPAIGN
    private var activeDimension: Dimension = Dimension.REAL
    private var realPlayer: CharacterState = CharacterState(Dimension.REAL, 0f, 0f)
    private var shadowPlayer: CharacterState = CharacterState(Dimension.SHADOW, 0f, 0f)
    private val switchStates = mutableMapOf<String, RuntimeSwitchState>()
    private val doorStates = mutableMapOf<String, RuntimeDoorState>()
    private val collectedIds = mutableSetOf<String>()
    private val particles = mutableListOf<Particle>()

    private var elapsedTimeSec = 0f
    private var deaths = 0
    private var switchesUsedCount = 0
    private var dimensionSwitchCount = 0
    private var transitionProgress = 1f
    private var transitionFrom = Dimension.REAL
    private var transitionOrigin = Vec2(0f, 0f)
    private var cameraX = 0f
    private var cameraY = 0f
    private var shakeIntensity = 0f
    private var worldTime = 0f
    private var phase = PlayPhase.PLAYING
    private var deathTimer = 0f
    private var echoVisionEnabled = true
    private var realAnchored = false
    private var shadowAnchored = false
    private var twinLinkMode = true
    private var barrierBannerText: String? = null
    private var barrierBannerTimer = 0f
    private var barrierBannerAccent: Color = Color(0xFF3EE0A5)
    private var onVictoryCallback: (() -> Unit)? = null
    private var onSwitchDimensionCallback: (() -> Unit)? = null
    private var ambientTimer = 0f
    private var footstepTimer = 0f

    private var prevJumpHeld = false
    private val rng = Random(System.currentTimeMillis())

    fun loadLevel(
        newLevel: LevelDefinition,
        newMode: GameMode,
        echoDefault: Boolean,
        preserveDeaths: Int = 0,
        onVictory: () -> Unit,
        onDimensionSwitch: () -> Unit
    ) {
        level = newLevel
        mode = newMode
        onVictoryCallback = onVictory
        onSwitchDimensionCallback = onDimensionSwitch
        activeDimension = Dimension.REAL
        soundEngine.setTheme(newLevel.theme)
        soundEngine.setActiveDimension(Dimension.REAL)
        realPlayer = CharacterState(
            dimension = Dimension.REAL,
            x = newLevel.spawnReal.x,
            y = newLevel.spawnReal.y,
            width = PhysicsConstants.PLAYER_WIDTH,
            height = PhysicsConstants.PLAYER_HEIGHT
        )
        shadowPlayer = CharacterState(
            dimension = Dimension.SHADOW,
            x = newLevel.spawnShadow.x,
            y = newLevel.spawnShadow.y,
            width = PhysicsConstants.PLAYER_WIDTH,
            height = PhysicsConstants.PLAYER_HEIGHT
        )
        switchStates.clear()
        newLevel.switches.forEach { sw ->
            switchStates[sw.id] = RuntimeSwitchState()
        }
        doorStates.clear()
        newLevel.doors.forEach { door ->
            doorStates[door.id] = RuntimeDoorState(
                openProgress = if (door.startsOpen) 1f else 0f,
                isOpen = door.startsOpen
            )
        }
        collectedIds.clear()
        particles.clear()
        elapsedTimeSec = 0f
        deaths = preserveDeaths
        switchesUsedCount = 0
        dimensionSwitchCount = 0
        transitionProgress = 1f
        transitionFrom = Dimension.REAL
        transitionOrigin = Vec2(realPlayer.x + realPlayer.width / 2f, realPlayer.y + realPlayer.height / 2f)
        cameraX = realPlayer.x
        cameraY = realPlayer.y - 120f
        shakeIntensity = 0f
        phase = PlayPhase.PLAYING
        deathTimer = 0f
        echoVisionEnabled = echoDefault
        realAnchored = false
        shadowAnchored = false
        twinLinkMode = true
        barrierBannerText = null
        barrierBannerTimer = 0f
        barrierBannerAccent = Color(0xFF3EE0A5)
        footstepTimer = 0f
        prevJumpHeld = false
    }

    fun restartLevel(echoDefault: Boolean) {
        val current = level ?: return
        val cb = onVictoryCallback ?: return
        val dimCb = onSwitchDimensionCallback ?: return
        loadLevel(current, mode, echoDefault, preserveDeaths = deaths, onVictory = cb, onDimensionSwitch = dimCb)
    }

    fun toggleEchoVision() {
        echoVisionEnabled = !echoVisionEnabled
        soundEngine.play(SoundEffect.UI_TAP)
    }

    fun toggleTwinLinkMode() {
        val lvl = level ?: return
        if (activeDimension == Dimension.REAL) {
            shadowAnchored = !shadowAnchored
            twinLinkMode = !shadowAnchored && !realAnchored
            showBarrierBanner(
                if (shadowAnchored) "SHADOW ANCHORED • MOVE REAL" else "BOTH TWINS LINKED",
                if (shadowAnchored) Color(0xFF39E2F5) else Color(0xFFF5B64C),
                1.8f
            )
        } else {
            realAnchored = !realAnchored
            twinLinkMode = !shadowAnchored && !realAnchored
            showBarrierBanner(
                if (realAnchored) "REAL ANCHORED • MOVE SHADOW" else "BOTH TWINS LINKED",
                if (realAnchored) Color(0xFFF5B64C) else Color(0xFF39E2F5),
                1.8f
            )
        }
        val isNowAnchored = if (activeDimension == Dimension.REAL) shadowAnchored else realAnchored
        soundEngine.play(if (isNowAnchored) SoundEffect.ANCHOR_ON else SoundEffect.ANCHOR_OFF)
        onHapticTick(false)
        // Trigger subtle rift ring around newly toggled twin
        val target = if (activeDimension == Dimension.REAL) shadowPlayer else realPlayer
        val pal = ThemePalettes.paletteFor(lvl.theme, target.dimension)
        repeat(10) { i ->
            val ang = (i / 10f) * 2f * PI.toFloat()
            particles.add(
                Particle(
                    x = target.x + target.width * 0.5f,
                    y = target.y + target.height * 0.5f,
                    vx = cos(ang) * 70f,
                    vy = sin(ang) * 70f,
                    size = 3f,
                    life = 0.35f,
                    maxLife = 0.35f,
                    color = pal.accentPrimary,
                    kind = ParticleKind.RIFT
                )
            )
        }
    }

    private fun showBarrierBanner(text: String, accent: Color, durationSec: Float = 2.2f) {
        barrierBannerText = text
        barrierBannerAccent = accent
        barrierBannerTimer = durationSec
    }

    fun step(rawDt: Float, input: InputState, viewportWidthWorld: Float, viewportHeightWorld: Float): GameSnapshot? {
        val lvl = level ?: return null
        val dt = rawDt.coerceIn(0f, 0.035f)
        worldTime += dt

        // Update transition animation
        if (transitionProgress < 1f) {
            transitionProgress = (transitionProgress + dt * 2.9f).coerceAtMost(1f)
        }

        // Decay screen shake & status banner
        shakeIntensity = max(0f, shakeIntensity - dt * 36f)
        if (barrierBannerTimer > 0f) {
            barrierBannerTimer = (barrierBannerTimer - dt).coerceAtLeast(0f)
            if (barrierBannerTimer == 0f) barrierBannerText = null
        }

        // Update ambient particles
        spawnAmbientParticles(lvl, dt)
        updateParticles(dt)

        when (phase) {
            PlayPhase.VICTORY -> {
                realPlayer = realPlayer.copy(animState = PlayerAnimState.VICTORY, animTime = realPlayer.animTime + dt)
                shadowPlayer = shadowPlayer.copy(animState = PlayerAnimState.VICTORY, animTime = shadowPlayer.animTime + dt)
                return buildSnapshot(lvl)
            }

            PlayPhase.DEAD_RESPAWNING -> {
                deathTimer -= dt
                if (deathTimer <= 0f) {
                    respawnAtStart(lvl)
                }
                return buildSnapshot(lvl)
            }

            PlayPhase.PLAYING -> {
                elapsedTimeSec += dt

                // Dimension Switch
                if (input.switchJustPressed) {
                    performDimensionSwitch(lvl)
                }

                // Update switches (pressure plates, dual plates, timers)
                updateSwitchesAndDoors(lvl, dt, input.interactJustPressed)

                // Move active character always; move inactive twin only when NOT anchored
                val prevRealY = realPlayer.y
                val prevShadowY = shadowPlayer.y
                val moveReal = activeDimension == Dimension.REAL || !realAnchored
                val moveShadow = activeDimension == Dimension.SHADOW || !shadowAnchored

                if (moveReal) {
                    realPlayer = stepCharacter(
                        character = realPlayer,
                        lvl = lvl,
                        dt = dt,
                        input = input,
                        jumpReleased = prevJumpHeld && !input.jumpHeld,
                        isActiveDim = activeDimension == Dimension.REAL
                    )
                } else {
                    realPlayer = realPlayer.copy(vx = 0f, vy = 0f, animState = PlayerAnimState.IDLE, animTime = realPlayer.animTime + dt)
                }
                if (moveShadow) {
                    shadowPlayer = stepCharacter(
                        character = shadowPlayer,
                        lvl = lvl,
                        dt = dt,
                        input = input,
                        jumpReleased = prevJumpHeld && !input.jumpHeld,
                        isActiveDim = activeDimension == Dimension.SHADOW
                    )
                } else {
                    shadowPlayer = shadowPlayer.copy(vx = 0f, vy = 0f, animState = PlayerAnimState.IDLE, animTime = shadowPlayer.animTime + dt)
                }
                prevJumpHeld = input.jumpHeld

                // Spawn jump/landing feedback
                if (moveReal && realPlayer.vy < -PhysicsConstants.JUMP_SPEED * 0.85f && prevRealY >= realPlayer.y - 1f) {
                    spawnDustBurst(realPlayer.x + realPlayer.width / 2f, realPlayer.y + realPlayer.height, Dimension.REAL, lvl, 6)
                }
                if (moveShadow && shadowPlayer.vy < -PhysicsConstants.JUMP_SPEED * 0.85f && prevShadowY >= shadowPlayer.y - 1f) {
                    spawnDustBurst(shadowPlayer.x + shadowPlayer.width / 2f, shadowPlayer.y + shadowPlayer.height, Dimension.SHADOW, lvl, 6)
                }

                // Collect shards in the active dimension (or dual shards)
                val activeChar = if (activeDimension == Dimension.REAL) realPlayer else shadowPlayer
                checkCollectibles(lvl, activeChar)

                // Subtle rhythmic footsteps when active twin runs on solid ground
                if (activeChar.onGround && abs(activeChar.vx) > 95f) {
                    footstepTimer -= dt
                    if (footstepTimer <= 0f) {
                        footstepTimer = if (abs(activeChar.vx) > 210f) 0.24f else 0.34f
                        soundEngine.play(
                            if (activeDimension == Dimension.REAL) SoundEffect.FOOTSTEP_REAL
                            else SoundEffect.FOOTSTEP_SHADOW
                        )
                    }
                } else {
                    footstepTimer = 0.08f
                }

                // Keep un-anchored inactive twin cleanly phase-aligned when its own world has no floor underneath
                if (activeDimension == Dimension.REAL && !shadowAnchored) {
                    val shadowHasGround = hasSolidSupportBelow(lvl, shadowPlayer)
                    if (!shadowHasGround) {
                        shadowPlayer = shadowPlayer.copy(
                            x = realPlayer.x,
                            y = realPlayer.y,
                            vx = realPlayer.vx,
                            vy = realPlayer.vy,
                            facing = realPlayer.facing,
                            onGround = realPlayer.onGround,
                            animState = realPlayer.animState
                        )
                    }
                } else if (activeDimension == Dimension.SHADOW && !realAnchored) {
                    val realHasGround = hasSolidSupportBelow(lvl, realPlayer)
                    if (!realHasGround) {
                        realPlayer = realPlayer.copy(
                            x = shadowPlayer.x,
                            y = shadowPlayer.y,
                            vx = shadowPlayer.vx,
                            vy = shadowPlayer.vy,
                            facing = shadowPlayer.facing,
                            onGround = shadowPlayer.onGround,
                            animState = shadowPlayer.animState
                        )
                    }
                }

                // Hazards & abyss pits are lethal in the active dimension (switching worlds phases safely past threats!)
                val activeAfterSync = if (activeDimension == Dimension.REAL) realPlayer else shadowPlayer
                if (checkHazardCollision(lvl, activeAfterSync) || activeAfterSync.y > lvl.worldHeight + 160f) {
                    triggerDeath(lvl)
                } else {
                    // Check exit portal completion
                    val exitUnlocked = areExitRequirementsMet(lvl)
                    val realInExit = overlapsExit(realPlayer, lvl.exitReal)
                    val shadowInExit = overlapsExit(shadowPlayer, lvl.exitShadow)
                    val activeInExit = if (activeDimension == Dimension.REAL) realInExit else shadowInExit
                    realPlayer = realPlayer.copy(reachedExit = realInExit)
                    shadowPlayer = shadowPlayer.copy(reachedExit = shadowInExit)

                    if (exitUnlocked && (activeInExit || (realInExit && shadowInExit))) {
                        phase = PlayPhase.VICTORY
                        soundEngine.play(SoundEffect.VICTORY)
                        onHapticTick(true)
                        spawnVictoryBurst(activeAfterSync.x + activeAfterSync.width / 2f, activeAfterSync.y + activeAfterSync.height / 2f, lvl)
                        onVictoryCallback?.invoke()
                    }
                }

                // Smooth camera tracking active player with subtle horizontal lookahead
                val focus = if (activeDimension == Dimension.REAL) realPlayer else shadowPlayer
                val targetCamX = focus.x + focus.width / 2f + focus.facing * 55f
                val targetCamY = focus.y + focus.height / 2f - 42f
                val lerpSpeed = (dt * 7.2f).coerceAtMost(1f)
                cameraX += (targetCamX - cameraX) * lerpSpeed
                cameraY += (targetCamY - cameraY) * lerpSpeed

                val minX = viewportWidthWorld * 0.5f - 80f
                val maxX = max(minX, lvl.worldWidth - viewportWidthWorld * 0.5f + 80f)
                val minY = viewportHeightWorld * 0.5f - 120f
                val maxY = max(minY, lvl.worldHeight - viewportHeightWorld * 0.5f + 60f)
                cameraX = cameraX.coerceIn(minX, maxX)
                cameraY = cameraY.coerceIn(minY, maxY)

                return buildSnapshot(lvl)
            }
        }
    }

    private fun isStandingOnPlate(lvl: LevelDefinition, c: CharacterState): Boolean {
        return lvl.switches.any { sw ->
            sw.dimension == c.dimension &&
                (sw.type == SwitchType.PRESSURE_PLATE || sw.type == SwitchType.DUAL_PLATE) &&
                isCharacterOverlapping(c, sw.x - 6f, sw.y - 14f, sw.width + 12f, sw.height + 20f)
        }
    }

    private fun performDimensionSwitch(lvl: LevelDefinition) {
        val outgoing = activeDimension
        val outgoingChar = if (outgoing == Dimension.REAL) realPlayer else shadowPlayer

        // Auto-anchor outgoing twin whenever it is holding down a pressure plate or dual plate!
        if (isStandingOnPlate(lvl, outgoingChar)) {
            if (outgoing == Dimension.REAL) realAnchored = true else shadowAnchored = true
            twinLinkMode = !realAnchored && !shadowAnchored
            showBarrierBanner(
                if (outgoing == Dimension.REAL) "REAL HOLDING PLATE • MOVE SHADOW"
                else "SHADOW HOLDING PLATE • MOVE REAL",
                if (outgoing == Dimension.REAL) Color(0xFFF5B64C) else Color(0xFF39E2F5),
                2.2f
            )
            soundEngine.play(SoundEffect.ANCHOR_ON)
        }

        transitionFrom = outgoing
        activeDimension = outgoing.opposite()
        // If switching back TO an anchored twin, un-anchor it automatically so it moves freely
        if (activeDimension == Dimension.REAL && realAnchored) realAnchored = false
        if (activeDimension == Dimension.SHADOW && shadowAnchored) shadowAnchored = false
        twinLinkMode = !realAnchored && !shadowAnchored

        transitionProgress = 0f
        dimensionSwitchCount++
        val focus = if (activeDimension == Dimension.REAL) realPlayer else shadowPlayer
        transitionOrigin = Vec2(focus.x + focus.width / 2f, focus.y + focus.height / 2f)
        shakeIntensity = 6.5f
        soundEngine.setActiveDimension(activeDimension)
        soundEngine.play(
            if (activeDimension == Dimension.SHADOW) SoundEffect.SWITCH_TO_SHADOW
            else SoundEffect.SWITCH_TO_REAL
        )
        onHapticTick(false)
        onSwitchDimensionCallback?.invoke()

        val palette = ThemePalettes.paletteFor(lvl.theme, activeDimension)
        repeat(24) { i ->
            val angle = (i / 24f) * (2f * PI.toFloat()) + rng.nextFloat() * 0.25f
            val speed = 90f + rng.nextFloat() * 210f
            particles.add(
                Particle(
                    x = transitionOrigin.x,
                    y = transitionOrigin.y,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed,
                    size = 3f + rng.nextFloat() * 5f,
                    life = 0.45f + rng.nextFloat() * 0.25f,
                    maxLife = 0.7f,
                    color = if (i % 2 == 0) palette.accentPrimary else palette.accentSecondary,
                    kind = ParticleKind.RIFT
                )
            )
        }
    }

    private fun updateSwitchesAndDoors(lvl: LevelDefinition, dt: Float, interactPressed: Boolean) {
        // First decrement timed switches
        lvl.switches.forEach { sw ->
            val st = switchStates[sw.id] ?: RuntimeSwitchState()
            if (sw.type == SwitchType.TIMED_SWITCH && st.timerRemaining > 0f) {
                val nextTimer = (st.timerRemaining - dt).coerceAtLeast(0f)
                switchStates[sw.id] = st.copy(
                    timerRemaining = nextTimer,
                    isActivated = nextTimer > 0f
                )
            }
        }

        // Track pressure plates & dual plates
        lvl.switches.forEach { sw ->
            val st = switchStates[sw.id] ?: RuntimeSwitchState()
            val playerForDim = if (sw.dimension == Dimension.REAL) realPlayer else shadowPlayer
            val near = isCharacterOverlapping(playerForDim, sw.x - 28f, sw.y - 34f, sw.width + 56f, sw.height + 44f)
            val standingOn = isCharacterOverlapping(playerForDim, sw.x - 4f, sw.y - 14f, sw.width + 8f, sw.height + 22f)

            when (sw.type) {
                SwitchType.PRESSURE_PLATE -> {
                    if (standingOn && !st.isPressed) {
                        soundEngine.play(SoundEffect.SWITCH_ACTIVATE)
                        onHapticTick(false)
                        switchesUsedCount++
                        spawnSwitchSparks(sw, lvl)
                        notifySealProgress(sw, lvl)
                    }
                    switchStates[sw.id] = st.copy(isPressed = standingOn, isActivated = standingOn)
                }

                SwitchType.DUAL_PLATE -> {
                    val pairSw = lvl.switches.firstOrNull { it.id == sw.dualPairId }
                    val pairStanding = if (pairSw != null) {
                        val otherPlayer = if (pairSw.dimension == Dimension.REAL) realPlayer else shadowPlayer
                        isCharacterOverlapping(otherPlayer, pairSw.x - 4f, pairSw.y - 14f, pairSw.width + 8f, pairSw.height + 22f)
                    } else standingOn

                    val activeNow = st.isActivated || (standingOn && pairStanding)
                    if (standingOn && !st.isPressed && !activeNow) {
                        soundEngine.play(SoundEffect.SEAL_LOCK)
                        onHapticTick(false)
                        spawnSwitchSparks(sw, lvl)
                        val otherName = if (sw.dimension == Dimension.REAL) "SHADOW" else "REAL"
                        showBarrierBanner("1 / 2 SEAL HELD • SWITCH TO $otherName", Color(sw.tintColorHex), 2.4f)
                    }
                    if (activeNow && !st.isActivated) {
                        soundEngine.play(SoundEffect.DOOR_OPEN)
                        onHapticTick(true)
                        switchesUsedCount++
                        spawnSwitchSparks(sw, lvl)
                        // Both plates locked permanently — release anchored twin so both can advance!
                        realAnchored = false
                        shadowAnchored = false
                        twinLinkMode = true
                    }
                    switchStates[sw.id] = st.copy(isPressed = standingOn, isActivated = activeNow)
                }

                SwitchType.LEVER -> {
                    if (interactPressed && near && sw.dimension == activeDimension) {
                        val nextActive = !st.isActivated
                        switchStates[sw.id] = st.copy(isActivated = nextActive, isPressed = true)
                        soundEngine.play(SoundEffect.SWITCH_ACTIVATE)
                        onHapticTick(false)
                        switchesUsedCount++
                        spawnSwitchSparks(sw, lvl)
                        if (nextActive) notifySealProgress(sw, lvl)
                    } else if (st.isPressed) {
                        switchStates[sw.id] = st.copy(isPressed = false)
                    }
                }

                SwitchType.TIMED_SWITCH -> {
                    if (interactPressed && near && sw.dimension == activeDimension) {
                        val dur = if (sw.timedDurationSec > 0f) sw.timedDurationSec else 6f
                        switchStates[sw.id] = st.copy(isActivated = true, timerRemaining = dur, isPressed = true)
                        soundEngine.play(SoundEffect.SWITCH_ACTIVATE)
                        onHapticTick(false)
                        switchesUsedCount++
                        spawnSwitchSparks(sw, lvl)
                        notifySealProgress(sw, lvl)
                    } else if (st.isPressed) {
                        switchStates[sw.id] = st.copy(isPressed = false)
                    }
                }
            }
        }

        // Update linked doors / bridges / barriers
        lvl.doors.forEach { door ->
            val current = doorStates[door.id] ?: RuntimeDoorState(if (door.startsOpen) 1f else 0f, door.startsOpen)
            val triggered = if (door.requiredSwitchIds.isNotEmpty()) {
                door.requiredSwitchIds.all { swId -> switchStates[swId]?.isActivated == true }
            } else {
                val drivers = lvl.switches.filter { door.id in it.targetIds }
                if (drivers.isEmpty()) false else drivers.any { switchStates[it.id]?.isActivated == true }
            }
            val shouldBeOpen = if (door.startsOpen) !triggered else triggered
            if (shouldBeOpen && !current.isOpen) {
                soundEngine.play(SoundEffect.DOOR_OPEN)
                shakeIntensity = 9.5f
                onHapticTick(true)
                spawnDoorOpenBurst(door, lvl)
                showBarrierBanner(
                    if (door.kind == DoorKind.BRIDGE) "BRIDGE FORGED • CROSS NOW"
                    else "BARRIER OPENED • GO FORWARD!",
                    Color(0xFF3EE0A5),
                    2.6f
                )
            }
            val targetProgress = if (shouldBeOpen) 1f else 0f
            val nextProgress = if (current.openProgress < targetProgress) {
                min(targetProgress, current.openProgress + dt * 3.4f)
            } else {
                max(targetProgress, current.openProgress - dt * 3.4f)
            }
            doorStates[door.id] = RuntimeDoorState(openProgress = nextProgress, isOpen = shouldBeOpen)
        }
    }

    private fun notifySealProgress(sw: SwitchDef, lvl: LevelDefinition) {
        for (door in lvl.doors) {
            if (door.requiredSwitchIds.size >= 2 && sw.id in door.requiredSwitchIds) {
                val lit = door.requiredSwitchIds.count { switchStates[it]?.isActivated == true }
                val total = door.requiredSwitchIds.size
                if (lit in 1 until total) {
                    val missingDim = door.requiredSwitchIds
                        .firstOrNull { switchStates[it]?.isActivated != true }
                        ?.let { id -> lvl.switches.firstOrNull { it.id == id }?.dimension }
                    val hint = if (missingDim != null) " • SWITCH TO ${missingDim.name}" else ""
                    soundEngine.play(SoundEffect.SEAL_LOCK)
                    showBarrierBanner("$lit / $total SEALS LIT$hint", Color(sw.tintColorHex), 2.5f)
                }
            }
        }
    }

    private fun spawnDoorOpenBurst(door: DoorDef, lvl: LevelDefinition) {
        val tint = Color(door.tintColorHex).takeIf { door.tintColorHex != 0L } ?: ThemePalettes.paletteFor(lvl.theme, activeDimension).accentPrimary
        val cx = door.x + door.width * 0.5f
        repeat(28) { i ->
            val fy = door.y + (i / 28f) * door.height
            val angle = rng.nextFloat() * 2f * PI.toFloat()
            val spd = 70f + rng.nextFloat() * 190f
            particles.add(
                Particle(
                    x = cx,
                    y = fy,
                    vx = cos(angle) * spd,
                    vy = sin(angle) * spd - 30f,
                    size = 3.5f + rng.nextFloat() * 4.5f,
                    life = 0.65f + rng.nextFloat() * 0.25f,
                    maxLife = 0.9f,
                    color = if (i % 3 == 0) Color(0xFF3EE0A5) else tint,
                    kind = ParticleKind.RIFT
                )
            )
        }
    }

    private fun stepCharacter(
        character: CharacterState,
        lvl: LevelDefinition,
        dt: Float,
        input: InputState,
        jumpReleased: Boolean,
        isActiveDim: Boolean
    ): CharacterState {
        var x = character.x
        var y = character.y
        var vx = character.vx
        var vy = character.vy
        var facing = character.facing
        var onGround = character.onGround
        val wasOnGround = character.onGround
        var touchingWallDir = 0
        var coyote = if (onGround) PhysicsConstants.COYOTE_TIME else (character.coyoteTimer - dt).coerceAtLeast(0f)
        var buffer = if (input.jumpJustPressed) PhysicsConstants.JUMP_BUFFER_TIME else (character.jumpBufferTimer - dt).coerceAtLeast(0f)

        // Check gravity zone multiplier
        val gravZone = lvl.gravityZones.firstOrNull { gz ->
            gz.dimension == character.dimension &&
                isCharacterOverlapping(character, gz.x, gz.y, gz.width, gz.height)
        }
        val gravScale = gravZone?.gravityScale ?: 1f

        // Horizontal movement with acceleration/deceleration
        val moveDir = (if (input.right) 1f else 0f) - (if (input.left) 1f else 0f)
        if (moveDir != 0f) {
            facing = moveDir.toInt()
            val accel = if (onGround) PhysicsConstants.MOVE_ACCEL_GROUND else PhysicsConstants.MOVE_ACCEL_AIR
            vx += moveDir * accel * dt
            vx = vx.coerceIn(-PhysicsConstants.MAX_RUN_SPEED, PhysicsConstants.MAX_RUN_SPEED)
        } else {
            val decel = if (onGround) PhysicsConstants.MOVE_DECEL_GROUND else PhysicsConstants.MOVE_DECEL_AIR
            if (abs(vx) <= decel * dt) vx = 0f else vx -= sign(vx) * decel * dt
        }

        // Apply moving platform carry if standing on one
        val carriedDx = findMovingPlatformCarryDx(character, lvl, dt)
        x += carriedDx

        // Jump execution with coyote time + jump buffer
        if (buffer > 0f && coyote > 0f) {
            vy = if (gravScale >= 0f) -PhysicsConstants.JUMP_SPEED else PhysicsConstants.JUMP_SPEED * 0.7f
            onGround = false
            coyote = 0f
            buffer = 0f
            if (isActiveDim) {
                soundEngine.play(if (character.dimension == Dimension.REAL) SoundEffect.JUMP_REAL else SoundEffect.JUMP_SHADOW)
                onHapticTick(false)
            }
        }

        // Variable jump height cut
        if (jumpReleased && gravScale >= 0f && vy < -120f) {
            vy *= PhysicsConstants.JUMP_CUT_MULTIPLIER
        }

        // Gravity integration
        val gravity = PhysicsConstants.GRAVITY * gravScale
        vy += gravity * dt
        if (gravScale >= 0f) {
            vy = vy.coerceAtMost(PhysicsConstants.MAX_FALL_SPEED)
        } else {
            vy = vy.coerceIn(-PhysicsConstants.MAX_FALL_SPEED * 0.55f, PhysicsConstants.MAX_FALL_SPEED)
        }

        // Build solid colliders for this dimension
        val solids = buildSolidRects(lvl, character.dimension)

        // Move X & resolve collisions
        x += vx * dt
        if (x < 0f) {
            x = 0f
            vx = 0f
            touchingWallDir = -1
        } else if (x + character.width > lvl.worldWidth) {
            x = lvl.worldWidth - character.width
            vx = 0f
            touchingWallDir = 1
        }

        for (rect in solids) {
            if (rect.isOneWay) continue
            if (rectsOverlap(x, y, character.width, character.height, rect.x, rect.y, rect.w, rect.h)) {
                if (vx > 0f) {
                    x = rect.x - character.width
                    touchingWallDir = 1
                } else if (vx < 0f) {
                    x = rect.x + rect.w
                    touchingWallDir = -1
                }
                vx = 0f
            }
        }

        // Subtle wall slide slowdown
        if (!onGround && touchingWallDir != 0 && vy > PhysicsConstants.WALL_SLIDE_MAX_SPEED) {
            vy = PhysicsConstants.WALL_SLIDE_MAX_SPEED
        }

        // Move Y & resolve collisions
        val prevBottom = y + character.height
        y += vy * dt
        onGround = false

        for (rect in solids) {
            if (rectsOverlap(x, y, character.width, character.height, rect.x, rect.y, rect.w, rect.h)) {
                if (rect.isOneWay) {
                    if (vy >= 0f && prevBottom <= rect.y + 10f) {
                        y = rect.y - character.height
                        vy = 0f
                        onGround = true
                    }
                } else {
                    if (vy >= 0f) {
                        y = rect.y - character.height
                        vy = 0f
                        onGround = true
                    } else if (vy < 0f) {
                        y = rect.y + rect.h
                        vy = 0f
                    }
                }
            }
        }

        // Landing feel & squash-and-stretch
        var squashX = character.squashX + (1f - character.squashX) * (dt * 12f).coerceAtMost(1f)
        var squashY = character.squashY + (1f - character.squashY) * (dt * 12f).coerceAtMost(1f)
        if (onGround && !wasOnGround) {
            squashX = 1.24f
            squashY = 0.78f
            if (isActiveDim) {
                soundEngine.play(SoundEffect.LAND)
                spawnDustBurst(x + character.width / 2f, y + character.height, character.dimension, lvl, 7)
            }
        } else if (!onGround && wasOnGround && vy < -200f) {
            squashX = 0.82f
            squashY = 1.22f
        }

        // Detect nearby interactive switch (generous thumb-friendly range)
        val nearSw = lvl.switches.firstOrNull { sw ->
            sw.dimension == character.dimension &&
                (sw.type == SwitchType.LEVER || sw.type == SwitchType.TIMED_SWITCH) &&
                rectsOverlap(x - 28f, y - 24f, character.width + 56f, character.height + 44f, sw.x, sw.y, sw.width, sw.height)
        }

        // Determine animation state
        val animState = when {
            transitionProgress < 0.35f -> PlayerAnimState.SHIFT
            onGround && !wasOnGround -> PlayerAnimState.LAND
            !onGround && vy < -20f -> PlayerAnimState.JUMP
            !onGround && vy >= -20f -> PlayerAnimState.FALL
            abs(vx) > 210f -> PlayerAnimState.RUN
            abs(vx) > 18f -> PlayerAnimState.WALK
            else -> PlayerAnimState.IDLE
        }

        return character.copy(
            x = x,
            y = y,
            vx = vx,
            vy = vy,
            facing = facing,
            onGround = onGround,
            touchingWallDir = touchingWallDir,
            coyoteTimer = coyote,
            jumpBufferTimer = buffer,
            squashX = squashX,
            squashY = squashY,
            animState = animState,
            animTime = character.animTime + dt,
            inGravityZoneScale = gravScale,
            nearSwitchId = nearSw?.id
        )
    }

    private data class SolidRect(val x: Float, val y: Float, val w: Float, val h: Float, val isOneWay: Boolean)

    fun platformCurrentPos(p: PlatformDef, t: Float = worldTime): Vec2 {
        if (!p.isMoving) return Vec2(p.x, p.y)
        val wave = sin(t * p.moveSpeed + p.movePhase) * 0.5f + 0.5f
        return Vec2(p.x + p.moveDx * wave, p.y + p.moveDy * wave)
    }

    fun hazardCurrentPos(h: HazardDef, t: Float = worldTime): Vec2 {
        if (h.patrolSpeed == 0f) return Vec2(h.x, h.y)
        val wave = sin(t * h.patrolSpeed + h.patrolPhase) * 0.5f + 0.5f
        return Vec2(h.x + h.patrolDx * wave, h.y + h.patrolDy * wave)
    }

    private fun findMovingPlatformCarryDx(c: CharacterState, lvl: LevelDefinition, dt: Float): Float {
        if (!c.onGround) return 0f
        for (p in lvl.platforms) {
            if (!p.isMoving) continue
            if (p.dimension != null && p.dimension != c.dimension) continue
            val posNow = platformCurrentPos(p, worldTime)
            val posPrev = platformCurrentPos(p, worldTime - dt)
            val standingOnTop = abs((c.y + c.height) - posNow.y) < 10f &&
                c.x + c.width > posNow.x && c.x < posNow.x + p.width
            if (standingOnTop) {
                return posNow.x - posPrev.x
            }
        }
        return 0f
    }

    private fun buildSolidRects(lvl: LevelDefinition, dim: Dimension): List<SolidRect> {
        val rects = ArrayList<SolidRect>(lvl.platforms.size + lvl.doors.size)
        for (p in lvl.platforms) {
            if (p.dimension != null && p.dimension != dim) continue
            val pos = platformCurrentPos(p)
            rects.add(SolidRect(pos.x, pos.y, p.width, p.height, p.isOneWay))
        }
        for (d in lvl.doors) {
            if (d.dimension != null && d.dimension != dim) continue
            val st = doorStates[d.id] ?: RuntimeDoorState()
            when (d.kind) {
                DoorKind.GATE, DoorKind.OBSTACLE -> {
                    if (st.openProgress < 0.72f) {
                        rects.add(SolidRect(d.x, d.y, d.width, d.height, false))
                    }
                }
                DoorKind.BRIDGE -> {
                    if (st.openProgress > 0.35f) {
                        rects.add(SolidRect(d.x, d.y, d.width, d.height, false))
                    }
                }
            }
        }
        return rects
    }

    private fun hasSolidSupportBelow(lvl: LevelDefinition, c: CharacterState): Boolean {
        val solids = buildSolidRects(lvl, c.dimension)
        val footY = c.y + c.height
        return solids.any { r ->
            c.x + c.width > r.x + 2f &&
                c.x < r.x + r.w - 2f &&
                r.y >= footY - 10f &&
                r.y <= footY + 90f
        }
    }

    private fun checkCollectibles(lvl: LevelDefinition, player: CharacterState) {
        for (col in lvl.collectibles) {
            if (col.id in collectedIds) continue
            if (col.dimension != null && col.dimension != player.dimension) continue
            if (isCharacterOverlapping(player, col.x - 16f, col.y - 16f, 32f, 32f)) {
                collectedIds.add(col.id)
                soundEngine.play(SoundEffect.COLLECT_SHARD)
                onHapticTick(false)
                val pal = ThemePalettes.paletteFor(lvl.theme, player.dimension)
                repeat(16) {
                    val angle = rng.nextFloat() * 2f * PI.toFloat()
                    val spd = 50f + rng.nextFloat() * 140f
                    particles.add(
                        Particle(
                            x = col.x,
                            y = col.y,
                            vx = cos(angle) * spd,
                            vy = sin(angle) * spd,
                            size = 3f + rng.nextFloat() * 4f,
                            life = 0.55f,
                            maxLife = 0.55f,
                            color = pal.accentPrimary,
                            kind = ParticleKind.SHARD
                        )
                    )
                }
            }
        }
    }

    private fun checkHazardCollision(lvl: LevelDefinition, player: CharacterState): Boolean {
        val inset = 6f
        for (h in lvl.hazards) {
            if (h.dimension != null && h.dimension != player.dimension) continue
            val pos = hazardCurrentPos(h)
            if (rectsOverlap(
                    player.x + inset, player.y + inset,
                    player.width - inset * 2f, player.height - inset * 2f,
                    pos.x + 3f, pos.y + 3f, h.width - 6f, h.height - 6f
                )
            ) {
                return true
            }
        }
        return false
    }

    private fun areExitRequirementsMet(lvl: LevelDefinition): Boolean {
        val reqs = (lvl.exitReal.requiredSwitchIds + lvl.exitShadow.requiredSwitchIds).distinct()
        if (reqs.isEmpty()) return true
        return reqs.all { switchStates[it]?.isActivated == true }
    }

    private fun overlapsExit(player: CharacterState, exit: com.example.core.ExitPortalDef): Boolean {
        return isCharacterOverlapping(player, exit.x - 10f, exit.y - 6f, exit.width + 20f, exit.height + 10f)
    }

    private fun triggerDeath(lvl: LevelDefinition) {
        if (phase != PlayPhase.PLAYING) return
        deaths++
        phase = PlayPhase.DEAD_RESPAWNING
        deathTimer = 0.62f
        shakeIntensity = 14f
        soundEngine.play(SoundEffect.DEATH)
        onHapticTick(true)
        realPlayer = realPlayer.copy(animState = PlayerAnimState.DEAD)
        shadowPlayer = shadowPlayer.copy(animState = PlayerAnimState.DEAD)
        val focus = if (activeDimension == Dimension.REAL) realPlayer else shadowPlayer
        val pal = ThemePalettes.paletteFor(lvl.theme, activeDimension)
        repeat(28) {
            val angle = rng.nextFloat() * 2f * PI.toFloat()
            val spd = 80f + rng.nextFloat() * 260f
            particles.add(
                Particle(
                    x = focus.x + focus.width / 2f,
                    y = focus.y + focus.height / 2f,
                    vx = cos(angle) * spd,
                    vy = sin(angle) * spd - 60f,
                    size = 3.5f + rng.nextFloat() * 5.5f,
                    life = 0.55f + rng.nextFloat() * 0.25f,
                    maxLife = 0.8f,
                    color = if (it % 3 == 0) pal.hazardColor else pal.characterGlow,
                    kind = ParticleKind.DEATH
                )
            )
        }
    }

    private fun respawnAtStart(lvl: LevelDefinition) {
        activeDimension = Dimension.REAL
        soundEngine.setActiveDimension(Dimension.REAL)
        realPlayer = CharacterState(Dimension.REAL, lvl.spawnReal.x, lvl.spawnReal.y)
        shadowPlayer = CharacterState(Dimension.SHADOW, lvl.spawnShadow.x, lvl.spawnShadow.y)
        lvl.switches.forEach { sw ->
            if (sw.type == SwitchType.TIMED_SWITCH || sw.type == SwitchType.PRESSURE_PLATE || sw.type == SwitchType.DUAL_PLATE) {
                switchStates[sw.id] = RuntimeSwitchState()
            }
        }
        phase = PlayPhase.PLAYING
        realAnchored = false
        shadowAnchored = false
        twinLinkMode = true
        barrierBannerText = null
        barrierBannerTimer = 0f
        transitionProgress = 0f
        transitionOrigin = Vec2(realPlayer.x + 14f, realPlayer.y + 23f)
    }

    private fun spawnDustBurst(x: Float, y: Float, dim: Dimension, lvl: LevelDefinition, count: Int) {
        val pal = ThemePalettes.paletteFor(lvl.theme, dim)
        repeat(count) {
            particles.add(
                Particle(
                    x = x + (rng.nextFloat() - 0.5f) * 20f,
                    y = y - 2f,
                    vx = (rng.nextFloat() - 0.5f) * 90f,
                    vy = -18f - rng.nextFloat() * 48f,
                    size = 3f + rng.nextFloat() * 4f,
                    life = 0.35f + rng.nextFloat() * 0.2f,
                    maxLife = 0.55f,
                    color = pal.ambientParticle.copy(alpha = 0.7f),
                    kind = ParticleKind.LANDING
                )
            )
        }
    }

    private fun spawnSwitchSparks(sw: SwitchDef, lvl: LevelDefinition) {
        val pal = ThemePalettes.paletteFor(lvl.theme, sw.dimension)
        repeat(14) {
            val angle = rng.nextFloat() * 2f * PI.toFloat()
            val spd = 45f + rng.nextFloat() * 145f
            particles.add(
                Particle(
                    x = sw.x + sw.width / 2f,
                    y = sw.y + sw.height / 2f,
                    vx = cos(angle) * spd,
                    vy = sin(angle) * spd - 30f,
                    size = 2.5f + rng.nextFloat() * 3.5f,
                    life = 0.42f,
                    maxLife = 0.42f,
                    color = Color(sw.tintColorHex).takeIf { sw.tintColorHex != 0L } ?: pal.accentPrimary,
                    kind = ParticleKind.SPARK
                )
            )
        }
    }

    private fun spawnVictoryBurst(x: Float, y: Float, lvl: LevelDefinition) {
        val realPal = ThemePalettes.paletteFor(lvl.theme, Dimension.REAL)
        val shadowPal = ThemePalettes.paletteFor(lvl.theme, Dimension.SHADOW)
        repeat(42) {
            val angle = rng.nextFloat() * 2f * PI.toFloat()
            val spd = 70f + rng.nextFloat() * 280f
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(angle) * spd,
                    vy = sin(angle) * spd - 90f,
                    size = 4f + rng.nextFloat() * 5f,
                    life = 0.9f + rng.nextFloat() * 0.4f,
                    maxLife = 1.3f,
                    color = if (it % 2 == 0) realPal.accentPrimary else shadowPal.accentPrimary,
                    kind = ParticleKind.VICTORY
                )
            )
        }
    }

    private fun spawnAmbientParticles(lvl: LevelDefinition, dt: Float) {
        ambientTimer -= dt
        if (ambientTimer > 0f || particles.size > 110) return
        ambientTimer = 0.14f
        val pal = ThemePalettes.paletteFor(lvl.theme, activeDimension)
        particles.add(
            Particle(
                x = cameraX + (rng.nextFloat() - 0.5f) * 1200f,
                y = cameraY + (rng.nextFloat() - 0.5f) * 700f,
                vx = (rng.nextFloat() - 0.5f) * 24f,
                vy = if (activeDimension == Dimension.SHADOW) -18f - rng.nextFloat() * 20f else 8f + rng.nextFloat() * 14f,
                size = 1.8f + rng.nextFloat() * 2.8f,
                life = 2.6f + rng.nextFloat() * 1.4f,
                maxLife = 4.0f,
                color = pal.ambientParticle.copy(alpha = 0.45f),
                kind = ParticleKind.AMBIENT
            )
        )
    }

    private fun updateParticles(dt: Float) {
        var i = particles.size - 1
        while (i >= 0) {
            val p = particles[i]
            val nextLife = p.life - dt
            if (nextLife <= 0f) {
                particles.removeAt(i)
            } else {
                val vy = when (p.kind) {
                    ParticleKind.AMBIENT, ParticleKind.RIFT -> p.vy
                    ParticleKind.DEATH, ParticleKind.VICTORY -> p.vy + 320f * dt
                    else -> p.vy + 140f * dt
                }
                particles[i] = p.copy(
                    x = p.x + p.vx * dt,
                    y = p.y + p.vy * dt,
                    vy = vy,
                    life = nextLife
                )
            }
            i--
        }
    }

    private fun isCharacterOverlapping(c: CharacterState, rx: Float, ry: Float, rw: Float, rh: Float): Boolean =
        rectsOverlap(c.x, c.y, c.width, c.height, rx, ry, rw, rh)

    private fun rectsOverlap(
        ax: Float, ay: Float, aw: Float, ah: Float,
        bx: Float, by: Float, bw: Float, bh: Float
    ): Boolean = ax < bx + bw && ax + aw > bx && ay < by + bh && ay + ah > by

    private fun buildSnapshot(lvl: LevelDefinition): GameSnapshot {
        val focus = if (activeDimension == Dimension.REAL) realPlayer else shadowPlayer
        val activeHint = lvl.hints.firstOrNull { hint ->
            (hint.dimension == null || hint.dimension == activeDimension) &&
                abs((focus.x + focus.width / 2f) - hint.x) < 190f &&
                abs((focus.y + focus.height / 2f) - hint.y) < 160f
        }?.text

        val prompt = focus.nearSwitchId?.let { swId ->
            val sw = lvl.switches.firstOrNull { it.id == swId }
            when (sw?.type) {
                SwitchType.LEVER -> "TAP E / INTERACT"
                SwitchType.TIMED_SWITCH -> "TRIGGER TIMED SWITCH"
                else -> null
            }
        }

        return GameSnapshot(
            level = lvl,
            mode = mode,
            activeDimension = activeDimension,
            realPlayer = realPlayer,
            shadowPlayer = shadowPlayer,
            switches = switchStates.toMap(),
            doors = doorStates.toMap(),
            collectedIds = collectedIds.toSet(),
            particles = particles.toList(),
            elapsedTimeSec = elapsedTimeSec,
            deaths = deaths,
            switchesUsedCount = switchesUsedCount,
            dimensionSwitchCount = dimensionSwitchCount,
            transitionProgress = transitionProgress,
            transitionFrom = transitionFrom,
            transitionOrigin = transitionOrigin,
            cameraX = cameraX,
            cameraY = cameraY,
            shakeIntensity = shakeIntensity,
            worldTime = worldTime,
            phase = phase,
            deathTimer = deathTimer,
            activeHintText = activeHint,
            echoVisionEnabled = echoVisionEnabled,
            exitUnlocked = areExitRequirementsMet(lvl),
            interactionPrompt = prompt,
            realAnchored = realAnchored,
            shadowAnchored = shadowAnchored,
            twinLinkMode = twinLinkMode,
            barrierBannerText = barrierBannerText,
            barrierBannerAccent = barrierBannerAccent
        )
    }
}
