package com.example.ui.screens.menu

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SupervisorAccount
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.SupportTicket
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserSettings
import com.example.ui.ZuppyViewModel
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.ZuppyAvatar
import com.example.ui.components.ZuppyMediaImage
import com.example.ui.components.ZuppyWordmark
import com.example.ui.screens.NewSupportTicketDialog
import com.example.ui.screens.SupportChatScreen
import com.example.ui.screens.SupportTicketListCard
import com.example.ui.theme.ZuppyAmber
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyMint
import com.example.ui.theme.ZuppyViolet

@Composable
fun FavoritesScreen(
    viewModel: ZuppyViewModel,
    settings: UserSettings,
    onBack: () -> Unit
) {
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val postsState by viewModel.feedPostsState.collectAsStateWithLifecycle()
    val users = (usersState as? UiState.Success)?.data.orEmpty()
    val verifiedBadgeMap = remember(users) { com.example.data.buildVerifiedBadgeMap(users) }
    val otherUsers = users.filter { it.uid != viewModel.currentUserId }
    val favPosts = (postsState as? UiState.Success)?.data.orEmpty()
        .filter { it.authorId in settings.favoriteUserIds }

    var tab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        MenuTopBar(title = "Favoritos", onBack = onBack)
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Feed exclusivo") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Pessoas (${settings.favoriteUserIds.size})") })
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (tab == 0) {
                if (favPosts.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Star,
                            title = "Feed exclusivo vazio",
                            subtitle = "Adicione criadores na aba Pessoas para acompanhar suas publicações em um feed dedicado.",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    items(favPosts, key = { it.id }) { post ->
                        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ZuppyAvatar(post.authorAvatarKey, post.authorName, size = 34.dp)
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(post.authorName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            verifiedBadgeMap[post.authorId]?.let { badge -> VerifiedBadge(badgeType = badge) }
                                        }
                                        Text("@${post.authorHandle}", style = MaterialTheme.typography.labelSmall, color = ZuppyMint)
                                    }
                                }
                                ZuppyMediaImage(
                                    mediaKey = post.mediaKeys.firstOrNull().orEmpty(),
                                    contentDescription = post.caption,
                                    modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(RoundedCornerShape(12.dp))
                                )
                                if (post.caption.isNotBlank()) Text(post.caption, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            } else {
                if (otherUsers.isEmpty()) {
                    item { Text("Outros criadores aparecerão aqui assim que entrarem no Zuppy.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                } else {
                    items(otherUsers, key = { it.uid }) { user ->
                        val isFav = user.uid in settings.favoriteUserIds
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    ZuppyAvatar(user.avatarKey, user.displayName, size = 40.dp)
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(user.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            user.activeBadgeType()?.let { badge -> VerifiedBadge(badgeType = badge) }
                                        }
                                        Text("@${user.handle}", style = MaterialTheme.typography.labelSmall, color = ZuppyMint)
                                    }
                                }
                                FilterChip(
                                    selected = isFav,
                                    onClick = { viewModel.toggleFavoriteUser(user.uid) },
                                    label = { Text(if (isFav) "Favorito" else "Adicionar") },
                                    leadingIcon = { Icon(Icons.Rounded.Star, null, modifier = Modifier.size(16.dp)) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileQrCodeScreen(
    viewModel: ZuppyViewModel,
    profile: UserProfile,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val profileLink = "https://zuppy.app/@${profile.handle}"

    MenuTopBar(title = "QR Code do perfil", onBack = onBack)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color.White,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ZuppyQrMatrix(
                        seed = profileLink,
                        modifier = Modifier
                            .size(210.dp)
                            .background(Color.White, RoundedCornerShape(16.dp))
                    )
                    Text(
                        text = "@${profile.handle.uppercase()}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = ZuppyCoral
                    )
                    Text(
                        text = profile.displayName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF281F4C)
                    )
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(profileLink))
                        viewModel.addVisitedLink(profileLink)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copiar link")
                }
                Button(
                    onClick = {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "Siga ${profile.displayName} no Zuppy: $profileLink")
                        }
                        runCatching { context.startActivity(Intent.createChooser(send, "Compartilhar perfil")) }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.Share, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Compartilhar")
                }
            }
        }
    }
}

