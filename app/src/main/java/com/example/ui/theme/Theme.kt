package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = DaruTeal,
    onPrimary = Color.White,
    primaryContainer = DaruTealContainerLight,
    onPrimaryContainer = Color(0xFF003B33),
    secondary = DaruIndigo,
    onSecondary = Color.White,
    secondaryContainer = DaruIndigoContainerLight,
    onSecondaryContainer = Color(0xFF141B5A),
    tertiary = DaruCoral,
    onTertiary = Color.White,
    tertiaryContainer = DaruCoralContainerLight,
    onTertiaryContainer = Color(0xFF5A1704),
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = Color(0xFFE5EAF2),
    error = StatusSkipped,
    onError = Color.White,
    errorContainer = StatusSkippedBgLight,
    onErrorContainer = Color(0xFF7F1D1D),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF39C9B6),
    onPrimary = Color(0xFF00352D),
    primaryContainer = DaruTealContainerDark,
    onPrimaryContainer = Color(0xFF9DF2E4),
    secondary = Color(0xFF9DA7FA),
    onSecondary = Color(0xFF161D59),
    secondaryContainer = DaruIndigoContainerDark,
    onSecondaryContainer = Color(0xFFDDE1FF),
    tertiary = Color(0xFFFF9B80),
    onTertiary = Color(0xFF551606),
    tertiaryContainer = DaruCoralContainerDark,
    onTertiaryContainer = Color(0xFFFFDDD4),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = Color(0xFF283340),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = StatusSkippedBgDark,
    onErrorContainer = Color(0xFFFECACA),
)

val DaruYadShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

enum class AppThemeMode(val persianTitle: String) {
    SYSTEM("مطابق سیستم"),
    LIGHT("روشن"),
    DARK("تیره"),
}

@Composable
fun DaruYadTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    // Always force RTL layout for Persian (Farsi)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = DaruYadTypography,
            shapes = DaruYadShapes,
            content = content,
        )
    }
}
