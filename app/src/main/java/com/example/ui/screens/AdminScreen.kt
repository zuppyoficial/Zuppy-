package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AdminAnalytics
import com.example.data.AdminAuditLog
import com.example.data.AdminCheckState
import com.example.data.AdminCommentItem
import com.example.data.AdminPeriod
import com.example.data.AdminPermission
import com.example.data.AdminRole
import com.example.data.CreatorMonetizationAccount
import com.example.data.LegalDocument
import com.example.data.ModerationAppeal
import com.example.data.MonetizationAppeal
import com.example.data.PayoutRequest
import com.example.data.Post
import com.example.data.Reel
import com.example.data.SafetyReport
import com.example.data.Story
import com.example.data.SupportTicket
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VerificationEvidence
import com.example.data.VerificationRequest
import com.example.data.ZuppyRepository
import com.example.data.buildVerifiedBadgeMap
import com.example.data.roleDisplayName
import com.example.ui.ZuppyViewModel
import com.example.ui.components.ZuppyMediaImage
import com.example.ui.components.ZuppyPillBadge
import com.example.ui.components.rememberPresenceNowMs
import kotlinx.coroutines.launch

private enum class AdminTabKey(
    val section: String,
    val title: String,
    val icon: ImageVector
) {
    DASHBOARD("Principal", "Dashboard", Icons.Rounded.Dashboard),
    ANALYTICS("Principal", "Relatórios e Estatísticas", Icons.Rounded.Analytics),
    ALERTS("Principal", "Alertas", Icons.Rounded.NotificationsActive),
    REPORTS("Moderação", "Denúncias", Icons.Rounded.Flag),
    SUPPORT("Moderação", "Central de Ajuda", Icons.Rounded.SupportAgent),
    SEALS("Moderação", "Selos e Verificação", Icons.Rounded.Verified),
    MONETIZATION("Moderação", "Monetização", Icons.Rounded.MonetizationOn),
    ECONOMY("Moderação", "Economia & Premium", Icons.Rounded.WorkspacePremium),
    AI("Moderação", "IA & Zupi", Icons.Rounded.AutoAwesome),
    USERS("Moderação", "Usuários", Icons.Rounded.Group),
    APPEALS("Moderação", "Apelações", Icons.Rounded.Gavel),
    POSTS("Moderação", "Publicações", Icons.Rounded.GridView),
    REELS("Moderação", "Reels", Icons.Rounded.PlayCircle),
    STORIES("Moderação", "Stories", Icons.Rounded.AutoAwesome),
    COMMENTS("Moderação", "Comentários", Icons.Rounded.ChatBubble),
    SETTINGS("Plataforma", "Configurações", Icons.Rounded.Settings),
    LEGAL_DOCS("Plataforma", "Documentos e Políticas", Icons.Rounded.Description),
    TEAM("Sistema", "Equipe Administrativa", Icons.Rounded.Groups),
    AUDIT("Sistema", "Auditoria", Icons.Rounded.History)
}

