package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Forward
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.CHAT_REACTION_EMOJIS
import com.example.data.ChatMessage
import com.example.data.ChatThread
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VerificationBadgeType
import com.example.data.formatChatDateSeparator
import com.example.data.formatLastSeenLabel
import com.example.data.formatMessageClockTime
import com.example.data.formatRelativeTime
import com.example.data.isCurrentlyOnline
import com.example.ui.ZuppyViewModel
import com.example.ui.components.BadgeMeaningDialog
import com.example.ui.components.BadgeTypePill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.ZoomablePhotoDialog
import com.example.ui.components.ZuppyAvatar
import com.example.ui.components.ZuppyMediaImage
import com.example.ui.components.rememberPresenceNowMs
import com.example.ui.theme.ZuppyBlueGray
import com.example.ui.theme.ZuppyBrandBrush
import com.example.ui.theme.ZuppyCardBorder
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyNeonBlue
import com.example.ui.theme.ZuppyPink
import com.example.ui.theme.ZuppyViolet
import com.example.ui.theme.ZuppyVioletSoft
import com.example.util.MediaCompressor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun MessagesScreen(
    viewModel: ZuppyViewModel,
    onOpenUserProfile: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val activeChat by viewModel.activeChat.collectAsStateWithLifecycle()
    val chatsState by viewModel.chatsState.collectAsStateWithLifecycle()
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val messagesState by viewModel.activeMessagesState.collectAsStateWithLifecycle()
    val userSettingsState by viewModel.userSettingsState.collectAsStateWithLifecycle()
    val privateInfoState by viewModel.privateInfoState.collectAsStateWithLifecycle()

    val chats = (chatsState as? UiState.Success)?.data.orEmpty()
    val users = (usersState as? UiState.Success)?.data.orEmpty()
    val showOthersOnline = (userSettingsState as? UiState.Success)?.data?.viewOthersOnlineStatus ?: true
    val presenceNowMs = rememberPresenceNowMs()
    val blockedIds = (privateInfoState as? UiState.Success)?.data?.blockedUserIds.orEmpty().toSet()

    var showNewChatDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var threadForActions by remember { mutableStateOf<ChatThread?>(null) }
    var badgeInfoTarget by remember { mutableStateOf<Pair<VerificationBadgeType, String>?>(null) }

    if (activeChat != null) {
        val thread = activeChat!!
        BackHandler { viewModel.selectChat(null) }
        val messages = (messagesState as? UiState.Success)?.data.orEmpty()
        val otherUid = thread.otherUserId(viewModel.currentUserId)
        val otherUser = users.firstOrNull { it.uid == otherUid || it.id == otherUid }
        val isBlocked = otherUid in blockedIds
        val liveThread = remember(chats, thread) {
            chats.firstOrNull { it.id == thread.id } ?: thread
        }
        val unseenIncomingCount = remember(messages, viewModel.currentUserId) {
            messages.count { it.senderId != viewModel.currentUserId && !it.seen }
        }
        val lastSeenText = remember(otherUser?.lastSeenAt, presenceNowMs, showOthersOnline, isBlocked) {
            if (!isBlocked && showOthersOnline && otherUser != null && !otherUser.isCurrentlyOnline(presenceNowMs)) {
                formatLastSeenLabel(otherUser.lastSeenAt, presenceNowMs)
            } else {
                ""
            }
        }

        LaunchedEffect(liveThread.id, messages.size, liveThread.unreadBy, unseenIncomingCount) {
            val hasUnread = viewModel.currentUserId in liveThread.unreadBy || unseenIncomingCount > 0
            if (hasUnread) {
                viewModel.markChatSeen(liveThread, messages)
            }
        }

        val context = LocalContext.current
        val clipboardManager = LocalClipboardManager.current
        var showReportDialog by remember(thread.id) { mutableStateOf(false) }
        var reportingMessage by remember(thread.id) { mutableStateOf<ChatMessage?>(null) }
        var showSupportDialog by remember(thread.id) { mutableStateOf(false) }
        var showBlockConfirmDialog by remember(thread.id) { mutableStateOf(false) }
        var showSharedMediaDialog by remember(thread.id) { mutableStateOf(false) }
        var messageForActions by remember(thread.id) { mutableStateOf<ChatMessage?>(null) }
        var messageToDelete by remember(thread.id) { mutableStateOf<ChatMessage?>(null) }
        var messageToForward by remember(thread.id) { mutableStateOf<ChatMessage?>(null) }
        var editingMessage by remember(thread.id) { mutableStateOf<ChatMessage?>(null) }
        var replyingTo by remember(thread.id) { mutableStateOf<ChatMessage?>(null) }
        var fullScreenPhotoKey by remember(thread.id) { mutableStateOf<String?>(null) }

        val sharedPhotoKeys = remember(messages) {
            messages.filter { !it.deleted && !it.hiddenByAdmin && it.messageType == "PHOTO" && it.mediaKey.isNotBlank() }
                .map { it.mediaKey }
        }

        ChatConversationView(
            thread = liveThread,
            myUid = viewModel.currentUserId,
            otherOnline = !isBlocked && showOthersOnline && otherUser?.isCurrentlyOnline(presenceNowMs) == true,
            lastSeenText = lastSeenText,
            otherBadge = otherUser?.activeBadgeType(),
            onBadgeClick = { badge ->
                badgeInfoTarget = badge to liveThread.otherName(viewModel.currentUserId)
            },
            isBlocked = isBlocked,
            isPinned = liveThread.isPinnedBy(viewModel.currentUserId),
            isMuted = liveThread.isMutedBy(viewModel.currentUserId),
            messagesState = messagesState,
            messages = messages,
            replyingTo = replyingTo,
            editingMessage = editingMessage,
            onClearReply = { replyingTo = null },
            onCancelEdit = { editingMessage = null },
            onSubmitEdit = { target, newText ->
                viewModel.editChatMessage(liveThread, target, newText)
                editingMessage = null
            },
            onSwipeReply = { msg ->
                editingMessage = null
                replyingTo = msg
            },
            onTogglePin = { viewModel.toggleChatPinned(liveThread) },
            onToggleMute = { viewModel.toggleChatMuted(liveThread) },
            onBack = { viewModel.selectChat(null) },
            onOpenProfile = {
                if (otherUid.isNotBlank()) onOpenUserProfile(otherUid)
            },
            onOpenSharedMedia = { showSharedMediaDialog = true },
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
                replyingTo = null
                scope.launch {
                    val cloudMedia = MediaCompressor.ensureCloudMediaKey(
                        context = context,
                        rawKey = uri,
                        maxDim = MediaCompressor.MAX_CHAT_PHOTO_DIM,
                        maxChars = MediaCompressor.MAX_CHAT_PHOTO_CHARS
                    )
                    if (cloudMedia != null) {
                        viewModel.sendMessage(
                            text = "Foto",
                            mediaKey = cloudMedia,
                            messageType = "PHOTO",
                            replyToMessageId = rep?.id.orEmpty(),
                            replyToText = rep?.let(::previewTextForMessage).orEmpty(),
                            replyToSenderId = rep?.senderId.orEmpty()
                        )
                    } else {
                        android.widget.Toast.makeText(
                            context,
                            "Não foi possível preparar a foto.",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                }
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
            onToggleReaction = { msg, emoji ->
                viewModel.toggleChatMessageReaction(liveThread.id, msg, emoji)
            },
            onTypingChanged = { typing ->
                viewModel.updateChatTyping(liveThread.id, typing)
            },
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

        if (showSharedMediaDialog) {
            SharedChatMediaDialog(
                otherName = liveThread.otherName(viewModel.currentUserId),
                photoKeys = sharedPhotoKeys,
                onDismiss = { showSharedMediaDialog = false },
                onOpenPhoto = { key ->
                    showSharedMediaDialog = false
                    fullScreenPhotoKey = key
                }
            )
        }

        messageForActions?.let { msg ->
            val isMine = msg.senderId == viewModel.currentUserId
            val canCopy = msg.text.isNotBlank() && msg.messageType in setOf("TEXT", "STICKER", "POST_SHARE")
            val canEdit = msg.canEditBy(viewModel.currentUserId)
            val remainingEditMin = if (canEdit) msg.editRemainingMinutes() else 0
            AlertDialog(
                onDismissRequest = { messageForActions = null },
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text("Opções da mensagem", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = previewTextForMessage(msg),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        val myReaction = msg.reactionBy(viewModel.currentUserId)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CHAT_REACTION_EMOJIS.forEach { emoji ->
                                val selected = myReaction == emoji
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) ZuppyPink.copy(alpha = 0.22f)
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                    border = if (selected) BorderStroke(1.dp, ZuppyPink) else null,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            viewModel.toggleChatMessageReaction(liveThread.id, msg, emoji)
                                            messageForActions = null
                                        }
                                        .testTag("chat_react_${emoji}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(text = emoji, fontSize = 19.sp)
                                    }
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    editingMessage = null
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
                                Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = null, tint = ZuppyNeonBlue)
                                Text("Responder mensagem", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    messageToForward = msg
                                    messageForActions = null
                                }
                                .testTag("chat_action_forward")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Forward, contentDescription = null, tint = ZuppyNeonBlue)
                                Text("Encaminhar", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                        if (canEdit) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        replyingTo = null
                                        editingMessage = msg
                                        messageForActions = null
                                    }
                                    .testTag("chat_action_edit")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = ZuppyViolet)
                                    Text(
                                        "Editar mensagem ($remainingEditMin min)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        if (canCopy) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        clipboardManager.setText(AnnotatedString(msg.text))
                                        Toast.makeText(context, "Texto copiado", Toast.LENGTH_SHORT).show()
                                        messageForActions = null
                                    }
                                    .testTag("chat_action_copy")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = ZuppyViolet)
                                    Text("Copiar texto", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                        if (isMine) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ZuppyCoral.copy(alpha = 0.14f),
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

        messageToForward?.let { msg ->
            ForwardMessageDialog(
                message = msg,
                chats = chats.filter { it.id != liveThread.id },
                users = users,
                myUid = viewModel.currentUserId,
                blockedIds = blockedIds,
                onDismiss = { messageToForward = null },
                onForwardToChat = { targetChat ->
                    viewModel.forwardMessageToChat(msg, targetChat)
                    messageToForward = null
                },
                onForwardToUser = { targetUser ->
                    viewModel.forwardMessageToUser(msg, targetUser)
                    messageToForward = null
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
            val gallery = sharedPhotoKeys.ifEmpty { listOf(key) }
            val startIdx = gallery.indexOf(key).coerceAtLeast(0)
            ZoomablePhotoDialog(
                mediaKeys = gallery,
                initialPage = startIdx,
                contentDescription = "Foto da conversa",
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
                            append("Pessoa relatada: $otherName (@$otherHandle)\n")
                            append("Motivo: $reasonLabel\n")
                            if (!snippet.isNullOrBlank()) append("Mensagem relatada: $snippet\n")
                            if (details.isNotBlank()) append("Resumo: ${details.trim()}")
                        }.trim().take(1000)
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
                    val enriched = "$message\n\nConversa relacionada: @$otherHandle".take(1000)
                    viewModel.createSupportTicket(subject, category, enriched)
                },
                onSubmitWithAttachment = { subject, category, message, attachmentDataUrl ->
                    showSupportDialog = false
                    val otherHandle = thread.otherHandle(viewModel.currentUserId)
                    val enriched = "$message\n\nConversa relacionada: @$otherHandle".take(1000)
                    viewModel.createSupportTicket(subject, category, enriched, attachmentDataUrl)
                }
            )
        }
    } else {
        val filteredChats = remember(chats, searchQuery, viewModel.currentUserId) {
            val q = searchQuery.trim().lowercase()
            val base = if (q.isEmpty()) chats
            else chats.filter { thread ->
                thread.otherName(viewModel.currentUserId).lowercase().contains(q) ||
                    thread.otherHandle(viewModel.currentUserId).lowercase().contains(q) ||
                    thread.lastMessageText.lowercase().contains(q)
            }
            base.sortedByDescending { if (it.isPinnedBy(viewModel.currentUserId)) 1 else 0 }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 120.dp)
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
                        Text(
                            text = "Conversas",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val newChatShape = RoundedCornerShape(999.dp)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(newChatShape)
                                .background(ZuppyBrandBrush)
                                .clickable { showNewChatDialog = true }
                                .testTag("new_chat_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.AddComment, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Nova",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = "Buscar conversas",
                                color = ZuppyBlueGray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = ZuppyBlueGray,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Limpar busca", tint = ZuppyBlueGray)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = ZuppyVioletSoft,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            cursorColor = ZuppyPink
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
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
                            val ctaShape = RoundedCornerShape(16.dp)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(ctaShape)
                                    .background(ZuppyBrandBrush)
                                    .clickable { showNewChatDialog = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Iniciar conversa",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                                )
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
                    val isPinned = thread.isPinnedBy(viewModel.currentUserId)
                    val isMuted = thread.isMutedBy(viewModel.currentUserId)
                    val isBlocked = otherUid in blockedIds
                    val previewRaw = thread.lastMessageText.trim()
                    val previewLower = previewRaw.lowercase()
                    val previewIcon = when {
                        isBlocked -> Icons.Rounded.Block
                        previewLower == "figurinha" || previewLower.startsWith("figurinha ") -> Icons.Rounded.EmojiEmotions
                        previewLower.contains("mensagem de voz") || previewLower.startsWith("áudio") -> Icons.Rounded.GraphicEq
                        previewLower == "foto" || previewLower.startsWith("foto ") -> Icons.Rounded.PhotoLibrary
                        else -> null
                    }
                    val cardShape = RoundedCornerShape(18.dp)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                            .clip(cardShape)
                            .combinedClickable(
                                onClick = { viewModel.selectChat(thread) },
                                onLongClick = { threadForActions = thread }
                            )
                            .testTag("chat_thread_card_${thread.id}"),
                        shape = cardShape,
                        color = if (unread && !isMuted) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = 0.85.dp,
                            color = when {
                                unread && !isMuted -> ZuppyPink.copy(alpha = 0.34f)
                                isPinned -> ZuppyVioletSoft.copy(alpha = 0.45f)
                                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ZuppyAvatar(
                                avatarKey = thread.otherAvatarKey(viewModel.currentUserId),
                                displayName = thread.otherName(viewModel.currentUserId),
                                size = 50.dp,
                                online = !isBlocked && showOthersOnline && otherUser?.isCurrentlyOnline(presenceNowMs) == true
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = thread.otherName(viewModel.currentUserId),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = 15.sp,
                                            fontWeight = if (unread) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (otherBadge != null) {
                                        VerifiedBadge(
                                            badgeType = otherBadge,
                                            size = 15.dp,
                                            modifier = Modifier.testTag("chat_list_verified_badge_${thread.id}")
                                        )
                                    }
                                    if (isPinned) {
                                        Icon(
                                            imageVector = Icons.Rounded.PushPin,
                                            contentDescription = "Conversa fixada",
                                            tint = ZuppyViolet,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    if (isMuted) {
                                        Icon(
                                            imageVector = Icons.Rounded.NotificationsOff,
                                            contentDescription = "Conversa silenciada",
                                            tint = ZuppyBlueGray,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    if (isBlocked) {
                                        Icon(
                                            imageVector = Icons.Rounded.Block,
                                            contentDescription = "Bloqueado",
                                            tint = ZuppyPink,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    if (previewIcon != null) {
                                        Icon(
                                            imageVector = previewIcon,
                                            contentDescription = null,
                                            tint = when {
                                                isBlocked -> ZuppyPink
                                                unread && !isMuted -> ZuppyNeonBlue
                                                else -> ZuppyBlueGray
                                            },
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = if (isBlocked) "Usuário bloqueado" else previewRaw.ifBlank { "Inicie a conversa" },
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 13.sp,
                                            fontWeight = if (unread && !isMuted) FontWeight.Bold else FontWeight.Normal
                                        ),
                                        color = when {
                                            isBlocked -> ZuppyPink
                                            unread && !isMuted -> MaterialTheme.colorScheme.onSurface
                                            else -> ZuppyBlueGray
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Text(
                                    text = formatRelativeTime(thread.updatedAt),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = if (unread && !isMuted) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (unread && !isMuted) ZuppyPink else ZuppyBlueGray
                                )
                                if (unread) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(if (isMuted) ZuppyBlueGray else ZuppyPink)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.size(9.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        threadForActions?.let { targetThread ->
            val isPinned = targetThread.isPinnedBy(viewModel.currentUserId)
            val isMuted = targetThread.isMutedBy(viewModel.currentUserId)
            AlertDialog(
                onDismissRequest = { threadForActions = null },
                containerColor = MaterialTheme.colorScheme.surface,
                title = {
                    Text(
                        text = targetThread.otherName(viewModel.currentUserId),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.toggleChatPinned(targetThread)
                                    threadForActions = null
                                }
                                .testTag("chat_list_action_pin")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.PushPin, contentDescription = null, tint = ZuppyViolet)
                                Text(
                                    text = if (isPinned) "Desafixar conversa" else "Fixar conversa no topo",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.toggleChatMuted(targetThread)
                                    threadForActions = null
                                }
                                .testTag("chat_list_action_mute")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (isMuted) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                                    contentDescription = null,
                                    tint = ZuppyNeonBlue
                                )
                                Text(
                                    text = if (isMuted) "Ativar notificações" else "Silenciar conversa",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { threadForActions = null }) { Text("Fechar") }
                }
            )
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
                                    online = !isBlocked && showOthersOnline && user.isCurrentlyOnline(presenceNowMs)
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

private sealed interface ChatListItem {
    data class DateHeader(val key: String, val label: String) : ChatListItem
    data class MessageRow(
        val msg: ChatMessage,
        val isFirstInGroup: Boolean,
        val isLastInGroup: Boolean
    ) : ChatListItem
}

@Composable
private fun SharedChatMediaDialog(
    otherName: String,
    photoKeys: List<String>,
    onDismiss: () -> Unit,
    onOpenPhoto: (String) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 520.dp)
                .heightIn(max = 540.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Mídia compartilhada",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Fotos na conversa com $otherName",
                            style = MaterialTheme.typography.labelSmall,
                            color = ZuppyBlueGray
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = ZuppyBlueGray)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                if (photoKeys.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Rounded.Collections,
                        title = "Nenhuma foto ainda",
                        subtitle = "As fotos enviadas nesta conversa aparecerão aqui."
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(photoKeys) { key ->
                            ZuppyMediaImage(
                                mediaKey = key,
                                contentDescription = "Foto compartilhada — toque para ampliar",
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onOpenPhoto(key) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun ChatConversationView(
    thread: ChatThread,
    myUid: String,
    otherOnline: Boolean,
    lastSeenText: String = "",
    otherBadge: VerificationBadgeType? = null,
    onBadgeClick: (VerificationBadgeType) -> Unit = {},
    isBlocked: Boolean,
    isPinned: Boolean = false,
    isMuted: Boolean = false,
    messagesState: UiState<List<ChatMessage>>,
    messages: List<ChatMessage>,
    replyingTo: ChatMessage?,
    editingMessage: ChatMessage? = null,
    onClearReply: () -> Unit,
    onCancelEdit: () -> Unit = {},
    onSubmitEdit: (ChatMessage, String) -> Unit = { _, _ -> },
    onSwipeReply: (ChatMessage) -> Unit = {},
    onTogglePin: () -> Unit = {},
    onToggleMute: () -> Unit = {},
    onBack: () -> Unit,
    onOpenProfile: () -> Unit = {},
    onOpenSharedMedia: () -> Unit = {},
    onSendText: (String) -> Unit,
    onSendPhoto: (String) -> Unit,
    onSendAudio: (Long, String) -> Unit,
    onSendSticker: (String) -> Unit,
    onOpenPhoto: (String) -> Unit,
    onToggleReaction: (ChatMessage, String) -> Unit = { _, _ -> },
    onTypingChanged: (Boolean) -> Unit = {},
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
    var showSearchBar by remember { mutableStateOf(false) }
    var inChatSearch by remember { mutableStateOf("") }
    var activeMatchPos by remember { mutableIntStateOf(0) }
    var isRecording by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableLongStateOf(0L) }
    var audioError by remember { mutableStateOf<String?>(null) }
    var playingMessageId by remember { mutableStateOf<String?>(null) }

    val voiceRecorder = remember(context) { VoiceNoteRecorder(context) }
    val voicePlayer = remember(context) { VoiceNotePlayer(context) }

    LaunchedEffect(editingMessage?.id) {
        if (editingMessage != null) {
            draft = editingMessage.text
            showStickerTray = false
        }
    }

    val chatItems = remember(messages) {
        buildList {
            var previousDay: String? = null
            messages.forEachIndexed { index, msg ->
                val dayLabel = formatChatDateSeparator(msg.createdAt)
                if (dayLabel != previousDay) {
                    add(ChatListItem.DateHeader(key = "date_${dayLabel}_$index", label = dayLabel))
                    previousDay = dayLabel
                }
                val prev = messages.getOrNull(index - 1)
                val next = messages.getOrNull(index + 1)
                val prevSameDay = prev != null && formatChatDateSeparator(prev.createdAt) == dayLabel
                val nextSameDay = next != null && formatChatDateSeparator(next.createdAt) == dayLabel
                val isFirst = !prevSameDay || prev?.senderId != msg.senderId
                val isLast = !nextSameDay || next?.senderId != msg.senderId
                add(ChatListItem.MessageRow(msg = msg, isFirstInGroup = isFirst, isLastInGroup = isLast))
            }
        }
    }

    val normalizedSearch = inChatSearch.trim().lowercase()
    val matchIndices = remember(chatItems, normalizedSearch) {
        if (normalizedSearch.isEmpty()) emptyList()
        else chatItems.mapIndexedNotNull { index, item ->
            if (item is ChatListItem.MessageRow) {
                val msg = item.msg
                val matches = !msg.deleted && !msg.hiddenByAdmin && (
                    msg.text.lowercase().contains(normalizedSearch) ||
                        msg.sharedPostCaption.lowercase().contains(normalizedSearch) ||
                        msg.sharedPostAuthor.lowercase().contains(normalizedSearch)
                    )
                if (matches) index else null
            } else {
                null
            }
        }
    }
    val activeMatchListIndex = matchIndices.getOrNull(activeMatchPos)

    LaunchedEffect(normalizedSearch, matchIndices.size) {
        if (matchIndices.isEmpty()) {
            activeMatchPos = 0
        } else {
            activeMatchPos = matchIndices.lastIndex
            listState.animateScrollToItem(matchIndices.last())
        }
    }

    LaunchedEffect(activeMatchPos, matchIndices) {
        val target = matchIndices.getOrNull(activeMatchPos)
        if (target != null && normalizedSearch.isNotEmpty()) {
            listState.animateScrollToItem(target)
        }
    }

    var typingNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val otherIsTyping = !isBlocked && thread.isOtherTyping(myUid, typingNowMs)

    LaunchedEffect(Unit) {
        while (true) {
            delay(2_000L)
            typingNowMs = System.currentTimeMillis()
        }
    }

    LaunchedEffect(draft, isBlocked, thread.id) {
        if (isBlocked || draft.isBlank()) {
            onTypingChanged(false)
            return@LaunchedEffect
        }
        onTypingChanged(true)
        delay(4_000L)
        onTypingChanged(false)
    }

    DisposableEffect(thread.id) {
        onDispose {
            onTypingChanged(false)
            voiceRecorder.stopAndDiscard()
            voicePlayer.stop()
        }
    }

    LaunchedEffect(chatItems.size, inChatSearch) {
        if (chatItems.isNotEmpty() && inChatSearch.isBlank()) {
            listState.scrollToItem(chatItems.lastIndex)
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
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Single Conversation Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("chat_back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenProfile)
                        .padding(vertical = 2.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ZuppyAvatar(
                        avatarKey = thread.otherAvatarKey(myUid),
                        displayName = thread.otherName(myUid),
                        size = 42.dp,
                        online = otherOnline
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = thread.otherName(myUid),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (otherBadge != null) {
                                VerifiedBadge(
                                    badgeType = otherBadge,
                                    size = 16.dp,
                                    onClick = { onBadgeClick(otherBadge) },
                                    modifier = Modifier.testTag("chat_header_verified_badge")
                                )
                            }
                        }
                        val subtitle = when {
                            isBlocked -> "Bloqueado"
                            otherIsTyping -> "Digitando..."
                            otherOnline -> "@${thread.otherHandle(myUid)} · Online agora"
                            lastSeenText.isNotBlank() -> "@${thread.otherHandle(myUid)} · $lastSeenText"
                            else -> "@${thread.otherHandle(myUid)}"
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                isBlocked -> ZuppyPink
                                otherOnline -> ZuppyNeonBlue
                                else -> ZuppyBlueGray
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Box {
                    IconButton(
                        onClick = { showMoreMenu = true },
                        modifier = Modifier.testTag("chat_more_options_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Opções da conversa",
                            tint = Color.White
                        )
                    }
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false },
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        DropdownMenuItem(
                            text = { Text("Ver perfil", color = MaterialTheme.colorScheme.onSurface) },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = ZuppyNeonBlue) },
                            onClick = {
                                showMoreMenu = false
                                onOpenProfile()
                            },
                            modifier = Modifier.testTag("chat_view_profile_option")
                        )
                        DropdownMenuItem(
                            text = { Text("Buscar na conversa", color = MaterialTheme.colorScheme.onSurface) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ZuppyViolet) },
                            onClick = {
                                showMoreMenu = false
                                showSearchBar = !showSearchBar
                                if (!showSearchBar) inChatSearch = ""
                            },
                            modifier = Modifier.testTag("chat_search_option")
                        )
                        DropdownMenuItem(
                            text = { Text(if (isPinned) "Desafixar conversa" else "Fixar conversa", color = MaterialTheme.colorScheme.onSurface) },
                            leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null, tint = ZuppyViolet) },
                            onClick = {
                                showMoreMenu = false
                                onTogglePin()
                            },
                            modifier = Modifier.testTag("chat_header_pin_option")
                        )
                        DropdownMenuItem(
                            text = { Text(if (isMuted) "Ativar notificações" else "Silenciar conversa", color = MaterialTheme.colorScheme.onSurface) },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isMuted) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                                    contentDescription = null,
                                    tint = ZuppyNeonBlue
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                onToggleMute()
                            },
                            modifier = Modifier.testTag("chat_header_mute_option")
                        )
                        DropdownMenuItem(
                            text = { Text("Mídia compartilhada", color = MaterialTheme.colorScheme.onSurface) },
                            leadingIcon = { Icon(Icons.Rounded.Collections, contentDescription = null, tint = ZuppyNeonBlue) },
                            onClick = {
                                showMoreMenu = false
                                onOpenSharedMedia()
                            },
                            modifier = Modifier.testTag("chat_shared_media_option")
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        DropdownMenuItem(
                            text = { Text(if (isBlocked) "Desbloquear usuário" else "Bloquear usuário", color = MaterialTheme.colorScheme.onSurface) },
                            leadingIcon = { Icon(Icons.Rounded.Block, contentDescription = null, tint = ZuppyPink) },
                            onClick = {
                                showMoreMenu = false
                                onToggleBlock()
                            },
                            modifier = Modifier.testTag("chat_block_user_option")
                        )
                        DropdownMenuItem(
                            text = { Text("Denunciar conversa", color = MaterialTheme.colorScheme.onSurface) },
                            leadingIcon = { Icon(Icons.Rounded.Flag, contentDescription = null, tint = ZuppyCoral) },
                            onClick = {
                                showMoreMenu = false
                                onReportConversation()
                            },
                            modifier = Modifier.testTag("chat_report_conversation_option")
                        )
                        DropdownMenuItem(
                            text = { Text("Falar com o Suporte", color = MaterialTheme.colorScheme.onSurface) },
                            leadingIcon = { Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = ZuppyNeonBlue) },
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

        // In-chat Search Bar with match counter and jump arrows
        AnimatedVisibility(visible = showSearchBar) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    OutlinedTextField(
                        value = inChatSearch,
                        onValueChange = { inChatSearch = it },
                        placeholder = { Text("Buscar nesta conversa...", color = ZuppyBlueGray) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ZuppyNeonBlue) },
                        trailingIcon = {
                            if (normalizedSearch.isNotEmpty()) {
                                Text(
                                    text = if (matchIndices.isEmpty()) "0/0" else "${activeMatchPos + 1}/${matchIndices.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (matchIndices.isEmpty()) ZuppyCoral else ZuppyNeonBlue,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ZuppyNeonBlue,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_in_conversation_search_input")
                    )
                    if (matchIndices.size > 1) {
                        IconButton(
                            onClick = {
                                activeMatchPos = if (activeMatchPos > 0) activeMatchPos - 1 else matchIndices.lastIndex
                            },
                            modifier = Modifier.testTag("chat_search_prev_button")
                        ) {
                            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Anterior", tint = MaterialTheme.colorScheme.onSurface)
                        }
                        IconButton(
                            onClick = {
                                activeMatchPos = if (activeMatchPos < matchIndices.lastIndex) activeMatchPos + 1 else 0
                            },
                            modifier = Modifier.testTag("chat_search_next_button")
                        ) {
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Próximo", tint = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                    IconButton(
                        onClick = {
                            inChatSearch = ""
                            showSearchBar = false
                        }
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Fechar busca", tint = ZuppyBlueGray)
                    }
                }
            }
        }

        // Messages area (anchored cleanly above composer)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                messagesState is UiState.Loading -> {
                    CircularProgressIndicator(
                        color = ZuppyNeonBlue,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                messagesState is UiState.Error -> {
                    EmptyStateCard(
                        icon = Icons.Rounded.Forum,
                        title = "Erro ao carregar conversa",
                        subtitle = messagesState.message,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                    )
                }
                chatItems.isEmpty() && inChatSearch.isNotBlank() -> {
                    EmptyStateCard(
                        icon = Icons.Rounded.Search,
                        title = "Nenhuma mensagem encontrada",
                        subtitle = "Tente outro termo para buscar na conversa.",
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                    )
                }
                chatItems.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ZuppyAvatar(
                            avatarKey = thread.otherAvatarKey(myUid),
                            displayName = thread.otherName(myUid),
                            size = 64.dp,
                            online = otherOnline
                        )
                        Text(
                            text = "Comece uma conversa com ${thread.otherName(myUid)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Envie uma mensagem, foto ou áudio para quebrar o gelo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ZuppyBlueGray
                        )
                        if (!isBlocked) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("Olá! Tudo bem?", "Vi sua publicação!", "Vamos conversar?").forEach { starter ->
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(1.dp, ZuppyNeonBlue.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clickable { onSendText(starter) }
                                    ) {
                                        Text(
                                            text = starter,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        contentPadding = PaddingValues(top = 12.dp, bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.Bottom)
                    ) {
                        items(
                            items = chatItems,
                            key = { item ->
                                when (item) {
                                    is ChatListItem.DateHeader -> item.key
                                    is ChatListItem.MessageRow -> item.msg.id
                                }
                            }
                        ) { item ->
                            when (item) {
                                is ChatListItem.DateHeader -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                        ) {
                                            Text(
                                                text = item.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ZuppyBlueGray,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                                is ChatListItem.MessageRow -> {
                                    val msg = item.msg
                                    val itemIndex = chatItems.indexOfFirst { it is ChatListItem.MessageRow && it.msg.id == msg.id }
                                    val isActiveSearchMatch = normalizedSearch.isNotEmpty() && itemIndex == activeMatchListIndex
                                    val isMine = msg.senderId == myUid
                                    val isPlaying = playingMessageId == msg.id
                                    val topPad = if (item.isFirstInGroup) 8.dp else 0.dp
                                    val bubbleShape = RoundedCornerShape(
                                        topStart = if (!isMine && !item.isFirstInGroup) 6.dp else 18.dp,
                                        topEnd = if (isMine && !item.isFirstInGroup) 6.dp else 18.dp,
                                        bottomStart = if (!isMine && item.isLastInGroup) 4.dp else if (!isMine) 6.dp else 18.dp,
                                        bottomEnd = if (isMine && item.isLastInGroup) 4.dp else if (isMine) 6.dp else 18.dp
                                    )
                                    val useGradient = isMine && !msg.deleted && !msg.hiddenByAdmin
                                    val canSwipeReply = !isBlocked && !msg.deleted && !msg.hiddenByAdmin
                                    val reactionCounts = remember(msg.reactions) { msg.reactionCounts() }
                                    SwipeToReplyContainer(
                                        enabled = canSwipeReply,
                                        isMine = isMine,
                                        onTriggerReply = { onSwipeReply(msg) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = topPad)
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .widthIn(max = 286.dp)
                                                    .clip(bubbleShape)
                                                    .then(
                                                        when {
                                                            msg.hiddenByAdmin -> Modifier.background(ZuppyCoral.copy(alpha = 0.14f))
                                                            msg.deleted -> Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                                                            useGradient -> Modifier.background(ZuppyBrandBrush)
                                                            else -> Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                                                        }
                                                    )
                                                    .then(
                                                        if (isActiveSearchMatch) {
                                                            Modifier.background(ZuppyPink.copy(alpha = 0.18f))
                                                        } else Modifier
                                                    )
                                                    .combinedClickable(
                                                        onClick = {
                                                            if (!msg.deleted && !msg.hiddenByAdmin && msg.messageType == "PHOTO" && msg.mediaKey.isNotBlank()) {
                                                                onOpenPhoto(msg.mediaKey)
                                                            }
                                                        },
                                                        onLongClick = { onMessageLongPress(msg) }
                                                    )
                                            ) {
                                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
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
                                                                color = ZuppyBlueGray,
                                                                modifier = Modifier.padding(top = 4.dp)
                                                            )
                                                        }
                                                    } else if (msg.deleted) {
                                                        Text(
                                                            text = "Mensagem apagada",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            fontStyle = FontStyle.Italic,
                                                            color = ZuppyBlueGray
                                                        )
                                                    } else {
                                                        if (msg.forwarded) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                                modifier = Modifier.padding(bottom = 4.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.AutoMirrored.Rounded.Forward,
                                                                    contentDescription = null,
                                                                    tint = if (isMine) Color.White.copy(alpha = 0.8f) else ZuppyBlueGray,
                                                                    modifier = Modifier.size(13.dp)
                                                                )
                                                                Text(
                                                                    text = "Encaminhada",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontStyle = FontStyle.Italic,
                                                                    color = if (isMine) Color.White.copy(alpha = 0.8f) else ZuppyBlueGray
                                                                )
                                                            }
                                                        }
                                                        if (msg.replyToText.isNotBlank()) {
                                                            Surface(
                                                                shape = RoundedCornerShape(8.dp),
                                                                color = if (isMine) Color.Black.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .padding(bottom = 6.dp)
                                                            ) {
                                                                Text(
                                                                    text = "${if (msg.replyToSenderId == myUid) "Você" else thread.otherName(myUid)}: ${msg.replyToText}",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = if (isMine) Color.White.copy(alpha = 0.92f) else ZuppyBlueGray,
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
                                                                        .size(width = 216.dp, height = 164.dp)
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
                                                                                if (isMine) Color.White.copy(alpha = 0.2f)
                                                                                else ZuppyNeonBlue.copy(alpha = 0.16f)
                                                                            )
                                                                    ) {
                                                                        Icon(
                                                                            imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                                                            contentDescription = if (isPlaying) "Parar áudio" else "Reproduzir áudio",
                                                                            tint = if (isMine) Color.White else ZuppyNeonBlue
                                                                        )
                                                                    }
                                                                    Icon(Icons.Rounded.GraphicEq, null, tint = if (isMine) Color.White else ZuppyNeonBlue)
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
                                                            "POST_SHARE" -> {
                                                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                                    Surface(
                                                                        shape = RoundedCornerShape(12.dp),
                                                                        color = if (isMine) Color.Black.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerHigh
                                                                    ) {
                                                                        Column(
                                                                            modifier = Modifier.padding(8.dp),
                                                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                                                        ) {
                                                                            if (msg.mediaKey.isNotBlank()) {
                                                                                ZuppyMediaImage(
                                                                                    mediaKey = msg.mediaKey,
                                                                                    contentDescription = "Publicação compartilhada",
                                                                                    modifier = Modifier
                                                                                        .size(width = 216.dp, height = 140.dp)
                                                                                        .clip(RoundedCornerShape(10.dp))
                                                                                )
                                                                            }
                                                                            if (msg.sharedPostAuthor.isNotBlank()) {
                                                                                Text(
                                                                                    text = "Publicação de ${msg.sharedPostAuthor}",
                                                                                    color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface,
                                                                                    style = MaterialTheme.typography.labelMedium,
                                                                                    fontWeight = FontWeight.Bold
                                                                                )
                                                                            }
                                                                            if (msg.sharedPostCaption.isNotBlank()) {
                                                                                Text(
                                                                                    text = buildHighlightedChatText(msg.sharedPostCaption, normalizedSearch, isMine),
                                                                                    color = if (isMine) Color.White.copy(alpha = 0.88f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                                                    style = MaterialTheme.typography.bodySmall,
                                                                                    maxLines = 2
                                                                                )
                                                                            }
                                                                        }
                                                                    }
                                                                    if (msg.text.isNotBlank()) {
                                                                        Text(
                                                                            text = buildHighlightedChatText(msg.text, normalizedSearch, isMine),
                                                                            color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface,
                                                                            style = MaterialTheme.typography.bodyMedium
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                            else -> {
                                                                Text(
                                                                    text = buildHighlightedChatText(msg.text, normalizedSearch, isMine),
                                                                    color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface,
                                                                    style = MaterialTheme.typography.bodyMedium
                                                                )
                                                            }
                                                        }
                                                    }
                                                    Row(
                                                        modifier = Modifier
                                                            .align(Alignment.End)
                                                            .padding(top = 3.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        if (msg.editedAt != null && !msg.deleted && !msg.hiddenByAdmin) {
                                                            Text(
                                                                text = "editada ·",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontSize = 10.sp,
                                                                fontStyle = FontStyle.Italic,
                                                                color = if (isMine) Color.White.copy(alpha = 0.78f) else ZuppyBlueGray
                                                            )
                                                        }
                                                        Text(
                                                            text = formatMessageClockTime(msg.createdAt),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontSize = 10.sp,
                                                            color = if (isMine && !msg.deleted && !msg.hiddenByAdmin) Color.White.copy(alpha = 0.8f)
                                                            else ZuppyBlueGray
                                                        )
                                                        if (isMine && !msg.deleted && !msg.hiddenByAdmin) {
                                                            Icon(
                                                                imageVector = if (msg.seen) Icons.Rounded.DoneAll else Icons.Rounded.Done,
                                                                contentDescription = if (msg.seen) "Visualizada" else "Enviada",
                                                                tint = if (msg.seen) ZuppyNeonBlue else Color.White.copy(alpha = 0.72f),
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            if (!msg.deleted && !msg.hiddenByAdmin && reactionCounts.isNotEmpty()) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp)
                                                ) {
                                                    val myEmoji = msg.reactionBy(myUid)
                                                    reactionCounts.forEach { (emoji, count) ->
                                                        val mine = myEmoji == emoji
                                                        Surface(
                                                            shape = RoundedCornerShape(999.dp),
                                                            color = if (mine) ZuppyPink.copy(alpha = 0.22f)
                                                            else MaterialTheme.colorScheme.surfaceVariant,
                                                            border = BorderStroke(
                                                                1.dp,
                                                                if (mine) ZuppyPink else MaterialTheme.colorScheme.outlineVariant
                                                            ),
                                                            modifier = Modifier
                                                                .minimumInteractiveComponentSize()
                                                                .clip(RoundedCornerShape(999.dp))
                                                                .clickable { onToggleReaction(msg, emoji) }
                                                        ) {
                                                            Text(
                                                                text = if (count > 1) "$emoji $count" else emoji,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurface,
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Real-time typing indicator strip above composer
        AnimatedVisibility(visible = otherIsTyping) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(0.8.dp, ZuppyNeonBlue.copy(alpha = 0.45f)),
                    modifier = Modifier.testTag("chat_typing_indicator")
                ) {
                    Text(
                        text = "${thread.otherName(myUid)} está digitando...",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Audio error feedback strip
        AnimatedVisibility(visible = audioError != null) {
            Surface(
                color = ZuppyPink.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = audioError.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = ZuppyPink,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { audioError = null }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Fechar aviso", tint = ZuppyPink)
                    }
                }
            }
        }

        // Edit mode banner
        AnimatedVisibility(visible = editingMessage != null && !isBlocked) {
            editingMessage?.let { editing ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, tint = ZuppyViolet)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Editando mensagem",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = ZuppyViolet
                            )
                            Text(
                                text = editing.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = {
                                onCancelEdit()
                                draft = ""
                            },
                            modifier = Modifier.testTag("chat_cancel_edit_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancelar edição", tint = ZuppyBlueGray)
                        }
                    }
                }
            }
        }

        // Reply preview bar
        AnimatedVisibility(visible = editingMessage == null && replyingTo != null && !isBlocked) {
            replyingTo?.let { rep ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = null, tint = ZuppyNeonBlue)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Respondendo a ${if (rep.senderId == myUid) "você mesmo" else thread.otherName(myUid)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = ZuppyNeonBlue
                            )
                            Text(
                                text = previewTextForMessage(rep),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onClearReply) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancelar resposta", tint = ZuppyBlueGray)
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
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(listOf("🦊", "🔥", "💜", "😂", "✨", "🎉", "🚀", "👏", "💙", "😍")) { sticker ->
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

        // Blocked Banner OR Recording Bar OR Composer (flush at bottom above keyboard!)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        if (isBlocked) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Block, contentDescription = null, tint = ZuppyPink)
                    Text(
                        text = "Você bloqueou @${thread.otherHandle(myUid)}. Desbloqueie para voltar a conversar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onToggleBlock, modifier = Modifier.testTag("chat_banner_unblock_button")) {
                        Text("Desbloquear", color = ZuppyPink, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else if (isRecording) {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, tint = ZuppyPink)
                    Text(
                        text = "Gravando áudio... ${recordingSeconds}s / 30s",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = ZuppyPink,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        isRecording = false
                        voiceRecorder.stopAndDiscard()
                    }) {
                        Text("Cancelar", color = ZuppyBlueGray)
                    }
                    Button(
                        onClick = {
                            isRecording = false
                            voiceRecorder.stopAndEncode()
                                .onSuccess { clip -> onSendAudio(clip.durationSec, clip.dataUrl) }
                                .onFailure { audioError = it.message ?: "Erro ao enviar áudio." }
                        },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(ZuppyBrandBrush)
                            .testTag("chat_send_recorded_audio_button")
                    ) {
                        Text("Enviar", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Enviar foto", tint = ZuppyNeonBlue)
                    }
                    IconButton(
                        onClick = { showStickerTray = !showStickerTray },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.Rounded.EmojiEmotions,
                            contentDescription = "Figurinhas e emojis",
                            tint = if (showStickerTray) ZuppyPink else ZuppyViolet
                        )
                    }
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { if (it.length <= 1000) draft = it },
                        placeholder = { Text("Mensagem...", color = ZuppyBlueGray) },
                        singleLine = false,
                        maxLines = 4,
                        shape = RoundedCornerShape(22.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ZuppyNeonBlue,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_message_input")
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
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("chat_record_audio_button")
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = "Gravar áudio", tint = ZuppyViolet)
                        }
                    } else {
                        IconButton(
                            onClick = {
                                val targetEdit = editingMessage
                                if (targetEdit != null) {
                                    onSubmitEdit(targetEdit, draft)
                                    draft = ""
                                } else {
                                    onSendText(draft)
                                    draft = ""
                                }
                            },
                            modifier = Modifier
                                .padding(start = 4.dp)
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(ZuppyBrandBrush)
                                .testTag("chat_send_button")
                        ) {
                            Icon(
                                imageVector = if (editingMessage != null) Icons.Rounded.Done else Icons.AutoMirrored.Rounded.Send,
                                contentDescription = if (editingMessage != null) "Salvar edição" else stringResource(R.string.cd_send),
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun buildHighlightedChatText(
    text: String,
    normalizedQuery: String,
    isMine: Boolean
): AnnotatedString = buildAnnotatedString {
    append(text)
    if (normalizedQuery.isBlank()) return@buildAnnotatedString
    val lower = text.lowercase()
    val highlightBg = if (isMine) Color.White.copy(alpha = 0.34f) else ZuppyPink.copy(alpha = 0.28f)
    val highlightFg = if (isMine) Color.Black else Color.Unspecified
    var start = 0
    while (start < lower.length) {
        val found = lower.indexOf(normalizedQuery, startIndex = start)
        if (found < 0) break
        addStyle(
            style = SpanStyle(
                background = highlightBg,
                color = highlightFg,
                fontWeight = FontWeight.Bold
            ),
            start = found,
            end = found + normalizedQuery.length
        )
        start = found + normalizedQuery.length
    }
}

@Composable
private fun SwipeToReplyContainer(
    enabled: Boolean,
    isMine: Boolean,
    onTriggerReply: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val maxSwipePx = with(density) { 68.dp.toPx() }
    val thresholdPx = with(density) { 50.dp.toPx() }
    val offsetX = remember { Animatable(0f) }
    var triggered by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        val progress = (abs(offsetX.value) / thresholdPx).coerceIn(0f, 1f)
        if (enabled && abs(offsetX.value) > 4f) {
            Box(
                modifier = Modifier
                    .align(if (isMine) Alignment.CenterEnd else Alignment.CenterStart)
                    .padding(horizontal = 8.dp)
                    .size(34.dp)
                    .graphicsLayer {
                        alpha = progress
                        scaleX = 0.7f + 0.3f * progress
                        scaleY = 0.7f + 0.3f * progress
                    }
                    .clip(CircleShape)
                    .background(if (progress >= 1f) ZuppyNeonBlue else MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Reply,
                    contentDescription = null,
                    tint = if (progress >= 1f) Color.White else ZuppyNeonBlue,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .then(
                    if (!enabled) Modifier
                    else Modifier.pointerInput(isMine, enabled) {
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { _, dragAmount ->
                                val raw = offsetX.value + dragAmount
                                val clamped = if (isMine) {
                                    raw.coerceIn(-maxSwipePx, 0f)
                                } else {
                                    raw.coerceIn(0f, maxSwipePx)
                                }
                                if (abs(clamped) >= thresholdPx && !triggered) {
                                    triggered = true
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                scope.launch { offsetX.snapTo(clamped) }
                            },
                            onDragEnd = {
                                val shouldReply = triggered || abs(offsetX.value) >= thresholdPx
                                triggered = false
                                scope.launch {
                                    offsetX.animateTo(0f, animationSpec = spring())
                                }
                                if (shouldReply) onTriggerReply()
                            },
                            onDragCancel = {
                                triggered = false
                                scope.launch {
                                    offsetX.animateTo(0f, animationSpec = spring())
                                }
                            }
                        )
                    }
                )
        ) {
            content()
        }
    }
}

@Composable
private fun ForwardMessageDialog(
    message: ChatMessage,
    chats: List<ChatThread>,
    users: List<UserProfile>,
    myUid: String,
    blockedIds: Set<String>,
    onDismiss: () -> Unit,
    onForwardToChat: (ChatThread) -> Unit,
    onForwardToUser: (UserProfile) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()

    val existingChatOtherIds = remember(chats, myUid) {
        chats.map { it.otherUserId(myUid) }.toSet()
    }
    val filteredChats = remember(chats, q, myUid, blockedIds) {
        chats.filter { thread ->
            val otherId = thread.otherUserId(myUid)
            otherId !in blockedIds && (
                q.isEmpty() ||
                    thread.otherName(myUid).lowercase().contains(q) ||
                    thread.otherHandle(myUid).lowercase().contains(q)
                )
        }.sortedByDescending { if (it.isPinnedBy(myUid)) 1 else 0 }
    }
    val filteredUsers = remember(users, existingChatOtherIds, q, myUid, blockedIds) {
        users.filter { user ->
            val uid = user.uid.ifBlank { user.id }
            uid != myUid && uid !in blockedIds && uid !in existingChatOtherIds && (
                q.isEmpty() ||
                    user.displayName.lowercase().contains(q) ||
                    user.handle.lowercase().contains(q)
                )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.AutoMirrored.Rounded.Forward, contentDescription = null, tint = ZuppyNeonBlue)
                Text("Encaminhar mensagem", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = previewTextForMessage(message),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Buscar contato...", color = ZuppyBlueGray) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ZuppyNeonBlue) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat_forward_search_input")
                )
                if (filteredChats.isEmpty() && filteredUsers.isEmpty()) {
                    Text(
                        text = "Nenhum contato disponível para encaminhar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ZuppyBlueGray
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                        items(filteredChats, key = { "chat_${it.id}" }) { chat ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onForwardToChat(chat) }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ZuppyAvatar(
                                    avatarKey = chat.otherAvatarKey(myUid),
                                    displayName = chat.otherName(myUid),
                                    size = 40.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = chat.otherName(myUid),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "@${chat.otherHandle(myUid)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ZuppyBlueGray
                                    )
                                }
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Encaminhar", tint = ZuppyNeonBlue, modifier = Modifier.size(18.dp))
                            }
                        }
                        items(filteredUsers, key = { "user_${it.id.ifBlank { it.uid }}" }) { user ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onForwardToUser(user) }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ZuppyAvatar(
                                    avatarKey = user.avatarKey,
                                    displayName = user.displayName,
                                    size = 40.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = user.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "@${user.handle}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ZuppyBlueGray
                                    )
                                }
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Encaminhar", tint = ZuppyNeonBlue, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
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
