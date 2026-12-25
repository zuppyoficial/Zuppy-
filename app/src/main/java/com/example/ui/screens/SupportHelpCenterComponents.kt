package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.SupportMessage
import com.example.data.SupportTicket
import com.example.data.UiState
import com.example.data.VerificationBadgeType
import com.example.data.formatChatDateSeparator
import com.example.data.formatMessageClockTime
import com.example.data.formatRelativeTime
import com.example.data.sanitizeSupportMessageForUser
import com.example.data.supportCategoryLabel
import com.example.data.supportProtocolCode
import com.example.data.supportStatusLabel
import com.example.ui.components.BadgeMeaningDialog
import com.example.ui.components.BadgeTypePill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.ZuppyAvatar
import com.example.ui.theme.ZuppyAmber
import com.example.ui.theme.ZuppyBlueGray
import com.example.ui.theme.ZuppyBrandBrush
import com.example.ui.theme.ZuppyCardBorder
import com.example.ui.theme.ZuppyNeonBlue
import com.example.ui.theme.ZuppyPink
import com.example.ui.theme.ZuppyViolet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

private val SupportQuickReplies = listOf(
    "Olá! Já estou analisando o seu caso.",
    "Pode enviar mais detalhes sobre o ocorrido?",
    "Problema resolvido! Qualquer dúvida, conte conosco."
)

private val SupportCategories = listOf(
    "PROBLEMA" to "Problema",
    "CONTA" to "Conta e acesso",
    "ERRO" to "Erro no aplicativo",
    "SEGURANCA" to "Segurança",
    "DENUNCIA" to "Denúncia",
    "PAGAMENTOS" to "Pagamentos",
    "SUGESTAO" to "Sugestão",
    "OUTRO" to "Outro"
)

private const val MAX_SUPPORT_ATTACHMENT_CHARS = 210_000

private suspend fun encodeScreenshotUriToDataUrl(context: Context, uri: Uri): String? =
    withContext(Dispatchers.IO) {
        runCatching {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@runCatching null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            val maxDim = max(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            while (maxDim / sampleSize > 1080) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                ?: return@runCatching null

            val targetMax = 720
            val scale = targetMax.toFloat() / max(decoded.width, decoded.height).coerceAtLeast(1)
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(1),
                    (decoded.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                decoded
            }

            var quality = 78
            var result: String? = null
            while (quality >= 35) {
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                val dataUrl = "data:image/jpeg;base64,$b64"
                if (dataUrl.length <= MAX_SUPPORT_ATTACHMENT_CHARS) {
                    result = dataUrl
                    break
                }
                quality -= 12
            }
            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()
            result
        }.getOrNull()
    }

@Composable
private fun SupportAttachmentImage(
    dataUrl: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    onClick: (() -> Unit)? = null
) {
    val bitmap = remember(dataUrl) {
        runCatching {
            val comma = dataUrl.indexOf(',')
            val raw = if (comma >= 0) dataUrl.substring(comma + 1) else dataUrl
            val bytes = Base64.decode(raw, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }.getOrNull()
    }
    if (bitmap != null) {
        val baseModifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = baseModifier
        )
    }
}

@Composable
private fun SupportAttachmentFullscreenDialog(
    dataUrl: String,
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
                .background(Color.Black.copy(alpha = 0.96f))
                .clickable(onClick = onDismiss)
        ) {
            SupportAttachmentImage(
                dataUrl = dataUrl,
                contentDescription = "Captura de tela em tela cheia",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(16.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.65f))
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Fechar imagem", tint = Color.White)
            }
        }
    }
}

