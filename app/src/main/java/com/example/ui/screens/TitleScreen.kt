package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.MistText
import com.example.ui.theme.RealAmber
import com.example.ui.theme.RealAmberBright
import com.example.ui.theme.RiftCyan
import com.example.ui.theme.RiftViolet
import com.example.ui.theme.SuccessJade
import com.example.ui.theme.VoidObsidian
import kotlin.math.sin

@Composable
fun TitleScreen(
    shardBalance: Int,
    totalStars: Int,
    hasDailyReward: Boolean,
    audioEnabled: Boolean,
    onToggleAudio: () -> Unit,
    onPlayCampaign: () -> Unit,
    onOpenMap: () -> Unit,
    onStartInfinite: () -> Unit,
    onStartDaily: () -> Unit,
    onStartTimeTrial: () -> Unit,
    onOpenSkins: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenRewards: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "titleAtmosphere")
    val pulse by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.283185f,
        animationSpec = infiniteRepeatable(tween(6800, easing = LinearEasing), RepeatMode.Restart),
        label = "drift"
    )

    val isPreview = LocalInspectionMode.current
    val heroPlaceholder = if (isPreview) painterResource(R.drawable.img_hero_title) else null
    val emblemPlaceholder = if (isPreview) painterResource(R.drawable.img_title_emblem) else null

    Box(modifier = Modifier.fillMaxSize().background(VoidObsidian)) {
        // Full-bleed split-dimension hero backdrop
        AsyncImage(
            model = R.drawable.img_hero_title,
            contentDescription = stringResource(R.string.app_name),
            placeholder = heroPlaceholder,
            error = heroPlaceholder,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Animated dimensional rift seam, floating fireflies/cyan motes & soft readability scrim
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        RiftCyan.copy(alpha = pulse * 0.48f),
                        RealAmberBright.copy(alpha = pulse * 0.42f),
                        Color.Transparent
                    )
                ),
                start = Offset(cx, 0f),
                end = Offset(cx, size.height),
                strokeWidth = 5f + pulse * 6f
            )

            // Ambient drifting fireflies on left (Real) and cyan starlight motes on right (Shadow)
            for (i in 0..15) {
                val isLeft = i % 2 == 0
                val seedX = if (isLeft) ((i * 73) % 44) / 100f + 0.03f else ((i * 89) % 44) / 100f + 0.53f
                val baseY = ((i * 59) % 86) / 100f + 0.07f
                val px = size.width * seedX + sin(drift + i * 1.1f) * 14f
                val py = size.height * baseY + sin(drift * 1.3f + i * 0.7f) * 10f
                val alpha = 0.25f + 0.5f * (sin(drift * 1.8f + i * 1.7f) * 0.5f + 0.5f)
                val moteColor = if (isLeft) RealAmberBright else RiftCyan
                drawCircle(moteColor.copy(alpha = alpha * 0.35f), 8f, Offset(px, py))
                drawCircle(moteColor.copy(alpha = alpha), 2.8f, Offset(px, py))
            }

            // Soft vignette scrim keeping artwork vibrant while making HUD & buttons ultra legible
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        VoidObsidian.copy(alpha = 0.55f),
                        Color.Transparent,
                        Color.Transparent,
                        VoidObsidian.copy(alpha = 0.78f)
                    )
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 22.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: sculpted slate currency badges & circular stone icon medallions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CarvedStatusBadge(
                        icon = Icons.Rounded.Diamond,
                        text = "$shardBalance",
                        tint = RiftCyan
                    )
                    CarvedStatusBadge(
                        icon = Icons.Rounded.AutoAwesome,
                        text = "$totalStars/30",
                        tint = RealAmber
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box {
                        CarvedIconMedallion(
                            icon = Icons.Rounded.CardGiftcard,
                            contentDescription = stringResource(R.string.action_daily_rewards),
                            tint = RealAmber,
                            tag = "rewards_button",
                            onClick = onOpenRewards
                        )
                        if (hasDailyReward) {
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-2).dp, y = 2.dp)
                                    .clip(CircleShape)
                                    .background(RiftCyan)
                                    .border(1.5.dp, VoidObsidian, CircleShape)
                            )
                        }
                    }
                    CarvedIconMedallion(
                        icon = Icons.Rounded.AutoAwesome,
                        contentDescription = stringResource(R.string.action_skins),
                        tint = RiftCyan,
                        tag = "skins_button",
                        onClick = onOpenSkins
                    )
                    CarvedIconMedallion(
                        icon = Icons.Rounded.EmojiEvents,
                        contentDescription = stringResource(R.string.action_achievements),
                        tint = RealAmberBright,
                        tag = "achievements_button",
                        onClick = onOpenAchievements
                    )
                    CarvedIconMedallion(
                        icon = if (audioEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                        contentDescription = stringResource(R.string.cd_audio_toggle),
                        tint = if (audioEnabled) RiftCyan else MistText.copy(alpha = 0.55f),
                        tag = "audio_toggle_button",
                        onClick = onToggleAudio
                    )
                    CarvedIconMedallion(
                        icon = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.action_settings),
                        tint = MistText,
                        tag = "settings_button",
                        onClick = onOpenSettings
                    )
                }
            }

            // Center title lockup backed by ornate Nano Banana dual-realm crest emblem
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = (-6).dp),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = R.drawable.img_title_emblem,
                    contentDescription = null,
                    placeholder = emblemPlaceholder,
                    error = emblemPlaceholder,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .width(340.dp)
                        .height(172.dp)
                        .scale(0.98f + pulse * 0.03f)
                )

                // Dark radial pillow directly behind lettering for instant figure-ground pop
                Box(
                    modifier = Modifier
                        .width(440.dp)
                        .height(92.dp)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    VoidObsidian.copy(alpha = 0.72f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "THE OTHER SIDE",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 42.sp,
                            letterSpacing = 5.sp,
                            shadow = Shadow(
                                color = VoidObsidian,
                                offset = Offset(0f, 4f),
                                blurRadius = 14f
                            )
                        ),
                        color = Color(0xFFFFF6DE),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.app_tagline).uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            letterSpacing = 4.sp,
                            fontWeight = FontWeight.Bold,
                            shadow = Shadow(
                                color = VoidObsidian,
                                offset = Offset(0f, 2f),
                                blurRadius = 8f
                            )
                        ),
                        color = RiftCyan
                    )
                }
            }

            // Bottom main menu buttons: Carved obsidian-cyan mode plaques + Carved gold primary CTA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OrnateSlateMenuButton(
                        label = stringResource(R.string.action_chapters),
                        icon = Icons.Rounded.Map,
                        accent = RealAmber,
                        tag = "open_map_button",
                        onClick = onOpenMap
                    )
                    OrnateSlateMenuButton(
                        label = stringResource(R.string.mode_infinite),
                        icon = Icons.Rounded.AllInclusive,
                        accent = RiftCyan,
                        tag = "infinite_mode_button",
                        onClick = onStartInfinite
                    )
                    OrnateSlateMenuButton(
                        label = stringResource(R.string.mode_daily),
                        icon = Icons.Rounded.CalendarToday,
                        accent = RiftViolet,
                        tag = "daily_mode_button",
                        onClick = onStartDaily
                    )
                    OrnateSlateMenuButton(
                        label = stringResource(R.string.mode_time_trial),
                        icon = Icons.Rounded.Timer,
                        accent = SuccessJade,
                        tag = "time_trial_button",
                        onClick = onStartTimeTrial
                    )
                }

                OrnateAmberPlayButton(
                    label = stringResource(R.string.action_play),
                    pulse = pulse,
                    onClick = onPlayCampaign
                )
            }
        }
    }
}

