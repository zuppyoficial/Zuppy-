package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ChatMessage
import com.example.data.ChatThread
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.formatRelativeTime
import com.example.ui.ZuppyViewModel
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.ZuppyAvatar
import com.example.ui.components.ZuppyMediaImage
import com.example.ui.theme.ZuppyBrandBrush
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyMint
import com.example.ui.theme.ZuppyViolet

@Composable
fun MessagesScreen(viewModel: ZuppyViewModel) {
    val activeChat by viewModel.activeChat.collectAsStateWithLifecycle()
    val chatsState by viewModel.chatsState.collectAsStateWithLifecycle()
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val messagesState by viewModel.activeMessagesState.collectAsStateWithLifecycle()

    val chats = (chatsState as? UiState.Success)?.data.orEmpty()
    val users = (usersState as? UiState.Success)?.data.orEmpty()
    var showNewChatDialog by remember { mutableStateOf(false) }

    if (activeChat != null) {
        val thread = activeChat!!
        BackHandler { viewModel.selectChat(null) }
        val messages = (messagesState as? UiState.Success)?.data.orEmpty()
        val otherUser = users.firstOrNull { it.uid == thread.otherUserId(viewModel.currentUserId) }

        LaunchedEffect(thread.id, messages.size, thread.unreadBy) {
            val hasUnread = viewModel.currentUserId in thread.unreadBy ||
                messages.any { it.senderId != viewModel.currentUserId && !it.seen }
            if (hasUnread) {
                viewModel.markChatSeen(thread, messages)
            }
        }

        ChatConversationView(
            thread = thread,
            myUid = viewModel.currentUserId,
            otherOnline = otherUser?.online == true,
            otherBadge = otherUser?.activeBadgeType(),
            messages = messages,
            onBack = { viewModel.selectChat(null) },
            onSendText = { viewModel.sendMessage(text = it, messageType = "TEXT") },
            onSendPhoto = { uri -> viewModel.sendMessage(text = "Foto", mediaKey = uri, messageType = "PHOTO") },
            onSendAudio = { secs -> viewModel.sendMessage(text = "Mensagem de voz", messageType = "AUDIO", audioDurationSec = secs) },
            onSendSticker = { sticker -> viewModel.sendMessage(text = sticker, messageType = "STICKER") }
        )
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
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
            }

            if (chats.isEmpty()) {
                item(key = "empty_chats") {
                    EmptyStateCard(
                        icon = Icons.Rounded.Forum,
                        title = "Suas mensagens diretas",
                        subtitle = "Converse em tempo real com amigos, envie fotos, áudios e figurinhas exclusivas Zuppy.",
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(onClick = { showNewChatDialog = true }, shape = RoundedCornerShape(16.dp)) {
                            Text("Iniciar conversa")
                        }
                    }
                }
            } else {
                items(chats, key = { it.id }) { thread ->
                    val otherUid = thread.otherUserId(viewModel.currentUserId)
                    val otherUser = users.firstOrNull { it.uid == otherUid }
                    val unread = viewModel.currentUserId in thread.unreadBy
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
                                online = otherUser?.online == true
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
                                    otherUser?.activeBadgeType()?.let { badge -> VerifiedBadge(badgeType = badge) }
                                }
                                Text(
                                    text = thread.lastMessageText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (unread) ZuppyMint else MaterialTheme.colorScheme.onSurfaceVariant,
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
                                    online = user.online
                                )
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(user.displayName, style = MaterialTheme.typography.titleMedium)
                                        user.activeBadgeType()?.let { badge -> VerifiedBadge(badgeType = badge) }
                                    }
                                    Text("@${user.handle}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
}

@Composable
private fun ChatConversationView(
    thread: ChatThread,
    myUid: String,
    otherOnline: Boolean,
    otherBadge: com.example.data.VerificationBadgeType? = null,
    messages: List<ChatMessage>,
    onBack: () -> Unit,
    onSendText: (String) -> Unit,
    onSendPhoto: (String) -> Unit,
    onSendAudio: (Long) -> Unit,
    onSendSticker: (String) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    var showStickerTray by remember { mutableStateOf(false) }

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
                Column(modifier = Modifier.padding(start = 6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(thread.otherName(myUid), style = MaterialTheme.typography.titleMedium)
                        if (otherBadge != null) VerifiedBadge(badgeType = otherBadge)
                    }
                    Text(
                        text = if (otherOnline) "Online agora" else "@${thread.otherHandle(myUid)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (otherOnline) ZuppyMint else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Messages list
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val isMine = msg.senderId == myUid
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
                        color = if (isMine) ZuppyViolet else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.widthIn(max = 270.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            when (msg.messageType) {
                                "PHOTO" -> {
                                    ZuppyMediaImage(
                                        mediaKey = msg.mediaKey,
                                        contentDescription = "Foto enviada",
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
                                        Icon(Icons.Rounded.GraphicEq, null, tint = ZuppyMint)
                                        Text(
                                            text = "Áudio · ${msg.audioDurationSec}s",
                                            color = Color.White,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                                "STICKER" -> {
                                    Text(
                                        text = msg.text,
                                        fontSize = 36.sp
                                    )
                                }
                                else -> {
                                    Text(
                                        text = msg.text,
                                        color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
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
                                    color = if (isMine) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (isMine) {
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

        // Sticker / Emoji tray
        AnimatedVisibility(visible = showStickerTray) {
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

        // Composer Row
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
                    IconButton(onClick = { onSendAudio(7L) }) {
                        Icon(Icons.Rounded.Mic, contentDescription = "Enviar áudio rápido", tint = ZuppyViolet)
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