fun supportStatusColor(status: String): Color = when (status) {
    "OPEN" -> ZuppyAmber
    "IN_PROGRESS" -> ZuppyNeonBlue
    "WAITING_USER" -> ZuppyPink
    "RESOLVED" -> ZuppyViolet
    "CLOSED" -> ZuppyBlueGray
    else -> ZuppyBlueGray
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
    val waitingCount = tickets.count { it.status == "WAITING_USER" }
    val unreadCount = tickets.count { it.unreadByAdmin }
    val resolvedCount = tickets.count { it.status == "RESOLVED" }

    val filtered = tickets.filter { ticket ->
        val matchesStatus = when (statusFilter) {
            "OPEN" -> ticket.status == "OPEN"
            "IN_PROGRESS" -> ticket.status == "IN_PROGRESS"
            "WAITING_USER" -> ticket.status == "WAITING_USER"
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
                title = "Abertos",
                value = openCount.toString(),
                subtitle = "$unreadCount não lidos",
                icon = Icons.Rounded.MarkChatUnread,
                accent = AdminStatusWarning,
                modifier = Modifier.weight(1f)
            )
            AdminMetricCard(
                title = "Em análise",
                value = inProgressCount.toString(),
                subtitle = "$waitingCount aguardando · $resolvedCount resolvidos",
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
                "OPEN" to "Abertos ($openCount)",
                "IN_PROGRESS" to "Em análise ($inProgressCount)",
                "WAITING_USER" to "Aguardando ($waitingCount)",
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
    val protocol = remember(ticket.id) { supportProtocolCode(ticket.id) }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("support_ticket_card_${ticket.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isUnread) 1.5.dp else 1.dp,
            color = if (isUnread) ZuppyPink else MaterialTheme.colorScheme.outlineVariant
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
                            .background(ZuppyBrandBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SupportAgent,
                            contentDescription = "Suporte Zuppy",
                            tint = Color.White,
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
                            color = Color.White,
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
                                    .background(ZuppyPink)
                            )
                        }
                    }
                    Text(
                        text = if (isAdminView) {
                            "@${ticket.userHandle} · ${ticket.subject}"
                        } else {
                            if (ticket.assignedAdminName.isNotBlank()) "Protocolo $protocol · ${ticket.assignedAdminName}"
                            else "Protocolo $protocol · Equipe Zuppy"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = ZuppyBlueGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = formatRelativeTime(ticket.updatedAt ?: ticket.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = ZuppyBlueGray
                )
            }

            val previewText = remember(ticket.lastMessageText, isAdminView) {
                val base = ticket.lastMessageText.ifBlank { "Sem mensagens ainda." }
                if (isAdminView) base else sanitizeSupportMessageForUser(base).ifBlank { "Sem mensagens ainda." }
            }
            Text(
                text = buildString {
                    if (ticket.lastSenderRole == "ADMIN") append("Suporte: ")
                    append(previewText)
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (isUnread) Color.White else ZuppyBlueGray,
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
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ZuppyPink.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, ZuppyPink.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "Nova resposta",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = ZuppyPink,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                } else if (isAdminView && ticket.assignedAdminName.isNotBlank()) {
                    Text(
                        text = ticket.assignedAdminName,
                        style = MaterialTheme.typography.labelSmall,
                        color = ZuppyBlueGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private sealed interface SupportChatListItem {
    val key: String

    data class DateHeader(
        override val key: String,
        val label: String
    ) : SupportChatListItem

    data class MessageRow(
        override val key: String,
        val message: SupportMessage,
        val showSenderHeader: Boolean,
        val isMine: Boolean,
        val isSameSenderAsPrevious: Boolean
    ) : SupportChatListItem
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
    userBadge: VerificationBadgeType? = null,
    onSendMessageWithAttachment: ((text: String, attachmentDataUrl: String) -> Unit)? = null,
    onRateTicket: ((rating: Int, feedback: String) -> Unit)? = null
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var draft by remember { mutableStateOf("") }
    var pendingAttachment by remember { mutableStateOf<String?>(null) }
    var attachmentError by remember { mutableStateOf<String?>(null) }
    var encodingAttachment by remember { mutableStateOf(false) }
    var fullscreenAttachment by remember { mutableStateOf<String?>(null) }
    var showBadgeDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    val protocol = remember(ticket.id) { supportProtocolCode(ticket.id) }
    val isClosedForUser = !isAdminView && (ticket.status == "RESOLVED" || ticket.status == "CLOSED")

    val chatItems = remember(messages, isAdminView, currentUserId) {
        val result = mutableListOf<SupportChatListItem>()
        var lastDateLabel: String? = null
        var prevSenderKey: String? = null
        messages.forEachIndexed { idx, msg ->
            val dateLabel = formatChatDateSeparator(msg.createdAt)
            val isNewDay = dateLabel.isNotBlank() && dateLabel != lastDateLabel
            if (isNewDay) {
                result.add(SupportChatListItem.DateHeader(key = "date_${dateLabel}_$idx", label = dateLabel))
                lastDateLabel = dateLabel
                prevSenderKey = null
            }
            val isMine = if (isAdminView) {
                msg.senderRole == "ADMIN"
            } else {
                msg.senderRole == "USER" && (msg.senderId == currentUserId || msg.senderId.isBlank())
            }
            val senderKey = "${msg.senderRole}|${msg.senderName.trim().lowercase()}"
            val sameSenderAsPrev = prevSenderKey == senderKey
            val showHeader = !isMine && !sameSenderAsPrev
            val rowKey = msg.id.ifBlank { "${msg.senderId}_${idx}_${msg.text.hashCode()}" }
            result.add(
                SupportChatListItem.MessageRow(
                    key = rowKey,
                    message = msg,
                    showSenderHeader = showHeader,
                    isMine = isMine,
                    isSameSenderAsPrevious = sameSenderAsPrev
                )
            )
            prevSenderKey = senderKey
        }
        result
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            encodingAttachment = true
            attachmentError = null
            scope.launch {
                val encoded = encodeScreenshotUriToDataUrl(context, uri)
                encodingAttachment = false
                if (encoded != null) {
                    pendingAttachment = encoded
                } else {
                    attachmentError = "Não foi possível preparar esta imagem. Tente outra captura."
                }
            }
        }
    }

    LaunchedEffect(chatItems.size) {
        if (chatItems.isNotEmpty()) {
            listState.animateScrollToItem(chatItems.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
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
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar", tint = Color.White)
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
                            .background(ZuppyBrandBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SupportAgent,
                            contentDescription = "Suporte Zuppy",
                            tint = Color.White,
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
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!isAdminView) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = "Suporte oficial",
                                tint = ZuppyAmber,
                                modifier = Modifier.size(16.dp)
                            )
                        } else if (userBadge != null) {
                            VerifiedBadge(
                                badgeType = userBadge,
                                size = 16.dp,
                                onClick = { showBadgeDialog = true }
                            )
                        }
                    }
                    Text(
                        text = if (isAdminView) "$protocol · @${ticket.userHandle}" else protocol,
                        style = MaterialTheme.typography.labelSmall,
                        color = ZuppyBlueGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isAdminView && onOpenUserProfile != null && ticket.userId.isNotBlank()) {
                    IconButton(
                        onClick = { onOpenUserProfile(ticket.userId) },
                        modifier = Modifier.testTag("support_chat_open_profile_button")
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = "Ver perfil do usuário", tint = ZuppyNeonBlue)
                    }
                }
            }
        }

        // Ticket Status & Controls Strip
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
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
                        "OPEN" to "Aberto",
                        "IN_PROGRESS" to "Em análise",
                        "WAITING_USER" to "Aguardando resposta",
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
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SupportStatusPill(status = ticket.status)
                    SupportCategoryPill(category = ticket.category)
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(
                        onClick = {
                            val next = if (ticket.status == "RESOLVED" || ticket.status == "CLOSED") "OPEN" else "RESOLVED"
                            onChangeStatus(next)
                        },
                        modifier = Modifier.testTag("support_user_toggle_status_button")
                    ) {
                        Text(
                            text = if (ticket.status == "RESOLVED" || ticket.status == "CLOSED") "Reabrir" else "Marcar resolvido",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = ZuppyNeonBlue
                        )
                    }
                }
            }
        }

        // Security reminder (non-intrusive)
        if (!isAdminView) {
            Surface(
                color = ZuppyNeonBlue.copy(alpha = 0.08f),
                border = BorderStroke(0.5.dp, ZuppyNeonBlue.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 4.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = ZuppyNeonBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Por segurança, a equipe Zuppy nunca pedirá sua senha ou código de verificação.",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFD6E2FF)
                    )
                }
            }

            // Clear status hint strip for open tickets
            val statusHint = when (ticket.status) {
                "OPEN" -> "Seu atendimento foi registrado e aguarda início da análise pela equipe."
                "IN_PROGRESS" -> "Seu atendimento está em análise pela equipe Zuppy."
                "WAITING_USER" -> "A equipe respondeu e aguarda sua confirmação ou novos detalhes."
                else -> null
            }
            if (statusHint != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = supportStatusColor(ticket.status),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = statusHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = ZuppyBlueGray
                    )
                }
            }
        }

        // Messages List (anchored to bottom above composer)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (messagesState) {
                is UiState.Loading -> {
                    CircularProgressIndicator(
                        color = ZuppyNeonBlue,
                        modifier = Modifier.align(Alignment.Center)
                    )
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
                            title = "Atendimento aberto ($protocol)",
                            subtitle = if (isAdminView) {
                                "Envie uma mensagem para iniciar o suporte com @${ticket.userHandle}."
                            } else {
                                "Envie detalhes ou uma captura de tela. As respostas da equipe aparecerão aqui."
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
                            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.Bottom)
                        ) {
                            items(chatItems, key = { it.key }) { item ->
                                when (item) {
                                    is SupportChatListItem.DateHeader -> {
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
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color(0xFFB7C4E6),
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                    is SupportChatListItem.MessageRow -> {
                                        Box(
                                            modifier = Modifier.padding(
                                                top = if (item.isSameSenderAsPrevious) 0.dp else 6.dp
                                            )
                                        ) {
                                            SupportMessageBubble(
                                                message = item.message,
                                                isMine = item.isMine,
                                                showSenderHeader = item.showSenderHeader,
                                                sanitizeForUser = !isAdminView,
                                                onOpenAttachment = { url -> fullscreenAttachment = url }
                                            )
                                        }
                                    }
                                }
                            }

                            if (isClosedForUser) {
                                item(key = "resolved_evaluation_card") {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    SupportResolvedCard(
                                        ticket = ticket,
                                        onRate = { stars ->
                                            val feedback = if (stars >= 4) "HELPFUL" else ticket.resolutionFeedback
                                            onRateTicket?.invoke(stars, feedback)
                                        },
                                        onConfirmResolved = {
                                            val rating = if (ticket.userRating > 0) ticket.userRating.toInt() else 5
                                            onRateTicket?.invoke(rating, "HELPFUL")
                                        },
                                        onNeedMoreHelp = {
                                            onChangeStatus("OPEN")
                                        }
                                    )
                                }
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
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .clickable { onSendMessage(reply) }
                            .testTag("support_quick_reply_$idx")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = reply,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        if (isClosedForUser) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = ZuppyBlueGray,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (ticket.status == "CLOSED") {
                                "Este atendimento está encerrado. Reabra para enviar uma nova mensagem."
                            } else {
                                "Este atendimento está resolvido. Reabra para enviar uma nova mensagem."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = ZuppyBlueGray,
                            textAlign = TextAlign.Center
                        )
                    }
                    Button(
                        onClick = { onChangeStatus("OPEN") },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ZuppyBrandBrush)
                            .testTag("support_reopen_ticket_button")
                    ) {
                        Text(
                            text = "Reabrir atendimento",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        } else {
            // Pending attachment preview strip
            if (pendingAttachment != null || attachmentError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (pendingAttachment != null) {
                            SupportAttachmentImage(
                                dataUrl = pendingAttachment!!,
                                contentDescription = "Prévia da captura de tela",
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Text(
                                text = "Captura pronta para envio",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { pendingAttachment = null }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remover anexo", tint = ZuppyBlueGray)
                            }
                        } else if (attachmentError != null) {
                            Text(
                                text = attachmentError.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = ZuppyPink,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { attachmentError = null }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Fechar aviso", tint = ZuppyBlueGray)
                            }
                        }
                    }
                }
            }

            // Composer
            val canSend = (draft.trim().isNotEmpty() || pendingAttachment != null) && !encodingAttachment
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Surface(color = MaterialTheme.colorScheme.surface) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (onSendMessageWithAttachment != null) {
                        IconButton(
                            onClick = {
                                imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            enabled = !encodingAttachment,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("support_chat_attach_button")
                        ) {
                            if (encodingAttachment) {
                                CircularProgressIndicator(
                                    color = ZuppyNeonBlue,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = "Anexar captura de tela",
                                    tint = ZuppyNeonBlue
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { if (it.length <= 1000) draft = it },
                        placeholder = {
                            Text(
                                if (isAdminView) "Responder ao usuário..." else "Escreva sua mensagem...",
                                color = ZuppyBlueGray
                            )
                        },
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
                            .testTag("support_chat_message_input")
                    )
                    IconButton(
                        onClick = {
                            val text = draft.trim()
                            val attachment = pendingAttachment.orEmpty()
                            if (text.isNotEmpty() || attachment.isNotEmpty()) {
                                if (onSendMessageWithAttachment != null) {
                                    onSendMessageWithAttachment(text, attachment)
                                } else if (text.isNotEmpty()) {
                                    onSendMessage(text)
                                }
                                draft = ""
                                pendingAttachment = null
                            }
                        },
                        enabled = canSend,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .then(
                                if (canSend) Modifier.background(ZuppyBrandBrush)
                                else Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                            )
                            .testTag("support_chat_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Enviar mensagem",
                            tint = if (canSend) Color.White else ZuppyBlueGray
                        )
                    }
                }
            }
        }
    }

    fullscreenAttachment?.let { url ->
        SupportAttachmentFullscreenDialog(
            dataUrl = url,
            onDismiss = { fullscreenAttachment = null }
        )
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
private fun SupportResolvedCard(
    ticket: SupportTicket,
    onRate: (Int) -> Unit,
    onConfirmResolved: () -> Unit,
    onNeedMoreHelp: () -> Unit
) {
    val currentRating = ticket.userRating.toInt()
    val hasFeedback = currentRating > 0 || ticket.resolutionFeedback == "HELPFUL"

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("support_resolved_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ZuppyViolet.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(ZuppyViolet.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = ZuppyViolet,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = if (ticket.status == "CLOSED") "Atendimento encerrado" else "Atendimento resolvido",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Obrigado por entrar em contato com o Suporte Zuppy! Como foi sua experiência?",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFC8D3F0),
                textAlign = TextAlign.Center
            )

            // 1-5 Star rating row
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                (1..5).forEach { star ->
                    val filled = star <= currentRating
                    IconButton(
                        onClick = { onRate(star) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("support_rating_star_$star")
                    ) {
                        Icon(
                            imageVector = if (filled) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = "Avaliar com $star ${if (star == 1) "estrela" else "estrelas"}",
                            tint = if (filled) ZuppyAmber else ZuppyBlueGray,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            if (hasFeedback) {
                Text(
                    text = if (currentRating > 0) {
                        "Obrigado pela sua avaliação ($currentRating/5)!"
                    } else {
                        "Que bom que conseguimos ajudar!"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = ZuppyNeonBlue,
                    textAlign = TextAlign.Center
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onConfirmResolved,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (ticket.resolutionFeedback == "HELPFUL") ZuppyNeonBlue else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("support_feedback_helpful_button"),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ThumbUp,
                        contentDescription = null,
                        tint = if (ticket.resolutionFeedback == "HELPFUL") ZuppyNeonBlue else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Resolveu meu problema",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (ticket.resolutionFeedback == "HELPFUL") ZuppyNeonBlue else Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onNeedMoreHelp,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ZuppyPink.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("support_feedback_need_help_button"),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Text(
                        text = "Ainda preciso de ajuda",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = ZuppyPink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SupportMessageBubble(
    message: SupportMessage,
    isMine: Boolean,
    showSenderHeader: Boolean,
    sanitizeForUser: Boolean,
    onOpenAttachment: (String) -> Unit
) {
    val isSupportSender = message.senderRole == "ADMIN"
    val displayText = remember(message.text, sanitizeForUser) {
        if (sanitizeForUser) sanitizeSupportMessageForUser(message.text) else message.text
    }
    val bubbleShape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (isMine) 18.dp else 4.dp,
        bottomEnd = if (isMine) 4.dp else 18.dp
    )
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(bubbleShape)
                .then(
                    if (isMine) Modifier.background(ZuppyBrandBrush)
                    else Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                )
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (showSenderHeader) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (isSupportSender) {
                                val name = message.senderName.trim()
                                if (name.isNotBlank()) "Suporte Zuppy · $name" else "Suporte Zuppy"
                            } else {
                                message.senderName.ifBlank { "Usuário" }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isMine) Color.White.copy(alpha = 0.9f) else ZuppyNeonBlue
                        )
                        if (isSupportSender) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = "Equipe Zuppy",
                                tint = if (isMine) Color.White else ZuppyAmber,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
                if (message.attachmentDataUrl.isNotBlank()) {
                    SupportAttachmentImage(
                        dataUrl = message.attachmentDataUrl,
                        contentDescription = "Captura de tela enviada — toque para ampliar",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        onClick = { onOpenAttachment(message.attachmentDataUrl) }
                    )
                }
                if (displayText.isNotBlank()) {
                    Text(
                        text = displayText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                }
                Text(
                    text = formatMessageClockTime(message.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isMine) Color.White.copy(alpha = 0.78f) else ZuppyBlueGray,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewSupportTicketDialog(
    onDismiss: () -> Unit,
    onSubmit: (subject: String, category: String, message: String) -> Unit,
    onSubmitWithAttachment: ((subject: String, category: String, message: String, attachmentDataUrl: String) -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var subject by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("PROBLEMA") }
    var message by remember { mutableStateOf("") }
    var attachmentDataUrl by remember { mutableStateOf<String?>(null) }
    var attachmentError by remember { mutableStateOf<String?>(null) }
    var encodingAttachment by remember { mutableStateOf(false) }

    val subjectValid = subject.trim().length >= 3
    val messageValid = message.trim().length >= 5
    val canSubmit = subjectValid && messageValid && !encodingAttachment

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            encodingAttachment = true
            attachmentError = null
            scope.launch {
                val encoded = encodeScreenshotUriToDataUrl(context, uri)
                encodingAttachment = false
                if (encoded != null) {
                    attachmentDataUrl = encoded
                } else {
                    attachmentError = "Não foi possível anexar esta imagem. Tente uma captura menor."
                }
            }
        }
    }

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
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 520.dp)
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(ZuppyBrandBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SupportAgent,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Falar com o Suporte",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Atendimento oficial dentro do aplicativo",
                            style = MaterialTheme.typography.labelSmall,
                            color = ZuppyBlueGray
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = ZuppyBlueGray)
                    }
                }

                Text(
                    text = "Descreva o que aconteceu para abrir uma conversa com nossa equipe. Você poderá acompanhar as respostas diretamente no chat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFC8D3F0)
                )

                // Security reminder
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ZuppyNeonBlue.copy(alpha = 0.08f),
                    border = BorderStroke(0.5.dp, ZuppyNeonBlue.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = ZuppyNeonBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "A equipe Zuppy nunca pedirá sua senha ou código de verificação.",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFD6E2FF)
                        )
                    }
                }

                // Categories (FlowRow so nothing is clipped!)
                Text(
                    text = "Categoria",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SupportCategories.forEach { (key, label) ->
                        val selected = category == key
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .then(
                                    if (selected) Modifier.background(ZuppyBrandBrush)
                                    else Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                                )
                                .clickable { category = key }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("support_category_chip_${key.lowercase()}")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Color.White else Color(0xFFC8D3F0)
                            )
                        }
                    }
                }

                // Subject input
                OutlinedTextField(
                    value = subject,
                    onValueChange = { if (it.length <= 100) subject = it },
                    label = { Text("Assunto") },
                    placeholder = { Text("Ex.: Dificuldade para acessar meu perfil", color = ZuppyBlueGray.copy(alpha = 0.7f)) },
                    singleLine = true,
                    supportingText = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (subject.isNotEmpty() && !subjectValid) "Mínimo de 3 caracteres" else "",
                                color = ZuppyPink
                            )
                            Text(
                                text = "${subject.length}/100",
                                color = ZuppyBlueGray
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ZuppyNeonBlue,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedLabelColor = ZuppyNeonBlue,
                        unfocusedLabelColor = ZuppyBlueGray
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("support_new_subject_input")
                )

                // Message input
                OutlinedTextField(
                    value = message,
                    onValueChange = { if (it.length <= 1000) message = it },
                    label = { Text("Mensagem") },
                    placeholder = { Text("Conte com detalhes o que aconteceu...", color = ZuppyBlueGray.copy(alpha = 0.7f)) },
                    minLines = 3,
                    maxLines = 6,
                    supportingText = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (message.isNotEmpty() && !messageValid) "Mínimo de 5 caracteres" else "",
                                color = ZuppyPink
                            )
                            Text(
                                text = "${message.length}/1000",
                                color = ZuppyBlueGray
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ZuppyNeonBlue,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedLabelColor = ZuppyNeonBlue,
                        unfocusedLabelColor = ZuppyBlueGray
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("support_new_message_input")
                )

                // Screenshot attachment (zero-permission Photo Picker)
                if (attachmentDataUrl != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SupportAttachmentImage(
                                dataUrl = attachmentDataUrl!!,
                                contentDescription = "Captura de tela anexada",
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Captura de tela anexada",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                                Text(
                                    text = "Será enviada junto com sua primeira mensagem.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ZuppyBlueGray
                                )
                            }
                            IconButton(
                                onClick = { attachmentDataUrl = null },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remover captura", tint = ZuppyBlueGray)
                            }
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        enabled = !encodingAttachment,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("support_new_attach_button")
                    ) {
                        if (encodingAttachment) {
                            CircularProgressIndicator(
                                color = ZuppyNeonBlue,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Preparando imagem...", color = MaterialTheme.colorScheme.onSurface)
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = null,
                                tint = ZuppyNeonBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Anexar captura de tela", color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }

                if (attachmentError != null) {
                    Text(
                        text = attachmentError.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = ZuppyPink
                    )
                }

                if (!canSubmit && !encodingAttachment) {
                    Text(
                        text = "Preencha um assunto (mín. 3 caracteres) e uma mensagem (mín. 5 caracteres) para iniciar.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ZuppyBlueGray
                    )
                }

                // Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Cancelar", color = ZuppyBlueGray, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = {
                            val cleanSubject = subject.trim()
                            val cleanMsg = message.trim()
                            val attachment = attachmentDataUrl.orEmpty()
                            if (onSubmitWithAttachment != null) {
                                onSubmitWithAttachment(cleanSubject, category, cleanMsg, attachment)
                            } else {
                                onSubmit(cleanSubject, category, cleanMsg)
                            }
                        },
                        enabled = canSubmit,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            disabledContainerColor = Color(0xFF1F274D),
                            contentColor = Color.White,
                            disabledContentColor = ZuppyBlueGray
                        ),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .then(
                                if (canSubmit) Modifier.background(ZuppyBrandBrush)
                                else Modifier
                            )
                            .testTag("support_new_submit_button")
                    ) {
                        Text("Iniciar chat", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
