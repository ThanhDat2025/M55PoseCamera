package com.m55posecamera.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val CameraBlack = Color(0xFF000000)
val SurfaceDark = Color(0xFF12151C)
val SurfaceElevated = Color(0xFF1C212C)
val AccentGold = Color(0xFFF5B841)
val AccentEmerald = Color(0xFF34D399)
val AccentCyan = Color(0xFF38BDF8)
val AccentCoral = Color(0xFFF87171)
val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFF94A3B8)

private val M55DarkColorScheme = darkColorScheme(
    primary = AccentGold,
    onPrimary = Color(0xFF141108),
    secondary = AccentCyan,
    onSecondary = Color(0xFF06151E),
    tertiary = AccentEmerald,
    background = CameraBlack,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    error = AccentCoral
)

@Composable
fun M55PoseCameraTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = M55DarkColorScheme,
        content = content
    )
}
