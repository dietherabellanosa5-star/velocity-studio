package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color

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
    val colors = if (VelocityPalette.christmas) {
        darkColorScheme(
            primary = ElectricLightBlue,
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = DeepCyanContainer,
            onPrimaryContainer = CrispWhite,
            secondary = Color(0xFFD7B56D),
            onSecondary = Color(0xFF1A241C),
            secondaryContainer = SurfaceContainerHigh,
            onSecondaryContainer = CrispWhite,
            tertiary = Color(0xFFD7B56D),
            onTertiary = Color(0xFF1A241C),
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
    } else {
        lightColorScheme(
            primary = ElectricLightBlue,
            onPrimary = ObsidianBg,
            primaryContainer = DeepCyanContainer,
            onPrimaryContainer = CrispWhite,
            secondary = IceBlue,
            onSecondary = ObsidianBg,
            secondaryContainer = SurfaceContainerHigh,
            onSecondaryContainer = CrispWhite,
            tertiary = EmeraldSuccess,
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
            onError = ObsidianBg
        )
    }

    MaterialTheme(
        colorScheme = colors,
        typography = Typography,
        shapes = VelocityShapes,
        content = content
    )
}
