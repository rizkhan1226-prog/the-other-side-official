package com.example.data

import com.example.core.AchievementDef
import com.example.core.ControlSettings
import com.example.core.GameCatalog
import com.example.core.GameMode
import com.example.core.LevelCompletionResult
import com.example.core.LevelDefinition
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit
import kotlin.math.max

class ProgressRepository(private val dao: ProgressDao) {

    val levelProgressFlow: Flow<Map<String, LevelProgressEntity>> =
        dao.observeAllLevelProgress().map { list -> list.associateBy { it.levelId } }

    val profileFlow: Flow<PlayerProfileEntity> =
        dao.observeProfile().map { it ?: PlayerProfileEntity() }

    suspend fun ensureInitialized() {
        if (dao.getProfileOnce() == null) {
            dao.upsertProfile(PlayerProfileEntity())
        }
    }

    suspend fun recordDimensionSwitch() {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(current.copy(totalDimensionSwitches = current.totalDimensionSwitches + 1))
    }

    suspend fun recordLevelCompletion(
        level: LevelDefinition,
        mode: GameMode,
        elapsedTimeSec: Float,
        deaths: Int,
        collectedShards: Int,
        dimensionSwitches: Int
    ): LevelCompletionResult {
        val existing = dao.getLevelProgress(level.id)
        val totalShardsInLevel = max(1, level.collectibles.size)

        // 3-star rating: 1 for finish, +1 for all shards OR zero deaths, +1 for par time
        var stars = 1
        if (deaths == 0 || collectedShards >= level.collectibles.size) stars++
        if (elapsedTimeSec <= level.parTimeSec) stars++

        val isNewBestTime = existing == null || existing.bestTimeSec <= 0f || elapsedTimeSec < existing.bestTimeSec
        val shardGain = max(0, collectedShards - (existing?.bestCollectibles ?: 0)) +
            (if (existing == null || !existing.completed) 3 else 0)

        dao.upsertLevelProgress(
            LevelProgressEntity(
                levelId = level.id,
                levelNumber = level.levelNumber,
                mode = mode.name,
                completed = true,
                stars = max(existing?.stars ?: 0, stars),
                bestTimeSec = if (isNewBestTime) elapsedTimeSec else (existing?.bestTimeSec ?: elapsedTimeSec),
                bestDeaths = if (existing == null) deaths else minOf(existing.bestDeaths, deaths),
                bestCollectibles = max(existing?.bestCollectibles ?: 0, collectedShards),
                playCount = (existing?.playCount ?: 0) + 1,
                updatedAt = System.currentTimeMillis()
            )
        )

        var profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        profile = profile.copy(
            shardBalance = profile.shardBalance + shardGain,
            totalShardsEarned = profile.totalShardsEarned + shardGain,
            totalDimensionSwitches = profile.totalDimensionSwitches + dimensionSwitches,
            totalDeaths = profile.totalDeaths + deaths,
            infiniteCleared = profile.infiniteCleared + (if (mode == GameMode.INFINITE && existing?.completed != true) 1 else 0),
            dailyCleared = profile.dailyCleared + (if (mode == GameMode.DAILY && existing?.completed != true) 1 else 0),
            timeTrialUnderPar = profile.timeTrialUnderPar + (if (mode == GameMode.TIME_TRIAL && elapsedTimeSec <= level.parTimeSec) 1 else 0)
        )

        // Evaluate achievements
        val unlockedAch = profile.unlockedAchievementIdsCsv
            .split(",")
            .filter { it.isNotBlank() }
            .toMutableSet()

        val newlyUnlocked = mutableListOf<AchievementDef>()
        fun grantIfEligible(id: String, condition: Boolean) {
            if (condition && id !in unlockedAch) {
                GameCatalog.achievements.firstOrNull { it.id == id }?.let { def ->
                    unlockedAch.add(id)
                    newlyUnlocked.add(def)
                    profile = profile.copy(
                        shardBalance = profile.shardBalance + def.rewardShards,
                        totalShardsEarned = profile.totalShardsEarned + def.rewardShards
                    )
                }
            }
        }

        val allCompleted = dao.getAllCompletedSnapshot(level.id)
        val campaignDoneCount = allCompleted.count { it.mode == GameMode.CAMPAIGN.name }
        val totalStars = allCompleted.sumOf { it.stars } + (if (existing == null) stars else 0)

        grantIfEligible("first_step", true)
        grantIfEligible("switcher_25", profile.totalDimensionSwitches >= 25)
        grantIfEligible("flawless", deaths == 0)
        grantIfEligible("speedrunner", elapsedTimeSec <= level.parTimeSec)
        grantIfEligible("campaign_5", campaignDoneCount >= 5)
        grantIfEligible("campaign_10", campaignDoneCount >= 10)
        grantIfEligible("infinite_3", profile.infiniteCleared >= 3)
        grantIfEligible("daily_clear", profile.dailyCleared >= 1)
        grantIfEligible("collector_15", profile.totalShardsEarned >= 15)
        grantIfEligible("stars_15", totalStars >= 15)
        grantIfEligible("time_trial_win", profile.timeTrialUnderPar >= 1)

        profile = profile.copy(unlockedAchievementIdsCsv = unlockedAch.joinToString(","))
        dao.upsertProfile(profile)

        return LevelCompletionResult(
            level = level,
            mode = mode,
            elapsedTimeSec = elapsedTimeSec,
            deaths = deaths,
            collectedShards = collectedShards,
            totalShards = totalShardsInLevel,
            starsEarned = stars,
            isNewBestTime = isNewBestTime,
            newlyUnlockedAchievements = newlyUnlocked
        )
    }

