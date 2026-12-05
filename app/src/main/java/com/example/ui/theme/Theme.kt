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

private val LightColorScheme = lightColorScheme(
    primary = MegaGreenPrimary,
    onPrimary = Color.White,
    primaryContainer = MegaGreenContainer,
    onPrimaryContainer = MegaGreenDark,
    secondary = MegaGreenBright,
    onSecondary = Color.White,
    secondaryContainer = MegaGreenSoft,
    onSecondaryContainer = MegaGreenDark,
    tertiary = MegaGold,
    onTertiary = Color.Black,
    tertiaryContainer = MegaGoldSoft,
    onTertiaryContainer = Color(0xFF451A03),
    background = MegaBackground,
    onBackground = MegaTextPrimary,
    surface = MegaSurface,
    onSurface = MegaTextPrimary,
    surfaceVariant = MegaSurfaceVariant,
    onSurfaceVariant = MegaTextSecondary,
    outline = MegaOutline,
    error = MegaError,
    onError = Color.White,
    errorContainer = MegaErrorSoft,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val DarkColorScheme = darkColorScheme(
    primary = MegaDarkPrimary,
    onPrimary = Color(0xFF022C12),
    primaryContainer = MegaGreenDark,
    onPrimaryContainer = MegaGreenSoft,
    secondary = MegaGreenBright,
    onSecondary = Color.White,
    secondaryContainer = MegaDarkSurfaceVariant,
    onSecondaryContainer = MegaGreenContainer,
    tertiary = MegaGold,
    onTertiary = Color.Black,
    background = MegaDarkBg,
    onBackground = Color(0xFFECFDF3),
    surface = MegaDarkSurface,
    onSurface = Color(0xFFECFDF3),
    surfaceVariant = MegaDarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFA7C4B0),
    outline = Color(0xFF2D4234),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A)
)

val MegaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MegaKMartTheme(
    darkTheme: Boolean = false, // Light green-and-white theme by default per reference aesthetic
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme && isSystemInDarkTheme()) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = MegaShapes,
        content = content
    )
}