private data class AdminNavItem(
    val key: AdminTabKey,
    val badgeCount: Int = 0
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminScreen(
    viewModel: ZuppyViewModel,
    onBack: () -> Unit,
    onSwitchAccount: () -> Unit = {},
    onOpenUserProfile: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var adminDarkMode by remember { mutableStateOf(true) }

    val adminCheckState by viewModel.adminCheckState.collectAsStateWithLifecycle()
    val currentAdmin by viewModel.currentAdminRole.collectAsStateWithLifecycle()
    val pendingInvite by viewModel.pendingAdminInvite.collectAsStateWithLifecycle()
    val suspendedRole by viewModel.suspendedAdminRole.collectAsStateWithLifecycle()
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val adminUserEmails by viewModel.adminUserEmails.collectAsStateWithLifecycle()
    val platformSettings by viewModel.platformSettingsState.collectAsStateWithLifecycle()
    val publicPostsState by viewModel.feedPostsState.collectAsStateWithLifecycle()
    val postsState by viewModel.adminPostsState.collectAsStateWithLifecycle()
    val reelsState by viewModel.reelsState.collectAsStateWithLifecycle()
    val storiesState by viewModel.storiesState.collectAsStateWithLifecycle()
    val reportsState by viewModel.adminReportsState.collectAsStateWithLifecycle()
    val adminsState by viewModel.adminRolesState.collectAsStateWithLifecycle()
    val invitesState by viewModel.adminInvitesState.collectAsStateWithLifecycle()
    val verificationRequestsState by viewModel.adminVerificationRequestsState.collectAsStateWithLifecycle()
    val auditLogsState by viewModel.adminAuditLogsState.collectAsStateWithLifecycle()
    val commentsState by viewModel.adminCommentsState.collectAsStateWithLifecycle()
    val adminSupportTicketsState by viewModel.adminSupportTicketsState.collectAsStateWithLifecycle()
    val activeSupportMessagesState by viewModel.activeSupportMessagesState.collectAsStateWithLifecycle()
    val legalDocuments by viewModel.legalDocumentsState.collectAsStateWithLifecycle()
    val selectedLegalHistoryDocId by viewModel.selectedLegalHistoryDocId.collectAsStateWithLifecycle()
    val legalVersionsHistory by viewModel.selectedLegalVersionsState.collectAsStateWithLifecycle()
    val adminAcceptances by viewModel.adminAcceptancesState.collectAsStateWithLifecycle()
    val adminDataRequests by viewModel.adminDataRequestsState.collectAsStateWithLifecycle()
    val announcementsState by viewModel.announcementsState.collectAsStateWithLifecycle()
    val adminAppealsState by viewModel.adminModerationAppealsState.collectAsStateWithLifecycle()

    val users = (usersState as? UiState.Success)?.data.orEmpty()
    val presenceNowMs = rememberPresenceNowMs()
    val verifiedBadgeMap = remember(users) { buildVerifiedBadgeMap(users) }
    val publicPosts = (publicPostsState as? UiState.Success)?.data.orEmpty()
    val posts = (postsState as? UiState.Success)?.data.orEmpty()
    val reels = (reelsState as? UiState.Success)?.data.orEmpty()
    val stories = (storiesState as? UiState.Success)?.data.orEmpty()
    val reports = (reportsState as? UiState.Success)?.data.orEmpty()
    val admins = (adminsState as? UiState.Success)?.data.orEmpty()
    val invites = (invitesState as? UiState.Success)?.data.orEmpty()
    val verificationRequests = (verificationRequestsState as? UiState.Success)?.data.orEmpty()
    val auditLogs = (auditLogsState as? UiState.Success)?.data.orEmpty()
    val supportTickets = (adminSupportTicketsState as? UiState.Success)?.data.orEmpty()
    val announcements = (announcementsState as? UiState.Success)?.data.orEmpty()
    val appeals = (adminAppealsState as? UiState.Success)?.data.orEmpty()
    val pendingAppealsCount = remember(appeals) { appeals.count { it.status == "PENDING" } }
    val mzConfig by viewModel.monetizationConfigState.collectAsStateWithLifecycle()
    val mzAccounts by viewModel.adminMonetizationAccountsState.collectAsStateWithLifecycle()
    val mzPayouts by viewModel.adminPayoutRequestsState.collectAsStateWithLifecycle()
    val mzAppeals by viewModel.adminMonetizationAppealsState.collectAsStateWithLifecycle()
    val mzViewEvents by viewModel.adminMonetizationViewEventsState.collectAsStateWithLifecycle()
    val mzEngagementRewards by viewModel.adminEngagementRewardsState.collectAsStateWithLifecycle()
    val pendingMzCount = remember(mzAccounts, mzPayouts, mzAppeals) {
        mzAccounts.count { it.status == "PENDING" } +
            mzPayouts.count { it.status == "PENDING" || it.status == "APPROVED" } +
            mzAppeals.count { it.status == "PENDING" }
    }
    var mzSubTab by remember { mutableStateOf("REPORTS") }
    var mzStatusDialogTarget by remember { mutableStateOf<Pair<CreatorMonetizationAccount, String>?>(null) }
    var mzPayoutDialogTarget by remember { mutableStateOf<Pair<PayoutRequest, String>?>(null) }
    var mzAppealDialogTarget by remember { mutableStateOf<Pair<MonetizationAppeal, Boolean>?>(null) }
    val ecoConfig by viewModel.paidEconomyConfigState.collectAsStateWithLifecycle()
    val ecoAds by viewModel.sponsoredAdsState.collectAsStateWithLifecycle()
    val ecoReceipts by viewModel.adminReceiptsState.collectAsStateWithLifecycle()
    val ecoPromoOrders by viewModel.adminPromotionOrdersState.collectAsStateWithLifecycle()
    val ecoPremiumSubs by viewModel.adminPremiumSubsState.collectAsStateWithLifecycle()
    val ecoGifts by viewModel.adminGiftsState.collectAsStateWithLifecycle()
    val ecoCreatorSubs by viewModel.adminCreatorSubsState.collectAsStateWithLifecycle()
    val ecoLatestPool by viewModel.latestCreatorPoolState.collectAsStateWithLifecycle()
    val pendingEcoCount = remember(ecoReceipts, ecoPromoOrders) {
        ecoReceipts.count { it.status == "REFUND_REQUESTED" } +
            ecoPromoOrders.count { it.status == "PENDING_REVIEW" }
    }
    var ecoSubTab by remember { mutableStateOf("PLANS") }
    val aiConfig by viewModel.aiConfigState.collectAsStateWithLifecycle()
    val aiFlags by viewModel.adminAiModerationFlagsState.collectAsStateWithLifecycle()
    val aiTickets by viewModel.adminAiSupportTicketsState.collectAsStateWithLifecycle()
    val aiLogs by viewModel.adminAiDecisionLogsState.collectAsStateWithLifecycle()
    val pendingAiCount = remember(aiFlags, aiTickets) {
        aiFlags.count { it.status == "PENDING_REVIEW" } + aiTickets.count { it.status != "RESOLVED" }
    }
    var aiSubTab by remember { mutableStateOf("CONFIG") }

    val canUsers = currentAdmin?.hasPermission(AdminPermission.MANAGE_USERS) == true
    val canReports = currentAdmin?.hasPermission(AdminPermission.MANAGE_REPORTS) == true
    val canDeletePosts = currentAdmin?.hasPermission(AdminPermission.MANAGE_POSTS) == true
    val canHideContent = currentAdmin?.hasPermission(AdminPermission.HIDE_CONTENT) == true
    val canPosts = canDeletePosts || canHideContent
    val canComments = currentAdmin?.hasPermission(AdminPermission.MANAGE_COMMENTS) == true
    val canStoriesReels = currentAdmin?.hasPermission(AdminPermission.MANAGE_STORIES_REELS) == true
    val canSeals = currentAdmin?.hasPermission(AdminPermission.MANAGE_VERIFICATIONS) == true
    val canStats = currentAdmin?.hasPermission(AdminPermission.VIEW_STATS) == true
    val canAudit = currentAdmin?.hasPermission(AdminPermission.VIEW_AUDIT_LOGS) == true
    val isPrincipal = currentAdmin?.isPrincipal == true

    val effectivePosts = if (canPosts) posts else publicPosts
    val pendingSeals = remember(verificationRequests) {
        verificationRequests.filter { it.status == "PENDING" || it.status == "NEEDS_INFO" }
    }
    val pendingReportsCount = remember(reports) { reports.count { AdminAnalytics.isReportPending(it.status) } }
    val pendingSupportCount = remember(supportTickets) { supportTickets.count { it.unreadByAdmin || it.status == "OPEN" } }
    val suspendedOrBannedUsers = remember(users) { users.filter { it.suspended || it.banned } }
    val totalAlerts = (if (canReports) pendingReportsCount else 0) + (if (canSeals) pendingSeals.size else 0) + pendingSupportCount + (if (canUsers || isPrincipal) pendingAppealsCount else 0)

    var selectedPeriod by remember { mutableStateOf(AdminPeriod.DAILY) }
    val summary = remember(users, effectivePosts, reels, stories, reports) {
        AdminAnalytics.summarize(users, effectivePosts, reels, stories, reports)
    }
    val growthBuckets = remember(selectedPeriod, users, effectivePosts, reels, stories) {
        AdminAnalytics.buildGrowthBuckets(selectedPeriod, users, effectivePosts, reels, stories)
    }
    val topUsers = remember(users, effectivePosts, reels) {
        AdminAnalytics.rankMostActiveUsers(users, effectivePosts, reels)
    }
    val weeklyStats = remember(summary, effectivePosts, reels, stories, reports) {
        val cutoffMs = System.currentTimeMillis() - 7L * 24L * 60L * 60L * 1000L
        AdminWeeklyStats(
            newUsers = summary.newUsers7d,
            newPosts = effectivePosts.count { AdminAnalytics.effectiveCreatedMs(it.createdAt) >= cutoffMs },
            newReels = reels.count { AdminAnalytics.effectiveCreatedMs(it.createdAt) >= cutoffMs },
            newStories = stories.count { AdminAnalytics.effectiveCreatedMs(it.createdAt) >= cutoffMs },
            openReports = reports.count {
                AdminAnalytics.isReportPending(it.status) && AdminAnalytics.effectiveCreatedMs(it.createdAt) >= cutoffMs
            },
            resolvedReports = reports.count {
                !AdminAnalytics.isReportPending(it.status) && AdminAnalytics.effectiveCreatedMs(it.createdAt) >= cutoffMs
            }
        )
    }
    val openReportsByUser = remember(reports, effectivePosts, reels, stories) {
        val postOwner = effectivePosts.associate { it.id to it.authorId }
        val reelOwner = reels.associate { it.id to it.authorId }
        val storyOwner = stories.associate { it.id to it.authorId }
        val counts = mutableMapOf<String, Int>()
        reports.filter { AdminAnalytics.isReportPending(it.status) }.forEach { rep ->
            val targetUid = when (rep.targetType) {
                "USER" -> rep.targetId
                "POST" -> postOwner[rep.targetId]
                "REEL" -> reelOwner[rep.targetId]
                "STORY" -> storyOwner[rep.targetId]
                else -> null
            }?.takeIf { it.isNotBlank() }
            if (targetUid != null) {
                counts[targetUid] = (counts[targetUid] ?: 0) + 1
            }
        }
        counts
    }

    // Filters & Dialog States
    var usersSearch by remember { mutableStateOf("") }
    var usersFilter by remember { mutableStateOf("ALL") }
    var reportsStatusFilter by remember { mutableStateOf("PENDING") }
    var reportsTypeFilter by remember { mutableStateOf("ALL") }
    var reportsPriorityFilter by remember { mutableStateOf("ALL") }
    var postsFilter by remember { mutableStateOf("ALL") }
    var verifFilter by remember { mutableStateOf("PENDING") }
    var supportSearch by remember { mutableStateOf("") }
    var supportStatusFilter by remember { mutableStateOf("ALL") }
    var activeSupportTicketId by remember { mutableStateOf<String?>(null) }
    val activeSupportTicket = remember(supportTickets, activeSupportTicketId) {
        activeSupportTicketId?.let { id -> supportTickets.firstOrNull { it.id == id } }
    }

    var showInviteDialog by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<AdminRole?>(null) }
    var removingMember by remember { mutableStateOf<AdminRole?>(null) }
    var editingLegalDoc by remember { mutableStateOf<LegalDocument?>(null) }
    var previewingLegalDoc by remember { mutableStateOf<LegalDocument?>(null) }
    var reviewingRequest by remember { mutableStateOf<VerificationRequest?>(null) }
    var historyRequest by remember { mutableStateOf<VerificationRequest?>(null) }
    var evidencePreview by remember { mutableStateOf<Pair<VerificationRequest, VerificationEvidence>?>(null) }
    var manualBadgeUser by remember { mutableStateOf<UserProfile?>(null) }
    var detailUser by remember { mutableStateOf<UserProfile?>(null) }
    var suspendTargetUser by remember { mutableStateOf<UserProfile?>(null) }
    var warnTargetUser by remember { mutableStateOf<UserProfile?>(null) }
    var banTargetUser by remember { mutableStateOf<UserProfile?>(null) }
    var userActionLoading by remember { mutableStateOf(false) }
    var userActionError by remember { mutableStateOf<String?>(null) }
    var appealsFilter by remember { mutableStateOf("PENDING") }
    var reviewingAppeal by remember { mutableStateOf<ModerationAppeal?>(null) }
    var appealActionLoading by remember { mutableStateOf(false) }
    var appealActionError by remember { mutableStateOf<String?>(null) }
    var decidingReport by remember { mutableStateOf<SafetyReport?>(null) }
    var hidePostTarget by remember { mutableStateOf<Post?>(null) }
    var deletePostTarget by remember { mutableStateOf<Post?>(null) }
    var deleteReelTarget by remember { mutableStateOf<Reel?>(null) }
    var deleteStoryTarget by remember { mutableStateOf<Story?>(null) }
    var deleteCommentTarget by remember { mutableStateOf<AdminCommentItem?>(null) }
    var reviewLogTarget by remember { mutableStateOf<AdminAuditLog?>(null) }

    val navItems = remember(
        canStats, canReports, canSeals, canUsers, isPrincipal, canPosts,
        canStoriesReels, canComments, canAudit, pendingReportsCount, pendingSeals.size, pendingMzCount, pendingEcoCount, pendingAiCount, pendingSupportCount, pendingAppealsCount, totalAlerts
    ) {
        buildList {
            if (canStats) {
                add(AdminNavItem(AdminTabKey.DASHBOARD))
                add(AdminNavItem(AdminTabKey.ANALYTICS))
            }
            add(AdminNavItem(AdminTabKey.ALERTS, totalAlerts))
            if (canReports) add(AdminNavItem(AdminTabKey.REPORTS, pendingReportsCount))
            add(AdminNavItem(AdminTabKey.SUPPORT, pendingSupportCount))
            if (canSeals) add(AdminNavItem(AdminTabKey.SEALS, pendingSeals.size))
            if (isPrincipal || canSeals || canUsers) {
                add(AdminNavItem(AdminTabKey.MONETIZATION, pendingMzCount))
                add(AdminNavItem(AdminTabKey.ECONOMY, pendingEcoCount))
                add(AdminNavItem(AdminTabKey.AI, pendingAiCount))
            }
            if (canUsers || isPrincipal) {
                add(AdminNavItem(AdminTabKey.USERS))
                add(AdminNavItem(AdminTabKey.APPEALS, pendingAppealsCount))
            }
            if (canPosts) add(AdminNavItem(AdminTabKey.POSTS))
            if (canStoriesReels) {
                add(AdminNavItem(AdminTabKey.STORIES))
            }
            if (canComments) add(AdminNavItem(AdminTabKey.COMMENTS))
            add(AdminNavItem(AdminTabKey.SETTINGS))
            add(AdminNavItem(AdminTabKey.LEGAL_DOCS))
            add(AdminNavItem(AdminTabKey.TEAM))
            if (canAudit) add(AdminNavItem(AdminTabKey.AUDIT))
        }
    }

    var selectedTabKey by remember { mutableStateOf(AdminTabKey.DASHBOARD) }
    val activeTabKey = navItems.firstOrNull { it.key == selectedTabKey }?.key
        ?: navItems.firstOrNull()?.key ?: AdminTabKey.ALERTS

    LaunchedEffect(activeTabKey, adminCheckState) {
        if (adminCheckState == AdminCheckState.AUTHORIZED) {
            if (activeTabKey == AdminTabKey.COMMENTS) viewModel.refreshAdminComments()
            if (activeTabKey == AdminTabKey.USERS && isPrincipal) viewModel.refreshAdminUserEmails(users)
        }
    }

    LaunchedEffect(activeSupportTicket?.id, activeSupportTicket?.unreadByAdmin) {
        activeSupportTicket?.let { t ->
            if (t.unreadByAdmin) viewModel.markSupportTicketReadIfNeeded(t, asAdmin = true)
        }
    }

    ZuppyAdminTheme(darkMode = adminDarkMode) {
        activeSupportTicket?.let { ticket ->
            val ticketUserBadge = users.firstOrNull { it.uid == ticket.userId || it.id == ticket.userId }?.activeBadgeType()
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                SupportChatScreen(
                    ticket = ticket,
                    messagesState = activeSupportMessagesState,
                    isAdminView = true,
                    userBadge = ticketUserBadge,
                    currentUserId = viewModel.currentUserId,
                    onBack = {
                        activeSupportTicketId = null
                        viewModel.selectSupportTicket(null, asAdmin = true)
                    },
                    onSendMessage = { text ->
                        viewModel.sendSupportMessage(ticket, text, asAdmin = true)
                    },
                    onChangeStatus = { status ->
                        viewModel.updateSupportTicketStatus(ticket, status, asAdmin = true)
                    },
                    onOpenUserProfile = { uid ->
                        onOpenUserProfile(uid)
                    }
                )
            }
            return@ZuppyAdminTheme
        }

        previewingLegalDoc?.let { doc ->
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                LegalDocumentScreen(
                    document = doc,
                    onBack = { previewingLegalDoc = null }
                )
            }
            return@ZuppyAdminTheme
        }

        val drawerState = rememberDrawerState(DrawerValue.Closed)

        val mainContent: @Composable (showMenuBtn: Boolean) -> Unit = { showMenuBtn ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                // Single Executive Top Header Bar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("admin_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (showMenuBtn && adminCheckState == AdminCheckState.AUTHORIZED) {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier.testTag("admin_menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Menu,
                                    contentDescription = "Abrir menu administrativo",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(2.dp))
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(AdminBrightBlue, AdminPurple, AdminPink)
                                    )
                                )
                                .padding(2.dp)
                        ) {
                            ZuppyMediaImage(
                                mediaKey = platformSettings.logoKey.ifBlank { "mascot" },
                                contentDescription = platformSettings.appName,
                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${platformSettings.appName.ifBlank { "Zuppy" }} Admin",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = activeTabKey.title,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (adminDarkMode) AdminBrightBlue else AdminPrimaryBlue,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { adminDarkMode = !adminDarkMode },
                            modifier = Modifier.testTag("admin_theme_toggle")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Box(
                                    modifier = Modifier.size(34.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (adminDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                        contentDescription = if (adminDarkMode) "Alternar para tema claro" else "Alternar para tema escuro",
                                        tint = if (adminDarkMode) AdminBrightBlue else AdminPrimaryBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Auth Check Gates (100% preserved)
                when (adminCheckState) {
                    AdminCheckState.CHECKING -> {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth().padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(24.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(26.dp), color = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text("Verificando credenciais...", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("Validando permissões de administrador no servidor.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        return@Column
                    }

                    AdminCheckState.INVITE_PENDING -> {
                        val invite = pendingInvite
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (invite != null) {
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Icon(Icons.Rounded.PersonAdd, null, tint = AdminStatusSuccess, modifier = Modifier.size(28.dp))
                                                Text("Convite Administrativo Recebido!", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                            }
                                            Text(
                                                "${invite.invitedByName.ifBlank { "O Administrador Principal" }} convidou sua conta (${invite.email}) como ${roleDisplayName(invite.role)}.",
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                invite.permissions.forEach { key ->
                                                    ZuppyPillBadge(AdminPermission.labelForKey(key), MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary)
                                                }
                                            }
                                            Button(
                                                onClick = { viewModel.acceptPendingInvite(invite) },
                                                modifier = Modifier.fillMaxWidth().testTag("admin_accept_invite_button")
                                            ) { Text("Aceitar convite e entrar no painel") }
                                            OutlinedButton(
                                                onClick = { viewModel.declinePendingInvite(invite) },
                                                modifier = Modifier.fillMaxWidth().testTag("admin_decline_invite_button")
                                            ) { Text("Recusar convite", color = AdminStatusDanger) }
                                        }
                                    }
                                }
                            }
                        }
                        return@Column
                    }

                    AdminCheckState.SUSPENDED -> {
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Icon(Icons.Rounded.Block, null, tint = AdminStatusDanger, modifier = Modifier.size(28.dp))
                                            Text("Conta Administrativa Suspensa", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                        }
                                        Text(
                                            "O acesso administrativo de ${suspendedRole?.displayName ?: viewModel.currentUser.email.orEmpty()} foi suspenso pelo Administrador Principal.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        OutlinedButton(onClick = onSwitchAccount, modifier = Modifier.fillMaxWidth()) {
                                            Icon(Icons.AutoMirrored.Rounded.Logout, null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Trocar conta Google")
                                        }
                                    }
                                }
                            }
                        }
                        return@Column
                    }

                    AdminCheckState.DENIED -> {
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Icon(Icons.Rounded.Lock, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                                            Text("Acesso Administrativo Restrito", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                        }
                                        Text(
                                            "Todas as ferramentas administrativas são protegidas por regras de segurança no servidor (Firestore Security Rules) e acessíveis apenas para contas autorizadas.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            "Conta conectada: ${viewModel.currentUser.email.orEmpty().ifBlank { "Sem e-mail" }} (verificado: ${if (viewModel.currentUser.isEmailVerified) "sim" else "não"})",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = AdminStatusDanger
                                        )
                                        Text(
                                            "Proprietário principal: ${ZuppyRepository.PRINCIPAL_ADMIN_EMAILS.joinToString(" • ")}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Button(
                                            onClick = { viewModel.retryAdminCheck() },
                                            modifier = Modifier.fillMaxWidth().testTag("admin_retry_auth_button")
                                        ) {
                                            Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Atualizar token e verificar novamente")
                                        }
                                        OutlinedButton(
                                            onClick = onSwitchAccount,
                                            modifier = Modifier.fillMaxWidth().testTag("admin_switch_account_button")
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.Logout, null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Trocar conta Google")
                                        }
                                    }
                                }
                            }
                        }
                        return@Column
                    }

                    AdminCheckState.AUTHORIZED -> Unit
                }

                // Compact quick-navigation strip with right-edge scroll fade
                if (showMenuBtn) {
                    val tabScrollState = rememberScrollState()
                    val canScrollMore = tabScrollState.value < tabScrollState.maxValue
                    val activeTabBrush = Brush.linearGradient(
                        colors = listOf(AdminPrimaryBlue, AdminPurple)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(tabScrollState)
                                .padding(start = 12.dp, end = 28.dp, top = 8.dp, bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            navItems.forEach { item ->
                                val selected = activeTabKey == item.key
                                val tabShape = RoundedCornerShape(999.dp)
                                Surface(
                                    shape = tabShape,
                                    color = if (selected) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant,
                                    border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(tabShape)
                                        .clickable { selectedTabKey = item.key }
                                        .testTag("admin_tab_${item.key.name.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .then(
                                                if (selected) Modifier.background(activeTabBrush)
                                                else Modifier
                                            )
                                            .padding(horizontal = 14.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = item.key.icon,
                                            contentDescription = null,
                                            tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = item.key.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        if (item.badgeCount > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(
                                                        if (selected) Color.White.copy(alpha = 0.24f)
                                                        else AdminPink
                                                    )
                                                    .padding(horizontal = 6.dp, vertical = 1.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = item.badgeCount.toString(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (canScrollMore) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .width(42.dp)
                                    .height(52.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color.Transparent, MaterialTheme.colorScheme.surface)
                                        )
                                    )
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                }

                // Active Section Content
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (activeTabKey) {
                        AdminTabKey.DASHBOARD -> adminDashboardOverviewTab(
                            summary = summary,
                            weeklyStats = weeklyStats,
                            period = selectedPeriod,
                            onSelectPeriod = { selectedPeriod = it },
                            growthBuckets = growthBuckets,
                            activeAdminsCount = admins.count { it.isActive },
                            pendingSealsCount = pendingSeals.size,
                            totalPolls = effectivePosts.count { it.hasPoll() },
                            totalAlertsCount = totalAlerts,
                            recentLogs = auditLogs.take(8),
                            announcements = announcements,
                            isPrincipalAdmin = isPrincipal,
                            onPublishAnnouncement = { title, message, severity ->
                                viewModel.adminPublishAnnouncement(title, message, severity)
                            },
                            onToggleAnnouncement = { ann, _ ->
                                viewModel.adminToggleAnnouncement(ann)
                            },
                            onDeleteAnnouncement = { ann ->
                                viewModel.adminDeleteAnnouncement(ann)
                            },
                            onOpenReports = { selectedTabKey = AdminTabKey.REPORTS },
                            onOpenSeals = { selectedTabKey = AdminTabKey.SEALS },
                            onOpenAnalytics = { selectedTabKey = AdminTabKey.ANALYTICS },
                            onOpenHiddenPosts = {
                                postsFilter = "HIDDEN"
                                selectedTabKey = AdminTabKey.POSTS
                            },
                            onOpenSuspendedUsers = {
                                usersFilter = "SUSPENDED"
                                selectedTabKey = AdminTabKey.USERS
                            },
                            onOpenBannedUsers = {
                                usersFilter = "BANNED"
                                selectedTabKey = AdminTabKey.USERS
                            },
                            onOpenAlerts = { selectedTabKey = AdminTabKey.ALERTS }
                        )

                        AdminTabKey.ANALYTICS -> adminAnalyticsReportsTab(
                            users = users,
                            posts = effectivePosts,
                            reels = reels,
                            stories = stories,
                            reports = reports,
                            auditLogs = auditLogs,
                            period = selectedPeriod,
                            onSelectPeriod = { selectedPeriod = it },
                            growthBuckets = growthBuckets,
                            summary = summary,
                            topUsers = topUsers
                        )

                        AdminTabKey.ALERTS -> adminAlertsTab(
                            reports = if (canReports) reports else emptyList(),
                            pendingVerifications = if (canSeals) pendingSeals else emptyList(),
                            suspendedUsers = if (canUsers || isPrincipal) suspendedOrBannedUsers else emptyList(),
                            pendingAppealsCount = if (canUsers || isPrincipal) pendingAppealsCount else 0,
                            onJumpToTab = { oldIdx ->
                                selectedTabKey = when (oldIdx) {
                                    2 -> AdminTabKey.REPORTS
                                    3 -> AdminTabKey.SEALS
                                    4 -> AdminTabKey.USERS
                                    5 -> AdminTabKey.APPEALS
                                    else -> AdminTabKey.ALERTS
                                }
                            }
                        )

                        AdminTabKey.REPORTS -> adminReportsCenterTab(
                            reports = reports,
                            supportTickets = supportTickets,
                            statusFilter = reportsStatusFilter,
                            onSelectStatus = { reportsStatusFilter = it },
                            typeFilter = reportsTypeFilter,
                            onSelectType = { reportsTypeFilter = it },
                            priorityFilter = reportsPriorityFilter,
                            onSelectPriority = { reportsPriorityFilter = it },
                            onOpenDecision = { decidingReport = it },
                            onOpenSupportTicket = { ticket ->
                                selectedTabKey = AdminTabKey.SUPPORT
                                activeSupportTicketId = ticket.id
                                viewModel.selectSupportTicket(ticket, asAdmin = true)
                            }
                        )

                        AdminTabKey.SUPPORT -> adminSupportCenterTab(
                            tickets = supportTickets,
                            userBadges = users.mapNotNull { u -> u.activeBadgeType()?.let { (u.uid.ifBlank { u.id }) to it } }.toMap(),
                            searchQuery = supportSearch,
                            onSearchChange = { supportSearch = it },
                            statusFilter = supportStatusFilter,
                            onSelectFilter = { supportStatusFilter = it },
                            onOpenTicket = { ticket ->
                                activeSupportTicketId = ticket.id
                                viewModel.selectSupportTicket(ticket, asAdmin = true)
                            }
                        )

                        AdminTabKey.SEALS -> adminVerificationCenterTab(
                            requests = verificationRequests,
                            selectedFilter = verifFilter,
                            onSelectFilter = { verifFilter = it },
                            users = users,
                            posts = posts,
                            reels = reels,
                            stories = stories,
                            reports = reports,
                            onOpenReview = { reviewingRequest = it },
                            onOpenEvidence = { req ->
                                viewModel.loadVerificationEvidence(req, isAdminAccess = true) { result ->
                                    result.getOrNull()?.let { ev ->
                                        evidencePreview = req to ev
                                    }
                                }
                            },
                            onDeleteEvidence = { req ->
                                viewModel.deleteVerificationEvidence(req, isAdminAction = true)
                            },
                            onOpenHistory = { historyRequest = it }
                        )

                        AdminTabKey.MONETIZATION -> adminMonetizationTab(
                            isPrincipal = isPrincipal,
                            config = mzConfig,
                            accounts = mzAccounts,
                            payoutRequests = mzPayouts,
                            appeals = mzAppeals,
                            viewEvents = mzViewEvents,
                            engagementRewards = mzEngagementRewards,
                            subTab = mzSubTab,
                            onSelectSubTab = { mzSubTab = it },
                            onSaveConfig = { viewModel.adminSaveMonetizationConfig(it) },
                            onUpdateCreatorStatus = { acc, st, reason ->
                                viewModel.adminUpdateCreatorMonetizationStatus(acc, st, reason)
                            },
                            onSyncCreatorMetrics = { acc ->
                                viewModel.adminSyncCreatorMonetizationMetrics(acc)
                            },
                            onOpenPayoutAction = { req, newStatus ->
                                mzPayoutDialogTarget = req to newStatus
                            },
                            onOpenAppealReview = { ap, approve ->
                                mzAppealDialogTarget = ap to approve
                            },
                            onOpenStatusReasonDialog = { acc, newStatus ->
                                mzStatusDialogTarget = acc to newStatus
                            }
                        )

                        AdminTabKey.ECONOMY -> adminEconomyTab(
                            isPrincipal = isPrincipal,
                            config = ecoConfig,
                            ads = ecoAds,
                            receipts = ecoReceipts,
                            promoOrders = ecoPromoOrders,
                            premiumSubs = ecoPremiumSubs,
                            gifts = ecoGifts,
                            creatorSubs = ecoCreatorSubs,
                            viewEvents = mzViewEvents,
                            latestPool = ecoLatestPool,
                            subTab = ecoSubTab,
                            onSelectSubTab = { ecoSubTab = it },
                            onSaveConfig = { viewModel.adminSaveEconomyConfig(it) },
                            onSaveAd = { viewModel.adminSaveSponsoredAd(it) },
                            onToggleAdStatus = { id, status -> viewModel.adminToggleAdStatus(id, status) },
                            onDeleteAd = { id -> viewModel.adminDeleteAd(id) },
                            onProcessRefund = { rec, approve, note -> viewModel.adminProcessRefund(rec, approve, note) },
                            onUpdatePromoOrder = { id, status, note -> viewModel.adminUpdatePromotionOrderStatus(id, status, note) },
                            onPublishPool = { month, gross, pct, bonus, views ->
                                viewModel.adminPublishMonthlyCreatorPool(month, gross, pct, bonus, views)
                            }
                        )

                        AdminTabKey.AI -> adminAiTab(
                            config = aiConfig,
                            flags = aiFlags,
                            tickets = aiTickets,
                            logs = aiLogs,
                            subTab = aiSubTab,
                            onSelectSubTab = { aiSubTab = it },
                            onSaveConfig = { viewModel.adminSaveAiConfig(it) },
                            onRunManualScan = { text, onDone ->
                                viewModel.scanContentForHumanReview(
                                    contentType = "MANUAL_CHECK",
                                    contentId = "admin_${System.currentTimeMillis()}",
                                    authorId = "",
                                    authorHandle = "verificacao_manual",
                                    textToAnalyze = text
                                ) { res ->
                                    res.onSuccess { r ->
                                        onDone(
                                            if (r.flagged) "Sinalizado: ${com.example.ai.ZupiAiFormatting.categoryLabel(r.category)} (${com.example.ai.ZupiAiFormatting.severityLabel(r.severity)}, ${r.confidencePercent}%). Enviado para revisão humana — sem banimento automático."
                                            else "Sem violação detectada (${r.confidencePercent}% de confiança)."
                                        )
                                    }.onFailure { err ->
                                        onDone(err.localizedMessage ?: "Falha na triagem IA.")
                                    }
                                }
                            },
                            onReviewFlag = { id, status, notes -> viewModel.adminReviewAiFlag(id, status, notes) },
                            onReplyTicket = { id, reply, status -> viewModel.adminReplyAiSupportTicket(id, reply, status) }
                        )

                        AdminTabKey.USERS -> adminUsersManagementTab(
                            users = users,
                            userEmails = adminUserEmails,
                            admins = admins,
                            openReportsByUser = openReportsByUser,
                            presenceNowMs = presenceNowMs,
                            searchQuery = usersSearch,
                            onSearchChange = { usersSearch = it },
                            selectedFilter = usersFilter,
                            onSelectFilter = { usersFilter = it },
                            canSeals = canSeals,
                            canManageRoles = isPrincipal,
                            currentAdminUid = viewModel.currentUserId,
                            onViewProfile = { u -> onOpenUserProfile(u.uid.ifBlank { u.id }) },
                            onOpenDetail = { detailUser = it },
                            onManageBadge = { manualBadgeUser = it },
                            onSuspendOrReactivate = {
                                userActionError = null
                                userActionLoading = false
                                suspendTargetUser = it
                            },
                            onWarnUser = {
                                userActionError = null
                                userActionLoading = false
                                warnTargetUser = it
                            },
                            onBanOrUnban = {
                                userActionError = null
                                userActionLoading = false
                                banTargetUser = it
                            },
                            onManageRole = { selectedTabKey = AdminTabKey.TEAM }
                        )

                        AdminTabKey.APPEALS -> adminAppealsTab(
                            appeals = appeals,
                            statusFilter = appealsFilter,
                            onSelectFilter = { appealsFilter = it },
                            onOpenReview = {
                                appealActionError = null
                                appealActionLoading = false
                                reviewingAppeal = it
                            }
                        )

                        AdminTabKey.POSTS -> adminPostsModerationTab(
                            posts = posts,
                            selectedFilter = postsFilter,
                            onSelectFilter = { postsFilter = it },
                            verifiedBadgeMap = verifiedBadgeMap,
                            canHideContent = canHideContent,
                            canDeletePosts = canDeletePosts,
                            onToggleHidePost = { hidePostTarget = it },
                            onDeletePost = { deletePostTarget = it }
                        )

                        AdminTabKey.REELS -> adminReelsTab(
                            reels = reels,
                            verifiedBadgeMap = verifiedBadgeMap,
                            onDeleteReel = { deleteReelTarget = it }
                        )

                        AdminTabKey.STORIES -> adminStoriesTab(
                            stories = stories,
                            verifiedBadgeMap = verifiedBadgeMap,
                            onDeleteStory = { deleteStoryTarget = it }
                        )

                        AdminTabKey.COMMENTS -> adminCommentsTab(
                            commentsState = commentsState,
                            verifiedBadgeMap = verifiedBadgeMap,
                            onRefresh = { viewModel.refreshAdminComments() },
                            onDeleteComment = { deleteCommentTarget = it }
                        )

                        AdminTabKey.SETTINGS -> adminPlatformSettingsTab(
                            currentSettings = platformSettings,
                            isPrincipalAdmin = isPrincipal,
                            onSaveSettings = { viewModel.savePlatformSettings(it) },
                            onOpenLegalDocs = { selectedTabKey = AdminTabKey.LEGAL_DOCS }
                        )

                        AdminTabKey.LEGAL_DOCS -> adminLegalDocumentsTab(
                            isPrincipalAdmin = isPrincipal,
                            documents = legalDocuments,
                            allAcceptances = adminAcceptances,
                            selectedHistoryDocId = selectedLegalHistoryDocId,
                            versionsHistory = legalVersionsHistory,
                            dataRequests = adminDataRequests,
                            onSelectHistoryDoc = { viewModel.selectLegalHistoryDoc(it) },
                            onEditDocument = { editingLegalDoc = it },
                            onPreviewDocument = { previewingLegalDoc = it },
                            onPreviewVersion = { ver ->
                                previewingLegalDoc = LegalDocument(
                                    id = ver.docId,
                                    docId = ver.docId,
                                    title = ver.title,
                                    version = ver.version,
                                    versionNumber = ver.versionNumber,
                                    summary = ver.summary,
                                    content = ver.content,
                                    changelog = ver.changelog,
                                    requiresReacceptance = ver.requiresReacceptance,
                                    appName = ver.appName,
                                    launchDate = ver.launchDate,
                                    contactEmail = ver.contactEmail,
                                    dpoEmail = ver.dpoEmail,
                                    controllerName = ver.controllerName,
                                    controllerDocument = ver.controllerDocument,
                                    controllerAddress = ver.controllerAddress,
                                    copyrightText = ver.copyrightText,
                                    updatedByUid = ver.updatedByUid,
                                    updatedByName = ver.updatedByName,
                                    updatedByEmail = ver.updatedByEmail,
                                    publishedAt = ver.publishedAt,
                                    updatedAt = ver.publishedAt
                                )
                            },
                            onRespondDataRequest = { req, status, note ->
                                viewModel.adminUpdateDataRequest(req, status, note)
                            }
                        )

                        AdminTabKey.TEAM -> adminTeamTab(
                            currentAdmin = currentAdmin,
                            admins = admins,
                            invites = invites,
                            users = users,
                            presenceNowMs = presenceNowMs,
                            onOpenInviteDialog = { showInviteDialog = true },
                            onSendInviteEmail = { inv ->
                                launchInviteMailIntent(context, inv.email, inv.role, viewModel.currentProfile.displayName)
                            },
                            onCancelInvite = { viewModel.cancelAdminInvite(it) },
                            onEditMember = { editingMember = it },
                            onRequestRemoveMember = { removingMember = it },
                            onPromoteUser = { user, targetRole ->
                                viewModel.adminAddModerator(user, targetRole, AdminPermission.defaultsForRole(targetRole))
                            }
                        )

                        AdminTabKey.AUDIT -> adminAuditLogsTab(
                            logs = auditLogs,
                            onReviewLog = { reviewLogTarget = it }
                        )
                    }
                }
            }
        }

        // Responsive layout: persistent sidebar on wide screens, ModalNavigationDrawer on phones
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 840.dp
            if (isWide && adminCheckState == AdminCheckState.AUTHORIZED) {
                Row(modifier = Modifier.fillMaxSize()) {
                    AdminSidebarContent(
                        appName = platformSettings.appName.ifBlank { "Zuppy" },
                        logoKey = platformSettings.logoKey.ifBlank { "mascot" },
                        role = currentAdmin,
                        email = viewModel.currentUser.email.orEmpty(),
                        navItems = navItems,
                        selectedKey = activeTabKey,
                        onSelect = { selectedTabKey = it },
                        modifier = Modifier.width(248.dp).fillMaxHeight()
                    )
                    VerticalDivider(color = MaterialTheme.colorScheme.outline)
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        mainContent(false)
                    }
                }
            } else {
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    gesturesEnabled = adminCheckState == AdminCheckState.AUTHORIZED,
                    drawerContent = {
                        ModalDrawerSheet(
                            drawerContainerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.width(280.dp)
                        ) {
                            AdminSidebarContent(
                                appName = platformSettings.appName.ifBlank { "Zuppy" },
                                logoKey = platformSettings.logoKey.ifBlank { "mascot" },
                                role = currentAdmin,
                                email = viewModel.currentUser.email.orEmpty(),
                                navItems = navItems,
                                selectedKey = activeTabKey,
                                onSelect = {
                                    selectedTabKey = it
                                    scope.launch { drawerState.close() }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                ) {
                    mainContent(true)
                }
            }
        }

        // --- Dialogs ---
        detailUser?.let { u ->
            val uid = u.uid.ifBlank { u.id }
            AdminUserDetailDialog(
                user = u,
                email = adminUserEmails[uid].orEmpty(),
                adminRole = admins.firstOrNull { it.uid == uid },
                onOpenLiveProfile = { onOpenUserProfile(uid) },
                onDismiss = { detailUser = null }
            )
        }

        suspendTargetUser?.let { u ->
            val willSuspend = !(u.suspended || u.banned)
            if (willSuspend) {
                AdminSuspendUserDialog(
                    handle = u.handle,
                    isLoading = userActionLoading,
                    errorMessage = userActionError,
                    onDismiss = {
                        if (!userActionLoading) {
                            suspendTargetUser = null
                            userActionError = null
                        }
                    },
                    onConfirm = { reason, durationHours ->
                        userActionLoading = true
                        userActionError = null
                        viewModel.adminToggleSuspendUser(
                            user = u,
                            reason = reason,
                            durationHours = durationHours,
                            onResult = { res ->
                                userActionLoading = false
                                res.onFailure { err ->
                                    userActionError = err.message ?: "Não foi possível suspender a conta."
                                }
                            },
                            onDone = {
                                suspendTargetUser = null
                                userActionError = null
                            }
                        )
                    }
                )
            } else {
                AdminReasonActionDialog(
                    title = "Reativar @${u.handle}?",
                    subtitle = "A conta voltará ao status ativo imediatamente.",
                    confirmLabel = "Reativar",
                    requireReason = false,
                    destructive = false,
                    isLoading = userActionLoading,
                    errorMessage = userActionError,
                    onDismiss = {
                        if (!userActionLoading) {
                            suspendTargetUser = null
                            userActionError = null
                        }
                    },
                    onConfirm = { reason ->
                        userActionLoading = true
                        userActionError = null
                        viewModel.adminToggleSuspendUser(
                            user = u,
                            reason = reason,
                            durationHours = null,
                            onResult = { res ->
                                userActionLoading = false
                                res.onFailure { err ->
                                    userActionError = err.message ?: "Não foi possível reativar a conta."
                                }
                            },
                            onDone = {
                                suspendTargetUser = null
                                userActionError = null
                            }
                        )
                    }
                )
            }
        }

        warnTargetUser?.let { u ->
            AdminReasonActionDialog(
                title = "Advertir @${u.handle}",
                subtitle = "O usuário receberá um aviso oficial da moderação e a advertência ficará registrada no histórico da conta.",
                confirmLabel = "Enviar advertência",
                requireReason = true,
                destructive = false,
                isLoading = userActionLoading,
                errorMessage = userActionError,
                onDismiss = {
                    if (!userActionLoading) {
                        warnTargetUser = null
                        userActionError = null
                    }
                },
                onConfirm = { reason ->
                    userActionLoading = true
                    userActionError = null
                    viewModel.adminWarnUser(
                        user = u,
                        reason = reason,
                        onResult = { res ->
                            userActionLoading = false
                            res.onFailure { err ->
                                userActionError = err.message ?: "Não foi possível enviar a advertência."
                            }
                        },
                        onDone = {
                            warnTargetUser = null
                            userActionError = null
                        }
                    )
                }
            )
        }

        banTargetUser?.let { u ->
            val willBan = !u.banned
            AdminReasonActionDialog(
                title = if (willBan) "Banir conta @${u.handle}?" else "Revogar banimento de @${u.handle}?",
                subtitle = if (willBan) "O usuário será bloqueado com este motivo e poderá contestar enviando uma apelação." else "A conta poderá voltar a acessar o Zuppy.",
                confirmLabel = if (willBan) "Banir conta" else "Desbanir",
                requireReason = willBan,
                destructive = willBan,
                isLoading = userActionLoading,
                errorMessage = userActionError,
                onDismiss = {
                    if (!userActionLoading) {
                        banTargetUser = null
                        userActionError = null
                    }
                },
                onConfirm = { reason ->
                    userActionLoading = true
                    userActionError = null
                    viewModel.adminBanUser(
                        user = u,
                        ban = willBan,
                        reason = reason,
                        onResult = { res ->
                            userActionLoading = false
                            res.onFailure { err ->
                                userActionError = err.message ?: "Não foi possível banir/desbanir a conta."
                            }
                        },
                        onDone = {
                            banTargetUser = null
                            userActionError = null
                        }
                    )
                }
            )
        }

        reviewingAppeal?.let { appeal ->
            AdminAppealReviewDialog(
                appeal = appeal,
                isLoading = appealActionLoading,
                errorMessage = appealActionError,
                onDismiss = {
                    if (!appealActionLoading) {
                        reviewingAppeal = null
                        appealActionError = null
                    }
                },
                onDecision = { approve, note ->
                    appealActionLoading = true
                    appealActionError = null
                    viewModel.adminReviewModerationAppeal(
                        appeal = appeal,
                        approve = approve,
                        responseNote = note,
                        onResult = { res ->
                            appealActionLoading = false
                            res.onFailure { err ->
                                appealActionError = err.message ?: "Erro ao salvar decisão da apelação."
                            }
                        },
                        onDone = {
                            reviewingAppeal = null
                            appealActionError = null
                        }
                    )
                }
            )
        }

        decidingReport?.let { rep ->
            AdminReportDecisionDialog(
                report = rep,
                canHidePost = canHideContent || canDeletePosts,
                onDismiss = { decidingReport = null },
                onSubmit = { status, priority, note, hidePost, hideMessage ->
                    viewModel.adminResolveReport(
                        report = rep,
                        status = status,
                        priority = priority,
                        resolutionNote = note,
                        hideTargetPost = hidePost,
                        hideTargetMessage = hideMessage
                    ) { decidingReport = null }
                }
            )
        }

        hidePostTarget?.let { p ->
            AdminReasonActionDialog(
                title = if (p.hidden) "Restaurar publicação?" else "Ocultar publicação?",
                subtitle = "Autor: @${p.authorHandle}. A decisão será gravada na auditoria.",
                confirmLabel = if (p.hidden) "Restaurar" else "Ocultar",
                destructive = !p.hidden,
                onDismiss = { hidePostTarget = null },
                onConfirm = { reason ->
                    viewModel.adminToggleHidePost(p, reason) { hidePostTarget = null }
                }
            )
        }

        deletePostTarget?.let { p ->
            AdminReasonActionDialog(
                title = "Remover publicação definitivamente?",
                subtitle = "Autor: @${p.authorHandle}. Registre o motivo da remoção.",
                confirmLabel = "Remover",
                requireReason = true,
                destructive = true,
                onDismiss = { deletePostTarget = null },
                onConfirm = { reason ->
                    viewModel.adminDeletePost(p, reason) { deletePostTarget = null }
                }
            )
        }

        deleteReelTarget?.let { r ->
            AdminReasonActionDialog(
                title = "Remover Reel de @${r.authorHandle}?",
                subtitle = "Registre o motivo da remoção na auditoria.",
                confirmLabel = "Remover Reel",
                requireReason = true,
                destructive = true,
                onDismiss = { deleteReelTarget = null },
                onConfirm = { reason ->
                    viewModel.adminDeleteReel(r.id, reason)
                    deleteReelTarget = null
                }
            )
        }

        deleteStoryTarget?.let { s ->
            AdminReasonActionDialog(
                title = "Remover Story de @${s.authorHandle}?",
                subtitle = "Registre o motivo da remoção na auditoria.",
                confirmLabel = "Remover Story",
                requireReason = true,
                destructive = true,
                onDismiss = { deleteStoryTarget = null },
                onConfirm = { reason ->
                    viewModel.adminDeleteStory(s.id, reason)
                    deleteStoryTarget = null
                }
            )
        }

        deleteCommentTarget?.let { c ->
            AdminReasonActionDialog(
                title = "Remover comentário de @${c.authorHandle}?",
                subtitle = "Registre o motivo da remoção (${c.parentLabel}).",
                confirmLabel = "Remover",
                requireReason = true,
                destructive = true,
                onDismiss = { deleteCommentTarget = null },
                onConfirm = { reason ->
                    viewModel.adminDeleteComment(c, reason)
                    deleteCommentTarget = null
                }
            )
        }

        reviewLogTarget?.let { log ->
            AdminReasonActionDialog(
                title = "Revisar decisão (${log.action})",
                subtitle = "Alvo: ${log.targetType} / ${log.targetId}. A revisão será registrada como um novo evento imutável.",
                confirmLabel = "Registrar revisão",
                requireReason = true,
                onDismiss = { reviewLogTarget = null },
                onConfirm = { note ->
                    viewModel.adminLogModerationReview(log.targetType, log.targetId, log.action, note) {
                        reviewLogTarget = null
                    }
                }
            )
        }

        mzStatusDialogTarget?.let { (acc, newStatus) ->
            val label = if (newStatus == "DEMONETIZED") "Desmonetizar" else "Suspender"
            AdminMonetizationReasonDialog(
                title = "$label @${acc.handle.ifBlank { acc.displayName }}",
                hint = "Motivo visível ao criador",
                confirmLabel = label,
                onDismiss = { mzStatusDialogTarget = null },
                onConfirm = { note, _ ->
                    viewModel.adminUpdateCreatorMonetizationStatus(
                        acc,
                        newStatus,
                        note.ifBlank { "Restrição aplicada pela moderação Zuppy." }
                    )
                    mzStatusDialogTarget = null
                }
            )
        }

        mzPayoutDialogTarget?.let { (req, newStatus) ->
            val title = when (newStatus) {
                "PAID" -> "Confirmar pagamento Pix"
                "APPROVED" -> "Aprovar saque"
                else -> "Recusar saque"
            }
            AdminMonetizationReasonDialog(
                title = title,
                hint = "Observação para o criador",
                showReceiptField = newStatus == "PAID",
                confirmLabel = if (newStatus == "PAID") "Marcar pago" else "Confirmar",
                onDismiss = { mzPayoutDialogTarget = null },
                onConfirm = { note, receipt ->
                    viewModel.adminProcessPayoutRequest(req, newStatus, note, receipt)
                    mzPayoutDialogTarget = null
                }
            )
        }

        mzAppealDialogTarget?.let { (ap, approve) ->
            AdminMonetizationReasonDialog(
                title = if (approve) "Aprovar recurso" else "Recusar recurso",
                hint = "Resposta para @${ap.creatorHandle}",
                confirmLabel = if (approve) "Aprovar e reativar" else "Recusar",
                onDismiss = { mzAppealDialogTarget = null },
                onConfirm = { note, _ ->
                    viewModel.adminReviewMonetizationAppeal(ap, approve, note)
                    mzAppealDialogTarget = null
                }
            )
        }

        if (showInviteDialog) {
            SendAdminInviteDialog(
                onDismiss = { showInviteDialog = false },
                onSend = { email, name, inviteRole, perms, openEmailApp ->
                    viewModel.sendAdminInvite(email, name, inviteRole, perms) { cleanEmail ->
                        showInviteDialog = false
                        if (openEmailApp) {
                            launchInviteMailIntent(context, cleanEmail, inviteRole, viewModel.currentProfile.displayName)
                        }
                    }
                }
            )
        }

        editingMember?.let { member ->
            EditAdminMemberDialog(
                member = member,
                onDismiss = { editingMember = null },
                onSave = { newRole, newStatus, newPerms ->
                    viewModel.adminUpdateRole(member, newRole, newStatus, newPerms) { editingMember = null }
                }
            )
        }

        removingMember?.let { member ->
            AlertDialog(
                onDismissRequest = { removingMember = null },
                title = { Text("Remover da Equipe Administrativa?") },
                text = { Text("${member.displayName} (${roleDisplayName(member.role)}) perderá imediatamente o acesso ao Painel Administrativo.") },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.adminRemoveModerator(member)
                            removingMember = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AdminStatusDanger)
                    ) { Text("Remover") }
                },
                dismissButton = {
                    TextButton(onClick = { removingMember = null }) { Text("Cancelar") }
                }
            )
        }

        editingLegalDoc?.let { doc ->
            EditLegalDocumentDialog(
                initialDoc = doc,
                onDismiss = { editingLegalDoc = null },
                onPublish = { updated ->
                    viewModel.publishLegalDocument(updated) { editingLegalDoc = null }
                }
            )
        }

        reviewingRequest?.let { req ->
            AdminVerificationReviewDialog(
                request = req,
                onDismiss = { reviewingRequest = null },
                onSubmitDecision = { status, badge, reason, checklist, purgeDoc ->
                    viewModel.adminReviewVerificationRequest(
                        request = req,
                        newStatus = status,
                        grantedBadgeType = badge,
                        decisionReason = reason,
                        checklistKeys = checklist,
                        purgeEvidenceNow = purgeDoc
                    ) { reviewingRequest = null }
                }
            )
        }

        evidencePreview?.let { (req, ev) ->
            AdminEvidencePreviewDialog(
                request = req,
                evidence = ev,
                onDeleteLgpd = {
                    viewModel.deleteVerificationEvidence(req, isAdminAction = true) { evidencePreview = null }
                },
                onDismiss = { evidencePreview = null }
            )
        }

        historyRequest?.let { req ->
            AdminVerificationHistoryDialog(
                request = req,
                historyFlow = remember(req.id) { viewModel.observeVerificationHistory(req.id, forAdmin = true) },
                onDismiss = { historyRequest = null }
            )
        }

        manualBadgeUser?.let { targetUser ->
            AdminManualBadgeDialog(
                user = targetUser,
                onDismiss = { manualBadgeUser = null },
                onSave = { verified, badgeType, reason ->
                    viewModel.adminSetUserBadge(targetUser, verified, badgeType, reason) {
                        manualBadgeUser = null
                    }
                }
            )
        }
    }
}

