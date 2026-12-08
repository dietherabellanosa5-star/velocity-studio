package com.example.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/** Runtime palette switch shared by every Lite workspace. */
object VelocityPalette {
    var christmas by mutableStateOf(false)
        private set

    fun updateChristmasTheme(enabled: Boolean) {
        christmas = enabled
    }
}

private val holiday get() = VelocityPalette.christmas

val ObsidianBg get() = if (holiday) Color(0xFF101A16) else Color(0xFFFFFFFF)
val ElevatedSlate get() = if (holiday) Color(0xFF192820) else Color(0xFFFFFFFF)
val SurfaceContainerHigh get() = if (holiday) Color(0xFF20352A) else Color(0xFFF5F5F6)
val SurfaceContainerHighest get() = if (holiday) Color(0xFF294333) else Color(0xFFECECEE)
val CrispBorder get() = if (holiday) Color(0xFF365543) else Color(0xFFE4E4E7)
val CrispBorderBright get() = if (holiday) Color(0xFF52745D) else Color(0xFFD4D4D8)

val ElectricLightBlue get() = if (holiday) Color(0xFF2E8B57) else Color(0xFF202124)
val IceBlue get() = if (holiday) Color(0xFFE7F1E8) else Color(0xFF34363A)
val DeepCyanContainer get() = if (holiday) Color(0xFF294333) else Color(0xFFF0F0F2)
val GlowBlue get() = if (holiday) Color(0x553A9A61) else Color(0x12000000)

val CrispWhite get() = if (holiday) Color(0xFFF3F7F1) else Color(0xFF17181B)
val CoolMutedGray get() = if (holiday) Color(0xFFB5C6B8) else Color(0xFF777980)
val DimSlateGray get() = if (holiday) Color(0xFF8FA995) else Color(0xFF96989F)

val EmeraldSuccess = Color(0xFF16865D)
val AmberWarning = Color(0xFFB7791F)
val CrimsonError get() = if (holiday) Color(0xFFFF6B72) else Color(0xFFCC3344)

// Caption preset accents remain unchanged in purpose.
val HormoziYellow = Color(0xFFFACC15)
val FrostedGlassBg get() = if (holiday) Color(0xF2192B20) else Color(0xF2FFFFFF)
val KaraokeMagenta get() = if (holiday) Color(0xFFFF6B72) else Color(0xFFCC3344)
