package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Post
import com.example.data.VerificationBadgeType
import com.example.ui.theme.ZuppyAmber
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyMint
import com.example.ui.theme.ZuppyViolet
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatorInsightsSheet(
    posts: List<Post>,
    badgeType: VerificationBadgeType,
    onManagePromotion: (Post) -> Unit,
    onDismiss: () -> Unit
) {
    val accent = if (badgeType == VerificationBadgeType.OFFICIAL) ZuppyAmber else ZuppyMint
    val nowMs = remember { System.currentTimeMillis() }
    val promotedPosts = remember(posts) {
        posts.filter { it.promoted }
            .sortedWith(
                compareByDescending<Post> { it.isActivelyPromoted(nowMs) }
                    .thenByDescending { it.promoViewsCount }
                    .thenByDescending { it.createdAt?.seconds ?: 0L }
            )
    }

    val totalViews = promotedPosts.sumOf { it.promoViewsCount }
    val totalClicks = promotedPosts.sumOf { it.promoClicksCount }
    val totalLikes = promotedPosts.sumOf { it.likesCount }
    val totalComments = promotedPosts.sumOf { it.commentsCount }
    val totalShares = promotedPosts.sumOf { it.sharesCount }
    val totalEngagements = totalLikes + totalComments + totalShares + totalClicks
    val avgEngagementRate = if (totalViews > 0L) (totalEngagements.toDouble() / totalViews.toDouble()) * 100.0 else 0.0
    val activeCount = promotedPosts.count { it.isActivelyPromoted(nowMs) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("creator_insights_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.Insights, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Métricas de Promoção",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$activeCount ativa(s) · ${promotedPosts.size} promovida(s) no total",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                VerifiedBadge(badgeType = badgeType, size = 20.dp)
            }

            // KPI Summary Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InsightKpiCard(
                    label = "Alcance",
                    value = "$totalViews",
                    icon = Icons.Rounded.Visibility,
                    color = accent,
                    modifier = Modifier.weight(1f)
                )
                InsightKpiCard(
                    label = "Cliques",
                    value = "$totalClicks",
                    icon = Icons.Rounded.TouchApp,
                    color = ZuppyViolet,
                    modifier = Modifier.weight(1f)
                )
                InsightKpiCard(
                    label = "Engajamento",
                    value = String.format(Locale.US, "%.1f%%", avgEngagementRate),
                    icon = Icons.Rounded.Insights,
                    color = ZuppyCoral,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InsightMiniStat(Icons.Rounded.FavoriteBorder, "$totalLikes curtidas", Modifier.weight(1f))
                InsightMiniStat(Icons.Rounded.ChatBubbleOutline, "$totalComments coment.", Modifier.weight(1f))
                InsightMiniStat(Icons.Rounded.Share, "$totalShares compart.", Modifier.weight(1f))
            }

            if (promotedPosts.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Campaign, contentDescription = null, tint = accent, modifier = Modifier.size(32.dp))
                        Text(
                            text = "Nenhum post promovido ainda",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Promova uma publicação pelo menu (⋮) no Feed para acompanhar alcance, cliques e engajamento em tempo real.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(promotedPosts, key = { it.id }) { post ->
                        val active = post.isActivelyPromoted(nowMs)
                        val remainingLabel = formatRemainingPromotionTime(post.promotedUntil?.toDate()?.time, nowMs)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (active) accent.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    val thumb = post.mediaKeys.firstOrNull().orEmpty()
                                    if (thumb.isNotBlank()) {
                                        ZuppyMediaImage(
                                            mediaKey = thumb,
                                            contentDescription = post.caption,
                                            modifier = Modifier
                                                .size(54.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            ZuppyPillBadge(
                                                label = if (active) "Ativa" else "Expirada",
                                                containerColor = if (active) accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                                                contentColor = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (post.promotedLabel.isNotBlank()) {
                                                Text(
                                                    text = post.promotedLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = accent,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                        Text(
                                            text = post.caption.ifBlank { "Publicação sem legenda" },
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = remainingLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("👁 ${post.promoViewsCount}", style = MaterialTheme.typography.labelMedium)
                                    Text("👆 ${post.promoClicksCount}", style = MaterialTheme.typography.labelMedium)
                                    Text("❤️ ${post.likesCount}", style = MaterialTheme.typography.labelMedium)
                                    Text("💬 ${post.commentsCount}", style = MaterialTheme.typography.labelMedium)
                                    Text("↗ ${post.sharesCount}", style = MaterialTheme.typography.labelMedium)
                                    Text(
                                        text = String.format(Locale.US, "%.1f%%", post.engagementRatePercent()),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onManagePromotion(post) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Campaign, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (active) "Gerenciar promoção" else "Promover novamente")
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Fechar painel")
            }
        }
    }
}

@Composable
private fun InsightKpiCard(
    label: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun InsightMiniStat(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun formatRemainingPromotionTime(untilMs: Long?, nowMs: Long): String {
    if (untilMs == null) return "Sem data de expiração"
    val diffMs = untilMs - nowMs
    if (diffMs <= 0L) return "Promoção encerrada"
    val totalMinutes = diffMs / 60_000L
    val days = totalMinutes / (60L * 24L)
    val hours = (totalMinutes % (60L * 24L)) / 60L
    val minutes = totalMinutes % 60L
    return when {
        days > 0L -> "Restam ${days}d ${hours}h"
        hours > 0L -> "Restam ${hours}h ${minutes}min"
        else -> "Restam ${minutes.coerceAtLeast(1L)} min"
    }
}
