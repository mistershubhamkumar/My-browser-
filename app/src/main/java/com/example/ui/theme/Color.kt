package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Accent palette presets users can pick in Settings -> Appearance
enum class AccentPreset(
    val id: String,
    val label: String,
    val primaryDark: Color,
    val secondaryDark: Color,
    val primaryLight: Color,
    val secondaryLight: Color
) {
    CYAN_PRISM(
        id = "cyan",
        label = "Cyan Prism",
        primaryDark = Color(0xFF22D3EE),
        secondaryDark = Color(0xFF818CF8),
        primaryLight = Color(0xFF0284C7),
        secondaryLight = Color(0xFF4F46E5)
    ),
    ELECTRIC_INDIGO(
        id = "indigo",
        label = "Electric Indigo",
        primaryDark = Color(0xFF818CF8),
        secondaryDark = Color(0xFF38BDF8),
        primaryLight = Color(0xFF4F46E5),
        secondaryLight = Color(0xFF0284C7)
    ),
    EMERALD_GLASS(
        id = "emerald",
        label = "Emerald Mint",
        primaryDark = Color(0xFF34D399),
        secondaryDark = Color(0xFF22D3EE),
        primaryLight = Color(0xFF059669),
        secondaryLight = Color(0xFF0891B2)
    ),
    SUNSET_CORAL(
        id = "coral",
        label = "Sunset Coral",
        primaryDark = Color(0xFFFB923C),
        secondaryDark = Color(0xFFF472B6),
        primaryLight = Color(0xFFEA580C),
        secondaryLight = Color(0xFFDB2777)
    ),
    ROSE_AURORA(
        id = "rose",
        label = "Rose Quartz",
        primaryDark = Color(0xFFF472B6),
        secondaryDark = Color(0xFFA78BFA),
        primaryLight = Color(0xFFDB2777),
        secondaryLight = Color(0xFF7C3AED)
    );

    companion object {
        fun fromId(id: String): AccentPreset = entries.firstOrNull { it.id == id } ?: CYAN_PRISM
    }
}

// Dark surface tokens
val ObsidianBase = Color(0xFF070B14)
val ObsidianElevated = Color(0xFF0F172A)
val ObsidianContainer = Color(0xFF162036)
val ObsidianContainerHigh = Color(0xFF1E2942)
val DarkTextPrimary = Color(0xFFF1F5F9)
val DarkTextSecondary = Color(0xFF94A3B8)
val DarkOutline = Color(0xFF293855)

// Light surface tokens
val PearlBase = Color(0xFFF4F8FC)
val PearlElevated = Color(0xFFFFFFFF)
val PearlContainer = Color(0xFFEAF1F8)
val PearlContainerHigh = Color(0xFFDCE7F3)
val LightTextPrimary = Color(0xFF0F172A)
val LightTextSecondary = Color(0xFF475569)
val LightOutline = Color(0xFFCBD5E1)

// Semantic tokens
val StatusSuccess = Color(0xFF10B981)
val StatusWarning = Color(0xFFF59E0B)
val StatusError = Color(0xFFEF4444)
val IncognitoPurple = Color(0xFFA78BFA)
val IncognitoSurface = Color(0xFF161124)
