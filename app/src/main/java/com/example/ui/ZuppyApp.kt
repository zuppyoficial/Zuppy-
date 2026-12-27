package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Poll
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwitchAccount
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.RecentAccountsStore
import com.example.auth.SavedAccountEntry
import com.example.auth.signOutUser
import com.example.auth.switchToGoogleAccount
import com.example.data.AppNotification
import com.example.data.BrandIconStore
import com.example.data.DefaultLegalDocuments
import com.example.data.LegalDocument
import com.example.data.LegalPolicyRules
import com.example.data.LegalRepository
import com.example.ai.ZupiAiRepository
import com.example.data.MonetizationRepository
import com.example.data.PaidFeaturesRepository
import com.example.data.Story
import com.example.data.UiState
import com.example.data.ZuppyRepository
import com.example.data.isCurrentlyOnline
import com.example.ui.components.AccountSwitcherSheet
import com.example.ui.components.LiveNotificationBanner
import com.example.ui.components.PostViewerDialog
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.ZuppyAvatar
import com.example.ui.components.ZuppyWordmark
import com.example.ui.components.rememberPresenceNowMs
import com.example.data.buildVerifiedBadgeMap
import com.example.data.normalizeUsernameHandle
import com.example.ui.screens.AccountRestrictedScreen
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.LegalDocumentScreen
import com.example.ui.screens.LegalReacceptanceDialog
import com.example.ui.screens.BrandIconPickerSheet
import com.example.ui.screens.CommentsSheet
import com.example.ui.screens.CommentsSheet
import com.example.ui.screens.CreateContentSheet
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.MonetizationScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnboardingProfileScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.PollsDebatesScreen
import com.example.ui.screens.StoryViewerDialog
import com.example.ui.screens.VerificationStationScreen
import com.example.ui.screens.WalletStatementScreen
import com.example.ui.screens.ZupiAssistantScreen
import com.example.ui.screens.ZuppyPremiumScreen
import com.example.ui.screens.menu.ZuppyMenuScreen
import com.example.ui.theme.ZuppyAmber
import com.example.ui.theme.ZuppyBlueGray
import com.example.ui.theme.ZuppyBrandBrush
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyDarkBg
import com.example.ui.theme.ZuppyMint
import com.example.ui.theme.ZuppyNeonBlue
import com.example.ui.theme.ZuppyPink
import com.example.ui.theme.ZuppyViolet
import com.example.ui.theme.ZuppyVioletSoft
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class ZuppyDest(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    FEED("Início", Icons.Rounded.Home, Icons.Outlined.Home, "nav_feed"),
    DISCOVER("Explorar", Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_discover"),
    POLLS("Enquetes", Icons.Rounded.Poll, Icons.Outlined.Poll, "nav_polls"),
    MESSAGES("Mensagens", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_messages"),
    PROFILE("Perfil", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
}

@Composable
fun ZuppyApp() {
    val context = LocalContext.current
    var bootstrapReady by remember { mutableStateOf(false) }
    var firebaseAuth by remember { mutableStateOf<FirebaseAuth?>(null) }
    var firestoreDb by remember { mutableStateOf<FirebaseFirestore?>(null) }
    var currentUser by remember { mutableStateOf<FirebaseUser?>(null) }

    // Bootstrap BrandIconStore, Firebase Auth, and Firestore off the main thread
    // so Frame 1 commits immediately without triggering SurfaceSyncGroup timeouts.
    LaunchedEffect(context) {
        val dbId = context.getString(R.string.firestore_database_id)
        val (auth, db, user) = withContext(Dispatchers.IO) {
            BrandIconStore.init(context)
            val resolvedAuth = Firebase.auth
            val resolvedDb = FirebaseFirestore.getInstance(dbId)
            Triple(resolvedAuth, resolvedDb, resolvedAuth.currentUser)
        }
        firebaseAuth = auth
        firestoreDb = db
        currentUser = user
        bootstrapReady = true
    }

    DisposableEffect(firebaseAuth) {
        val auth = firebaseAuth ?: return@DisposableEffect onDispose {}
        val listener = FirebaseAuth.AuthStateListener { a ->
            currentUser = a.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    if (!bootstrapReady || firebaseAuth == null || firestoreDb == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Zuppy",
                style = MaterialTheme.typography.displayMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.secondary
                )
            )
        }
        return
    }

    val user = currentUser
    val db = firestoreDb!!
    val auth = firebaseAuth!!
    if (user == null) {
        var publicLegalDocs by remember { mutableStateOf(DefaultLegalDocuments.defaultMap()) }
        LaunchedEffect(db, auth) {
            runCatching {
                val repo = LegalRepository(db, auth)
                repo.observeLegalDocuments()
                    .flowOn(Dispatchers.IO)
                    .collect { docs ->
                        publicLegalDocs = docs
                    }
            }
        }
        AuthScreen(
            legalDocuments = publicLegalDocs,
            onAuthSuccess = { currentUser = auth.currentUser }
        )
    } else {
        key(user.uid) {
            ZuppyAuthenticatedShell(user = user, db = db, auth = auth)
        }
    }
}

@Composable
private fun ZuppyAuthenticatedShell(
    user: FirebaseUser,
    db: FirebaseFirestore,
    auth: FirebaseAuth
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val credentialManager = remember(context) { lazy { CredentialManager.create(context) } }

    val vm: ZuppyViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                ZuppyViewModel(ZuppyRepository(db), user, LegalRepository(db, auth), MonetizationRepository(auth, db), PaidFeaturesRepository(auth, db), ZupiAiRepository(auth, db))
            }
        }
    )

    DisposableEffect(vm) {
        vm.setSessionActive(true)
        onDispose { vm.setSessionActive(false) }
    }

    LaunchedEffect(vm) {
        vm.flushPendingSignupConsent(context)
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(vm) {
        vm.feedback.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val usersState by vm.usersState.collectAsStateWithLifecycle()
    val notificationsState by vm.notificationsState.collectAsStateWithLifecycle()
    val chatsState by vm.chatsState.collectAsStateWithLifecycle()
    val activeChat by vm.activeChat.collectAsStateWithLifecycle()
    val selectedProfileUid by vm.selectedProfileUid.collectAsStateWithLifecycle()
    val userSettingsState by vm.userSettingsState.collectAsStateWithLifecycle()
    val isAdmin by vm.isAdmin.collectAsStateWithLifecycle()
    val pendingAdminInvite by vm.pendingAdminInvite.collectAsStateWithLifecycle()
    val canSeeAdmin = isAdmin || pendingAdminInvite != null
    val legalDocuments by vm.legalDocumentsState.collectAsStateWithLifecycle()
    val userAcceptancesState by vm.userAcceptancesState.collectAsStateWithLifecycle()
    var previewReacceptanceDoc by remember { mutableStateOf<LegalDocument?>(null) }

    val pendingReacceptanceDocs = remember(legalDocuments, userAcceptancesState) {
        val loaded = (userAcceptancesState as? UiState.Success)?.data ?: return@remember emptyList()
        LegalPolicyRules.documentsRequiringReacceptance(legalDocuments, loaded)
    }

    LaunchedEffect(userSettingsState) {
        val loaded = (userSettingsState as? UiState.Success)?.data ?: return@LaunchedEffect
        BrandIconStore.setDarkTheme(context, loaded.themeMode != "LIGHT")
    }

    val myDoc = (usersState as? UiState.Success)?.data?.firstOrNull { it.uid == user.uid }
    val myProfile = myDoc ?: vm.currentProfile
    val onboardingDoneLocally by vm.onboardingCompletedLocally.collectAsStateWithLifecycle()
    val myAppealsState by vm.myModerationAppealsState.collectAsStateWithLifecycle()
    val myAppeals = (myAppealsState as? UiState.Success)?.data.orEmpty()
    val isRestrictedAccount = (myProfile.suspended || myProfile.banned) && !vm.isPrincipalAdminAccount
    val myShowOnline = (userSettingsState as? UiState.Success)?.data?.showOnlineStatus ?: true
    val presenceNowMs = rememberPresenceNowMs()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, vm, isRestrictedAccount) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> if (!isRestrictedAccount) vm.updatePresence(true) else vm.updatePresence(false)
                Lifecycle.Event.ON_STOP -> vm.updatePresence(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(vm, lifecycleOwner, myShowOnline, isRestrictedAccount) {
        if (isRestrictedAccount) {
            vm.updatePresence(false)
            return@LaunchedEffect
        }
        while (true) {
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                vm.updatePresence(myShowOnline)
            }
            delay(90_000L)
        }
    }

    val allNotifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val unreadNotifsList = remember(allNotifications) { allNotifications.filter { !it.read } }
    val unreadNotifs = unreadNotifsList.size
    val unreadLikes = remember(unreadNotifsList) { unreadNotifsList.count { it.type == "LIKE" } }
    val unreadComments = remember(unreadNotifsList) { unreadNotifsList.count { it.type == "COMMENT" || it.type == "REPLY" } }
    val unreadFollows = remember(unreadNotifsList) { unreadNotifsList.count { it.type == "FOLLOW" } }
    val unreadChats = (chatsState as? UiState.Success)?.data?.count { user.uid in it.unreadBy } ?: 0

    var currentTab by remember { mutableStateOf(ZuppyDest.FEED) }
    var showNotifications by remember { mutableStateOf(false) }
    var showAdmin by remember { mutableStateOf(false) }
    var showVerification by remember { mutableStateOf(false) }
    var showMonetization by remember { mutableStateOf(false) }
    var showPremiumStore by remember { mutableStateOf(false) }
    var showWallet by remember { mutableStateOf(false) }
    var showZupiAssistant by remember { mutableStateOf(false) }
    var zupiInitialTab by remember { mutableIntStateOf(0) }
    var showFullMenu by remember { mutableStateOf(false) }
    var showBrandIconSheet by remember { mutableStateOf(false) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var createMode by remember { mutableIntStateOf(0) }
    var viewingStory by remember { mutableStateOf<Story?>(null) }
    var viewingNotificationPostId by remember { mutableStateOf<String?>(null) }
    var commentingNotificationPostId by remember { mutableStateOf<String?>(null) }
    var liveBannerNotification by remember { mutableStateOf<AppNotification?>(null) }
    var notificationsSeeded by remember { mutableStateOf(false) }
    val seenNotificationIds = remember { mutableSetOf<String>() }
    var showAccountSwitcher by remember { mutableStateOf(false) }
    var isSwitchingAccount by remember { mutableStateOf(false) }
    var switchAccountError by remember { mutableStateOf<String?>(null) }
    var savedAccounts by remember(context) { mutableStateOf<List<SavedAccountEntry>>(emptyList()) }

    LaunchedEffect(context) {
        savedAccounts = withContext(Dispatchers.IO) { RecentAccountsStore.load(context) }
    }

    LaunchedEffect(notificationsState, chatsState, showNotifications, currentTab, activeChat) {
        val loaded = (notificationsState as? UiState.Success)?.data ?: return@LaunchedEffect
        if (!notificationsSeeded) {
            seenNotificationIds.addAll(loaded.map { it.id })
            notificationsSeeded = true
            return@LaunchedEffect
        }
        val inDirectChat = currentTab == ZuppyDest.MESSAGES && activeChat != null
        val mutedChatIds = (chatsState as? UiState.Success)?.data
            ?.filter { it.isMutedBy(user.uid) }
            ?.map { it.id }
            ?.toSet()
            .orEmpty()
        val newestUnread = loaded
            .filter {
                !it.read &&
                    it.id.isNotBlank() &&
                    it.id !in seenNotificationIds &&
                    !(it.type == "MESSAGE" && it.targetId in mutedChatIds)
            }
            .maxByOrNull { it.createdAt?.seconds ?: 0L }
        seenNotificationIds.addAll(loaded.map { it.id })
        if (newestUnread != null && !showNotifications && !inDirectChat) {
            liveBannerNotification = newestUnread
        }
    }

    LaunchedEffect(
        user.uid,
        user.email,
        myProfile.displayName,
        myProfile.handle,
        myProfile.avatarKey,
        myProfile.activeBadgeType()
    ) {
        val badgeCode = myProfile.activeBadgeType()?.code ?: "NONE"
        val updated = withContext(Dispatchers.IO) {
            RecentAccountsStore.record(
                context = context,
                entry = SavedAccountEntry(
                    uid = user.uid,
                    email = user.email.orEmpty(),
                    displayName = myProfile.displayName.ifBlank { null }
                        ?: user.displayName?.ifBlank { null }
                        ?: "Criador Zuppy",
                    handle = myProfile.handle,
                    avatarKey = myProfile.avatarKey.ifBlank { "mascot" },
                    badgeType = badgeCode
                )
            )
        }
        savedAccounts = updated
    }

    if (usersState is UiState.Success && !onboardingDoneLocally && (myDoc == null || !myDoc.profileCompleted) && !isRestrictedAccount) {
        val suggestedHandle = remember(user.uid, myDoc?.handle, user.email, user.displayName) {
            val raw = myDoc?.handle?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")
                ?: user.displayName
                ?: ""
            normalizeUsernameHandle(raw)
        }
        val suggestedName = remember(user.uid, myDoc?.displayName, user.displayName) {
            myDoc?.displayName?.takeIf { it.isNotBlank() }
                ?: user.displayName?.trim().orEmpty()
        }
        OnboardingProfileScreen(
            initialDisplayName = suggestedName,
            initialHandleSuggestion = suggestedHandle,
            onCheckHandleAvailable = { candidate -> vm.checkHandleAvailability(candidate) },
            onComplete = { chosenName, chosenHandle, onDone, onError ->
                vm.completeProfileOnboarding(
                    displayName = chosenName,
                    handle = chosenHandle,
                    onSuccess = onDone,
                    onError = onError
                )
            },
            onSignOut = {
                signOutUser(
                    credentialManager = credentialManager.value,
                    scope = scope,
                    onBeforeSignOut = { vm.markOfflineNow() }
                )
            }
        )
        return
    }

    fun startAccountSwitch() {
        switchAccountError = null
        isSwitchingAccount = true
        switchToGoogleAccount(
            context = context,
            credentialManager = credentialManager.value,
            scope = scope,
            onAuthSuccess = {
                isSwitchingAccount = false
                showAccountSwitcher = false
            },
            onAuthError = { msg ->
                isSwitchingAccount = false
                switchAccountError = msg
            },
            onAuthCancelled = {
                isSwitchingAccount = false
            },
            onBeforeCommitAuth = {
                vm.markOfflineNow()
                vm.setSessionActive(false)
            },
            onCommitAuthFailed = {
                vm.setSessionActive(true)
            }
        )
    }

    fun closeOverlays() {
        showNotifications = false
        showAdmin = false
        showVerification = false
        showMonetization = false
        showPremiumStore = false
        showWallet = false
        showZupiAssistant = false
        showFullMenu = false
        vm.selectProfile(null)
    }

    if (drawerState.isOpen) {
        BackHandler { scope.launch { drawerState.close() } }
    } else if (showFullMenu) {
        // Handled by ZuppyMenuScreen internal BackHandler stack
    } else if (showZupiAssistant) {
        BackHandler { showZupiAssistant = false }
    } else if (showWallet) {
        BackHandler { showWallet = false }
    } else if (showPremiumStore) {
        BackHandler { showPremiumStore = false }
    } else if (showMonetization) {
        BackHandler { showMonetization = false }
    } else if (showVerification) {
        BackHandler { showVerification = false }
    } else if (showAdmin) {
        BackHandler { showAdmin = false }
    } else if (showNotifications) {
        BackHandler { showNotifications = false }
    } else if (selectedProfileUid != null) {
        BackHandler { vm.selectProfile(null) }
    }

    if (isRestrictedAccount) {
        Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { innerPad ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPad)) {
                AccountRestrictedScreen(
                    profile = myProfile,
                    appeals = myAppeals,
                    onSubmitAppeal = { message, onResult ->
                        vm.submitModerationAppeal(myProfile, message, onResult)
                    },
                    onSwitchAccount = {
                        switchAccountError = null
                        showAccountSwitcher = true
                    },
                    onSignOut = {
                        signOutUser(
                            credentialManager = credentialManager.value,
                            scope = scope,
                            onBeforeSignOut = { vm.markOfflineNow() }
                        )
                    }
                )
            }
        }
        if (showAccountSwitcher) {
            AccountSwitcherSheet(
                currentUid = user.uid,
                accounts = savedAccounts,
                isSwitching = isSwitchingAccount,
                errorMessage = switchAccountError,
                onDismiss = {
                    if (!isSwitchingAccount) {
                        showAccountSwitcher = false
                        switchAccountError = null
                    }
                },
                onSelectAccount = { startAccountSwitch() },
                onRemoveAccount = { entry ->
                    savedAccounts = RecentAccountsStore.remove(context, entry.uid, entry.email)
                },
                onAddAnotherAccount = { startAccountSwitch() },
                onSignOut = {
                    showAccountSwitcher = false
                    signOutUser(
                        credentialManager = credentialManager.value,
                        scope = scope,
                        onBeforeSignOut = { vm.markOfflineNow() }
                    )
                }
            )
        }
        return
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.widthIn(max = 310.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ZuppyWordmark(
                        onIconClick = {
                            scope.launch { drawerState.close() }
                            showBrandIconSheet = true
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ZuppyAvatar(
                                avatarKey = myProfile.avatarKey,
                                displayName = myProfile.displayName,
                                size = 44.dp,
                                online = myShowOnline && myProfile.isCurrentlyOnline(presenceNowMs)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = myProfile.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    myProfile.activeBadgeType()?.let { badge ->
                                        VerifiedBadge(badgeType = badge)
                                    }
                                }
                                Text(
                                    text = "@${myProfile.handle}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ZuppyNeonBlue
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(6.dp))

                    ZuppyDest.entries.forEach { dest ->
                        val selected = !showNotifications && !showAdmin && !showVerification &&
                            selectedProfileUid == null && currentTab == dest
                        NavigationDrawerItem(
                            label = { Text(dest.label) },
                            selected = selected,
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = null
                                )
                            },
                            badge = {
                                if (dest == ZuppyDest.MESSAGES && unreadChats > 0) {
                                    Badge(containerColor = ZuppyCoral) { Text(unreadChats.toString()) }
                                }
                            },
                            onClick = {
                                closeOverlays()
                                currentTab = dest
                                scope.launch { drawerState.close() }
                            },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = ZuppyCoral.copy(alpha = 0.16f)
                            )
                        )
                    }

                    NavigationDrawerItem(
                        label = {
                            Column {
                                Text("Notificações")
                                if (unreadLikes > 0 || unreadComments > 0 || unreadFollows > 0) {
                                    Text(
                                        text = buildString {
                                            val parts = mutableListOf<String>()
                                            if (unreadLikes > 0) parts.add("$unreadLikes curt.")
                                            if (unreadComments > 0) parts.add("$unreadComments coment.")
                                            if (unreadFollows > 0) parts.add("$unreadFollows seg.")
                                            append(parts.joinToString(" · "))
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ZuppyCoral
                                    )
                                }
                            }
                        },
                        selected = showNotifications,
                        icon = {
                            Icon(
                                imageVector = if (unreadNotifs > 0) Icons.Rounded.NotificationsActive else Icons.Rounded.Notifications,
                                contentDescription = null,
                                tint = if (unreadNotifs > 0) ZuppyCoral else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        badge = {
                            if (unreadNotifs > 0) {
                                Badge(containerColor = ZuppyCoral) { Text(unreadNotifs.coerceAtMost(99).toString()) }
                            }
                        },
                        onClick = {
                            closeOverlays()
                            showNotifications = true
                            scope.launch { drawerState.close() }
                        }
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Estações & Ferramentas",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )

                    NavigationDrawerItem(
                        label = { Text("Configurações e atividade", fontWeight = FontWeight.SemiBold) },
                        selected = showFullMenu,
                        icon = {
                            Icon(Icons.Rounded.Settings, contentDescription = null, tint = ZuppyCoral)
                        },
                        onClick = {
                            closeOverlays()
                            showFullMenu = true
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.testTag("drawer_full_menu_button")
                    )

                    // Selo de Autenticidade e Verificado Station
                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = stringResource(R.string.verification_station_menu),
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        selected = showVerification,
                        icon = {
                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = ZuppyNeonBlue)
                        },
                        onClick = {
                            closeOverlays()
                            showVerification = true
                            scope.launch { drawerState.close() }
                        },
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = ZuppyNeonBlue.copy(alpha = 0.18f),
                            unselectedContainerColor = ZuppyNeonBlue.copy(alpha = 0.08f)
                        ),
                        modifier = Modifier.testTag("drawer_verification_button")
                    )

                    // Customize icon next to Zuppy wordmark
                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.cd_change_brand_icon)) },
                        selected = false,
                        icon = {
                            Icon(Icons.Rounded.Image, contentDescription = null, tint = ZuppyPink)
                        },
                        onClick = {
                            scope.launch { drawerState.close() }
                            showBrandIconSheet = true
                        },
                        modifier = Modifier.testTag("drawer_brand_icon_button")
                    )

                    // Admin Panel (visible only to authorized admin / @weslley)
                    if (canSeeAdmin) {
                        NavigationDrawerItem(
                            label = { Text("Painel Administrativo", fontWeight = FontWeight.SemiBold) },
                            selected = showAdmin,
                            icon = {
                                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = ZuppyVioletSoft)
                            },
                            badge = {
                                if (pendingAdminInvite != null) {
                                    Badge(containerColor = ZuppyPink) { Text("1") }
                                }
                            },
                            onClick = {
                                closeOverlays()
                                showAdmin = true
                                scope.launch { drawerState.close() }
                            },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = ZuppyViolet.copy(alpha = 0.22f)
                            ),
                            modifier = Modifier.testTag("drawer_admin_button")
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(6.dp))

                    NavigationDrawerItem(
                        label = {
                            val otherCount = savedAccounts.count { it.uid != user.uid }
                            Text(
                                if (otherCount > 0) {
                                    "${stringResource(R.string.switch_account)} ($otherCount)"
                                } else {
                                    stringResource(R.string.switch_account)
                                }
                            )
                        },
                        selected = false,
                        icon = {
                            Icon(
                                Icons.Rounded.SwitchAccount,
                                contentDescription = null
                            )
                        },
                        onClick = {
                            scope.launch { drawerState.close() }
                            switchAccountError = null
                            showAccountSwitcher = true
                        },
                        modifier = Modifier.testTag("drawer_switch_account_button")
                    )

                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.sign_out), color = MaterialTheme.colorScheme.error) },
                        selected = false,
                        icon = {
                            Icon(
                                Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            scope.launch { drawerState.close() }
                            signOutUser(
                                credentialManager = credentialManager.value,
                                scope = scope,
                                onBeforeSignOut = { vm.markOfflineNow() }
                            )
                        },
                        modifier = Modifier.testTag("drawer_sign_out_button")
                    )
                }
            }
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp
            val isInsideDirectChat = !showFullMenu && !showAdmin && !showVerification &&
                !showNotifications && selectedProfileUid == null &&
                currentTab == ZuppyDest.MESSAGES && activeChat != null

            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    if (!showFullMenu && !showAdmin && !isInsideDirectChat) {
                        Surface(
                            color = MaterialTheme.colorScheme.background,
                            tonalElevation = 0.dp
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .statusBarsPadding()
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    IconButton(
                                        onClick = { scope.launch { drawerState.open() } },
                                        modifier = Modifier.testTag("top_menu_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Menu,
                                            contentDescription = stringResource(R.string.cd_menu),
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    ZuppyWordmark(
                                        onIconClick = { showBrandIconSheet = true },
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(0.dp)
                                    ) {
                                        if (canSeeAdmin && !showAdmin) {
                                            IconButton(
                                                onClick = {
                                                    closeOverlays()
                                                    showAdmin = true
                                                },
                                                modifier = Modifier.testTag("top_admin_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                                    contentDescription = stringResource(R.string.cd_admin),
                                                    tint = ZuppyVioletSoft,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                        if (currentTab == ZuppyDest.FEED && !showNotifications && !showAdmin && !showVerification && selectedProfileUid == null) {
                                            if (unreadLikes > 0 || unreadComments > 0 || unreadFollows > 0) {
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                    onClick = {
                                                        closeOverlays()
                                                        showNotifications = true
                                                    },
                                                    modifier = Modifier
                                                        .padding(end = 2.dp)
                                                        .testTag("top_notifications_breakdown_pill")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        if (unreadLikes > 0) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                            ) {
                                                                Icon(Icons.Rounded.Favorite, null, tint = ZuppyPink, modifier = Modifier.size(12.dp))
                                                                Text(
                                                                    unreadLikes.coerceAtMost(99).toString(),
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = ZuppyPink
                                                                )
                                                            }
                                                        }
                                                        if (unreadComments > 0) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                            ) {
                                                                Icon(Icons.Rounded.ChatBubble, null, tint = ZuppyNeonBlue, modifier = Modifier.size(12.dp))
                                                                Text(
                                                                    unreadComments.coerceAtMost(99).toString(),
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = ZuppyNeonBlue
                                                                )
                                                            }
                                                        }
                                                        if (unreadFollows > 0) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                            ) {
                                                                Icon(Icons.Rounded.PersonAdd, null, tint = ZuppyVioletSoft, modifier = Modifier.size(12.dp))
                                                                Text(
                                                                    unreadFollows.coerceAtMost(99).toString(),
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = ZuppyVioletSoft
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    closeOverlays()
                                                    showNotifications = true
                                                },
                                                modifier = Modifier.testTag("top_notifications_button")
                                            ) {
                                                BadgedBox(
                                                    badge = {
                                                        if (unreadNotifs > 0) {
                                                            Badge(
                                                                containerColor = ZuppyPink,
                                                                modifier = Modifier.testTag("top_notifications_badge")
                                                            ) {
                                                                Text(
                                                                    text = if (unreadNotifs > 99) "99+" else unreadNotifs.toString(),
                                                                    fontSize = 10.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = Color.White
                                                                )
                                                            }
                                                        }
                                                    }
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        if (unreadNotifs > 0) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(34.dp)
                                                                    .clip(CircleShape)
                                                                    .background(ZuppyPink.copy(alpha = 0.16f))
                                                            )
                                                        }
                                                        Icon(
                                                            imageVector = if (unreadNotifs > 0) Icons.Rounded.NotificationsActive else Icons.Outlined.Notifications,
                                                            contentDescription = stringResource(R.string.cd_notifications),
                                                            tint = if (unreadNotifs > 0) ZuppyPink else MaterialTheme.colorScheme.onSurface,
                                                            modifier = Modifier.size(22.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (!showFullMenu && !showAdmin && !showVerification && !showNotifications &&
                        selectedProfileUid == null &&
                        currentTab != ZuppyDest.MESSAGES &&
                        currentTab != ZuppyDest.PROFILE
                    ) {
                        FloatingActionButton(
                            onClick = {
                                createMode = if (currentTab == ZuppyDest.POLLS) 3 else 0
                                showCreateSheet = true
                            },
                            containerColor = Color.Transparent,
                            contentColor = Color.White,
                            elevation = FloatingActionButtonDefaults.elevation(
                                defaultElevation = 0.dp,
                                pressedElevation = 0.dp,
                                focusedElevation = 0.dp,
                                hoveredElevation = 0.dp
                            ),
                            shape = CircleShape,
                            modifier = Modifier
                                .windowInsetsPadding(if (useRail) WindowInsets.navigationBars else WindowInsets(0, 0, 0, 0))
                                .padding(bottom = 8.dp, end = 2.dp)
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(ZuppyBrandBrush)
                                .testTag("fab_create_post")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.cd_create),
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                },
                bottomBar = {
                    if (!useRail && !showFullMenu && !showAdmin && !isInsideDirectChat) {
                        Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
                            )
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                ZuppyDest.entries.forEach { dest ->
                                    val selected = !showNotifications && !showAdmin && !showVerification &&
                                        selectedProfileUid == null && currentTab == dest
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            closeOverlays()
                                            currentTab = dest
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = Color.White,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            indicatorColor = Color.Transparent
                                        ),
                                        icon = {
                                            BadgedBox(
                                                badge = {
                                                    if (dest == ZuppyDest.MESSAGES && unreadChats > 0) {
                                                        Badge(
                                                            containerColor = ZuppyPink,
                                                            contentColor = Color.White
                                                        ) {
                                                            Text(
                                                                text = unreadChats.coerceAtMost(99).toString(),
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                    }
                                                }
                                            ) {
                                                Box(
                                                    modifier = if (selected) {
                                                        Modifier
                                                            .clip(RoundedCornerShape(999.dp))
                                                            .background(ZuppyBrandBrush)
                                                            .padding(horizontal = 14.dp, vertical = 5.dp)
                                                    } else {
                                                        Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                                                    },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                        contentDescription = dest.label,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                            }
                                        },
                                        label = {
                                            Text(
                                                text = dest.label,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                )
                                            )
                                        },
                                        modifier = Modifier.testTag(dest.tag)
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail && !showAdmin && !isInsideDirectChat) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            ZuppyDest.entries.forEach { dest ->
                                val selected = !showNotifications && !showAdmin && !showVerification &&
                                    selectedProfileUid == null && currentTab == dest
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        closeOverlays()
                                        currentTab = dest
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = Color.White,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        indicatorColor = Color.Transparent
                                    ),
                                    icon = {
                                        Box(
                                            modifier = if (selected) {
                                                Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(ZuppyBrandBrush)
                                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                                            } else {
                                                Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                            },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            maxLines = 1,
                                            softWrap = false,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        )
                                    }
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                    ) {
                        when {
                            showFullMenu -> ZuppyMenuScreen(
                                viewModel = vm,
                                savedAccountsCount = savedAccounts.count { it.uid != user.uid },
                                onClose = { showFullMenu = false },
                                onOpenNotifications = {
                                    closeOverlays()
                                    showNotifications = true
                                },
                                onOpenAdmin = {
                                    closeOverlays()
                                    showAdmin = true
                                },
                                onOpenVerification = {
                                    closeOverlays()
                                    showVerification = true
                                },
                                onOpenMonetization = {
                                    closeOverlays()
                                    showMonetization = true
                                },
                                onOpenPremiumStore = {
                                    closeOverlays()
                                    showPremiumStore = true
                                },
                                onOpenZupiAssistant = { tab ->
                                    closeOverlays()
                                    zupiInitialTab = tab
                                    showZupiAssistant = true
                                },
                                onSwitchAccount = {
                                    switchAccountError = null
                                    showAccountSwitcher = true
                                },
                                onOpenUserProfile = { uid ->
                                    closeOverlays()
                                    vm.selectProfile(uid)
                                }
                            )
                            showZupiAssistant -> ZupiAssistantScreen(
                                viewModel = vm,
                                initialTab = zupiInitialTab,
                                onBack = { showZupiAssistant = false },
                                onOpenCreateComposer = { mode ->
                                    showZupiAssistant = false
                                    createMode = mode
                                    showCreateSheet = true
                                }
                            )
                            showWallet -> WalletStatementScreen(
                                viewModel = vm,
                                onBack = { showWallet = false },
                                onOpenPremiumStore = {
                                    showWallet = false
                                    showPremiumStore = true
                                },
                                onOpenMonetization = {
                                    showWallet = false
                                    showMonetization = true
                                }
                            )
                            showPremiumStore -> ZuppyPremiumScreen(
                                viewModel = vm,
                                onBack = { showPremiumStore = false }
                            )
                            showMonetization -> MonetizationScreen(
                                viewModel = vm,
                                onBack = { showMonetization = false },
                                onOpenVerification = {
                                    showMonetization = false
                                    showVerification = true
                                }
                            )
                            showVerification -> VerificationStationScreen(
                                viewModel = vm,
                                onBack = { showVerification = false }
                            )
                            showAdmin -> AdminScreen(
                                viewModel = vm,
                                onBack = { showAdmin = false },
                                onSwitchAccount = {
                                    switchAccountError = null
                                    showAccountSwitcher = true
                                },
                                onOpenUserProfile = { uid ->
                                    showAdmin = false
                                    vm.selectProfile(uid)
                                }
                            )
                            showNotifications -> NotificationsScreen(
                                viewModel = vm,
                                onOpenProfile = { uid ->
                                    showNotifications = false
                                    vm.selectProfile(uid)
                                },
                                onOpenPost = { postId ->
                                    viewingNotificationPostId = postId
                                },
                                onOpenStory = { storyId ->
                                    val stories = (vm.storiesState.value as? UiState.Success)?.data.orEmpty()
                                    stories.firstOrNull { it.id == storyId }?.let { matched ->
                                        showNotifications = false
                                        viewingStory = matched
                                    }
                                },
                                onOpenMessageNotification = { notif ->
                                    showNotifications = false
                                    if (notif.actorHandle == "suportezuppy" || notif.message.startsWith("Suporte Zuppy:")) {
                                        if (notif.targetId.isNotBlank()) {
                                            vm.openSupportTicketFromNotification(notif.targetId)
                                        }
                                        showFullMenu = true
                                    } else {
                                        currentTab = ZuppyDest.MESSAGES
                                        if (notif.targetId.isNotBlank()) {
                                            vm.openChatById(notif.targetId)
                                        }
                                    }
                                }
                            )
                            selectedProfileUid != null -> ProfileScreen(
                                viewModel = vm,
                                targetUid = selectedProfileUid,
                                onBack = { vm.selectProfile(null) },
                                onOpenAdmin = {
                                    vm.selectProfile(null)
                                    showAdmin = true
                                },
                                onOpenVerification = {
                                    vm.selectProfile(null)
                                    showVerification = true
                                },
                                onOpenMonetization = {
                                    vm.selectProfile(null)
                                    showMonetization = true
                                },
                                onOpenPremiumStore = {
                                    vm.selectProfile(null)
                                    showPremiumStore = true
                                },
                                onOpenWallet = {
                                    vm.selectProfile(null)
                                    showWallet = true
                                },
                                onOpenMenu = {
                                    closeOverlays()
                                    showFullMenu = true
                                },
                                onOpenStory = { viewingStory = it },
                                onOpenMessages = {
                                    vm.selectProfile(null)
                                    currentTab = ZuppyDest.MESSAGES
                                },
                                onOpenProfile = { uid -> vm.selectProfile(uid) }
                            )
                            else -> when (currentTab) {
                                ZuppyDest.FEED -> FeedScreen(
                                    viewModel = vm,
                                    onOpenCreateStory = {
                                        createMode = 1
                                        showCreateSheet = true
                                    },
                                    onOpenCreateMode = { mode ->
                                        createMode = mode
                                        showCreateSheet = true
                                    },
                                    onOpenStory = { viewingStory = it },
                                    onOpenProfile = { uid -> vm.selectProfile(uid) },
                                    onOpenPremiumStore = { showPremiumStore = true },
                                    onOpenHashtagInDiscover = { tag ->
                                        vm.openHashtagInDiscover(tag)
                                        currentTab = ZuppyDest.DISCOVER
                                    }
                                )
                                ZuppyDest.DISCOVER -> DiscoverScreen(
                                    viewModel = vm,
                                    onOpenProfile = { uid -> vm.selectProfile(uid) }
                                )
                                ZuppyDest.POLLS -> PollsDebatesScreen(
                                    viewModel = vm,
                                    onOpenCreatePoll = {
                                        createMode = 3
                                        showCreateSheet = true
                                    },
                                    onOpenProfile = { uid -> vm.selectProfile(uid) },
                                    onOpenHashtag = { tag ->
                                        vm.openHashtagInDiscover(tag)
                                        currentTab = ZuppyDest.DISCOVER
                                    }
                                )
                                ZuppyDest.MESSAGES -> MessagesScreen(
                                    viewModel = vm,
                                    onOpenUserProfile = { uid -> vm.selectProfile(uid) }
                                )
                                ZuppyDest.PROFILE -> ProfileScreen(
                                    viewModel = vm,
                                    targetUid = null,
                                    onOpenAdmin = { showAdmin = true },
                                    onOpenVerification = { showVerification = true },
                                    onOpenMonetization = { showMonetization = true },
                                    onOpenPremiumStore = { showPremiumStore = true },
                                    onOpenWallet = { showWallet = true },
                                    onOpenMenu = {
                                        closeOverlays()
                                        showFullMenu = true
                                    },
                                    onSwitchAccount = {
                                        switchAccountError = null
                                        showAccountSwitcher = true
                                    },
                                    onOpenStory = { viewingStory = it },
                                    onOpenMessages = { currentTab = ZuppyDest.MESSAGES },
                                    onOpenProfile = { uid -> vm.selectProfile(uid) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBrandIconSheet) {
        BrandIconPickerSheet(
            onDismiss = { showBrandIconSheet = false },
            onFeedback = { message ->
                scope.launch { snackbarHostState.showSnackbar(message) }
            }
        )
    }

    if (showCreateSheet) {
        CreateContentSheet(
            viewModel = vm,
            initialMode = createMode,
            onDismiss = { showCreateSheet = false }
        )
    }

    viewingStory?.let { story ->
        StoryViewerDialog(
            story = story,
            viewModel = vm,
            onDismiss = { viewingStory = null },
            onOpenProfile = { uid -> vm.selectProfile(uid) },
            onOpenHashtag = { tag ->
                vm.openHashtagInDiscover(tag)
                currentTab = ZuppyDest.DISCOVER
            }
        )
    }

    LiveNotificationBanner(
        notification = liveBannerNotification,
        onOpen = { notif ->
            liveBannerNotification = null
            vm.markNotificationRead(notif.id)
            val stories = (vm.storiesState.value as? UiState.Success)?.data.orEmpty()
            val posts = (vm.feedPostsState.value as? UiState.Success)?.data.orEmpty()
            when {
                notif.type == "MESSAGE" -> {
                    closeOverlays()
                    if (notif.actorHandle == "suportezuppy" || notif.message.startsWith("Suporte Zuppy:")) {
                        if (notif.targetId.isNotBlank()) vm.openSupportTicketFromNotification(notif.targetId)
                        showFullMenu = true
                    } else {
                        currentTab = ZuppyDest.MESSAGES
                        if (notif.targetId.isNotBlank()) vm.openChatById(notif.targetId)
                    }
                }
                notif.type == "STORY_MENTION" && stories.any { it.id == notif.targetId } -> {
                    closeOverlays()
                    viewingStory = stories.first { it.id == notif.targetId }
                }
                notif.type in setOf("LIKE", "COMMENT", "REPLY", "TAG") && posts.any { it.id == notif.targetId } -> {
                    closeOverlays()
                    viewingNotificationPostId = notif.targetId
                }
                notif.actorId.isNotBlank() -> {
                    closeOverlays()
                    vm.selectProfile(notif.actorId)
                }
            }
        },
        onDismiss = { liveBannerNotification = null }
    )

    val notificationPostsState by vm.feedPostsState.collectAsStateWithLifecycle()
    val notificationPrivateState by vm.privateInfoState.collectAsStateWithLifecycle()
    val notificationLikedIds by vm.likedPostIds.collectAsStateWithLifecycle()
    val notificationUsersState by vm.usersState.collectAsStateWithLifecycle()
    val notificationUsers = (notificationUsersState as? UiState.Success)?.data.orEmpty()
    val notificationBadgeMap = remember(notificationUsers) { buildVerifiedBadgeMap(notificationUsers) }
    val notificationPosts = (notificationPostsState as? UiState.Success)?.data.orEmpty()
    val notificationSavedIds = (notificationPrivateState as? UiState.Success)?.data?.savedPostIds.orEmpty()

    viewingNotificationPostId?.let { targetPostId ->
        notificationPosts.firstOrNull { it.id == targetPostId }?.let { post ->
            val isSaved = post.id in notificationSavedIds
            PostViewerDialog(
                post = post,
                authorBadge = notificationBadgeMap[post.authorId],
                isOwnPost = post.authorId == vm.currentUserId,
                isLiked = post.id in notificationLikedIds,
                isSaved = isSaved,
                allUsers = notificationUsers,
                onDismiss = { viewingNotificationPostId = null },
                onToggleLike = { vm.toggleLikePost(post) },
                onOpenComments = { commentingNotificationPostId = post.id },
                onToggleSave = { vm.toggleSavePost(post.id, isSaved) },
                onTogglePin = { vm.togglePostPinned(post) },
                onOpenMention = { mentionedUid ->
                    viewingNotificationPostId = null
                    showNotifications = false
                    vm.selectProfile(mentionedUid)
                },
                onOpenHashtag = { tag ->
                    viewingNotificationPostId = null
                    showNotifications = false
                    vm.openHashtagInDiscover(tag)
                    currentTab = ZuppyDest.DISCOVER
                }
            )
        } ?: run { viewingNotificationPostId = null }
    }

    commentingNotificationPostId?.let { targetPostId ->
        notificationPosts.firstOrNull { it.id == targetPostId }?.let { post ->
            CommentsSheet(
                title = "Comentários (${post.commentsCount})",
                commentsFlow = remember(post.id) { vm.observePostComments(post.id) },
                currentUid = vm.currentUserId,
                verifiedBadgeMap = notificationBadgeMap,
                allUsers = notificationUsers,
                onOpenProfile = { uid ->
                    commentingNotificationPostId = null
                    viewingNotificationPostId = null
                    showNotifications = false
                    vm.selectProfile(uid)
                },
                onOpenHashtag = { tag ->
                    commentingNotificationPostId = null
                    viewingNotificationPostId = null
                    showNotifications = false
                    vm.openHashtagInDiscover(tag)
                    currentTab = ZuppyDest.DISCOVER
                },
                onDismiss = { commentingNotificationPostId = null },
                onSend = { text -> vm.addPostComment(post, text) }
            )
        } ?: run { commentingNotificationPostId = null }
    }

    if (showAccountSwitcher) {
        AccountSwitcherSheet(
            currentUid = user.uid,
            accounts = savedAccounts,
            isSwitching = isSwitchingAccount,
            errorMessage = switchAccountError,
            onDismiss = {
                if (!isSwitchingAccount) {
                    showAccountSwitcher = false
                    switchAccountError = null
                }
            },
            onSelectAccount = { startAccountSwitch() },
            onRemoveAccount = { entry ->
                savedAccounts = RecentAccountsStore.remove(context, entry.uid, entry.email)
            },
            onAddAnotherAccount = { startAccountSwitch() },
            onSignOut = {
                showAccountSwitcher = false
                signOutUser(
                    credentialManager = credentialManager.value,
                    scope = scope,
                    onBeforeSignOut = { vm.markOfflineNow() }
                )
            }
        )
    }

    // Re-acceptance gate when updated legal documents require explicit re-acceptance
    val activePreviewDoc = previewReacceptanceDoc
    if (activePreviewDoc != null) {
        BackHandler { previewReacceptanceDoc = null }
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            LegalDocumentScreen(
                document = activePreviewDoc,
                onBack = { previewReacceptanceDoc = null }
            )
        }
    } else if (pendingReacceptanceDocs.isNotEmpty() && userAcceptancesState is UiState.Success) {
        LegalReacceptanceDialog(
            pendingDocuments = pendingReacceptanceDocs,
            onOpenDocument = { previewReacceptanceDoc = it },
            onAccept = { termsOk, privacyOk, optionalOk, onComplete ->
                vm.acceptPendingLegalDocuments(
                    pendingDocs = pendingReacceptanceDocs,
                    termsAccepted = termsOk,
                    privacyAcknowledged = privacyOk,
                    optionalConsent = optionalOk,
                    onResult = onComplete
                )
            },
            onSignOut = {
                signOutUser(
                    credentialManager = credentialManager.value,
                    scope = scope,
                    onBeforeSignOut = { vm.markOfflineNow() }
                )
            }
        )
    }
}