@Composable
private fun ZuppyQrMatrix(seed: String, modifier: Modifier = Modifier) {
    val grid = 21
    val matrix = remember(seed) {
        val hash = seed.hashCode()
        Array(grid) { r ->
            BooleanArray(grid) { c ->
                val inCorner = (r < 7 && c < 7) || (r < 7 && c >= grid - 7) || (r >= grid - 7 && c < 7)
                if (inCorner) {
                    val lr = if (r >= grid - 7) r - (grid - 7) else r
                    val lc = if (c >= grid - 7) c - (grid - 7) else c
                    lr == 0 || lr == 6 || lc == 0 || lc == 6 || (lr in 2..4 && lc in 2..4)
                } else {
                    val v = (hash xor (r * 31 + c * 97) xor (seed[(r * grid + c) % seed.length].code * 17))
                    (v and 1) == 0
                }
            }
        }
    }
    Canvas(modifier = modifier.padding(8.dp)) {
        val cell = size.width / grid
        for (r in 0 until grid) {
            for (c in 0 until grid) {
                if (matrix[r][c]) {
                    drawRect(
                        color = Color(0xFF151029),
                        topLeft = Offset(c * cell, r * cell),
                        size = Size(cell * 0.96f, cell * 0.96f)
                    )
                }
            }
        }
    }
}

@Composable
fun AccountsCenterScreen(
    viewModel: ZuppyViewModel,
    profile: UserProfile,
    settings: UserSettings,
    onBack: () -> Unit,
    onNavigate: (ZuppyMenuRoute) -> Unit
) {
    MenuTopBar(title = "Central de contas", onBack = onBack)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ZuppyWordmark()
                    Text("Gerencie seu perfil conectado, dados pessoais e segurança centralizada.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 6.dp)) {
                        ZuppyAvatar(profile.avatarKey, profile.displayName, size = 44.dp)
                        Column {
                            Text(profile.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(viewModel.currentUser.email.orEmpty(), style = MaterialTheme.typography.bodySmall, color = ZuppyMint)
                        }
                    }
                }
            }
        }
        item {
            MenuGroupCard {
                MenuNavRow(Icons.Rounded.VerifiedUser, "Dados e e-mail", "Informações isoladas", ZuppyMint) {
                    onNavigate(ZuppyMenuRoute.PERSONAL_INFO)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuNavRow(Icons.Rounded.Lock, "Segurança e logins", if (settings.twoFactorEnabled) "2FA sinalizado" else "Gerenciar proteção", ZuppyViolet) {
                    onNavigate(ZuppyMenuRoute.SECURITY)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuNavRow(Icons.Rounded.Flag, "Editar perfil", "@${profile.handle}", ZuppyCoral) {
                    onNavigate(ZuppyMenuRoute.ACCOUNT_EDIT)
                }
            }
        }
    }
}

