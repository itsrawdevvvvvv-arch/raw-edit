package com.rawedit.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object RawColors {
    // Pure OLED black base + crisp glass surfaces inspired by Mochy-Music's dark studio look
    val ObsidianBg = Color(0xFF000000)
    val SurfaceCard = Color(0xFF121216)
    val SurfaceElevated = Color(0xFF1A1A22)
    val BorderSubtle = Color(0xFF282834)
    val PrimaryViolet = Color(0xFF8B5CF6)
    val AccentCyan = Color(0xFF22D3EE)
    val AccentAmber = Color(0xFFFBBF24)
    val AccentPink = Color(0xFFF472B6)
    val AccentEmerald = Color(0xFF34D399)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFFB0B3C0)
    val DangerRed = Color(0xFFF87171)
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

private val RawShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RawEditTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkPalette,
        shapes = RawShapes,
        content = content
    )
}
