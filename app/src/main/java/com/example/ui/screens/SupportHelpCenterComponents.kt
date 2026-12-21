package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SupportMessage
import com.example.data.SupportTicket
import com.example.data.UiState
import com.example.data.VerificationBadgeType
import com.example.data.formatRelativeTime
import com.example.data.supportCategoryLabel
import com.example.data.supportStatusLabel
import com.example.ui.components.BadgeMeaningDialog
import com.example.ui.components.BadgeTypePill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.ZuppyAvatar

private val SupportQuickReplies = listOf(
    "Olá! Já estou analisando o seu caso.",
    "Pode enviar mais detalhes sobre o ocorrido?",
    "Problema resolvido! Qualquer dúvida, conte conosco."
)

private val SupportCategories = listOf(
    "PROBLEMA" to "Problema",
    "CONTA" to "Conta e acesso",
    "ERRO" to "Erro no app",
    "DENUNCIA" to "Denúncia",
    "OUTRO" to "Outro"
)

fun supportStatusColor(status: String): Color = when (status) {
    "OPEN" -> AdminStatusWarning
    "IN_PROGRESS" -> AdminPrimaryBlue
    "RESOLVED" -> AdminStatusSuccess
    else -> AdminSkyBlue
}

@Composable
fun SupportStatusPill(status: String, modifier: Modifier = Modifier) {
    val color = supportStatusColor(status)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Text(
            text = supportStatusLabel(status),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun SupportCategoryPill(category: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Text(
            text = supportCategoryLabel(category),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

internal fun LazyListScope.adminSupportCenterTab(
    tickets: List<SupportTicket>,
    userBadges: Map<String, VerificationBadgeType> = emptyMap(),
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    statusFilter: String,
    onSelectFilter: (String) -> Unit,
    onOpenTicket: (SupportTicket) -> Unit
) {
    val openCount = tickets.count { it.status == "OPEN" }
    val inProgressCount = tickets.count { it.status == "IN_PROGRESS" }
    val unreadCount = tickets.count { it.unreadByAdmin }
    val resolvedCount = tickets.count { it.status == "RESOLVED" }

    val filtered = tickets.filter { ticket ->
        val matchesStatus = when (statusFilter) {
            "OPEN" -> ticket.status == "OPEN"
            "IN_PROGRESS" -> ticket.status == "IN_PROGRESS"
            "RESOLVED" -> ticket.status == "RESOLVED"
            "UNREAD" -> ticket.unreadByAdmin
            else -> true
        }
        val q = searchQuery.trim().lowercase()
        val matchesQuery = q.isEmpty() ||
            ticket.userName.lowercase().contains(q) ||
            ticket.userHandle.lowercase().contains(q) ||
            ticket.subject.lowercase().contains(q) ||
            ticket.lastMessageText.lowercase().contains(q)
        matchesStatus && matchesQuery
    }

    item {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Central de Ajuda",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Converse em tempo real com usuários que precisarem de suporte.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AdminLivePill("Ao vivo")
        }
    }

    item {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AdminMetricCard(
                title = "Pendentes",
                value = openCount.toString(),
                subtitle = "$unreadCount não lidos",
                icon = Icons.Rounded.MarkChatUnread,
                accent = AdminStatusWarning,
                modifier = Modifier.weight(1f)
            )
            AdminMetricCard(
                title = "Em atendimento",
                value = inProgressCount.toString(),
                subtitle = "$resolvedCount resolvidos",
                icon = Icons.Rounded.SupportAgent,
                accent = AdminPrimaryBlue,
                modifier = Modifier.weight(1f)
            )
        }
    }

    item {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Buscar por nome, @usuário ou assunto") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Limpar busca")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_support_search_input")
        )
    }

    item {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val filters = listOf(
                "ALL" to "Todos (${tickets.size})",
                "UNREAD" to "Não lidos ($unreadCount)",
                "OPEN" to "Pendentes ($openCount)",
                "IN_PROGRESS" to "Em atendimento ($inProgressCount)",
                "RESOLVED" to "Resolvidos ($resolvedCount)"
            )
            filters.forEach { (key, label) ->
                FilterChip(
                    selected = statusFilter == key,
                    onClick = { onSelectFilter(key) },
                    label = { Text(label) },
                    modifier = Modifier.testTag("admin_support_filter_${key.lowercase()}")
                )
            }
        }
    }

    if (filtered.isEmpty()) {
        item {
            EmptyStateCard(
                icon = Icons.Rounded.SupportAgent,
                title = "Nenhum atendimento encontrado",
                subtitle = if (tickets.isEmpty()) {
                    "Quando usuários iniciarem conversas em Ajuda e suporte, elas aparecerão aqui em tempo real."
                } else {
                    "Ajuste os filtros ou a busca para visualizar outros chamados."
                }
            )
        }
    } else {
        items(filtered, key = { it.id }) { ticket ->
            SupportTicketListCard(
                ticket = ticket,
                isAdminView = true,
                userBadge = userBadges[ticket.userId],
                onClick = { onOpenTicket(ticket) }
            )
        }
    }
}

