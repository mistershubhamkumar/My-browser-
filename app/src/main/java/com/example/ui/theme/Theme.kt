package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class GlassConfig(
    val intensity: Float = 0.65f,
    val isDark: Boolean = true,
    val isIncognito: Boolean = false,
    val accent: AccentPreset = AccentPreset.CYAN_PRISM
)

val LocalGlassConfig = staticCompositionLocalOf { GlassConfig() }

val ShubhamShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun ShubhamBrowserTheme(
    themeMode: String = "SYSTEM",
    accentId: String = AccentPreset.CYAN_PRISM.id,
    glassIntensity: Float = 0.65f,
    fontScale: Float = 1.0f,
    isIncognito: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when {
        isIncognito -> true
        themeMode == "DARK" -> true
        themeMode == "LIGHT" -> false
        else -> systemDark
    }
    val accent = AccentPreset.fromId(accentId)

    val colorScheme = if (useDark) {
        val base = if (isIncognito) IncognitoSurface else ObsidianBase
        val primary = if (isIncognito) IncognitoPurple else accent.primaryDark
        darkColorScheme(
            primary = primary,
            onPrimary = Color(0xFF041018),
            primaryContainer = primary.copy(alpha = 0.18f),
            onPrimaryContainer = primary,
            secondary = if (isIncognito) Color(0xFFC4B5FD) else accent.secondaryDark,
            onSecondary = Color(0xFF090D1F),
            secondaryContainer = ObsidianContainerHigh,
            onSecondaryContainer = DarkTextPrimary,
            tertiary = StatusSuccess,
            background = base,
            onBackground = DarkTextPrimary,
            surface = if (isIncognito) Color(0xFF1D1630) else ObsidianElevated,
            onSurface = DarkTextPrimary,
            surfaceVariant = if (isIncognito) Color(0xFF281F40) else ObsidianContainer,
            onSurfaceVariant = DarkTextSecondary,
            outline = if (isIncognito) Color(0xFF423466) else DarkOutline,
            outlineVariant = if (isIncognito) Color(0xFF2F254A) else Color(0xFF1C2740),
            error = StatusError,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = accent.primaryLight,
            onPrimary = Color.White,
            primaryContainer = accent.primaryLight.copy(alpha = 0.14f),
            onPrimaryContainer = accent.primaryLight,
            secondary = accent.secondaryLight,
            onSecondary = Color.White,
            secondaryContainer = PearlContainerHigh,
            onSecondaryContainer = LightTextPrimary,
            tertiary = StatusSuccess,
            background = PearlBase,
            onBackground = LightTextPrimary,
            surface = PearlElevated,
            onSurface = LightTextPrimary,
            surfaceVariant = PearlContainer,
            onSurfaceVariant = LightTextSecondary,
            outline = LightOutline,
            outlineVariant = Color(0xFFE2E8F0),
            error = StatusError,
            onError = Color.White
        )
    }

    val glassConfig = GlassConfig(
        intensity = glassIntensity.coerceIn(0.1f, 1f),
        isDark = useDark,
        isIncognito = isIncognito,
        accent = accent
    )

    CompositionLocalProvider(LocalGlassConfig provides glassConfig) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = shubhamTypography(fontScale.coerceIn(0.85f, 1.3f)),
            shapes = ShubhamShapes,
            content = content
        )
    }
}
