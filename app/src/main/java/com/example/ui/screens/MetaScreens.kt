package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.ControlSettings
import com.example.core.GameCatalog
import com.example.core.LevelCompletionResult
import com.example.ui.theme.MistText
import com.example.ui.theme.MistTextMuted
import com.example.ui.theme.RealAmber
import com.example.ui.theme.RiftBorder
import com.example.ui.theme.RiftCyan
import com.example.ui.theme.RiftViolet
import com.example.ui.theme.SuccessJade
import com.example.ui.theme.VoidObsidian
import com.example.ui.theme.VoidSurface
import java.util.Locale

@Composable
fun PauseOverlay(
    levelTitle: String,
    seed: Long,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onSettings: () -> Unit,
    onExitToMap: () -> Unit
) {
    BackHandler(onBack = onResume)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidObsidian.copy(alpha = 0.78f))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = VoidSurface,
            modifier = Modifier
                .width(360.dp)
                .border(1.5.dp, RiftCyan.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(stringResource(R.string.label_paused).uppercase(), style = MaterialTheme.typography.headlineLarge, color = MistText)
                Text("$levelTitle • Seed #$seed", style = MaterialTheme.typography.labelSmall, color = MistTextMuted)
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onResume,
                    colors = ButtonDefaults.buttonColors(containerColor = RiftCyan, contentColor = VoidObsidian),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_resume_btn")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_resume), fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onRestart,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("pause_restart_btn")
                    ) {
                        Text(stringResource(R.string.action_restart), color = MistText)
                    }
                    OutlinedButton(
                        onClick = onSettings,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("pause_settings_btn")
                    ) {
                        Text(stringResource(R.string.action_settings), color = MistText)
                    }
                }
                OutlinedButton(
                    onClick = onExitToMap,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_map_btn")
                ) {
                    Text(stringResource(R.string.action_back_to_map), color = MistTextMuted)
                }
            }
        }
    }
}