@Composable
fun SupportTicketListCard(
    ticket: SupportTicket,
    isAdminView: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    userBadge: VerificationBadgeType? = null
) {
    val isUnread = if (isAdminView) ticket.unreadByAdmin else ticket.unreadByUser
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("support_ticket_card_${ticket.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isUnread) 1.5.dp else 1.dp,
            color = if (isUnread) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isAdminView) {
                    ZuppyAvatar(
                        avatarKey = ticket.userAvatarKey,
                        displayName = ticket.userName.ifBlank { "Usuário" },
                        size = 44.dp
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SupportAgent,
                            contentDescription = "Suporte Zuppy",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isAdminView) ticket.userName.ifBlank { "Usuário Zuppy" } else ticket.subject,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isAdminView && userBadge != null) {
                            VerifiedBadge(badgeType = userBadge, size = 15.dp)
                        }
                        if (isUnread) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(AdminStatusDanger)
                            )
                        }
                    }
                    Text(
                        text = if (isAdminView) {
                            "@${ticket.userHandle} · ${ticket.subject}"
                        } else {
                            if (ticket.assignedAdminName.isNotBlank()) "Atendente: ${ticket.assignedAdminName}" else "Equipe de Suporte Zuppy"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = formatRelativeTime(ticket.updatedAt ?: ticket.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = buildString {
                    if (ticket.lastSenderRole == "ADMIN") append("Suporte: ")
                    append(ticket.lastMessageText.ifBlank { "Sem mensagens ainda." })
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (isUnread) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (isUnread) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SupportStatusPill(status = ticket.status)
                SupportCategoryPill(category = ticket.category)
                Spacer(modifier = Modifier.weight(1f))
                if (isUnread) {
                    Text(
                        text = "Nova mensagem",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = AdminStatusDanger
                    )
                } else if (isAdminView && ticket.assignedAdminName.isNotBlank()) {
                    Text(
                        text = ticket.assignedAdminName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun SupportChatScreen(
    ticket: SupportTicket,
    messagesState: UiState<List<SupportMessage>>,
    isAdminView: Boolean,
    currentUserId: String,
    onBack: () -> Unit,
    onSendMessage: (String) -> Unit,
    onChangeStatus: (String) -> Unit,
    onOpenUserProfile: ((String) -> Unit)? = null,
    userBadge: VerificationBadgeType? = null
) {
    BackHandler(onBack = onBack)

    var draft by remember { mutableStateOf("") }
    var showBadgeDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        // Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("support_chat_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar")
                }

                if (isAdminView) {
                    ZuppyAvatar(
                        avatarKey = ticket.userAvatarKey,
                        displayName = ticket.userName.ifBlank { "Usuário" },
                        size = 40.dp
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SupportAgent,
                            contentDescription = "Suporte Zuppy",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (isAdminView) ticket.userName.ifBlank { "Usuário Zuppy" } else "Suporte Zuppy",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!isAdminView) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = "Suporte oficial",
                                tint = AdminPrimaryBlue,
                                modifier = Modifier.size(16.dp)
                            )
                        } else if (userBadge != null) {
                            VerifiedBadge(
                                badgeType = userBadge,
                                size = 17.dp,
                                onClick = { showBadgeDialog = true }
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isAdminView) "@${ticket.userHandle} · ${ticket.subject}" else ticket.subject,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isAdminView && userBadge != null) {
                            BadgeTypePill(
                                badgeType = userBadge,
                                onClick = { showBadgeDialog = true }
                            )
                        }
                    }
                }

                if (isAdminView && onOpenUserProfile != null && ticket.userId.isNotBlank()) {
                    IconButton(
                        onClick = { onOpenUserProfile(ticket.userId) },
                        modifier = Modifier.testTag("support_chat_open_profile_button")
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = "Ver perfil do usuário")
                    }
                }
            }
        }

        // Ticket Status & Controls Strip
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
        ) {
            if (isAdminView) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SupportCategoryPill(category = ticket.category)
                    listOf(
                        "OPEN" to "Pendente",
                        "IN_PROGRESS" to "Em atendimento",
                        "RESOLVED" to "Resolvido"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = ticket.status == key,
                            onClick = { onChangeStatus(key) },
                            label = { Text(label) },
                            leadingIcon = if (ticket.status == key) {
                                {
                                    Icon(
                                        imageVector = if (key == "RESOLVED") Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            modifier = Modifier.testTag("support_status_chip_${key.lowercase()}")
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SupportStatusPill(status = ticket.status)
                    SupportCategoryPill(category = ticket.category)
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(
                        onClick = {
                            val next = if (ticket.status == "RESOLVED") "OPEN" else "RESOLVED"
                            onChangeStatus(next)
                        },
                        modifier = Modifier.testTag("support_user_toggle_status_button")
                    ) {
                        Text(
                            text = if (ticket.status == "RESOLVED") "Reabrir" else "Resolvido",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Messages List
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (messagesState) {
                is UiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                is UiState.Error -> {
                    EmptyStateCard(
                        icon = Icons.Rounded.SupportAgent,
                        title = "Não foi possível carregar as mensagens",
                        subtitle = messagesState.message,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                    )
                }
                is UiState.Success -> {
                    if (messages.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Rounded.SupportAgent,
                            title = "Início do atendimento",
                            subtitle = if (isAdminView) {
                                "Envie uma mensagem para iniciar o suporte com @${ticket.userHandle}."
                            } else {
                                "Envie detalhes do seu problema. Nossa equipe responderá por aqui."
                            },
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp)
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(messages, key = { it.id.ifBlank { "${it.senderId}_${it.text.hashCode()}" } }) { msg ->
                                val isMine = if (isAdminView) {
                                    msg.senderRole == "ADMIN"
                                } else {
                                    msg.senderRole == "USER" && (msg.senderId == currentUserId || msg.senderId.isBlank())
                                }
                                SupportMessageBubble(message = msg, isMine = isMine)
                            }
                        }
                    }
                }
            }
        }

        // Admin Quick Replies
        if (isAdminView) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SupportQuickReplies.forEachIndexed { idx, reply ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .clickable { onSendMessage(reply) }
                            .testTag("support_quick_reply_$idx")
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = reply,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Composer
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Surface(color = MaterialTheme.colorScheme.surface) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= 1000) draft = it },
                    placeholder = {
                        Text(if (isAdminView) "Responder ao usuário..." else "Escreva sua mensagem para o suporte...")
                    },
                    maxLines = 4,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("support_chat_message_input")
                )
                IconButton(
                    onClick = {
                        val text = draft.trim()
                        if (text.isNotEmpty()) {
                            onSendMessage(text)
                            draft = ""
                        }
                    },
                    enabled = draft.trim().isNotEmpty(),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (draft.trim().isNotEmpty()) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .testTag("support_chat_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Enviar mensagem",
                        tint = if (draft.trim().isNotEmpty()) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showBadgeDialog && userBadge != null) {
        BadgeMeaningDialog(
            badgeType = userBadge,
            ownerName = ticket.userName.ifBlank { "@${ticket.userHandle}" },
            onDismiss = { showBadgeDialog = false }
        )
    }
}

@Composable
private fun SupportMessageBubble(
    message: SupportMessage,
    isMine: Boolean
) {
    val isSupportSender = message.senderRole == "ADMIN"
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isMine) 16.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 16.dp
            ),
            color = if (isMine) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surface
            },
            border = if (isMine) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (isSupportSender) "Suporte Zuppy · ${message.senderName}" else message.senderName.ifBlank { "Usuário" },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isMine) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.primary
                    )
                    if (isSupportSender) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = "Equipe Zuppy",
                            tint = if (isMine) Color.White else AdminPrimaryBlue,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = formatRelativeTime(message.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isMine) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

