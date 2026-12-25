package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.GameCatalog
import com.example.level.HandcraftedCampaign
import com.example.ui.AppScreen
import com.example.ui.GameViewModel
import com.example.ui.ModalOverlay
import com.example.ui.screens.AchievementsOverlay
import com.example.ui.screens.ChapterMapScreen
import com.example.ui.screens.DailyRewardsOverlay
import com.example.ui.screens.GameScreen
import com.example.ui.screens.PauseOverlay
import com.example.ui.screens.SettingsOverlay
import com.example.ui.screens.SkinsOverlay
import com.example.ui.screens.TitleScreen
import com.example.ui.screens.VictoryOverlay
import com.example.ui.theme.TheOtherSideTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Immersive game mode bars that reappear with edge swipe
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.statusBars())
        }

        setContent {
            TheOtherSideTheme {
                val vm: GameViewModel = viewModel()
                val screen by vm.currentScreen.collectAsStateWithLifecycle()
                val modal by vm.activeModal.collectAsStateWithLifecycle()
                val profile by vm.profileState.collectAsStateWithLifecycle()
                val progressMap by vm.levelProgressMap.collectAsStateWithLifecycle()
                val snapshot by vm.snapshot.collectAsStateWithLifecycle()
                val lastVictory by vm.lastVictory.collectAsStateWithLifecycle()
                val hapticPulse by vm.hapticPulse.collectAsStateWithLifecycle()

                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner, vm) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_PAUSE -> vm.onAppPaused()
                            Lifecycle.Event.ON_RESUME -> vm.onAppResumed()
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                val haptic = LocalHapticFeedback.current
                LaunchedEffect(hapticPulse) {
                    if (hapticPulse.first > 0L) {
                        haptic.performHapticFeedback(
                            if (hapticPulse.second) HapticFeedbackType.LongPress
                            else HapticFeedbackType.TextHandleMove
                        )
                    }
                }

                // 60Hz+ game loop synced to display refresh via withFrameNanos
                LaunchedEffect(screen, modal) {
                    if (screen == AppScreen.PLAYING && modal == ModalOverlay.NONE) {
                        var lastNanos = 0L
                        while (true) {
                            withFrameNanos { nowNanos ->
                                if (lastNanos != 0L) {
                                    val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                                    vm.tickFrame(dt)
                                }
                                lastNanos = nowNanos
                            }
                        }
                    }
                }

                val settings = vm.repository.toControlSettings(profile)
                val activeSkin = GameCatalog.skinById(profile.selectedSkinId)
                val unlockedSkins = profile.unlockedSkinIdsCsv.split(",").filter { it.isNotBlank() }.toSet()
                val unlockedAch = profile.unlockedAchievementIdsCsv.split(",").filter { it.isNotBlank() }.toSet()
                val totalStars = progressMap.values.filter { it.mode == "CAMPAIGN" }.sumOf { it.stars }

                Box(modifier = Modifier.fillMaxSize()) {
                    when (screen) {
                        AppScreen.TITLE -> {
                            TitleScreen(
                                shardBalance = profile.shardBalance,
                                totalStars = totalStars,
                                hasDailyReward = vm.isDailyClaimable(profile),
                                audioEnabled = settings.musicEnabled || settings.sfxEnabled,
                                onToggleAudio = vm::toggleQuickAudio,
                                onPlayCampaign = { vm.playNextUnfinishedCampaign() },
                                onOpenMap = { vm.openScreen(AppScreen.CHAPTER_MAP) },
                                onStartInfinite = { vm.startInfiniteMode() },
                                onStartDaily = { vm.startDailyChallenge() },
                                onStartTimeTrial = { vm.startTimeTrial(1) },
                                onOpenSkins = { vm.openModal(ModalOverlay.SKINS) },
                                onOpenAchievements = { vm.openModal(ModalOverlay.ACHIEVEMENTS) },
                                onOpenRewards = { vm.openModal(ModalOverlay.REWARDS) },
                                onOpenSettings = { vm.openModal(ModalOverlay.SETTINGS) }
                            )
                        }

                        AppScreen.CHAPTER_MAP -> {
                            ChapterMapScreen(
                                campaignLevels = HandcraftedCampaign.levels,
                                progressMap = progressMap,
                                shardBalance = profile.shardBalance,
                                onBack = { vm.openScreen(AppScreen.TITLE) },
                                onSelectCampaignLevel = { vm.startCampaignLevel(it) },
                                onLaunchInfiniteTier = { vm.startInfiniteMode(it) },
                                onLaunchDaily = { vm.startDailyChallenge() },
                                onLaunchTimeTrial = { vm.startTimeTrial(it) }
                            )
                        }

                        AppScreen.PLAYING -> {
                            snapshot?.let { snap ->
                                GameScreen(
                                    snapshot = snap,
                                    skin = activeSkin,
                                    settings = settings,
                                    onMoveLeftChanged = vm::onMoveLeftChanged,
                                    onMoveRightChanged = vm::onMoveRightChanged,
                                    onJumpHeldChanged = vm::onJumpHeldChanged,
                                    onSwitchDimension = vm::onSwitchDimensionPressed,
                                    onToggleAnchor = vm::toggleTwinAnchor,
                                    onInteract = vm::onInteractPressed,
                                    onToggleEcho = vm::toggleEchoVision,
                                    onRestart = vm::restartCurrentLevel,
                                    onPause = { vm.openModal(ModalOverlay.PAUSE) },
                                    onViewportChanged = vm::setViewportWorldSize
                                )
                            }
                        }
                    }

                    // Active Modal Overlays
                    when (modal) {
                        ModalOverlay.NONE -> Unit
                        ModalOverlay.PAUSE -> {
                            snapshot?.let { snap ->
                                PauseOverlay(
                                    levelTitle = snap.level.title,
                                    seed = snap.level.seed,
                                    onResume = { vm.closeModal() },
                                    onRestart = { vm.restartCurrentLevel() },
                                    onSettings = { vm.openModal(ModalOverlay.SETTINGS) },
                                    onExitToMap = { vm.openScreen(AppScreen.CHAPTER_MAP) }
                                )
                            }
                        }

                        ModalOverlay.VICTORY -> {
                            lastVictory?.let { result ->
                                VictoryOverlay(
                                    result = result,
                                    onNextLevel = { vm.proceedToNextLevel() },
                                    onReplay = { vm.restartCurrentLevel() },
                                    onExitToMap = { vm.openScreen(AppScreen.CHAPTER_MAP) }
                                )
                            }
                        }

                        ModalOverlay.SKINS -> {
                            SkinsOverlay(
                                shardBalance = profile.shardBalance,
                                selectedSkinId = profile.selectedSkinId,
                                unlockedSkinIds = unlockedSkins,
                                onSelectOrBuy = vm::selectOrBuySkin,
                                onClose = { vm.closeModal() }
                            )
                        }

                        ModalOverlay.ACHIEVEMENTS -> {
                            AchievementsOverlay(
                                unlockedIds = unlockedAch,
                                onClose = { vm.closeModal() }
                            )
                        }

                        ModalOverlay.REWARDS -> {
                            DailyRewardsOverlay(
                                streakDay = profile.dailyStreakDay,
                                canClaim = vm.isDailyClaimable(profile),
                                onClaim = vm::claimDailyReward,
                                onClose = { vm.closeModal() }
                            )
                        }

                        ModalOverlay.SETTINGS -> {
                            SettingsOverlay(
                                settings = settings,
                                onUpdate = vm::updateSettings,
                                onClose = {
                                    if (screen == AppScreen.PLAYING) vm.openModal(ModalOverlay.PAUSE)
                                    else vm.closeModal()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
