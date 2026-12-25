package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val OtherSideColorScheme = darkColorScheme(
    primary = RiftCyan,
    onPrimary = VoidObsidian,
    primaryContainer = VoidSurfaceElevated,
    onPrimaryContainer = RiftCyanSoft,
    secondary = RealAmber,
    onSecondary = VoidObsidian,
    secondaryContainer = RealSlate,
    onSecondaryContainer = RealAmberBright,
    tertiary = RiftViolet,
    onTertiary = VoidObsidian,
    background = VoidObsidian,
    onBackground = MistText,
    surface = VoidDeep,
    onSurface = MistText,
    surfaceVariant = VoidSurface,
    onSurfaceVariant = MistTextMuted,
    outline = RiftBorder,
    error = DangerCrimson,
    onError = VoidObsidian
)

private val OtherSideShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun TheOtherSideTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = OtherSideColorScheme,
        typography = Typography,
        shapes = OtherSideShapes,
        content = content
    )
}
