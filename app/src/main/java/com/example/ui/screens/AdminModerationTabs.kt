package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AdminAnalytics
import com.example.data.AdminAuditLog
import com.example.data.AdminCommentItem
import com.example.data.Post
import com.example.data.Reel
import com.example.data.SafetyReport
import com.example.data.Story
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VerificationBadgeType
import com.example.data.VerificationRequest
import com.example.data.formatRelativeTime
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.ZuppyMediaImage
import com.example.ui.components.ZuppyPillBadge

internal fun LazyListScope.adminAlertsTab(
    reports: List<SafetyReport>,
    pendingVerifications: List<VerificationRequest>,
    suspendedUsers: List<UserProfile>,
    pendingAppealsCount: Int = 0,
    onJumpToTab: (Int) -> Unit
) {
    val openReports = reports.count { AdminAnalytics.isReportPending(it.status) }
    item {
        Text("Central de Notificações Administrativas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
    if (openReports == 0 && pendingVerifications.isEmpty() && suspendedUsers.isEmpty() && pendingAppealsCount == 0) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.NotificationsActive, null, tint = AdminStatusSuccess)
                    Text("Tudo em ordem! Nenhum alerta pendente no momento.", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
    if (openReports > 0) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.Flag, null, tint = AdminStatusDanger, modifier = Modifier.size(24.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("$openReports denúncia(s) aguardando análise", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Revise e remova conteúdos impróprios.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = { onJumpToTab(2) }) { Text("Abrir") }
                }
            }
        }
    }
    if (pendingVerifications.isNotEmpty()) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.Verified, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${pendingVerifications.size} pedido(s) de selo verificado", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Aprove ou recuse solicitações gratuitas pendentes.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = { onJumpToTab(3) }) { Text("Ver") }
                }
            }
        }
    }
    if (suspendedUsers.isNotEmpty()) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.Warning, null, tint = AdminStatusWarning, modifier = Modifier.size(24.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${suspendedUsers.size} conta(s) suspensa(s)/banida(s)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Acompanhe ou reative usuários na aba Usuários.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = { onJumpToTab(4) }) { Text("Gerir") }
                }
            }
        }
    }
    if (pendingAppealsCount > 0) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, AdminStatusWarning.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.Gavel, null, tint = AdminStatusWarning, modifier = Modifier.size(24.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("$pendingAppealsCount apelação(ões) aguardando análise", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Usuários suspensos ou banidos contestaram a decisão.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = { onJumpToTab(5) }) { Text("Analisar") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.adminPostsModerationTab(
    posts: List<Post>,
    selectedFilter: String,
    onSelectFilter: (String) -> Unit,
    verifiedBadgeMap: Map<String, VerificationBadgeType>,
    canHideContent: Boolean,
    canDeletePosts: Boolean,
    onToggleHidePost: (Post) -> Unit,
    onDeletePost: (Post) -> Unit
) {
    val filtered = posts.filter { post ->
        when (selectedFilter) {
            "HIDDEN" -> post.hidden
            "POLL" -> post.hasPoll()
            "PHOTO" -> !post.hasPoll() && post.mediaKeys.isNotEmpty()
            else -> true
        }
    }
    item {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Moderação de Publicações (${filtered.size}/${posts.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "ALL" to "Todas",
                    "HIDDEN" to "Ocultadas (${posts.count { it.hidden }})",
                    "PHOTO" to "Fotos",
                    "POLL" to "Enquetes (${posts.count { it.hasPoll() }})"
                )
                    .forEach { (key, label) ->
                        FilterChip(selected = selectedFilter == key, onClick = { onSelectFilter(key) }, label = { Text(label) })
                    }
            }
        }
    }
    if (filtered.isEmpty()) {
        item { Text("Nenhuma publicação encontrada nesse filtro.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
    } else {
        items(filtered, key = { it.id }) { post ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ZuppyMediaImage(
                            mediaKey = post.mediaKeys.firstOrNull().orEmpty(),
                            contentDescription = post.caption,
                            modifier = Modifier.size(60.dp).background(Color.Black, RoundedCornerShape(10.dp))
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("@${post.authorHandle}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                verifiedBadgeMap[post.authorId]?.let { badge -> VerifiedBadge(badgeType = badge, size = 14.dp) }
                                ZuppyPillBadge(post.mediaType, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.primary)
                            }
                            Text(post.caption.ifBlank { "Sem legenda" }, maxLines = 2, style = MaterialTheme.typography.bodySmall)
                            Text(
                                "${post.likesCount} curtidas · ${post.commentsCount} coment. · ${formatRelativeTime(post.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (canHideContent || canDeletePosts) {
                            IconButton(onClick = { onToggleHidePost(post) }) {
                                Icon(
                                    Icons.Rounded.VisibilityOff,
                                    if (post.hidden) "Restaurar publicação" else "Ocultar publicação",
                                    tint = if (post.hidden) AdminStatusWarning else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (canDeletePosts) {
                            IconButton(onClick = { onDeletePost(post) }) {
                                Icon(Icons.Rounded.Delete, "Remover publicação", tint = AdminStatusDanger)
                            }
                        }
                    }
                    if (post.hidden) {
                        Text(
                            text = "Ocultada pela moderação" + if (post.moderationReason.isNotBlank()) " — ${post.moderationReason}" else "",
                            color = AdminStatusWarning,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
    }
}

internal fun LazyListScope.adminReelsTab(
    reels: List<Reel>,
    verifiedBadgeMap: Map<String, VerificationBadgeType> = emptyMap(),
    onDeleteReel: (Reel) -> Unit
) {
    if (reels.isEmpty()) {
        item { Text("Nenhum Reel publicado na plataforma.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
    } else {
        items(reels, key = { it.id }) { reel ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ZuppyMediaImage(
                        mediaKey = reel.mediaKey,
                        contentDescription = reel.caption,
                        modifier = Modifier.size(56.dp).background(Color.Black, RoundedCornerShape(10.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.PlayCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Text("@${reel.authorHandle}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            verifiedBadgeMap[reel.authorId]?.let { badge -> VerifiedBadge(badgeType = badge, size = 14.dp) }
                        }
                        Text(reel.musicTitle, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                        Text("${reel.viewsCount} views · ${reel.likesCount} curtidas · ${reel.commentsCount} coment.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { onDeleteReel(reel) }) {
                        Icon(Icons.Rounded.Delete, "Remover Reel", tint = AdminStatusDanger)
                    }
                }
            }
        }
    }
}

internal fun LazyListScope.adminStoriesTab(
    stories: List<Story>,
    verifiedBadgeMap: Map<String, VerificationBadgeType> = emptyMap(),
    onDeleteStory: (Story) -> Unit
) {
    if (stories.isEmpty()) {
        item { Text("Nenhum Story ativo no momento.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
    } else {
        items(stories, key = { it.id }) { story ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ZuppyMediaImage(
                        mediaKey = story.mediaKey,
                        contentDescription = story.caption,
                        modifier = Modifier.size(54.dp).background(Color.Black, RoundedCornerShape(10.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Text("@${story.authorHandle}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            verifiedBadgeMap[story.authorId]?.let { badge -> VerifiedBadge(badgeType = badge, size = 14.dp) }
                        }
                        Text(story.caption.ifBlank { "Sem legenda" }, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                        Text(
                            if (story.permanentHighlight) "Destaque permanente · ${story.viewsCount} views"
                            else "Story 24h · ${story.viewsCount} views",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (story.permanentHighlight) AdminStatusWarning else MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { onDeleteStory(story) }) {
                        Icon(Icons.Rounded.Delete, "Remover Story", tint = AdminStatusDanger)
                    }
                }
            }
        }
    }
}

internal fun LazyListScope.adminCommentsTab(
    commentsState: UiState<List<AdminCommentItem>>,
    verifiedBadgeMap: Map<String, VerificationBadgeType> = emptyMap(),
    onRefresh: () -> Unit,
    onDeleteComment: (AdminCommentItem) -> Unit
) {
    item {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Moderação de Comentários", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Button(onClick = onRefresh) {
                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Atualizar")
            }
        }
    }
    when (commentsState) {
        is UiState.Loading -> {
            item {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text("Carregando comentários das publicações...")
                }
            }
        }
        is UiState.Error -> {
            item { Text(commentsState.message, color = MaterialTheme.colorScheme.error) }
        }
        is UiState.Success -> {
            val list = commentsState.data
            if (list.isEmpty()) {
                item {
                    Text("Nenhum comentário carregado ainda. Toque em Atualizar para buscar comentários recentes.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                items(list, key = { "${it.parentType}_${it.parentId}_${it.id}" }) { comment ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.ChatBubble, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("@${comment.authorHandle}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    verifiedBadgeMap[comment.authorId]?.let { badge -> VerifiedBadge(badgeType = badge, size = 14.dp) }
                                    Text("· ${comment.parentLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(comment.text, style = MaterialTheme.typography.bodyMedium)
                                Text(formatRelativeTime(comment.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDeleteComment(comment) }) {
                                Icon(Icons.Rounded.Delete, "Remover comentário", tint = AdminStatusDanger)
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun LazyListScope.adminAuditLogsTab(
    logs: List<AdminAuditLog>,
    onReviewLog: ((AdminAuditLog) -> Unit)? = null
) {
    item {
        Text("Registro Imutável de Ações (${logs.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
    if (logs.isEmpty()) {
        item {
            Text("Nenhuma ação administrativa registrada ainda. Cada alteração será gravada aqui automaticamente.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    } else {
        items(logs, key = { it.id }) { log ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.History, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(log.action, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        ZuppyPillBadge(log.targetType, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary)
                    }
                    Text(log.details, style = MaterialTheme.typography.bodyMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${log.adminName} · ${formatRelativeTime(log.createdAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        if (onReviewLog != null && log.action != "REVIEW_DECISION") {
                            OutlinedButton(onClick = { onReviewLog(log) }) {
                                Icon(Icons.Rounded.RateReview, null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Revisar")
                            }
                        }
                    }
                }
            }
        }
    }
}
