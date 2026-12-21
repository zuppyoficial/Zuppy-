package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ChatMessage
import com.example.data.ChatThread
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VerificationBadgeType
import com.example.data.formatRelativeTime
import com.example.ui.ZuppyViewModel
import com.example.ui.components.BadgeMeaningDialog
import com.example.ui.components.BadgeTypePill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.ZuppyAvatar
import com.example.ui.components.ZuppyMediaImage
import com.example.ui.theme.ZuppyBrandBrush
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyMint
import com.example.ui.theme.ZuppyViolet
import kotlinx.coroutines.delay

@Composable
fun MessagesScreen(viewModel: ZuppyViewModel) {
    val activeChat by viewModel.activeChat.collectAsStateWithLifecycle()
    val chatsState by viewModel.chatsState.collectAsStateWithLifecycle()
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val messagesState by viewModel.activeMessagesState.collectAsStateWithLifecycle()
    val userSettingsState by viewModel.userSettingsState.collectAsStateWithLifecycle()
    val privateInfoState by viewModel.privateInfoState.collectAsStateWithLifecycle()

    val chats = (chatsState as? UiState.Success)?.data.orEmpty()
    val users = (usersState as? UiState.Success)?.data.orEmpty()
    val showOthersOnline = (userSettingsState as? UiState.Success)?.data?.viewOthersOnlineStatus ?: true
    val blockedIds = (privateInfoState as? UiState.Success)?.data?.blockedUserIds.orEmpty().toSet()

    var showNewChatDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var badgeInfoTarget by remember { mutableStateOf<Pair<VerificationBadgeType, String>?>(null) }

    if (activeChat != null) {
        val thread = activeChat!!
        BackHandler { viewModel.selectChat(null) }
        val messages = (messagesState as? UiState.Success)?.data.orEmpty()
        val otherUid = thread.otherUserId(viewModel.currentUserId)
        val otherUser = users.firstOrNull { it.uid == otherUid || it.id == otherUid }
        val isBlocked = otherUid in blockedIds

        LaunchedEffect(thread.id, messages.size, thread.unreadBy) {
            val hasUnread = viewModel.currentUserId in thread.unreadBy ||
                messages.any { it.senderId != viewModel.currentUserId && !it.seen }
            if (hasUnread) {
                viewModel.markChatSeen(thread, messages)
            }
        }

        var showReportDialog by remember(thread.id) { mutableStateOf(false) }
        var reportingMessage by remember(thread.id) { mutableStateOf<ChatMessage?>(null) }
        var showSupportDialog by remember(thread.id) { mutableStateOf(false) }
        var showBlockConfirmDialog by remember(thread.id) { mutableStateOf(false) }
        var messageForActions by remember(thread.id) { mutableStateOf<ChatMessage?>(null) }
        var messageToDelete by remember(thread.id) { mutableStateOf<ChatMessage?>(null) }
        var replyingTo by remember(thread.id) { mutableStateOf<ChatMessage?>(null) }
        var fullScreenPhotoKey by remember(thread.id) { mutableStateOf<String?>(null) }

        ChatConversationView(
            thread = thread,
            myUid = viewModel.currentUserId,
            otherOnline = !isBlocked && showOthersOnline && otherUser?.online == true,
            otherBadge = otherUser?.activeBadgeType(),
            onBadgeClick = { badge ->
                badgeInfoTarget = badge to thread.otherName(viewModel.currentUserId)
            },
            isBlocked = isBlocked,
            messages = messages,
            replyingTo = replyingTo,
            onClearReply = { replyingTo = null },
            onBack = { viewModel.selectChat(null) },
            onSendText = { text ->
                val rep = replyingTo
                viewModel.sendMessage(
                    text = text,
                    messageType = "TEXT",
                    replyToMessageId = rep?.id.orEmpty(),
                    replyToText = rep?.let(::previewTextForMessage).orEmpty(),
                    replyToSenderId = rep?.senderId.orEmpty()
                )
                replyingTo = null
            },
            onSendPhoto = { uri ->
                val rep = replyingTo
                viewModel.sendMessage(
                    text = "Foto",
                    mediaKey = uri,
                    messageType = "PHOTO",
                    replyToMessageId = rep?.id.orEmpty(),
                    replyToText = rep?.let(::previewTextForMessage).orEmpty(),
                    replyToSenderId = rep?.senderId.orEmpty()
                )
                replyingTo = null
            },
            onSendAudio = { secs, dataUrl ->
                val rep = replyingTo
                viewModel.sendMessage(
                    text = "Mensagem de voz",
                    messageType = "AUDIO",
                    audioDurationSec = secs,
                    audioDataUrl = dataUrl,
                    replyToMessageId = rep?.id.orEmpty(),
                    replyToText = rep?.let(::previewTextForMessage).orEmpty(),
                    replyToSenderId = rep?.senderId.orEmpty()
                )
                replyingTo = null
            },
            onSendSticker = { sticker ->
                val rep = replyingTo
                viewModel.sendMessage(
                    text = sticker,
                    messageType = "STICKER",
                    replyToMessageId = rep?.id.orEmpty(),
                    replyToText = rep?.let(::previewTextForMessage).orEmpty(),
                    replyToSenderId = rep?.senderId.orEmpty()
                )
                replyingTo = null
            },
            onOpenPhoto = { key -> fullScreenPhotoKey = key },
            onMessageLongPress = { msg ->
                if (!msg.deleted && !msg.hiddenByAdmin) messageForActions = msg
            },
            onReportConversation = {
                reportingMessage = null
                showReportDialog = true
            },
            onToggleBlock = { showBlockConfirmDialog = true },
            onOpenSupportChat = { showSupportDialog = true }
        )

        messageForActions?.let { msg ->
            val isMine = msg.senderId == viewModel.currentUserId
            AlertDialog(
                onDismissRequest = { messageForActions = null },
                title = { Text("Opções da mensagem", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = previewTextForMessage(msg),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    replyingTo = msg
                                    messageForActions = null
                                }
                                .testTag("chat_action_reply")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Responder mensagem", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        if (isMine) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ZuppyCoral.copy(alpha = 0.12f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        messageToDelete = msg
                                        messageForActions = null
                                    }
                                    .testTag("chat_action_delete")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = ZuppyCoral)
                                    Text("Apagar minha mensagem", style = MaterialTheme.typography.bodyMedium, color = ZuppyCoral)
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ZuppyCoral.copy(alpha = 0.12f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        reportingMessage = msg
                                        messageForActions = null
                                        showReportDialog = true
                                    }
                                    .testTag("chat_action_report")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Flag, contentDescription = null, tint = ZuppyCoral)
                                    Text("Relatar mensagem", style = MaterialTheme.typography.bodyMedium, color = ZuppyCoral)
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { messageForActions = null }) { Text("Fechar") }
                }
            )
        }

        messageToDelete?.let { msg ->
            AlertDialog(
                onDismissRequest = { messageToDelete = null },
                title = { Text("Apagar mensagem?") },
                text = { Text("O conteúdo será removido da conversa para todos os participantes.") },
                dismissButton = {
                    TextButton(onClick = { messageToDelete = null }) { Text("Cancelar") }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deleteChatMessage(thread.id, msg.id)
                            messageToDelete = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ZuppyCoral),
                        modifier = Modifier.testTag("chat_delete_confirm_button")
                    ) { Text("Apagar") }
                }
            )
        }

        if (showBlockConfirmDialog) {
            val otherName = thread.otherName(viewModel.currentUserId)
            val otherHandle = thread.otherHandle(viewModel.currentUserId)
            AlertDialog(
                onDismissRequest = { showBlockConfirmDialog = false },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Block, contentDescription = null, tint = ZuppyCoral)
                        Text(if (isBlocked) "Desbloquear @$otherHandle?" else "Bloquear @$otherHandle?")
                    }
                },
                text = {
                    Text(
                        if (isBlocked) {
                            "$otherName voltará a poder trocar mensagens com você nesta conversa."
                        } else {
                            "Ao bloquear $otherName, o envio de mensagens nesta conversa ficará suspenso e o status online deixará de aparecer até que você desbloqueie."
                        }
                    )
                },
                dismissButton = {
                    TextButton(onClick = { showBlockConfirmDialog = false }) { Text("Cancelar") }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.toggleBlockUser(otherUid, currentlyBlocked = isBlocked)
                            showBlockConfirmDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isBlocked) MaterialTheme.colorScheme.primary else ZuppyCoral
                        ),
                        modifier = Modifier.testTag("chat_block_confirm_button")
                    ) { Text(if (isBlocked) "Desbloquear" else "Bloquear") }
                }
            )
        }

        fullScreenPhotoKey?.let { key ->
            FullScreenChatPhotoDialog(
                mediaKey = key,
                onDismiss = { fullScreenPhotoKey = null }
            )
        }

        if (showReportDialog) {
            val otherName = thread.otherName(viewModel.currentUserId)
            val otherHandle = thread.otherHandle(viewModel.currentUserId)
            val targetMsg = reportingMessage
            ReportChatDialog(
                otherName = otherName,
                otherHandle = otherHandle,
                reportedMessage = targetMsg,
                onDismiss = {
                    showReportDialog = false
                    reportingMessage = null
                },
                onSubmit = { reasonLabel, details, openSupportTicket ->
                    val targetType = if (targetMsg == null) "CHAT" else "MESSAGE"
                    val targetId = if (targetMsg == null) {
                        thread.id.take(128)
                    } else {
                        "${thread.id}__${targetMsg.id}".take(128)
                    }
                    val snippet = targetMsg?.let(::previewTextForMessage)
                    val reportReason = buildString {
                        append("[")
                        append(if (targetMsg == null) "Conversa" else "Mensagem")
                        append(" com @")
                        append(otherHandle)
                        append("] ")
                        append(reasonLabel)
                        if (!snippet.isNullOrBlank()) append(" · $snippet")
                        if (details.isNotBlank()) append(" · ${details.trim()}")
                    }.take(300)

                    viewModel.submitReport(targetType, targetId, reportReason)
                    if (openSupportTicket) {
                        val subject = if (targetMsg == null) {
                            "Análise de conversa com @$otherHandle"
                        } else {
                            "Análise de mensagem de @$otherHandle"
                        }.take(100)
                        val supportMessage = buildString {
                            append("Enviei um relato para análise da equipe Zuppy.\n")
                            append("Pessoa: $otherName (@$otherHandle)\n")
                            append("Motivo: $reasonLabel\n")
                            if (!snippet.isNullOrBlank()) append("Mensagem relatada: $snippet\n")
                            if (details.isNotBlank()) append("Detalhes: ${details.trim()}\n")
                            append("ID da conversa: ${thread.id}")
                        }.take(1000)
                        viewModel.createSupportTicket(
                            subject = subject,
                            category = "DENUNCIA",
                            firstMessage = supportMessage
                        )
                    }
                    showReportDialog = false
                    reportingMessage = null
                }
            )
        }

        if (showSupportDialog) {
            NewSupportTicketDialog(
                onDismiss = { showSupportDialog = false },
                onSubmit = { subject, category, message ->
                    showSupportDialog = false
                    val otherHandle = thread.otherHandle(viewModel.currentUserId)
                    val enriched = "$message\n\n[Referente à conversa com @$otherHandle · ID: ${thread.id}]".take(1000)
                    viewModel.createSupportTicket(subject, category, enriched)
                }
            )
        }
    } else {
        val filteredChats = remember(chats, searchQuery, viewModel.currentUserId) {
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) chats
            else chats.filter { thread ->
                thread.otherName(viewModel.currentUserId).lowercase().contains(q) ||
                    thread.otherHandle(viewModel.currentUserId).lowercase().contains(q) ||
                    thread.lastMessageText.lowercase().contains(q)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            item(key = "header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Conversas", style = MaterialTheme.typography.headlineMedium)
                        Button(
                            onClick = { showNewChatDialog = true },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.testTag("new_chat_button")
                        ) {
                            Icon(Icons.Rounded.AddComment, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Nova")
                        }
                    }
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Buscar por nome, @usuário ou mensagem") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Limpar busca")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chats_search_input")
                    )
                }
            }

            if (filteredChats.isEmpty()) {
                item(key = "empty_chats") {
                    EmptyStateCard(
                        icon = Icons.Rounded.Forum,
                        title = if (chats.isEmpty()) "Suas mensagens diretas" else "Nenhuma conversa encontrada",
                        subtitle = if (chats.isEmpty()) {
                            "Converse em tempo real com amigos, envie fotos, áudios e figurinhas exclusivas Zuppy."
                        } else {
                            "Tente outro termo para localizar suas conversas."
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (chats.isEmpty()) {
                            Button(onClick = { showNewChatDialog = true }, shape = RoundedCornerShape(16.dp)) {
                                Text("Iniciar conversa")
                            }
                        }
                    }
                }
            } else {
                items(filteredChats, key = { it.id }) { thread ->
                    val otherUid = thread.otherUserId(viewModel.currentUserId)
                    val otherUser = users.firstOrNull { it.uid == otherUid || it.id == otherUid }
                    val otherBadge = otherUser?.activeBadgeType()
                    val unread = viewModel.currentUserId in thread.unreadBy
                    val isBlocked = otherUid in blockedIds
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .clickable { viewModel.selectChat(thread) },
                        shape = MaterialTheme.shapes.medium,
                        color = if (unread) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ZuppyAvatar(
                                avatarKey = thread.otherAvatarKey(viewModel.currentUserId),
                                displayName = thread.otherName(viewModel.currentUserId),
                                size = 50.dp,
                                online = !isBlocked && showOthersOnline && otherUser?.online == true
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = thread.otherName(viewModel.currentUserId),
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (otherBadge != null) {
                                        VerifiedBadge(
                                            badgeType = otherBadge,
                                            size = 16.dp,
                                            modifier = Modifier.testTag("chat_list_verified_badge_${thread.id}")
                                        )
                                    }
                                    if (isBlocked) {
                                        Icon(
                                            imageVector = Icons.Rounded.Block,
                                            contentDescription = "Bloqueado",
                                            tint = ZuppyCoral,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = if (isBlocked) "Usuário bloqueado" else thread.lastMessageText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = when {
                                        isBlocked -> ZuppyCoral
                                        unread -> ZuppyMint
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = formatRelativeTime(thread.updatedAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (unread) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(ZuppyCoral)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewChatDialog) {
        val candidates = users.filter { it.uid != viewModel.currentUserId }
        AlertDialog(
            onDismissRequest = { showNewChatDialog = false },
            title = { Text("Nova conversa") },
            text = {
                if (candidates.isEmpty()) {
                    Text(
                        "Ainda não há outros usuários cadastrados. Compartilhe o Zuppy para conversar em tempo real!"
                    )
                } else {
                    LazyColumn(modifier = Modifier.height(260.dp)) {
                        items(candidates, key = { it.id.ifBlank { it.uid } }) { user: UserProfile ->
                            val isBlocked = user.uid in blockedIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showNewChatDialog = false
                                        viewModel.openChatWithUser(user)
                                    }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ZuppyAvatar(
                                    avatarKey = user.avatarKey,
                                    displayName = user.displayName,
                                    size = 40.dp,
                                    online = !isBlocked && showOthersOnline && user.online
                                )
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(user.displayName, style = MaterialTheme.typography.titleMedium)
                                        user.activeBadgeType()?.let { badge -> VerifiedBadge(badgeType = badge) }
                                    }
                                    Text(
                                        text = if (isBlocked) "@${user.handle} · bloqueado" else "@${user.handle}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isBlocked) ZuppyCoral else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNewChatDialog = false }) { Text("Fechar") }
            }
        )
    }

    badgeInfoTarget?.let { (badge, ownerName) ->
        BadgeMeaningDialog(
            badgeType = badge,
            ownerName = ownerName,
            onDismiss = { badgeInfoTarget = null }
        )
    }
}

private fun previewTextForMessage(msg: ChatMessage): String = when {
    msg.deleted -> "Mensagem apagada"
    msg.hiddenByAdmin -> "Mensagem ocultada pela moderação"
    msg.messageType == "PHOTO" -> "Foto enviada"
    msg.messageType == "AUDIO" -> "Áudio · ${msg.audioDurationSec}s"
    else -> msg.text.trim().take(120)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatConversationView(
    thread: ChatThread,
    myUid: String,
    otherOnline: Boolean,
    otherBadge: VerificationBadgeType? = null,
    onBadgeClick: (VerificationBadgeType) -> Unit = {},
    isBlocked: Boolean,
    messages: List<ChatMessage>,
    replyingTo: ChatMessage?,
    onClearReply: () -> Unit,
    onBack: () -> Unit,
    onSendText: (String) -> Unit,
    onSendPhoto: (String) -> Unit,
    onSendAudio: (Long, String) -> Unit,
    onSendSticker: (String) -> Unit,
    onOpenPhoto: (String) -> Unit,
    onMessageLongPress: (ChatMessage) -> Unit,
    onReportConversation: () -> Unit,
    onToggleBlock: () -> Unit,
    onOpenSupportChat: () -> Unit
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()

    var draft by remember { mutableStateOf("") }
    var showStickerTray by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableLongStateOf(0L) }
    var audioError by remember { mutableStateOf<String?>(null) }
    var playingMessageId by remember { mutableStateOf<String?>(null) }

    val voiceRecorder = remember(context) { VoiceNoteRecorder(context) }
    val voicePlayer = remember(context) { VoiceNotePlayer(context) }

    DisposableEffect(Unit) {
        onDispose {
            voiceRecorder.stopAndDiscard()
            voicePlayer.stop()
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingSeconds = 0L
            while (isRecording && recordingSeconds < 30L) {
                delay(1_000L)
                recordingSeconds += 1L
            }
            if (isRecording && recordingSeconds >= 30L) {
                isRecording = false
                voiceRecorder.stopAndEncode()
                    .onSuccess { clip -> onSendAudio(clip.durationSec, clip.dataUrl) }
                    .onFailure { audioError = it.message ?: "Erro ao finalizar áudio." }
            }
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceRecorder.start()
                .onSuccess {
                    audioError = null
                    isRecording = true
                }
                .onFailure { audioError = "Não foi possível iniciar o microfone." }
        } else {
            audioError = "Permissão de microfone negada. Ative nas configurações para enviar áudios."
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) onSendPhoto(uri.toString())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 84.dp)
    ) {
        // Conversation Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
                ZuppyAvatar(
                    avatarKey = thread.otherAvatarKey(myUid),
                    displayName = thread.otherName(myUid),
                    size = 40.dp,
                    online = otherOnline
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = thread.otherName(myUid),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (otherBadge != null) {
                            VerifiedBadge(
                                badgeType = otherBadge,
                                size = 18.dp,
                                onClick = { onBadgeClick(otherBadge) },
                                modifier = Modifier.testTag("chat_header_verified_badge")
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = when {
                                isBlocked -> "Bloqueado"
                                otherOnline -> "Online agora"
                                else -> "@${thread.otherHandle(myUid)}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                isBlocked -> ZuppyCoral
                                otherOnline -> ZuppyMint
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (otherBadge != null && !isBlocked) {
                            BadgeTypePill(
                                badgeType = otherBadge,
                                onClick = { onBadgeClick(otherBadge) },
                                modifier = Modifier.testTag("chat_header_badge_pill")
                            )
                        }
                    }
                }
                Box {
                    IconButton(
                        onClick = { showMoreMenu = true },
                        modifier = Modifier.testTag("chat_more_options_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Opções da conversa"
                        )
                    }
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Relatar conversa") },
                            leadingIcon = { Icon(Icons.Rounded.Flag, contentDescription = null, tint = ZuppyCoral) },
                            onClick = {
                                showMoreMenu = false
                                onReportConversation()
                            },
                            modifier = Modifier.testTag("chat_report_conversation_option")
                        )
                        DropdownMenuItem(
                            text = { Text(if (isBlocked) "Desbloquear usuário" else "Bloquear usuário") },
                            leadingIcon = { Icon(Icons.Rounded.Block, contentDescription = null, tint = ZuppyCoral) },
                            onClick = {
                                showMoreMenu = false
                                onToggleBlock()
                            },
                            modifier = Modifier.testTag("chat_block_user_option")
                        )
                        DropdownMenuItem(
                            text = { Text("Falar com o Suporte") },
                            leadingIcon = {
                                Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            },
                            onClick = {
                                showMoreMenu = false
                                onOpenSupportChat()
                            },
                            modifier = Modifier.testTag("chat_open_support_option")
                        )
                    }
                }
            }
        }

        // Messages list
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val isMine = msg.senderId == myUid
                val isPlaying = playingMessageId == msg.id
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (isMine) 18.dp else 4.dp,
                            bottomEnd = if (isMine) 4.dp else 18.dp
                        ),
                        color = when {
                            msg.hiddenByAdmin -> ZuppyCoral.copy(alpha = 0.14f)
                            msg.deleted -> MaterialTheme.colorScheme.surfaceVariant
                            isMine -> ZuppyViolet
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        border = if (msg.hiddenByAdmin) BorderStroke(1.dp, ZuppyCoral.copy(alpha = 0.4f)) else null,
                        modifier = Modifier
                            .widthIn(max = 280.dp)
                            .combinedClickable(
                                onClick = {
                                    if (!msg.deleted && !msg.hiddenByAdmin && msg.messageType == "PHOTO" && msg.mediaKey.isNotBlank()) {
                                        onOpenPhoto(msg.mediaKey)
                                    }
                                },
                                onLongClick = { onMessageLongPress(msg) }
                            )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            if (msg.hiddenByAdmin) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = ZuppyCoral, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "Mensagem ocultada pela moderação",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = ZuppyCoral
                                    )
                                }
                                if (msg.moderationReason.isNotBlank()) {
                                    Text(
                                        text = msg.moderationReason,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            } else if (msg.deleted) {
                                Text(
                                    text = "Mensagem apagada",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontStyle = FontStyle.Italic,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                if (msg.replyToText.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isMine) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 6.dp)
                                    ) {
                                        Text(
                                            text = "${if (msg.replyToSenderId == myUid) "Você" else thread.otherName(myUid)}: ${msg.replyToText}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isMine) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                                when (msg.messageType) {
                                    "PHOTO" -> {
                                        ZuppyMediaImage(
                                            mediaKey = msg.mediaKey,
                                            contentDescription = "Foto enviada — toque para ampliar",
                                            modifier = Modifier
                                                .size(width = 210.dp, height = 160.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                        )
                                    }
                                    "AUDIO" -> {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    if (isPlaying) {
                                                        voicePlayer.stop()
                                                        playingMessageId = null
                                                    } else if (msg.audioDataUrl.isNotBlank()) {
                                                        playingMessageId = msg.id
                                                        voicePlayer.playDataUrl(
                                                            dataUrl = msg.audioDataUrl,
                                                            onError = { err ->
                                                                playingMessageId = null
                                                                audioError = err
                                                            },
                                                            onComplete = { playingMessageId = null }
                                                        )
                                                    } else {
                                                        audioError = "Este áudio antigo não possui arquivo reproduzível."
                                                    }
                                                },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isMine) Color.White.copy(alpha = 0.18f)
                                                        else MaterialTheme.colorScheme.primaryContainer
                                                    )
                                            ) {
                                                Icon(
                                                    imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                                    contentDescription = if (isPlaying) "Parar áudio" else "Reproduzir áudio",
                                                    tint = if (isMine) Color.White else MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Icon(Icons.Rounded.GraphicEq, null, tint = if (isMine) ZuppyMint else MaterialTheme.colorScheme.primary)
                                            Text(
                                                text = if (isPlaying) "Reproduzindo..." else "Áudio · ${msg.audioDurationSec}s",
                                                color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                    }
                                    "STICKER" -> {
                                        Text(text = msg.text, fontSize = 36.sp)
                                    }
                                    else -> {
                                        Text(
                                            text = msg.text,
                                            color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .padding(top = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = formatRelativeTime(msg.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isMine && !msg.deleted && !msg.hiddenByAdmin) Color.White.copy(alpha = 0.72f)
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (isMine && !msg.deleted && !msg.hiddenByAdmin) {
                                    Icon(
                                        imageVector = Icons.Rounded.DoneAll,
                                        contentDescription = if (msg.seen) "Visualizada" else "Enviada",
                                        tint = if (msg.seen) ZuppyMint else Color.White.copy(alpha = 0.6f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Audio error feedback strip
        AnimatedVisibility(visible = audioError != null) {
            Surface(
                color = ZuppyCoral.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = audioError.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = ZuppyCoral,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { audioError = null }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Fechar aviso", tint = ZuppyCoral)
                    }
                }
            }
        }

        // Reply preview bar
        AnimatedVisibility(visible = replyingTo != null && !isBlocked) {
            replyingTo?.let { rep ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Respondendo a ${if (rep.senderId == myUid) "você mesmo" else thread.otherName(myUid)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = previewTextForMessage(rep),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onClearReply) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancelar resposta")
                        }
                    }
                }
            }
        }

        // Sticker / Emoji tray
        AnimatedVisibility(visible = showStickerTray && !isBlocked) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(vertical = 8.dp, horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(listOf("🦊", "🔥", "❤️", "😂", "✨", "🎉", "🚀", "👏")) { sticker ->
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .size(48.dp)
                            .clickable {
                                onSendSticker(sticker)
                                showStickerTray = false
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(sticker, fontSize = 24.sp)
                        }
                    }
                }
            }
        }

        // Blocked Banner OR Recording Bar OR Composer
        if (isBlocked) {
            Surface(
                color = ZuppyCoral.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, ZuppyCoral.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Block, contentDescription = null, tint = ZuppyCoral)
                    Text(
                        text = "Você bloqueou @${thread.otherHandle(myUid)}. Desbloqueie para voltar a conversar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onToggleBlock, modifier = Modifier.testTag("chat_banner_unblock_button")) {
                        Text("Desbloquear", color = ZuppyCoral, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else if (isRecording) {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, tint = ZuppyCoral)
                    Text(
                        text = "Gravando áudio... ${recordingSeconds}s / 30s",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = ZuppyCoral,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        isRecording = false
                        voiceRecorder.stopAndDiscard()
                    }) {
                        Text("Cancelar")
                    }
                    Button(
                        onClick = {
                            isRecording = false
                            voiceRecorder.stopAndEncode()
                                .onSuccess { clip -> onSendAudio(clip.durationSec, clip.dataUrl) }
                                .onFailure { audioError = it.message ?: "Erro ao enviar áudio." }
                        },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.testTag("chat_send_recorded_audio_button")
                    ) {
                        Text("Enviar")
                    }
                }
            }
        } else {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Enviar foto", tint = ZuppyMint)
                    }
                    IconButton(onClick = { showStickerTray = !showStickerTray }) {
                        Icon(Icons.Rounded.EmojiEmotions, contentDescription = "Figurinhas", tint = ZuppyCoral)
                    }
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text("Mensagem...") },
                        singleLine = true,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f)
                    )
                    if (draft.isBlank()) {
                        IconButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    voiceRecorder.start()
                                        .onSuccess {
                                            audioError = null
                                            isRecording = true
                                        }
                                        .onFailure { audioError = "Não foi possível iniciar o microfone." }
                                } else {
                                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier.testTag("chat_record_audio_button")
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = "Gravar áudio", tint = ZuppyViolet)
                        }
                    } else {
                        IconButton(
                            onClick = {
                                onSendText(draft)
                                draft = ""
                            },
                            modifier = Modifier
                                .padding(start = 4.dp)
                                .clip(CircleShape)
                                .background(ZuppyBrandBrush)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Send,
                                contentDescription = stringResource(R.string.cd_send),
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FullScreenChatPhotoDialog(
    mediaKey: String,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(onBack = onDismiss)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable(onClick = onDismiss)
        ) {
            ZuppyMediaImage(
                mediaKey = mediaKey,
                contentDescription = "Foto em tela cheia",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.6f))
                    .testTag("chat_photo_viewer_close")
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Fechar foto", tint = Color.White)
            }
        }
    }
}

