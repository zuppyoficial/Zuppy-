package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ActiveUserRank
import com.example.data.AdminAnalytics
import com.example.data.AdminAuditLog
import com.example.data.AdminDashboardSummary
import com.example.data.AdminPeriod
import com.example.data.GrowthBucket
import com.example.data.OfficialAnnouncement
import com.example.data.Post
import com.example.data.Reel
import com.example.data.SafetyReport
import com.example.data.Story
import com.example.data.UserProfile
import com.example.data.formatRelativeTime
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.ZuppyAvatar
import com.example.ui.components.ZuppyPillBadge
import java.util.Locale

internal data class AdminWeeklyStats(
    val newUsers: Int = 0,
    val newPosts: Int = 0,
    val newReels: Int = 0,
    val newStories: Int = 0,
    val openReports: Int = 0,
    val resolvedReports: Int = 0
)

private fun pluralPt(count: Int, singular: String, plural: String): String {
    return if (count == 1) "$count $singular" else "$count $plural"
}

private fun pluralPtLong(count: Long, singular: String, plural: String): String {
    return if (count == 1L) "$count $singular" else "$count $plural"
}

private fun auditActionPresentation(action: String): Pair<String, Color> = when (action) {
    "SUSPEND_USER" -> "Usuário suspenso" to AdminStatusDanger
    "REACTIVATE_USER" -> "Conta reativada" to AdminStatusSuccess
    "WARN_USER" -> "Advertência enviada" to AdminStatusWarning
    "BAN_USER" -> "Usuário banido" to AdminStatusDanger
    "UNBAN_USER" -> "Banimento removido" to AdminStatusSuccess
    "HIDE_POST" -> "Publicação ocultada" to AdminPink
    "RESTORE_POST" -> "Publicação restaurada" to AdminStatusSuccess
    "DELETE_POST" -> "Publicação excluída" to AdminStatusDanger
    "DELETE_STORY" -> "Story excluído" to AdminStatusDanger
    "DELETE_COMMENT" -> "Comentário excluído" to AdminStatusDanger
    "VERIFY_USER" -> "Selo concedido" to AdminBrightBlue
    "REVOKE_VERIFICATION" -> "Selo revogado" to AdminStatusWarning
    "APPROVE_APPEAL" -> "Apelação aprovada" to AdminStatusSuccess
    "REJECT_APPEAL" -> "Apelação recusada" to AdminStatusDanger
    "REPORT_RESOLVED" -> "Denúncia resolvida" to AdminStatusSuccess
    "REPORT_DISMISSED" -> "Denúncia descartada" to AdminBlueGray
    "REPORT_IN_REVIEW" -> "Denúncia em análise" to AdminBrightBlue
    "CHAT_MESSAGE_HIDDEN" -> "Mensagem ocultada" to AdminPink
    "UPDATE_PLATFORM_SETTINGS" -> "Configurações atualizadas" to AdminPurpleSoft
    "ADD_ADMIN" -> "Administrador adicionado" to AdminBrightBlue
    "UPDATE_ADMIN" -> "Permissões atualizadas" to AdminPurpleSoft
    "REMOVE_ADMIN" -> "Administrador removido" to AdminStatusDanger
    "SEND_ADMIN_INVITE" -> "Convite enviado" to AdminBrightBlue
    "CANCEL_ADMIN_INVITE" -> "Convite cancelado" to AdminBlueGray
    "ACCEPT_ADMIN_INVITE" -> "Convite aceito" to AdminStatusSuccess
    "SUPPORT_STATUS_UPDATE" -> "Suporte atualizado" to AdminBrightBlue
    "VIEW_VERIFICATION_DOC" -> "Documento verificado" to AdminPurpleSoft
    "DELETE_VERIFICATION_DOC" -> "Documento removido" to AdminBlueGray
    else -> {
        val clean = action.replace('_', ' ').lowercase(Locale("pt", "BR"))
            .replaceFirstChar { it.titlecase(Locale("pt", "BR")) }
        (clean.ifBlank { "Atividade registrada" }) to AdminBrightBlue
    }
}

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.adminDashboardOverviewTab(
    summary: AdminDashboardSummary,
    weeklyStats: AdminWeeklyStats,
    period: AdminPeriod,
    onSelectPeriod: (AdminPeriod) -> Unit,
    growthBuckets: List<GrowthBucket>,
    activeAdminsCount: Int,
    pendingSealsCount: Int,
    totalPolls: Int = 0,
    totalAlertsCount: Int = 0,
    recentLogs: List<AdminAuditLog> = emptyList(),
    announcements: List<OfficialAnnouncement> = emptyList(),
    isPrincipalAdmin: Boolean = false,
    onPublishAnnouncement: (title: String, message: String, severity: String) -> Unit = { _, _, _ -> },
    onToggleAnnouncement: (OfficialAnnouncement, Boolean) -> Unit = { _, _ -> },
    onDeleteAnnouncement: (OfficialAnnouncement) -> Unit = {},
    onOpenReports: () -> Unit,
    onOpenSeals: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenHiddenPosts: () -> Unit = {},
    onOpenSuspendedUsers: () -> Unit = {},
    onOpenBannedUsers: () -> Unit = {},
    onOpenAlerts: () -> Unit = {}
) {
    // 1. Real-time overview hero card (single-line "Ao vivo" badge + high-contrast CTA)
    item {
        val openReportsCount = summary.pendingReports + summary.inReviewReports
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, AdminBrightBlue.copy(alpha = 0.28f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                AdminPrimaryBlue.copy(alpha = 0.22f),
                                AdminPurple.copy(alpha = 0.16f),
                                AdminPink.copy(alpha = 0.10f)
                            )
                        )
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Visão Geral em Tempo Real",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        AdminLivePill(text = "Ao vivo")
                    }
                    Text(
                        text = "${pluralPt(summary.newUsers7d, "novo cadastro", "novos cadastros")} nos últimos 7 dias • ${pluralPt(activeAdminsCount, "administrador ativo", "administradores ativos")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenAnalytics() }
                                .testTag("admin_hero_view_reports")
                        ) {
                            Row(
                                modifier = Modifier
                                    .background(
                                        Brush.linearGradient(listOf(AdminPrimaryBlue, AdminPurple))
                                    )
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Ver relatórios",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        if (openReportsCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AdminStatusDanger.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, AdminStatusDanger.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onOpenReports() }
                            ) {
                                Text(
                                    text = pluralPt(openReportsCount, "denúncia", "denúncias"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = AdminStatusDanger,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // 2. Standardized 2-column metric grid (8 core KPIs)
    item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminMetricCard(
                    title = "Usuários cadastrados",
                    value = summary.totalUsers.toString(),
                    subtitle = pluralPt(summary.verifiedUsers, "usuário verificado", "usuários verificados"),
                    icon = Icons.Rounded.Group,
                    accent = AdminBrightBlue,
                    modifier = Modifier.weight(1f)
                )
                AdminMetricCard(
                    title = "Usuários ativos",
                    value = summary.activeUsers.toString(),
                    subtitle = "${pluralPt(summary.suspendedUsers, "suspenso", "suspensos")} • ${pluralPt(summary.bannedUsers, "banido", "banidos")}",
                    icon = Icons.Rounded.CheckCircle,
                    accent = AdminPurpleSoft,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminMetricCard(
                    title = "Novos cadastros",
                    value = "+${summary.newUsers30d}",
                    subtitle = "+${summary.newUsers7d} nos últimos 7 dias",
                    icon = Icons.Rounded.PersonAdd,
                    accent = AdminPink,
                    modifier = Modifier.weight(1f)
                )
                AdminMetricCard(
                    title = "Publicações",
                    value = summary.totalPosts.toString(),
                    subtitle = pluralPt(summary.hiddenPosts, "publicação oculta", "publicações ocultas"),
                    icon = Icons.Rounded.GridView,
                    accent = AdminBrightBlue,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminMetricCard(
                    title = "Stories ativos",
                    value = summary.totalStories.toString(),
                    subtitle = pluralPt(summary.totalPosts, "publicação no feed", "publicações no feed"),
                    icon = Icons.Rounded.AutoGraph,
                    accent = AdminPurpleSoft,
                    modifier = Modifier.weight(1f)
                )
                AdminMetricCard(
                    title = "Comentários",
                    value = summary.totalComments.toString(),
                    subtitle = pluralPtLong(summary.totalLikes, "curtida registrada", "curtidas registradas"),
                    icon = Icons.Rounded.ChatBubble,
                    accent = AdminBrightBlue,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminMetricCard(
                    title = "Curtidas",
                    value = summary.totalLikes.toString(),
                    subtitle = pluralPtLong(summary.totalShares, "compartilhamento", "compartilhamentos"),
                    icon = Icons.Rounded.Favorite,
                    accent = AdminPink,
                    modifier = Modifier.weight(1f)
                )
                AdminMetricCard(
                    title = "Enquetes",
                    value = totalPolls.toString(),
                    subtitle = pluralPt(totalPolls, "enquete publicada", "enquetes publicadas"),
                    icon = Icons.Rounded.Poll,
                    accent = AdminPurpleSoft,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    // 3. Administrative shortcuts for urgent/important tasks
    item {
        AdminShortcutsCard(
            pendingReportsCount = summary.pendingReports + summary.inReviewReports,
            hiddenPostsCount = summary.hiddenPosts,
            suspendedUsersCount = summary.suspendedUsers,
            bannedUsersCount = summary.bannedUsers,
            pendingSealsCount = pendingSealsCount,
            recentAlertsCount = totalAlertsCount,
            onOpenReports = onOpenReports,
            onOpenHiddenPosts = onOpenHiddenPosts,
            onOpenSuspendedUsers = onOpenSuspendedUsers,
            onOpenBannedUsers = onOpenBannedUsers,
            onOpenSeals = onOpenSeals,
            onOpenAlerts = onOpenAlerts
        )
    }

    // 4. Growth chart (7-day default with neon blue / purple / pink styling)
    item {
        AdminGrowthChartCard(
            title = "Crescimento da Plataforma",
            subtitle = "Novos cadastros e publicações registrados no banco de dados",
            period = period,
            onSelectPeriod = onSelectPeriod,
            buckets = growthBuckets
        )
    }

    // 5. Recent activity / real audit log timeline
    item {
        AdminRecentActivityCard(
            logs = recentLogs,
            onOpenAlerts = onOpenAlerts
        )
    }

    // 6. Weekly summary
    item {
        AdminWeeklySummaryCard(weeklyStats = weeklyStats)
    }

    // 7. Official announcements
    item {
        AdminOfficialAnnouncementsCard(
            announcements = announcements,
            isPrincipalAdmin = isPrincipalAdmin,
            onPublish = onPublishAnnouncement,
            onToggleActive = onToggleAnnouncement,
            onDelete = onDeleteAnnouncement
        )
    }
}

@Composable
private fun AdminShortcutsCard(
    pendingReportsCount: Int,
    hiddenPostsCount: Int,
    suspendedUsersCount: Int,
    bannedUsersCount: Int,
    pendingSealsCount: Int,
    recentAlertsCount: Int,
    onOpenReports: () -> Unit,
    onOpenHiddenPosts: () -> Unit,
    onOpenSuspendedUsers: () -> Unit,
    onOpenBannedUsers: () -> Unit,
    onOpenSeals: () -> Unit,
    onOpenAlerts: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Shield, null, tint = AdminBrightBlue, modifier = Modifier.size(20.dp))
                Column {
                    Text(
                        text = "Ações e moderação",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Atalhos rápidos para tarefas prioritárias",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            AdminShortcutRow(
                icon = Icons.Rounded.Flag,
                label = "Denúncias pendentes",
                count = pendingReportsCount,
                urgent = pendingReportsCount > 0,
                onClick = onOpenReports
            )
            AdminShortcutRow(
                icon = Icons.Rounded.VisibilityOff,
                label = "Conteúdo em moderação",
                count = hiddenPostsCount,
                urgent = hiddenPostsCount > 0,
                onClick = onOpenHiddenPosts
            )
            AdminShortcutRow(
                icon = Icons.Rounded.PauseCircle,
                label = "Usuários suspensos",
                count = suspendedUsersCount,
                urgent = suspendedUsersCount > 0,
                onClick = onOpenSuspendedUsers
            )
            AdminShortcutRow(
                icon = Icons.Rounded.Block,
                label = "Usuários banidos",
                count = bannedUsersCount,
                urgent = bannedUsersCount > 0,
                onClick = onOpenBannedUsers
            )
            AdminShortcutRow(
                icon = Icons.Rounded.Verified,
                label = "Pedidos de verificação",
                count = pendingSealsCount,
                urgent = pendingSealsCount > 0,
                accentColor = AdminBrightBlue,
                onClick = onOpenSeals
            )
            AdminShortcutRow(
                icon = Icons.Rounded.NotificationsActive,
                label = "Alertas recentes",
                count = recentAlertsCount,
                urgent = recentAlertsCount > 0,
                onClick = onOpenAlerts
            )
        }
    }
}

@Composable
private fun AdminShortcutRow(
    icon: ImageVector,
    label: String,
    count: Int,
    urgent: Boolean,
    accentColor: Color = AdminPink,
    onClick: () -> Unit
) {
    val rowShape = RoundedCornerShape(12.dp)
    val badgeColor = if (urgent) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        shape = rowShape,
        color = if (urgent) accentColor.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = 1.dp,
            color = if (urgent) accentColor.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(rowShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(badgeColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(18.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (urgent) FontWeight.SemiBold else FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        if (urgent) accentColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    )
                    .padding(horizontal = 10.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (urgent) Color.White else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun AdminRecentActivityCard(
    logs: List<AdminAuditLog>,
    onOpenAlerts: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.History, null, tint = AdminPurpleSoft, modifier = Modifier.size(20.dp))
                    Column {
                        Text(
                            text = "Atividade recente",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Últimos eventos registrados na moderação",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                TextButton(
                    onClick = onOpenAlerts,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = "Ver alertas",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = AdminBrightBlue
                    )
                }
            }
            if (logs.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Nenhuma atividade administrativa registrada ainda.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                logs.forEachIndexed { idx, log ->
                    val (actionLabel, accent) = auditActionPresentation(log.action)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 5.dp)
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(accent)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = actionLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = formatRelativeTime(log.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            val secondary = buildString {
                                if (log.adminName.isNotBlank()) append(log.adminName)
                                if (log.details.isNotBlank()) {
                                    if (isNotEmpty()) append(" • ")
                                    append(log.details)
                                }
                            }
                            if (secondary.isNotBlank()) {
                                Text(
                                    text = secondary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (idx < logs.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminWeeklySummaryCard(weeklyStats: AdminWeeklyStats) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.TrendingUp, null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text(
                        text = "Resumo Semanal (últimos 7 dias)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Atividade recente de usuários, conteúdo e moderação",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStatTile(Icons.Rounded.PersonAdd, "Novos cadastros", "+${weeklyStats.newUsers}", Modifier.weight(1f))
                MiniStatTile(Icons.Rounded.GridView, "Publicações", "+${weeklyStats.newPosts}", Modifier.weight(1f))
                MiniStatTile(Icons.Rounded.AutoGraph, "Stories", "+${weeklyStats.newStories}", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStatTile(Icons.Rounded.Flag, "Denúncias abertas", weeklyStats.openReports.toString(), Modifier.weight(1f))
                MiniStatTile(Icons.Rounded.CheckCircle, "Resolvidas", weeklyStats.resolvedReports.toString(), Modifier.weight(1f))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminOfficialAnnouncementsCard(
    announcements: List<OfficialAnnouncement>,
    isPrincipalAdmin: Boolean,
    onPublish: (title: String, message: String, severity: String) -> Unit,
    onToggleActive: (OfficialAnnouncement, Boolean) -> Unit,
    onDelete: (OfficialAnnouncement) -> Unit
) {
    var showPublishDialog by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Campaign, null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(
                            text = "Avisos Oficiais do Zuppy",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Banner exibido no topo do Feed para todos os usuários",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (isPrincipalAdmin) {
                    Button(
                        onClick = { showPublishDialog = true },
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Novo")
                    }
                }
            }

            if (announcements.isEmpty()) {
                Text(
                    text = "Nenhum aviso oficial publicado ainda.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                announcements.forEach { item ->
                    val badgeColor = when (item.severity) {
                        "ALERT" -> AdminStatusDanger
                        "UPDATE" -> AdminStatusSuccess
                        else -> MaterialTheme.colorScheme.primary
                    }
                    val badgeLabel = when (item.severity) {
                        "ALERT" -> "Alerta"
                        "UPDATE" -> "Novidade"
                        else -> "Aviso"
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ZuppyPillBadge(badgeLabel, badgeColor.copy(alpha = 0.16f), badgeColor)
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isPrincipalAdmin) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Switch(
                                            checked = item.active,
                                            onCheckedChange = { onToggleActive(item, it) }
                                        )
                                        IconButton(onClick = { onDelete(item) }) {
                                            Icon(
                                                Icons.Rounded.Delete,
                                                contentDescription = "Excluir aviso",
                                                tint = AdminStatusDanger
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = item.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (item.active) "Visível no Feed" else "Pausado",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.active) AdminStatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPublishDialog) {
        var title by remember { mutableStateOf("") }
        var message by remember { mutableStateOf("") }
        var severity by remember { mutableStateOf("INFO") }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showPublishDialog = false },
            title = { Text("Enviar aviso oficial") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            title = it.take(80)
                            error = null
                        },
                        label = { Text("Título do aviso") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = message,
                        onValueChange = {
                            message = it.take(280)
                            error = null
                        },
                        label = { Text("Mensagem para a comunidade") },
                        minLines = 3,
                        maxLines = 5,
                        isError = error != null,
                        supportingText = error?.let { msg -> { Text(msg) } },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Tipo", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("INFO" to "Aviso", "UPDATE" to "Novidade", "ALERT" to "Alerta").forEach { (key, label) ->
                            FilterChip(
                                selected = severity == key,
                                onClick = { severity = key },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.trim().length < 3 || message.trim().length < 5) {
                            error = "Preencha título (mín. 3) e mensagem (mín. 5 caracteres)."
                            return@Button
                        }
                        onPublish(title.trim(), message.trim(), severity)
                        showPublishDialog = false
                    }
                ) { Text("Publicar") }
            },
            dismissButton = {
                TextButton(onClick = { showPublishDialog = false }) { Text("Cancelar") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.adminAnalyticsReportsTab(
    users: List<UserProfile>,
    posts: List<Post>,
    reels: List<Reel>,
    stories: List<Story>,
    reports: List<SafetyReport>,
    auditLogs: List<AdminAuditLog>,
    period: AdminPeriod,
    onSelectPeriod: (AdminPeriod) -> Unit,
    growthBuckets: List<GrowthBucket>,
    summary: AdminDashboardSummary,
    topUsers: List<ActiveUserRank>
) {
    item {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Relatórios e Estatísticas",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Indicadores 100% calculados com registros reais do Zuppy em tempo real.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    item {
        AdminGrowthChartCard(
            title = "Crescimento de Usuários & Publicações",
            subtitle = "Alterne entre visão diária, semanal e mensal",
            period = period,
            onSelectPeriod = onSelectPeriod,
            buckets = growthBuckets
        )
    }

    // Engagement Metrics
    item {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.AutoGraph, null, tint = MaterialTheme.colorScheme.primary)
                    Text("Engajamento da Comunidade", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MiniStatTile(Icons.Rounded.Favorite, "Curtidas", summary.totalLikes.toString(), Modifier.weight(1f))
                    MiniStatTile(Icons.Rounded.ChatBubble, "Comentários", summary.totalComments.toString(), Modifier.weight(1f))
                    MiniStatTile(Icons.Rounded.Share, "Envios", summary.totalShares.toString(), Modifier.weight(1f))
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Média de interações por publicação",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Text(
                        text = String.format(Locale("pt", "BR"), "%.1f", summary.avgEngagementPerPost),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Conteúdos ativos (Posts / Enquetes / Stories)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Text(
                        text = "${posts.count { !it.hidden }} / ${posts.count { it.hasPoll() }} / ${stories.size}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    // Most Active Users Table
    item {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.TrendingUp, null, tint = MaterialTheme.colorScheme.primary)
                    Text("Usuários Mais Ativos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                if (topUsers.isEmpty()) {
                    Text("Nenhum usuário cadastrado ainda.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Usuário", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.7f))
                        Text("Posts", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.75f))
                        Text("Interações", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.85f))
                    }
                    topUsers.forEachIndexed { idx, rank ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1.7f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "#${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                ZuppyAvatar(rank.user.avatarKey, rank.user.displayName, size = 30.dp)
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = rank.user.displayName,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        rank.user.activeBadgeType()?.let { b -> VerifiedBadge(badgeType = b, size = 13.dp) }
                                    }
                                    Text(
                                        text = "@${rank.user.handle}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                            Text(rank.postsCount.toString(), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(0.75f))
                            Text(rank.engagementReceived.toString(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(0.85f))
                        }
                        if (idx < topUsers.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }
    }

    // Moderation Reports Summary
    item {
        val reportsByType = reports.groupingBy { it.targetType }.eachCount()
        val reportsByPriority = reports.groupingBy { AdminAnalytics.effectivePriority(it) }.eachCount()
        val removedActions = auditLogs.count { it.action.startsWith("DELETE_") || it.action == "HIDE_POST" }
        val userDisciplineActions = auditLogs.count { it.action in setOf("SUSPEND_USER", "BAN_USER", "REACTIVATE_USER", "UNBAN_USER") }
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Shield, null, tint = MaterialTheme.colorScheme.primary)
                    Text("Relatório de Moderação", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Taxa de resolução de denúncias", style = MaterialTheme.typography.bodySmall)
                    Text("${summary.resolutionRatePercent}%", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                LinearProgressIndicator(
                    progress = { summary.resolutionRatePercent / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ZuppyPillBadge("Alta: ${reportsByPriority["HIGH"] ?: 0}", AdminStatusDanger.copy(alpha = 0.14f), AdminStatusDanger)
                    ZuppyPillBadge("Média: ${reportsByPriority["MEDIUM"] ?: 0}", AdminStatusWarning.copy(alpha = 0.14f), AdminStatusWarning)
                    ZuppyPillBadge("Baixa: ${reportsByPriority["LOW"] ?: 0}", MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), MaterialTheme.colorScheme.primary)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Por tipo: Usuários ${reportsByType["USER"] ?: 0} · Conversas ${reportsByType["CHAT"] ?: 0} · Mensagens ${reportsByType["MESSAGE"] ?: 0} · Posts ${reportsByType["POST"] ?: 0} · Comentários ${reportsByType["COMMENT"] ?: 0} · Stories ${reportsByType["STORY"] ?: 0}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Ações registradas: ${pluralPt(removedActions, "remoção ou ocultação", "remoções e ocultações")} • ${pluralPt(userDisciplineActions, "medida em conta", "medidas em contas")} • ${pluralPt(auditLogs.size, "registro total", "registros totais")} • ${pluralPt(users.count { it.banned }, "banido", "banidos")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MiniStatTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun AdminGrowthChartCard(
    title: String,
    subtitle: String,
    period: AdminPeriod,
    onSelectPeriod: (AdminPeriod) -> Unit,
    buckets: List<GrowthBucket>
) {
    val barTopColor = AdminBrightBlue
    val barBottomColor = AdminPurple
    val contentLineColor = AdminPink
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val maxVal = buckets.maxOfOrNull { maxOf(it.usersCount, it.contentCount) }?.coerceAtLeast(1) ?: 1

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AdminPeriod.entries.forEach { p ->
                    val selected = period == p
                    val pillShape = RoundedCornerShape(999.dp)
                    Surface(
                        shape = pillShape,
                        color = if (selected) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(pillShape)
                            .clickable { onSelectPeriod(p) }
                    ) {
                        Text(
                            text = p.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .then(
                                    if (selected) Modifier.background(
                                        Brush.linearGradient(listOf(AdminPrimaryBlue, AdminPurple))
                                    ) else Modifier
                                )
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                LegendDot(barTopColor, "Novos cadastros")
                LegendDot(contentLineColor, "Publicações e stories")
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(165.dp)
            ) {
                if (buckets.isEmpty()) return@Canvas
                val topPad = 14f
                val bottomPad = 8f
                val drawH = (size.height - topPad - bottomPad).coerceAtLeast(10f)
                repeat(4) { i ->
                    val y = topPad + (drawH * i / 3f)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.5f
                    )
                }
                val slot = size.width / buckets.size
                val barW = slot * 0.44f
                val path = Path()
                val barBrush = Brush.verticalGradient(listOf(barTopColor, barBottomColor))
                buckets.forEachIndexed { idx, bucket ->
                    val cx = idx * slot + slot / 2f
                    val uH = (bucket.usersCount.toFloat() / maxVal) * drawH
                    drawRoundRect(
                        brush = barBrush,
                        topLeft = Offset(cx - barW / 2f, topPad + drawH - uH),
                        size = Size(barW, uH.coerceAtLeast(5f)),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    val cY = topPad + drawH - ((bucket.contentCount.toFloat() / maxVal) * drawH)
                    if (idx == 0) path.moveTo(cx, cY) else path.lineTo(cx, cY)
                }
                drawPath(
                    path = path,
                    color = contentLineColor,
                    style = Stroke(width = 5f, cap = StrokeCap.Round)
                )
                buckets.forEachIndexed { idx, bucket ->
                    val cx = idx * slot + slot / 2f
                    val cY = topPad + drawH - ((bucket.contentCount.toFloat() / maxVal) * drawH)
                    drawCircle(color = contentLineColor, radius = 8f, center = Offset(cx, cY))
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                buckets.forEach { b ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${b.usersCount}/${b.contentCount}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = b.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
