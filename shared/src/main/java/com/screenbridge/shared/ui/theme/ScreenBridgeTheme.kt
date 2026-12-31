package com.screenbridge.shared.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object ScreenBridgeColors {
    val Background = Color(0xFF0B1120)
    val Surface = Color(0xFF111827)
    val SurfaceVariant = Color(0xFF1E293B)
    val Border = Color(0xFF334155)
    val Primary = Color(0xFF38BDF8)
    val OnPrimary = Color(0xFF082F49)
    val Secondary = Color(0xFF22C55E)
    val Warning = Color(0xFFF59E0B)
    val Error = Color(0xFFEF4444)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
}

private val ScreenBridgeDarkColorScheme = darkColorScheme(
    primary = ScreenBridgeColors.Primary,
    onPrimary = ScreenBridgeColors.OnPrimary,
    secondary = ScreenBridgeColors.Secondary,
    onSecondary = Color(0xFF052E16),
    background = ScreenBridgeColors.Background,
    onBackground = ScreenBridgeColors.TextPrimary,
    surface = ScreenBridgeColors.Surface,
    onSurface = ScreenBridgeColors.TextPrimary,
    surfaceVariant = ScreenBridgeColors.SurfaceVariant,
    onSurfaceVariant = ScreenBridgeColors.TextSecondary,
    error = ScreenBridgeColors.Error,
    onError = Color.White,
    outline = ScreenBridgeColors.Border
)

@Composable
fun ScreenBridgeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ScreenBridgeDarkColorScheme,
        content = content
    )
}
