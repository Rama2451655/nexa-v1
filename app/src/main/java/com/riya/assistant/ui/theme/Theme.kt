package com.riya.assistant.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val AmoledVoid = Color(0xFF04060D)
val GlassSurface = Color(0xFF0D1324)
val GlassSurfaceElevated = Color(0xFF151E38)
val NeonCyan = Color(0xFF00E5FF)
val NeonBlue = Color(0xFF3D7EFF)
val NeonViolet = Color(0xFF9D4EDD)
val NeonPurple = Color(0xFFC77DFF)
val TextPrimary = Color(0xFFF3F6FF)
val TextSecondary = Color(0xFF9FB0D6)

val RiyaDarkScheme: ColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = AmoledVoid,
    primaryContainer = Color(0xFF0B2E3B),
    onPrimaryContainer = NeonCyan,
    secondary = NeonViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF281242),
    onSecondaryContainer = NeonPurple,
    tertiary = NeonBlue,
    background = AmoledVoid,
    onBackground = TextPrimary,
    surface = GlassSurface,
    onSurface = TextPrimary,
    surfaceVariant = GlassSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = Color(0xFF2B3B66)
)

@Composable
fun RiyaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RiyaDarkScheme,
        content = content
    )
}
