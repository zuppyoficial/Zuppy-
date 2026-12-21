package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwitchAccount
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.auth.signOutUser
import com.example.data.Story
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VerificationBadgeType
import com.example.data.ZuppyMediaCatalog
import com.example.ui.ZuppyViewModel
import com.example.ui.components.BadgeMeaningDialog
import com.example.ui.components.BadgeTypePill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.ZuppyAvatar
import com.example.ui.components.ZuppyMediaImage
import com.example.ui.components.ZuppyPillBadge
import com.example.ui.theme.ZuppyAmber
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyMint
import com.example.ui.theme.ZuppyStoryBrush
import com.example.ui.theme.ZuppyViolet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: ZuppyViewModel,
    targetUid: String?,
    onBack: (() -> Unit)? = null,
    onOpenAdmin: () -> Unit,
    onOpenVerification: () -> Unit,
    onOpenMenu: () -> Unit = {},
    onSwitchAccount: () -> Unit = {},
    onOpenStory: (Story) -> Unit,
    onOpenMessages: () -> Unit,
    onOpenProfile: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { lazy { CredentialManager.create(context) } }

    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val postsState by viewModel.feedPostsState.collectAsStateWithLifecycle()
    val storiesState by viewModel.storiesState.collectAsStateWithLifecycle()
    val followsState by viewModel.followsState.collectAsStateWithLifecycle()
    val privateInfoState by viewModel.privateInfoState.collectAsStateWithLifecycle()
    val userSettingsState by viewModel.userSettingsState.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val pendingAdminInvite by viewModel.pendingAdminInvite.collectAsStateWithLifecycle()
    val canSeeAdmin = isAdmin || pendingAdminInvite != null

    val uid = targetUid ?: viewModel.currentUserId
    val isOwnProfile = uid == viewModel.currentUserId
    val showOthersOnline = (userSettingsState as? UiState.Success)?.data?.viewOthersOnlineStatus ?: true
    val users = (usersState as? UiState.Success)?.data.orEmpty()
    val profile = users.firstOrNull { it.uid.ifBlank { it.id } == uid } ?: viewModel.currentProfile
    val posts = (postsState as? UiState.Success)?.data.orEmpty()
    val stories = (storiesState as? UiState.Success)?.data.orEmpty()
    val follows = (followsState as? UiState.Success)?.data.orEmpty()
    val privateInfo = (privateInfoState as? UiState.Success)?.data

    val userPosts = posts
        .filter { it.authorId == uid }
        .sortedWith(compareByDescending<com.example.data.Post> { it.pinned }.thenByDescending { it.createdAt?.seconds ?: 0L })
    val savedPosts = posts.filter { it.id in privateInfo?.savedPostIds.orEmpty() }
    val highlights = stories.filter { it.authorId == uid && it.permanentHighlight }
    val isFollowing = follows.any { it.followerId == viewModel.currentUserId && it.targetId == uid }
    val isBlocked = uid in privateInfo?.blockedUserIds.orEmpty()
    val isRestricted = uid in privateInfo?.restrictedUserIds.orEmpty()

    val followersList = follows.filter { it.targetId == uid }
        .mapNotNull { edge -> users.firstOrNull { it.uid.ifBlank { it.id } == edge.followerId } }
        .distinctBy { it.uid.ifBlank { it.id } }
    val followingList = follows.filter { it.followerId == uid }
        .mapNotNull { edge -> users.firstOrNull { it.uid.ifBlank { it.id } == edge.targetId } }
        .distinctBy { it.uid.ifBlank { it.id } }

    var activeTab by remember(uid) { mutableIntStateOf(0) }
    var showEditSheet by remember(uid) { mutableStateOf(false) }
    var showSafetySheet by remember(uid) { mutableStateOf(false) }
    var showFollowDialogTitle by remember(uid) { mutableStateOf<String?>(null) }
    var showReportDialog by remember(uid) { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        // Cover banner + overlapping avatar
        item(key = "profile_header") {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                ) {
                    ZuppyMediaImage(
                        mediaKey = profile.coverKey,
                        contentDescription = "Capa do perfil",
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Black.copy(alpha = 0.25f), MaterialTheme.colorScheme.background.copy(alpha = 0.78f))
                                )
                            )
                    )
                    if (onBack != null) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.45f))
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.cd_back), tint = Color.White)
                        }
                    }
                    if (isOwnProfile) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (canSeeAdmin) {
                                IconButton(
                                    onClick = onOpenAdmin,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(ZuppyAmber.copy(alpha = 0.9f))
                                        .testTag("profile_admin_button")
                                ) {
                                    Icon(Icons.Rounded.AdminPanelSettings, stringResource(R.string.cd_admin), tint = Color.Black)
                                }
                            }
                            IconButton(
                                onClick = { showSafetySheet = true },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.45f))
                            ) {
                                Icon(Icons.Rounded.Shield, stringResource(R.string.security_title), tint = Color.White)
                            }
                            IconButton(
                                onClick = onSwitchAccount,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.45f))
                                    .testTag("profile_switch_account_button")
                            ) {
                                Icon(Icons.Rounded.SwitchAccount, stringResource(R.string.cd_switch_account), tint = Color.White)
                            }
                            IconButton(
                                onClick = { signOutUser(credentialManager.value, scope) },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.45f))
                                    .testTag("sign_out_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, stringResource(R.string.sign_out), tint = Color.White)
                            }
                            IconButton(
                                onClick = onOpenMenu,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.55f))
                                    .testTag("profile_menu_button")
                            ) {
                                Icon(Icons.Rounded.Menu, stringResource(R.string.cd_menu), tint = Color.White)
                            }
                        }
                    }
                }

                // Avatar overlapping cover
                Box(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .offset(y = (-42).dp)
                ) {
                    ZuppyAvatar(
                        avatarKey = profile.avatarKey,
                        displayName = profile.displayName,
                        size = 86.dp,
                        showStoryRing = highlights.isNotEmpty(),
                        online = if (isOwnProfile) profile.online else (showOthersOnline && profile.online)
                    )
                }

                Column(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .offset(y = (-28).dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val activeBadge = profile.activeBadgeType()
                    var showBadgeMeaning by remember(profile.uid, activeBadge) { mutableStateOf(false) }
                    if (showBadgeMeaning && activeBadge != null) {
                        BadgeMeaningDialog(
                            badgeType = activeBadge,
                            ownerName = profile.displayName,
                            onDismiss = { showBadgeMeaning = false }
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(profile.displayName, style = MaterialTheme.typography.headlineMedium)
                        if (activeBadge != null) {
                            VerifiedBadge(
                                badgeType = activeBadge,
                                size = 18.dp,
                                onClick = { showBadgeMeaning = true }
                            )
                        }
                        if (profile.privateAccount) {
                            Icon(Icons.Rounded.Lock, "Conta privada", tint = ZuppyViolet, modifier = Modifier.size(18.dp))
                        }
                        if (profile.suspended) {
                            ZuppyPillBadge("Suspensa", MaterialTheme.colorScheme.error.copy(alpha = 0.2f), MaterialTheme.colorScheme.error)
                        }
                    }
                    if (activeBadge != null) {
                        BadgeTypePill(
                            badgeType = activeBadge,
                            onClick = { showBadgeMeaning = true }
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = if (isOwnProfile) {
                            Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSwitchAccount() }
                                .padding(vertical = 2.dp, horizontal = 2.dp)
                                .testTag("profile_handle_switch_account")
                        } else {
                            Modifier
                        }
                    ) {
                        Text(
                            text = "@${profile.handle}",
                            style = MaterialTheme.typography.labelLarge,
                            color = ZuppyMint
                        )
                        if (isOwnProfile) {
                            Icon(
                                imageVector = Icons.Rounded.SwitchAccount,
                                contentDescription = stringResource(R.string.cd_switch_account),
                                tint = ZuppyMint,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    if (profile.bio.isNotBlank()) {
                        Text(
                            text = profile.bio,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Stats row
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StatPill("${userPosts.size}", "Publicações", onClick = {})
                            StatPill("${profile.followersCount.coerceAtLeast(followersList.size.toLong())}", "Seguidores") {
                                showFollowDialogTitle = "Seguidores"
                            }
                            StatPill("${profile.followingCount.coerceAtLeast(followingList.size.toLong())}", "Seguindo") {
                                showFollowDialogTitle = "Seguindo"
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Action buttons
                    if (isOwnProfile) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { showEditSheet = true },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("edit_profile_button")
                                ) {
                                    Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Editar perfil")
                                }
                                if (canSeeAdmin) {
                                    OutlinedButton(
                                        onClick = onOpenAdmin,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.testTag("profile_admin_action_button")
                                    ) {
                                        Icon(Icons.Rounded.AdminPanelSettings, null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Admin")
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenVerification,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_verification_button")
                            ) {
                                Icon(Icons.Rounded.Verified, null, tint = ZuppyMint, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Selo de Autenticidade e Verificado")
                            }
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.toggleFollow(profile, isFollowing) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isFollowing) MaterialTheme.colorScheme.surfaceContainerHigh else ZuppyCoral
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (isFollowing) "Seguindo" else "Seguir")
                            }
                            OutlinedButton(
                                onClick = {
                                    viewModel.openChatWithUser(profile)
                                    onOpenMessages()
                                },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.Chat, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Mensagem")
                            }
                            IconButton(onClick = { showReportDialog = true }) {
                                Icon(Icons.Rounded.Flag, "Denunciar usuário", tint = ZuppyCoral)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = isBlocked,
                                onClick = { viewModel.toggleBlockUser(uid, isBlocked) },
                                label = { Text(if (isBlocked) "Desbloquear" else "Bloquear") },
                                leadingIcon = { Icon(Icons.Rounded.Block, null, modifier = Modifier.size(16.dp)) }
                            )
                            FilterChip(
                                selected = isRestricted,
                                onClick = { viewModel.toggleRestrictUser(uid, isRestricted) },
                                label = { Text(if (isRestricted) "Restrição ativa" else "Restringir") },
                                leadingIcon = { Icon(Icons.Rounded.Shield, null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                    }
                }
            }
        }

        // Permanent Highlights Row
        if (highlights.isNotEmpty()) {
            item(key = "highlights") {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    Text("Destaques", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(highlights, key = { it.id }) { story ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(72.dp)
                                    .clickable { onOpenStory(story) }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(62.dp)
                                        .border(2.dp, ZuppyStoryBrush, CircleShape)
                                        .padding(4.dp)
                                        .clip(CircleShape)
                                ) {
                                    ZuppyMediaImage(
                                        mediaKey = story.mediaKey,
                                        contentDescription = story.highlightTitle,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = story.highlightTitle.ifBlank { "Destaque" },
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Profile Tabs
        item(key = "tabs") {
            val tabItems = if (isOwnProfile) {
                listOf("Posts" to Icons.Rounded.GridOn, "Salvos" to Icons.Rounded.Bookmark, "Destaques" to Icons.Rounded.Star)
            } else {
                listOf("Posts" to Icons.Rounded.GridOn, "Destaques" to Icons.Rounded.Star)
            }
            TabRow(
                selectedTabIndex = activeTab.coerceIn(0, tabItems.lastIndex),
                modifier = Modifier.padding(top = 8.dp)
            ) {
                tabItems.forEachIndexed { idx, (label, icon) ->
                    Tab(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        text = { Text(label) },
                        icon = { Icon(icon, null, modifier = Modifier.size(18.dp)) }
                    )
                }
            }
        }

        val gridItems = when {
            activeTab == 0 -> userPosts.map { Triple(it.mediaKeys.firstOrNull().orEmpty(), it.caption, it) }
            isOwnProfile && activeTab == 1 -> savedPosts.map { Triple(it.mediaKeys.firstOrNull().orEmpty(), it.caption, it) }
            else -> highlights.map { Triple(it.mediaKey, it.highlightTitle, null) }
        }

        if (gridItems.isEmpty()) {
            item(key = "empty_grid") {
                EmptyStateCard(
                    icon = Icons.Rounded.GridOn,
                    title = "Nada por aqui ainda",
                    subtitle = if (activeTab == 1) "Salve suas publicações favoritas para acessá-las rapidamente." else "Suas publicações e destaques aparecerão nesta grade.",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            items(gridItems.chunked(3)) { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    row.forEach { (mediaKey, desc, postOpt) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = isOwnProfile && activeTab == 0 && postOpt != null) {
                                    if (postOpt != null) viewModel.togglePostPinned(postOpt)
                                }
                        ) {
                            ZuppyMediaImage(
                                mediaKey = mediaKey,
                                contentDescription = desc,
                                modifier = Modifier.matchParentSize()
                            )
                            if (postOpt?.pinned == true) {
                                Surface(
                                    color = Color.Black.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                ) {
                                    Text(
                                        text = "Fixado",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ZuppyAmber,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                    repeat(3 - row.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }

    // Edit Profile Modal Sheet
    if (showEditSheet) {
        EditProfileSheet(
            profile = profile,
            onDismiss = { showEditSheet = false },
            onSave = { name, handle, bio, avatar, cover, priv ->
                viewModel.updateProfile(name, handle, bio, avatar, cover, priv)
                showEditSheet = false
            }
        )
    }

    // Safety & Privacy Sheet
    if (showSafetySheet) {
        ModalBottomSheet(
            onDismissRequest = { showSafetySheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Segurança e Privacidade", style = MaterialTheme.typography.headlineMedium)
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("E-mail protegido (PII isolado)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = privateInfo?.email.orEmpty().ifBlank { viewModel.currentUser.email.orEmpty() },
                            style = MaterialTheme.typography.bodySmall,
                            color = ZuppyMint
                        )
                        Text(
                            text = "Seu e-mail nunca é exposto no perfil público — apenas você e o sistema de segurança têm acesso.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text("Contas bloqueadas: ${privateInfo?.blockedUserIds?.size ?: 0}", style = MaterialTheme.typography.bodyMedium)
                Text("Contas restringidas: ${privateInfo?.restrictedUserIds?.size ?: 0}", style = MaterialTheme.typography.bodyMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Conta privada")
                    Switch(
                        checked = profile.privateAccount,
                        onCheckedChange = {
                            viewModel.updateProfile(
                                profile.displayName, profile.handle, profile.bio,
                                profile.avatarKey, profile.coverKey, it
                            )
                        }
                    )
                }
            }
        }
    }

    // Followers / Following Dialog
    showFollowDialogTitle?.let { title ->
        val list = if (title == "Seguidores") followersList else followingList
        AlertDialog(
            onDismissRequest = { showFollowDialogTitle = null },
            title = { Text("$title (${list.size})") },
            text = {
                if (list.isEmpty()) {
                    Text("Nenhuma pessoa nesta lista ainda.")
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                        items(list, key = { it.uid.ifBlank { it.id } }) { user ->
                            val targetUserUid = user.uid.ifBlank { user.id }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = targetUserUid.isNotBlank()) {
                                        showFollowDialogTitle = null
                                        onOpenProfile(targetUserUid)
                                    }
                                    .testTag("follow_list_user_$targetUserUid")
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ZuppyAvatar(user.avatarKey, user.displayName, size = 38.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = user.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        user.activeBadgeType()?.let { badge ->
                                            VerifiedBadge(badgeType = badge, size = 15.dp)
                                        }
                                    }
                                    Text(
                                        text = "@${user.handle}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Abrir perfil de ${user.displayName}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFollowDialogTitle = null }) { Text("Fechar") }
            }
        )
    }

    if (showReportDialog) {
        ReportDialog(
            targetLabel = "@${profile.handle}",
            onDismiss = { showReportDialog = false },
            onSubmit = { reason ->
                viewModel.submitReport("USER", profile.uid, reason)
                showReportDialog = false
            }
        )
    }
}

@Composable
private fun StatPill(value: String, label: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProfileSheet(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, Boolean) -> Unit
) {
    var name by remember(profile.uid) { mutableStateOf(profile.displayName) }
    var handle by remember(profile.uid) { mutableStateOf(profile.handle) }
    var bio by remember(profile.uid) { mutableStateOf(profile.bio) }
    var avatarKey by remember(profile.uid) { mutableStateOf(profile.avatarKey) }
    var coverKey by remember(profile.uid) { mutableStateOf(profile.coverKey) }
    var privateAccount by remember(profile.uid) { mutableStateOf(profile.privateAccount) }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) avatarKey = uri.toString()
    }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) coverKey = uri.toString()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Editar perfil", style = MaterialTheme.typography.headlineMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f)
                ) { Text("Foto perfil") }
                OutlinedButton(
                    onClick = { coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f)
                ) { Text("Foto capa") }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ZuppyMediaCatalog.presetChoices, key = { it.first }) { (key, label) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .size(56.dp)
                            .border(
                                width = if (avatarKey == key) 2.5.dp else 1.dp,
                                color = if (avatarKey == key) ZuppyCoral else MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { avatarKey = key }
                    ) {
                        ZuppyMediaImage(key, label, Modifier.fillMaxSize())
                    }
                }
            }
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nome") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = handle, onValueChange = { handle = it }, label = { Text("Usuário (@)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Biografia") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Conta privada")
                Switch(checked = privateAccount, onCheckedChange = { privateAccount = it })
            }
            Button(
                onClick = { onSave(name, handle, bio, avatarKey, coverKey, privateAccount) },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) { Text("Salvar alterações") }
        }
    }
}
