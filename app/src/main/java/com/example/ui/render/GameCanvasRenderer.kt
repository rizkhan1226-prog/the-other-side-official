package com.example.ui.render

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.core.CharacterState
import com.example.core.CollectibleDef
import com.example.core.Dimension
import com.example.core.DimensionPalette
import com.example.core.DoorDef
import com.example.core.DoorKind
import com.example.core.ExitPortalDef
import com.example.core.GameSnapshot
import com.example.core.GravityZoneDef
import com.example.core.HazardDef
import com.example.core.HazardType
import com.example.core.Particle
import com.example.core.ParticleKind
import com.example.core.PlatformDef
import com.example.core.PlayerAnimState
import com.example.core.RuntimeDoorState
import com.example.core.RuntimeSwitchState
import com.example.core.SkinDefinition
import com.example.core.SwitchDef
import com.example.core.SwitchType
import com.example.core.ThemePalettes
import com.example.core.WorldTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

object GameCanvasRenderer {

    private val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
    private val tetherDashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)

    fun drawWorld(
        scope: DrawScope,
        snapshot: GameSnapshot,
        skin: SkinDefinition,
        worldScale: Float,
        art: GameArtAssets
    ) {
        val lvl = snapshot.level
        val activeDim = snapshot.activeDimension
        val otherDim = activeDim.opposite()
        val activePal = ThemePalettes.paletteFor(lvl.theme, activeDim)
        val otherPal = ThemePalettes.paletteFor(lvl.theme, otherDim)
        val t = snapshot.worldTime

        val screenW = scope.size.width
        val screenH = scope.size.height

        // Subtle screen shake offset
        val shakeX = if (snapshot.shakeIntensity > 0.1f) sin(t * 73f) * snapshot.shakeIntensity else 0f
        val shakeY = if (snapshot.shakeIntensity > 0.1f) cos(t * 61f) * snapshot.shakeIntensity else 0f

        // 1. Atmospheric gradient wash + volumetric rays + subtle drifting depth dust
        scope.drawAtmosphericTintAndRays(activePal, t, snapshot.cameraX)
        scope.drawParallaxArchitecture(lvl.theme, activePal, snapshot.cameraX, t)

        // Transform into camera world space
        val camOffsetX = screenW * 0.5f - snapshot.cameraX * worldScale + shakeX
        val camOffsetY = screenH * 0.52f - snapshot.cameraY * worldScale + shakeY

        scope.withTransform({
            translate(camOffsetX, camOffsetY)
            scale(worldScale, worldScale, Offset.Zero)
        }) {
            // 2. Gravity zones (floating lift columns)
            for (gz in lvl.gravityZones) {
                if (gz.dimension == activeDim || snapshot.echoVisionEnabled) {
                    drawGravityZone(gz, gz.dimension == activeDim, activePal, otherPal, t)
                }
            }

            // 3. Puzzle energy tether lines connecting ALL switches to their barriers/bridges
            for (sw in lvl.switches) {
                val st = snapshot.switches[sw.id] ?: RuntimeSwitchState()
                val inActiveOrEcho = sw.dimension == activeDim || snapshot.echoVisionEnabled || st.isActivated
                for (targetId in sw.targetIds) {
                    val door = lvl.doors.firstOrNull { it.id == targetId } ?: continue
                    drawTetherLine(sw, door, st, t, inActiveOrEcho, isOtherDim = sw.dimension != activeDim)
                }
            }

            // 4. Echo-vision ghost layer of the OTHER dimension (behind active solid geometry)
            if (snapshot.echoVisionEnabled) {
                for (p in lvl.platforms) {
                    if (p.dimension == otherDim) {
                        drawPlatform(p, otherDim, otherPal, art, t, isGhost = true, isDual = false)
                    }
                }
                for (d in lvl.doors) {
                    if (d.dimension == otherDim) {
                        drawDoor(d, snapshot.doors[d.id] ?: RuntimeDoorState(), snapshot, otherPal, art, t, isGhost = true)
                    }
                }
                for (sw in lvl.switches) {
                    if (sw.dimension == otherDim) {
                        val isNear = (sw.dimension == Dimension.REAL && snapshot.realPlayer.nearSwitchId == sw.id) ||
                            (sw.dimension == Dimension.SHADOW && snapshot.shadowPlayer.nearSwitchId == sw.id)
                        drawSwitch(sw, snapshot.switches[sw.id] ?: RuntimeSwitchState(), otherPal, t, isGhost = true, isNear = isNear)
                    }
                }
                for (h in lvl.hazards) {
                    if (h.dimension == otherDim) {
                        drawHazard(h, otherPal, art, t, isGhost = true)
                    }
                }
            }

            // 5. Active solid platforms (dual + active dimension) rendered with Nano Banana terrain slabs
            for (p in lvl.platforms) {
                if (p.dimension == null || p.dimension == activeDim) {
                    drawPlatform(p, activeDim, activePal, art, t, isGhost = false, isDual = p.dimension == null)
                }
            }

            // 6. Active doors / monolith gates / bridges
            for (d in lvl.doors) {
                if (d.dimension == null || d.dimension == activeDim) {
                    drawDoor(d, snapshot.doors[d.id] ?: RuntimeDoorState(), snapshot, activePal, art, t, isGhost = false)
                }
            }

            // 7. Exit Portals (ornate painted dual-realm stone archway)
            drawExitPortal(lvl.exitReal, activePal, otherPal, art, snapshot.exitUnlocked, t, isReal = true, isActive = activeDim == Dimension.REAL)
            if (abs(lvl.exitShadow.x - lvl.exitReal.x) > 4f || abs(lvl.exitShadow.y - lvl.exitReal.y) > 4f) {
                drawExitPortal(lvl.exitShadow, activePal, otherPal, art, snapshot.exitUnlocked, t, isReal = false, isActive = activeDim == Dimension.SHADOW)
            }

            // 8. Active switches / levers / pressure plates
            for (sw in lvl.switches) {
                if (sw.dimension == activeDim) {
                    val isNear = (sw.dimension == Dimension.REAL && snapshot.realPlayer.nearSwitchId == sw.id) ||
                        (sw.dimension == Dimension.SHADOW && snapshot.shadowPlayer.nearSwitchId == sw.id)
                    drawSwitch(sw, snapshot.switches[sw.id] ?: RuntimeSwitchState(), activePal, t, isGhost = false, isNear = isNear)
                }
            }

            // 9. Collectibles (Nano Banana faceted dimensional relic shards)
            for (col in lvl.collectibles) {
                if (col.id in snapshot.collectedIds) continue
                val inActive = col.dimension == null || col.dimension == activeDim
                if (inActive || snapshot.echoVisionEnabled) {
                    drawCollectible(col, if (inActive) activePal else otherPal, art, t, isGhost = !inActive)
                }
            }

            // 10. Active hazards (painted spikes, void orbs, shadow sentinel wraiths)
            for (h in lvl.hazards) {
                if (h.dimension == null || h.dimension == activeDim) {
                    drawHazard(h, activePal, art, t, isGhost = false)
                }
            }

            // 11. Other dimension's character twin (ALWAYS visible if anchored!)
            val otherPlayer = if (activeDim == Dimension.REAL) snapshot.shadowPlayer else snapshot.realPlayer
            val otherAnchored = if (activeDim == Dimension.REAL) snapshot.shadowAnchored else snapshot.realAnchored
            val activePlayer = if (activeDim == Dimension.REAL) snapshot.realPlayer else snapshot.shadowPlayer
            val activeAnchored = if (activeDim == Dimension.REAL) snapshot.realAnchored else snapshot.shadowAnchored
            if (snapshot.echoVisionEnabled || otherAnchored) {
                drawCharacter(otherPlayer, otherPal, skin, art, t, isGhost = !otherAnchored, isAnchored = otherAnchored)
            }

            // 12. ACTIVE character rendered with Nano Banana painted sprite + dynamic ribbons & motion
            drawCharacter(activePlayer, activePal, skin, art, t, isGhost = false, isAnchored = activeAnchored)

            // 13. Particles
            for (pt in snapshot.particles) {
                drawParticle(pt)
            }

            // 14. Dimensional Rift radial transition distortion wave
            if (snapshot.transitionProgress < 1f) {
                val p = snapshot.transitionProgress
                val eased = 1f - (1f - p) * (1f - p) * (1f - p)
                val maxRadius = max(screenW, screenH) / worldScale * 1.15f
                val r = 24f + eased * maxRadius
                val alpha = (1f - p).coerceIn(0f, 1f)

                drawCircle(
                    color = activePal.accentPrimary.copy(alpha = alpha * 0.22f),
                    radius = r,
                    center = Offset(snapshot.transitionOrigin.x, snapshot.transitionOrigin.y)
                )
                drawCircle(
                    color = activePal.accentPrimary.copy(alpha = alpha * 0.92f),
                    radius = r,
                    center = Offset(snapshot.transitionOrigin.x, snapshot.transitionOrigin.y),
                    style = Stroke(width = (10f * alpha + 2f))
                )
                drawCircle(
                    color = otherPal.accentPrimary.copy(alpha = alpha * 0.7f),
                    radius = (r - 18f).coerceAtLeast(4f),
                    center = Offset(snapshot.transitionOrigin.x, snapshot.transitionOrigin.y),
                    style = Stroke(width = 3f)
                )
            }
        }

        // Subtle atmospheric vignette framing active world
        scope.drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    activePal.skyTop.copy(alpha = if (activePal.isDark) 0.42f else 0.16f)
                ),
                center = Offset(screenW * 0.5f, screenH * 0.5f),
                radius = max(screenW, screenH) * 0.74f
            )
        )
    }

    private fun DrawScope.drawAtmosphericTintAndRays(pal: DimensionPalette, t: Float, camX: Float) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    pal.skyTop.copy(alpha = if (pal.isDark) 0.56f else 0.30f),
                    pal.skyBottom.copy(alpha = if (pal.isDark) 0.40f else 0.20f)
                )
            )
        )
        val w = size.width
        val h = size.height
        // Diagonal volumetric light shafts
        for (i in 0..3) {
            val drift = ((i * w * 0.32f - camX * 0.06f + sin(t * 0.25f + i) * 30f) % (w * 1.4f) + w * 1.4f) % (w * 1.4f) - w * 0.2f
            val path = Path().apply {
                moveTo(drift, 0f)
                lineTo(drift + 95f, 0f)
                lineTo(drift - 140f, h)
                lineTo(drift - 255f, h)
                close()
            }
            drawPath(path, color = pal.godRayColor)
        }
        // Subtle ambient floating motes in screen space
        for (i in 0..11) {
            val speed = 0.28f + (i % 4) * 0.09f
            val px = ((i * 197f - camX * 0.12f + sin(t * speed + i) * 26f) % w + w) % w
            val py = ((i * 131f - t * (12f + (i % 3) * 6f)) % h + h) % h
            val pulse = 0.3f + 0.5f * (sin(t * 2f + i * 1.3f) * 0.5f + 0.5f)
            drawCircle(pal.ambientParticle.copy(alpha = pulse * 0.28f), 6f, Offset(px, py))
            drawCircle(pal.ambientParticle.copy(alpha = pulse * 0.72f), 2.2f, Offset(px, py))
        }
    }

    private fun DrawScope.drawParallaxArchitecture(
        theme: WorldTheme,
        pal: DimensionPalette,
        camX: Float,
        t: Float
    ) {
        val w = size.width
        val h = size.height
        val layerOffsetFar = -(camX * 0.10f) % 420f
        val layerOffsetMid = -(camX * 0.20f) % 340f

        when (theme) {
            WorldTheme.FORGOTTEN_FOREST -> {
                var x = layerOffsetFar - 420f
                while (x < w + 420f) {
                    drawRect(pal.silhouetteFar.copy(alpha = 0.18f), Offset(x, h * 0.22f), Size(34f, h * 0.78f))
                    x += 260f
                }
            }
            WorldTheme.ABANDONED_LAB -> {
                var x = layerOffsetMid - 340f
                while (x < w + 340f) {
                    drawLine(
                        pal.accentPrimary.copy(alpha = 0.12f),
                        Offset(x, h * 0.1f),
                        Offset(x, h * 0.9f),
                        strokeWidth = 1.5f
                    )
                    x += 290f
                }
            }
            WorldTheme.SHADOW_KINGDOM -> {
                var x = layerOffsetFar - 420f
                while (x < w + 420f) {
                    val spire = Path().apply {
                        moveTo(x, h)
                        lineTo(x + 34f, h * 0.28f)
                        lineTo(x + 68f, h)
                        close()
                    }
                    drawPath(spire, pal.silhouetteFar.copy(alpha = 0.20f))
                    x += 260f
                }
            }
            WorldTheme.CRYSTAL_CAVERNS -> {
                var x = layerOffsetMid - 340f
                while (x < w + 340f) {
                    val crystal = Path().apply {
                        moveTo(x + 26f, h * 0.2f)
                        lineTo(x + 52f, h * 0.44f)
                        lineTo(x + 26f, h * 0.56f)
                        lineTo(x, h * 0.44f)
                        close()
                    }
                    drawPath(crystal, pal.accentPrimary.copy(alpha = 0.08f))
                    x += 270f
                }
            }
            WorldTheme.FLOATING_RUINS -> {
                var x = layerOffsetFar - 420f
                var i = 0
                while (x < w + 420f) {
                    val bob = sin(t * 0.9f + i) * 14f
                    drawRoundRect(
                        pal.silhouetteFar.copy(alpha = 0.20f),
                        Offset(x, h * 0.28f + bob),
                        Size(90f, 28f),
                        CornerRadius(8f, 8f)
                    )
                    x += 290f
                    i++
                }
            }
            WorldTheme.ANCIENT_TEMPLE -> {
                var x = layerOffsetMid - 340f
                while (x < w + 340f) {
                    drawRect(pal.silhouetteMid.copy(alpha = 0.16f), Offset(x, h * 0.24f), Size(24f, h * 0.76f))
                    x += 260f
                }
            }
            WorldTheme.QUANTUM_DIMENSION -> {
                val step = 88f
                var x = layerOffsetMid % step
                while (x < w + step) {
                    drawLine(pal.accentPrimary.copy(alpha = 0.06f), Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                    x += step
                }
            }
        }
    }

    private fun DrawScope.drawPlatform(
        p: PlatformDef,
        dim: Dimension,
        pal: DimensionPalette,
        art: GameArtAssets,
        t: Float,
        isGhost: Boolean,
        isDual: Boolean
    ) {
        val wave = if (p.isMoving) sin(t * p.moveSpeed + p.movePhase) * 0.5f + 0.5f else 0f
        val px = p.x + p.moveDx * wave
        val py = p.y + p.moveDy * wave

        // Draw carved energy guide rail for moving platforms
        if (p.isMoving && !isGhost) {
            drawLine(
                color = pal.movingPlatformAccent.copy(alpha = 0.36f),
                start = Offset(p.x + p.width * 0.5f, p.y + p.height * 0.5f),
                end = Offset(p.x + p.moveDx + p.width * 0.5f, p.y + p.moveDy + p.height * 0.5f),
                strokeWidth = 3f,
                pathEffect = dashEffect
            )
            // Anchor nodes at endpoints
            drawCircle(pal.movingPlatformAccent.copy(alpha = 0.5f), 5f, Offset(p.x + p.width * 0.5f, p.y + p.height * 0.5f))
            drawCircle(pal.movingPlatformAccent.copy(alpha = 0.5f), 5f, Offset(p.x + p.moveDx + p.width * 0.5f, p.y + p.moveDy + p.height * 0.5f))
        }

        val radius = if (p.height < 36f) 6f else 9f
        val shapePath = Path().apply {
            addRoundRect(RoundRect(Rect(px, py, px + p.width, py + p.height), CornerRadius(radius, radius)))
        }

        val tile = when {
            isDual -> art.terrainDual
            dim == Dimension.REAL -> art.terrainReal
            else -> art.terrainShadow
        }

        if (isGhost) {
            clipPath(shapePath) {
                drawTiledTerrain(tile, px, py, p.width, p.height, alpha = 0.24f, colorFilter = ColorFilter.tint(pal.accentPrimary.copy(alpha = 0.65f), BlendMode.SrcAtop))
            }
            drawPath(
                shapePath,
                color = pal.accentPrimary.copy(alpha = 0.58f),
                style = Stroke(width = 2f, pathEffect = dashEffect)
            )
            return
        }

        // Grounded underside drop shadow for depth separation over parallax backdrops
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.38f),
            topLeft = Offset(px + 2f, py + 7f),
            size = Size(p.width, p.height + 2f),
            cornerRadius = CornerRadius(radius, radius)
        )

        // Draw Nano Banana tiled stone/moss/obsidian terrain inside crisp rounded silhouette
        clipPath(shapePath) {
            drawTiledTerrain(tile, px, py, p.width, p.height, alpha = 1f, colorFilter = null)

            // Subtle lower ambient occlusion gradient so platforms have weighty 3D volume
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.36f)),
                    startY = py + p.height * 0.45f,
                    endY = py + p.height
                ),
                topLeft = Offset(px, py),
                size = Size(p.width, p.height)
            )

            // Subtle crisp specular top rim line matching platform type
            val rimColor = when {
                p.isMoving -> pal.movingPlatformAccent
                isDual -> pal.platformTopHighlight.copy(alpha = 0.65f)
                else -> pal.accentPrimary
            }
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        rimColor.copy(alpha = 0.3f),
                        rimColor.copy(alpha = 0.85f),
                        rimColor.copy(alpha = 0.3f)
                    ),
                    startX = px,
                    endX = px + p.width
                ),
                topLeft = Offset(px, py),
                size = Size(p.width, 3.5f)
            )
        }

        // Crisp border frame & metallic/rune corner clasps
        val strokeColor = when {
            p.isMoving -> pal.movingPlatformAccent.copy(alpha = 0.9f)
            isDual -> Color(0xFF10131C).copy(alpha = 0.65f)
            else -> pal.accentPrimary.copy(alpha = 0.72f)
        }
        drawPath(shapePath, color = strokeColor, style = Stroke(width = if (isDual) 1.5f else 2.2f))

        // Glowing underside thruster flares for moving platforms
        if (p.isMoving) {
            val glowAlpha = 0.45f + 0.35f * sin(t * 9f)
            val leftCx = px + min(26f, p.width * 0.25f)
            val rightCx = px + p.width - min(26f, p.width * 0.25f)
            drawCircle(pal.movingPlatformAccent.copy(alpha = glowAlpha), 9f, Offset(leftCx, py + p.height + 1f))
            drawCircle(pal.movingPlatformAccent.copy(alpha = glowAlpha), 9f, Offset(rightCx, py + p.height + 1f))
            drawCircle(Color.White.copy(alpha = glowAlpha), 3.5f, Offset(leftCx, py + p.height + 1f))
            drawCircle(Color.White.copy(alpha = glowAlpha), 3.5f, Offset(rightCx, py + p.height + 1f))
        }
    }

    private fun DrawScope.drawTiledTerrain(
        tile: androidx.compose.ui.graphics.ImageBitmap,
        px: Float,
        py: Float,
        width: Float,
        height: Float,
        alpha: Float,
        colorFilter: ColorFilter?
    ) {
        // Choose natural tile height so moss/frost crust & stone blocks keep ideal proportions
        val tileDrawH = min(max(height, 44f), 118f)
        val aspect = tile.width.toFloat() / tile.height.toFloat().coerceAtLeast(1f)
        val tileDrawW = (tileDrawH * aspect).coerceAtLeast(64f)

        var yCursor = py
        var row = 0
        while (yCursor < py + height) {
            val drawH = min(tileDrawH, py + height - yCursor)
            // For stacked deeper rows, sample the stone masonry region (skipping top moss crust!)
            val srcYOffset = if (row == 0) 0 else (tile.height * 0.24f).roundToInt()
            val srcMaxH = tile.height - srcYOffset
            val srcH = ((drawH / tileDrawH) * srcMaxH).roundToInt().coerceIn(1, srcMaxH)

            var xCursor = px
            while (xCursor < px + width) {
                val drawW = min(tileDrawW, px + width - xCursor)
                val srcW = ((drawW / tileDrawW) * tile.width).roundToInt().coerceIn(1, tile.width)
                drawImage(
                    image = tile,
                    srcOffset = IntOffset(0, srcYOffset),
                    srcSize = IntSize(srcW, srcH),
                    dstOffset = IntOffset(xCursor.roundToInt(), yCursor.roundToInt()),
                    dstSize = IntSize(drawW.roundToInt().coerceAtLeast(1), drawH.roundToInt().coerceAtLeast(1)),
                    alpha = alpha,
                    colorFilter = colorFilter
                )
                xCursor += tileDrawW - 1f
            }
            yCursor += tileDrawH - 1f
            row++
        }
    }

    private fun DrawScope.drawDoor(
        d: DoorDef,
        state: RuntimeDoorState,
        snapshot: GameSnapshot,
        pal: DimensionPalette,
        art: GameArtAssets,
        t: Float,
        isGhost: Boolean
    ) {
        val tint = Color(d.tintColorHex).takeIf { d.tintColorHex != 0L } ?: pal.accentPrimary
        val alphaMult = if (isGhost) 0.4f else 1f

        when (d.kind) {
            DoorKind.BRIDGE -> {
                val p = state.openProgress
                if (p < 0.05f) {
                    drawRoundRect(
                        color = tint.copy(alpha = 0.28f * alphaMult),
                        topLeft = Offset(d.x, d.y),
                        size = Size(d.width, d.height),
                        cornerRadius = CornerRadius(5f, 5f),
                        style = Stroke(width = 2f, pathEffect = dashEffect)
                    )
                } else {
                    val drawnW = d.width * p
                    val bridgePath = Path().apply {
                        addRoundRect(RoundRect(Rect(d.x, d.y, d.x + drawnW, d.y + d.height), CornerRadius(5f, 5f)))
                    }
                    clipPath(bridgePath) {
                        drawTiledTerrain(
                            tile = art.terrainDual,
                            px = d.x,
                            py = d.y,
                            width = drawnW,
                            height = d.height,
                            alpha = 0.94f * alphaMult,
                            colorFilter = ColorFilter.tint(tint.copy(alpha = 0.4f), BlendMode.SrcAtop)
                        )
                    }
                    drawRoundRect(
                        color = tint.copy(alpha = 0.92f * alphaMult),
                        topLeft = Offset(d.x, d.y),
                        size = Size(drawnW, 4f),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                    drawPath(bridgePath, tint.copy(alpha = 0.85f * alphaMult), style = Stroke(2f))
                }
            }

            DoorKind.GATE, DoorKind.OBSTACLE -> {
                val h = d.height * (1f - state.openProgress)
                if (h > 4f) {
                    val topY = d.y + (d.height - h)
                    val pulse = 0.6f + 0.4f * sin(t * 5f)
                    // Subtle outer rune glow
                    drawRoundRect(
                        color = tint.copy(alpha = 0.24f * pulse * alphaMult),
                        topLeft = Offset(d.x - 6f, topY - 4f),
                        size = Size(d.width + 12f, h + 8f),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                    val gatePad = 14f
                    val drawW = (d.width + gatePad * 2f).roundToInt().coerceAtLeast(1)
                    val drawH = h.roundToInt().coerceAtLeast(1)
                    val srcH = ((h / d.height) * art.propGate.height).roundToInt().coerceIn(1, art.propGate.height)
                    drawImage(
                        image = art.propGate,
                        srcOffset = IntOffset(0, art.propGate.height - srcH),
                        srcSize = IntSize(art.propGate.width, srcH),
                        dstOffset = IntOffset((d.x - gatePad).roundToInt(), topY.roundToInt()),
                        dstSize = IntSize(drawW, drawH),
                        alpha = alphaMult
                    )
                    // Color-coded energy frame matching linked switches
                    drawRoundRect(
                        color = tint.copy(alpha = 0.72f * pulse * alphaMult),
                        topLeft = Offset(d.x, topY),
                        size = Size(d.width, h),
                        cornerRadius = CornerRadius(5f, 5f),
                        style = Stroke(width = 2.4f)
                    )

                    // Draw crisp glowing LOCK SEAL DIAMONDS directly on the barrier showing Real + Shadow progress!
                    if (!isGhost && h > 48f) {
                        val reqIds = if (d.requiredSwitchIds.isNotEmpty()) d.requiredSwitchIds
                        else snapshot.level.switches.filter { d.id in it.targetIds }.map { it.id }

                        if (reqIds.isNotEmpty()) {
                            val cx = d.x + d.width * 0.5f
                            val gap = 28f
                            val startY = topY + h * 0.5f - (reqIds.size - 1) * gap * 0.5f
                            reqIds.forEachIndexed { idx, swId ->
                                val sw = snapshot.level.switches.firstOrNull { it.id == swId }
                                val st = snapshot.switches[swId]
                                val lit = st?.isActivated == true
                                val held = st?.isPressed == true
                                val sealColor = if (lit) Color(0xFF3EE0A5)
                                else sw?.let { Color(it.tintColorHex) } ?: tint
                                val py = startY + idx * gap

                                // Dark backing socket
                                val r = 10.5f
                                val diamond = Path().apply {
                                    moveTo(cx, py - r)
                                    lineTo(cx + r, py)
                                    lineTo(cx, py + r)
                                    lineTo(cx - r, py)
                                    close()
                                }
                                drawPath(diamond, Color(0xFF0A0D18).copy(alpha = 0.92f))
                                if (lit || held) {
                                    drawCircle(sealColor.copy(alpha = 0.4f * pulse), 16f, Offset(cx, py))
                                    drawPath(diamond, sealColor)
                                    drawCircle(Color.White, 3.2f, Offset(cx, py))
                                } else {
                                    drawPath(diamond, sealColor.copy(alpha = 0.78f), style = Stroke(2.2f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun DrawScope.drawSwitch(
        sw: SwitchDef,
        state: RuntimeSwitchState,
        pal: DimensionPalette,
        t: Float,
        isGhost: Boolean,
        isNear: Boolean
    ) {
        val tint = Color(sw.tintColorHex).takeIf { sw.tintColorHex != 0L } ?: pal.accentPrimary
        val alpha = if (isGhost) 0.45f else 1f
        val cx = sw.x + sw.width * 0.5f
        val activeColor = if (state.isActivated) Color(0xFF3EE0A5) else tint

        when (sw.type) {
            SwitchType.PRESSURE_PLATE, SwitchType.DUAL_PLATE -> {
                val pressOffset = if (state.isPressed || state.isActivated) 6f else 0f
                // Ornate beveled bronze stone base
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF475063), Color(0xFF1A1F2E))),
                    topLeft = Offset(sw.x - 6f, sw.y + sw.height - 9f),
                    size = Size(sw.width + 12f, 11f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRoundRect(
                    color = Color(0xFFC29B56).copy(alpha = 0.7f * alpha),
                    topLeft = Offset(sw.x - 6f, sw.y + sw.height - 9f),
                    size = Size(sw.width + 12f, 11f),
                    cornerRadius = CornerRadius(4f, 4f),
                    style = Stroke(1.4f)
                )
                // Luminous rune pad
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(activeColor.copy(alpha = 0.95f * alpha), activeColor.copy(alpha = 0.55f * alpha))
                    ),
                    topLeft = Offset(sw.x, sw.y + pressOffset),
                    size = Size(sw.width, sw.height - 6f),
                    cornerRadius = CornerRadius(5f, 5f)
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.7f * alpha),
                    start = Offset(sw.x + 6f, sw.y + pressOffset + 3f),
                    end = Offset(sw.x + sw.width - 6f, sw.y + pressOffset + 3f),
                    strokeWidth = 2f,
                    cap = StrokeCap.Round
                )
                if (sw.type == SwitchType.DUAL_PLATE) {
                    val pulse = 0.45f + 0.45f * sin(t * 4.5f)
                    drawCircle(activeColor.copy(alpha = pulse * 0.45f * alpha), 16f, Offset(cx, sw.y - 16f))
                    drawCircle(activeColor.copy(alpha = alpha), 11f, Offset(cx, sw.y - 16f), style = Stroke(2f))
                    drawCircle(Color.White.copy(alpha = 0.85f * alpha), 4f, Offset(cx, sw.y - 16f))
                }
            }

            SwitchType.LEVER, SwitchType.TIMED_SWITCH -> {
                // Carved stone & bronze pedestal base
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF566078), Color(0xFF1D2230))),
                    topLeft = Offset(sw.x + 2f, sw.y + sw.height - 13f),
                    size = Size(sw.width - 4f, 15f),
                    cornerRadius = CornerRadius(5f, 5f)
                )
                drawRoundRect(
                    color = Color(0xFFD6A856).copy(alpha = 0.85f * alpha),
                    topLeft = Offset(sw.x + 2f, sw.y + sw.height - 13f),
                    size = Size(sw.width - 4f, 15f),
                    cornerRadius = CornerRadius(5f, 5f),
                    style = Stroke(1.6f)
                )
                val tilt = if (state.isActivated) 16f else -16f
                // Brass lever arm
                drawLine(
                    color = Color(0xFFD9B26F).copy(alpha = alpha),
                    start = Offset(cx, sw.y + sw.height - 10f),
                    end = Offset(cx + tilt, sw.y - 10f),
                    strokeWidth = 5.5f,
                    cap = StrokeCap.Round
                )
                // Glowing crystal orb finial
                drawCircle(activeColor.copy(alpha = 0.35f * alpha), 17f, Offset(cx + tilt, sw.y - 12f))
                drawCircle(activeColor.copy(alpha = alpha), 9f, Offset(cx + tilt, sw.y - 12f))
                drawCircle(Color.White.copy(alpha = 0.85f * alpha), 3.6f, Offset(cx + tilt - 2f, sw.y - 14f))

                // Clear pulsing interaction ring when active player stands close enough to flip!
                if (isNear && !isGhost) {
                    val pulseR = 22f + sin(t * 7f) * 4f
                    drawCircle(
                        color = activeColor.copy(alpha = 0.85f),
                        radius = pulseR,
                        center = Offset(cx + tilt, sw.y - 12f),
                        style = Stroke(2.4f, pathEffect = dashEffect)
                    )
                }

                if (sw.type == SwitchType.TIMED_SWITCH && state.timerRemaining > 0f && sw.timedDurationSec > 0f) {
                    val frac = (state.timerRemaining / sw.timedDurationSec).coerceIn(0f, 1f)
                    drawArc(
                        color = tint.copy(alpha = alpha),
                        startAngle = -90f,
                        sweepAngle = 360f * frac,
                        useCenter = false,
                        topLeft = Offset(cx + tilt - 18f, sw.y - 30f),
                        size = Size(36f, 36f),
                        style = Stroke(3.5f, cap = StrokeCap.Round)
                    )
                }
            }
        }
    }

    private fun DrawScope.drawTetherLine(
        sw: SwitchDef,
        door: DoorDef,
        state: RuntimeSwitchState,
        t: Float,
        visible: Boolean,
        isOtherDim: Boolean = false
    ) {
        if (!visible) return
        val tint = if (state.isActivated) Color(0xFF3EE0A5)
        else Color(sw.tintColorHex).takeIf { sw.tintColorHex != 0L } ?: Color(0xFF39E2F5)
        val start = Offset(sw.x + sw.width * 0.5f, sw.y + sw.height * 0.5f)
        val end = Offset(door.x + door.width * 0.5f, door.y + door.height * 0.5f)
        val alpha = when {
            state.isActivated -> 0.78f
            state.isPressed -> 0.62f
            isOtherDim -> 0.20f
            else -> 0.34f
        }
        drawLine(
            color = tint.copy(alpha = alpha),
            start = start,
            end = end,
            strokeWidth = if (state.isActivated || state.isPressed) 3.4f else 1.9f,
            pathEffect = if (state.isActivated) null else tetherDashEffect
        )
        if (state.isActivated || state.isPressed) {
            for (k in 0..2) {
                val u = (t * 0.85f + k * 0.33f) % 1f
                val px = start.x + (end.x - start.x) * u
                val py = start.y + (end.y - start.y) * u
                drawCircle(tint.copy(alpha = 0.4f), 9f, Offset(px, py))
                drawCircle(Color.White.copy(alpha = 0.95f), 3.6f, Offset(px, py))
            }
        }
    }

    private fun DrawScope.drawGravityZone(
        gz: GravityZoneDef,
        isActive: Boolean,
        activePal: DimensionPalette,
        otherPal: DimensionPalette,
        t: Float
    ) {
        val pal = if (isActive) activePal else otherPal
        val alpha = if (isActive) 0.20f else 0.08f
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(pal.accentSecondary.copy(alpha = 0f), pal.accentSecondary.copy(alpha = alpha)),
                startY = gz.y,
                endY = gz.y + gz.height
            ),
            topLeft = Offset(gz.x, gz.y),
            size = Size(gz.width, gz.height),
            cornerRadius = CornerRadius(14f, 14f)
        )
        drawRoundRect(
            color = pal.accentSecondary.copy(alpha = if (isActive) 0.42f else 0.2f),
            topLeft = Offset(gz.x, gz.y),
            size = Size(gz.width, gz.height),
            cornerRadius = CornerRadius(14f, 14f),
            style = Stroke(1.5f, pathEffect = dashEffect)
        )
        for (i in 0..3) {
            val frac = ((t * 0.6f + i * 0.25f) % 1f)
            val y = gz.y + gz.height - frac * gz.height
            val cx = gz.x + gz.width * 0.5f
            val path = Path().apply {
                moveTo(cx - 18f, y + 8f)
                lineTo(cx, y - 6f)
                lineTo(cx + 18f, y + 8f)
            }
            drawPath(
                path,
                pal.accentSecondary.copy(alpha = (1f - frac) * (if (isActive) 0.6f else 0.24f)),
                style = Stroke(2.5f, cap = StrokeCap.Round)
            )
        }
    }

    private fun DrawScope.drawHazard(
        h: HazardDef,
        pal: DimensionPalette,
        art: GameArtAssets,
        t: Float,
        isGhost: Boolean
    ) {
        val wave = if (h.patrolSpeed != 0f) sin(t * h.patrolSpeed + h.patrolPhase) * 0.5f + 0.5f else 0f
        val hx = h.x + h.patrolDx * wave
        val hy = h.y + h.patrolDy * wave
        val alpha = if (isGhost) 0.34f else 1f
        val col = pal.hazardColor

        when (h.type) {
            HazardType.SPIKES -> {
                val aspect = art.hazardSpikes.width.toFloat() / art.hazardSpikes.height.toFloat().coerceAtLeast(1f)
                val targetTileW = (h.height * 1.12f * aspect).coerceAtLeast(56f)
                val drawH = (h.height * 1.15f).roundToInt().coerceAtLeast(1)
                val topY = (hy + h.height - drawH).roundToInt()
                var xCur = hx
                val endX = hx + h.width
                while (xCur < endX) {
                    val segW = min(targetTileW, endX - xCur)
                    val srcW = ((segW / targetTileW) * art.hazardSpikes.width).roundToInt().coerceIn(1, art.hazardSpikes.width)
                    drawImage(
                        image = art.hazardSpikes,
                        srcOffset = IntOffset.Zero,
                        srcSize = IntSize(srcW, art.hazardSpikes.height),
                        dstOffset = IntOffset(xCur.roundToInt(), topY),
                        dstSize = IntSize(segW.roundToInt().coerceAtLeast(1), drawH),
                        alpha = alpha
                    )
                    xCur += targetTileW
                }
            }

            HazardType.VOID_ORB, HazardType.ENERGY_BEAM -> {
                val cx = hx + h.width * 0.5f
                val cy = hy + h.height * 0.5f
                val baseSize = max(h.width, h.height) * 1.28f
                val pulse = 1f + sin(t * 7f) * 0.08f
                val drawSz = (baseSize * pulse).roundToInt().coerceAtLeast(1)
                drawCircle(col.copy(alpha = 0.28f * alpha), baseSize * 0.65f * pulse, Offset(cx, cy))
                rotate(degrees = (t * 68f) % 360f, pivot = Offset(cx, cy)) {
                    drawImage(
                        image = art.hazardOrb,
                        dstOffset = IntOffset((cx - drawSz * 0.5f).roundToInt(), (cy - drawSz * 0.5f).roundToInt()),
                        dstSize = IntSize(drawSz, drawSz),
                        alpha = alpha
                    )
                }
            }

            HazardType.SHADOW_CREATURE -> {
                val cx = hx + h.width * 0.5f
                val bob = sin(t * 4.5f + h.patrolPhase) * 4.5f
                val cy = hy + h.height * 0.5f + bob
                val facing = if (h.patrolDx != 0f && cos(t * h.patrolSpeed + h.patrolPhase) < 0f) -1f else 1f
                val drawH = (max(h.height * 1.55f, 52f)).roundToInt()
                val aspect = art.hazardCreature.width.toFloat() / art.hazardCreature.height.toFloat().coerceAtLeast(1f)
                val drawW = (drawH * aspect).roundToInt().coerceAtLeast(1)

                drawCircle(col.copy(alpha = 0.26f * alpha), drawH * 0.52f, Offset(cx, cy))
                scale(scaleX = facing, scaleY = 1f, pivot = Offset(cx, cy)) {
                    drawImage(
                        image = art.hazardCreature,
                        dstOffset = IntOffset((cx - drawW * 0.5f).roundToInt(), (cy - drawH * 0.52f).roundToInt()),
                        dstSize = IntSize(drawW, drawH),
                        alpha = alpha
                    )
                }
            }
        }
    }

    private fun DrawScope.drawCollectible(
        col: CollectibleDef,
        pal: DimensionPalette,
        art: GameArtAssets,
        t: Float,
        isGhost: Boolean
    ) {
        val bob = sin(t * 3.8f + col.x * 0.05f) * 6f
        val cx = col.x
        val cy = col.y + bob
        val alpha = if (isGhost) 0.44f else 1f
        val glowColor = if (col.dimension == null) Color(0xFFFFE57F) else pal.accentPrimary
        val sz = (36f + sin(t * 5f + col.x * 0.1f) * 2.5f).roundToInt()

        // Luminous floating aura
        drawCircle(glowColor.copy(alpha = 0.28f * alpha), 24f + sin(t * 5f) * 3f, Offset(cx, cy))
        drawImage(
            image = art.shardRelic,
            dstOffset = IntOffset((cx - sz * 0.5f).roundToInt(), (cy - sz * 0.5f).roundToInt()),
            dstSize = IntSize(sz, sz),
            alpha = alpha,
            colorFilter = if (col.dimension == null) null else ColorFilter.tint(glowColor.copy(alpha = 0.28f), BlendMode.SrcAtop)
        )
    }

    private fun DrawScope.drawExitPortal(
        exit: ExitPortalDef,
        activePal: DimensionPalette,
        otherPal: DimensionPalette,
        art: GameArtAssets,
        unlocked: Boolean,
        t: Float,
        isReal: Boolean,
        isActive: Boolean
    ) {
        val cx = exit.x + exit.width * 0.5f
        val cy = exit.y + exit.height * 0.5f
        val primary = if (unlocked) (if (isReal) activePal.accentPrimary else otherPal.accentPrimary) else Color(0xFF6B7280)
        val secondary = if (unlocked) (if (isReal) otherPal.accentPrimary else activePal.accentPrimary) else Color(0xFF374151)

        // Outer ambient beacon halo
        val pulse = 0.85f + 0.15f * sin(t * 3.5f)
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(primary.copy(alpha = if (unlocked) 0.48f * pulse else 0.14f), Color.Transparent),
                center = Offset(cx, cy),
                radius = exit.height * 0.98f
            ),
            topLeft = Offset(cx - exit.width * 1.15f, cy - exit.height * 0.82f),
            size = Size(exit.width * 2.3f, exit.height * 1.64f)
        )

        // Painted Nano Banana dual-realm stone arch portal sprite
        val drawH = (exit.height * 1.24f).roundToInt()
        val aspect = art.portalRift.width.toFloat() / art.portalRift.height.toFloat().coerceAtLeast(1f)
        val drawW = (drawH * aspect).roundToInt()
        val bottomY = exit.y + exit.height
        val tintFilter = if (unlocked) null else ColorFilter.tint(Color(0xFF1F2430).copy(alpha = 0.6f), BlendMode.SrcAtop)

        drawImage(
            image = art.portalRift,
            dstOffset = IntOffset((cx - drawW * 0.5f).roundToInt(), (bottomY - drawH).roundToInt()),
            dstSize = IntSize(drawW, drawH),
            alpha = if (isActive) 1f else 0.62f,
            colorFilter = tintFilter
        )

        // Swirling inner energy ring when unlocked
        if (unlocked) {
            val spin = (t * 2.8f) % (2f * PI.toFloat())
            drawArc(
                color = secondary.copy(alpha = 0.6f),
                startAngle = Math.toDegrees(spin.toDouble()).toFloat(),
                sweepAngle = 190f,
                useCenter = false,
                topLeft = Offset(cx - 16f, cy - 22f),
                size = Size(32f, 44f),
                style = Stroke(width = 2.4f, cap = StrokeCap.Round)
            )
        } else {
            // Locked crimson seal cross
            drawLine(
                color = Color(0xFFFF5A79).copy(alpha = 0.88f),
                start = Offset(cx - 13f, cy - 13f),
                end = Offset(cx + 13f, cy + 13f),
                strokeWidth = 3.5f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFFF5A79).copy(alpha = 0.88f),
                start = Offset(cx + 13f, cy - 13f),
                end = Offset(cx - 13f, cy + 13f),
                strokeWidth = 3.5f,
                cap = StrokeCap.Round
            )
        }
    }

    private fun DrawScope.drawCharacter(
        c: CharacterState,
        pal: DimensionPalette,
        skin: SkinDefinition,
        art: GameArtAssets,
        t: Float,
        isGhost: Boolean,
        isAnchored: Boolean = false
    ) {
        if (c.animState == PlayerAnimState.DEAD && !isGhost) return

        val isReal = c.dimension == Dimension.REAL
        val sprite = if (isReal) art.charReal else art.charShadow
        val cloakCol = if (isReal) skin.realCloak else skin.shadowCloak
        val glowCol = if (isReal) skin.realGlow else skin.shadowGlow
        val alpha = when {
            isAnchored -> 0.88f
            isGhost -> 0.44f
            else -> 1f
        }

        val cx = c.x + c.width * 0.5f
        val bottomY = c.y + c.height
        val f = c.facing.toFloat()

        // Glowing anchor beacon when a twin is holding position on a pressure plate / puzzle spot!
        if (isAnchored) {
            val anchorCol = if (isReal) Color(0xFFF5B64C) else Color(0xFF39E2F5)
            val pulse = 0.7f + 0.3f * sin(t * 6f)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, anchorCol.copy(alpha = 0.32f * pulse)),
                    startY = c.y - 44f,
                    endY = bottomY
                ),
                topLeft = Offset(cx - 18f, c.y - 44f),
                size = Size(36f, c.height + 44f)
            )
            drawOval(
                color = anchorCol.copy(alpha = 0.9f * pulse),
                topLeft = Offset(cx - 24f, bottomY - 7f),
                size = Size(48f, 14f),
                style = Stroke(width = 2.6f)
            )
            drawOval(
                color = Color.White.copy(alpha = 0.75f * pulse),
                topLeft = Offset(cx - 14f, bottomY - 4f),
                size = Size(28f, 8f),
                style = Stroke(width = 1.4f)
            )
        }

        // Dynamic running bob & subtle forward velocity lean for responsive platformer feel
        val bobY = when (c.animState) {
            PlayerAnimState.RUN -> -abs(sin(c.animTime * 15f)) * 4.5f
            PlayerAnimState.WALK -> -abs(sin(c.animTime * 10f)) * 2.5f
            PlayerAnimState.IDLE -> sin(t * 3.2f) * 1.4f
            else -> 0f
        }
        val leanDeg = (c.vx * 0.032f).coerceIn(-9f, 9f)

        withTransform({
            scale(c.squashX, c.squashY, Offset(cx, bottomY))
            rotate(degrees = leanDeg, pivot = Offset(cx, bottomY))
        }) {
            // Soft grounded contact shadow when on ground
            if (!isGhost && c.onGround) {
                drawOval(
                    color = Color.Black.copy(alpha = 0.36f),
                    topLeft = Offset(cx - 16f, bottomY - 4f),
                    size = Size(32f, 8f)
                )
            }

            // Soft character aura halo (reflects equipped Vessel Skin!)
            if (!isGhost) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowCol.copy(alpha = 0.32f), Color.Transparent),
                        center = Offset(cx, c.y + c.height * 0.46f + bobY),
                        radius = 34f
                    ),
                    radius = 34f,
                    center = Offset(cx, c.y + c.height * 0.46f + bobY)
                )
            }

            // Subtle trailing energy scarf ribbon reacting to motion
            val scarfWave = sin(t * 10f + c.x * 0.08f) * 5f
            val trailLen = (14f + abs(c.vx) * 0.075f).coerceAtMost(36f)
            val ribbon = Path().apply {
                moveTo(cx - f * 4f, c.y + 18f + bobY)
                quadraticTo(
                    cx - f * trailLen * 0.6f, c.y + 19f + bobY + scarfWave,
                    cx - f * trailLen, c.y + 26f + bobY - scarfWave * 0.65f
                )
            }
            drawPath(
                path = ribbon,
                color = cloakCol.copy(alpha = (if (isGhost) 0.35f else 0.72f)),
                style = Stroke(width = if (isGhost) 2.5f else 4.5f, cap = StrokeCap.Round)
            )

            // Draw the hand-painted Nano Banana character sprite flipped by facing direction
            val drawH = 60f
            val aspect = sprite.width.toFloat() / sprite.height.toFloat().coerceAtLeast(1f)
            val drawW = drawH * aspect
            val spriteFilter = when {
                isGhost -> ColorFilter.tint(glowCol.copy(alpha = 0.58f), BlendMode.SrcAtop)
                skin.id != "classic" -> ColorFilter.tint(cloakCol.copy(alpha = 0.24f), BlendMode.SrcAtop)
                else -> null
            }

            scale(scaleX = f, scaleY = 1f, pivot = Offset(cx, bottomY)) {
                drawImage(
                    image = sprite,
                    dstOffset = IntOffset(
                        (cx - drawW * 0.5f).roundToInt(),
                        (bottomY - drawH + bobY + 3f).roundToInt()
                    ),
                    dstSize = IntSize(drawW.roundToInt().coerceAtLeast(1), drawH.roundToInt().coerceAtLeast(1)),
                    alpha = alpha,
                    colorFilter = spriteFilter
                )
            }

            // Ethereal echo shimmer ring around the other dimension twin
            if (isGhost) {
                drawOval(
                    color = glowCol.copy(alpha = 0.58f),
                    topLeft = Offset(cx - 18f, c.y - 6f + bobY),
                    size = Size(36f, c.height + 8f),
                    style = Stroke(width = 1.6f, pathEffect = dashEffect)
                )
            }

            // Victory levitation ring
            if (c.animState == PlayerAnimState.VICTORY) {
                drawCircle(
                    color = glowCol.copy(alpha = 0.88f),
                    radius = 26f + sin(t * 8f) * 4f,
                    center = Offset(cx, c.y + 20f),
                    style = Stroke(width = 2.8f)
                )
            }
        }
    }

    private fun DrawScope.drawParticle(pt: Particle) {
        val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
        when (pt.kind) {
            ParticleKind.RIFT -> {
                drawCircle(pt.color.copy(alpha = alpha * 0.45f), pt.size * 1.4f, Offset(pt.x, pt.y))
                drawCircle(pt.color.copy(alpha = alpha), pt.size * (0.6f + 0.6f * alpha), Offset(pt.x, pt.y))
            }
            else -> {
                drawCircle(pt.color.copy(alpha = alpha), pt.size, Offset(pt.x, pt.y))
            }
        }
    }
}
