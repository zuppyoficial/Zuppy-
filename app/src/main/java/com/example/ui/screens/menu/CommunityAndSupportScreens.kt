package com.example.ui.screens.menu

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SupervisorAccount
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.example.data.formatRelativeTime
import com.example.data.supportProtocolCode
import com.example.ui.ZuppyViewModel
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.ZuppyAvatar
import com.example.ui.components.ZuppyMediaImage
import com.example.ui.components.ZuppyWordmark
import com.example.ui.screens.NewSupportTicketDialog
import com.example.ui.screens.SupportChatScreen
import com.example.ui.screens.SupportStatusPill
import com.example.ui.screens.SupportTicketListCard
import com.example.ui.theme.ZuppyAmber
import com.example.ui.theme.ZuppyBlueGray
import com.example.ui.theme.ZuppyBrandBrush
import com.example.ui.theme.ZuppyCardBorder
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyMint
import com.example.ui.theme.ZuppyNeonBlue
import com.example.ui.theme.ZuppyPink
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
    onOpenPrivacy: () -> Unit = {},
    onOpenGuidelines: () -> Unit = {},
    onOpenSecurity: () -> Unit = {},
    openNewTicketOnStart: Boolean = false,
    onConsumeOpenNewTicket: () -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    var expandedTopic by remember { mutableStateOf<String?>(null) }
    var showNewTicketDialog by remember { mutableStateOf(false) }
    var activeSupportTicketId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(openNewTicketOnStart) {
        if (openNewTicketOnStart) {
            showNewTicketDialog = true
            onConsumeOpenNewTicket()
        }
    }

    val supportTicketsState by viewModel.userSupportTicketsState.collectAsStateWithLifecycle()
    val activeSupportMessagesState by viewModel.activeSupportMessagesState.collectAsStateWithLifecycle()
    val pendingTicketId by viewModel.pendingSupportTicketId.collectAsStateWithLifecycle()
    val supportTickets = (supportTicketsState as? UiState.Success)?.data.orEmpty()
    val activeTicket = remember(supportTickets, activeSupportTicketId) {
        activeSupportTicketId?.let { id -> supportTickets.firstOrNull { it.id == id } }
    }
    val unreadSupportCount = remember(supportTickets) { supportTickets.count { it.unreadByUser } }
    val openTicket = remember(supportTickets) {
        supportTickets.firstOrNull {
            it.status == "OPEN" || it.status == "IN_PROGRESS" || it.status == "WAITING_USER"
        }
    }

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
            onSendMessageWithAttachment = { text, attachmentDataUrl ->
                viewModel.sendSupportMessage(activeTicket, text, asAdmin = false, attachmentDataUrl = attachmentDataUrl)
            },
            onChangeStatus = { status ->
                viewModel.updateSupportTicketStatus(activeTicket, status, asAdmin = false)
            },
            onRateTicket = { rating, feedback ->
                viewModel.rateSupportTicket(activeTicket, rating, feedback)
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
            },
            onSubmitWithAttachment = { subject, category, message, attachmentDataUrl ->
                showNewTicketDialog = false
                viewModel.createSupportTicket(subject, category, message, attachmentDataUrl) { created ->
                    activeSupportTicketId = created.id
                }
            }
        )
    }

    val faqs = remember {
        listOf(
            "Como recuperar ou proteger minha conta?" to
                "Acesse Menu > Segurança para revisar sua conta e sessões. Nunca compartilhe sua senha ou código de verificação com ninguém.",
            "Como denunciar uma publicação, mensagem ou perfil?" to
                "Toque no menu de opções da publicação, perfil ou conversa e escolha Relatar/Denunciar. Você também pode abrir um atendimento no chat abaixo.",
            "Como funcionam os selos de verificação?" to
                "O selo azul identifica contas verificadas da comunidade e criadores. O selo dourado é exclusivo da conta oficial da Zuppy e da equipe.",
            "Como gerenciar minha privacidade e bloqueios?" to
                "Em Menu > Privacidade você controla visibilidade de status online, conta privada e usuários bloqueados em tempo real.",
            "Como enviar uma captura de tela para o suporte?" to
                "Toque em \"Iniciar atendimento por chat\", escolha a categoria e use o botão \"Anexar captura de tela\" para enviar a imagem com segurança."
        )
    }
    val filteredFaqs = remember(searchQuery, faqs) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) faqs
        else faqs.filter { (question, answer) ->
            question.lowercase().contains(q) || answer.lowercase().contains(q)
        }
    }

    val unreadSummaryText = when (unreadSupportCount) {
        0 -> "Nenhuma resposta nova no momento"
        1 -> "1 conversa com nova resposta da equipe"
        else -> "$unreadSupportCount conversas com novas respostas da equipe"
    }

    MenuTopBar(title = "Ajuda e suporte", onBack = onBack)
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Search Help
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Buscar ajuda", color = ZuppyBlueGray) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ZuppyNeonBlue) },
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
                    focusedBorderColor = ZuppyNeonBlue,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("help_search_input")
            )
        }

        // 2. FAQs & Most Accessed Help Articles
        item { MenuSectionLabel("Perguntas frequentes") }
        if (filteredFaqs.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Nenhum artigo encontrado para \"$searchQuery\". Inicie uma conversa com o suporte abaixo se precisar de ajuda.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ZuppyBlueGray,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        filteredFaqs.forEachIndexed { idx, (question, answer) ->
                            val isExpanded = expandedTopic == question
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        expandedTopic = if (isExpanded) null else question
                                    }
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(ZuppyViolet.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                            contentDescription = null,
                                            tint = ZuppyNeonBlue,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = question,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = if (isExpanded) "Recolher" else "Expandir",
                                        tint = ZuppyBlueGray
                                    )
                                }
                                if (isExpanded) {
                                    Text(
                                        text = answer,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFC8D3F0),
                                        modifier = Modifier.padding(start = 46.dp, top = 8.dp, end = 4.dp)
                                    )
                                }
                            }
                            if (idx < filteredFaqs.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }
        }

        // 3. Unified Support Chat Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (unreadSupportCount > 0) 1.5.dp else 1.dp,
                    color = if (unreadSupportCount > 0) ZuppyPink else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(ZuppyBrandBrush),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SupportAgent,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Chat com o Suporte Zuppy",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = unreadSummaryText,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (unreadSupportCount > 0) ZuppyPink else ZuppyBlueGray
                            )
                        }
                        if (unreadSupportCount > 0) {
                            Surface(
                                shape = CircleShape,
                                color = ZuppyPink
                            ) {
                                Text(
                                    text = unreadSupportCount.coerceAtMost(99).toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    // Active open conversation quick resume card
                    if (openTicket != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (openTicket.unreadByUser) ZuppyPink.copy(alpha = 0.7f) else ZuppyNeonBlue.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    activeSupportTicketId = openTicket.id
                                    viewModel.selectSupportTicket(openTicket, asAdmin = false)
                                }
                                .testTag("help_continue_open_ticket_card")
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
                                    SupportStatusPill(status = openTicket.status)
                                    Text(
                                        text = "${supportProtocolCode(openTicket.id)} · ${formatRelativeTime(openTicket.updatedAt ?: openTicket.createdAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ZuppyBlueGray
                                    )
                                }
                                Text(
                                    text = openTicket.subject,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = buildString {
                                        if (openTicket.lastSenderRole == "ADMIN") append("Suporte: ")
                                        append(openTicket.lastMessageText.ifBlank { "Toque para continuar o atendimento." })
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFC8D3F0),
                                    maxLines = 2
                                )
                                Text(
                                    text = "Toque para continuar esta conversa",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ZuppyNeonBlue
                                )
                            }
                        }
                    }

                    // 4. Primary CTA
                    Button(
                        onClick = { showNewTicketDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ZuppyBrandBrush)
                            .testTag("help_start_support_chat_button")
                    ) {
                        Icon(Icons.Rounded.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Iniciar atendimento por chat", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Previous / all support tickets list
        if (supportTickets.isNotEmpty()) {
            val sectionTitle = if (supportTickets.size == 1) {
                "Meu atendimento (1)"
            } else {
                "Meus atendimentos (${supportTickets.size})"
            }
            item { MenuSectionLabel(sectionTitle) }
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

        // 5. Shortcuts to Terms, Privacy, Community Guidelines, Security
        item { MenuSectionLabel("Documentos e segurança") }
        item {
            MenuGroupCard {
                MenuNavRow(
                    icon = Icons.Rounded.Description,
                    title = "Termos de Uso",
                    subtitle = "Regras de uso e direitos na plataforma",
                    accent = ZuppyNeonBlue,
                    onClick = onOpenTerms
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuNavRow(
                    icon = Icons.Rounded.PrivacyTip,
                    title = "Política de Privacidade",
                    subtitle = "Como seus dados são protegidos (LGPD)",
                    accent = ZuppyViolet,
                    onClick = onOpenPrivacy
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuNavRow(
                    icon = Icons.Rounded.Gavel,
                    title = "Diretrizes da Comunidade",
                    subtitle = "Convivência segura e moderação",
                    accent = ZuppyPink,
                    onClick = onOpenGuidelines
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuNavRow(
                    icon = Icons.Rounded.Security,
                    title = "Segurança",
                    subtitle = "Proteja sua conta e sua privacidade",
                    accent = ZuppyNeonBlue,
                    onClick = onOpenSecurity
                )
            }
        }

        // Safety reminder footer
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ZuppyNeonBlue.copy(alpha = 0.08f),
                border = BorderStroke(0.5.dp, ZuppyNeonBlue.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = ZuppyNeonBlue, modifier = Modifier.size(18.dp))
                    Text(
                        text = "A equipe Zuppy nunca pedirá sua senha, código de verificação ou dados bancários completos.",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFD6E2FF)
                    )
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
                        text = "A Zuppy é uma rede social moderna criada para compartilhar momentos, vídeos curtos, conversas privadas e conexões autênticas com segurança e identidade própria.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
