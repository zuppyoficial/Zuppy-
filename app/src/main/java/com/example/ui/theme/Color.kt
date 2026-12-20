package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Zuppy signature electric palette
val ZuppyCoral = Color(0xFFFF4D6D)
val ZuppyCoralSoft = Color(0xFFFF8FA3)
val ZuppyMint = Color(0xFF00E5CC)
val ZuppyViolet = Color(0xFF7C5CFF)
val ZuppyVioletDeep = Color(0xFF4C2DFF)
val ZuppyAmber = Color(0xFFFFB800)
val ZuppyBlue = Color(0xFF1D9BF0)
val ZuppyDanger = Color(0xFFFF5252)

// Dark Obsidian Indigo Surfaces
val ZuppyDarkBg = Color(0xFF0D0A1A)
val ZuppyDarkSurface = Color(0xFF151029)
val ZuppyDarkSurfaceVariant = Color(0xFF1E173A)
val ZuppyDarkSurfaceHigh = Color(0xFF281F4C)
val ZuppyDarkOutline = Color(0xFF392E63)
val ZuppyDarkOnBg = Color(0xFFF6F4FF)
val ZuppyDarkOnSurfaceMuted = Color(0xFFB5AECF)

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
    colors = listOf(ZuppyCoral, ZuppyViolet, ZuppyMint)
)

val ZuppyBrandBrush = Brush.linearGradient(
    colors = listOf(ZuppyCoral, ZuppyViolet)
)

val ZuppyMintBrush = Brush.linearGradient(
    colors = listOf(ZuppyViolet, ZuppyMint)
)
