package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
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

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.adminDashboardOverviewTab(
    summary: AdminDashboardSummary,
    weeklyStats: AdminWeeklyStats,
    period: AdminPeriod,
    onSelectPeriod: (AdminPeriod) -> Unit,
    growthBuckets: List<GrowthBucket>,
    activeAdminsCount: Int,
    pendingSealsCount: Int,
    announcements: List<OfficialAnnouncement> = emptyList(),
    isPrincipalAdmin: Boolean = false,
    onPublishAnnouncement: (title: String, message: String, severity: String) -> Unit = { _, _, _ -> },
    onToggleAnnouncement: (OfficialAnnouncement, Boolean) -> Unit = { _, _ -> },
    onDeleteAnnouncement: (OfficialAnnouncement) -> Unit = {},
    onOpenReports: () -> Unit,
    onOpenSeals: () -> Unit,
    onOpenAnalytics: () -> Unit
) {
    item {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Visão Geral em Tempo Real",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        AdminLivePill()
                    }
                    Text(
                        text = "${summary.newUsers7d} novo(s) cadastro(s) nos últimos 7 dias · $activeAdminsCount admin(s) ativos",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
                OutlinedButton(onClick = onOpenAnalytics) {
                    Text("Relatórios")
                }
            }
        }
    }

    item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminMetricCard(
                    title = "Usuários cadastrados",
                    value = summary.totalUsers.toString(),
                    subtitle = "${summary.verifiedUsers} verificado(s)",
                    icon = Icons.Rounded.Group,
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                AdminMetricCard(
                    title = "Usuários ativos",
                    value = summary.activeUsers.toString(),
                    subtitle = "${summary.suspendedUsers} susp. · ${summary.bannedUsers} ban.",
                    icon = Icons.Rounded.CheckCircle,
                    accent = AdminStatusSuccess,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminMetricCard(
                    title = "Novos cadastros",
                    value = "+${summary.newUsers30d}",
                    subtitle = "+${summary.newUsers7d} nos últimos 7d",
                    icon = Icons.Rounded.PersonAdd,
                    accent = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                AdminMetricCard(
                    title = "Publicações",
                    value = summary.totalPosts.toString(),
                    subtitle = "${summary.hiddenPosts} ocultada(s)",
                    icon = Icons.Rounded.GridView,
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminMetricCard(
                    title = "Total de vídeos",
                    value = summary.totalVideos.toString(),
                    subtitle = "${summary.totalReels} Reels · ${summary.totalStories} Stories",
                    icon = Icons.Rounded.PlayCircle,
                    accent = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                AdminMetricCard(
                    title = "Comentários",
                    value = summary.totalComments.toString(),
                    subtitle = "${summary.totalLikes} curtidas",
                    icon = Icons.Rounded.ChatBubble,
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminMetricCard(
                    title = "Denúncias pendentes",
                    value = (summary.pendingReports + summary.inReviewReports).toString(),
                    subtitle = "${summary.highPriorityReports} prioridade alta",
                    icon = Icons.Rounded.Flag,
                    accent = if (summary.pendingReports > 0) AdminStatusDanger else AdminStatusSuccess,
                    modifier = Modifier.weight(1f)
                )
                AdminMetricCard(
                    title = "Pedidos de selo",
                    value = pendingSealsCount.toString(),
                    subtitle = "Verificação gratuita",
                    icon = Icons.Rounded.Verified,
                    accent = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (summary.pendingReports > 0 || pendingSealsCount > 0) {
        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (summary.pendingReports > 0) {
                    OutlinedButton(onClick = onOpenReports) {
                        Icon(Icons.Rounded.Flag, null, modifier = Modifier.size(16.dp), tint = AdminStatusDanger)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Analisar ${summary.pendingReports} denúncia(s)")
                    }
                }
                if (pendingSealsCount > 0) {
                    OutlinedButton(onClick = onOpenSeals) {
                        Icon(Icons.Rounded.Verified, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Avaliar $pendingSealsCount selo(s)")
                    }
                }
            }
        }
    }

    item {
        AdminWeeklySummaryCard(weeklyStats = weeklyStats)
    }

    item {
        AdminOfficialAnnouncementsCard(
            announcements = announcements,
            isPrincipalAdmin = isPrincipalAdmin,
            onPublish = onPublishAnnouncement,
            onToggleActive = onToggleAnnouncement,
            onDelete = onDeleteAnnouncement
        )
    }

    item {
        AdminGrowthChartCard(
            title = "Crescimento da Plataforma",
            subtitle = "Dados reais de cadastros e publicações no banco de dados",
            period = period,
            onSelectPeriod = onSelectPeriod,
            buckets = growthBuckets
        )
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
                MiniStatTile(Icons.Rounded.PersonAdd, "Novos users", "+${weeklyStats.newUsers}", Modifier.weight(1f))
                MiniStatTile(Icons.Rounded.GridView, "Posts", "+${weeklyStats.newPosts}", Modifier.weight(1f))
                MiniStatTile(Icons.Rounded.PlayCircle, "Reels", "+${weeklyStats.newReels}", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStatTile(Icons.Rounded.AutoGraph, "Stories", "+${weeklyStats.newStories}", Modifier.weight(1f))
                MiniStatTile(Icons.Rounded.Flag, "Den. abertas", weeklyStats.openReports.toString(), Modifier.weight(1f))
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
                    MiniStatTile(Icons.Rounded.Share, "Compart.", summary.totalShares.toString(), Modifier.weight(1f))
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Média de interações por publicação/Reel", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = String.format(Locale("pt", "BR"), "%.1f", summary.avgEngagementPerPost),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Conteúdos ativos (Posts / Reels / Stories)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "${posts.count { !it.hidden }} / ${reels.size} / ${stories.size}",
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
                        Text("Posts", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.55f))
                        Text("Reels", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.55f))
                        Text("Interações", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.75f))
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
                            Text(rank.postsCount.toString(), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(0.55f))
                            Text(rank.reelsCount.toString(), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(0.55f))
                            Text(rank.engagementReceived.toString(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(0.75f))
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
                    text = "Por tipo: Usuários ${reportsByType["USER"] ?: 0} · Conversas ${reportsByType["CHAT"] ?: 0} · Mensagens ${reportsByType["MESSAGE"] ?: 0} · Posts ${reportsByType["POST"] ?: 0} · Comentários ${reportsByType["COMMENT"] ?: 0} · Reels ${reportsByType["REEL"] ?: 0} · Stories ${reportsByType["STORY"] ?: 0}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Ações registradas: $removedActions remoções/ocultações · $userDisciplineActions medidas em contas · ${auditLogs.size} logs totais · ${users.count { it.banned }} banido(s)",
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
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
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
    val userBarColor = MaterialTheme.colorScheme.primary
    val contentLineColor = MaterialTheme.colorScheme.secondary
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
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AdminPeriod.entries.forEach { p ->
                    FilterChip(
                        selected = period == p,
                        onClick = { onSelectPeriod(p) },
                        label = { Text(p.label) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                LegendDot(userBarColor, "Novos usuários")
                LegendDot(contentLineColor, "Publicações / Reels / Stories")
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
                // Horizontal guide lines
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
                buckets.forEachIndexed { idx, bucket ->
                    val cx = idx * slot + slot / 2f
                    val uH = (bucket.usersCount.toFloat() / maxVal) * drawH
                    drawRoundRect(
                        color = userBarColor,
                        topLeft = Offset(cx - barW / 2f, topPad + drawH - uH),
                        size = Size(barW, uH.coerceAtLeast(4f)),
                        cornerRadius = CornerRadius(8f, 8f)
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