@Composable
fun NewSupportTicketDialog(
    onDismiss: () -> Unit,
    onSubmit: (subject: String, category: String, message: String) -> Unit
) {
    var subject by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("PROBLEMA") }
    var message by remember { mutableStateOf("") }

    val canSubmit = subject.trim().length >= 3 && message.trim().length >= 5

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Falar com o Suporte", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Conte o que aconteceu e nossa equipe responderá diretamente no chat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Categoria",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SupportCategories.forEach { (key, label) ->
                        FilterChip(
                            selected = category == key,
                            onClick = { category = key },
                            label = { Text(label) },
                            modifier = Modifier.testTag("support_category_chip_${key.lowercase()}")
                        )
                    }
                }
                OutlinedTextField(
                    value = subject,
                    onValueChange = { if (it.length <= 100) subject = it },
                    label = { Text("Assunto") },
                    placeholder = { Text("Ex.: Não consigo carregar meu perfil") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("support_new_subject_input")
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { if (it.length <= 1000) message = it },
                    label = { Text("Mensagem") },
                    placeholder = { Text("Descreva o problema com detalhes...") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("support_new_message_input")
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(subject.trim(), category, message.trim()) },
                enabled = canSubmit,
                modifier = Modifier.testTag("support_new_submit_button")
            ) {
                Text("Iniciar chat")
            }
        }
    )
}
