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

// Zuppy Admin Dark Navy, Neon Blue, Purple & Pink Palette
val AdminPrimaryBlue = Color(0xFF2563EB)
val AdminBrightBlue = Color(0xFF38BDF8)
val AdminSkyBlue = Color(0xFF60A5FA)
val AdminPurple = Color(0xFF8B5CF6)
val AdminPurpleSoft = Color(0xFFA78BFA)
val AdminPink = Color(0xFFFF4D8D)
val AdminBlueGray = Color(0xFF98A4CC)
val AdminDeepBlack = Color(0xFF0A0E24)
val AdminDarkCard = Color(0xFF121735)
val AdminDarkCardElevated = Color(0xFF1A2046)
val AdminDarkBorder = Color(0xFF2D356B)
val AdminLightBg = Color(0xFFF4F6FA)
val AdminLightCard = Color(0xFFFFFFFF)
val AdminLightCardElevated = Color(0xFFEFF4FF)
val AdminLightBorder = Color(0xFFDDE3EE)
val AdminLightInk = Color(0xFF090D16)
val AdminLightMuted = Color(0xFF4F5B6E)

// Restrained status accents
val AdminStatusSuccess = Color(0xFF10B981)
val AdminStatusWarning = Color(0xFFF59E0B)
val AdminStatusDanger = Color(0xFFFF4D6D)

private val AdminDarkScheme = darkColorScheme(
    primary = AdminBrightBlue,
    onPrimary = Color(0xFF061626),
    primaryContainer = Color(0xFF17224C),
    onPrimaryContainer = Color(0xFFE6F2FF),
    secondary = AdminPurple,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF261C54),
    onSecondaryContainer = Color(0xFFECE8FF),
    tertiary = AdminPink,
    onTertiary = Color.White,
    background = AdminDeepBlack,
    onBackground = Color(0xFFF5F7FF),
    surface = AdminDarkCard,
    onSurface = Color(0xFFF5F7FF),
    surfaceVariant = AdminDarkCardElevated,
    onSurfaceVariant = AdminBlueGray,
    surfaceContainerHigh = AdminDarkCardElevated,
    outline = AdminDarkBorder,
    outlineVariant = Color(0xFF232A54),
    error = AdminStatusDanger,
    onError = Color.White
)

private val AdminLightScheme = lightColorScheme(
    primary = AdminPrimaryBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF0B2A6B),
    secondary = AdminPurple,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFF2E1065),
    tertiary = AdminPink,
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
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.85f))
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
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .padding(start = 6.dp)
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
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
        border = BorderStroke(1.dp, AdminStatusSuccess.copy(alpha = 0.4f))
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
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = AdminStatusSuccess,
                maxLines = 1,
                softWrap = false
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
