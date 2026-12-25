package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BrandIconStore
import com.example.data.VerificationBadgeType
import com.example.data.ZuppyMediaCatalog
import com.example.ui.theme.ZuppyAmber
import com.example.ui.theme.ZuppyBlue
import com.example.ui.theme.ZuppyBrandBrush
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyMint
import com.example.ui.theme.ZuppyNeonBlue
import com.example.ui.theme.ZuppyStoryBrush

@Composable
fun ZuppyWordmark(
    modifier: Modifier = Modifier,
    showBadge: Boolean = true,
    onIconClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val selectionKey by BrandIconStore.selection.collectAsStateWithLifecycle()
    val iconModel = remember(context, selectionKey) {
        BrandIconStore.resolveModel(context, selectionKey)
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (showBadge) {
            Box(
                modifier = Modifier
                    .then(
                        if (onIconClick != null) {
                            Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onIconClick)
                                .testTag("zuppy_wordmark_icon")
                        } else {
                            Modifier.size(32.dp)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                val iconPlaceholder = remember { ColorPainter(Color(0xFF151C3B)) }
                AsyncImage(
                    model = iconModel,
                    contentDescription = stringResource(
                        if (onIconClick != null) R.string.cd_change_brand_icon else R.string.cd_zuppy_mascot
                    ),
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Crop,
                    error = iconPlaceholder,
                    placeholder = iconPlaceholder
                )
            }
        }
        Text(
            text = "Zuppy",
            style = MaterialTheme.typography.headlineMedium.copy(
                brush = ZuppyStoryBrush,
                fontWeight = FontWeight.ExtraBold
            )
        )
    }
}

@Composable
fun ZuppyMediaImage(
    mediaKey: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val drawableRes = ZuppyMediaCatalog.drawableForKey(mediaKey)
    val mediaPlaceholder = remember { ColorPainter(Color(0xFF151C3B)) }
    if (drawableRes == null && mediaKey.startsWith("data:image/")) {
        val cached = remember(mediaKey) { com.example.util.MediaCompressor.getCachedDataUrlBitmap(mediaKey) }
        val imageBitmap by androidx.compose.runtime.produceState(initialValue = cached, key1 = mediaKey) {
            if (value == null) {
                value = com.example.util.MediaCompressor.decodeDataUrlBitmap(mediaKey)
            }
        }
        val bmp = imageBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale
            )
        } else {
            Box(modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant))
        }
    } else {
        val model: Any = drawableRes ?: mediaKey.ifBlank { R.drawable.img_cover_banner_1797739278034 }
        AsyncImage(
            model = model,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale,
            error = mediaPlaceholder,
            placeholder = mediaPlaceholder
        )
    }
}

@Composable
fun ZuppyAvatar(
    avatarKey: String,
    displayName: String,
    size: Dp = 44.dp,
    showStoryRing: Boolean = false,
    online: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val ringModifier = if (showStoryRing) {
        Modifier
            .border(width = 2.5.dp, brush = ZuppyStoryBrush, shape = CircleShape)
            .padding(3.dp)
    } else {
        Modifier.border(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant, shape = CircleShape)
    }
    Box(
        modifier = Modifier
            .size(size + if (showStoryRing) 11.dp else 0.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .then(ringModifier)
        ) {
            ZuppyMediaImage(
                mediaKey = avatarKey,
                contentDescription = displayName,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
        if (online) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.background)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(ZuppyNeonBlue)
            )
        }
    }
}

@Composable
fun rememberPresenceNowMs(intervalMs: Long = 30_000L): Long {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(intervalMs) {
        while (true) {
            delay(intervalMs)
            nowMs = System.currentTimeMillis()
        }
    }
    return nowMs
}

fun badgeIconFor(type: VerificationBadgeType): ImageVector = when (type) {
    VerificationBadgeType.VERIFIED -> Icons.Rounded.Verified
    VerificationBadgeType.CREATOR -> Icons.Rounded.Verified
    VerificationBadgeType.OFFICIAL -> Icons.Rounded.Verified
}

fun badgeColorFor(type: VerificationBadgeType): Color = when (type) {
    VerificationBadgeType.VERIFIED -> ZuppyBlue
    VerificationBadgeType.CREATOR -> ZuppyBlue
    VerificationBadgeType.OFFICIAL -> ZuppyAmber
}

@Composable
fun VerifiedBadge(
    modifier: Modifier = Modifier,
    badgeType: VerificationBadgeType = VerificationBadgeType.VERIFIED,
    size: Dp = 16.dp,
    onClick: (() -> Unit)? = null
) {
    val icon = badgeIconFor(badgeType)
    val tint = badgeColorFor(badgeType)
    val cd = "${badgeType.title} — ${badgeType.meaning}"
    if (onClick != null) {
        Box(
            modifier = modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(onClick = onClick)
                .padding(2.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = cd,
                tint = tint,
                modifier = Modifier.size(size)
            )
        }
    } else {
        Icon(
            imageVector = icon,
            contentDescription = cd,
            tint = tint,
            modifier = modifier.size(size)
        )
    }
}

@Composable
fun BadgeTypePill(
    badgeType: VerificationBadgeType,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val accent = badgeColorFor(badgeType)
    Surface(
        modifier = modifier.then(
            if (onClick != null) {
                Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onClick)
            } else Modifier
        ),
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.16f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = badgeIconFor(badgeType),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = badgeType.shortLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = accent
            )
        }
    }
}

@Composable
fun BadgeMeaningDialog(
    badgeType: VerificationBadgeType,
    ownerName: String? = null,
    onDismiss: () -> Unit
) {
    val accent = badgeColorFor(badgeType)
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = badgeIconFor(badgeType),
                    contentDescription = badgeType.title,
                    tint = accent,
                    modifier = Modifier.size(30.dp)
                )
            }
        },
        title = {
            Text(
                text = badgeType.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!ownerName.isNullOrBlank()) {
                    Text(
                        text = "Perfil: $ownerName",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = badgeType.meaning,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Concedido exclusivamente após análise manual de administradores autorizados do Zuppy. Pode ser revogado em caso de violação ou perda de elegibilidade.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Entendi")
            }
        }
    )
}

@Composable
fun BadgeTypesShowcaseCard(modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Tipos de Selo do Zuppy",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            VerificationBadgeType.entries.forEach { type ->
                val accent = badgeColorFor(type)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = accent.copy(alpha = 0.08f)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = badgeIconFor(type),
                                contentDescription = type.title,
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = type.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                            Text(
                                text = type.meaning,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Surface(
        modifier = modifier.padding(16.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(ZuppyBrandBrush),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (action != null) {
                Spacer(modifier = Modifier.width(4.dp))
                action()
            }
        }
    }
}

@Composable
fun ZuppyPillBadge(
    label: String,
    containerColor: Color = ZuppyCoral.copy(alpha = 0.16f),
    contentColor: Color = ZuppyCoral
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerColor
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
