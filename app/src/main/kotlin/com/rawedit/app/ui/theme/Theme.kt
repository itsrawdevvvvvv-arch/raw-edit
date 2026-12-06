package com.rawedit.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object RawColors {
    // Pure OLED Black + Monochrome Charcoal Cards + Keyflaw Blue Action Pill
    val ObsidianBg = Color(0xFF000000)
    val SurfaceCard = Color(0xFF141416)
    val SurfaceElevated = Color(0xFF1E1E22)
    val PillSurface = Color(0xFF1C1C1E)
    val PillSelected = Color(0xFF323236)
    val BorderSubtle = Color(0xFF28282C)

    // Primary editor action blue (from Keyflaw Export/Controls) + crisp white monochrome ink
    val KeyflawBlue = Color(0xFF1E88E5)
    val PrimaryViolet = Color(0xFF2196F3)
    val AccentCyan = Color(0xFF38BDF8)
    val AccentAmber = Color(0xFFFBBF24)
    val AccentPink = Color(0xFFF472B6)
    val AccentEmerald = Color(0xFF34D399)

    // Layer bar colors matching Keyflaw timeline
    val TrackBlue = Color(0xFF1565C0)
    val TrackRed = Color(0xFFC62828)
    val TrackOlive = Color(0xFF827717)
    val TrackPurple = Color(0xFF5E35B1)
    val TrackTeal = Color(0xFF00838F)

    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFF8E8E93)
    val DangerRed = Color(0xFFEF4444)
}

private val DarkPalette = darkColorScheme(
    primary = RawColors.KeyflawBlue,
    onPrimary = Color.White,
    primaryContainer = RawColors.PillSelected,
    onPrimaryContainer = Color.White,
    secondary = RawColors.PillSelected,
    onSecondary = Color.White,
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
