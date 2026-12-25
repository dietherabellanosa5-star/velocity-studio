package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val VelocityShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun VelocityStudioTheme(
    content: @Composable () -> Unit
) {
    val colors = darkColorScheme(
        primary = ElectricLightBlue,
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = DeepCyanContainer,
        onPrimaryContainer = CrispWhite,
        secondary = if (VelocityPalette.christmas) Color(0xFFD7B56D) else IceBlue,
        onSecondary = ObsidianBg,
        secondaryContainer = SurfaceContainerHigh,
        onSecondaryContainer = CrispWhite,
        tertiary = if (VelocityPalette.christmas) Color(0xFFD7B56D) else EmeraldSuccess,
        onTertiary = ObsidianBg,
        background = ObsidianBg,
        onBackground = CrispWhite,
        surface = ElevatedSlate,
        onSurface = CrispWhite,
        surfaceVariant = SurfaceContainerHigh,
        onSurfaceVariant = CoolMutedGray,
        surfaceContainerLowest = ObsidianBg,
        surfaceContainerLow = ElevatedSlate,
        surfaceContainer = ElevatedSlate,
        surfaceContainerHigh = SurfaceContainerHigh,
        surfaceContainerHighest = SurfaceContainerHighest,
        outline = CrispBorder,
        outlineVariant = CrispBorderBright,
        error = CrimsonError,
        onError = Color(0xFFFFFFFF)
    )

    MaterialTheme(
        colorScheme = colors,
        typography = Typography,
        shapes = VelocityShapes,
        content = content
    )
}