@Composable
private fun CarvedStatusBadge(icon: ImageVector, text: String, tint: Color) {
    val isPreview = LocalInspectionMode.current
    val placeholder = if (isPreview) painterResource(R.drawable.img_btn_secondary_slate) else null
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = Modifier
            .height(38.dp)
            .shadow(6.dp, shape, ambientColor = VoidObsidian, spotColor = tint.copy(alpha = 0.45f))
            .clip(shape)
            .border(1.2.dp, tint.copy(alpha = 0.6f), shape),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = R.drawable.img_btn_secondary_slate,
            contentDescription = null,
            placeholder = placeholder,
            error = placeholder,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        Box(modifier = Modifier.matchParentSize().background(VoidObsidian.copy(alpha = 0.25f)))
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MistText
            )
        }
    }
}

@Composable
private fun CarvedIconMedallion(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    tag: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "medallionScale"
    )
    val isPreview = LocalInspectionMode.current
    val placeholder = if (isPreview) painterResource(R.drawable.img_btn_secondary_slate) else null

    Box(
        modifier = Modifier
            .size(48.dp)
            .scale(scale)
            .shadow(8.dp, CircleShape, ambientColor = VoidObsidian, spotColor = tint.copy(alpha = 0.45f))
            .clip(CircleShape)
            .border(
                width = if (pressed) 2.dp else 1.5.dp,
                color = if (pressed) tint else tint.copy(alpha = 0.62f),
                shape = CircleShape
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = R.drawable.img_btn_secondary_slate,
            contentDescription = null,
            placeholder = placeholder,
            error = placeholder,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(if (pressed) tint.copy(alpha = 0.25f) else VoidObsidian.copy(alpha = 0.18f))
        )
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun OrnateSlateMenuButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "slateBtnScale"
    )
    val isPreview = LocalInspectionMode.current
    val placeholder = if (isPreview) painterResource(R.drawable.img_btn_secondary_slate) else null
    val shape = RoundedCornerShape(10.dp)

    Box(
        modifier = Modifier
            .height(52.dp)
            .scale(scale)
            .shadow(
                elevation = if (pressed) 3.dp else 10.dp,
                shape = shape,
                ambientColor = VoidObsidian,
                spotColor = accent.copy(alpha = 0.5f)
            )
            .clip(shape)
            .border(
                width = if (pressed) 2.dp else 1.2.dp,
                color = if (pressed) accent else accent.copy(alpha = 0.55f),
                shape = shape
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = R.drawable.img_btn_secondary_slate,
            contentDescription = null,
            placeholder = placeholder,
            error = placeholder,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.matchParentSize()
        )
        // Subtle darkening wash so engraved text pops vividly
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    if (pressed) accent.copy(alpha = 0.22f)
                    else VoidObsidian.copy(alpha = 0.26f)
                )
        )
        Row(
            modifier = Modifier.padding(horizontal = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = label,
                maxLines = 1,
                softWrap = false,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    shadow = Shadow(
                        color = VoidObsidian,
                        offset = Offset(0f, 2f),
                        blurRadius = 6f
                    )
                ),
                color = Color(0xFFF3F6FF)
            )
        }
    }
}

