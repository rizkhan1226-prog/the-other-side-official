package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "level_progress")
data class LevelProgressEntity(
    @PrimaryKey val levelId: String,
    val levelNumber: Int,
    val mode: String,
    val completed: Boolean = false,
    val stars: Int = 0,
    val bestTimeSec: Float = 0f,
    val bestDeaths: Int = 0,
    val bestCollectibles: Int = 0,
    val playCount: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val shardBalance: Int = 10,
    val totalShardsEarned: Int = 10,
    val totalDimensionSwitches: Int = 0,
    val totalDeaths: Int = 0,
    val infiniteCleared: Int = 0,
    val dailyCleared: Int = 0,
    val timeTrialUnderPar: Int = 0,
    val selectedSkinId: String = "classic",
    val unlockedSkinIdsCsv: String = "classic",
    val unlockedAchievementIdsCsv: String = "",
    val dailyStreakDay: Int = 0,
    val lastDailyClaimEpochDay: Long = -1L,
    val buttonScale: Float = 1.0f,
    val buttonOpacity: Float = 0.85f,
    val swapControls: Boolean = false,
    val sfxEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val echoVisionDefault: Boolean = true
)