@Composable
fun OrdersPaymentsScreen(onBack: () -> Unit) {
    MenuTopBar(title = "Pedidos e pagamentos", onBack = onBack)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            EmptyStateCard(
                icon = Icons.Rounded.CreditCard,
                title = "Nenhum pedido realizado",
                subtitle = "Quando você adquirir recursos, produtos ou apoios a criadores no Zuppy, todos os recibos aparecerão aqui com segurança.",
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun SupervisionScreen(
    viewModel: ZuppyViewModel,
    profile: UserProfile,
    settings: UserSettings,
    onBack: () -> Unit
) {
    MenuTopBar(title = "Supervisão", onBack = onBack)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.SupervisorAccount, null, tint = ZuppyViolet, modifier = Modifier.size(28.dp))
                        Text("Bem-estar e proteção", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text("Configure proteções extras para contas jovens e hábitos saudáveis.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            MenuGroupCard {
                MenuSwitchRow(
                    icon = Icons.Rounded.Lock,
                    title = "Manter conta privada",
                    checked = profile.privateAccount,
                    accent = ZuppyViolet
                ) { priv ->
                    viewModel.updateProfile(profile.displayName, profile.handle, profile.bio, profile.avatarKey, profile.coverKey, priv)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuSwitchRow(
                    icon = Icons.Rounded.PrivacyTip,
                    title = "Limite diário de 60 minutos",
                    checked = settings.dailyTimeLimitMinutes == 60,
                    accent = ZuppyMint
                ) { enabled ->
                    viewModel.updateSettings("Limite de supervisão atualizado.") {
                        it.copy(dailyTimeLimitMinutes = if (enabled) 60 else 0)
                    }
                }
            }
        }
    }
}

@Composable
fun HelpSupportScreen(
    viewModel: ZuppyViewModel,
    onBack: () -> Unit,
    onOpenTerms: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {}
) {
    var reportText by remember { mutableStateOf("") }
    var reportCategory by remember { mutableStateOf("BUG") }
    var expandedTopic by remember { mutableStateOf<String?>(null) }
    var showNewTicketDialog by remember { mutableStateOf(false) }
    var activeSupportTicketId by remember { mutableStateOf<String?>(null) }

    val supportTicketsState by viewModel.userSupportTicketsState.collectAsStateWithLifecycle()
    val activeSupportMessagesState by viewModel.activeSupportMessagesState.collectAsStateWithLifecycle()
    val pendingTicketId by viewModel.pendingSupportTicketId.collectAsStateWithLifecycle()
    val supportTickets = (supportTicketsState as? UiState.Success)?.data.orEmpty()
    val activeTicket = remember(supportTickets, activeSupportTicketId) {
        activeSupportTicketId?.let { id -> supportTickets.firstOrNull { it.id == id } }
    }
    val unreadSupportCount = remember(supportTickets) { supportTickets.count { it.unreadByUser } }

    LaunchedEffect(pendingTicketId, supportTickets.size) {
        val targetId = pendingTicketId ?: return@LaunchedEffect
        val found = supportTickets.firstOrNull { it.id == targetId }
        if (found != null) {
            activeSupportTicketId = found.id
            viewModel.selectSupportTicket(found, asAdmin = false)
            viewModel.consumePendingSupportTicketId()
        }
    }

    LaunchedEffect(activeTicket?.id, activeTicket?.unreadByUser) {
        activeTicket?.let { t ->
            if (t.unreadByUser) viewModel.markSupportTicketReadIfNeeded(t, asAdmin = false)
        }
    }

    if (activeTicket != null) {
        SupportChatScreen(
            ticket = activeTicket,
            messagesState = activeSupportMessagesState,
            isAdminView = false,
            currentUserId = viewModel.currentUserId,
            onBack = {
                activeSupportTicketId = null
                viewModel.selectSupportTicket(null, asAdmin = false)
            },
            onSendMessage = { text ->
                viewModel.sendSupportMessage(activeTicket, text, asAdmin = false)
            },
            onChangeStatus = { status ->
                viewModel.updateSupportTicketStatus(activeTicket, status, asAdmin = false)
            }
        )
        return
    }

    if (showNewTicketDialog) {
        NewSupportTicketDialog(
            onDismiss = { showNewTicketDialog = false },
            onSubmit = { subject, category, message ->
                showNewTicketDialog = false
                viewModel.createSupportTicket(subject, category, message) { created ->
                    activeSupportTicketId = created.id
                }
            }
        )
    }

    val topics = listOf(
        "Central de ajuda" to "No Zuppy você controla privacidade, salvos, favoritos, tema claro/escuro e segurança em tempo real.",
        "Diretrizes da comunidade" to "Respeite outros membros. Assédio, spam, fraude ou conteúdo ilegal resultam em remoção imediata pela moderação.",
        "Termos de uso" to "OPEN_TERMS",
        "Política de privacidade" to "OPEN_PRIVACY"
    )

    MenuTopBar(title = "Ajuda e suporte", onBack = onBack)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Chat com o Suporte Zuppy",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (unreadSupportCount > 0) {
                                    "$unreadSupportCount conversa(s) com nova resposta da equipe"
                                } else {
                                    "Converse diretamente com nossa equipe sobre qualquer problema."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (unreadSupportCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Button(
                        onClick = { showNewTicketDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("help_start_support_chat_button")
                    ) {
                        Icon(Icons.Rounded.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Iniciar atendimento por chat")
                    }
                }
            }
        }
        if (supportTickets.isNotEmpty()) {
            item { MenuSectionLabel("Meus atendimentos (${supportTickets.size})") }
            items(supportTickets, key = { it.id }) { ticket ->
                SupportTicketListCard(
                    ticket = ticket,
                    isAdminView = false,
                    onClick = {
                        activeSupportTicketId = ticket.id
                        viewModel.selectSupportTicket(ticket, asAdmin = false)
                    }
                )
            }
        }
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(if (reportCategory == "BUG") Icons.Rounded.BugReport else Icons.Rounded.Flag, null, tint = ZuppyCoral)
                        Text("Denunciar um problema ou informar erro", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = reportCategory == "BUG", onClick = { reportCategory = "BUG" }, label = { Text("Informar erro") })
                        FilterChip(selected = reportCategory == "PROBLEM", onClick = { reportCategory = "PROBLEM" }, label = { Text("Denunciar problema") })
                    }
                    OutlinedTextField(
                        value = reportText,
                        onValueChange = { if (it.length <= 280) reportText = it },
                        label = { Text("Descreva o ocorrido") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("help_report_input")
                    )
                    Button(
                        onClick = {
                            val prefix = if (reportCategory == "BUG") "[ERRO] " else "[PROBLEMA] "
                            viewModel.submitReport("USER", viewModel.currentUserId, prefix + reportText.trim())
                            reportText = ""
                        },
                        enabled = reportText.trim().length >= 5,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Enviar para equipe Zuppy") }
                }
            }
        }
        item { MenuSectionLabel("Central de ajuda e políticas") }
        item {
            MenuGroupCard {
                topics.forEachIndexed { idx, (title, body) ->
                    val icon = when (idx) {
                        0 -> Icons.AutoMirrored.Rounded.HelpOutline
                        1 -> Icons.Rounded.Gavel
                        2 -> Icons.Rounded.Description
                        else -> Icons.Rounded.PrivacyTip
                    }
                    MenuNavRow(
                        icon = icon,
                        title = title,
                        subtitle = when (body) {
                            "OPEN_TERMS" -> "Abrir documento completo dos Termos de Uso"
                            "OPEN_PRIVACY" -> "Abrir Política de Privacidade (LGPD)"
                            else -> if (expandedTopic == title) "Toque para recolher" else "Toque para ler"
                        },
                        accent = ZuppyViolet
                    ) {
                        when (body) {
                            "OPEN_TERMS" -> onOpenTerms()
                            "OPEN_PRIVACY" -> onOpenPrivacy()
                            else -> expandedTopic = if (expandedTopic == title) null else title
                        }
                    }
                    if (expandedTopic == title && body != "OPEN_TERMS" && body != "OPEN_PRIVACY") {
                        Text(
                            text = body,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 70.dp, end = 16.dp, bottom = 12.dp)
                        )
                    }
                    if (idx < topics.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

@Composable
fun AboutZuppyScreen(
    viewModel: ZuppyViewModel,
    onBack: () -> Unit
) {
    MenuTopBar(title = "Sobre o Zuppy", onBack = onBack)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ZuppyWordmark()
                    Text("Versão 1.0 · Android", style = MaterialTheme.typography.labelLarge, color = ZuppyMint)
                    Text(
                        text = "Zuppy é uma rede social moderna criada para compartilhar momentos, vídeos curtos, conversas privadas e conexões autênticas com segurança e identidade própria.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Conta conectada: ${viewModel.currentUser.email.orEmpty()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
