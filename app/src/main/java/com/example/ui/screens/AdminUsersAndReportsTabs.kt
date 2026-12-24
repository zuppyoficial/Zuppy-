package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdminAnalytics
import com.example.data.AdminRole
import com.example.data.ModerationAppeal
import com.example.data.SafetyReport
import com.example.data.SupportTicket
import com.example.data.UserProfile
import com.example.data.appealActionTypeLabel
import com.example.data.appealStatusLabel
import com.example.data.formatFullDateTime
import com.example.data.formatRelativeTime
import com.example.data.formatShortDate
import com.example.data.isCurrentlyOnline
import com.example.data.roleDisplayName
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.ZuppyAvatar
import com.example.ui.components.ZuppyPillBadge
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.adminUsersManagementTab(
    users: List<UserProfile>,
    userEmails: Map<String, String>,
    admins: List<AdminRole>,
    openReportsByUser: Map<String, Int> = emptyMap(),
    presenceNowMs: Long = System.currentTimeMillis(),
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    selectedFilter: String,
    onSelectFilter: (String) -> Unit,
    canSeals: Boolean,
    canManageRoles: Boolean,
    currentAdminUid: String = "",
    onViewProfile: (UserProfile) -> Unit,
    onOpenDetail: (UserProfile) -> Unit,
    onManageBadge: (UserProfile) -> Unit,
    onSuspendOrReactivate: (UserProfile) -> Unit,
    onWarnUser: (UserProfile) -> Unit = {},
    onBanOrUnban: (UserProfile) -> Unit,
    onManageRole: (UserProfile) -> Unit
) {
    val adminByUid = admins.associateBy { it.uid }
    val cleanQuery = searchQuery.trim().lowercase(Locale.ROOT)
    val usersWithOpenReportsCount = users.count { (openReportsByUser[it.uid.ifBlank { it.id }] ?: 0) > 0 }
    val filtered = users
        .filter { user ->
            val uid = user.uid.ifBlank { user.id }
            val email = userEmails[uid].orEmpty().lowercase(Locale.ROOT)
            val openCount = openReportsByUser[uid] ?: 0
            val matchesQuery = cleanQuery.isEmpty() ||
                user.displayName.lowercase(Locale.ROOT).contains(cleanQuery) ||
                user.handle.lowercase(Locale.ROOT).contains(cleanQuery) ||
                email.contains(cleanQuery)
            val matchesFilter = when (selectedFilter) {
                "REPORTED" -> openCount > 0
                "ACTIVE" -> !user.suspended && !user.banned
                "VERIFIED" -> user.activeBadgeType() != null
                "SUSPENDED" -> user.suspended && !user.banned
                "BANNED" -> user.banned
                else -> true
            }
            matchesQuery && matchesFilter
        }
        .sortedByDescending { openReportsByUser[it.uid.ifBlank { it.id }] ?: 0 }

    item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Gerenciamento de Usuários (${filtered.size}/${users.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                modifier = Modifier.fillMaxWidth().testTag("admin_users_search_input"),
                placeholder = { Text("Buscar por nome, @usuário ou e-mail...") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Close, "Limpar busca")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    "ALL" to "Todos (${users.size})",
                    "REPORTED" to "Com denúncias ($usersWithOpenReportsCount)",
                    "ACTIVE" to "Ativos (${users.count { !it.suspended && !it.banned }})",
                    "VERIFIED" to "Verificados (${users.count { it.activeBadgeType() != null }})",
                    "SUSPENDED" to "Suspensos (${users.count { it.suspended && !it.banned }})",
                    "BANNED" to "Banidos (${users.count { it.banned }})"
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = selectedFilter == key,
                        onClick = { onSelectFilter(key) },
                        label = { Text(label) }
                    )
                }
            }
        }
    }

    if (filtered.isEmpty()) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.PersonSearch, null, tint = MaterialTheme.colorScheme.primary)
                    Text("Nenhum usuário encontrado para esse filtro.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    } else {
        items(filtered, key = { "u_${it.uid.ifBlank { it.id }}" }) { user ->
            val uid = user.uid.ifBlank { user.id }
            val userBadge = user.activeBadgeType()
            val email = userEmails[uid].orEmpty()
            val adminRole = adminByUid[uid]
            val openReportCount = openReportsByUser[uid] ?: 0
            val statusLabel = when {
                user.banned -> "BANIDA"
                user.suspended -> "SUSPENSA"
                else -> "Ativa"
            }
            val statusColor = when {
                user.banned -> AdminStatusDanger
                user.suspended -> AdminStatusWarning
                else -> AdminStatusSuccess
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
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
                        ZuppyAvatar(user.avatarKey, user.displayName, size = 46.dp, online = user.isCurrentlyOnline(presenceNowMs))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = user.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (userBadge != null) VerifiedBadge(badgeType = userBadge, size = 15.dp)
                                ZuppyPillBadge(statusLabel, statusColor.copy(alpha = 0.14f), statusColor)
                                if (user.warningsCount > 0L) {
                                    ZuppyPillBadge(
                                        label = "⚠ ${user.warningsCount} aviso(s)",
                                        containerColor = AdminStatusWarning.copy(alpha = 0.16f),
                                        contentColor = AdminStatusWarning
                                    )
                                }
                                if (openReportCount > 0) {
                                    ZuppyPillBadge(
                                        label = "$openReportCount denúncia(s) aberta(s)",
                                        containerColor = AdminStatusDanger.copy(alpha = 0.16f),
                                        contentColor = AdminStatusDanger
                                    )
                                }
                            }
                            Text(
                                text = "@${user.handle} · Cadastro: ${formatShortDate(user.createdAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (email.isNotBlank()) {
                                Text(
                                    text = email,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (adminRole != null && adminRole.isActive) {
                                Text(
                                    text = "Equipe: ${roleDisplayName(adminRole.role)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    if (user.banned && user.banReason.isNotBlank()) {
                        Text(
                            text = "Motivo do banimento: ${user.banReason}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminStatusDanger
                        )
                    } else if (user.suspended) {
                        val untilSuffix = user.suspendedUntil?.let { " · até ${formatFullDateTime(it)}" }.orEmpty()
                        if (user.suspendReason.isNotBlank() || untilSuffix.isNotBlank()) {
                            Text(
                                text = "Suspensão$untilSuffix" + if (user.suspendReason.isNotBlank()) ": ${user.suspendReason}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = AdminStatusWarning
                            )
                        }
                    }
                    if (user.lastWarningReason.isNotBlank()) {
                        Text(
                            text = "Última advertência: ${user.lastWarningReason}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(onClick = { onOpenDetail(user) }) {
                            Icon(Icons.Rounded.Visibility, null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Detalhes")
                        }
                        OutlinedButton(onClick = { onViewProfile(user) }) {
                            Text("Perfil")
                        }
                        if (canSeals) {
                            OutlinedButton(onClick = { onManageBadge(user) }) {
                                Icon(
                                    Icons.Rounded.Verified,
                                    null,
                                    modifier = Modifier.size(15.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (userBadge != null) "Gerir selo" else "Dar selo")
                            }
                        }
                        if (canManageRoles) {
                            OutlinedButton(onClick = { onManageRole(user) }) {
                                Icon(Icons.Rounded.Shield, null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Permissão")
                            }
                        }
                        val isSelf = currentAdminUid.isNotBlank() && uid == currentAdminUid
                        OutlinedButton(
                            onClick = { onWarnUser(user) },
                            enabled = !isSelf,
                            modifier = Modifier.testTag("admin_warn_user_$uid")
                        ) {
                            Icon(
                                Icons.Rounded.Warning,
                                null,
                                modifier = Modifier.size(15.dp),
                                tint = if (isSelf) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                else AdminStatusWarning
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Advertir",
                                color = if (isSelf) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                else AdminStatusWarning
                            )
                        }
                        OutlinedButton(
                            onClick = { onSuspendOrReactivate(user) },
                            enabled = !isSelf,
                            modifier = Modifier.testTag("admin_suspend_user_$uid")
                        ) {
                            Text(
                                text = if (user.suspended || user.banned) "Reativar" else "Suspender",
                                color = if (isSelf) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                else if (user.suspended || user.banned) AdminStatusSuccess else AdminStatusWarning
                            )
                        }
                        OutlinedButton(
                            onClick = { onBanOrUnban(user) },
                            enabled = !isSelf,
                            modifier = Modifier.testTag("admin_ban_user_$uid")
                        ) {
                            Icon(
                                Icons.Rounded.Block,
                                null,
                                modifier = Modifier.size(15.dp),
                                tint = if (isSelf) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                else if (user.banned) AdminStatusSuccess else AdminStatusDanger
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (user.banned) "Desbanir" else "Banir",
                                color = if (isSelf) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                else if (user.banned) AdminStatusSuccess else AdminStatusDanger
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.adminReportsCenterTab(
    reports: List<SafetyReport>,
    supportTickets: List<SupportTicket> = emptyList(),
    statusFilter: String,
    onSelectStatus: (String) -> Unit,
    typeFilter: String,
    onSelectType: (String) -> Unit,
    priorityFilter: String,
    onSelectPriority: (String) -> Unit,
    onOpenDecision: (SafetyReport) -> Unit,
    onOpenSupportTicket: (SupportTicket) -> Unit = {}
) {
    val filtered = reports
        .filter { rep ->
            val okStatus = when (statusFilter) {
                "PENDING" -> AdminAnalytics.isReportPending(rep.status)
                "OPEN", "IN_REVIEW", "APPROVED", "REJECTED", "RESOLVED" -> rep.status == statusFilter
                else -> true
            }
            val okType = typeFilter == "ALL" || rep.targetType == typeFilter
            val okPriority = priorityFilter == "ALL" || AdminAnalytics.effectivePriority(rep) == priorityFilter
            okStatus && okType && okPriority
        }
        .sortedWith(
            compareBy<SafetyReport> {
                if (AdminAnalytics.isReportPending(it.status)) 0 else 1
            }.thenBy {
                when (AdminAnalytics.effectivePriority(it)) {
                    "HIGH" -> 0
                    "MEDIUM" -> 1
                    else -> 2
                }
            }.thenByDescending { AdminAnalytics.effectiveCreatedMs(it.createdAt) }
        )

    item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Central de Denúncias (${filtered.size}/${reports.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    "PENDING" to "Pendentes (${reports.count { AdminAnalytics.isReportPending(it.status) }})",
                    "ALL" to "Todas (${reports.size})",
                    "APPROVED" to "Aprovadas",
                    "REJECTED" to "Rejeitadas",
                    "RESOLVED" to "Resolvidas"
                ).forEach { (key, label) ->
                    FilterChip(selected = statusFilter == key, onClick = { onSelectStatus(key) }, label = { Text(label) })
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    "ALL" to "Todos tipos",
                    "USER" to "Usuários",
                    "CHAT" to "Conversas",
                    "MESSAGE" to "Mensagens",
                    "POST" to "Posts",
                    "COMMENT" to "Comentários",
                    "STORY" to "Stories"
                )
                    .forEach { (key, label) ->
                        FilterChip(selected = typeFilter == key, onClick = { onSelectType(key) }, label = { Text(label) })
                    }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("ALL" to "Todas prioridades", "HIGH" to "Alta", "MEDIUM" to "Média", "LOW" to "Baixa")
                    .forEach { (key, label) ->
                        FilterChip(selected = priorityFilter == key, onClick = { onSelectPriority(key) }, label = { Text(label) })
                    }
            }
        }
    }

    if (filtered.isEmpty()) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Nenhuma denúncia encontrada para esses filtros.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(18.dp)
                )
            }
        }
    } else {
        items(filtered, key = { it.id }) { report ->
            val priority = AdminAnalytics.effectivePriority(report)
            val priorityColor = when (priority) {
                "HIGH" -> AdminStatusDanger
                "LOW" -> MaterialTheme.colorScheme.primary
                else -> AdminStatusWarning
            }
            val statusColor = when (report.status) {
                "OPEN" -> AdminStatusWarning
                "IN_REVIEW" -> MaterialTheme.colorScheme.primary
                "REJECTED", "DISMISSED" -> MaterialTheme.colorScheme.onSurfaceVariant
                else -> AdminStatusSuccess
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Flag, null, tint = priorityColor, modifier = Modifier.size(18.dp))
                            Text(reportTargetTypeLabel(report.targetType), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            ZuppyPillBadge(
                                label = "Prior. ${AdminAnalytics.reportPriorityLabel(priority)}",
                                containerColor = priorityColor.copy(alpha = 0.14f),
                                contentColor = priorityColor
                            )
                        }
                        ZuppyPillBadge(
                            label = AdminAnalytics.reportStatusLabel(report.status),
                            containerColor = statusColor.copy(alpha = 0.15f),
                            contentColor = statusColor
                        )
                    }
                    Text(report.reason, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "Alvo: ${report.targetId} · ${formatRelativeTime(report.createdAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (report.resolutionNote.isNotBlank()) {
                        Text(
                            text = "Decisão: ${report.resolutionNote}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    val linkedTicket = remember(supportTickets, report.id, report.reporterId, report.targetId) {
                        supportTickets.firstOrNull { ticket ->
                            ticket.userId == report.reporterId && (
                                ticket.category == "DENUNCIA" ||
                                    ticket.lastMessageText.contains(report.targetId.substringBefore("__"))
                                )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(onClick = { onOpenDecision(report) }) {
                            Icon(Icons.Rounded.Gavel, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (AdminAnalytics.isReportPending(report.status)) "Analisar e Decidir" else "Revisar Decisão")
                        }
                        linkedTicket?.let { ticket ->
                            OutlinedButton(
                                onClick = { onOpenSupportTicket(ticket) }
                            ) {
                                Text("Abrir chamado")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminUserDetailDialog(
    user: UserProfile,
    email: String,
    adminRole: AdminRole?,
    onOpenLiveProfile: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Detalhes do Usuário") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ZuppyAvatar(user.avatarKey, user.displayName, size = 50.dp)
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(user.displayName, fontWeight = FontWeight.Bold)
                            user.activeBadgeType()?.let { VerifiedBadge(badgeType = it, size = 16.dp) }
                        }
                        Text("@${user.handle}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                HorizontalDivider()
                DetailLine("ID da conta", user.uid.ifBlank { user.id })
                DetailLine("E-mail", email.ifBlank { "Restrito ao Proprietário / não informado" })
                DetailLine("Data de cadastro", formatFullDateTime(user.createdAt))
                DetailLine("Seguidores / Seguindo / Posts", "${user.followersCount} / ${user.followingCount} / ${user.postsCount}")
                DetailLine("Conta privada", if (user.privateAccount) "Sim" else "Não")
                DetailLine("Selo", user.activeBadgeType()?.title ?: "Nenhum")
                DetailLine("Cargo administrativo", adminRole?.let { roleDisplayName(it.role) } ?: "Usuário comum")
                DetailLine(
                    "Situação",
                    when {
                        user.banned -> "BANIDA (${user.banReason.ifBlank { "sem motivo" }})"
                        user.suspended -> "SUSPENSA (${user.suspendReason.ifBlank { "sem motivo" }})"
                        else -> "Ativa"
                    }
                )
                if (user.bio.isNotBlank()) DetailLine("Bio", user.bio)
            }
        },
        confirmButton = {
            Button(onClick = {
                onDismiss()
                onOpenLiveProfile()
            }) { Text("Abrir perfil") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Fechar") }
        }
    )
}

@Composable
private fun DetailLine(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
    }
}

@Composable
internal fun AdminReasonActionDialog(
    title: String,
    subtitle: String,
    confirmLabel: String,
    requireReason: Boolean = false,
    destructive: Boolean = false,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    val displayError = localError ?: errorMessage
    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = reason,
                    onValueChange = {
                        reason = it.take(300)
                        localError = null
                    },
                    enabled = !isLoading,
                    label = { Text(if (requireReason) "Justificativa obrigatória" else "Justificativa (recomendada)") },
                    minLines = 2,
                    maxLines = 4,
                    isError = displayError != null,
                    supportingText = displayError?.let { msg -> { Text(msg, color = AdminStatusDanger) } },
                    modifier = Modifier.fillMaxWidth().testTag("admin_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isLoading,
                onClick = {
                    if (requireReason && reason.trim().length < 5) {
                        localError = "Informe pelo menos 5 caracteres."
                        return@Button
                    }
                    onConfirm(reason.trim())
                },
                colors = if (destructive) ButtonDefaults.buttonColors(containerColor = AdminStatusDanger) else ButtonDefaults.buttonColors(),
                modifier = Modifier.testTag("admin_reason_confirm_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Salvando...")
                } else {
                    Text(confirmLabel)
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !isLoading, onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AdminSuspendUserDialog(
    handle: String,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (reason: String, durationHours: Long?) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    var selectedHours by remember { mutableStateOf<Long?>(72L) }
    var localError by remember { mutableStateOf<String?>(null) }
    val displayError = localError ?: errorMessage
    val durations = remember {
        listOf(
            24L to "24 horas",
            72L to "3 dias",
            168L to "7 dias",
            720L to "30 dias",
            null to "Indeterminado"
        )
    }

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = { Text("Suspender @$handle?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "O usuário verá um aviso com o prazo e motivo escolhidos e poderá enviar uma apelação.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text("Prazo da suspensão", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    durations.forEach { (hours, label) ->
                        FilterChip(
                            selected = selectedHours == hours,
                            enabled = !isLoading,
                            onClick = { selectedHours = hours },
                            label = { Text(label) },
                            modifier = Modifier.testTag("suspend_duration_${hours ?: "indet"}")
                        )
                    }
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = {
                        reason = it.take(300)
                        localError = null
                    },
                    enabled = !isLoading,
                    label = { Text("Justificativa obrigatória") },
                    minLines = 2,
                    maxLines = 4,
                    isError = displayError != null,
                    supportingText = displayError?.let { msg -> { Text(msg, color = AdminStatusDanger) } },
                    modifier = Modifier.fillMaxWidth().testTag("admin_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isLoading,
                onClick = {
                    if (reason.trim().length < 5) {
                        localError = "Informe pelo menos 5 caracteres."
                        return@Button
                    }
                    onConfirm(reason.trim(), selectedHours)
                },
                colors = ButtonDefaults.buttonColors(containerColor = AdminStatusDanger),
                modifier = Modifier.testTag("admin_reason_confirm_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Salvando...")
                } else {
                    Text("Suspender")
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !isLoading, onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AdminReportDecisionDialog(
    report: SafetyReport,
    canHidePost: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (status: String, priority: String, note: String, hideTargetPost: Boolean, hideTargetMessage: Boolean) -> Unit
) {
    var selectedStatus by remember(report.id) { mutableStateOf(if (report.status == "OPEN") "APPROVED" else report.status) }
    var selectedPriority by remember(report.id) { mutableStateOf(AdminAnalytics.effectivePriority(report)) }
    var note by remember(report.id) { mutableStateOf(report.resolutionNote) }
    var hidePost by remember(report.id) { mutableStateOf(report.targetType == "POST" && canHidePost) }
    var hideMessage by remember(report.id) { mutableStateOf(report.targetType == "MESSAGE") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Decidir Denúncia (${reportTargetTypeLabel(report.targetType)})") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Motivo relatado: ${report.reason}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                Text("Prioridade", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("HIGH" to "Alta", "MEDIUM" to "Média", "LOW" to "Baixa").forEach { (key, label) ->
                        FilterChip(
                            selected = selectedPriority == key,
                            onClick = { selectedPriority = key },
                            label = { Text(label) }
                        )
                    }
                }
                Text("Decisão", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(
                        "IN_REVIEW" to "Em análise",
                        "APPROVED" to "Aprovar",
                        "REJECTED" to "Rejeitar",
                        "RESOLVED" to "Resolver"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = selectedStatus == key,
                            onClick = { selectedStatus = key },
                            label = { Text(label) }
                        )
                    }
                }
                if (report.targetType == "POST" && canHidePost && selectedStatus in setOf("APPROVED", "RESOLVED")) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = hidePost, onCheckedChange = { hidePost = it })
                        Text("Ocultar publicação denunciada automaticamente", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (report.targetType == "MESSAGE" && selectedStatus in setOf("APPROVED", "RESOLVED")) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = hideMessage, onCheckedChange = { hideMessage = it })
                        Text("Ocultar/remover mensagem denunciada na conversa", style = MaterialTheme.typography.bodySmall)
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = {
                        note = it.take(300)
                        error = null
                    },
                    label = { Text("Justificativa da decisão") },
                    minLines = 2,
                    maxLines = 4,
                    isError = error != null,
                    supportingText = error?.let { msg -> { Text(msg) } },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (note.trim().length < 3) {
                        error = "Registre uma breve justificativa (mín. 3 caracteres)."
                        return@Button
                    }
                    val approved = selectedStatus in setOf("APPROVED", "RESOLVED")
                    onSubmit(
                        selectedStatus,
                        selectedPriority,
                        note.trim(),
                        hidePost && approved,
                        hideMessage && approved
                    )
                }
            ) { Text("Salvar Decisão") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

private fun reportTargetTypeLabel(targetType: String): String = when (targetType) {
    "USER" -> "Usuário"
    "CHAT" -> "Conversa"
    "MESSAGE" -> "Mensagem"
    "POST" -> "Publicação"
    "COMMENT" -> "Comentário"
    "REEL" -> "Reel"
    "STORY" -> "Story"
    else -> targetType
}

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.adminAppealsTab(
    appeals: List<ModerationAppeal>,
    statusFilter: String,
    onSelectFilter: (String) -> Unit,
    onOpenReview: (ModerationAppeal) -> Unit
) {
    val pendingCount = appeals.count { it.status == "PENDING" }
    val filtered = appeals.filter {
        when (statusFilter) {
            "PENDING", "APPROVED", "REJECTED" -> it.status == statusFilter
            else -> true
        }
    }

    item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Apelações de Contas (${filtered.size}/${appeals.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Revise as contestações enviadas por usuários suspensos ou banidos. Ao aprovar, a conta é reativada automaticamente.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    "PENDING" to "Pendentes ($pendingCount)",
                    "ALL" to "Todas (${appeals.size})",
                    "APPROVED" to "Aprovadas",
                    "REJECTED" to "Recusadas"
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = statusFilter == key,
                        onClick = { onSelectFilter(key) },
                        label = { Text(label) }
                    )
                }
            }
        }
    }

    if (filtered.isEmpty()) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Nenhuma apelação encontrada para esse filtro.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(18.dp)
                )
            }
        }
    } else {
        items(filtered, key = { "appeal_${it.id}" }) { appeal ->
            val stColor = when (appeal.status) {
                "APPROVED" -> AdminStatusSuccess
                "REJECTED" -> AdminStatusDanger
                else -> AdminStatusWarning
            }
            val typeColor = if (appeal.actionType == "BAN") AdminStatusDanger else AdminStatusWarning
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (appeal.status == "PENDING") AdminStatusWarning.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            ZuppyAvatar(appeal.userAvatarKey, appeal.userName, size = 38.dp)
                            Column {
                                Text(appeal.userName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "@${appeal.userHandle} · ${formatRelativeTime(appeal.createdAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            ZuppyPillBadge(appealActionTypeLabel(appeal.actionType), typeColor.copy(alpha = 0.14f), typeColor)
                            ZuppyPillBadge(appealStatusLabel(appeal.status), stColor.copy(alpha = 0.14f), stColor)
                        }
                    }
                    if (appeal.originalReason.isNotBlank()) {
                        Text(
                            text = "Motivo original: ${appeal.originalReason}",
                            style = MaterialTheme.typography.labelSmall,
                            color = typeColor
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Defesa do usuário:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Text(appeal.appealMessage, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (appeal.adminResponse.isNotBlank()) {
                        Text(
                            text = "Resposta enviada: ${appeal.adminResponse}",
                            style = MaterialTheme.typography.bodySmall,
                            color = stColor
                        )
                    }
                    if (appeal.status == "PENDING") {
                        Button(
                            onClick = { onOpenReview(appeal) },
                            modifier = Modifier.testTag("admin_review_appeal_${appeal.id}")
                        ) {
                            Icon(Icons.Rounded.Gavel, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Analisar apelação")
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminAppealReviewDialog(
    appeal: ModerationAppeal,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onDismiss: () -> Unit,
    onDecision: (approve: Boolean, responseNote: String) -> Unit
) {
    var responseNote by remember(appeal.id) { mutableStateOf("") }
    var localError by remember(appeal.id) { mutableStateOf<String?>(null) }
    val displayError = localError ?: errorMessage

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = { Text("Analisar apelação de @${appeal.userHandle}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Tipo: ${appealActionTypeLabel(appeal.actionType)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                if (appeal.originalReason.isNotBlank()) {
                    Text(
                        "Motivo original: ${appeal.originalReason}",
                        style = MaterialTheme.typography.bodySmall,
                        color = AdminStatusWarning
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        appeal.appealMessage,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                OutlinedTextField(
                    value = responseNote,
                    onValueChange = {
                        responseNote = it.take(500)
                        localError = null
                    },
                    enabled = !isLoading,
                    label = { Text("Resposta ao usuário (obrigatória)") },
                    placeholder = { Text("Explique a decisão da moderação...") },
                    minLines = 2,
                    maxLines = 5,
                    isError = displayError != null,
                    supportingText = displayError?.let { msg -> { Text(msg, color = AdminStatusDanger) } },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isLoading,
                onClick = {
                    val clean = responseNote.trim()
                    if (clean.length < 5) {
                        localError = "Informe pelo menos 5 caracteres."
                        return@Button
                    }
                    onDecision(true, clean)
                },
                colors = ButtonDefaults.buttonColors(containerColor = AdminStatusSuccess)
            ) {
                Text(if (isLoading) "Salvando..." else "Aprovar e reativar")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    enabled = !isLoading,
                    onClick = {
                        val clean = responseNote.trim()
                        if (clean.length < 5) {
                            localError = "Informe pelo menos 5 caracteres."
                            return@TextButton
                        }
                        onDecision(false, clean)
                    }
                ) {
                    Text("Recusar", color = AdminStatusDanger)
                }
                TextButton(enabled = !isLoading, onClick = onDismiss) {
                    Text("Cancelar")
                }
            }
        }
    )
}


