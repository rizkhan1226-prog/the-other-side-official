package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.Dimension
import com.example.core.LevelDefinition
import com.example.core.ThemePalettes
import com.example.data.LevelProgressEntity
import com.example.level.ProceduralLevelGenerator
import com.example.ui.theme.MistText
import com.example.ui.theme.MistTextMuted
import com.example.ui.theme.RealAmber
import com.example.ui.theme.RiftBorder
import com.example.ui.theme.RiftCyan
import com.example.ui.theme.RiftViolet
import com.example.ui.theme.VoidDeep
import com.example.ui.theme.VoidObsidian
import com.example.ui.theme.VoidSurface
import java.util.Locale

@Composable
fun ChapterMapScreen(
    campaignLevels: List<LevelDefinition>,
    progressMap: Map<String, LevelProgressEntity>,
    shardBalance: Int,
    onBack: () -> Unit,
    onSelectCampaignLevel: (Int) -> Unit,
    onLaunchInfiniteTier: (Int) -> Unit,
    onLaunchDaily: () -> Unit,
    onLaunchTimeTrial: (Int) -> Unit
) {
    BackHandler(onBack = onBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(VoidObsidian, VoidDeep, Color(0xFF0A1228)))
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = RiftCyan.copy(alpha = 0.08f),
                radius = size.height * 0.65f,
                center = Offset(size.width * 0.85f, size.height * 0.15f)
            )
            drawCircle(
                color = RealAmber.copy(alpha = 0.06f),
                radius = size.height * 0.55f,
                center = Offset(size.width * 0.12f, size.height * 0.85f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("map_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = MistText)
                    }
                    Column {
                        Text(
                            text = "CHAPTER MAP",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MistText
                        )
                        Text(
                            text = "7 Realms • ${progressMap.values.count { it.completed && it.mode == "CAMPAIGN" }}/${campaignLevels.size} Harmonized",
                            style = MaterialTheme.typography.labelSmall,
                            color = MistTextMuted
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = VoidSurface,
                    modifier = Modifier.border(1.dp, RiftCyan.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Diamond, contentDescription = null, tint = RiftCyan, modifier = Modifier.size(16.dp))
                        Text(text = "$shardBalance", style = MaterialTheme.typography.labelMedium, color = MistText)
                    }
                }
            }

            // Horizontal scrollable Campaign Node Cards
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(campaignLevels, key = { it.id }) { level ->
                    val prog = progressMap[level.id]
                    val realAccent = ThemePalettes.paletteFor(level.theme, Dimension.REAL).accentPrimary
                    val shadowAccent = ThemePalettes.paletteFor(level.theme, Dimension.SHADOW).accentPrimary
                    CampaignLevelNode(
                        level = level,
                        progress = prog,
                        realAccent = realAccent,
                        shadowAccent = shadowAccent,
                        onPlay = { onSelectCampaignLevel(level.levelNumber) },
                        onTimeTrial = { onLaunchTimeTrial(level.levelNumber) }
                    )
                }
            }

            // Bottom procedural tiers & daily rift strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = VoidSurface,
                    modifier = Modifier
                        .weight(1.2f)
                        .height(58.dp)
                        .border(1.dp, RiftViolet.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onLaunchDaily)
                        .testTag("map_daily_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = RiftViolet, modifier = Modifier.size(22.dp))
                        Column {
                            Text(ProceduralLevelGenerator.dailyChallengeLabel(), style = MaterialTheme.typography.labelLarge, color = MistText)
                            Text("Seed #${ProceduralLevelGenerator.dailySeedForToday() % 100000}", style = MaterialTheme.typography.labelSmall, color = MistTextMuted)
                        }
                    }
                }

                val tiers = listOf(1 to "1–10", 15 to "11–20", 25 to "21–40", 45 to "41–60", 70 to "61–100", 105 to "101+")
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = VoidSurface,
                    modifier = Modifier
                        .weight(2.4f)
                        .height(58.dp)
                        .border(1.dp, RiftCyan.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.AllInclusive, contentDescription = null, tint = RiftCyan, modifier = Modifier.size(20.dp))
                        Text("Procedural", style = MaterialTheme.typography.labelMedium, color = RiftCyan)
                        Spacer(modifier = Modifier.width(2.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(tiers) { (startNum, label) ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = VoidObsidian,
                                    modifier = Modifier
                                        .height(40.dp)
                                        .border(1.dp, RiftBorder, RoundedCornerShape(10.dp))
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onLaunchInfiniteTier(startNum) }
                                        .testTag("tier_btn_$startNum")
                                ) {
                                    Box(modifier = Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                                        Text(label, style = MaterialTheme.typography.labelSmall, color = MistText)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CampaignLevelNode(
    level: LevelDefinition,
    progress: LevelProgressEntity?,
    realAccent: Color,
    shadowAccent: Color,
    onPlay: () -> Unit,
    onTimeTrial: () -> Unit
) {
    val stars = progress?.stars ?: 0
    val completed = progress?.completed == true
    val backdropRes = ThemePalettes.paletteFor(level.theme, Dimension.REAL).backdropResId
    val placeholder = if (LocalInspectionMode.current) painterResource(backdropRes) else null

    Box(
        modifier = Modifier
            .width(196.dp)
            .height(216.dp)
            .clip(RoundedCornerShape(20.dp))
            .border(
                width = if (completed) 1.8.dp else 1.2.dp,
                brush = Brush.linearGradient(listOf(realAccent.copy(alpha = 0.85f), shadowAccent.copy(alpha = 0.85f))),
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onPlay)
            .testTag("campaign_level_${level.levelNumber}")
    ) {
        AsyncImage(
            model = backdropRes,
            contentDescription = level.theme.displayName,
            placeholder = placeholder,
            error = placeholder,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            VoidObsidian.copy(alpha = 0.45f),
                            VoidObsidian.copy(alpha = 0.72f),
                            VoidObsidian.copy(alpha = 0.90f)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(realAccent, shadowAccent))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${level.levelNumber}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = VoidObsidian
                    )
                }

                // 3-star display
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (i in 1..3) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = if (i <= stars) RealAmber else MistTextMuted.copy(alpha = 0.28f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Column {
                Text(
                    text = level.theme.displayName.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = shadowAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = level.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MistText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                val bestText = if (progress != null && progress.bestTimeSec > 0f) {
                    String.format(Locale.US, "Best %.1fs • %d/%d", progress.bestTimeSec, progress.bestCollectibles, level.collectibles.size)
                } else {
                    String.format(Locale.US, "Par %.0fs • %d Shards", level.parTimeSec, level.collectibles.size)
                }
                Text(text = bestText, style = MaterialTheme.typography.labelSmall, color = MistTextMuted)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = VoidObsidian,
                    modifier = Modifier
                        .size(width = 48.dp, height = 38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onTimeTrial)
                        .testTag("trial_level_${level.levelNumber}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Timer, contentDescription = "Time Trial", tint = Color(0xFF3EE0A5), modifier = Modifier.size(18.dp))
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (completed) shadowAccent else realAccent,
                    modifier = Modifier.height(38.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = VoidObsidian, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (completed) "Replay" else "Play",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = VoidObsidian
                        )
                    }
                }
            }
        }
    }
}
