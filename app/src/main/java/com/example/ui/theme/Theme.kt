package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val ZuppyDarkColorScheme = darkColorScheme(
    primary = ZuppyPink,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF471836),
    onPrimaryContainer = Color(0xFFFFDCEB),
    secondary = ZuppyNeonBlue,
    onSecondary = Color(0xFF061A2B),
    secondaryContainer = Color(0xFF261C54),
    onSecondaryContainer = Color(0xFFE7E2FF),
    tertiary = ZuppyViolet,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF2A1D61),
    onTertiaryContainer = Color(0xFFE5DFFF),
    background = ZuppyDarkBg,
    onBackground = ZuppyDarkOnBg,
    surface = ZuppyDarkSurface,
    onSurface = ZuppyDarkOnBg,
    surfaceVariant = ZuppyDarkSurfaceVariant,
    onSurfaceVariant = ZuppyDarkOnSurfaceMuted,
    surfaceContainerHigh = ZuppyDarkSurfaceHigh,
    outline = ZuppyDarkOutline,
    outlineVariant = Color(0xFF252C5A),
    error = ZuppyDanger,
    onError = Color.White
)

private val ZuppyLightColorScheme = lightColorScheme(
    primary = Color(0xFFE11D62),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE5EE),
    onPrimaryContainer = Color(0xFF4D001C),
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF082F49),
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
    outlineVariant = Color(0xFFDFD8F5),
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

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ZuppyTypography,
        shapes = ZuppyShapes,
        content = content
    )
}