@Composable
fun VictoryOverlay(
    result: LevelCompletionResult,
    onNextLevel: () -> Unit,
    onReplay: () -> Unit,
    onExitToMap: () -> Unit
) {
    BackHandler(onBack = onExitToMap)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidObsidian.copy(alpha = 0.82f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = VoidSurface,
            modifier = Modifier
                .width(440.dp)
                .border(
                    1.5.dp,
                    Brush.linearGradient(listOf(RealAmber, RiftCyan)),
                    RoundedCornerShape(26.dp)
                )
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    stringResource(R.string.label_level_complete).uppercase(),
                    style = MaterialTheme.typography.headlineLarge,
                    color = RealAmber
                )
                Text(result.level.title, style = MaterialTheme.typography.titleMedium, color = MistText)

                // 3-Star Showcase
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (i in 1..3) {
                        Icon(
                            Icons.Rounded.Star,
                            contentDescription = null,
                            tint = if (i <= result.starsEarned) RealAmber else MistTextMuted.copy(alpha = 0.25f),
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }

                // Stats row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(VoidObsidian.copy(alpha = 0.65f))
                        .padding(vertical = 10.dp, horizontal = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatColumn(stringResource(R.string.label_time), String.format(Locale.US, "%.1fs", result.elapsedTimeSec), if (result.elapsedTimeSec <= result.level.parTimeSec) SuccessJade else MistText)
                    StatColumn(stringResource(R.string.label_par), String.format(Locale.US, "%.0fs", result.level.parTimeSec), MistTextMuted)
                    StatColumn(stringResource(R.string.label_deaths), "${result.deaths}", if (result.deaths == 0) SuccessJade else MistText)
                    StatColumn(stringResource(R.string.label_shards), "${result.collectedShards}/${result.totalShards}", RiftCyan)
                }

                if (result.newlyUnlockedAchievements.isNotEmpty()) {
                    Text(
                        text = "Relic Unlocked: ${result.newlyUnlockedAchievements.joinToString { it.title }}",
                        style = MaterialTheme.typography.labelMedium,
                        color = SuccessJade
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onExitToMap,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("victory_map_btn")
                    ) {
                        Text(stringResource(R.string.action_back_to_map), color = MistText)
                    }
                    OutlinedButton(
                        onClick = onReplay,
                        modifier = Modifier.weight(0.8f).height(48.dp).testTag("victory_replay_btn")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Button(
                        onClick = onNextLevel,
                        colors = ButtonDefaults.buttonColors(containerColor = RealAmber, contentColor = VoidObsidian),
                        modifier = Modifier.weight(1.3f).height(48.dp).testTag("victory_next_btn")
                    ) {
                        Text(stringResource(R.string.action_next_level), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatColumn(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MistTextMuted)
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = valueColor)
    }
}

@Composable
fun SkinsOverlay(
    shardBalance: Int,
    selectedSkinId: String,
    unlockedSkinIds: Set<String>,
    onSelectOrBuy: (String) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    ModalFrame(
        title = "VESSELS",
        subtitle = "Shard Balance: $shardBalance",
        onClose = onClose
    ) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            items(GameCatalog.skins, key = { it.id }) { skin ->
                val isUnlocked = skin.id in unlockedSkinIds
                val isSelected = skin.id == selectedSkinId
                val canAfford = shardBalance >= skin.costShards

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = VoidObsidian.copy(alpha = 0.86f),
                    modifier = Modifier
                        .width(172.dp)
                        .border(
                            if (isSelected) 2.dp else 1.dp,
                            if (isSelected) RiftCyan else RiftBorder,
                            RoundedCornerShape(18.dp)
                        )
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSelectOrBuy(skin.id) }
                        .testTag("skin_${skin.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(skin.realCloak.copy(alpha = 0.25f))
                                    .border(1.8.dp, skin.realGlow, RoundedCornerShape(14.dp))
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.img_char_real),
                                    contentDescription = "${skin.name} real form",
                                    contentScale = ContentScale.Fit,
                                    colorFilter = if (skin.id != "classic") ColorFilter.tint(skin.realCloak.copy(alpha = 0.28f), BlendMode.SrcAtop) else null,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(skin.shadowCloak.copy(alpha = 0.25f))
                                    .border(1.8.dp, skin.shadowGlow, RoundedCornerShape(14.dp))
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.img_char_shadow),
                                    contentDescription = "${skin.name} shadow form",
                                    contentScale = ContentScale.Fit,
                                    colorFilter = if (skin.id != "classic") ColorFilter.tint(skin.shadowCloak.copy(alpha = 0.28f), BlendMode.SrcAtop) else null,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Text(skin.name, style = MaterialTheme.typography.titleMedium, color = MistText)
                        Text(skin.subtitle, style = MaterialTheme.typography.labelSmall, color = MistTextMuted, maxLines = 2)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                isSelected -> RiftCyan
                                isUnlocked -> VoidSurface
                                canAfford -> RealAmber
                                else -> VoidSurface
                            }
                        ) {
                            Text(
                                text = when {
                                    isSelected -> stringResource(R.string.action_equipped)
                                    isUnlocked -> stringResource(R.string.action_equip)
                                    else -> "${skin.costShards} Shards"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isSelected || (!isUnlocked && canAfford)) VoidObsidian else MistText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AchievementsOverlay(
    unlockedIds: Set<String>,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    ModalFrame(
        title = "RELICS",
        subtitle = "${unlockedIds.size}/${GameCatalog.achievements.size} Unlocked",
        onClose = onClose
    ) {
        LazyColumn(
            modifier = Modifier.height(230.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(GameCatalog.achievements, key = { it.id }) { ach ->
                val done = ach.id in unlockedIds
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = VoidObsidian.copy(alpha = if (done) 0.9f else 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, if (done) SuccessJade.copy(alpha = 0.6f) else RiftBorder, RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = if (done) SuccessJade else MistTextMuted.copy(alpha = 0.5f)
                            )
                            Column {
                                Text(ach.title, style = MaterialTheme.typography.titleMedium, color = if (done) MistText else MistTextMuted)
                                Text(ach.description, style = MaterialTheme.typography.labelSmall, color = MistTextMuted)
                            }
                        }
                        Text("+${ach.rewardShards}", style = MaterialTheme.typography.labelMedium, color = RealAmber)
                    }
                }
            }
        }
    }
}

@Composable
fun DailyRewardsOverlay(
    streakDay: Int,
    canClaim: Boolean,
    onClaim: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    ModalFrame(
        title = "DAILY REWARDS",
        subtitle = "7-Day Resonance Cycle • Day $streakDay",
        onClose = onClose
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(GameCatalog.dailyRewards, key = { it.day }) { reward ->
                    val claimed = reward.day <= streakDay && !canClaim || reward.day < streakDay
                    val isToday = if (canClaim) reward.day == (streakDay % 7) + 1 else reward.day == streakDay
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = VoidObsidian.copy(alpha = 0.85f),
                        modifier = Modifier
                            .width(96.dp)
                            .border(
                                if (isToday) 2.dp else 1.dp,
                                when {
                                    isToday -> RealAmber
                                    claimed -> SuccessJade.copy(alpha = 0.6f)
                                    else -> RiftBorder
                                },
                                RoundedCornerShape(14.dp)
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("DAY ${reward.day}", style = MaterialTheme.typography.labelSmall, color = MistTextMuted)
                            Icon(
                                if (reward.skinUnlockId != null) Icons.Rounded.AutoAwesome else Icons.Rounded.Diamond,
                                contentDescription = null,
                                tint = if (reward.skinUnlockId != null) RiftViolet else RiftCyan,
                                modifier = Modifier.size(22.dp)
                            )
                            Text("+${reward.shards}", style = MaterialTheme.typography.labelLarge, color = MistText)
                            if (reward.skinUnlockId != null) {
                                Text("SKIN", style = MaterialTheme.typography.labelSmall, color = RealAmber)
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onClaim,
                enabled = canClaim,
                colors = ButtonDefaults.buttonColors(containerColor = RealAmber, contentColor = VoidObsidian),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("claim_daily_btn")
            ) {
                Text(
                    text = if (canClaim) stringResource(R.string.action_claim) else stringResource(R.string.action_claimed),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun SettingsOverlay(
    settings: ControlSettings,
    onUpdate: (ControlSettings) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    ModalFrame(
        title = "SETTINGS",
        subtitle = "Controls, Audio & Feedback",
        onClose = onClose
    ) {
        LazyColumn(
            modifier = Modifier.height(235.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item {
                Text("${stringResource(R.string.label_control_scale)}: ${(settings.buttonScale * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = MistText)
                Slider(
                    value = settings.buttonScale,
                    onValueChange = { onUpdate(settings.copy(buttonScale = it)) },
                    valueRange = 0.8f..1.35f,
                    colors = SliderDefaults.colors(thumbColor = RiftCyan, activeTrackColor = RiftCyan)
                )
            }
            item {
                Text("${stringResource(R.string.label_control_opacity)}: ${(settings.buttonOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = MistText)
                Slider(
                    value = settings.buttonOpacity,
                    onValueChange = { onUpdate(settings.copy(buttonOpacity = it)) },
                    valueRange = 0.45f..1.0f,
                    colors = SliderDefaults.colors(thumbColor = RealAmber, activeTrackColor = RealAmber)
                )
            }
            item {
                SettingToggleRow(stringResource(R.string.label_swap_controls), settings.swapControls) {
                    onUpdate(settings.copy(swapControls = it))
                }
            }
            item {
                SettingToggleRow(stringResource(R.string.label_echo_default), settings.echoVisionDefault) {
                    onUpdate(settings.copy(echoVisionDefault = it))
                }
            }
            item {
                SettingToggleRow(stringResource(R.string.label_sfx), settings.sfxEnabled) {
                    onUpdate(settings.copy(sfxEnabled = it))
                }
            }
            item {
                SettingToggleRow(stringResource(R.string.label_music), settings.musicEnabled) {
                    onUpdate(settings.copy(musicEnabled = it))
                }
            }
            item {
                SettingToggleRow(stringResource(R.string.label_haptics), settings.hapticsEnabled) {
                    onUpdate(settings.copy(hapticsEnabled = it))
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MistText)
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = VoidObsidian, checkedTrackColor = RiftCyan)
        )
    }
}

@Composable
private fun ModalFrame(
    title: String,
    subtitle: String,
    onClose: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidObsidian.copy(alpha = 0.80f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = VoidSurface,
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .border(1.5.dp, RiftCyan.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(title, style = MaterialTheme.typography.headlineLarge, color = MistText)
                        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MistTextMuted)
                    }
                    IconButton(onClick = onClose, modifier = Modifier.testTag("modal_close_btn")) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_back), tint = MistText)
                    }
                }
                content()
            }
        }
    }
}
