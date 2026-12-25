package com.example.core

import androidx.compose.ui.graphics.Color

object GameCatalog {
    val skins = listOf(
        SkinDefinition(
            id = "classic",
            name = "Drifter",
            subtitle = "The original traveler & shadow echo",
            unlockRule = "Unlocked",
            costShards = 0,
            realBody = Color(0xFF1A2024),
            realCloak = Color(0xFFD98E34),
            realGlow = Color(0xFFFFD275),
            shadowBody = Color(0xFFCEF8FF),
            shadowCloak = Color(0xFF7E5CFF),
            shadowGlow = Color(0xFF3CEAFF)
        ),
        SkinDefinition(
            id = "solstice",
            name = "Solstice Monk",
            subtitle = "Gilded robe carved from temple stone",
            unlockRule = "12 Shards",
            costShards = 12,
            realBody = Color(0xFF332111),
            realCloak = Color(0xFFFFC145),
            realGlow = Color(0xFFFFE6A3),
            shadowBody = Color(0xFFFFF1D6),
            shadowCloak = Color(0xFFFF6E4A),
            shadowGlow = Color(0xFFFFB240)
        ),
        SkinDefinition(
            id = "astral",
            name = "Astral Twin",
            subtitle = "Starlight woven between parallel skies",
            unlockRule = "24 Shards",
            costShards = 24,
            realBody = Color(0xFF14213D),
            realCloak = Color(0xFF38BDF8),
            realGlow = Color(0xFFBAE6FD),
            shadowBody = Color(0xFFE0E7FF),
            shadowCloak = Color(0xFF6366F1),
            shadowGlow = Color(0xFF818CF8)
        ),
        SkinDefinition(
            id = "prism",
            name = "Prism Vessel",
            subtitle = "Refracted silhouette from Crystal Caverns",
            unlockRule = "36 Shards",
            costShards = 36,
            realBody = Color(0xFF102A2E),
            realCloak = Color(0xFF2DD4BF),
            realGlow = Color(0xFF99F6E4),
            shadowBody = Color(0xFFFCE7F3),
            shadowCloak = Color(0xFFEC4899),
            shadowGlow = Color(0xFFF472B6)
        ),
        SkinDefinition(
            id = "monarch",
            name = "Void Monarch",
            subtitle = "Crowned ruler of the Shadow Kingdom",
            unlockRule = "50 Shards",
            costShards = 50,
            realBody = Color(0xFF1A1026),
            realCloak = Color(0xFFA855F7),
            realGlow = Color(0xFFE9D5FF),
            shadowBody = Color(0xFFFAF5FF),
            shadowCloak = Color(0xFF7C3AED),
            shadowGlow = Color(0xFFC084FC)
        ),
        SkinDefinition(
            id = "quantum",
            name = "Quantum Echo",
            subtitle = "Phase-shifted entity beyond time",
            unlockRule = "75 Shards",
            costShards = 75,
            realBody = Color(0xFF0A1220),
            realCloak = Color(0xFF10B981),
            realGlow = Color(0xFF6EE7B7),
            shadowBody = Color(0xFFFFFFFF),
            shadowCloak = Color(0xFF00F5FF),
            shadowGlow = Color(0xFF00F5FF)
        )
    )

    val achievements = listOf(
        AchievementDef("first_step", "First Rift", "Complete your first level across both worlds.", 5, "portal"),
        AchievementDef("switcher_25", "Phase Walker", "Switch dimensions 25 times.", 8, "swap"),
        AchievementDef("flawless", "Unbroken", "Finish a level with zero fractures.", 10, "shield"),
        AchievementDef("speedrunner", "Between Seconds", "Beat par time on any level.", 10, "bolt"),
        AchievementDef("campaign_5", "Forest Guide", "Complete 5 Campaign chapters.", 12, "map"),
        AchievementDef("campaign_10", "Twin Harmonist", "Complete all 10 handcrafted Campaign levels.", 25, "crown"),
        AchievementDef("infinite_3", "Beyond the Map", "Clear 3 Infinite procedural levels.", 12, "infinity"),
        AchievementDef("daily_clear", "Daily Resonance", "Complete a Daily Rift challenge.", 15, "calendar"),
        AchievementDef("collector_15", "Shard Hunter", "Gather 15 dimensional shards.", 15, "diamond"),
        AchievementDef("stars_15", "Constellation", "Earn 15 total stars.", 20, "star"),
        AchievementDef("time_trial_win", "Chrono Master", "Finish a Time Trial under par.", 15, "timer"),
        AchievementDef("skin_unlock", "New Vessel", "Unlock your first alternate vessel skin.", 8, "palette")
    )

    val dailyRewards = listOf(
        DailyRewardDef(1, "Amber Spark", 5),
        DailyRewardDef(2, "Echo Fragment", 8),
        DailyRewardDef(3, "Rift Prism", 10),
        DailyRewardDef(4, "Twin Relic", 12),
        DailyRewardDef(5, "Astral Shard", 15),
        DailyRewardDef(6, "Void Cache", 20),
        DailyRewardDef(7, "Crown of Echoes", 30, skinUnlockId = "solstice")
    )

    fun skinById(id: String): SkinDefinition =
        skins.firstOrNull { it.id == id } ?: skins.first()
}
