package com.example.core

import androidx.compose.ui.graphics.Color
import com.example.R

object ThemePalettes {
    fun paletteFor(theme: WorldTheme, dimension: Dimension): DimensionPalette {
        return when (theme) {
            WorldTheme.FORGOTTEN_FOREST -> if (dimension == Dimension.REAL) {
                DimensionPalette(
                    skyTop = Color(0xFF426A6F),
                    skyBottom = Color(0xFFEBD2A0),
                    horizonGlow = Color(0xFFFFD88F),
                    mistColor = Color(0x66D8DFC8),
                    platformFill = Color(0xFF283430),
                    platformEdge = Color(0xFF4E664F),
                    platformTopHighlight = Color(0xFF8EB86B),
                    movingPlatformAccent = Color(0xFFF5B64C),
                    accentPrimary = Color(0xFFF5B64C),
                    accentSecondary = Color(0xFF7FD99A),
                    hazardColor = Color(0xFFE85258),
                    silhouetteFar = Color(0xFF567670),
                    silhouetteMid = Color(0xFF2E4942),
                    ambientParticle = Color(0xFFFFE5A3),
                    characterBody = Color(0xFF1A2024),
                    characterCloak = Color(0xFFD98E34),
                    characterGlow = Color(0xFFFFD275),
                    godRayColor = Color(0x30FFE29C),
                    backdropResId = R.drawable.img_theme_forest,
                    isDark = false
                )
            } else {
                DimensionPalette(
                    skyTop = Color(0xFF070C1E),
                    skyBottom = Color(0xFF132645),
                    horizonGlow = Color(0xFF258AA6),
                    mistColor = Color(0x55226A85),
                    platformFill = Color(0xFF0C152B),
                    platformEdge = Color(0xFF2A5B7C),
                    platformTopHighlight = Color(0xFF42E8F5),
                    movingPlatformAccent = Color(0xFFA77BFF),
                    accentPrimary = Color(0xFF39E2F5),
                    accentSecondary = Color(0xFFA77BFF),
                    hazardColor = Color(0xFFFF4F8B),
                    silhouetteFar = Color(0xFF10203B),
                    silhouetteMid = Color(0xFF0A1428),
                    ambientParticle = Color(0xFF6EF5FF),
                    characterBody = Color(0xFFCEF8FF),
                    characterCloak = Color(0xFF7E5CFF),
                    characterGlow = Color(0xFF3CEAFF),
                    godRayColor = Color(0x1E3AE6FF),
                    backdropResId = R.drawable.img_theme_shadow,
                    isDark = true
                )
            }

            WorldTheme.ABANDONED_LAB -> if (dimension == Dimension.REAL) {
                DimensionPalette(
                    skyTop = Color(0xFF3D4B59),
                    skyBottom = Color(0xFFB5C4CC),
                    horizonGlow = Color(0xFFD6E4EA),
                    mistColor = Color(0x55BFD0D8),
                    platformFill = Color(0xFF28313A),
                    platformEdge = Color(0xFF5D6E7E),
                    platformTopHighlight = Color(0xFFE09145),
                    movingPlatformAccent = Color(0xFFFFB240),
                    accentPrimary = Color(0xFFF5A33D),
                    accentSecondary = Color(0xFF4AD2C5),
                    hazardColor = Color(0xFFFF4E42),
                    silhouetteFar = Color(0xFF4C5B69),
                    silhouetteMid = Color(0xFF313D48),
                    ambientParticle = Color(0xFFDCE8ED),
                    characterBody = Color(0xFF1E262E),
                    characterCloak = Color(0xFFE68A3E),
                    characterGlow = Color(0xFFFFC170),
                    godRayColor = Color(0x28D6EBF5),
                    backdropResId = R.drawable.img_theme_lab,
                    isDark = false
                )
            } else {
                DimensionPalette(
                    skyTop = Color(0xFF061017),
                    skyBottom = Color(0xFF0D2B34),
                    horizonGlow = Color(0xFF188C84),
                    mistColor = Color(0x55106B65),
                    platformFill = Color(0xFF0A1D24),
                    platformEdge = Color(0xFF1D7A75),
                    platformTopHighlight = Color(0xFF3DF5C8),
                    movingPlatformAccent = Color(0xFF49D6FF),
                    accentPrimary = Color(0xFF3DF5C8),
                    accentSecondary = Color(0xFF47B9FF),
                    hazardColor = Color(0xFFFF4D6D),
                    silhouetteFar = Color(0xFF0B252E),
                    silhouetteMid = Color(0xFF081920),
                    ambientParticle = Color(0xFF5BFFDA),
                    characterBody = Color(0xFFD8FFF7),
                    characterCloak = Color(0xFF14B8A6),
                    characterGlow = Color(0xFF3DF5C8),
                    godRayColor = Color(0x203DF5C8),
                    backdropResId = R.drawable.img_theme_lab,
                    isDark = true
                )
            }

            WorldTheme.SHADOW_KINGDOM -> if (dimension == Dimension.REAL) {
                DimensionPalette(
                    skyTop = Color(0xFF4A3D52),
                    skyBottom = Color(0xFFD8A89E),
                    horizonGlow = Color(0xFFF5BF9E),
                    mistColor = Color(0x55E2B7A8),
                    platformFill = Color(0xFF2D2532),
                    platformEdge = Color(0xFF6B566E),
                    platformTopHighlight = Color(0xFFF2B680),
                    movingPlatformAccent = Color(0xFFF59D6E),
                    accentPrimary = Color(0xFFF2B680),
                    accentSecondary = Color(0xFFD17CFF),
                    hazardColor = Color(0xFFFF4967),
                    silhouetteFar = Color(0xFF5C4B61),
                    silhouetteMid = Color(0xFF382C3D),
                    ambientParticle = Color(0xFFFFDCC2),
                    characterBody = Color(0xFF1D1821),
                    characterCloak = Color(0xFFC96B5D),
                    characterGlow = Color(0xFFFFC196),
                    godRayColor = Color(0x26FFC8A2),
                    backdropResId = R.drawable.img_theme_shadow,
                    isDark = false
                )
            } else {
                DimensionPalette(
                    skyTop = Color(0xFF0B0617),
                    skyBottom = Color(0xFF251242),
                    horizonGlow = Color(0xFF7B3DF5),
                    mistColor = Color(0x555E2CB8),
                    platformFill = Color(0xFF140B26),
                    platformEdge = Color(0xFF6332B8),
                    platformTopHighlight = Color(0xFFCC7AFF),
                    movingPlatformAccent = Color(0xFF4EEBFF),
                    accentPrimary = Color(0xFFCC7AFF),
                    accentSecondary = Color(0xFF49E8FF),
                    hazardColor = Color(0xFFFF386E),
                    silhouetteFar = Color(0xFF1D0E36),
                    silhouetteMid = Color(0xFF110821),
                    ambientParticle = Color(0xFFDFA3FF),
                    characterBody = Color(0xFFF3E6FF),
                    characterCloak = Color(0xFF9333EA),
                    characterGlow = Color(0xFFD98BFF),
                    godRayColor = Color(0x22B45CFF),
                    backdropResId = R.drawable.img_theme_shadow,
                    isDark = true
                )
            }

            WorldTheme.CRYSTAL_CAVERNS -> if (dimension == Dimension.REAL) {
                DimensionPalette(
                    skyTop = Color(0xFF2F5669),
                    skyBottom = Color(0xFFD4C1B6),
                    horizonGlow = Color(0xFFF5D8BA),
                    mistColor = Color(0x55C5ECE9),
                    platformFill = Color(0xFF223642),
                    platformEdge = Color(0xFF538294),
                    platformTopHighlight = Color(0xFF94F2E8),
                    movingPlatformAccent = Color(0xFFFFCB70),
                    accentPrimary = Color(0xFF6EECE0),
                    accentSecondary = Color(0xFFF5B65E),
                    hazardColor = Color(0xFFFF5975),
                    silhouetteFar = Color(0xFF3E6B7E),
                    silhouetteMid = Color(0xFF264552),
                    ambientParticle = Color(0xFFCCFFF9),
                    characterBody = Color(0xFF16242C),
                    characterCloak = Color(0xFF3CC4BA),
                    characterGlow = Color(0xFF96FFF3),
                    godRayColor = Color(0x289CEFE8),
                    backdropResId = R.drawable.img_theme_crystal,
                    isDark = false
                )
            } else {
                DimensionPalette(
                    skyTop = Color(0xFF061326),
                    skyBottom = Color(0xFF143554),
                    horizonGlow = Color(0xFF38B8E0),
                    mistColor = Color(0x55227AA6),
                    platformFill = Color(0xFF0B1C30),
                    platformEdge = Color(0xFF2875A6),
                    platformTopHighlight = Color(0xFF5CF2FF),
                    movingPlatformAccent = Color(0xFFFF8CE8),
                    accentPrimary = Color(0xFF5CF2FF),
                    accentSecondary = Color(0xFFFF8CE8),
                    hazardColor = Color(0xFFFF4C86),
                    silhouetteFar = Color(0xFF0F2B47),
                    silhouetteMid = Color(0xFF091B2E),
                    ambientParticle = Color(0xFF8FF8FF),
                    characterBody = Color(0xFFE0FCFF),
                    characterCloak = Color(0xFFEC4899),
                    characterGlow = Color(0xFF5CF2FF),
                    godRayColor = Color(0x205CF2FF),
                    backdropResId = R.drawable.img_theme_crystal,
                    isDark = true
                )
            }

            WorldTheme.FLOATING_RUINS -> if (dimension == Dimension.REAL) {
                DimensionPalette(
                    skyTop = Color(0xFF35638A),
                    skyBottom = Color(0xFFF2E2C4),
                    horizonGlow = Color(0xFFFFEBB3),
                    mistColor = Color(0x66DCEEFF),
                    platformFill = Color(0xFF333D4A),
                    platformEdge = Color(0xFF7B8FA6),
                    platformTopHighlight = Color(0xFFF5CF78),
                    movingPlatformAccent = Color(0xFF73C9FF),
                    accentPrimary = Color(0xFFF5B84B),
                    accentSecondary = Color(0xFF63C5FF),
                    hazardColor = Color(0xFFE84F5E),
                    silhouetteFar = Color(0xFF5881A3),
                    silhouetteMid = Color(0xFF34526B),
                    ambientParticle = Color(0xFFFFF5CC),
                    characterBody = Color(0xFF1D242E),
                    characterCloak = Color(0xFFE6A532),
                    characterGlow = Color(0xFFFFDF8A),
                    godRayColor = Color(0x2CFFF0BD),
                    backdropResId = R.drawable.img_theme_crystal,
                    isDark = false
                )
            } else {
                DimensionPalette(
                    skyTop = Color(0xFF070B1E),
                    skyBottom = Color(0xFF1B2452),
                    horizonGlow = Color(0xFF4F78FF),
                    mistColor = Color(0x552E47A3),
                    platformFill = Color(0xFF0F1633),
                    platformEdge = Color(0xFF405CBD),
                    platformTopHighlight = Color(0xFF7AC2FF),
                    movingPlatformAccent = Color(0xFF42F5D4),
                    accentPrimary = Color(0xFF7AC2FF),
                    accentSecondary = Color(0xFF42F5D4),
                    hazardColor = Color(0xFFFF5277),
                    silhouetteFar = Color(0xFF18224A),
                    silhouetteMid = Color(0xFF0D132B),
                    ambientParticle = Color(0xFFA8D5FF),
                    characterBody = Color(0xFFE6F3FF),
                    characterCloak = Color(0xFF3B82F6),
                    characterGlow = Color(0xFF7AC2FF),
                    godRayColor = Color(0x2068A5FF),
                    backdropResId = R.drawable.img_theme_shadow,
                    isDark = true
                )
            }

            WorldTheme.ANCIENT_TEMPLE -> if (dimension == Dimension.REAL) {
                DimensionPalette(
                    skyTop = Color(0xFF6B4C35),
                    skyBottom = Color(0xFFF5D194),
                    horizonGlow = Color(0xFFFFDF94),
                    mistColor = Color(0x55EBC998),
                    platformFill = Color(0xFF38281D),
                    platformEdge = Color(0xFF8C623D),
                    platformTopHighlight = Color(0xFFFFCA5C),
                    movingPlatformAccent = Color(0xFF4CE0B3),
                    accentPrimary = Color(0xFFFFBD4A),
                    accentSecondary = Color(0xFF4CE0B3),
                    hazardColor = Color(0xFFE63E4D),
                    silhouetteFar = Color(0xFF87603E),
                    silhouetteMid = Color(0xFF523924),
                    ambientParticle = Color(0xFFFFDE9E),
                    characterBody = Color(0xFF211711),
                    characterCloak = Color(0xFFD9772B),
                    characterGlow = Color(0xFFFFCF70),
                    godRayColor = Color(0x2EFFD780),
                    backdropResId = R.drawable.img_theme_temple,
                    isDark = false
                )
            } else {
                DimensionPalette(
                    skyTop = Color(0xFF0D080C),
                    skyBottom = Color(0xFF301628),
                    horizonGlow = Color(0xFFCC4A7A),
                    mistColor = Color(0x558F2B56),
                    platformFill = Color(0xFF1C0E18),
                    platformEdge = Color(0xFF8C365C),
                    platformTopHighlight = Color(0xFFFF7AA8),
                    movingPlatformAccent = Color(0xFFFFCF6E),
                    accentPrimary = Color(0xFFFF7AA8),
                    accentSecondary = Color(0xFFFFCF6E),
                    hazardColor = Color(0xFFFF385C),
                    silhouetteFar = Color(0xFF291321),
                    silhouetteMid = Color(0xFF170B13),
                    ambientParticle = Color(0xFFFF9EC0),
                    characterBody = Color(0xFFFFEBF2),
                    characterCloak = Color(0xFFF43F5E),
                    characterGlow = Color(0xFFFF7AA8),
                    godRayColor = Color(0x20FF6B9E),
                    backdropResId = R.drawable.img_theme_shadow,
                    isDark = true
                )
            }

            WorldTheme.QUANTUM_DIMENSION -> if (dimension == Dimension.REAL) {
                DimensionPalette(
                    skyTop = Color(0xFF1F2A44),
                    skyBottom = Color(0xFF9AC2D9),
                    horizonGlow = Color(0xFFCCF2FF),
                    mistColor = Color(0x55B6E2F2),
                    platformFill = Color(0xFF1B2336),
                    platformEdge = Color(0xFF4F74A6),
                    platformTopHighlight = Color(0xFF70F5C9),
                    movingPlatformAccent = Color(0xFFFFC857),
                    accentPrimary = Color(0xFF5CF2CC),
                    accentSecondary = Color(0xFFFFC857),
                    hazardColor = Color(0xFFFF4D6D),
                    silhouetteFar = Color(0xFF334669),
                    silhouetteMid = Color(0xFF1F2B42),
                    ambientParticle = Color(0xFFB5FFEB),
                    characterBody = Color(0xFF121826),
                    characterCloak = Color(0xFF10B981),
                    characterGlow = Color(0xFF6EF5CF),
                    godRayColor = Color(0x2675FFE2),
                    backdropResId = R.drawable.img_theme_quantum,
                    isDark = false
                )
            } else {
                DimensionPalette(
                    skyTop = Color(0xFF04050D),
                    skyBottom = Color(0xFF110D2B),
                    horizonGlow = Color(0xFF00F0FF),
                    mistColor = Color(0x553B1EA6),
                    platformFill = Color(0xFF09081A),
                    platformEdge = Color(0xFF00B8D9),
                    platformTopHighlight = Color(0xFF00F5FF),
                    movingPlatformAccent = Color(0xFFB54CFF),
                    accentPrimary = Color(0xFF00F5FF),
                    accentSecondary = Color(0xFFB54CFF),
                    hazardColor = Color(0xFFFF2E88),
                    silhouetteFar = Color(0xFF131130),
                    silhouetteMid = Color(0xFF0A091C),
                    ambientParticle = Color(0xFF66FAFF),
                    characterBody = Color(0xFFFFFFFF),
                    characterCloak = Color(0xFF00E5FF),
                    characterGlow = Color(0xFF00F5FF),
                    godRayColor = Color(0x2400F5FF),
                    backdropResId = R.drawable.img_theme_quantum,
                    isDark = true
                )
            }
        }
    }
}