@Composable
private fun OrnateAmberPlayButton(
    label: String,
    pulse: Float,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "amberBtnScale"
    )
    val isPreview = LocalInspectionMode.current
    val placeholder = if (isPreview) painterResource(R.drawable.img_btn_primary_amber) else null
    val shape = RoundedCornerShape(12.dp)

    Box(
        modifier = Modifier
            .height(60.dp)
            .width(218.dp)
            .scale(scale)
            .shadow(
                elevation = if (pressed) 4.dp else 14.dp,
                shape = shape,
                ambientColor = VoidObsidian,
                spotColor = RealAmber.copy(alpha = 0.6f + pulse * 0.25f)
            )
            .clip(shape)
            .border(
                width = 1.6.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        RealAmberBright.copy(alpha = 0.92f),
                        RealAmber.copy(alpha = 0.7f + pulse * 0.25f)
                    )
                ),
                shape = shape
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .testTag("play_campaign_button"),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = R.drawable.img_btn_primary_amber,
            contentDescription = null,
            placeholder = placeholder,
            error = placeholder,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.matchParentSize()
        )
        // Subtle warm sheen pulse on press or idle
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    if (pressed) Color.White.copy(alpha = 0.2f)
                    else Color(0xFFFFE599).copy(alpha = pulse * 0.08f)
                )
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = Color(0xFF2B1604),
                modifier = Modifier.size(25.dp)
            )
            Text(
                text = label.uppercase(),
                maxLines = 1,
                softWrap = false,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    shadow = Shadow(
                        color = Color(0xFFFFEAA6).copy(alpha = 0.65f),
                        offset = Offset(0f, 1f),
                        blurRadius = 3f
                    )
                ),
                color = Color(0xFF261202)
            )
        }
    }
}
