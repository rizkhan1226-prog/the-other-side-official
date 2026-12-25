package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.ControlSettings
import com.example.core.Dimension
import com.example.core.GameSnapshot
import com.example.core.SkinDefinition
import com.example.core.ThemePalettes
import com.example.ui.render.GameCanvasRenderer
import com.example.ui.render.rememberGameArtAssets
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.MistText
import com.example.ui.theme.RealAmber
import com.example.ui.theme.RiftCyan
import com.example.ui.theme.VoidObsidian
import java.util.Locale

@Composable
fun GameScreen(
    snapshot: GameSnapshot,
    skin: SkinDefinition,
    settings: ControlSettings,
    onMoveLeftChanged: (Boolean) -> Unit,
    onMoveRightChanged: (Boolean) -> Unit,
    onJumpHeldChanged: (Boolean) -> Unit,
    onSwitchDimension: () -> Unit,
    onToggleAnchor: () -> Unit,
    onInteract: () -> Unit,
    onToggleEcho: () -> Unit,
    onRestart: () -> Unit,
    onPause: () -> Unit,
    onViewportChanged: (Float, Float) -> Unit
) {
    BackHandler(onBack = onPause)

    DisposableEffect(Unit) {
        onDispose {
            onMoveLeftChanged(false)
            onMoveRightChanged(false)
            onJumpHeldChanged(false)
        }
    }

    val activePal = ThemePalettes.paletteFor(snapshot.level.theme, snapshot.activeDimension)
    val artAssets = rememberGameArtAssets()
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(activePal.backdropResId)
    } else null

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(activePal.skyTop)
    ) {
        val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val heightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        // Responsive world scaling keeps consistent platform visibility on compact phones & tablets
        val worldScale = (heightPx / 540f).coerceIn(0.8f, 2.8f)
        val worldViewW = widthPx / worldScale
        val worldViewH = heightPx / worldScale
        onViewportChanged(worldViewW, worldViewH)

        // Theme AI-generated parallax backdrop image
        AsyncImage(
            model = activePal.backdropResId,
            contentDescription = snapshot.level.theme.displayName,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Live 60fps dual-dimension Canvas game world
        Canvas(modifier = Modifier.fillMaxSize()) {
            GameCanvasRenderer.drawWorld(
                scope = this,
                snapshot = snapshot,
                skin = skin,
                worldScale = worldScale,
                art = artAssets
            )
        }

        // HUD Overlay respecting safe cutouts
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Minimal HUD
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Active Dimension badge
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = VoidObsidian.copy(alpha = 0.72f),
                        modifier = Modifier.border(
                            1.5.dp,
                            if (snapshot.activeDimension == Dimension.REAL) RealAmber else RiftCyan,
                            RoundedCornerShape(14.dp)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(if (snapshot.activeDimension == Dimension.REAL) RealAmber else RiftCyan)
                            )
                            Text(
                                text = if (snapshot.activeDimension == Dimension.REAL) stringResource(R.string.dimension_real) else stringResource(R.string.dimension_shadow),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MistText
                            )
                        }
                    }

                    // Anchored twin live badge when Real or Shadow is holding a plate
                    if (snapshot.realAnchored || snapshot.shadowAnchored) {
                        val heldLabel = if (snapshot.realAnchored) "REAL HELD" else "SHADOW HELD"
                        val heldCol = if (snapshot.realAnchored) RealAmber else RiftCyan
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = VoidObsidian.copy(alpha = 0.78f),
                            modifier = Modifier.border(1.4.dp, heldCol, RoundedCornerShape(14.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = heldCol, modifier = Modifier.size(13.dp))
                                Text(
                                    text = heldLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = heldCol
                                )
                            }
                        }
                    }

                    // Level & Timer
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = VoidObsidian.copy(alpha = 0.65f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "LVL ${snapshot.level.levelNumber}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MistText
                            )
                            Text(
                                text = String.format(Locale.US, "%.1fs", snapshot.elapsedTimeSec),
                                style = MaterialTheme.typography.labelMedium,
                                color = activePal.accentPrimary
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                Icon(Icons.Rounded.Diamond, contentDescription = null, tint = RiftCyan, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "${snapshot.collectedIds.size}/${snapshot.level.collectibles.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MistText
                                )
                            }
                            if (snapshot.deaths > 0) {
                                Text(
                                    text = "✕${snapshot.deaths}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = DangerCrimson
                                )
                            }
                        }
                    }
                }

                // Right quick actions
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onToggleEcho,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(VoidObsidian.copy(alpha = 0.58f))
                            .testTag("toggle_echo_button")
                    ) {
                        Icon(
                            imageVector = if (snapshot.echoVisionEnabled) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = stringResource(R.string.cd_echo_vision),
                            tint = if (snapshot.echoVisionEnabled) RiftCyan else MistText.copy(alpha = 0.55f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onRestart,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(VoidObsidian.copy(alpha = 0.58f))
                            .testTag("restart_hud_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.cd_restart), tint = MistText, modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = onPause,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(VoidObsidian.copy(alpha = 0.58f))
                            .testTag("pause_hud_button")
                    ) {
                        Icon(Icons.Rounded.Pause, contentDescription = stringResource(R.string.cd_pause), tint = MistText, modifier = Modifier.size(20.dp))
                    }
                }
            }

            // Contextual puzzle hint & Barrier Unlocked celebration banner
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedVisibility(
                    visible = snapshot.barrierBannerText != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = VoidObsidian.copy(alpha = 0.88f),
                        modifier = Modifier.border(1.8.dp, snapshot.barrierBannerAccent, RoundedCornerShape(18.dp))
                    ) {
                        Text(
                            text = snapshot.barrierBannerText ?: "",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = snapshot.barrierBannerAccent,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                AnimatedVisibility(
                    visible = snapshot.activeHintText != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = VoidObsidian.copy(alpha = 0.72f),
                        modifier = Modifier.border(1.dp, activePal.accentPrimary.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    ) {
                        Text(
                            text = snapshot.activeHintText ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MistText,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                AnimatedVisibility(
                    visible = snapshot.interactionPrompt != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = activePal.accentPrimary.copy(alpha = 0.92f)
                    ) {
                        Text(
                            text = snapshot.interactionPrompt ?: "",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = VoidObsidian,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Customizable Responsive Dual-Thumb Multi-Touch Controls
            val btnSize = (64f * settings.buttonScale).dp.coerceIn(48.dp, 86.dp)
            val actionSize = (62f * settings.buttonScale).dp.coerceIn(48.dp, 82.dp)
            val alpha = settings.buttonOpacity.coerceIn(0.45f, 1f)

            val moveCluster: @Composable () -> Unit = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.alpha(alpha)
                ) {
                    HoldControlButton(
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.cd_move_left),
                        size = btnSize,
                        accent = activePal.accentPrimary,
                        tag = "ctrl_left",
                        onHoldChange = onMoveLeftChanged
                    )
                    HoldControlButton(
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.cd_move_right),
                        size = btnSize,
                        accent = activePal.accentPrimary,
                        tag = "ctrl_right",
                        onHoldChange = onMoveRightChanged
                    )
                }
            }

            val actionCluster: @Composable () -> Unit = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.alpha(alpha)
                ) {
                    val hasAnchored = snapshot.realAnchored || snapshot.shadowAnchored
                    TapControlButton(
                        icon = if (hasAnchored) Icons.Rounded.Lock else Icons.Rounded.Link,
                        contentDescription = "Hold or link other character",
                        size = (actionSize * 0.82f).coerceAtLeast(48.dp),
                        accent = if (hasAnchored) RealAmber else RiftCyan,
                        highlighted = hasAnchored,
                        tag = "ctrl_anchor",
                        onTap = onToggleAnchor
                    )
                    TapControlButton(
                        icon = Icons.Rounded.TouchApp,
                        contentDescription = stringResource(R.string.cd_interact),
                        size = (actionSize * 0.84f).coerceAtLeast(48.dp),
                        accent = if (snapshot.interactionPrompt != null) activePal.accentPrimary else MistText,
                        highlighted = snapshot.interactionPrompt != null,
                        tag = "ctrl_interact",
                        onTap = onInteract
                    )
                    TapControlButton(
                        icon = Icons.Rounded.SwapHoriz,
                        contentDescription = stringResource(R.string.cd_switch_dimension),
                        size = actionSize,
                        accent = if (snapshot.activeDimension == Dimension.REAL) RiftCyan else RealAmber,
                        highlighted = true,
                        tag = "ctrl_switch",
                        onTap = onSwitchDimension
                    )
                    HoldControlButton(
                        icon = Icons.Rounded.ArrowUpward,
                        contentDescription = stringResource(R.string.cd_jump),
                        size = btnSize,
                        accent = activePal.accentPrimary,
                        tag = "ctrl_jump",
                        onHoldChange = onJumpHeldChanged
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                if (settings.swapControls) {
                    actionCluster()
                    moveCluster()
                } else {
                    moveCluster()
                    actionCluster()
                }
            }
        }
    }
}

@Composable
private fun HoldControlButton(
    icon: ImageVector,
    contentDescription: String,
    size: Dp,
    accent: Color,
    tag: String,
    onHoldChange: (Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(
                if (pressed) accent.copy(alpha = 0.42f) else VoidObsidian.copy(alpha = 0.56f)
            )
            .border(
                width = if (pressed) 2.5.dp else 1.5.dp,
                color = if (pressed) accent else accent.copy(alpha = 0.52f),
                shape = CircleShape
            )
            .testTag(tag)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val event = awaitPointerEvent()
                    if (event.changes.any { it.pressed }) {
                        pressed = true
                        onHoldChange(true)
                        do {
                            val next = awaitPointerEvent()
                        } while (next.changes.any { it.pressed })
                        pressed = false
                        onHoldChange(false)
                    }
                }
            }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (pressed) Color.White else MistText,
            modifier = Modifier.size(size * 0.48f)
        )
    }
}

@Composable
private fun TapControlButton(
    icon: ImageVector,
    contentDescription: String,
    size: Dp,
    accent: Color,
    highlighted: Boolean,
    tag: String,
    onTap: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(
                when {
                    pressed -> accent.copy(alpha = 0.55f)
                    highlighted -> accent.copy(alpha = 0.24f)
                    else -> VoidObsidian.copy(alpha = 0.56f)
                }
            )
            .border(
                width = if (highlighted || pressed) 2.2.dp else 1.5.dp,
                color = accent.copy(alpha = if (highlighted || pressed) 0.95f else 0.5f),
                shape = CircleShape
            )
            .testTag(tag)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val event = awaitPointerEvent()
                    if (event.changes.any { it.pressed }) {
                        pressed = true
                        onTap()
                        do {
                            val next = awaitPointerEvent()
                        } while (next.changes.any { it.pressed })
                        pressed = false
                    }
                }
            }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (pressed || highlighted) Color.White else MistText,
            modifier = Modifier.size(size * 0.46f)
        )
    }
}
