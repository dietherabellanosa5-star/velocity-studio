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

// Default Lite palette follows the official black / electric-blue / cyan Velocity identity.
// Seasonal mode remains an optional dark evergreen palette.
val ObsidianBg get() = if (holiday) Color(0xFF101A16) else Color(0xFF090B0D)
val ElevatedSlate get() = if (holiday) Color(0xFF192820) else Color(0xFF14181B)
val SurfaceContainerHigh get() = if (holiday) Color(0xFF20352A) else Color(0xFF1B2024)
val SurfaceContainerHighest get() = if (holiday) Color(0xFF294333) else Color(0xFF242B30)
val CrispBorder get() = if (holiday) Color(0xFF365543) else Color(0xFF30383E)
val CrispBorderBright get() = if (holiday) Color(0xFF52745D) else Color(0xFF465159)

val ElectricLightBlue get() = if (holiday) Color(0xFF2E8B57) else Color(0xFF087BFF)
val IceBlue get() = if (holiday) Color(0xFFE7F1E8) else Color(0xFFF1F3F4)
val DeepCyanContainer get() = if (holiday) Color(0xFF294333) else Color(0xFF102B59)
val GlowBlue get() = if (holiday) Color(0x553A9A61) else Color(0x33087BFF)

val CrispWhite get() = if (holiday) Color(0xFFF3F7F1) else Color(0xFFF3F5F5)
val CoolMutedGray get() = if (holiday) Color(0xFFB5C6B8) else Color(0xFFA2ACB2)
val DimSlateGray get() = if (holiday) Color(0xFF8FA995) else Color(0xFF77838A)

val EmeraldSuccess = Color(0xFF39B982)
val AmberWarning = Color(0xFFE2AA52)
val CrimsonError get() = if (holiday) Color(0xFFFFB86B) else Color(0xFF8FCBFF)

val HormoziYellow = Color(0xFFFACC15)
val FrostedGlassBg get() = if (holiday) Color(0xF2192B20) else Color(0xF214181B)
val KaraokeMagenta get() = if (holiday) Color(0xFF66D69A) else Color(0xFF20C9FF)