private val ChatReportReasons = listOf(
    "Assédio ou ofensas",
    "Golpe ou fraude",
    "Spam",
    "Conteúdo impróprio",
    "Falsidade ideológica",
    "Outro problema"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReportChatDialog(
    otherName: String,
    otherHandle: String,
    reportedMessage: ChatMessage?,
    onDismiss: () -> Unit,
    onSubmit: (reasonLabel: String, details: String, openSupportTicket: Boolean) -> Unit
) {
    var selectedReason by remember { mutableStateOf(ChatReportReasons.first()) }
    var details by remember { mutableStateOf("") }
    var openSupportTicket by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Flag, contentDescription = null, tint = ZuppyCoral)
                Text(
                    text = if (reportedMessage == null) "Relatar conversa" else "Relatar mensagem",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Seu relato sobre $otherName (@$otherHandle) será enviado para análise da equipe do Zuppy.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (reportedMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = previewTextForMessage(reportedMessage),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                Text(
                    text = "Motivo",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ChatReportReasons.forEach { reason ->
                        FilterChip(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason },
                            label = { Text(reason) },
                            modifier = Modifier.testTag("chat_report_reason_${reason.lowercase().replace(" ", "_")}")
                        )
                    }
                }
                OutlinedTextField(
                    value = details,
                    onValueChange = { if (it.length <= 200) details = it },
                    label = { Text("Detalhes (opcional)") },
                    placeholder = { Text("Conte o que aconteceu para ajudar na análise...") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat_report_details_input")
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { openSupportTicket = !openSupportTicket }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = openSupportTicket,
                        onCheckedChange = { openSupportTicket = it },
                        modifier = Modifier.testTag("chat_report_open_support_checkbox")
                    )
                    Text(
                        text = "Também abrir chat com o Suporte Zuppy para acompanhar este caso",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedReason, details, openSupportTicket) },
                colors = ButtonDefaults.buttonColors(containerColor = ZuppyCoral),
                modifier = Modifier.testTag("chat_report_submit_button")
            ) {
                Text("Enviar relato")
            }
        }
    )
}