@Composable
private fun AdminSidebarContent(
    appName: String,
    logoKey: String,
    role: AdminRole?,
    email: String,
    navItems: List<AdminNavItem>,
    selectedKey: AdminTabKey,
    onSelect: (AdminTabKey) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ZuppyMediaImage(
                mediaKey = logoKey,
                contentDescription = appName,
                modifier = Modifier.size(38.dp).clip(CircleShape)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(appName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                Text("Central Admin", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
        if (role != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.AdminPanelSettings, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Text(roleDisplayName(role.role), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Text(
                        text = email,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        val sections = navItems.groupBy { it.key.section }
        sections.forEach { (sectionName, itemsInSection) ->
            Text(
                text = sectionName.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 8.dp, top = 10.dp, bottom = 4.dp)
            )
            itemsInSection.forEach { item ->
                val selected = selectedKey == item.key
                val itemShape = RoundedCornerShape(12.dp)
                val selectedBrush = Brush.linearGradient(listOf(AdminPrimaryBlue, AdminPurple))
                Surface(
                    shape = itemShape,
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(itemShape)
                        .clickable { onSelect(item.key) }
                ) {
                    Row(
                        modifier = Modifier
                            .then(
                                if (selected) Modifier.background(selectedBrush)
                                else Modifier
                            )
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = item.key.icon,
                            contentDescription = null,
                            tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = item.key.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (item.badgeCount > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) Color.White.copy(alpha = 0.25f) else AdminPink)
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = item.badgeCount.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}
