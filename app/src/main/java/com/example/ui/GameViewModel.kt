package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ControlSettings
import com.example.core.GameMode
import com.example.core.GameSnapshot
import com.example.core.InputState
import com.example.core.LevelCompletionResult
import com.example.core.LevelDefinition
import com.example.data.AppDatabase
import com.example.data.LevelProgressEntity
import com.example.data.PlayerProfileEntity
import com.example.data.ProgressRepository
import com.example.engine.GameEngine
import com.example.engine.SoundEffect
import com.example.engine.SoundEngine
import com.example.engine.SoundScene
import com.example.level.HandcraftedCampaign
import com.example.level.ProceduralLevelGenerator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

enum class AppScreen {
    TITLE,
    CHAPTER_MAP,
    PLAYING
}

enum class ModalOverlay {
    NONE,
    PAUSE,
    VICTORY,
    SKINS,
    ACHIEVEMENTS,
    REWARDS,
    SETTINGS
}

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    val repository = ProgressRepository(database.progressDao())
    val soundEngine = SoundEngine()

    private val _hapticPulse = MutableStateFlow(0L to false)
    val hapticPulse: StateFlow<Pair<Long, Boolean>> = _hapticPulse.asStateFlow()

    val engine = GameEngine(
        soundEngine = soundEngine,
        onHapticTick = { strong ->
            if (currentSettings.hapticsEnabled) {
                _hapticPulse.value = System.nanoTime() to strong
            }
        }
    )

    val profileState: StateFlow<PlayerProfileEntity> = repository.profileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayerProfileEntity())

    val levelProgressMap: StateFlow<Map<String, LevelProgressEntity>> = repository.levelProgressFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val _currentScreen = MutableStateFlow(AppScreen.TITLE)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _activeModal = MutableStateFlow(ModalOverlay.NONE)
    val activeModal: StateFlow<ModalOverlay> = _activeModal.asStateFlow()

    private val _snapshot = MutableStateFlow<GameSnapshot?>(null)
    val snapshot: StateFlow<GameSnapshot?> = _snapshot.asStateFlow()

    private val _lastVictory = MutableStateFlow<LevelCompletionResult?>(null)
    val lastVictory: StateFlow<LevelCompletionResult?> = _lastVictory.asStateFlow()

    private var currentLevel: LevelDefinition = HandcraftedCampaign.levels.first()
    private var currentMode: GameMode = GameMode.CAMPAIGN
    private var infiniteLevelCursor: Int = 1
    private var infiniteSeedBase: Long = 20261224L
    private var currentSettings: ControlSettings = ControlSettings()

    // Live input state written by multi-touch controls and consumed per frame by engine
    @Volatile private var moveLeft = false
    @Volatile private var moveRight = false
    @Volatile private var jumpHeld = false
    private val jumpJustPressed = AtomicBoolean(false)
    private val interactJustPressed = AtomicBoolean(false)
    private val switchJustPressed = AtomicBoolean(false)

    @Volatile private var viewportWidthWorld = 960f
    @Volatile private var viewportHeightWorld = 540f

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
            repository.profileFlow.collect { profile ->
                currentSettings = repository.toControlSettings(profile)
                soundEngine.sfxEnabled = currentSettings.sfxEnabled
                soundEngine.musicEnabled = currentSettings.musicEnabled
            }
        }
        viewModelScope.launch {
            repository.levelProgressFlow.collect { map ->
                if (map.isNotEmpty()) {
                    repository.evaluateAggregateAchievements(map)
                }
            }
        }
        soundEngine.setScene(SoundScene.TITLE)
        soundEngine.start()
    }

    fun setViewportWorldSize(width: Float, height: Float) {
        viewportWidthWorld = width.coerceAtLeast(320f)
        viewportHeightWorld = height.coerceAtLeast(240f)
    }

    fun onMoveLeftChanged(held: Boolean) {
        moveLeft = held
    }

    fun onMoveRightChanged(held: Boolean) {
        moveRight = held
    }

    fun onJumpHeldChanged(held: Boolean) {
        if (held && !jumpHeld) {
            jumpJustPressed.set(true)
        }
        jumpHeld = held
    }

    fun onSwitchDimensionPressed() {
        switchJustPressed.set(true)
    }

    fun onInteractPressed() {
        interactJustPressed.set(true)
    }

    fun toggleEchoVision() {
        engine.toggleEchoVision()
    }

    fun toggleTwinAnchor() {
        engine.toggleTwinLinkMode()
    }

    fun tickFrame(dt: Float) {
        if (_currentScreen.value != AppScreen.PLAYING || _activeModal.value != ModalOverlay.NONE) return
        val input = InputState(
            left = moveLeft,
            right = moveRight,
            jumpHeld = jumpHeld,
            jumpJustPressed = jumpJustPressed.getAndSet(false),
            interactJustPressed = interactJustPressed.getAndSet(false),
            switchJustPressed = switchJustPressed.getAndSet(false)
        )
        val snap = engine.step(dt, input, viewportWidthWorld, viewportHeightWorld)
        if (snap != null) {
            _snapshot.value = snap
        }
    }

    fun playNextUnfinishedCampaign() {
        soundEngine.play(SoundEffect.UI_TAP)
        val map = levelProgressMap.value
        val next = HandcraftedCampaign.levels.firstOrNull { map[it.id]?.completed != true }
            ?: HandcraftedCampaign.levels.first()
        startLevel(next, GameMode.CAMPAIGN)
    }

    fun startCampaignLevel(levelNumber: Int) {
        soundEngine.play(SoundEffect.UI_TAP)
        val lvl = HandcraftedCampaign.getLevel(levelNumber) ?: HandcraftedCampaign.levels.first()
        startLevel(lvl, GameMode.CAMPAIGN)
    }

    fun startInfiniteMode(startAtLevel: Int = infiniteLevelCursor) {
        soundEngine.play(SoundEffect.UI_TAP)
        infiniteLevelCursor = startAtLevel.coerceAtLeast(1)
        val seed = infiniteSeedBase + infiniteLevelCursor * 104729L
        val lvl = ProceduralLevelGenerator.generateLevel(infiniteLevelCursor, seed, idPrefix = "inf")
        startLevel(lvl, GameMode.INFINITE)
    }

    fun startDailyChallenge() {
        soundEngine.play(SoundEffect.UI_TAP)
        val seed = ProceduralLevelGenerator.dailySeedForToday()
        val lvl = ProceduralLevelGenerator.generateLevel(
            levelNumber = 24,
            seed = seed,
            idPrefix = "daily",
            customTitle = ProceduralLevelGenerator.dailyChallengeLabel()
        )
        startLevel(lvl, GameMode.DAILY)
    }

    fun startTimeTrial(levelNumber: Int = 1) {
        soundEngine.play(SoundEffect.UI_TAP)
        val lvl = HandcraftedCampaign.getLevel(levelNumber) ?: HandcraftedCampaign.levels.first()
        startLevel(lvl.copy(id = "trial_${lvl.levelNumber}"), GameMode.TIME_TRIAL)
    }

    private fun startLevel(level: LevelDefinition, mode: GameMode) {
        currentLevel = level
        currentMode = mode
        moveLeft = false
        moveRight = false
        jumpHeld = false
        jumpJustPressed.set(false)
        interactJustPressed.set(false)
        switchJustPressed.set(false)

        engine.loadLevel(
            newLevel = level,
            newMode = mode,
            echoDefault = currentSettings.echoVisionDefault,
            onVictory = { handleVictory() },
            onDimensionSwitch = {
                viewModelScope.launch { repository.recordDimensionSwitch() }
            }
        )
        _activeModal.value = ModalOverlay.NONE
        _currentScreen.value = AppScreen.PLAYING
        soundEngine.setScene(SoundScene.PLAYING)
        soundEngine.setDucked(false)
        // Produce immediate first frame snapshot
        _snapshot.value = engine.step(0f, InputState(), viewportWidthWorld, viewportHeightWorld)
    }

    private fun handleVictory() {
        val snap = engine.step(0f, InputState(), viewportWidthWorld, viewportHeightWorld) ?: return
        viewModelScope.launch {
            val result = repository.recordLevelCompletion(
                level = currentLevel,
                mode = currentMode,
                elapsedTimeSec = snap.elapsedTimeSec,
                deaths = snap.deaths,
                collectedShards = snap.collectedIds.size,
                dimensionSwitches = snap.dimensionSwitchCount
            )
            _lastVictory.value = result
            _activeModal.value = ModalOverlay.VICTORY
            soundEngine.setDucked(true)
        }
    }

    fun proceedToNextLevel() {
        soundEngine.play(SoundEffect.UI_TAP)
        when (currentMode) {
            GameMode.CAMPAIGN -> {
                val nextNum = currentLevel.levelNumber + 1
                if (nextNum <= HandcraftedCampaign.levels.size) {
                    startCampaignLevel(nextNum)
                } else {
                    startInfiniteMode(11)
                }
            }
            GameMode.INFINITE -> {
                startInfiniteMode(infiniteLevelCursor + 1)
            }
            GameMode.DAILY -> {
                startInfiniteMode(infiniteLevelCursor)
            }
            GameMode.TIME_TRIAL -> {
                val nextNum = (currentLevel.levelNumber % HandcraftedCampaign.levels.size) + 1
                startTimeTrial(nextNum)
            }
        }
    }

    fun restartCurrentLevel() {
        soundEngine.play(SoundEffect.UI_TAP)
        _activeModal.value = ModalOverlay.NONE
        engine.restartLevel(currentSettings.echoVisionDefault)
        _snapshot.value = engine.step(0f, InputState(), viewportWidthWorld, viewportHeightWorld)
    }

    fun openScreen(screen: AppScreen) {
        soundEngine.play(SoundEffect.UI_TAP)
        _activeModal.value = ModalOverlay.NONE
        _currentScreen.value = screen
        soundEngine.setScene(
            when (screen) {
                AppScreen.TITLE -> SoundScene.TITLE
                AppScreen.CHAPTER_MAP -> SoundScene.MAP
                AppScreen.PLAYING -> SoundScene.PLAYING
            }
        )
        soundEngine.setDucked(false)
    }

    fun openModal(modal: ModalOverlay) {
        soundEngine.play(SoundEffect.UI_TAP)
        _activeModal.value = modal
        soundEngine.setDucked(modal == ModalOverlay.PAUSE || modal == ModalOverlay.VICTORY)
    }

    fun closeModal() {
        soundEngine.play(SoundEffect.UI_TAP)
        _activeModal.value = ModalOverlay.NONE
        soundEngine.setDucked(false)
    }

    fun selectOrBuySkin(skinId: String) {
        soundEngine.play(SoundEffect.UI_TAP)
        viewModelScope.launch {
            repository.unlockOrEquipSkin(skinId)
        }
    }

    fun claimDailyReward() {
        viewModelScope.launch {
            if (repository.claimDailyReward()) {
                soundEngine.play(SoundEffect.VICTORY)
            }
        }
    }

    fun updateSettings(newSettings: ControlSettings) {
        currentSettings = newSettings
        soundEngine.sfxEnabled = newSettings.sfxEnabled
        soundEngine.musicEnabled = newSettings.musicEnabled
        viewModelScope.launch {
            repository.saveSettings(newSettings)
        }
    }

    fun toggleQuickAudio() {
        val nextEnabled = !(currentSettings.musicEnabled || currentSettings.sfxEnabled)
        updateSettings(currentSettings.copy(musicEnabled = nextEnabled, sfxEnabled = nextEnabled))
        if (nextEnabled) {
            soundEngine.play(SoundEffect.UI_TAP)
        }
    }

    fun onAppPaused() {
        soundEngine.setPaused(true)
    }

    fun onAppResumed() {
        soundEngine.setPaused(false)
    }

    fun isDailyClaimable(profile: PlayerProfileEntity): Boolean =
        repository.isDailyClaimable(profile)

    override fun onCleared() {
        super.onCleared()
        soundEngine.stop()
    }
}
