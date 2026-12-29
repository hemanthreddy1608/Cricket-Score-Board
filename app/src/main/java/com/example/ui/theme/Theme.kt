package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = TurfEmeraldBright,
    onPrimary = Color(0xFF042614),
    primaryContainer = TurfContainerDark,
    onPrimaryContainer = Color(0xFFB4F3CE),
    secondary = WillowGoldBright,
    onSecondary = Color(0xFF2D1E00),
    secondaryContainer = WillowContainerDark,
    onSecondaryContainer = Color(0xFFFFE199),
    tertiary = ExtraSkyBright,
    onTertiary = Color(0xFF002433),
    tertiaryContainer = ExtraContainerDark,
    onTertiaryContainer = Color(0xFFBDEBFF),
    error = LeatherCrimsonBright,
    onError = Color(0xFF3E0503),
    errorContainer = LeatherContainerDark,
    onErrorContainer = Color(0xFFFFDAD6),
    background = NightBackground,
    onBackground = NightInk,
    surface = NightSurface,
    onSurface = NightInk,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightInkMuted,
    outline = NightOutline,
    outlineVariant = Color(0xFF1F3328),
)

private val LightColorScheme = lightColorScheme(
    primary = TurfEmerald,
    onPrimary = Color.White,
    primaryContainer = TurfContainerLight,
    onPrimaryContainer = Color(0xFF052E1A),
    secondary = WillowGold,
    onSecondary = Color.White,
    secondaryContainer = WillowContainerLight,
    onSecondaryContainer = Color(0xFF3B2800),
    tertiary = ExtraSky,
    onTertiary = Color.White,
    tertiaryContainer = ExtraContainerLight,
    onTertiaryContainer = Color(0xFF062C3C),
    error = LeatherCrimson,
    onError = Color.White,
    errorContainer = LeatherContainerLight,
    onErrorContainer = Color(0xFF410002),
    background = ChalkBackground,
    onBackground = ChalkInk,
    surface = ChalkSurface,
    onSurface = ChalkInk,
    surfaceVariant = ChalkSurfaceVariant,
    onSurfaceVariant = ChalkInkMuted,
    outline = ChalkOutline,
    outlineVariant = Color(0xFFD9E3DC),
)

private val CricketShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun CricketBoardTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = CricketTypography,
        shapes = CricketShapes,
        content = content,
    )
}
