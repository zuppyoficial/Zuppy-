package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

// Executive Blue, White & Black Admin Palette
val AdminPrimaryBlue = Color(0xFF2563EB)
val AdminBrightBlue = Color(0xFF3B82F6)
val AdminSkyBlue = Color(0xFF1D9BF0)
val AdminDeepBlack = Color(0xFF05070B)
val AdminDarkCard = Color(0xFF0D1117)
val AdminDarkCardElevated = Color(0xFF161B22)
val AdminDarkBorder = Color(0xFF232B36)
val AdminLightBg = Color(0xFFF4F6FA)
val AdminLightCard = Color(0xFFFFFFFF)
val AdminLightCardElevated = Color(0xFFEFF4FF)
val AdminLightBorder = Color(0xFFDDE3EE)
val AdminLightInk = Color(0xFF090D16)
val AdminLightMuted = Color(0xFF4F5B6E)

// Restrained status accents
val AdminStatusSuccess = Color(0xFF10B981)
val AdminStatusWarning = Color(0xFFF59E0B)
val AdminStatusDanger = Color(0xFFEF4444)

private val AdminDarkScheme = darkColorScheme(
    primary = AdminBrightBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF0F254A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = AdminSkyBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF112A3E),
    onSecondaryContainer = Color(0xFFD6EFFF),
    tertiary = Color(0xFF93C5FD),
    onTertiary = Color(0xFF081426),
    background = AdminDeepBlack,
    onBackground = Color(0xFFFFFFFF),
    surface = AdminDarkCard,
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = AdminDarkCardElevated,
    onSurfaceVariant = Color(0xFF9BA7B8),
    surfaceContainerHigh = AdminDarkCardElevated,
    outline = AdminDarkBorder,
    outlineVariant = Color(0xFF1B232E),
    error = AdminStatusDanger,
    onError = Color.White
)

private val AdminLightScheme = lightColorScheme(
    primary = AdminPrimaryBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF0B2A6B),
    secondary = AdminSkyBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C3454),
    tertiary = Color(0xFF0F172A),
    onTertiary = Color.White,
    background = AdminLightBg,
    onBackground = AdminLightInk,
    surface = AdminLightCard,
    onSurface = AdminLightInk,
    surfaceVariant = AdminLightCardElevated,
    onSurfaceVariant = AdminLightMuted,
    surfaceContainerHigh = AdminLightCardElevated,
    outline = AdminLightBorder,
    outlineVariant = Color(0xFFE5EAF2),
    error = Color(0xFFDC2626),
    onError = Color.White
)

@Composable
internal fun ZuppyAdminTheme(
    darkMode: Boolean,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkMode) AdminDarkScheme else AdminLightScheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
        content = content
    )
}

@Composable
internal fun AdminMetricCard(
    title: String,
    value: String,
    subtitle: String = "",
    icon: ImageVector,
    accent: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun AdminLivePill(text: String = "Ao vivo") {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = AdminStatusSuccess.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, AdminStatusSuccess.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(AdminStatusSuccess)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = AdminStatusSuccess
            )
        }
    }
}

internal fun parseHexColorOrDefault(hex: String, fallback: Color): Color {
    val clean = hex.trim()
    if (!clean.startsWith("#")) return fallback
    return runCatching {
        Color(android.graphics.Color.parseColor(clean))
    }.getOrDefault(fallback)
}
