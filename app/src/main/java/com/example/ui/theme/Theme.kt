package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class AppThemeMode {
    DARK,
    LIGHT,
    SYSTEM
}

@Immutable
data class MayaExtendedColors(
    val isDark: Boolean,
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val glassFill: Color,
    val glassBorder: Color,
    val cyanGlow: Color,
    val blueGlow: Color,
    val tealSuccess: Color,
    val amberWarning: Color,
    val emergencyRed: Color,
    val hudGridLine: Color
)

private val DarkExtendedColors = MayaExtendedColors(
    isDark = true,
    backgroundTop = DeepNavy,
    backgroundBottom = DeepSpaceBlack,
    glassFill = GlassFillDark,
    glassBorder = GlassBorderDark,
    cyanGlow = ElectricCyan,
    blueGlow = ElectricBlue,
    tealSuccess = PlasmaTeal,
    amberWarning = SignalAmber,
    emergencyRed = EmergencyCrimson,
    hudGridLine = Color(0x1200E5FF)
)

private val LightExtendedColors = MayaExtendedColors(
    isDark = false,
    backgroundTop = GlacierBackground,
    backgroundBottom = Color(0xFFE2ECF8),
    glassFill = GlassFillLight,
    glassBorder = GlassBorderLight,
    cyanGlow = DeepCyanSecondary,
    blueGlow = DeepCobaltPrimary,
    tealSuccess = Color(0xFF00896B),
    amberWarning = Color(0xFFD98200),
    emergencyRed = Color(0xFFD91E43),
    hudGridLine = Color(0x100059D6)
)

val LocalMayaColors = staticCompositionLocalOf { DarkExtendedColors }

private val MayaDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = DeepSpaceBlack,
    primaryContainer = Color(0xFF003B4E),
    onPrimaryContainer = NeonCyanGlow,
    secondary = ElectricBlue,
    onSecondary = IceWhite,
    secondaryContainer = Color(0xFF102A5C),
    onSecondaryContainer = Color(0xFFD6E4FF),
    tertiary = PlasmaTeal,
    onTertiary = DeepSpaceBlack,
    background = DeepSpaceBlack,
    onBackground = IceWhite,
    surface = NavySurface,
    onSurface = IceWhite,
    surfaceVariant = NavySurfaceElevated,
    onSurfaceVariant = CoolSlate,
    outline = Color(0xFF28436E),
    error = EmergencyCrimson,
    onError = Color.White
)

private val MayaLightColorScheme = lightColorScheme(
    primary = DeepCobaltPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8E6FF),
    onPrimaryContainer = Color(0xFF001C4D),
    secondary = DeepCyanSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCDEFF7),
    onSecondaryContainer = Color(0xFF002730),
    tertiary = Color(0xFF00896B),
    onTertiary = Color.White,
    background = GlacierBackground,
    onBackground = LightInk,
    surface = GlacierSurface,
    onSurface = LightInk,
    surfaceVariant = GlacierSurfaceVariant,
    onSurfaceVariant = LightMutedInk,
    outline = Color(0xFFB3C7E6),
    error = Color(0xFFD91E43),
    onError = Color.White
)

val MayaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MayaTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDark) MayaDarkColorScheme else MayaLightColorScheme
    val extended = if (useDark) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalMayaColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MayaTypography,
            shapes = MayaShapes,
            content = content
        )
    }
}
