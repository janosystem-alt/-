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
import com.example.data.model.ThemePreference

private val DarkColorScheme = darkColorScheme(
    primary = SkyBlueDark,
    onPrimary = Color(0xFF062047),
    primaryContainer = Color(0xFF153463),
    onPrimaryContainer = Color(0xFFD6E6FF),
    secondary = RadarTealDark,
    onSecondary = Color(0xFF032D29),
    secondaryContainer = Color(0xFF0C3E39),
    onSecondaryContainer = Color(0xFFA8F5EC),
    tertiary = AmberAlertDark,
    onTertiary = Color(0xFF3E2400),
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = Color(0xFFFDE68A),
    background = CockpitNavy,
    onBackground = CockpitInk,
    surface = CockpitSurface,
    onSurface = CockpitInk,
    surfaceVariant = CockpitCard,
    onSurfaceVariant = CockpitInkMuted,
    surfaceContainerLowest = CockpitNavy,
    surfaceContainerLow = CockpitSurface,
    surfaceContainer = CockpitCard,
    surfaceContainerHigh = CockpitCardHigh,
    surfaceContainerHighest = Color(0xFF243554),
    outline = CockpitBorder,
    outlineVariant = Color(0xFF1E2D47),
    error = ErrorRedDark,
    onError = Color(0xFF450A0A),
    errorContainer = ErrorContainerDark,
    onErrorContainer = Color(0xFFFECACA)
)

private val LightColorScheme = lightColorScheme(
    primary = SkyBlueLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF0B2A6F),
    secondary = RadarTealLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCCFBF1),
    onSecondaryContainer = Color(0xFF063A36),
    tertiary = AmberAlertLight,
    onTertiary = Color.White,
    tertiaryContainer = AmberContainerLight,
    onTertiaryContainer = Color(0xFF5C2F04),
    background = CloudBackground,
    onBackground = CloudInk,
    surface = CloudSurface,
    onSurface = CloudInk,
    surfaceVariant = CloudCardVariant,
    onSurfaceVariant = CloudInkMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAFE),
    surfaceContainer = CloudSurface,
    surfaceContainerHigh = CloudCardVariant,
    surfaceContainerHighest = CloudCardHigh,
    outline = CloudOutline,
    outlineVariant = CloudOutlineVariant,
    error = ErrorRedLight,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AirplaneSchedulerTheme(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDark = when (themePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }

    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}
