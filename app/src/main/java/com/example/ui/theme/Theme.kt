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

private val ZuppyDarkColorScheme = darkColorScheme(
    primary = ZuppyCoral,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF4F1827),
    onPrimaryContainer = Color(0xFFFFD9DF),
    secondary = ZuppyMint,
    onSecondary = Color(0xFF00201C),
    secondaryContainer = Color(0xFF004F45),
    onSecondaryContainer = Color(0xFFB3FFF5),
    tertiary = ZuppyViolet,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF2D1E66),
    onTertiaryContainer = Color(0xFFE3DCFF),
    background = ZuppyDarkBg,
    onBackground = ZuppyDarkOnBg,
    surface = ZuppyDarkSurface,
    onSurface = ZuppyDarkOnBg,
    surfaceVariant = ZuppyDarkSurfaceVariant,
    onSurfaceVariant = ZuppyDarkOnSurfaceMuted,
    surfaceContainerHigh = ZuppyDarkSurfaceHigh,
    outline = ZuppyDarkOutline,
    outlineVariant = Color(0xFF29204A),
    error = ZuppyDanger,
    onError = Color.White
)

private val ZuppyLightColorScheme = lightColorScheme(
    primary = ZuppyCoral,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE5EA),
    onPrimaryContainer = Color(0xFF4D0014),
    secondary = Color(0xFF008A7A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFFAF3),
    onSecondaryContainer = Color(0xFF002B26),
    tertiary = ZuppyVioletDeep,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFECE6FF),
    onTertiaryContainer = Color(0xFF1E0B6B),
    background = ZuppyLightBg,
    onBackground = ZuppyLightOnBg,
    surface = ZuppyLightSurface,
    onSurface = ZuppyLightOnBg,
    surfaceVariant = ZuppyLightSurfaceVariant,
    onSurfaceVariant = ZuppyLightOnSurfaceMuted,
    surfaceContainerHigh = ZuppyLightSurfaceHigh,
    outline = ZuppyLightOutline,
    outlineVariant = Color(0xFFE6E0F8),
    error = Color(0xFFD32F2F),
    onError = Color.White
)

val ZuppyShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun ZuppyTheme(
    darkTheme: Boolean = true, // Zuppy launches in its signature vibrant Obsidian Night theme by default
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        ZuppyDarkColorScheme
    } else {
        ZuppyLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ZuppyTypography,
        shapes = ZuppyShapes,
        content = content
    )
}
