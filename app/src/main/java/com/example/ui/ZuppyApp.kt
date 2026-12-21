package com.example.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwitchAccount
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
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
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.RecentAccountsStore
import com.example.auth.SavedAccountEntry
import com.example.auth.signOutUser
import com.example.auth.switchToGoogleAccount
import com.example.data.BrandIconStore
import com.example.data.DefaultLegalDocuments
import com.example.data.LegalDocument
import com.example.data.LegalPolicyRules
import com.example.data.LegalRepository
import com.example.data.Story
import com.example.data.UiState
import com.example.data.ZuppyRepository
import com.example.ui.components.AccountSwitcherSheet
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.ZuppyAvatar
import com.example.ui.components.ZuppyWordmark
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.LegalDocumentScreen
import com.example.ui.screens.LegalReacceptanceDialog
import com.example.ui.screens.BrandIconPickerSheet
import com.example.ui.screens.CreateContentSheet
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReelsScreen
import com.example.ui.screens.StoryViewerDialog
import com.example.ui.screens.VerificationStationScreen
import com.example.ui.screens.menu.ZuppyMenuScreen
import com.example.ui.theme.ZuppyAmber
import com.example.ui.theme.ZuppyBrandBrush
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyMint
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class ZuppyDest(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    FEED("Início", Icons.Rounded.Home, Icons.Outlined.Home, "nav_feed"),
    DISCOVER("Explorar", Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_discover"),
    REELS("Reels", Icons.Rounded.PlayCircle, Icons.Outlined.PlayCircle, "nav_reels"),
    MESSAGES("Mensagens", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_messages"),
    PROFILE("Perfil", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
}

@Composable
fun ZuppyApp() {
    val context = LocalContext.current
    LaunchedEffect(context) {
        BrandIconStore.init(context)
    }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        var publicLegalDocs by remember { mutableStateOf(DefaultLegalDocuments.defaultMap()) }
        LaunchedEffect(Unit) {
            val dbId = context.getString(R.string.firestore_database_id)
            runCatching {
                val repo = LegalRepository(FirebaseFirestore.getInstance(dbId), Firebase.auth)
                repo.observeLegalDocuments().collect { docs ->
                    publicLegalDocs = docs
                }
            }
        }
        AuthScreen(
            legalDocuments = publicLegalDocs,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        key(user.uid) {
            ZuppyAuthenticatedShell(user = user)
        }
    }
}

@Composable
private fun ZuppyAuthenticatedShell(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val credentialManager = remember(context) { lazy { CredentialManager.create(context) } }

    val vm: ZuppyViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ZuppyViewModel(ZuppyRepository(db), user, LegalRepository(db, Firebase.auth))
            }
        }
    )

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

    val myProfile = (usersState as? UiState.Success)?.data?.firstOrNull { it.uid == user.uid } ?: vm.currentProfile
    val unreadNotifs = (notificationsState as? UiState.Success)?.data?.count { !it.read } ?: 0
    val unreadChats = (chatsState as? UiState.Success)?.data?.count { user.uid in it.unreadBy } ?: 0

    var currentTab by remember { mutableStateOf(ZuppyDest.FEED) }
    var showNotifications by remember { mutableStateOf(false) }
    var showAdmin by remember { mutableStateOf(false) }
    LaunchedEffect(canSeeAdmin) {
        if (!canSeeAdmin && showAdmin) showAdmin = false
    }
    var showVerification by remember { mutableStateOf(false) }
    var showFullMenu by remember { mutableStateOf(false) }
    var showBrandIconSheet by remember { mutableStateOf(false) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var createMode by remember { mutableIntStateOf(0) }
    var viewingStory by remember { mutableStateOf<Story?>(null) }
    var showAccountSwitcher by remember { mutableStateOf(false) }
    var isSwitchingAccount by remember { mutableStateOf(false) }
    var switchAccountError by remember { mutableStateOf<String?>(null) }
    var savedAccounts by remember(context) { mutableStateOf(RecentAccountsStore.load(context)) }

    LaunchedEffect(
        user.uid,
        user.email,
        myProfile?.displayName,
        myProfile?.handle,
        myProfile?.avatarKey,
        myProfile?.activeBadgeType()
    ) {
        val badgeCode = myProfile?.activeBadgeType()?.code ?: "NONE"
        savedAccounts = RecentAccountsStore.record(
            context = context,
            entry = SavedAccountEntry(
                uid = user.uid,
                email = user.email.orEmpty(),
                displayName = myProfile?.displayName?.ifBlank { null }
                    ?: user.displayName?.ifBlank { null }
                    ?: "Criador Zuppy",
                handle = myProfile?.handle.orEmpty(),
                avatarKey = myProfile?.avatarKey?.ifBlank { "mascot" } ?: "mascot",
                badgeType = badgeCode
            )
        )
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
            }
        )
    }

    fun closeOverlays() {
        showNotifications = false
        showAdmin = false
        showVerification = false
        showFullMenu = false
        vm.selectProfile(null)
    }

    if (drawerState.isOpen) {
        BackHandler { scope.launch { drawerState.close() } }
    } else if (showFullMenu) {
        // Handled by ZuppyMenuScreen internal BackHandler stack
    } else if (showVerification) {
        BackHandler { showVerification = false }
    } else if (showAdmin) {
        BackHandler { showAdmin = false }
    } else if (showNotifications) {
        BackHandler { showNotifications = false }
    } else if (selectedProfileUid != null) {
        BackHandler { vm.selectProfile(null) }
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
                                online = true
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
                                    color = ZuppyMint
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
                        label = { Text("Notificações") },
                        selected = showNotifications,
                        icon = { Icon(Icons.Rounded.Notifications, contentDescription = null) },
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
                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = ZuppyMint)
                        },
                        onClick = {
                            closeOverlays()
                            showVerification = true
                            scope.launch { drawerState.close() }
                        },
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = ZuppyMint.copy(alpha = 0.18f),
                            unselectedContainerColor = ZuppyMint.copy(alpha = 0.08f)
                        ),
                        modifier = Modifier.testTag("drawer_verification_button")
                    )

                    // Customize icon next to Zuppy wordmark
                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.cd_change_brand_icon)) },
                        selected = false,
                        icon = {
                            Icon(Icons.Rounded.Image, contentDescription = null, tint = ZuppyCoral)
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
                                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = ZuppyAmber)
                            },
                            badge = {
                                if (pendingAdminInvite != null) {
                                    Badge(containerColor = ZuppyMint) { Text("1") }
                                }
                            },
                            onClick = {
                                closeOverlays()
                                showAdmin = true
                                scope.launch { drawerState.close() }
                            },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = ZuppyAmber.copy(alpha = 0.2f)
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
                            signOutUser(credentialManager.value, scope)
                        },
                        modifier = Modifier.testTag("drawer_sign_out_button")
                    )
                }
            }
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    if (!showFullMenu && (currentTab != ZuppyDest.REELS || showNotifications || showAdmin || showVerification || selectedProfileUid != null)) {
                        Surface(
                            color = MaterialTheme.colorScheme.background,
                            tonalElevation = 1.dp
                        ) {
                            Row(
                                modifier = Modifier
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
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                ZuppyWordmark(
                                    onIconClick = { showBrandIconSheet = true },
                                    modifier = Modifier.weight(1f)
                                )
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
                                            tint = ZuppyAmber
                                        )
                                    }
                                }
                                if (currentTab == ZuppyDest.FEED && !showNotifications && !showAdmin && !showVerification && selectedProfileUid == null) {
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
                                                    Badge(containerColor = ZuppyCoral) {
                                                        Text(unreadNotifs.coerceAtMost(99).toString())
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Notifications,
                                                contentDescription = stringResource(R.string.cd_notifications),
                                                tint = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (!showFullMenu && !showAdmin && !showVerification && !showNotifications && selectedProfileUid == null && currentTab != ZuppyDest.MESSAGES) {
                        FloatingActionButton(
                            onClick = {
                                createMode = if (currentTab == ZuppyDest.REELS) 2 else 0
                                showCreateSheet = true
                            },
                            containerColor = Color.Transparent,
                            contentColor = Color.White,
                            shape = CircleShape,
                            modifier = Modifier
                                .windowInsetsPadding(if (useRail) WindowInsets.navigationBars else WindowInsets(0, 0, 0, 0))
                                .clip(CircleShape)
                                .background(ZuppyBrandBrush)
                                .testTag("fab_create_post")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.cd_create),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                },
                bottomBar = {
                    if (!useRail && !showFullMenu) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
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
                                    icon = {
                                        BadgedBox(
                                            badge = {
                                                if (dest == ZuppyDest.MESSAGES && unreadChats > 0) {
                                                    Badge(containerColor = ZuppyCoral) {
                                                        Text(unreadChats.toString())
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        }
                                    },
                                    label = { Text(dest.label, maxLines = 1) },
                                    modifier = Modifier.testTag(dest.tag)
                                )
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
                    if (useRail) {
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
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label) }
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
                                onSwitchAccount = {
                                    switchAccountError = null
                                    showAccountSwitcher = true
                                }
                            )
                            showVerification -> VerificationStationScreen(
                                viewModel = vm,
                                onBack = { showVerification = false }
                            )
                            showAdmin && canSeeAdmin -> AdminScreen(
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
                                    onOpenProfile = { uid -> vm.selectProfile(uid) }
                                )
                                ZuppyDest.DISCOVER -> DiscoverScreen(
                                    viewModel = vm,
                                    onOpenProfile = { uid -> vm.selectProfile(uid) }
                                )
                                ZuppyDest.REELS -> ReelsScreen(
                                    viewModel = vm,
                                    onOpenCreateReel = {
                                        createMode = 2
                                        showCreateSheet = true
                                    },
                                    onOpenProfile = { uid -> vm.selectProfile(uid) }
                                )
                                ZuppyDest.MESSAGES -> MessagesScreen(viewModel = vm)
                                ZuppyDest.PROFILE -> ProfileScreen(
                                    viewModel = vm,
                                    targetUid = null,
                                    onOpenAdmin = { showAdmin = true },
                                    onOpenVerification = { showVerification = true },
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
            onDismiss = { viewingStory = null }
        )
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
                signOutUser(credentialManager.value, scope)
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
            onSignOut = { signOutUser(credentialManager.value, scope) }
        )
    }
}
