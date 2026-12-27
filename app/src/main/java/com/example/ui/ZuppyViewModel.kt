package com.example.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiDecisionLog
import com.example.ai.AiModerationFlag
import com.example.ai.AiModerationResult
import com.example.ai.AiPlatformConfig
import com.example.ai.AiSupportReply
import com.example.ai.AiSupportTicket
import com.example.ai.AiTextResult
import com.example.ai.UserAiPrivacySettings
import com.example.ai.ZupiAiRepository
import com.example.ai.ZupiCreativeDraft
import com.example.ai.ZupiCreativeKind
import com.example.data.AdminAuditLog
import com.example.data.AdminCheckState
import com.example.data.AdminCommentItem
import com.example.data.AdminInvite
import com.example.data.AdminPermission
import com.example.data.AdminRole
import com.example.data.AppNotification
import com.example.data.ChatMessage
import com.example.data.ChatThread
import com.example.data.Comment
import android.content.Context
import com.example.data.DataRequest
import com.example.data.DataRequestType
import com.example.data.DefaultLegalDocuments
import com.example.data.FollowEdge
import com.example.data.LegalAcceptance
import com.example.data.LegalDocId
import com.example.data.LegalDocument
import com.example.data.LegalDocumentVersion
import com.example.data.LegalPolicyRules
import com.example.data.LegalRepository
import com.example.data.LocalConsentDraftStore
import com.example.data.CreatorMonetizationAccount
import com.example.data.CreatorPayoutAccount
import com.example.data.EngagementRewardEvent
import com.example.data.ModerationAppeal
import com.example.data.MonetizationAppeal
import com.example.data.MonetizationConfig
import com.example.data.MonetizationEligibilityCheck
import com.example.data.MonetizationFormatting
import com.example.data.MonetizationRepository
import com.example.data.MonetizationViewEvent
import com.example.data.CreatorPoolSnapshot
import com.example.data.CreatorSubscription
import com.example.data.GiftTransaction
import com.example.data.OfficialAnnouncement
import com.example.data.PaidEconomyConfig
import com.example.data.PaidFeaturesRepository
import com.example.data.PaidFormatting
import com.example.data.PayoutRequest
import com.example.data.PlatformSettings
import com.example.data.PostPromotionOrder
import com.example.data.PurchaseReceipt
import com.example.data.RewardsEligibilityStatus
import com.example.data.SponsoredAd
import com.example.data.UserPremiumSubscription
import com.example.data.UserWallet
import com.example.data.VirtualGiftItem
import com.example.data.PollVote
import com.example.data.Post
import com.example.data.Reel
import com.example.data.SafetyReport
import com.example.data.SavedCollection
import com.example.data.Story
import com.example.data.StoryView
import com.example.data.SupportMessage
import com.example.data.SupportTicket
import com.example.data.UiState
import com.example.data.supportStatusLabel
import com.example.data.UserPrivateInfo
import com.example.data.UserProfile
import com.example.data.UserSettings
import com.example.data.VerificationBadgeType
import com.example.data.VerificationEvidence
import com.example.data.VerificationEvidenceDraft
import com.example.data.VerificationHistoryEntry
import com.example.data.VerificationRequest
import com.example.data.buildVerifiedBadgeMap
import com.example.data.ZuppyRepository
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@OptIn(ExperimentalCoroutinesApi::class)
class ZuppyViewModel(
    private val repository: ZuppyRepository,
    val currentUser: FirebaseUser,
    private val legalRepository: LegalRepository? = null,
    private val monetizationRepository: MonetizationRepository? = null,
    private val paidRepository: PaidFeaturesRepository? = null,
    private val aiRepository: ZupiAiRepository? = null
) : ViewModel() {

    val currentUserId: String = currentUser.uid

    private val _sessionActive = MutableStateFlow(true)
    fun setSessionActive(active: Boolean) {
        _sessionActive.value = active
    }

    private val initialPrincipalVerified =
        repository.isPrincipalAdminEmail(currentUser.email) && currentUser.isEmailVerified

    private val initialPrincipalRole: AdminRole? = if (initialPrincipalVerified) {
        AdminRole(
            id = currentUserId,
            uid = currentUserId,
            displayName = (currentUser.displayName ?: "Admin Principal Zuppy").trim().take(80),
            email = ZuppyRepository.normalizeEmail(currentUser.email),
            avatarKey = "mascot",
            role = "SUPER_ADMIN",
            status = "ACTIVE",
            permissions = AdminPermission.allKeys,
            addedBy = currentUserId
        )
    } else null

    private val _currentAdminRole = MutableStateFlow(initialPrincipalRole)
    val currentAdminRole: StateFlow<AdminRole?> = _currentAdminRole.asStateFlow()

    private val _isAdmin = MutableStateFlow(initialPrincipalVerified)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _adminCheckState = MutableStateFlow(
        if (initialPrincipalVerified) AdminCheckState.AUTHORIZED else AdminCheckState.CHECKING
    )
    val adminCheckState: StateFlow<AdminCheckState> = _adminCheckState.asStateFlow()

    private val _pendingAdminInvite = MutableStateFlow<AdminInvite?>(null)
    val pendingAdminInvite: StateFlow<AdminInvite?> = _pendingAdminInvite.asStateFlow()

    private val _suspendedAdminRole = MutableStateFlow<AdminRole?>(null)
    val suspendedAdminRole: StateFlow<AdminRole?> = _suspendedAdminRole.asStateFlow()

    private val _adminCommentsState = MutableStateFlow<UiState<List<AdminCommentItem>>>(UiState.Success(emptyList()))
    val adminCommentsState: StateFlow<UiState<List<AdminCommentItem>>> = _adminCommentsState.asStateFlow()

    private val _adminUserEmails = MutableStateFlow<Map<String, String>>(emptyMap())
    val adminUserEmails: StateFlow<Map<String, String>> = _adminUserEmails.asStateFlow()

    val platformSettingsState: StateFlow<PlatformSettings> =
        repository.observePlatformSettings()
            .flowOn(Dispatchers.Default)
            .catch { emit(PlatformSettings()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlatformSettings())

    private val _feedback = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val feedback: SharedFlow<String> = _feedback.asSharedFlow()

    private val _likedPostIds = MutableStateFlow<Set<String>>(emptySet())
    val likedPostIds: StateFlow<Set<String>> = _likedPostIds.asStateFlow()
    private val checkedLikePostIds = mutableSetOf<String>()

    private val _likedReelIds = MutableStateFlow<Set<String>>(emptySet())
    val likedReelIds: StateFlow<Set<String>> = _likedReelIds.asStateFlow()

    private val _activeChat = MutableStateFlow<ChatThread?>(null)
    val activeChat: StateFlow<ChatThread?> = _activeChat.asStateFlow()

    private val _pendingSupportTicketId = MutableStateFlow<String?>(null)
    val pendingSupportTicketId: StateFlow<String?> = _pendingSupportTicketId.asStateFlow()

    private val _selectedProfileUid = MutableStateFlow<String?>(null)
    private val trackedPromoViews = mutableSetOf<String>()
    val selectedProfileUid: StateFlow<String?> = _selectedProfileUid.asStateFlow()

    private val _activeHashtagFilter = MutableStateFlow<String?>(null)
    val activeHashtagFilter: StateFlow<String?> = _activeHashtagFilter.asStateFlow()

    private val _discoverHashtagFilter = MutableStateFlow<String?>(null)
    val discoverHashtagFilter: StateFlow<String?> = _discoverHashtagFilter.asStateFlow()

    fun setFeedHashtagFilter(tag: String?) {
        val clean = tag?.trim()?.removePrefix("#")?.lowercase().orEmpty()
        _activeHashtagFilter.value = clean.ifBlank { null }
    }

    fun openHashtagInDiscover(tag: String) {
        val clean = tag.trim().removePrefix("#").lowercase()
        if (clean.isNotBlank()) {
            _discoverHashtagFilter.value = clean
        }
    }

    fun consumeDiscoverHashtagFilter() {
        _discoverHashtagFilter.value = null
    }

    val usersState: StateFlow<UiState<List<UserProfile>>> =
        repository.observeUsers(currentUserId).toUiState("users")

    val privateInfoState: StateFlow<UiState<UserPrivateInfo?>> =
        repository.observePrivateInfo(currentUserId).toUiState("privateInfo")

    val followsState: StateFlow<UiState<List<FollowEdge>>> =
        repository.observeFollows(currentUserId).toUiState("follows")

    val feedPostsState: StateFlow<UiState<List<Post>>> =
        repository.observeFeedPosts(currentUserId).toUiState("feedPosts")

    val announcementsState: StateFlow<UiState<List<OfficialAnnouncement>>> =
        repository.observeAnnouncements(currentUserId).toUiState("announcements")

    val storiesState: StateFlow<UiState<List<Story>>> =
        repository.observeStories(currentUserId).toUiState("stories")

    val reelsState: StateFlow<UiState<List<Reel>>> =
        repository.observeReels(currentUserId).toUiState("reels")

    val chatsState: StateFlow<UiState<List<ChatThread>>> =
        repository.observeChats(currentUserId).toUiState("chats")

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        repository.observeNotifications(currentUserId).toUiState("notifications")

    val activeMessagesState: StateFlow<UiState<List<ChatMessage>>> =
        _activeChat.flatMapLatest { thread ->
            if (thread == null) flowOf(emptyList())
            else repository.observeMessages(thread.id, currentUserId)
        }.toUiState("messages")

    // --- Help Center Support Tickets & Live Chat ---
    private val _activeSupportSession = MutableStateFlow<Pair<SupportTicket, Boolean>?>(null)

    val userSupportTicketsState: StateFlow<UiState<List<SupportTicket>>> =
        repository.observeUserSupportTickets(currentUserId).toUiState("userSupportTickets")

    val adminSupportTicketsState: StateFlow<UiState<List<SupportTicket>>> =
        _isAdmin
            .flatMapLatest { admin ->
                if (!admin) flowOf(emptyList())
                else repository.observeAllSupportTicketsForAdmin(currentUserId)
            }.toUiState("adminSupportTickets")

    val activeSupportMessagesState: StateFlow<UiState<List<SupportMessage>>> =
        _activeSupportSession
            .flatMapLatest { session ->
                if (session == null) flowOf(emptyList())
                else {
                    val (ticket, asAdmin) = session
                    repository.observeSupportMessages(
                        ticketId = ticket.id,
                        ticketOwnerUid = ticket.userId.ifBlank { currentUserId },
                        viewerUid = currentUserId,
                        isAdmin = asAdmin
                    )
                }
            }.toUiState("supportMessages")

    val adminReportsState: StateFlow<UiState<List<SafetyReport>>> =
        _currentAdminRole
            .map { it?.hasPermission(AdminPermission.MANAGE_REPORTS) == true }
            .distinctUntilChanged()
            .flatMapLatest { allowed ->
                if (!allowed) flowOf(emptyList())
                else repository.observeReportsForAdmin(currentUserId)
            }.toUiState("adminReports")

    val adminPostsState: StateFlow<UiState<List<Post>>> =
        _currentAdminRole
            .map {
                it?.hasPermission(AdminPermission.MANAGE_POSTS) == true ||
                    it?.hasPermission(AdminPermission.HIDE_CONTENT) == true
            }
            .distinctUntilChanged()
            .flatMapLatest { canViewAll ->
                if (!canViewAll) flowOf(emptyList())
                else repository.observeAllPostsForAdmin(currentUserId)
            }.toUiState("adminPosts")

    val adminRolesState: StateFlow<UiState<List<AdminRole>>> =
        _isAdmin
            .flatMapLatest { admin ->
                if (!admin) flowOf(emptyList())
                else repository.observeAdmins(currentUserId)
            }.toUiState("adminRoles")

    val adminInvitesState: StateFlow<UiState<List<AdminInvite>>> =
        _currentAdminRole
            .map { it?.isPrincipal == true }
            .distinctUntilChanged()
            .flatMapLatest { isPrincipal ->
                if (!isPrincipal) flowOf(emptyList())
                else repository.observeAdminInvites(currentUserId)
            }.toUiState("adminInvites")

    val verifiedBadgeMap: StateFlow<Map<String, VerificationBadgeType>> =
        usersState
            .map { state ->
                val list = (state as? UiState.Success)?.data.orEmpty()
                buildVerifiedBadgeMap(list)
            }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyMap())

    val myVerificationRequestsState: StateFlow<UiState<List<VerificationRequest>>> =
        repository.observeMyVerificationRequests(currentUserId).toUiState("myVerificationRequests")

    val adminVerificationRequestsState: StateFlow<UiState<List<VerificationRequest>>> =
        _currentAdminRole
            .map { it?.hasPermission(AdminPermission.MANAGE_VERIFICATIONS) == true }
            .distinctUntilChanged()
            .flatMapLatest { allowed ->
                if (!allowed) flowOf(emptyList())
                else repository.observeAllVerificationRequestsForAdmin(currentUserId)
            }.toUiState("adminVerificationRequests")

    val adminAuditLogsState: StateFlow<UiState<List<AdminAuditLog>>> =
        _currentAdminRole
            .map { it?.hasPermission(AdminPermission.VIEW_AUDIT_LOGS) == true }
            .distinctUntilChanged()
            .flatMapLatest { allowed ->
                if (!allowed) flowOf(emptyList())
                else repository.observeAuditLogsForAdmin(currentUserId)
            }.toUiState("adminAuditLogs")

    val myModerationAppealsState: StateFlow<UiState<List<ModerationAppeal>>> =
        repository.observeMyModerationAppeals(currentUserId).toUiState("myModerationAppeals")

    val adminModerationAppealsState: StateFlow<UiState<List<ModerationAppeal>>> =
        _currentAdminRole
            .map { it?.isPrincipal == true || it?.hasPermission(AdminPermission.MANAGE_USERS) == true }
            .distinctUntilChanged()
            .flatMapLatest { allowed ->
                if (!allowed) flowOf(emptyList())
                else repository.observeAllModerationAppealsForAdmin(currentUserId)
            }.toUiState("adminModerationAppeals")

    val isPrincipalAdminAccount: Boolean
        get() = repository.isPrincipalAdminEmail(currentUser.email) && currentUser.isEmailVerified

    val userSettingsState: StateFlow<UiState<UserSettings>> =
        repository.observeUserSettings(currentUserId).toUiState("userSettings")

    val savedCollectionsState: StateFlow<UiState<List<SavedCollection>>> =
        repository.observeSavedCollections(currentUserId).toUiState("savedCollections")

    // --- Legal Documents, Version History, Acceptances & LGPD Data Requests ---
    private val _selectedLegalHistoryDocId = MutableStateFlow(LegalDocId.TERMS_OF_USE.id)
    val selectedLegalHistoryDocId: StateFlow<String> = _selectedLegalHistoryDocId.asStateFlow()

    val legalDocumentsState: StateFlow<Map<String, LegalDocument>> =
        (legalRepository?.observeLegalDocuments() ?: flowOf(DefaultLegalDocuments.defaultMap()))
            .flowOn(Dispatchers.Default)
            .catch { emit(DefaultLegalDocuments.defaultMap()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), DefaultLegalDocuments.defaultMap())

    val selectedLegalVersionsState: StateFlow<List<LegalDocumentVersion>> =
        _selectedLegalHistoryDocId
            .flatMapLatest { docId ->
                legalRepository?.observeDocumentVersions(docId) ?: flowOf(emptyList())
            }
            .flowOn(Dispatchers.Default)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val userAcceptancesState: StateFlow<UiState<List<LegalAcceptance>>> =
        _sessionActive
            .flatMapLatest { active ->
                if (!active || legalRepository == null) flowOf(emptyList())
                else legalRepository.observeUserAcceptances(currentUserId)
            }
            .toUiState("userAcceptances")

    val adminAcceptancesState: StateFlow<List<LegalAcceptance>> =
        combine(_sessionActive, _currentAdminRole) { active, role ->
            active && (role?.isPrincipal == true || role?.hasPermission(AdminPermission.VIEW_AUDIT_LOGS) == true)
        }
            .distinctUntilChanged()
            .flatMapLatest { allowed ->
                if (!allowed || legalRepository == null) flowOf(emptyList())
                else legalRepository.observeAllAcceptancesForAdmin(expectedUid = currentUserId)
            }
            .flowOn(Dispatchers.Default)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val userDataRequestsState: StateFlow<List<DataRequest>> =
        _sessionActive
            .flatMapLatest { active ->
                if (!active || legalRepository == null) flowOf(emptyList())
                else legalRepository.observeUserDataRequests(currentUserId)
            }
            .flowOn(Dispatchers.Default)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val adminDataRequestsState: StateFlow<List<DataRequest>> =
        combine(_sessionActive, _currentAdminRole) { active, role ->
            active && (role?.isPrincipal == true || role?.hasPermission(AdminPermission.MANAGE_USERS) == true)
        }
            .distinctUntilChanged()
            .flatMapLatest { allowed ->
                if (!allowed || legalRepository == null) flowOf(emptyList())
                else legalRepository.observeAllDataRequestsForAdmin(expectedUid = currentUserId)
            }
            .flowOn(Dispatchers.Default)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val sessionStartMs: Long = System.currentTimeMillis()

    val currentSettings: UserSettings
        get() = (userSettingsState.value as? UiState.Success)?.data ?: UserSettings()

    val currentProfile: UserProfile
        get() {
            val users = (usersState.value as? UiState.Success)?.data.orEmpty()
            return users.firstOrNull { it.uid == currentUserId }
                ?: UserProfile(
                    uid = currentUserId,
                    displayName = currentUser.displayName ?: "Criador Zuppy",
                    handle = (currentUser.email?.substringBefore("@") ?: "zuppy").take(20),
                    avatarKey = "mascot",
                    coverKey = "cover"
                )
        }

    init {
        // Verify admin authorization and initialize profile off the main thread with safe timeouts
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { verifyAdminAccess(forceRefresh = false) }
        }
        viewModelScope.launch(Dispatchers.IO) {
            withTimeoutOrNull(12_000L) {
                runCatching { repository.ensureUserProfile(currentUser) }
            }
        }
    }

    private suspend fun verifyAdminAccess(forceRefresh: Boolean) {
        if (!_isAdmin.value) _adminCheckState.value = AdminCheckState.CHECKING
        val result = withTimeoutOrNull(10_000L) {
            repository.resolveAdminAccess(currentUser, forceRefreshToken = forceRefresh)
        } ?: if (repository.isPrincipalAdminEmail(currentUser.email) && currentUser.isEmailVerified) {
            ZuppyRepository.AdminAccessResult.Authorized(
                _currentAdminRole.value ?: AdminRole(
                    id = currentUserId,
                    uid = currentUserId,
                    displayName = (currentUser.displayName ?: "Admin Principal Zuppy").trim().ifBlank { "Admin Principal Zuppy" }.take(80),
                    email = ZuppyRepository.normalizeEmail(currentUser.email),
                    role = "SUPER_ADMIN",
                    status = "ACTIVE",
                    permissions = AdminPermission.allKeys,
                    addedBy = currentUserId
                )
            )
        } else {
            ZuppyRepository.AdminAccessResult.Denied
        }
        when (result) {
            is ZuppyRepository.AdminAccessResult.Authorized -> {
                _currentAdminRole.value = result.role
                _isAdmin.value = true
                _pendingAdminInvite.value = null
                _suspendedAdminRole.value = null
                _adminCheckState.value = AdminCheckState.AUTHORIZED
            }
            is ZuppyRepository.AdminAccessResult.InvitePending -> {
                _currentAdminRole.value = null
                _isAdmin.value = false
                _pendingAdminInvite.value = result.invite
                _suspendedAdminRole.value = null
                _adminCheckState.value = AdminCheckState.INVITE_PENDING
            }
            is ZuppyRepository.AdminAccessResult.Suspended -> {
                _currentAdminRole.value = null
                _isAdmin.value = false
                _pendingAdminInvite.value = null
                _suspendedAdminRole.value = result.role
                _adminCheckState.value = AdminCheckState.SUSPENDED
            }
            ZuppyRepository.AdminAccessResult.Denied -> {
                _currentAdminRole.value = null
                _isAdmin.value = false
                _pendingAdminInvite.value = null
                _suspendedAdminRole.value = null
                _adminCheckState.value = AdminCheckState.DENIED
            }
        }
    }

    fun retryAdminCheck() {
        viewModelScope.launch {
            _adminCheckState.value = AdminCheckState.CHECKING
            verifyAdminAccess(forceRefresh = true)
            emitMessage(
                when (_adminCheckState.value) {
                    AdminCheckState.AUTHORIZED -> "Acesso administrativo confirmado!"
                    AdminCheckState.INVITE_PENDING -> "Convite administrativo encontrado! Revise e aceite para entrar."
                    AdminCheckState.SUSPENDED -> "Sua conta administrativa está suspensa."
                    else -> "Esta conta não possui privilégios administrativos."
                }
            )
        }
    }

    fun refreshAdminComments() {
        if (!_isAdmin.value) return
        viewModelScope.launch(Dispatchers.IO) {
            _adminCommentsState.value = UiState.Loading
            val posts = (adminPostsState.value as? UiState.Success)?.data
                ?: (feedPostsState.value as? UiState.Success)?.data.orEmpty()
            val reels = (reelsState.value as? UiState.Success)?.data.orEmpty()
            val comments = withTimeoutOrNull(12_000L) {
                runCatching { repository.loadAllCommentsForAdmin(posts, reels) }.getOrDefault(emptyList())
            }.orEmpty()
            _adminCommentsState.value = UiState.Success(comments)
        }
    }

    fun refreshAdminUserEmails(users: List<UserProfile>) {
        if (_currentAdminRole.value?.isPrincipal != true) return
        viewModelScope.launch(Dispatchers.IO) {
            val map = withTimeoutOrNull(12_000L) {
                repository.loadUserEmailsForSuperAdmin(users.map { it.uid.ifBlank { it.id } })
            }.orEmpty()
            if (map.isNotEmpty()) {
                _adminUserEmails.value = map
            }
        }
    }

    fun savePlatformSettings(settings: PlatformSettings, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.savePlatformSettings(settings)
                .onSuccess {
                    emitMessage("Configurações da plataforma salvas!")
                    onSuccess()
                }
                .onFailure { emitMessage(it.message ?: "Erro ao salvar configurações da plataforma.") }
        }
    }

    fun adminDeleteReel(reelId: String, reason: String = "") {
        viewModelScope.launch {
            repository.adminDeleteReel(reelId, reason)
                .onSuccess { emitMessage("Reel removido pela moderação.") }
                .onFailure { emitMessage(it.message ?: "Erro ao remover Reel.") }
        }
    }

    fun adminDeleteStory(storyId: String, reason: String = "") {
        viewModelScope.launch {
            repository.adminDeleteStory(storyId, reason)
                .onSuccess { emitMessage("Story removido pela moderação.") }
                .onFailure { emitMessage(it.message ?: "Erro ao remover Story.") }
        }
    }

    fun adminDeleteComment(item: AdminCommentItem, reason: String = "") {
        viewModelScope.launch {
            repository.adminDeleteComment(item, reason)
                .onSuccess {
                    val cur = (_adminCommentsState.value as? UiState.Success)?.data.orEmpty()
                    _adminCommentsState.value = UiState.Success(cur.filterNot { it.id == item.id && it.parentId == item.parentId })
                    emitMessage("Comentário removido.")
                }
                .onFailure { emitMessage(it.message ?: "Erro ao remover comentário.") }
        }
    }

    fun adminLogModerationReview(
        targetType: String,
        targetId: String,
        decision: String,
        note: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.adminLogModerationReview(targetType, targetId, decision, note)
                .onSuccess {
                    emitMessage("Revisão registrada na auditoria.")
                    onDone()
                }
                .onFailure { emitMessage(it.message ?: "Erro ao registrar revisão.") }
        }
    }

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .flowOn(Dispatchers.Default)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Erro ao carregar $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private fun emitMessage(msg: String) {
        _feedback.tryEmit(msg)
    }

    fun observePostComments(postId: String): Flow<List<Comment>> =
        repository.observePostComments(postId, currentUserId)

    fun observeReelComments(reelId: String): Flow<List<Comment>> =
        repository.observeReelComments(reelId, currentUserId)

    fun observeStoryViews(storyId: String): Flow<List<StoryView>> =
        repository.observeStoryViews(storyId, currentUserId)

    // --- Profile & Social Actions ---

    fun selectProfile(uid: String?) {
        _selectedProfileUid.value = uid
    }

    fun updateProfile(
        displayName: String,
        handle: String,
        bio: String,
        avatarKey: String,
        coverKey: String,
        privateAccount: Boolean,
        bioLink: String = ""
    ) {
        viewModelScope.launch {
            repository.updateProfile(displayName, handle, bio, avatarKey, coverKey, privateAccount, bioLink)
                .onSuccess { emitMessage("Perfil atualizado!") }
                .onFailure { emitMessage(it.message ?: "Não foi possível atualizar o perfil.") }
        }
    }

    fun recordPromoView(post: Post) {
        if (!post.isActivelyPromoted()) return
        if (post.authorId == currentUserId) return
        if (!trackedPromoViews.add(post.id)) return
        viewModelScope.launch {
            repository.incrementPromoViews(post.id)
        }
    }

    fun recordPromoClick(post: Post) {
        if (!post.isActivelyPromoted()) return
        if (post.authorId == currentUserId) return
        viewModelScope.launch {
            repository.incrementPromoClicks(post.id)
        }
    }

    fun toggleFollow(target: UserProfile, currentlyFollowing: Boolean) {
        viewModelScope.launch {
            repository.toggleFollow(currentProfile, target, currentlyFollowing)
                .onSuccess {
                    emitMessage(if (currentlyFollowing) "Deixou de seguir @${target.handle}" else "Seguindo @${target.handle}")
                }
                .onFailure { emitMessage("Erro ao atualizar seguidor.") }
        }
    }

    fun toggleSavePost(postId: String, currentlySaved: Boolean) {
        viewModelScope.launch {
            repository.toggleSavePost(postId, currentlySaved)
                .onSuccess { emitMessage(if (currentlySaved) "Removido dos salvos" else "Salvo nos favoritos!") }
                .onFailure { emitMessage("Erro ao salvar publicação.") }
        }
    }

    fun toggleBlockUser(targetUid: String, currentlyBlocked: Boolean) {
        viewModelScope.launch {
            repository.toggleBlockUser(targetUid, currentlyBlocked)
                .onSuccess { emitMessage(if (currentlyBlocked) "Usuário desbloqueado." else "Usuário bloqueado.") }
        }
    }

    fun toggleRestrictUser(targetUid: String, currentlyRestricted: Boolean) {
        viewModelScope.launch {
            repository.toggleRestrictUser(targetUid, currentlyRestricted)
                .onSuccess { emitMessage(if (currentlyRestricted) "Restrição removida." else "Conta restringida.") }
        }
    }

    // --- Post Actions ---

    fun publishStarterPack() {
        viewModelScope.launch {
            repository.publishStarterPack(currentProfile)
                .onSuccess { emitMessage("Boas-vindas publicadas no Zuppy! 🎉") }
                .onFailure { emitMessage("Erro ao publicar conteúdo inicial.") }
        }
    }

    private var rewardedPostsDayKey: String = ""
    private var rewardedPostsTodayCount: Int = 0

    fun createPost(
        caption: String,
        location: String,
        mediaKeys: List<String>,
        mediaType: String,
        pollQuestion: String = "",
        pollOptions: List<String> = emptyList()
    ) {
        viewModelScope.launch {
            repository.createPost(currentProfile, caption, location, mediaKeys, mediaType, pollQuestion, pollOptions)
                .onSuccess {
                    val ecoCfg = paidEconomyConfigState.value
                    val today = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(java.util.Date())
                    if (rewardedPostsDayKey != today) {
                        rewardedPostsDayKey = today
                        rewardedPostsTodayCount = 0
                    }
                    var coinsEarned = 0L
                    if (ecoCfg.postPublishCoinsReward > 0L && rewardedPostsTodayCount < ecoCfg.dailyPostCoinsLimit) {
                        paidRepository?.grantPostPublishCoins(
                            wallet = myWalletState.value,
                            coins = ecoCfg.postPublishCoinsReward
                        )?.onSuccess { granted ->
                            if (granted > 0L) {
                                rewardedPostsTodayCount++
                                coinsEarned = granted
                            }
                        }
                    }
                    val baseMsg = if (pollQuestion.isNotBlank() && pollOptions.count { it.isNotBlank() } >= 2) {
                        "Publicação com enquete criada!"
                    } else {
                        "Publicação criada com sucesso!"
                    }
                    emitMessage(
                        if (coinsEarned > 0L) "$baseMsg +$coinsEarned moedas Zuppy!"
                        else baseMsg
                    )
                }
                .onFailure { emitMessage("Erro ao criar publicação.") }
        }
    }

    fun togglePostPinned(post: Post) {
        val next = !post.pinned
        viewModelScope.launch {
            repository.togglePostPinned(post.id, next)
                .onSuccess { emitMessage(if (next) "Publicação fixada no topo do seu perfil!" else "Publicação desafixada.") }
                .onFailure { emitMessage("Erro ao atualizar destaque da publicação.") }
        }
    }

    fun setPostPromoted(post: Post, promoted: Boolean, label: String = "Destaque", durationHours: Int = 24) {
        if (promoted && !currentProfile.canPromotePosts()) {
            emitMessage("Apenas contas verificadas (selo azul ou amarelo) podem promover publicações.")
            return
        }
        viewModelScope.launch {
            repository.setPostPromoted(post.id, promoted, label, durationHours)
                .onSuccess {
                    emitMessage(
                        if (promoted) "Publicação promovida com sucesso!"
                        else "Promoção encerrada."
                    )
                }
                .onFailure { emitMessage("Não foi possível atualizar a promoção.") }
        }
    }

    fun observePollVotes(postId: String): Flow<List<PollVote>> =
        repository.observePollVotes(postId, currentUserId)

    fun voteOnPoll(postId: String, optionIndex: Int) {
        viewModelScope.launch {
            repository.voteOnPoll(postId, optionIndex)
                .onFailure { emitMessage("Não foi possível registrar seu voto.") }
        }
    }

    fun adminPublishAnnouncement(title: String, message: String, severity: String) {
        if (title.trim().length < 2 || message.trim().length < 4) {
            emitMessage("Preencha título e mensagem para o aviso oficial.")
            return
        }
        viewModelScope.launch {
            repository.publishAnnouncement(currentProfile, title, message, severity)
                .onSuccess { emitMessage("Aviso oficial publicado para todos no Feed!") }
                .onFailure { emitMessage("Erro ao publicar aviso oficial.") }
        }
    }

    fun adminToggleAnnouncement(announcement: OfficialAnnouncement) {
        viewModelScope.launch {
            repository.setAnnouncementActive(announcement.id, !announcement.active)
                .onSuccess { emitMessage(if (!announcement.active) "Aviso reativado." else "Aviso ocultado do Feed.") }
                .onFailure { emitMessage("Erro ao atualizar aviso oficial.") }
        }
    }

    fun adminDeleteAnnouncement(announcement: OfficialAnnouncement) {
        viewModelScope.launch {
            repository.deleteAnnouncement(announcement.id)
                .onSuccess { emitMessage("Aviso oficial excluído.") }
                .onFailure { emitMessage("Erro ao excluir aviso oficial.") }
        }
    }

    fun editPost(postId: String, caption: String, location: String) {
        viewModelScope.launch {
            repository.updatePost(postId, caption, location)
                .onSuccess { emitMessage("Publicação atualizada!") }
                .onFailure { emitMessage("Erro ao editar publicação.") }
        }
    }

    fun deletePost(post: Post) {
        viewModelScope.launch {
            repository.deletePost(post.id, post.authorId)
                .onSuccess { emitMessage("Publicação excluída.") }
                .onFailure { emitMessage("Erro ao excluir publicação.") }
        }
    }

    fun checkPostLiked(postId: String) {
        if (postId.isBlank() || !checkedLikePostIds.add(postId)) return
        viewModelScope.launch(Dispatchers.IO) {
            val liked = runCatching { repository.isPostLikedByMe(postId, currentUserId) }.getOrDefault(false)
            if (liked) _likedPostIds.value = _likedPostIds.value + postId
        }
    }

    fun toggleLikePost(post: Post) {
        viewModelScope.launch {
            repository.toggleLikePost(post, currentProfile)
                .onSuccess { liked ->
                    _likedPostIds.value = if (liked) _likedPostIds.value + post.id else _likedPostIds.value - post.id
                    if (liked && post.authorId != currentUserId) {
                        awardEngagementReward("LIKE", post.id, post.authorId)
                    }
                }
        }
    }

    fun addPostComment(post: Post, text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            repository.addPostComment(post, currentProfile, text)
                .onSuccess {
                    if (post.authorId != currentUserId) {
                        awardEngagementReward("COMMENT", post.id, post.authorId)
                    }
                }
                .onFailure { emitMessage("Erro ao enviar comentário.") }
        }
    }

    private val trackedWatchRewardPostIds = mutableSetOf<String>()

    fun recordPostWatchReward(post: Post) {
        if (post.id.isBlank() || post.authorId == currentUserId) return
        if (!trackedWatchRewardPostIds.add(post.id)) return
        awardEngagementReward("WATCH", post.id, post.authorId)
    }

    private var shownIneligibleHintThisSession = false

    fun computeRewardsEligibility(
        config: MonetizationConfig = monetizationConfigState.value
    ): RewardsEligibilityStatus {
        val uid = currentUserId
        val windowDays = config.minEngagedDaysWindow.coerceIn(1, 90)
        val cutoffMs = System.currentTimeMillis() - (windowDays * 86_400_000L)
        val declaredAge = myMonetizationAccountState.value?.declaredAge ?: 0
        val minAgeReq = config.minAgeYears.coerceAtLeast(18)
        val ageOk = !config.requireAge18ForRewards || declaredAge >= minAgeReq

        val postsCount = (feedPostsState.value as? UiState.Success)?.data.orEmpty()
            .count { it.authorId == uid && (it.createdAt?.toDate()?.time ?: 0L) >= cutoffMs }
        val storiesCount = (storiesState.value as? UiState.Success)?.data.orEmpty()
            .count { it.authorId == uid && (it.createdAt?.toDate()?.time ?: 0L) >= cutoffMs }
        val reelsCount = (reelsState.value as? UiState.Success)?.data.orEmpty()
            .count { it.authorId == uid && (it.createdAt?.toDate()?.time ?: 0L) >= cutoffMs }
        val followsCount = (followsState.value as? UiState.Success)?.data.orEmpty()
            .count { it.followerId == uid }
        val engagementEventsCount = myEngagementRewardsState.value
            .count { (it.createdAt?.toDate()?.time ?: 0L) >= cutoffMs }

        val totalActions = postsCount + storiesCount + reelsCount + followsCount + engagementEventsCount
        val required = config.minEngagedActionsLast30Days.coerceAtLeast(0)
        return RewardsEligibilityStatus(
            ageOk = ageOk,
            declaredAge = declaredAge,
            minAgeRequired = minAgeReq,
            engagedLast30DaysOk = totalActions >= required,
            engagedActionsCount = totalActions,
            requiredActionsCount = required,
            windowDays = windowDays,
            postsCount = postsCount,
            storiesCount = storiesCount,
            reelsCount = reelsCount,
            followsCount = followsCount,
            engagementEventsCount = engagementEventsCount
        )
    }

    fun confirmRewardsAge(declaredAge: Int, birthDateDeclared: String) {
        val repo = monetizationRepository ?: return
        val followersCount = (followsState.value as? UiState.Success)?.data.orEmpty()
            .count { it.targetId == currentUserId }.toLong()
        viewModelScope.launch {
            repo.saveDeclaredAge(
                profile = currentProfile,
                existingAccount = myMonetizationAccountState.value,
                declaredAge = declaredAge,
                birthDateDeclared = birthDateDeclared,
                followersCount = followersCount
            ).onSuccess {
                val msg = if (declaredAge >= monetizationConfigState.value.minAgeYears.coerceAtLeast(18)) {
                    "Idade confirmada ($declaredAge anos)!"
                } else {
                    "Idade salva ($declaredAge anos). É preciso ter 18+ para ganhar em reais."
                }
                emitMessage(msg)
            }.onFailure { err ->
                emitMessage(err.message ?: "Não foi possível salvar a idade.")
            }
        }
    }

    private fun awardEngagementReward(actionType: String, targetId: String, authorId: String) {
        val repo = monetizationRepository ?: return
        val cfg = monetizationConfigState.value
        val eligibility = computeRewardsEligibility(cfg)
        if (!eligibility.allEligible) {
            if (actionType != "WATCH" && !shownIneligibleHintThisSession) {
                shownIneligibleHintThisSession = true
                emitMessage("Para ganhar em reais é necessário ter 18+ anos e conta engajada nos últimos ${eligibility.windowDays} dias.")
            }
            return
        }
        val todayKey = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(java.util.Date())
        val todayCredited = myEngagementRewardsState.value
            .filter { it.dayKey == todayKey && it.status == "CREDITED" }
            .sumOf { it.amountCents }
        viewModelScope.launch(Dispatchers.IO) {
            val credited = repo.recordEngagementReward(
                actionType = actionType,
                targetId = targetId,
                authorId = authorId,
                config = cfg,
                todayCreditedSoFarCents = todayCredited,
                isEligibleForRewards = true
            )
            if (credited > 0L) {
                val label = when (actionType) {
                    "LIKE" -> "pela curtida"
                    "COMMENT" -> "pelo comentário"
                    else -> "por assistir"
                }
                emitMessage("+${MonetizationFormatting.formatCentsBrl(credited)} $label!")
            }
        }
    }

    fun toggleCommentLike(postId: String, comment: com.example.data.Comment) {
        viewModelScope.launch {
            repository.toggleCommentLike(postId, comment)
                .onFailure { emitMessage("Erro ao curtir comentário.") }
        }
    }

    fun toggleCommentReaction(postId: String, comment: com.example.data.Comment, emoji: String) {
        viewModelScope.launch {
            repository.toggleCommentReaction(postId, comment, emoji)
                .onFailure { emitMessage("Erro ao reagir ao comentário.") }
        }
    }

    fun sharePostToUser(post: Post, target: UserProfile, note: String = "") {
        viewModelScope.launch {
            repository.sharePostToUser(post, currentProfile, target, note)
                .onSuccess { emitMessage("Post enviado para @${target.handle}!") }
                .onFailure { emitMessage("Erro ao compartilhar nas mensagens.") }
        }
    }

    fun sharePost(post: Post) {
        viewModelScope.launch {
            repository.incrementPostShare(post.id)
                .onSuccess { emitMessage("Link da publicação pronto para compartilhar!") }
        }
    }

    // --- Story Actions ---

    fun createStory(mediaKey: String, caption: String, highlightTitle: String, permanent: Boolean) {
        viewModelScope.launch {
            repository.createStory(currentProfile, mediaKey, caption, highlightTitle, permanent)
                .onSuccess { emitMessage(if (permanent) "Story salvo nos Destaques!" else "Story publicado por 24h!") }
                .onFailure { emitMessage("Erro ao publicar story.") }
        }
    }

    fun recordStoryView(story: Story, reactionEmoji: String = "") {
        viewModelScope.launch {
            repository.recordStoryView(story, currentProfile, reactionEmoji)
            if (reactionEmoji.isNotBlank()) emitMessage("Reação $reactionEmoji enviada!")
        }
    }

    fun replyToStory(story: Story, replyText: String) {
        if (replyText.isBlank()) return
        viewModelScope.launch {
            val users = (usersState.value as? UiState.Success)?.data.orEmpty()
            val target = users.firstOrNull { it.uid == story.authorId } ?: return@launch
            repository.getOrCreateChat(currentProfile, target)
                .onSuccess { thread ->
                    repository.sendMessage(thread, currentProfile, "Re: Story — $replyText")
                    emitMessage("Resposta enviada no Direct!")
                }
        }
    }

    fun toggleHighlight(story: Story, title: String, permanent: Boolean) {
        viewModelScope.launch {
            repository.toggleStoryHighlight(story.id, title, permanent)
                .onSuccess { emitMessage(if (permanent) "Adicionado aos Destaques!" else "Removido dos Destaques.") }
        }
    }

    fun replyToStory(story: Story, text: String, reactionEmoji: String = "") {
        val cleanText = text.trim()
        if (story.authorId == currentUserId) {
            emitMessage("Você não pode responder ao próprio Story.")
            return
        }
        if (cleanText.isBlank() && reactionEmoji.isBlank()) return
        viewModelScope.launch {
            if (reactionEmoji.isNotBlank()) {
                repository.recordStoryView(story, currentProfile, reactionEmoji)
            }
            val users = (usersState.value as? UiState.Success)?.data.orEmpty()
            val author = users.firstOrNull { it.uid == story.authorId || it.id == story.authorId }
                ?: UserProfile(
                    id = story.authorId,
                    uid = story.authorId,
                    displayName = story.authorName.ifBlank { "Usuário Zuppy" },
                    handle = story.authorHandle.ifBlank { "zuppy" },
                    avatarKey = story.authorAvatarKey
                )
            repository.getOrCreateChat(currentProfile, author)
                .onSuccess { thread ->
                    val messageText = when {
                        cleanText.isNotBlank() && reactionEmoji.isNotBlank() ->
                            "Reagiu $reactionEmoji ao seu Story: \"$cleanText\""
                        cleanText.isNotBlank() ->
                            "Respondeu ao seu Story: \"$cleanText\""
                        else -> "Reagiu $reactionEmoji ao seu Story"
                    }
                    repository.sendMessage(
                        chat = thread,
                        sender = currentProfile,
                        text = messageText,
                        mediaKey = "",
                        messageType = "TEXT",
                        audioDurationSec = 0L
                    ).onSuccess {
                        emitMessage(
                            if (cleanText.isNotBlank()) "Resposta enviada na conversa com @${author.handle}!"
                            else "Reação $reactionEmoji enviada!"
                        )
                    }.onFailure {
                        emitMessage("Não foi possível entregar sua resposta.")
                    }
                }
                .onFailure { emitMessage("Não foi possível iniciar conversa para responder.") }
        }
    }

    // --- Reels Actions ---

    fun createReel(mediaKey: String, caption: String, musicTitle: String, musicArtist: String) {
        viewModelScope.launch {
            repository.createReel(currentProfile, mediaKey, caption, musicTitle, musicArtist)
                .onSuccess { emitMessage("Zuppy Reel publicado!") }
                .onFailure { emitMessage("Erro ao publicar Reel.") }
        }
    }

    fun deleteReel(reel: Reel) {
        viewModelScope.launch {
            repository.deleteReel(reel.id)
                .onSuccess { emitMessage("Reel excluído.") }
                .onFailure { emitMessage("Erro ao excluir Reel.") }
        }
    }

    fun markReelViewed(reelId: String) {
        viewModelScope.launch {
            repository.incrementReelView(reelId)
        }
    }

    fun toggleLikeReel(reel: Reel) {
        viewModelScope.launch {
            repository.toggleLikeReel(reel, currentProfile)
                .onSuccess { liked ->
                    _likedReelIds.value = if (liked) _likedReelIds.value + reel.id else _likedReelIds.value - reel.id
                }
        }
    }

    fun addReelComment(reel: Reel, text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            repository.addReelComment(reel, currentProfile, text)
                .onFailure { emitMessage("Erro ao comentar no Reel.") }
        }
    }

    // --- Messages ---

    fun openChatWithUser(other: UserProfile) {
        val myUid = currentUserId.trim()
        val otherUid = other.uid.ifBlank { other.id }.trim()
        if (myUid.isBlank() || otherUid.isBlank() || otherUid == myUid) {
            emitMessage("Não foi possível abrir esta conversa.")
            return
        }
        val sorted = listOf(myUid, otherUid).sorted()
        val chatId = "${sorted[0]}_${sorted[1]}"
        val existing = (chatsState.value as? UiState.Success)?.data
            ?.firstOrNull { it.id == chatId }
        if (existing != null) {
            _activeChat.value = existing
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val result = withTimeoutOrNull(12_000L) {
                repository.getOrCreateChat(currentProfile, other)
            } ?: Result.failure(IllegalStateException("Tempo esgotado ao abrir a conversa."))
            result
                .onSuccess { _activeChat.value = it }
                .onFailure { err ->
                    val detail = err.localizedMessage?.take(80)
                    emitMessage(
                        if (!detail.isNullOrBlank()) "Não foi possível abrir a conversa: $detail"
                        else "Não foi possível abrir a conversa."
                    )
                }
        }
    }

    fun selectChat(thread: ChatThread?) {
        _activeChat.value = thread
    }

    fun sendMessage(
        text: String,
        mediaKey: String = "",
        messageType: String = "TEXT",
        audioDurationSec: Long = 0L,
        audioDataUrl: String = "",
        replyToMessageId: String = "",
        replyToText: String = "",
        replyToSenderId: String = ""
    ) {
        val thread = _activeChat.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.sendMessage(
                chat = thread,
                sender = currentProfile,
                text = text,
                mediaKey = mediaKey,
                messageType = messageType,
                audioDurationSec = audioDurationSec,
                audioDataUrl = audioDataUrl,
                replyToMessageId = replyToMessageId,
                replyToText = replyToText,
                replyToSenderId = replyToSenderId
            ).onFailure { emitMessage("Erro ao enviar mensagem.") }
        }
    }

    fun deleteChatMessage(chatId: String, messageId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.softDeleteChatMessage(chatId, messageId)
                .onSuccess { emitMessage("Mensagem apagada.") }
                .onFailure { emitMessage("Erro ao apagar mensagem.") }
        }
    }

    fun toggleChatMessageReaction(chatId: String, message: ChatMessage, emoji: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.toggleChatMessageReaction(chatId, message, emoji)
                .onFailure { emitMessage("Erro ao reagir à mensagem.") }
        }
    }

    fun updateChatTyping(chatId: String, isTyping: Boolean) {
        if (chatId.isBlank() || currentUserId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateChatTyping(chatId, isTyping)
        }
    }

    fun editChatMessage(chat: ChatThread, message: ChatMessage, newText: String) {
        val clean = newText.trim()
        if (clean.isEmpty()) {
            emitMessage("A mensagem não pode ficar vazia.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.editChatMessage(chat, message, clean)
                .onSuccess { emitMessage("Mensagem editada.") }
                .onFailure { err ->
                    emitMessage(err.localizedMessage?.take(100) ?: "Não foi possível editar a mensagem.")
                }
        }
    }

    fun toggleChatPinned(chat: ChatThread) {
        val currentlyPinned = chat.isPinnedBy(currentUserId)
        viewModelScope.launch(Dispatchers.IO) {
            repository.toggleChatPinned(chat.id, currentlyPinned)
                .onSuccess {
                    emitMessage(if (currentlyPinned) "Conversa desafixada." else "Conversa fixada no topo.")
                }
                .onFailure { emitMessage("Erro ao atualizar conversa.") }
        }
    }

    fun toggleChatMuted(chat: ChatThread) {
        val currentlyMuted = chat.isMutedBy(currentUserId)
        viewModelScope.launch(Dispatchers.IO) {
            repository.toggleChatMuted(chat.id, currentlyMuted)
                .onSuccess {
                    emitMessage(if (currentlyMuted) "Notificações da conversa ativadas." else "Conversa silenciada.")
                }
                .onFailure { emitMessage("Erro ao atualizar notificações da conversa.") }
        }
    }

    fun forwardMessageToChat(message: ChatMessage, targetChat: ChatThread) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.forwardMessageToChat(targetChat, currentProfile, message)
                .onSuccess {
                    val name = targetChat.otherName(currentUserId).ifBlank { "contato" }
                    emitMessage("Mensagem encaminhada para $name.")
                }
                .onFailure { emitMessage("Erro ao encaminhar mensagem.") }
        }
    }

    fun forwardMessageToUser(message: ChatMessage, targetUser: UserProfile) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.getOrCreateChat(currentProfile, targetUser)
                .onSuccess { targetChat ->
                    repository.forwardMessageToChat(targetChat, currentProfile, message)
                        .onSuccess { emitMessage("Mensagem encaminhada para ${targetUser.displayName}.") }
                        .onFailure { emitMessage("Erro ao encaminhar mensagem.") }
                }
                .onFailure { emitMessage("Não foi possível abrir a conversa de destino.") }
        }
    }

    fun openChatById(chatId: String): Boolean {
        val list = (chatsState.value as? UiState.Success)?.data.orEmpty()
        val found = list.firstOrNull { it.id == chatId } ?: return false
        selectChat(found)
        return true
    }

    fun openSupportTicketFromNotification(ticketId: String) {
        _pendingSupportTicketId.value = ticketId
    }

    fun consumePendingSupportTicketId() {
        _pendingSupportTicketId.value = null
    }

    fun markChatSeen(thread: ChatThread, messages: List<ChatMessage>) {
        val hasUnread = currentUserId in thread.unreadBy ||
            messages.any { it.senderId != currentUserId && !it.seen }
        if (!hasUnread) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.markChatSeen(thread, messages)
        }
    }

    // --- Notifications ---

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.markNotificationRead(notifId)
        }
    }

    fun markAllNotificationsRead() {
        val notifs = (notificationsState.value as? UiState.Success)?.data.orEmpty()
        if (notifs.none { !it.read }) return
        viewModelScope.launch {
            repository.markAllNotificationsRead(notifs)
                .onSuccess { emitMessage("Todas as notificações lidas.") }
        }
    }

    fun deleteNotification(notifId: String) {
        if (notifId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteNotification(notifId)
                .onSuccess { emitMessage("Notificação removida.") }
                .onFailure { emitMessage("Erro ao remover notificação.") }
        }
    }

    fun clearReadNotifications() {
        val notifs = (notificationsState.value as? UiState.Success)?.data.orEmpty()
        val readCount = notifs.count { it.read && it.id.isNotBlank() }.coerceAtMost(40)
        if (readCount == 0) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearReadNotifications(notifs)
                .onSuccess {
                    emitMessage(
                        if (readCount == 1) "1 notificação lida removida."
                        else "$readCount notificações lidas removidas."
                    )
                }
                .onFailure { emitMessage("Erro ao limpar notificações lidas.") }
        }
    }

    // --- Safety & Admin ---

    fun submitReport(targetType: String, targetId: String, reason: String) {
        viewModelScope.launch {
            repository.createReport(targetType, targetId, reason)
                .onSuccess { emitMessage("Denúncia enviada para análise.") }
                .onFailure { emitMessage("Erro ao enviar denúncia.") }
        }
    }

    fun adminResolveReport(
        report: SafetyReport,
        status: String,
        priority: String? = null,
        resolutionNote: String = "",
        hideTargetPost: Boolean = false,
        hideTargetMessage: Boolean = false,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.updateReportStatus(
                reportId = report.id,
                status = status,
                priority = priority,
                resolutionNote = resolutionNote
            )
                .onSuccess {
                    if (hideTargetPost && report.targetType == "POST") {
                        repository.adminTogglePostHidden(report.targetId, true, resolutionNote)
                    }
                    if (hideTargetMessage && report.targetType == "MESSAGE") {
                        repository.adminHideChatMessage(report.targetId, resolutionNote)
                    }
                    emitMessage("Denúncia atualizada com sucesso.")
                    onDone()
                }
                .onFailure { emitMessage(it.message ?: "Erro ao atualizar denúncia.") }
        }
    }

    fun adminToggleSuspendUser(
        user: UserProfile,
        reason: String = "",
        durationHours: Long? = null,
        onResult: (Result<Unit>) -> Unit = {},
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val targetUid = user.uid.ifBlank { user.id }
            val shouldSuspend = !(user.suspended || user.banned)
            val result = repository.adminToggleUserSuspended(targetUid, shouldSuspend, reason, durationHours)
            result
                .onSuccess {
                    emitMessage(if (shouldSuspend) "Conta @${user.handle} suspensa com aviso enviado." else "Conta @${user.handle} reativada!")
                    onDone()
                }
                .onFailure { emitMessage(it.message ?: "Erro ao atualizar conta.") }
            onResult(result)
        }
    }

    fun adminWarnUser(
        user: UserProfile,
        reason: String,
        onResult: (Result<Unit>) -> Unit = {},
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val targetUid = user.uid.ifBlank { user.id }
            val result = repository.adminWarnUser(targetUid, reason)
            result
                .onSuccess {
                    emitMessage("Advertência enviada para @${user.handle}.")
                    onDone()
                }
                .onFailure { emitMessage(it.message ?: "Erro ao enviar advertência.") }
            onResult(result)
        }
    }

    fun adminBanUser(
        user: UserProfile,
        ban: Boolean,
        reason: String,
        onResult: (Result<Unit>) -> Unit = {},
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val targetUid = user.uid.ifBlank { user.id }
            val result = repository.adminBanUser(targetUid, ban, reason)
            result
                .onSuccess {
                    emitMessage(if (ban) "Conta @${user.handle} banida com justificativa registrada." else "Banimento de @${user.handle} revogado!")
                    onDone()
                }
                .onFailure { emitMessage(it.message ?: "Erro ao banir/desbanir conta.") }
            onResult(result)
        }
    }

    fun submitModerationAppeal(
        user: UserProfile,
        message: String,
        onResult: (Result<Unit>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.submitModerationAppeal(user, message)
            result
                .onSuccess { emitMessage("Apelação enviada! Nossa equipe irá analisar em breve.") }
                .onFailure { emitMessage(it.message ?: "Não foi possível enviar sua apelação.") }
            onResult(result)
        }
    }

    fun adminReviewModerationAppeal(
        appeal: ModerationAppeal,
        approve: Boolean,
        responseNote: String,
        onResult: (Result<Unit>) -> Unit = {},
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.adminReviewModerationAppeal(appeal, approve, responseNote)
            result
                .onSuccess {
                    emitMessage(if (approve) "Apelação aprovada e conta reativada!" else "Apelação recusada com resposta enviada.")
                    onDone()
                }
                .onFailure { emitMessage(it.message ?: "Erro ao analisar apelação.") }
            onResult(result)
        }
    }

    fun adminSetUserBadge(
        user: UserProfile,
        verified: Boolean,
        badgeType: String,
        reason: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val targetUid = user.uid.ifBlank { user.id }
            repository.adminToggleUserVerified(
                targetUid = targetUid,
                verified = verified,
                badgeType = badgeType,
                reason = reason
            )
                .onSuccess {
                    val label = VerificationBadgeType.fromCode(badgeType).title
                    emitMessage(if (verified) "$label concedido a @${user.handle}!" else "Selo revogado de @${user.handle}.")
                    onSuccess()
                }
                .onFailure { emitMessage(it.message ?: "Erro ao atualizar selo.") }
        }
    }

    fun adminToggleHidePost(post: Post, reason: String = "", onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.adminTogglePostHidden(post.id, !post.hidden, reason)
                .onSuccess {
                    emitMessage(if (post.hidden) "Publicação restaurada." else "Publicação ocultada.")
                    onDone()
                }
                .onFailure { emitMessage(it.message ?: "Erro ao moderar publicação.") }
        }
    }

    fun adminDeletePost(post: Post, reason: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.adminDeletePostWithReason(post, reason)
                .onSuccess {
                    emitMessage("Publicação removida pela moderação.")
                    onDone()
                }
                .onFailure { emitMessage(it.message ?: "Erro ao remover publicação.") }
        }
    }

    fun adminAddModerator(
        user: UserProfile,
        role: String = "MODERATOR",
        permissions: List<String> = AdminPermission.defaultsForRole(role),
        email: String = ""
    ) {
        viewModelScope.launch {
            repository.adminAddRole(
                targetUid = user.uid,
                displayName = user.displayName,
                email = email,
                avatarKey = user.avatarKey,
                role = role,
                permissions = permissions
            )
                .onSuccess { emitMessage("${user.displayName} adicionado à equipe administrativa!") }
                .onFailure { emitMessage(it.message ?: "Erro ao adicionar membro à equipe.") }
        }
    }

    fun adminUpdateRole(
        target: AdminRole,
        newRole: String,
        newStatus: String,
        newPermissions: List<String>,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.adminUpdateRole(target, newRole, newStatus, newPermissions)
                .onSuccess {
                    emitMessage("Permissões de ${target.displayName} atualizadas!")
                    onSuccess()
                }
                .onFailure { emitMessage(it.message ?: "Erro ao atualizar administrador.") }
        }
    }

    fun adminRemoveModerator(admin: AdminRole) {
        viewModelScope.launch {
            repository.adminRemoveRole(admin)
                .onSuccess { emitMessage("${admin.displayName} removido da equipe administrativa.") }
                .onFailure { emitMessage(it.message ?: "Não foi possível remover este administrador.") }
        }
    }

    fun sendAdminInvite(
        email: String,
        inviteeName: String,
        role: String,
        permissions: List<String>,
        onSuccess: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val cleanEmail = ZuppyRepository.normalizeEmail(email)
            repository.sendAdminInvite(
                email = cleanEmail,
                inviteeName = inviteeName,
                role = role,
                permissions = permissions,
                inviterName = currentProfile.displayName
            )
                .onSuccess {
                    emitMessage("Convite administrativo salvo para $cleanEmail!")
                    onSuccess(cleanEmail)
                }
                .onFailure { emitMessage(it.message ?: "Não foi possível enviar o convite.") }
        }
    }

    fun cancelAdminInvite(invite: AdminInvite) {
        viewModelScope.launch {
            repository.cancelAdminInvite(invite)
                .onSuccess { emitMessage("Convite para ${invite.email} cancelado.") }
                .onFailure { emitMessage(it.message ?: "Erro ao cancelar convite.") }
        }
    }

    fun acceptPendingInvite(invite: AdminInvite) {
        viewModelScope.launch {
            repository.acceptAdminInvite(invite, currentUser, currentProfile.avatarKey)
                .onSuccess { role ->
                    _currentAdminRole.value = role
                    _isAdmin.value = true
                    _pendingAdminInvite.value = null
                    _adminCheckState.value = AdminCheckState.AUTHORIZED
                    emitMessage("Convite aceito! Bem-vindo(a) à Equipe Administrativa Zuppy.")
                }
                .onFailure { emitMessage(it.message ?: "Não foi possível aceitar o convite.") }
        }
    }

    fun declinePendingInvite(invite: AdminInvite) {
        viewModelScope.launch {
            repository.declineAdminInvite(invite)
                .onSuccess {
                    _pendingAdminInvite.value = null
                    _adminCheckState.value = AdminCheckState.DENIED
                    emitMessage("Convite recusado.")
                }
                .onFailure { emitMessage(it.message ?: "Erro ao recusar convite.") }
        }
    }

    fun observeVerificationHistory(requestId: String, forAdmin: Boolean): Flow<List<VerificationHistoryEntry>> =
        if (forAdmin) {
            repository.observeVerificationHistoryForAdmin(requestId, currentUserId)
        } else {
            repository.observeVerificationHistory(requestId, currentUserId)
        }

    fun submitVerificationRequest(
        fullName: String,
        badgeType: String,
        category: String,
        justification: String,
        contactPhone: String,
        rawLinks: String,
        evidence: VerificationEvidenceDraft? = null,
        onSubmitted: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.submitVerificationRequest(
                author = currentProfile,
                fullName = fullName,
                badgeType = badgeType,
                category = category,
                justification = justification,
                contactPhone = contactPhone,
                rawLinks = rawLinks,
                evidence = evidence
            )
                .onSuccess {
                    emitMessage("Solicitação de selo enviada para análise!")
                    onSubmitted()
                }
                .onFailure { error ->
                    emitMessage(error.message ?: "Não foi possível enviar sua solicitação.")
                }
        }
    }

    fun resubmitVerificationInfo(
        request: VerificationRequest,
        responseText: String,
        contactPhone: String,
        rawLinks: String,
        evidence: VerificationEvidenceDraft? = null,
        onSubmitted: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.resubmitVerificationInfo(
                request = request,
                author = currentProfile,
                responseText = responseText,
                contactPhone = contactPhone,
                rawLinks = rawLinks,
                evidence = evidence
            )
                .onSuccess {
                    emitMessage("Informações enviadas! Sua solicitação voltou para análise.")
                    onSubmitted()
                }
                .onFailure { error ->
                    emitMessage(error.message ?: "Não foi possível reenviar as informações.")
                }
        }
    }

    fun loadVerificationEvidence(
        request: VerificationRequest,
        isAdminAccess: Boolean,
        onResult: (Result<VerificationEvidence?>) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.getVerificationEvidence(request, isAdminAccess = isAdminAccess)
            result.onFailure { emitMessage(it.message ?: "Sem permissão para acessar este documento.") }
            onResult(result)
        }
    }

    fun deleteVerificationEvidence(
        request: VerificationRequest,
        isAdminAction: Boolean,
        onDeleted: () -> Unit = {}
    ) {
        val role = _currentAdminRole.value?.role ?: if (isAdminAction) "ADMIN" else "USER"
        viewModelScope.launch {
            repository.deleteVerificationEvidence(
                request = request,
                actorProfile = currentProfile,
                actorRole = role,
                isAdminAction = isAdminAction
            )
                .onSuccess {
                    emitMessage("Documento comprobatório excluído com sucesso (LGPD).")
                    onDeleted()
                }
                .onFailure { emitMessage(it.message ?: "Erro ao excluir documento.") }
        }
    }

    fun adminReviewVerificationRequest(
        request: VerificationRequest,
        newStatus: String,
        grantedBadgeType: String,
        decisionReason: String,
        checklistKeys: List<String>,
        purgeEvidenceNow: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        val role = _currentAdminRole.value?.role ?: "ADMIN"
        viewModelScope.launch {
            repository.adminReviewVerificationRequest(
                request = request,
                reviewerProfile = currentProfile,
                reviewerRole = role,
                newStatus = newStatus,
                grantedBadgeType = grantedBadgeType,
                decisionReason = decisionReason,
                checklistKeys = checklistKeys,
                purgeEvidenceNow = purgeEvidenceNow
            )
                .onSuccess {
                    val msg = when (newStatus) {
                        "APPROVED" -> "${VerificationBadgeType.fromCode(grantedBadgeType).title} aprovado!"
                        "REJECTED" -> "Solicitação recusada e registrada."
                        "NEEDS_INFO" -> "Pedido de informações adicionais enviado."
                        else -> "Selo revogado com sucesso."
                    }
                    emitMessage(msg)
                    onSuccess()
                }
                .onFailure { error ->
                    emitMessage(error.message ?: "Erro ao registrar decisão.")
                }
        }
    }

    // --- Full Menu Settings, Collections, Favorites, Archive & Activity Actions ---

    fun updateSettings(feedbackMsg: String? = null, transform: (UserSettings) -> UserSettings) {
        val next = transform(currentSettings)
        viewModelScope.launch {
            repository.saveUserSettings(next)
                .onSuccess {
                    if (feedbackMsg != null) emitMessage(feedbackMsg)
                }
                .onFailure { err ->
                    emitMessage(err.message ?: "Não foi possível salvar a configuração.")
                }
        }
    }

    fun updateShowOnlineStatus(show: Boolean) {
        val next = currentSettings.copy(showOnlineStatus = show)
        viewModelScope.launch {
            val settingsRes = repository.saveUserSettings(next)
            val profileRes = repository.setOnlineStatus(show)
            if (settingsRes.isSuccess && profileRes.isSuccess) {
                emitMessage(
                    if (show) "Status online visível para outras pessoas."
                    else "Status online ocultado."
                )
            } else {
                val err = settingsRes.exceptionOrNull() ?: profileRes.exceptionOrNull()
                emitMessage(err?.message ?: "Não foi possível atualizar o status online.")
            }
        }
    }

    fun updatePresence(online: Boolean) {
        if (!_sessionActive.value) return
        val effectiveOnline = if (online) currentSettings.showOnlineStatus else false
        viewModelScope.launch(Dispatchers.IO) {
            repository.setOnlineStatusSafe(effectiveOnline, currentUserId)
        }
    }

    suspend fun markOfflineNow() {
        withTimeoutOrNull(1_500L) {
            repository.setOnlineStatusSafe(online = false, expectedUid = currentUserId)
        }
    }

    fun toggleFavoriteUser(targetUid: String) {
        val currentlyFav = targetUid in currentSettings.favoriteUserIds
        updateSettings(if (currentlyFav) "Removido dos favoritos." else "Adicionado aos favoritos!") { s ->
            val next = if (currentlyFav) s.favoriteUserIds.filterNot { it == targetUid }
            else (s.favoriteUserIds + targetUid).distinct().take(100)
            s.copy(favoriteUserIds = next)
        }
    }

    fun toggleHideStoryFrom(targetUid: String) {
        val hidden = targetUid in currentSettings.hideStoryFromUserIds
        updateSettings(if (hidden) "Stories visíveis novamente." else "Stories ocultados para esta conta.") { s ->
            val next = if (hidden) s.hideStoryFromUserIds.filterNot { it == targetUid }
            else (s.hideStoryFromUserIds + targetUid).distinct().take(50)
            s.copy(hideStoryFromUserIds = next)
        }
    }

    fun toggleSavedReel(reelId: String) {
        val saved = reelId in currentSettings.savedReelIds
        updateSettings(if (saved) "Vídeo removido dos salvos." else "Vídeo salvo!") { s ->
            val next = if (saved) s.savedReelIds.filterNot { it == reelId }
            else (s.savedReelIds + reelId).distinct().take(200)
            s.copy(savedReelIds = next)
        }
    }

    fun toggleArchivePost(postId: String) {
        val archived = postId in currentSettings.archivedPostIds
        updateSettings(if (archived) "Publicação restaurada ao perfil!" else "Publicação arquivada.") { s ->
            val next = if (archived) s.archivedPostIds.filterNot { it == postId }
            else (s.archivedPostIds + postId).distinct().take(200)
            s.copy(archivedPostIds = next)
        }
    }

    fun toggleArchiveStory(storyId: String) {
        val archived = storyId in currentSettings.archivedStoryIds
        updateSettings(if (archived) "Story restaurado!" else "Story arquivado.") { s ->
            val next = if (archived) s.archivedStoryIds.filterNot { it == storyId }
            else (s.archivedStoryIds + storyId).distinct().take(200)
            s.copy(archivedStoryIds = next)
        }
    }

    fun addSearchHistory(query: String) {
        val clean = query.trim().take(60)
        if (clean.isEmpty()) return
        updateSettings { s ->
            s.copy(searchHistory = (listOf(clean) + s.searchHistory.filterNot { it == clean }).take(50))
        }
    }

    fun clearSearchHistory() {
        updateSettings("Histórico de pesquisas limpo.") { it.copy(searchHistory = emptyList()) }
    }

    fun addVisitedLink(url: String) {
        val clean = url.trim().take(180)
        if (clean.isEmpty()) return
        updateSettings("Link registrado na sua atividade.") { s ->
            s.copy(visitedLinks = (listOf(clean) + s.visitedLinks.filterNot { it == clean }).take(50))
        }
    }

    fun createSavedCollection(name: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.createSavedCollection(name)
                .onSuccess {
                    emitMessage("Coleção \"$name\" criada!")
                    onSuccess()
                }
                .onFailure { emitMessage(it.message ?: "Erro ao criar coleção.") }
        }
    }

    fun deleteSavedCollection(collectionId: String) {
        viewModelScope.launch {
            repository.deleteSavedCollection(collectionId)
                .onSuccess { emitMessage("Coleção excluída.") }
        }
    }

    fun togglePostInCollection(collection: SavedCollection, postId: String) {
        viewModelScope.launch {
            val adding = postId !in collection.postIds
            repository.toggleItemInCollection(collection, postId = postId)
                .onSuccess {
                    emitMessage(if (adding) "Salvo em \"${collection.name}\"!" else "Removido de \"${collection.name}\".")
                }
        }
    }

    fun toggleReelInCollection(collection: SavedCollection, reelId: String) {
        viewModelScope.launch {
            val adding = reelId !in collection.reelIds
            repository.toggleItemInCollection(collection, reelId = reelId)
                .onSuccess {
                    emitMessage(if (adding) "Vídeo salvo em \"${collection.name}\"!" else "Vídeo removido de \"${collection.name}\".")
                }
        }
    }

    // --- Legal Documents & LGPD Actions ---

    fun selectLegalHistoryDoc(docId: String) {
        _selectedLegalHistoryDocId.value = docId
    }

    fun flushPendingSignupConsent(context: Context) {
        val repo = legalRepository ?: return
        val draft = LocalConsentDraftStore.read(context) ?: return
        if (!draft.termsAccepted && !draft.privacyAcknowledged) {
            LocalConsentDraftStore.clear(context)
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val docs = legalDocumentsState.value
            val terms = if (draft.termsAccepted) {
                (docs[LegalDocId.TERMS_OF_USE.id] ?: DefaultLegalDocuments.termsOfUse).copy(
                    version = draft.termsVersion,
                    versionNumber = draft.termsVersionNumber
                )
            } else null
            val privacy = if (draft.privacyAcknowledged) {
                (docs[LegalDocId.PRIVACY_POLICY.id] ?: DefaultLegalDocuments.privacyPolicy).copy(
                    version = draft.privacyVersion,
                    versionNumber = draft.privacyVersionNumber
                )
            } else null
            val optFlag = if (draft.optionalCommsConsent) true else null
            repo.recordAcceptances(
                user = currentUser,
                termsDoc = terms,
                privacyDoc = privacy,
                optionalCommunicationsGranted = optFlag,
                optionalDocVersion = privacy
            ).onSuccess {
                LocalConsentDraftStore.clear(context)
            }
        }
    }

    fun acceptPendingLegalDocuments(
        pendingDocs: List<LegalDocument>,
        termsAccepted: Boolean,
        privacyAcknowledged: Boolean,
        optionalConsent: Boolean,
        onResult: (Result<Unit>) -> Unit = {}
    ) {
        val repo = legalRepository ?: run {
            onResult(Result.failure(IllegalStateException("Serviço jurídico indisponível.")))
            return
        }
        val terms = pendingDocs.firstOrNull { it.effectiveId == LegalDocId.TERMS_OF_USE.id }
            ?.takeIf { termsAccepted }
        val privacy = pendingDocs.firstOrNull { it.effectiveId == LegalDocId.PRIVACY_POLICY.id }
            ?.takeIf { privacyAcknowledged }
        if (terms == null && privacy == null) {
            onResult(Result.failure(IllegalArgumentException("Marque os documentos obrigatórios para continuar.")))
            return
        }
        val privacyRef = legalDocumentsState.value[LegalDocId.PRIVACY_POLICY.id] ?: DefaultLegalDocuments.privacyPolicy
        viewModelScope.launch(Dispatchers.IO) {
            val res = withTimeoutOrNull(12_000L) {
                repo.recordAcceptances(
                    user = currentUser,
                    termsDoc = terms,
                    privacyDoc = privacy,
                    optionalCommunicationsGranted = if (optionalConsent) true else null,
                    optionalDocVersion = privacyRef
                )
            } ?: Result.failure(IllegalStateException("Tempo esgotado ao salvar aceite. Verifique sua conexão."))
            res.onSuccess {
                emitMessage("Aceite registrado com sucesso!")
            }.onFailure { err ->
                emitMessage(err.message ?: "Erro ao registrar aceite.")
            }
            onResult(res)
        }
    }

    fun publishLegalDocument(updated: LegalDocument, onSuccess: () -> Unit = {}) {
        val repo = legalRepository ?: return
        val prev = legalDocumentsState.value[updated.effectiveId]
        viewModelScope.launch(Dispatchers.IO) {
            repo.publishLegalDocumentUpdate(
                updated = updated,
                adminUser = currentUser,
                adminDisplayName = currentProfile.displayName,
                previousDoc = prev
            ).onSuccess {
                _selectedLegalHistoryDocId.value = updated.effectiveId
                emitMessage("${updated.title} v${updated.version} publicado com histórico preservado!")
                onSuccess()
            }.onFailure { err ->
                emitMessage(err.message ?: "Erro ao publicar documento.")
            }
        }
    }

    fun submitDataRequest(type: DataRequestType, details: String, onDone: () -> Unit = {}) {
        val repo = legalRepository ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.submitDataRequest(currentUser, type, details)
                .onSuccess {
                    emitMessage("Solicitação \"${type.title}\" registrada com sucesso!")
                    onDone()
                }
                .onFailure { err ->
                    emitMessage(err.message ?: "Erro ao registrar solicitação.")
                    onDone()
                }
        }
    }

    fun adminUpdateDataRequest(request: DataRequest, status: String, responseNote: String) {
        val repo = legalRepository ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.adminUpdateDataRequest(
                requestId = request.id,
                status = status,
                responseNote = responseNote,
                adminUser = currentUser,
                adminDisplayName = currentProfile.displayName
            ).onSuccess {
                emitMessage("Solicitação LGPD atualizada para $status.")
            }.onFailure { err ->
                emitMessage(err.message ?: "Erro ao atualizar solicitação.")
            }
        }
    }

    // --- Help Center Support Tickets & Live Chat Actions ---

    fun selectSupportTicket(ticket: SupportTicket?, asAdmin: Boolean) {
        _activeSupportSession.value = ticket?.let { it to asAdmin }
        if (ticket != null) {
            val shouldMark = (asAdmin && ticket.unreadByAdmin) || (!asAdmin && ticket.unreadByUser)
            if (shouldMark) {
                viewModelScope.launch(Dispatchers.IO) {
                    repository.markSupportTicketRead(ticket, asAdmin)
                }
            }
        }
    }

    fun markSupportTicketReadIfNeeded(ticket: SupportTicket, asAdmin: Boolean) {
        val shouldMark = (asAdmin && ticket.unreadByAdmin) || (!asAdmin && ticket.unreadByUser)
        if (!shouldMark) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.markSupportTicketRead(ticket, asAdmin)
        }
    }

    fun createSupportTicket(
        subject: String,
        category: String,
        firstMessage: String,
        attachmentDataUrl: String = "",
        onCreated: (SupportTicket) -> Unit = {}
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.createSupportTicket(
                user = currentProfile,
                subject = subject,
                category = category,
                firstMessage = firstMessage,
                attachmentDataUrl = attachmentDataUrl
            ).onSuccess { ticket ->
                _activeSupportSession.value = ticket to false
                emitMessage("Atendimento iniciado! Acompanhe as respostas por aqui.")
                onCreated(ticket)
            }.onFailure { err ->
                emitMessage(err.message ?: "Erro ao abrir atendimento.")
            }
        }
    }

    fun sendSupportMessage(
        ticket: SupportTicket,
        text: String,
        asAdmin: Boolean,
        attachmentDataUrl: String = ""
    ) {
        if (text.isBlank() && attachmentDataUrl.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.sendSupportMessage(
                ticket = ticket,
                sender = currentProfile,
                text = text,
                asAdmin = asAdmin,
                attachmentDataUrl = attachmentDataUrl
            ).onFailure { err ->
                emitMessage(err.message ?: "Erro ao enviar mensagem de suporte.")
            }
        }
    }

    fun updateSupportTicketStatus(ticket: SupportTicket, newStatus: String, asAdmin: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val adminName = currentUser.displayName ?: currentProfile.displayName
            repository.updateSupportTicketStatus(
                ticket = ticket,
                newStatus = newStatus,
                asAdmin = asAdmin,
                adminName = adminName
            ).onSuccess {
                emitMessage("Chamado marcado como ${supportStatusLabel(newStatus)}.")
            }.onFailure { err ->
                emitMessage(err.message ?: "Erro ao atualizar status do chamado.")
            }
        }
    }

    fun rateSupportTicket(ticket: SupportTicket, rating: Int, feedback: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.rateSupportTicket(
                ticket = ticket,
                rating = rating,
                feedback = feedback
            ).onSuccess {
                emitMessage("Obrigado pela sua avaliação!")
            }.onFailure { err ->
                emitMessage(err.message ?: "Não foi possível salvar sua avaliação.")
            }
        }
    }

    private val _onboardingCompletedLocally = MutableStateFlow(false)
    val onboardingCompletedLocally: StateFlow<Boolean> = _onboardingCompletedLocally.asStateFlow()

    suspend fun checkHandleAvailability(rawHandle: String): Boolean? =
        kotlinx.coroutines.withContext(Dispatchers.IO) {
            repository.isHandleAvailable(rawHandle, currentUserId).getOrNull()
        }

    fun completeProfileOnboarding(
        displayName: String,
        handle: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.completeProfileOnboarding(
                user = currentUser,
                displayName = displayName,
                rawHandle = handle
            ).onSuccess {
                _onboardingCompletedLocally.value = true
                emitMessage("Perfil criado! Bem-vindo à Zuppy!")
                kotlinx.coroutines.withContext(Dispatchers.Main) { onSuccess() }
            }.onFailure { err ->
                val message = err.message ?: "Não foi possível salvar seu nome de usuário."
                kotlinx.coroutines.withContext(Dispatchers.Main) { onError(message) }
            }
        }
    }

    // --- Creator Monetization (Zero-Trust Financial & Antifraud) ---

    val monetizationConfigState: StateFlow<MonetizationConfig> =
        (monetizationRepository?.observeConfig() ?: flowOf(MonetizationConfig()))
            .flowOn(Dispatchers.Default)
            .catch { emit(MonetizationConfig()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MonetizationConfig())

    val myMonetizationAccountState: StateFlow<CreatorMonetizationAccount?> =
        (monetizationRepository?.observeMyAccount(currentUserId) ?: flowOf(null))
            .flowOn(Dispatchers.Default)
            .catch { emit(null) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val myPayoutAccountState: StateFlow<CreatorPayoutAccount?> =
        (monetizationRepository?.observeMyPayoutAccount(currentUserId) ?: flowOf(null))
            .flowOn(Dispatchers.Default)
            .catch { emit(null) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val myMonetizationViewEventsState: StateFlow<List<MonetizationViewEvent>> =
        (monetizationRepository?.observeMyViewEvents(currentUserId) ?: flowOf(emptyList()))
            .flowOn(Dispatchers.Default)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val myPayoutRequestsState: StateFlow<List<PayoutRequest>> =
        (monetizationRepository?.observeMyPayoutRequests(currentUserId) ?: flowOf(emptyList()))
            .flowOn(Dispatchers.Default)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val myMonetizationAppealsState: StateFlow<List<MonetizationAppeal>> =
        (monetizationRepository?.observeMyAppeals(currentUserId) ?: flowOf(emptyList()))
            .flowOn(Dispatchers.Default)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val myEngagementRewardsState: StateFlow<List<EngagementRewardEvent>> =
        (monetizationRepository?.observeMyEngagementRewards(currentUserId) ?: flowOf(emptyList()))
            .flowOn(Dispatchers.Default)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val adminEngagementRewardsState: StateFlow<List<EngagementRewardEvent>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin || monetizationRepository == null) flowOf(emptyList())
            else monetizationRepository.observeAllEngagementRewardsForAdmin()
        }
            .flowOn(Dispatchers.Default)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val adminMonetizationAccountsState: StateFlow<List<CreatorMonetizationAccount>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin || monetizationRepository == null) flowOf(emptyList())
            else monetizationRepository.observeAllAccountsForAdmin()
        }
            .flowOn(Dispatchers.Default)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val adminPayoutRequestsState: StateFlow<List<PayoutRequest>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin || monetizationRepository == null) flowOf(emptyList())
            else monetizationRepository.observeAllPayoutRequestsForAdmin()
        }
            .flowOn(Dispatchers.Default)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val adminMonetizationAppealsState: StateFlow<List<MonetizationAppeal>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin || monetizationRepository == null) flowOf(emptyList())
            else monetizationRepository.observeAllAppealsForAdmin()
        }
            .flowOn(Dispatchers.Default)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val adminMonetizationViewEventsState: StateFlow<List<MonetizationViewEvent>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin || monetizationRepository == null) flowOf(emptyList())
            else monetizationRepository.observeAllViewEventsForAdmin()
        }
            .flowOn(Dispatchers.Default)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun computeMonetizationEligibility(
        profile: UserProfile,
        followersCount: Long,
        declaredAge: Int,
        originalContentConfirmed: Boolean,
        config: MonetizationConfig = monetizationConfigState.value
    ): MonetizationEligibilityCheck = MonetizationEligibilityCheck(
        followersOk = followersCount >= config.minFollowers,
        followersCurrent = followersCount,
        followersRequired = config.minFollowers,
        verifiedOk = profile.activeBadgeType() != null,
        ageOk = declaredAge >= config.minAgeYears,
        ageDeclared = declaredAge,
        ageRequired = config.minAgeYears,
        originalContentOk = originalContentConfirmed,
        noSevereViolationsOk = !profile.suspended && !profile.banned &&
            (myMonetizationAccountState.value?.severeViolationRecent != true)
    )

    fun submitMonetizationApplication(
        profile: UserProfile,
        followersCount: Long,
        declaredAge: Int,
        birthDateDeclared: String,
        identityConfirmed: Boolean,
        originalContentConfirmed: Boolean,
        onDone: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val repo = monetizationRepository ?: run {
            onDone(false, "Monetização indisponível no momento.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val result = repo.submitApplication(
                profile = profile,
                followersCount = followersCount,
                declaredAge = declaredAge,
                birthDateDeclared = birthDateDeclared,
                identityConfirmed = identityConfirmed,
                originalContentConfirmed = originalContentConfirmed,
                existingAccount = myMonetizationAccountState.value,
                config = monetizationConfigState.value
            )
            result.onSuccess {
                val msg = "Solicitação enviada! Nossa equipe analisará sua conta."
                emitMessage(msg)
                kotlinx.coroutines.withContext(Dispatchers.Main) { onDone(true, msg) }
            }.onFailure { err ->
                val msg = err.message ?: "Não foi possível enviar a solicitação."
                emitMessage(msg)
                kotlinx.coroutines.withContext(Dispatchers.Main) { onDone(false, msg) }
            }
        }
    }

    fun savePayoutAccount(
        accountHolderName: String,
        pixKeyType: String,
        pixKeyValue: String,
        bankName: String,
        bankBranch: String,
        bankAccountLast4: String,
        cpfLast4: String,
        identityConfirmed: Boolean,
        onDone: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val repo = monetizationRepository ?: run {
            onDone(false, "Monetização indisponível no momento.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val result = repo.savePayoutAccount(
                accountHolderName = accountHolderName,
                pixKeyType = pixKeyType,
                pixKeyValue = pixKeyValue,
                bankName = bankName,
                bankBranch = bankBranch,
                bankAccountLast4 = bankAccountLast4,
                cpfLast4 = cpfLast4,
                identityConfirmed = identityConfirmed,
                existingSummary = myMonetizationAccountState.value
            )
            result.onSuccess {
                val msg = "Dados de recebimento salvos com segurança!"
                emitMessage(msg)
                kotlinx.coroutines.withContext(Dispatchers.Main) { onDone(true, msg) }
            }.onFailure { err ->
                val msg = err.message ?: "Erro ao salvar conta de recebimento."
                emitMessage(msg)
                kotlinx.coroutines.withContext(Dispatchers.Main) { onDone(false, msg) }
            }
        }
    }

    fun recordZuppyVideoView(video: Reel, watchSeconds: Int) {
        val repo = monetizationRepository ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.recordVideoView(
                video = video,
                watchSeconds = watchSeconds,
                config = monetizationConfigState.value
            )
            if (video.authorId != currentUserId && watchSeconds >= monetizationConfigState.value.minWatchSeconds) {
                awardEngagementReward("WATCH", video.id, video.authorId)
            }
        }
    }

    fun requestMonetizationWithdrawal(
        amountCents: Long,
        onDone: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val repo = monetizationRepository ?: run {
            onDone(false, "Monetização indisponível no momento.")
            return
        }
        val account = myMonetizationAccountState.value ?: run {
            val msg = "Conta de monetização não encontrada."
            emitMessage(msg)
            onDone(false, msg)
            return
        }
        val payoutAccount = myPayoutAccountState.value ?: run {
            val msg = "Cadastre sua chave Pix ou conta bancária antes de solicitar saque."
            emitMessage(msg)
            onDone(false, msg)
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val result = repo.requestWithdrawal(
                account = account,
                payoutAccount = payoutAccount,
                amountCents = amountCents,
                config = monetizationConfigState.value
            )
            result.onSuccess {
                val msg = "Saque de ${MonetizationFormatting.formatCentsBrl(amountCents)} solicitado!"
                emitMessage(msg)
                kotlinx.coroutines.withContext(Dispatchers.Main) { onDone(true, msg) }
            }.onFailure { err ->
                val msg = err.message ?: "Não foi possível solicitar o saque."
                emitMessage(msg)
                kotlinx.coroutines.withContext(Dispatchers.Main) { onDone(false, msg) }
            }
        }
    }

    fun submitMonetizationAppeal(
        message: String,
        onDone: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val repo = monetizationRepository ?: run {
            onDone(false, "Monetização indisponível no momento.")
            return
        }
        val account = myMonetizationAccountState.value ?: run {
            val msg = "Conta de monetização não encontrada."
            emitMessage(msg)
            onDone(false, msg)
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val result = repo.submitAppeal(account, message)
            result.onSuccess {
                val msg = "Recurso enviado para análise da equipe."
                emitMessage(msg)
                kotlinx.coroutines.withContext(Dispatchers.Main) { onDone(true, msg) }
            }.onFailure { err ->
                val msg = err.message ?: "Erro ao enviar recurso."
                emitMessage(msg)
                kotlinx.coroutines.withContext(Dispatchers.Main) { onDone(false, msg) }
            }
        }
    }

    fun adminSaveMonetizationConfig(config: MonetizationConfig) {
        val repo = monetizationRepository ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.adminSaveConfig(currentProfile, config)
                .onSuccess { emitMessage("Regras de monetização atualizadas!") }
                .onFailure { emitMessage(it.message ?: "Erro ao salvar regras de monetização.") }
        }
    }

    fun adminUpdateCreatorMonetizationStatus(
        account: CreatorMonetizationAccount,
        newStatus: String,
        reason: String
    ) {
        val repo = monetizationRepository ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.adminUpdateCreatorStatus(currentProfile, account, newStatus, reason)
                .onSuccess {
                    emitMessage("Conta de @${account.handle.ifBlank { account.displayName }} marcada como ${MonetizationFormatting.statusLabel(newStatus)}.")
                }
                .onFailure { emitMessage(it.message ?: "Erro ao atualizar status da monetização.") }
        }
    }

    fun adminSyncCreatorMonetizationMetrics(account: CreatorMonetizationAccount) {
        val repo = monetizationRepository ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.adminSyncAuditedMetrics(
                account = account,
                allEvents = adminMonetizationViewEventsState.value,
                allPayouts = adminPayoutRequestsState.value,
                config = monetizationConfigState.value
            ).onSuccess {
                emitMessage("Métricas e antifraude recalculados para @${account.handle.ifBlank { account.displayName }}.")
            }.onFailure {
                emitMessage(it.message ?: "Erro ao recalcular métricas.")
            }
        }
    }

    fun adminProcessPayoutRequest(
        request: PayoutRequest,
        newStatus: String,
        note: String,
        receiptRef: String
    ) {
        val repo = monetizationRepository ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.adminProcessPayoutRequest(currentProfile, request, newStatus, note, receiptRef)
                .onSuccess {
                    val account = adminMonetizationAccountsState.value.firstOrNull { it.userId == request.creatorId }
                    if (account != null) {
                        val updatedPayouts = adminPayoutRequestsState.value.map {
                            if (it.id == request.id) it.copy(status = newStatus) else it
                        }
                        repo.adminSyncAuditedMetrics(
                            account = account,
                            allEvents = adminMonetizationViewEventsState.value,
                            allPayouts = updatedPayouts,
                            config = monetizationConfigState.value
                        )
                    }
                    emitMessage("Saque marcado como ${MonetizationFormatting.statusLabel(newStatus)}.")
                }
                .onFailure { emitMessage(it.message ?: "Erro ao processar saque.") }
        }
    }

    fun adminReviewMonetizationAppeal(
        appeal: MonetizationAppeal,
        approve: Boolean,
        response: String
    ) {
        val repo = monetizationRepository ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.adminReviewAppeal(currentProfile, appeal, approve, response)
                .onSuccess {
                    emitMessage(if (approve) "Recurso aprovado e monetização reativada." else "Recurso recusado.")
                }
                .onFailure { emitMessage(it.message ?: "Erro ao revisar recurso.") }
        }
    }

    // --- Paid Features: Zuppy Premium, Coins, Gifts, Creator Subs, Ads, Promotions, Receipts, Monthly Pool ---

    val paidEconomyConfigState: StateFlow<PaidEconomyConfig> =
        (paidRepository?.observeEconomyConfig() ?: flowOf(PaidEconomyConfig()))
            .flowOn(Dispatchers.Default)
            .catch { emit(PaidEconomyConfig()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PaidEconomyConfig())

    val myPremiumState: StateFlow<UserPremiumSubscription?> =
        (paidRepository?.observeMyPremium(currentUserId) ?: flowOf(null))
            .flowOn(Dispatchers.Default)
            .catch { emit(null) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val myWalletState: StateFlow<UserWallet?> =
        (paidRepository?.observeMyWallet(currentUserId) ?: flowOf(null))
            .flowOn(Dispatchers.Default)
            .catch { emit(null) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val myReceiptsState: StateFlow<List<PurchaseReceipt>> =
        (paidRepository?.observeMyReceipts(currentUserId) ?: flowOf(emptyList()))
            .flowOn(Dispatchers.Default)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val myCreatorSubscriptionsState: StateFlow<List<CreatorSubscription>> =
        (paidRepository?.observeMyCreatorSubscriptions(currentUserId) ?: flowOf(emptyList()))
            .flowOn(Dispatchers.Default)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val myReceivedGiftsState: StateFlow<List<GiftTransaction>> =
        (paidRepository?.observeMyReceivedGifts(currentUserId) ?: flowOf(emptyList()))
            .flowOn(Dispatchers.Default)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val sponsoredAdsState: StateFlow<List<SponsoredAd>> =
        (paidRepository?.observeActiveSponsoredAds() ?: flowOf(emptyList()))
            .flowOn(Dispatchers.Default)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val latestCreatorPoolState: StateFlow<CreatorPoolSnapshot?> =
        (paidRepository?.observeLatestCreatorPool() ?: flowOf(null))
            .flowOn(Dispatchers.Default)
            .catch { emit(null) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val adminReceiptsState: StateFlow<List<PurchaseReceipt>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin || paidRepository == null) flowOf(emptyList())
            else paidRepository.observeAllReceiptsForAdmin()
        }
            .flowOn(Dispatchers.Default)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val adminPromotionOrdersState: StateFlow<List<PostPromotionOrder>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin || paidRepository == null) flowOf(emptyList())
            else paidRepository.observeAllPromotionOrdersForAdmin()
        }
            .flowOn(Dispatchers.Default)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val adminPremiumSubsState: StateFlow<List<UserPremiumSubscription>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin || paidRepository == null) flowOf(emptyList())
            else paidRepository.observeAllPremiumSubsForAdmin()
        }
            .flowOn(Dispatchers.Default)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val adminGiftsState: StateFlow<List<GiftTransaction>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin || paidRepository == null) flowOf(emptyList())
            else paidRepository.observeAllGiftsForAdmin()
        }
            .flowOn(Dispatchers.Default)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val adminCreatorSubsState: StateFlow<List<CreatorSubscription>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin || paidRepository == null) flowOf(emptyList())
            else paidRepository.observeAllCreatorSubsForAdmin()
        }
            .flowOn(Dispatchers.Default)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val trackedAdImpressions = mutableSetOf<String>()

    fun subscribeZuppyPremium(parentalPin: String? = null, onDone: (Boolean) -> Unit = {}) {
        val repo = paidRepository ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.subscribePremium(currentProfile, paidEconomyConfigState.value, myWalletState.value, parentalPin)
                .onSuccess {
                    emitMessage("Zuppy Premium ativado! Recibo disponível no histórico.")
                    kotlinx.coroutines.withContext(Dispatchers.Main) { onDone(true) }
                }
                .onFailure {
                    emitMessage(it.message ?: "Não foi possível ativar o Zuppy Premium.")
                    kotlinx.coroutines.withContext(Dispatchers.Main) { onDone(false) }
                }
        }
    }

    fun updatePremiumPersonalization(
        selectedTheme: String,
        selectedAppIcon: String,
        profileAccentHex: String,
        profileTagline: String
    ) {
        val repo = paidRepository ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.updatePremiumPersonalization(selectedTheme, selectedAppIcon, profileAccentHex, profileTagline)
                .onSuccess { emitMessage("Personalização Premium salva!") }
                .onFailure { emitMessage(it.message ?: "Erro ao salvar personalização.") }
        }
    }

    fun cancelZuppyPremium() {
        val repo = paidRepository ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.cancelPremiumSubscription()
                .onSuccess { emitMessage("Assinatura Zuppy Premium cancelada sem cobranças futuras.") }
                .onFailure { emitMessage(it.message ?: "Erro ao cancelar assinatura.") }
        }
    }

    fun buyZuppyCoins(
        coins: Long,
        priceCents: Long,
        packName: String,
        parentalPin: String? = null,
        onDone: (Boolean) -> Unit = {}
    ) {
        val repo = paidRepository ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.buyCoinPack(currentProfile, myWalletState.value, coins, priceCents, packName, parentalPin)
                .onSuccess {
                    emitMessage("+$coins moedas adicionadas! Recibo registrado.")
                    kotlinx.coroutines.withContext(Dispatchers.Main) { onDone(true) }
                }
                .onFailure {
                    emitMessage(it.message ?: "Erro ao adquirir moedas.")
                    kotlinx.coroutines.withContext(Dispatchers.Main) { onDone(false) }
                }
        }
    }

    fun sendVirtualGift(
        recipientId: String,
        recipientName: String,
        targetType: String,
        targetId: String,
        gift: VirtualGiftItem,
        onDone: (Boolean) -> Unit = {}
    ) {
        val repo = paidRepository ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.sendVirtualGift(
                sender = currentProfile,
                senderWallet = myWalletState.value,
                recipientId = recipientId,
                recipientName = recipientName,
                targetType = targetType,
                targetId = targetId,
                gift = gift,
                config = paidEconomyConfigState.value
            ).onSuccess {
                emitMessage("${gift.emoji} Presente enviado para $recipientName!")
                kotlinx.coroutines.withContext(Dispatchers.Main) { onDone(true) }
            }.onFailure {
                emitMessage(it.message ?: "Não foi possível enviar o presente.")
                kotlinx.coroutines.withContext(Dispatchers.Main) { onDone(false) }
            }
        }
    }

    fun subscribeToCreator(creator: UserProfile, parentalPin: String? = null, onDone: (Boolean) -> Unit = {}) {
        val repo = paidRepository ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.subscribeToCreator(
                subscriber = currentProfile,
                wallet = myWalletState.value,
                creator = creator,
                config = paidEconomyConfigState.value,
                parentalPin = parentalPin
            ).onSuccess {
                emitMessage("Você entrou no Clube de @${creator.handle.ifBlank { creator.displayName }}!")
                kotlinx.coroutines.withContext(Dispatchers.Main) { onDone(true) }
            }.onFailure {
                emitMessage(it.message ?: "Não foi possível assinar este criador.")
                kotlinx.coroutines.withContext(Dispatchers.Main) { onDone(false) }
            }
        }
    }

    fun cancelCreatorSub(subId: String) {
        val repo = paidRepository ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.cancelCreatorSubscription(subId)
                .onSuccess { emitMessage("Assinatura de criador cancelada.") }
                .onFailure { emitMessage(it.message ?: "Erro ao cancelar assinatura.") }
        }
    }

    fun submitPaidPromotionOrder(
        post: Post,
        label: String,
        objective: String,
        accountType: String,
        durationHours: Int,
        parentalPin: String? = null,
        onDone: (Boolean) -> Unit = {}
    ) {
        val repo = paidRepository ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.createPostPromotionOrder(
                owner = currentProfile,
                wallet = myWalletState.value,
                post = post,
                label = label,
                objective = objective,
                accountType = accountType,
                durationHours = durationHours,
                config = paidEconomyConfigState.value,
                parentalPin = parentalPin
            ).onSuccess {
                emitMessage("Promoção enviada para revisão da equipe! Recibo gerado.")
                kotlinx.coroutines.withContext(Dispatchers.Main) { onDone(true) }
            }.onFailure {
                emitMessage(it.message ?: "Não foi possível promover a publicação.")
                kotlinx.coroutines.withContext(Dispatchers.Main) { onDone(false) }
            }
        }
    }

    fun saveParentalControls(
        enabled: Boolean,
        newPin: String?,
        monthlyLimitCents: Long,
        blockMinorPurchases: Boolean
    ) {
        val repo = paidRepository ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.saveParentalControls(myWalletState.value, enabled, newPin, monthlyLimitCents, blockMinorPurchases)
                .onSuccess { emitMessage("Controle parental salvo com segurança!") }
                .onFailure { emitMessage(it.message ?: "Erro ao salvar controle parental.") }
        }
    }

    fun requestPurchaseRefund(receipt: PurchaseReceipt, reason: String) {
        val repo = paidRepository ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.requestRefund(receipt, reason)
                .onSuccess { emitMessage("Pedido de reembolso enviado para análise.") }
                .onFailure { emitMessage(it.message ?: "Erro ao solicitar reembolso.") }
        }
    }

    fun trackAdImpression(adId: String) {
        if (adId.isBlank() || !trackedAdImpressions.add(adId)) return
        val repo = paidRepository ?: return
        viewModelScope.launch(Dispatchers.IO) { repo.recordAdImpression(adId) }
    }

    fun trackAdClick(adId: String) {
        if (adId.isBlank()) return
        val repo = paidRepository ?: return
        viewModelScope.launch(Dispatchers.IO) { repo.recordAdClick(adId) }
    }

    // --- Admin Paid Economy Actions ---

    fun adminSaveEconomyConfig(config: PaidEconomyConfig) {
        val repo = paidRepository ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.adminSaveEconomyConfig(currentProfile, config)
                .onSuccess { emitMessage("Preços e regras da economia Zuppy salvos!") }
                .onFailure { emitMessage(it.message ?: "Erro ao salvar configurações.") }
        }
    }

    fun adminSaveSponsoredAd(ad: SponsoredAd) {
        val repo = paidRepository ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.adminSaveSponsoredAd(currentProfile, ad)
                .onSuccess { emitMessage("Anúncio salvo com sucesso!") }
                .onFailure { emitMessage(it.message ?: "Erro ao salvar anúncio.") }
        }
    }

    fun adminToggleAdStatus(adId: String, newStatus: String) {
        val repo = paidRepository ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.adminToggleAdStatus(adId, newStatus)
                .onSuccess { emitMessage("Anúncio atualizado para ${PaidFormatting.receiptStatusLabel(newStatus)}.") }
                .onFailure { emitMessage(it.message ?: "Erro ao atualizar anúncio.") }
        }
    }

    fun adminDeleteAd(adId: String) {
        val repo = paidRepository ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.adminDeleteAd(adId)
                .onSuccess { emitMessage("Anúncio removido.") }
                .onFailure { emitMessage(it.message ?: "Erro ao remover anúncio.") }
        }
    }

    fun adminProcessRefund(receipt: PurchaseReceipt, approve: Boolean, note: String) {
        val repo = paidRepository ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.adminProcessRefund(receipt, approve, note)
                .onSuccess { emitMessage(if (approve) "Reembolso aprovado." else "Reembolso recusado.") }
                .onFailure { emitMessage(it.message ?: "Erro ao processar reembolso.") }
        }
    }

    fun adminUpdatePromotionOrderStatus(orderId: String, newStatus: String, note: String) {
        val repo = paidRepository ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.adminUpdatePromotionOrderStatus(orderId, newStatus, note)
                .onSuccess { emitMessage("Promoção atualizada para ${PaidFormatting.receiptStatusLabel(newStatus)}.") }
                .onFailure { emitMessage(it.message ?: "Erro ao atualizar promoção.") }
        }
    }

    fun adminPublishMonthlyCreatorPool(
        monthKey: String,
        grossRevenueCents: Long,
        revenueSharePercent: Int,
        bonusCents: Long,
        totalQualifiedViews: Long
    ) {
        val repo = paidRepository ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.adminPublishMonthlyCreatorPool(
                admin = currentProfile,
                monthKey = monthKey,
                grossRevenueCents = grossRevenueCents,
                revenueSharePercent = revenueSharePercent,
                bonusCents = bonusCents,
                totalQualifiedViews = totalQualifiedViews
            ).onSuccess {
                emitMessage("Fundo mensal ($monthKey) atualizado!")
            }.onFailure {
                emitMessage(it.message ?: "Erro ao atualizar fundo mensal.")
            }
        }
    }

    // --- Zupi IA (Firebase AI Logic + App Check + human-in-the-loop controls) ---

    val aiConfigState: StateFlow<AiPlatformConfig> =
        (aiRepository?.observeAiConfig() ?: flowOf(AiPlatformConfig()))
            .flowOn(Dispatchers.IO)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AiPlatformConfig())

    val myAiPrivacyState: StateFlow<UserAiPrivacySettings> =
        (aiRepository?.observeMyAiPrivacy() ?: flowOf(UserAiPrivacySettings(userId = currentUserId)))
            .flowOn(Dispatchers.IO)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserAiPrivacySettings(userId = currentUserId))

    val myAiSupportTicketsState: StateFlow<List<AiSupportTicket>> =
        (aiRepository?.observeSupportTickets(isAdmin = false) ?: flowOf(emptyList()))
            .flowOn(Dispatchers.IO)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adminAiDecisionLogsState: StateFlow<List<AiDecisionLog>> = isAdmin
        .flatMapLatest { admin ->
            if (!admin || aiRepository == null) flowOf(emptyList())
            else aiRepository.observeDecisionLogs()
        }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adminAiModerationFlagsState: StateFlow<List<AiModerationFlag>> = isAdmin
        .flatMapLatest { admin ->
            if (!admin || aiRepository == null) flowOf(emptyList())
            else aiRepository.observeModerationFlags()
        }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adminAiSupportTicketsState: StateFlow<List<AiSupportTicket>> = isAdmin
        .flatMapLatest { admin ->
            if (!admin || aiRepository == null) flowOf(emptyList())
            else aiRepository.observeSupportTickets(isAdmin = true)
        }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun zupiGenerateCreative(
        kind: ZupiCreativeKind,
        topic: String,
        tone: String,
        onResult: (Result<ZupiCreativeDraft>) -> Unit
    ) {
        val repo = aiRepository ?: run {
            onResult(Result.failure(IllegalStateException("Zupi IA indisponível no momento.")))
            return
        }
        viewModelScope.launch {
            val res = repo.generateCreative(
                config = aiConfigState.value,
                privacy = myAiPrivacyState.value,
                kind = kind,
                topic = topic,
                tone = tone,
                userHandle = currentProfile.handle
            )
            onResult(res)
        }
    }

    fun askZupiSupport(
        question: String,
        history: List<Pair<String, String>>,
        onResult: (Result<AiSupportReply>) -> Unit
    ) {
        val repo = aiRepository ?: run {
            onResult(Result.failure(IllegalStateException("Suporte inteligente indisponível.")))
            return
        }
        viewModelScope.launch {
            val res = repo.askSupport(
                config = aiConfigState.value,
                privacy = myAiPrivacyState.value,
                question = question,
                history = history,
                userHandle = currentProfile.handle
            )
            onResult(res)
        }
    }

    fun escalateAiSupportToHuman(
        question: String,
        aiDraftReply: String,
        reason: String,
        onResult: (Result<Unit>) -> Unit
    ) {
        val repo = aiRepository ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val res = repo.escalateSupportToHuman(
                userName = currentProfile.displayName,
                userHandle = currentProfile.handle,
                question = question,
                aiDraftReply = aiDraftReply,
                reason = reason
            )
            viewModelScope.launch(Dispatchers.Main) { onResult(res) }
        }
    }

    fun translateTextWithAi(
        originalText: String,
        targetLanguage: String? = null,
        onResult: (Result<AiTextResult>) -> Unit
    ) {
        val repo = aiRepository ?: run {
            onResult(Result.failure(IllegalStateException("Tradução IA indisponível.")))
            return
        }
        val lang = targetLanguage ?: myAiPrivacyState.value.preferredLanguage.ifBlank { "Português" }
        viewModelScope.launch {
            val res = repo.translateText(
                config = aiConfigState.value,
                privacy = myAiPrivacyState.value,
                originalText = originalText,
                targetLanguage = lang,
                userHandle = currentProfile.handle
            )
            onResult(res)
        }
    }

    fun describePhotoWithAi(
        bitmap: Bitmap,
        extraContext: String,
        onResult: (Result<AiTextResult>) -> Unit
    ) {
        val repo = aiRepository ?: run {
            onResult(Result.failure(IllegalStateException("Descrição de fotos indisponível.")))
            return
        }
        viewModelScope.launch {
            val res = repo.describePhoto(
                config = aiConfigState.value,
                privacy = myAiPrivacyState.value,
                bitmap = bitmap,
                extraContext = extraContext,
                userHandle = currentProfile.handle
            )
            onResult(res)
        }
    }

    fun generateVideoCaptionsWithAi(
        contextText: String,
        musicInfo: String,
        coverBitmap: Bitmap?,
        onResult: (Result<AiTextResult>) -> Unit
    ) {
        val repo = aiRepository ?: run {
            onResult(Result.failure(IllegalStateException("Legendas automáticas indisponíveis.")))
            return
        }
        viewModelScope.launch {
            val res = repo.generateVideoCaptions(
                config = aiConfigState.value,
                privacy = myAiPrivacyState.value,
                contextText = contextText,
                musicInfo = musicInfo,
                coverBitmap = coverBitmap,
                userHandle = currentProfile.handle
            )
            onResult(res)
        }
    }

    fun scanContentForHumanReview(
        contentType: String,
        contentId: String,
        authorId: String,
        authorHandle: String,
        textToAnalyze: String,
        onResult: (Result<AiModerationResult>) -> Unit
    ) {
        val repo = aiRepository ?: return
        viewModelScope.launch {
            val res = repo.scanAndFlagForHumanReview(
                config = aiConfigState.value,
                privacy = myAiPrivacyState.value,
                contentType = contentType,
                contentId = contentId,
                authorId = authorId,
                authorHandle = authorHandle,
                textToAnalyze = textToAnalyze,
                userHandle = currentProfile.handle
            )
            onResult(res)
        }
    }

    fun saveAiPrivacy(
        allowPrivateMessagesTraining: Boolean,
        allowAiSuggestionsLabel: Boolean,
        preferredLanguage: String
    ) {
        val repo = aiRepository ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.savePrivacySettings(allowPrivateMessagesTraining, allowAiSuggestionsLabel, preferredLanguage)
                .onSuccess { emitMessage("Preferências de privacidade de IA salvas!") }
                .onFailure { emitMessage(it.message ?: "Erro ao salvar preferências.") }
        }
    }

    fun adminSaveAiConfig(config: AiPlatformConfig) {
        val repo = aiRepository ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.adminSaveAiConfig(config, currentProfile.displayName)
                .onSuccess { emitMessage("Configurações de IA atualizadas!") }
                .onFailure { emitMessage(it.message ?: "Erro ao salvar configurações de IA.") }
        }
    }

    fun adminReviewAiFlag(flagId: String, status: String, notes: String) {
        val repo = aiRepository ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.adminReviewModerationFlag(flagId, status, notes, currentProfile.displayName)
                .onSuccess { emitMessage("Revisão humana registrada.") }
                .onFailure { emitMessage(it.message ?: "Erro ao revisar sinalização.") }
        }
    }

    fun adminReplyAiSupportTicket(ticketId: String, reply: String, status: String) {
        val repo = aiRepository ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.adminReplySupportTicket(ticketId, reply, status, currentProfile.displayName)
                .onSuccess { emitMessage("Resposta salva no chamado!") }
                .onFailure { emitMessage(it.message ?: "Erro ao responder chamado.") }
        }
    }

    private companion object {
        const val TAG = "ZuppyVM"
    }
}
