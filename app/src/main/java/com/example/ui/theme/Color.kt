package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Zuppy signature electric palette
val ZuppyPink = Color(0xFFFF4D8D)
val ZuppyCoral = Color(0xFFFF4D6D)
val ZuppyCoralSoft = Color(0xFFFF8FA3)
val ZuppyMint = Color(0xFF00E5CC) // Kept for backwards compatibility across secondary screens
val ZuppyNeonBlue = Color(0xFF38BDF8)
val ZuppyBlueGray = Color(0xFF8E9AC4)
val ZuppyViolet = Color(0xFF8B5CF6)
val ZuppyVioletSoft = Color(0xFFA78BFA)
val ZuppyVioletDeep = Color(0xFF5B3EFF)
val ZuppyAmber = Color(0xFFFFB800)
val ZuppyBlue = Color(0xFF1D9BF0)
val ZuppyDanger = Color(0xFFFF5252)

// Dark Navy-Indigo Surfaces
val ZuppyDarkBg = Color(0xFF0A0E24)
val ZuppyDarkSurface = Color(0xFF131836)
val ZuppyDarkSurfaceVariant = Color(0xFF1B2147)
val ZuppyDarkSurfaceHigh = Color(0xFF242B59)
val ZuppyDarkOutline = Color(0xFF39427B)
val ZuppyCardBorder = Color(0xFF2D356B)
val ZuppyDarkOnBg = Color(0xFFF5F7FF)
val ZuppyDarkOnSurfaceMuted = Color(0xFF98A4CC)

// Light Warm Pearl Surfaces
val ZuppyLightBg = Color(0xFFF9F7FF)
val ZuppyLightSurface = Color(0xFFFFFFFF)
val ZuppyLightSurfaceVariant = Color(0xFFF0ECFF)
val ZuppyLightSurfaceHigh = Color(0xFFE5DFFF)
val ZuppyLightOutline = Color(0xFFD3CBEF)
val ZuppyLightOnBg = Color(0xFF140F29)
val ZuppyLightOnSurfaceMuted = Color(0xFF5D557C)

// Brand Gradients
val ZuppyStoryBrush = Brush.linearGradient(
    colors = listOf(ZuppyPink, ZuppyViolet, ZuppyNeonBlue)
)

val ZuppyBrandBrush = Brush.linearGradient(
    colors = listOf(ZuppyPink, ZuppyViolet)
)

val ZuppyMintBrush = Brush.linearGradient(
    colors = listOf(ZuppyViolet, ZuppyNeonBlue)
)
