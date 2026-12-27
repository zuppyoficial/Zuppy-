package com.example.ui.screens.menu

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SupervisorAccount
import androidx.compose.material.icons.rounded.SwitchAccount
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.signOutUser
import com.example.data.DataRequestType
import com.example.data.DefaultLegalDocuments
import com.example.data.LegalDocId
import com.example.data.UiState
import com.example.data.VerificationBadgeType
import com.example.data.isCurrentlyOnline
import com.example.ui.ZuppyViewModel
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.ZuppyAvatar
import com.example.ui.components.rememberPresenceNowMs
import com.example.ui.screens.AboutZuppyOfficialScreen
import com.example.ui.screens.LegalDocumentScreen
import com.example.ui.screens.LgpdDataRequestScreen
import com.example.ui.theme.ZuppyAmber
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyMint
import com.example.ui.theme.ZuppyViolet

@Composable
fun ZuppyMenuScreen(
    viewModel: ZuppyViewModel,
    savedAccountsCount: Int = 0,
    onClose: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenVerification: () -> Unit,
    onOpenMonetization: () -> Unit = {},
    onOpenPremiumStore: () -> Unit = {},
    onOpenZupiAssistant: (Int) -> Unit = {},
    onSwitchAccount: () -> Unit = {},
    onOpenUserProfile: (String) -> Unit = {}
) {
    val backStack = remember { mutableStateListOf(ZuppyMenuRoute.HOME) }
    val currentRoute = backStack.lastOrNull() ?: ZuppyMenuRoute.HOME

    fun navigateTo(route: ZuppyMenuRoute) {
        if (backStack.lastOrNull() != route) {
            backStack.add(route)
        }
    }

    fun popRoute() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        } else {
            onClose()
        }
    }

    BackHandler { popRoute() }

    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val settingsState by viewModel.userSettingsState.collectAsStateWithLifecycle()
    val privateInfoState by viewModel.privateInfoState.collectAsStateWithLifecycle()
    val collectionsState by viewModel.savedCollectionsState.collectAsStateWithLifecycle()
    val legalDocuments by viewModel.legalDocumentsState.collectAsStateWithLifecycle()
    val acceptancesState by viewModel.userAcceptancesState.collectAsStateWithLifecycle()
    val userDataRequests by viewModel.userDataRequestsState.collectAsStateWithLifecycle()
    val supportTicketsState by viewModel.userSupportTicketsState.collectAsStateWithLifecycle()
    val pendingSupportTicketId by viewModel.pendingSupportTicketId.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val pendingAdminInvite by viewModel.pendingAdminInvite.collectAsStateWithLifecycle()
    val myMonetizationAccount by viewModel.myMonetizationAccountState.collectAsStateWithLifecycle()
    val myPremium by viewModel.myPremiumState.collectAsStateWithLifecycle()
    val canSeeAdmin = isAdmin || pendingAdminInvite != null
    val unreadSupportCount = (supportTicketsState as? UiState.Success)?.data.orEmpty().count { it.unreadByUser }

    LaunchedEffect(pendingSupportTicketId) {
        if (!pendingSupportTicketId.isNullOrBlank()) {
            navigateTo(ZuppyMenuRoute.HELP)
        }
    }

    val allUsers = (usersState as? UiState.Success)?.data.orEmpty()
    val profile = allUsers.firstOrNull { it.uid == viewModel.currentUserId } ?: viewModel.currentProfile
    val officialAccount = remember(allUsers) {
        allUsers.firstOrNull { it.handle.equals("zuppy", ignoreCase = true) }
            ?: allUsers.firstOrNull { it.displayName.equals("Zuppy Oficial", ignoreCase = true) }
            ?: allUsers.firstOrNull {
                it.activeBadgeType() == VerificationBadgeType.OFFICIAL &&
                    (it.handle.contains("zuppy", ignoreCase = true) || it.displayName.contains("zuppy", ignoreCase = true))
            }
    }
    val settings = (settingsState as? UiState.Success)?.data ?: viewModel.currentSettings
    val privateInfo = (privateInfoState as? UiState.Success)?.data
    val collections = (collectionsState as? UiState.Success)?.data.orEmpty()
    val myAcceptances = (acceptancesState as? UiState.Success)?.data.orEmpty()
    val termsDoc = legalDocuments[LegalDocId.TERMS_OF_USE.id] ?: DefaultLegalDocuments.termsOfUse
    val privacyDoc = legalDocuments[LegalDocId.PRIVACY_POLICY.id] ?: DefaultLegalDocuments.privacyPolicy
    val guidelinesDoc = legalDocuments[LegalDocId.COMMUNITY_GUIDELINES.id] ?: DefaultLegalDocuments.communityGuidelines
    val cookiesDoc = legalDocuments[LegalDocId.COOKIES_POLICY.id] ?: DefaultLegalDocuments.cookiesPolicy
    val aboutDoc = legalDocuments[LegalDocId.ABOUT_ZUPPY.id] ?: DefaultLegalDocuments.aboutZuppy
    var startSupportChatOnOpen by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        when (currentRoute) {
            ZuppyMenuRoute.HOME -> {
                MenuTopBar(title = "Seu menu", onBack = onClose)
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                val credentialManager = remember(context) { lazy { CredentialManager.create(context) } }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 40.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Header card with profile + Central de contas shortcut (Instagram style)
                    item(key = "accounts_header") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            onClick = { navigateTo(ZuppyMenuRoute.ACCOUNTS_CENTER) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val presenceNowMs = rememberPresenceNowMs()
                                val showOwnOnline = (settingsState as? UiState.Success)?.data?.showOnlineStatus ?: true
                                ZuppyAvatar(
                                    avatarKey = profile.avatarKey,
                                    displayName = profile.displayName,
                                    size = 52.dp,
                                    online = showOwnOnline && profile.isCurrentlyOnline(presenceNowMs)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(profile.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        profile.activeBadgeType()?.let { badge -> VerifiedBadge(badgeType = badge) }
                                    }
                                    Text(
                                        text = "@${profile.handle} · Central de contas Zuppy",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ZuppyMint
                                    )
                                }
                            }
                        }
                    }

                    // Section 1: Sua conta e configurações
                    item { MenuSectionLabel("Sua conta") }
                    item {
                        MenuGroupCard {
                            MenuNavRow(
                                icon = Icons.Rounded.AccountCircle,
                                title = "Central de contas",
                                subtitle = "Perfil, segurança Google e dados pessoais",
                                accent = ZuppyViolet,
                                tag = "menu_accounts_center",
                                onClick = { navigateTo(ZuppyMenuRoute.ACCOUNTS_CENTER) }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            MenuNavRow(
                                icon = Icons.Rounded.Settings,
                                title = "Configurações e privacidade",
                                subtitle = "Conta, privacidade, tema, idioma e segurança",
                                accent = ZuppyCoral,
                                tag = "menu_settings_privacy",
                                onClick = { navigateTo(ZuppyMenuRoute.SETTINGS) }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            MenuNavRow(
                                icon = Icons.Rounded.CreditCard,
                                title = "Pedidos e pagamentos",
                                subtitle = "Compras, recibos e métodos salvos",
                                accent = ZuppyMint,
                                tag = "menu_orders_payments",
                                onClick = { navigateTo(ZuppyMenuRoute.ORDERS_PAYMENTS) }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            val mzSubtitle = when {
                                myMonetizationAccount?.isApproved == true -> "Ganhos, saldo, histórico e saques Pix"
                                myMonetizationAccount?.isRestricted == true -> "Aviso de desmonetização e recurso"
                                myMonetizationAccount?.isPending == true -> "Solicitação em análise pela equipe"
                                else -> "Requisitos e elegibilidade para criadores"
                            }
                            MenuNavRow(
                                icon = Icons.Rounded.MonetizationOn,
                                title = "Monetização",
                                subtitle = mzSubtitle,
                                accent = if (myMonetizationAccount?.isRestricted == true) ZuppyCoral else ZuppyMint,
                                tag = "menu_monetization",
                                onClick = onOpenMonetization
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            MenuNavRow(
                                icon = Icons.Rounded.WorkspacePremium,
                                title = "Zuppy Premium & Loja",
                                subtitle = if (myPremium?.isActive == true) "Premium ativo · moedas, recibos e parental"
                                else "Planos, moedas, temas e recibos",
                                accent = ZuppyViolet,
                                tag = "menu_premium_store",
                                onClick = onOpenPremiumStore
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            MenuNavRow(
                                icon = Icons.Rounded.AutoAwesome,
                                title = "Zupi IA (Assistente & Suporte)",
                                subtitle = "Legendas, ideias, tradução, suporte e privacidade",
                                accent = ZuppyMint,
                                tag = "menu_zupi_ai",
                                onClick = { onOpenZupiAssistant(0) }
                            )
                        }
                    }

                    // Section 2: Como você usa o Zuppy
                    item { MenuSectionLabel("Como você usa o Zuppy") }
                    item {
                        MenuGroupCard {
                            MenuNavRow(
                                icon = Icons.Rounded.History,
                                title = "Sua atividade",
                                subtitle = "Curtidas, comentários, pesquisas e tempo",
                                accent = ZuppyViolet,
                                tag = "menu_activity",
                                onClick = { navigateTo(ZuppyMenuRoute.ACTIVITY) }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            MenuNavRow(
                                icon = Icons.Rounded.Archive,
                                title = "Arquivo",
                                subtitle = "Stories, publicações e vídeos arquivados",
                                accent = ZuppyAmber,
                                badgeText = (settings.archivedPostIds.size + settings.archivedStoryIds.size)
                                    .takeIf { it > 0 }?.toString(),
                                tag = "menu_archive",
                                onClick = { navigateTo(ZuppyMenuRoute.ARCHIVE) }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            MenuNavRow(
                                icon = Icons.Rounded.Bookmark,
                                title = "Itens salvos",
                                subtitle = "Publicações, vídeos e coleções personalizadas",
                                accent = ZuppyCoral,
                                badgeText = ((privateInfo?.savedPostIds?.size ?: 0) + settings.savedReelIds.size)
                                    .takeIf { it > 0 }?.toString(),
                                tag = "menu_saved",
                                onClick = { navigateTo(ZuppyMenuRoute.SAVED) }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            MenuNavRow(
                                icon = Icons.Rounded.Notifications,
                                title = "Notificações",
                                subtitle = "Alertas em tempo real e preferências",
                                accent = ZuppyMint,
                                tag = "menu_notifications",
                                onClick = onOpenNotifications
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            MenuNavRow(
                                icon = Icons.Rounded.Schedule,
                                title = "Tempo de uso",
                                subtitle = if (settings.dailyTimeLimitMinutes > 0) "Limite: ${settings.dailyTimeLimitMinutes} min/dia" else "Gerencie seu tempo diário",
                                accent = ZuppyViolet,
                                tag = "menu_time_spent",
                                onClick = { navigateTo(ZuppyMenuRoute.TIME_SPENT) }
                            )
                        }
                    }

                    // Section 3: Conexões e recursos
                    item { MenuSectionLabel("Conexões e compartilhamento") }
                    item {
                        MenuGroupCard {
                            MenuNavRow(
                                icon = Icons.Rounded.Star,
                                title = "Favoritos",
                                subtitle = "Feed exclusivo de criadores favoritos",
                                accent = ZuppyAmber,
                                badgeText = settings.favoriteUserIds.size.takeIf { it > 0 }?.toString(),
                                tag = "menu_favorites",
                                onClick = { navigateTo(ZuppyMenuRoute.FAVORITES) }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            MenuNavRow(
                                icon = Icons.Rounded.QrCode2,
                                title = "QR Code do perfil",
                                subtitle = "Compartilhe seu perfil @${profile.handle}",
                                accent = ZuppyMint,
                                tag = "menu_qr_code",
                                onClick = { navigateTo(ZuppyMenuRoute.QR_CODE) }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            MenuNavRow(
                                icon = Icons.Rounded.SupervisorAccount,
                                title = "Supervisão",
                                subtitle = "Ferramentas para famílias e contas jovens",
                                accent = ZuppyViolet,
                                tag = "menu_supervision",
                                onClick = { navigateTo(ZuppyMenuRoute.SUPERVISION) }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            // Link to untouched Verification Station
                            MenuNavRow(
                                icon = Icons.Rounded.Verified,
                                title = "Selo de Autenticidade e Verificado",
                                subtitle = "Solicite ou acompanhe seu selo oficial",
                                accent = ZuppyMint,
                                tag = "menu_verification_station",
                                onClick = onOpenVerification
                            )
                            if (canSeeAdmin) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                MenuNavRow(
                                    icon = Icons.Rounded.AdminPanelSettings,
                                    title = "Painel Administrativo",
                                    subtitle = "Moderação, denúncias e estatísticas",
                                    accent = ZuppyAmber,
                                    tag = "menu_admin_panel",
                                    onClick = onOpenAdmin
                                )
                            }
                        }
                    }

                    // Section 4: Ajuda e informações
                    item { MenuSectionLabel("Mais informações e suporte") }
                    item {
                        MenuGroupCard {
                            MenuNavRow(
                                icon = Icons.AutoMirrored.Rounded.HelpOutline,
                                title = "Ajuda",
                                subtitle = if (unreadSupportCount > 0) {
                                    "$unreadSupportCount nova(s) resposta(s) do suporte"
                                } else {
                                    "Central, denúncias, diretrizes e termos"
                                },
                                accent = ZuppyCoral,
                                tag = "menu_help",
                                onClick = { navigateTo(ZuppyMenuRoute.HELP) }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            MenuNavRow(
                                icon = Icons.Rounded.Info,
                                title = "Sobre o Zuppy",
                                subtitle = "Versão, plataforma e missão",
                                accent = ZuppyViolet,
                                tag = "menu_about",
                                onClick = { navigateTo(ZuppyMenuRoute.ABOUT) }
                            )
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(10.dp))
                        MenuGroupCard {
                            MenuNavRow(
                                icon = Icons.Rounded.SwitchAccount,
                                title = "Alterar conta",
                                subtitle = if (savedAccountsCount > 0) {
                                    "$savedAccountsCount outra(s) conta(s) já logada(s) neste dispositivo"
                                } else {
                                    "Adicionar ou trocar para outra conta Google"
                                },
                                accent = ZuppyMint,
                                tag = "menu_switch_account",
                                onClick = onSwitchAccount
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            MenuNavRow(
                                icon = Icons.AutoMirrored.Rounded.Logout,
                                title = "Sair da conta",
                                subtitle = viewModel.currentUser.email.orEmpty(),
                                destructive = true,
                                tag = "menu_sign_out",
                                onClick = {
                                    signOutUser(
                                        credentialManager = credentialManager.value,
                                        scope = scope,
                                        onBeforeSignOut = { viewModel.markOfflineNow() }
                                    )
                                }
                            )
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Zuppy · ${collections.size} coleção(ões) · Identidade Exclusiva",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                        )
                    }
                }
            }

            ZuppyMenuRoute.SETTINGS -> SettingsHubScreen(
                profile = profile,
                settings = settings,
                onBack = ::popRoute,
                onNavigate = ::navigateTo
            )

            ZuppyMenuRoute.ACCOUNT_EDIT -> AccountEditScreen(
                viewModel = viewModel,
                profile = profile,
                settings = settings,
                onBack = ::popRoute,
                onNavigate = ::navigateTo
            )

            ZuppyMenuRoute.PERSONAL_INFO -> PersonalInfoScreen(
                viewModel = viewModel,
                privateInfo = privateInfo,
                onBack = ::popRoute
            )

            ZuppyMenuRoute.PRIVACY -> PrivacyControlsScreen(
                viewModel = viewModel,
                profile = profile,
                settings = settings,
                privateInfo = privateInfo,
                onBack = ::popRoute
            )

            ZuppyMenuRoute.NOTIFICATIONS_PREFS -> NotificationsPrefsScreen(
                viewModel = viewModel,
                settings = settings,
                onBack = ::popRoute
            )

            ZuppyMenuRoute.TIME_SPENT -> TimeSpentScreen(
                viewModel = viewModel,
                settings = settings,
                onBack = ::popRoute
            )

            ZuppyMenuRoute.CONTENT_PREFS -> ContentPrefsScreen(
                viewModel = viewModel,
                settings = settings,
                onBack = ::popRoute
            )

            ZuppyMenuRoute.LANGUAGE -> LanguageScreen(
                viewModel = viewModel,
                settings = settings,
                onBack = ::popRoute
            )

            ZuppyMenuRoute.THEME -> ThemeScreen(
                viewModel = viewModel,
                settings = settings,
                onBack = ::popRoute
            )

            ZuppyMenuRoute.SECURITY -> SecurityScreen(
                viewModel = viewModel,
                settings = settings,
                onBack = ::popRoute
            )

            ZuppyMenuRoute.ACTIVITY -> ActivityScreen(
                viewModel = viewModel,
                settings = settings,
                onBack = ::popRoute,
                onNavigate = ::navigateTo
            )

            ZuppyMenuRoute.ARCHIVE -> ArchiveScreen(
                viewModel = viewModel,
                settings = settings,
                onBack = ::popRoute
            )

            ZuppyMenuRoute.SAVED -> SavedItemsScreen(
                viewModel = viewModel,
                settings = settings,
                privateInfo = privateInfo,
                collections = collections,
                onBack = ::popRoute
            )

            ZuppyMenuRoute.FAVORITES -> FavoritesScreen(
                viewModel = viewModel,
                settings = settings,
                onBack = ::popRoute
            )

            ZuppyMenuRoute.QR_CODE -> ProfileQrCodeScreen(
                viewModel = viewModel,
                profile = profile,
                onBack = ::popRoute
            )

            ZuppyMenuRoute.ACCOUNTS_CENTER -> AccountsCenterScreen(
                viewModel = viewModel,
                profile = profile,
                settings = settings,
                onBack = ::popRoute,
                onNavigate = ::navigateTo
            )

            ZuppyMenuRoute.ORDERS_PAYMENTS -> OrdersPaymentsScreen(onBack = ::popRoute)

            ZuppyMenuRoute.SUPERVISION -> SupervisionScreen(
                viewModel = viewModel,
                profile = profile,
                settings = settings,
                onBack = ::popRoute
            )

            ZuppyMenuRoute.HELP -> HelpSupportScreen(
                viewModel = viewModel,
                onBack = ::popRoute,
                onOpenTerms = { navigateTo(ZuppyMenuRoute.TERMS_OF_USE) },
                onOpenPrivacy = { navigateTo(ZuppyMenuRoute.PRIVACY_POLICY) },
                onOpenGuidelines = { navigateTo(ZuppyMenuRoute.COMMUNITY_GUIDELINES) },
                onOpenSecurity = { navigateTo(ZuppyMenuRoute.SECURITY) },
                openNewTicketOnStart = startSupportChatOnOpen,
                onConsumeOpenNewTicket = { startSupportChatOnOpen = false }
            )

            ZuppyMenuRoute.ABOUT -> AboutZuppyOfficialScreen(
                document = aboutDoc,
                officialAccount = officialAccount,
                onBack = ::popRoute,
                onOpenTerms = { navigateTo(ZuppyMenuRoute.TERMS_OF_USE) },
                onOpenPrivacy = { navigateTo(ZuppyMenuRoute.PRIVACY_POLICY) },
                onOpenGuidelines = { navigateTo(ZuppyMenuRoute.COMMUNITY_GUIDELINES) },
                onOpenCookies = { navigateTo(ZuppyMenuRoute.COOKIES_POLICY) },
                onOpenPrivacySettings = { navigateTo(ZuppyMenuRoute.PRIVACY) },
                onOpenSecurity = { navigateTo(ZuppyMenuRoute.SECURITY) },
                onOpenOfficialProfile = { uid -> onOpenUserProfile(uid) },
                onOpenHelpCenter = {
                    startSupportChatOnOpen = false
                    navigateTo(ZuppyMenuRoute.HELP)
                },
                onContactSupport = {
                    startSupportChatOnOpen = true
                    navigateTo(ZuppyMenuRoute.HELP)
                }
            )

            ZuppyMenuRoute.TERMS_OF_USE -> LegalDocumentScreen(
                document = termsDoc,
                onBack = ::popRoute
            )

            ZuppyMenuRoute.PRIVACY_POLICY -> LegalDocumentScreen(
                document = privacyDoc,
                onBack = ::popRoute
            )

            ZuppyMenuRoute.COMMUNITY_GUIDELINES -> LegalDocumentScreen(
                document = guidelinesDoc,
                onBack = ::popRoute
            )

            ZuppyMenuRoute.COOKIES_POLICY -> LegalDocumentScreen(
                document = cookiesDoc,
                onBack = ::popRoute
            )

            ZuppyMenuRoute.DATA_REQUEST_ACCESS -> LgpdDataRequestScreen(
                requestType = DataRequestType.ACCESS_DATA,
                acceptances = myAcceptances,
                userRequests = userDataRequests,
                privacyDoc = privacyDoc,
                onBack = ::popRoute,
                onSubmitRequest = { type, details, done -> viewModel.submitDataRequest(type, details, done) }
            )

            ZuppyMenuRoute.DATA_REQUEST_CORRECT -> LgpdDataRequestScreen(
                requestType = DataRequestType.CORRECT_DATA,
                acceptances = myAcceptances,
                userRequests = userDataRequests,
                privacyDoc = privacyDoc,
                onBack = ::popRoute,
                onSubmitRequest = { type, details, done -> viewModel.submitDataRequest(type, details, done) }
            )

            ZuppyMenuRoute.DATA_REQUEST_DELETE -> LgpdDataRequestScreen(
                requestType = DataRequestType.DELETE_ACCOUNT,
                acceptances = myAcceptances,
                userRequests = userDataRequests,
                privacyDoc = privacyDoc,
                onBack = ::popRoute,
                onSubmitRequest = { type, details, done -> viewModel.submitDataRequest(type, details, done) }
            )

            ZuppyMenuRoute.PRIVACY_CONTACT -> LgpdDataRequestScreen(
                requestType = DataRequestType.PRIVACY_CONTACT,
                acceptances = myAcceptances,
                userRequests = userDataRequests,
                privacyDoc = privacyDoc,
                onBack = ::popRoute,
                onSubmitRequest = { type, details, done -> viewModel.submitDataRequest(type, details, done) }
            )
        }
    }
}
