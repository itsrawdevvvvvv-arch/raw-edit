package com.rawedit.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object RawColors {
    val ObsidianBg = Color(0xFF090B10)
    val SurfaceCard = Color(0xFF121622)
    val SurfaceElevated = Color(0xFF1A2032)
    val BorderSubtle = Color(0xFF262F45)
    val PrimaryViolet = Color(0xFF8B5CF6)
    val AccentCyan = Color(0xFF06B6D4)
    val AccentAmber = Color(0xFFF59E0B)
    val AccentPink = Color(0xFFEC4899)
    val AccentEmerald = Color(0xFF10B981)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
    val DangerRed = Color(0xFFEF4444)
}

private val DarkPalette = darkColorScheme(
    primary = RawColors.PrimaryViolet,
    onPrimary = Color.White,
    secondary = RawColors.AccentCyan,
    onSecondary = Color.Black,
    tertiary = RawColors.AccentAmber,
    background = RawColors.ObsidianBg,
    onBackground = RawColors.TextPrimary,
    surface = RawColors.SurfaceCard,
    onSurface = RawColors.TextPrimary,
    surfaceVariant = RawColors.SurfaceElevated,
    onSurfaceVariant = RawColors.TextSecondary,
    outline = RawColors.BorderSubtle,
    error = RawColors.DangerRed
)

@Composable
fun RawEditTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkPalette,
        content = content
    )
}
