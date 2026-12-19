package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R

/**
 * Reusable frosted Liquid Glass surface with subtle specular rim border.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    alphaBoost: Float = 0f,
    elevation: Dp = 0.dp,
    borderHighlight: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalGlassConfig.current
    val fillAlpha = when {
        glass.isDark -> (0.36f + glass.intensity * 0.40f + alphaBoost).coerceIn(0.22f, 0.90f)
        else -> (0.58f + glass.intensity * 0.30f + alphaBoost).coerceIn(0.45f, 0.94f)
    }
    val baseFill = if (glass.isIncognito) {
        Color(0xFF1F1634).copy(alpha = fillAlpha)
    } else if (glass.isDark) {
        Color(0xFF10192D).copy(alpha = fillAlpha)
    } else {
        Color(0xFFFFFFFF).copy(alpha = fillAlpha)
    }
    val topRim = borderHighlight ?: if (glass.isDark) {
        Color.White.copy(alpha = 0.18f + glass.intensity * 0.12f)
    } else {
        Color.White.copy(alpha = 0.92f)
    }
    val bottomRim = if (glass.isDark) {
        Color.White.copy(alpha = 0.05f)
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.38f)
    }

    val shadowMod = if (elevation > 0.dp) {
        Modifier.shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = if (glass.isDark) 0.45f else 0.10f),
            spotColor = glass.accent.primaryDark.copy(alpha = if (glass.isDark) 0.16f else 0.08f)
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(shadowMod)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        baseFill.copy(alpha = (baseFill.alpha + 0.06f).coerceAtMost(0.95f)),
                        baseFill
                    )
                )
            )
            .border(
                BorderStroke(
                    width = 1.dp,
                    brush = Brush.linearGradient(listOf(topRim, bottomRim))
                ),
                shape = shape
            ),
        content = content
    )
}

/**
 * Clickable Liquid Glass surface preserving ripple feedback and accessible bounds.
 */
@Composable
fun GlassButtonSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    containerColor: Color? = null,
    content: @Composable () -> Unit
) {
    val glass = LocalGlassConfig.current
    val defaultFill = if (glass.isDark) {
        Color(0xFF131E35).copy(alpha = (0.45f + glass.intensity * 0.35f).coerceIn(0.3f, 0.88f))
    } else {
        Color(0xFFFFFFFF).copy(alpha = (0.65f + glass.intensity * 0.25f).coerceIn(0.55f, 0.94f))
    }
    val rimColor = if (glass.isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.9f)
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = shape,
        color = containerColor ?: defaultFill,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(rimColor, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            )
        ),
        content = content
    )
}

/**
 * Ambient wallpaper backdrop matching selected theme / custom wallpaper URI.
 */
@Composable
fun LiquidGlassBackdrop(
    wallpaperMode: String,
    customWallpaperUri: String?,
    isIncognito: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalGlassConfig.current
    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        when {
            isIncognito -> {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF170F2B),
                                    Color(0xFF0E0A1B),
                                    Color(0xFF1A1230)
                                )
                            )
                        )
                )
            }
            wallpaperMode == "CUSTOM" && !customWallpaperUri.isNullOrBlank() -> {
                AsyncImage(
                    model = customWallpaperUri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            if (glass.isDark) Color.Black.copy(alpha = 0.35f)
                            else Color.White.copy(alpha = 0.28f)
                        )
                )
            }
            wallpaperMode == "OCEAN" -> {
                Image(
                    painter = painterResource(id = R.drawable.img_wallpaper_ocean_dusk),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            if (glass.isDark) Color(0xFF040B14).copy(alpha = 0.38f)
                            else Color.White.copy(alpha = 0.14f)
                        )
                )
            }
            wallpaperMode == "MINIMAL" -> {
                val primary = MaterialTheme.colorScheme.primary
                val secondary = MaterialTheme.colorScheme.secondary
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    primary.copy(alpha = if (glass.isDark) 0.14f else 0.12f),
                                    MaterialTheme.colorScheme.background
                                )
                            )
                        )
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    secondary.copy(alpha = if (glass.isDark) 0.08f else 0.06f)
                                )
                            )
                        )
                )
            }
            wallpaperMode == "FROST" || (wallpaperMode == "AUTO" && !glass.isDark) -> {
                Image(
                    painter = painterResource(id = R.drawable.img_wallpaper_frost_light),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Image(
                    painter = painterResource(id = R.drawable.img_wallpaper_aurora_dark),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        content()
    }
}