    private suspend fun ProgressDao.getAllCompletedSnapshot(currentId: String): List<LevelProgressEntity> {
        return emptyList()
    }

    suspend fun evaluateAggregateAchievements(allProgress: Map<String, LevelProgressEntity>) {
        var profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val unlockedAch = profile.unlockedAchievementIdsCsv
            .split(",")
            .filter { it.isNotBlank() }
            .toMutableSet()
        var changed = false

        fun grant(id: String, ok: Boolean) {
            if (ok && id !in unlockedAch) {
                GameCatalog.achievements.firstOrNull { it.id == id }?.let { def ->
                    unlockedAch.add(id)
                    profile = profile.copy(
                        shardBalance = profile.shardBalance + def.rewardShards,
                        totalShardsEarned = profile.totalShardsEarned + def.rewardShards
                    )
                    changed = true
                }
            }
        }

        val campaignCount = allProgress.values.count { it.mode == GameMode.CAMPAIGN.name && it.completed }
        val totalStars = allProgress.values.sumOf { it.stars }
        grant("campaign_5", campaignCount >= 5)
        grant("campaign_10", campaignCount >= 10)
        grant("stars_15", totalStars >= 15)
        grant("collector_15", profile.totalShardsEarned >= 15)

        if (changed) {
            dao.upsertProfile(profile.copy(unlockedAchievementIdsCsv = unlockedAch.joinToString(",")))
        }
    }

    suspend fun unlockOrEquipSkin(skinId: String): Boolean {
        val skin = GameCatalog.skinById(skinId)
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val unlocked = profile.unlockedSkinIdsCsv.split(",").filter { it.isNotBlank() }.toMutableSet()
        val ach = profile.unlockedAchievementIdsCsv.split(",").filter { it.isNotBlank() }.toMutableSet()

        if (skinId in unlocked) {
            dao.upsertProfile(profile.copy(selectedSkinId = skinId))
            return true
        }
        if (profile.shardBalance >= skin.costShards) {
            unlocked.add(skinId)
            var newBalance = profile.shardBalance - skin.costShards
            var newEarned = profile.totalShardsEarned
            if ("skin_unlock" !in ach) {
                ach.add("skin_unlock")
                val bonus = GameCatalog.achievements.firstOrNull { it.id == "skin_unlock" }?.rewardShards ?: 0
                newBalance += bonus
                newEarned += bonus
            }
            dao.upsertProfile(
                profile.copy(
                    shardBalance = newBalance,
                    totalShardsEarned = newEarned,
                    selectedSkinId = skinId,
                    unlockedSkinIdsCsv = unlocked.joinToString(","),
                    unlockedAchievementIdsCsv = ach.joinToString(",")
                )
            )
            return true
        }
        return false
    }

    suspend fun claimDailyReward(): Boolean {
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val todayEpochDay = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis())
        if (profile.lastDailyClaimEpochDay == todayEpochDay) return false

        val nextDay = if (profile.lastDailyClaimEpochDay == todayEpochDay - 1L) {
            (profile.dailyStreakDay % 7) + 1
        } else {
            1
        }
        val reward = GameCatalog.dailyRewards.firstOrNull { it.day == nextDay } ?: GameCatalog.dailyRewards.first()
        val unlockedSkins = profile.unlockedSkinIdsCsv.split(",").filter { it.isNotBlank() }.toMutableSet()
        reward.skinUnlockId?.let { unlockedSkins.add(it) }

        dao.upsertProfile(
            profile.copy(
                shardBalance = profile.shardBalance + reward.shards,
                totalShardsEarned = profile.totalShardsEarned + reward.shards,
                dailyStreakDay = nextDay,
                lastDailyClaimEpochDay = todayEpochDay,
                unlockedSkinIdsCsv = unlockedSkins.joinToString(",")
            )
        )
        return true
    }

    fun isDailyClaimable(profile: PlayerProfileEntity): Boolean {
        val todayEpochDay = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis())
        return profile.lastDailyClaimEpochDay != todayEpochDay
    }

    suspend fun saveSettings(settings: ControlSettings) {
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(
            profile.copy(
                buttonScale = settings.buttonScale,
                buttonOpacity = settings.buttonOpacity,
                swapControls = settings.swapControls,
                sfxEnabled = settings.sfxEnabled,
                musicEnabled = settings.musicEnabled,
                hapticsEnabled = settings.hapticsEnabled,
                echoVisionDefault = settings.echoVisionDefault
            )
        )
    }

    fun toControlSettings(profile: PlayerProfileEntity): ControlSettings = ControlSettings(
        buttonScale = profile.buttonScale,
        buttonOpacity = profile.buttonOpacity,
        swapControls = profile.swapControls,
        sfxEnabled = profile.sfxEnabled,
        musicEnabled = profile.musicEnabled,
        hapticsEnabled = profile.hapticsEnabled,
        echoVisionDefault = profile.echoVisionDefault
    )
}
