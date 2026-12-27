package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwitchAccount
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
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
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.auth.signOutUser
import com.example.data.Post
import com.example.data.Story
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VerificationBadgeType
import com.example.data.ZuppyMediaCatalog
import com.example.data.buildVerifiedBadgeMap
import com.example.data.isCurrentlyOnline
import com.example.ui.ZuppyViewModel
import com.example.ui.components.BadgeMeaningDialog
import com.example.ui.components.BadgeTypePill
import com.example.ui.components.CreatorInsightsSheet
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MentionSuggestionsRow
import com.example.ui.components.MentionableText
import com.example.ui.components.PostViewerDialog
import com.example.ui.components.ProfileQrDialog
import com.example.ui.components.PromotePostDialog
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.ZuppyAvatar
import com.example.ui.components.ZuppyMediaImage
import com.example.ui.components.ZuppyPillBadge
import com.example.ui.components.applyMentionSuggestion
import com.example.ui.components.extractActiveMentionQuery
import com.example.ui.components.rememberPresenceNowMs
import com.example.ui.theme.ZuppyBlueGray
import com.example.ui.theme.ZuppyBrandBrush
import com.example.ui.theme.ZuppyCardBorder
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyDarkBg
import com.example.ui.theme.ZuppyDarkSurface
import com.example.ui.theme.ZuppyDarkSurfaceVariant
import com.example.ui.theme.ZuppyNeonBlue
import com.example.ui.theme.ZuppyPink
import com.example.ui.components.CreatorClubSubscribeDialog
import com.example.ui.components.SendGiftDialog
import com.example.ui.theme.ZuppyStoryBrush
import com.example.ui.theme.ZuppyViolet
import com.example.ui.theme.ZuppyVioletSoft
import com.example.util.MediaCompressor
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: ZuppyViewModel,
    targetUid: String?,
    onBack: (() -> Unit)? = null,
    onOpenAdmin: () -> Unit,
    onOpenVerification: () -> Unit,
    onOpenMonetization: () -> Unit = {},
    onOpenPremiumStore: () -> Unit = {},
    onOpenWallet: () -> Unit = {},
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
    val myMonetizationAccount by viewModel.myMonetizationAccountState.collectAsStateWithLifecycle()
    val myPremium by viewModel.myPremiumState.collectAsStateWithLifecycle()
    val myWallet by viewModel.myWalletState.collectAsStateWithLifecycle()
    val myEngagementRewards by viewModel.myEngagementRewardsState.collectAsStateWithLifecycle()
    val paidConfig by viewModel.paidEconomyConfigState.collectAsStateWithLifecycle()
    val myCreatorSubs by viewModel.myCreatorSubscriptionsState.collectAsStateWithLifecycle()
    var showGiftDialog by remember { mutableStateOf(false) }
    var showClubDialog by remember { mutableStateOf(false) }
    val canSeeAdmin = isAdmin || pendingAdminInvite != null

    val uid = targetUid ?: viewModel.currentUserId
    val isOwnProfile = uid == viewModel.currentUserId
    val showOthersOnline = (userSettingsState as? UiState.Success)?.data?.viewOthersOnlineStatus ?: true
    val showOwnOnline = (userSettingsState as? UiState.Success)?.data?.showOnlineStatus ?: true
    val presenceNowMs = rememberPresenceNowMs()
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
    val followsMe = follows.any { it.followerId == uid && it.targetId == viewModel.currentUserId }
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
    var showBannerSheet by remember(uid) { mutableStateOf(false) }
    var showSafetySheet by remember(uid) { mutableStateOf(false) }
    var showQrDialog by remember(uid) { mutableStateOf(false) }
    var showInsightsSheet by remember(uid) { mutableStateOf(false) }
    var managingPromoPost by remember(uid) { mutableStateOf<Post?>(null) }
    var showHighlightsManager by remember(uid) { mutableStateOf(false) }
    var showFollowDialogTitle by remember(uid) { mutableStateOf<String?>(null) }
    var showReportDialog by remember(uid) { mutableStateOf(false) }
    var viewingPostId by remember(uid) { mutableStateOf<String?>(null) }
    var commentingPostId by remember(uid) { mutableStateOf<String?>(null) }
    val likedPostIds by viewModel.likedPostIds.collectAsStateWithLifecycle()
    val verifiedBadgeMap = remember(users) { buildVerifiedBadgeMap(users) }
    val ownStories = remember(stories, uid) { stories.filter { it.authorId == uid } }
    val viewingPost = viewingPostId?.let { id -> posts.firstOrNull { it.id == id } }
    val commentingPost = commentingPostId?.let { id -> posts.firstOrNull { it.id == id } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        // Cover banner + overlapping avatar
        item(key = "profile_header") {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(168.dp)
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
                                    listOf(
                                        Color.Black.copy(alpha = 0.22f),
                                        MaterialTheme.colorScheme.background.copy(alpha = 0.85f)
                                    )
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
                                        .background(Color.Black.copy(alpha = 0.52f))
                                        .testTag("profile_admin_button")
                                ) {
                                    Icon(Icons.Rounded.AdminPanelSettings, stringResource(R.string.cd_admin), tint = ZuppyVioletSoft)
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
                                onClick = {
                                    signOutUser(
                                        credentialManager = credentialManager.value,
                                        scope = scope,
                                        onBeforeSignOut = { viewModel.markOfflineNow() }
                                    )
                                },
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
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ZuppyDarkBg.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { showBannerSheet = true }
                                .testTag("profile_change_banner_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoCamera,
                                    contentDescription = "Alterar banner",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Alterar banner",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                // Avatar overlapping cover with clean breathing room
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .offset(y = (-40).dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ZuppyAvatar(
                        avatarKey = profile.avatarKey,
                        displayName = profile.displayName,
                        size = 86.dp,
                        showStoryRing = highlights.isNotEmpty(),
                        online = if (isOwnProfile) {
                            showOwnOnline && profile.isCurrentlyOnline(presenceNowMs)
                        } else {
                            showOthersOnline && profile.isCurrentlyOnline(presenceNowMs)
                        }
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    val activeBadge = profile.activeBadgeType()
                    var showBadgeMeaning by remember(profile.uid, activeBadge) { mutableStateOf(false) }
                    if (showBadgeMeaning && activeBadge != null) {
                        BadgeMeaningDialog(
                            badgeType = activeBadge,
                            ownerName = profile.displayName,
                            onDismiss = { showBadgeMeaning = false }
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = profile.displayName,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (activeBadge != null) {
                                VerifiedBadge(
                                    badgeType = activeBadge,
                                    size = 18.dp,
                                    onClick = { showBadgeMeaning = true }
                                )
                            }
                            if (profile.privateAccount) {
                                Icon(Icons.Rounded.Lock, "Conta privada", tint = ZuppyVioletSoft, modifier = Modifier.size(16.dp))
                            }
                            if (profile.suspended) {
                                ZuppyPillBadge("Suspensa", MaterialTheme.colorScheme.error.copy(alpha = 0.2f), MaterialTheme.colorScheme.error)
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = if (isOwnProfile) {
                                Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onSwitchAccount() }
                                    .padding(vertical = 2.dp)
                                    .testTag("profile_handle_switch_account")
                            } else {
                                Modifier
                            }
                        ) {
                            Text(
                                text = "@${profile.handle}",
                                style = MaterialTheme.typography.labelLarge,
                                color = ZuppyNeonBlue
                            )
                            if (isOwnProfile) {
                                Icon(
                                    imageVector = Icons.Rounded.SwitchAccount,
                                    contentDescription = stringResource(R.string.cd_switch_account),
                                    tint = ZuppyNeonBlue,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }

                    if (profile.bio.isNotBlank()) {
                        MentionableText(
                            text = profile.bio,
                            users = users,
                            onOpenProfile = onOpenProfile,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    val safeBioLink = profile.bioLink.trim().takeIf {
                        it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)
                    }
                    if (safeBioLink != null) {
                        val displayLink = safeBioLink
                            .removePrefix("https://")
                            .removePrefix("http://")
                            .removePrefix("www.")
                            .trimEnd('/')
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ZuppyNeonBlue.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, ZuppyNeonBlue.copy(alpha = 0.28f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    runCatching {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeBioLink))
                                        context.startActivity(intent)
                                    }.onFailure {
                                        Toast.makeText(context, "Não foi possível abrir o link.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                .testTag("profile_bio_link_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Link,
                                    contentDescription = "Abrir link da bio",
                                    tint = ZuppyNeonBlue,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = displayLink,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ZuppyNeonBlue,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Stats card
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)),
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatPill(
                                value = "${userPosts.size}",
                                label = "Publicações",
                                modifier = Modifier.weight(1f),
                                onClick = {}
                            )
                            VerticalDivider(
                                modifier = Modifier.height(30.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                            )
                            StatPill(
                                value = "${profile.followersCount.coerceAtLeast(followersList.size.toLong())}",
                                label = "Seguidores",
                                modifier = Modifier.weight(1f)
                            ) {
                                showFollowDialogTitle = "Seguidores"
                            }
                            VerticalDivider(
                                modifier = Modifier.height(30.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                            )
                            StatPill(
                                value = "${profile.followingCount.coerceAtLeast(followingList.size.toLong())}",
                                label = "Seguindo",
                                modifier = Modifier.weight(1f)
                            ) {
                                showFollowDialogTitle = "Seguindo"
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Action buttons
                    if (isOwnProfile) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Primary gradient button: Editar perfil
                                val editShape = RoundedCornerShape(14.dp)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(editShape)
                                        .background(ZuppyBrandBrush)
                                        .clickable { showEditSheet = true }
                                        .testTag("edit_profile_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Rounded.Edit, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = "Editar perfil",
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1
                                        )
                                    }
                                }
                                // Secondary button: QR Code
                                OutlinedButton(
                                    onClick = { showQrDialog = true },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("profile_qr_button")
                                ) {
                                    Icon(Icons.Rounded.QrCode2, "QR Code do perfil", tint = ZuppyNeonBlue, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("QR Code", maxLines = 1)
                                }
                            }

                            // Dedicated Carteira & Extrato card on own profile
                            val accumulatedBrlCents = remember(myEngagementRewards) {
                                myEngagementRewards.filter { it.status == "CREDITED" }.sumOf { it.amountCents }
                            }
                            val todayBrlKey = remember {
                                java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(java.util.Date())
                            }
                            val todayBrlCents = remember(myEngagementRewards, todayBrlKey) {
                                myEngagementRewards.filter { it.status == "CREDITED" && it.dayKey == todayBrlKey }.sumOf { it.amountCents }
                            }
                            val walletEligible = remember(myMonetizationAccount, myEngagementRewards, follows, posts) {
                                viewModel.computeRewardsEligibility().allEligible
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MzNavyCard,
                                border = BorderStroke(
                                    1.dp,
                                    androidx.compose.ui.graphics.Brush.horizontalGradient(
                                        listOf(MzNeonBlue.copy(alpha = 0.65f), MzPink.copy(alpha = 0.45f))
                                    )
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onOpenWallet() }
                                    .testTag("profile_wallet_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(MzNeonBlue.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AccountBalanceWallet,
                                            contentDescription = "Carteira e Extrato",
                                            tint = MzNeonBlue,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "Carteira & Extrato",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(99.dp),
                                                color = (if (walletEligible) MzEmerald else MzAmber).copy(alpha = 0.16f)
                                            ) {
                                                Text(
                                                    text = if (walletEligible) "Liberado" else "18+ · 30d",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = if (walletEligible) MzEmerald else MzAmber,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${com.example.data.MonetizationFormatting.formatCentsBrl(accumulatedBrlCents)} · ${myWallet?.coinBalance ?: 0L} moedas" +
                                                if (todayBrlCents > 0L) " · Hoje +${com.example.data.MonetizationFormatting.formatCentsBrl(todayBrlCents)}" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MzEmerald
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MzNeonBlue
                                    )
                                }
                            }

                            // Monetização button exclusively on own profile for approved (or restricted to appeal) creators
                            if (myMonetizationAccount?.isApproved == true || myMonetizationAccount?.isRestricted == true) {
                                val restricted = myMonetizationAccount?.isRestricted == true
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (restricted) MzPink.copy(alpha = 0.16f) else MzNavyCard,
                                    border = BorderStroke(
                                        1.dp,
                                        if (restricted) MzPink.copy(alpha = 0.65f) else MzNeonBlue.copy(alpha = 0.55f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onOpenMonetization() }
                                        .testTag("profile_monetization_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MonetizationOn,
                                            contentDescription = "Monetização",
                                            tint = if (restricted) MzPink else MzNeonBlue,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (restricted) "Monetização restrita — recorrer" else "Monetização",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White
                                            )
                                            Text(
                                                text = if (restricted) "Veja o aviso de desmonetização e envie recurso"
                                                else "Ganhos, saldo, histórico e saques Pix",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MzMuted
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = if (restricted) MzPink else MzNeonBlue
                                        )
                                    }
                                }
                            }

                            // Zuppy Premium & Loja shortcut on own profile
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MzNavyCard,
                                border = BorderStroke(1.dp, MzViolet.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onOpenPremiumStore() }
                                    .testTag("profile_premium_store_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.WorkspacePremium, "Zuppy Premium", tint = MzPink, modifier = Modifier.size(22.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (myPremium?.isActive == true) "Zuppy Premium Ativo" else "Zuppy Premium & Loja",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                        Text(
                                            text = myPremium?.profileTagline?.takeIf { myPremium?.isActive == true && it.isNotBlank() }
                                                ?: "${myWallet?.coinBalance ?: 0L} moedas · temas e ícones exclusivos",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MzMuted
                                        )
                                    }
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MzNeonBlue)
                                }
                            }

                            // Discrete Creator Tools card (replaces loud teal Metrics button)
                            if (profile.canPromotePosts()) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Ferramentas do criador",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ZuppyBlueGray,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .minimumInteractiveComponentSize()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable { showInsightsSheet = true }
                                                    .testTag("profile_creator_insights_button")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Insights, null, tint = ZuppyNeonBlue, modifier = Modifier.size(16.dp))
                                                    Text(
                                                        text = "Métricas",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                        color = Color.White,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .minimumInteractiveComponentSize()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        val firstPost = userPosts.firstOrNull()
                                                        if (firstPost != null) {
                                                            managingPromoPost = firstPost
                                                        } else {
                                                            showInsightsSheet = true
                                                        }
                                                    }
                                                    .testTag("profile_promote_post_button")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Campaign, null, tint = ZuppyVioletSoft, modifier = Modifier.size(16.dp))
                                                    Text(
                                                        text = "Promover post",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                        color = Color.White,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val followShape = RoundedCornerShape(14.dp)
                            if (isFollowing) {
                                OutlinedButton(
                                    onClick = { viewModel.toggleFollow(profile, true) },
                                    shape = followShape,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Text("Seguindo", maxLines = 1)
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(followShape)
                                        .background(ZuppyBrandBrush)
                                        .clickable { viewModel.toggleFollow(profile, false) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (followsMe) "Seguir de volta" else "Seguir",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    viewModel.openChatWithUser(profile)
                                    onOpenMessages()
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Chat, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Mensagem")
                            }
                            IconButton(
                                onClick = { showQrDialog = true },
                                modifier = Modifier.testTag("other_profile_qr_button")
                            ) {
                                Icon(Icons.Rounded.QrCode2, "QR Code de @${profile.handle}", tint = ZuppyNeonBlue)
                            }
                            IconButton(onClick = { showReportDialog = true }) {
                                Icon(Icons.Rounded.Flag, "Denunciar usuário", tint = ZuppyPink)
                            }
                        }
                        val alreadySubscribedToCreator = myCreatorSubs.any { it.creatorId == uid && it.isActive }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showGiftDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MzPink.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(containerColor = MzNavyCard, contentColor = Color.White),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("profile_gift_button")
                            ) {
                                Icon(Icons.Rounded.CardGiftcard, null, tint = MzPink, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Presentear", maxLines = 1)
                            }
                            Button(
                                onClick = {
                                    if (alreadySubscribedToCreator) onOpenPremiumStore() else showClubDialog = true
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (alreadySubscribedToCreator) MzEmerald else MzViolet,
                                    contentColor = if (alreadySubscribedToCreator) Color.Black else Color.White
                                ),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("profile_club_button")
                            ) {
                                Icon(Icons.Rounded.WorkspacePremium, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (alreadySubscribedToCreator) "No Clube" else "Assinar Clube", maxLines = 1)
                            }
                        }
                        if (showGiftDialog) {
                            SendGiftDialog(
                                recipientName = profile.displayName.ifBlank { profile.handle },
                                coinBalance = myWallet?.coinBalance ?: 0L,
                                config = paidConfig,
                                onDismiss = { showGiftDialog = false },
                                onOpenStore = {
                                    showGiftDialog = false
                                    onOpenPremiumStore()
                                },
                                onSend = { gift ->
                                    viewModel.sendVirtualGift(
                                        recipientId = uid,
                                        recipientName = profile.displayName.ifBlank { profile.handle },
                                        targetType = "PROFILE",
                                        targetId = uid,
                                        gift = gift
                                    ) { ok -> if (ok) showGiftDialog = false }
                                }
                            )
                        }
                        if (showClubDialog) {
                            CreatorClubSubscribeDialog(
                                creator = profile,
                                config = paidConfig,
                                requireParentalPin = myWallet?.parentalControlEnabled == true && !myWallet?.parentalPinHash.isNullOrBlank(),
                                onDismiss = { showClubDialog = false },
                                onConfirm = { pin ->
                                    viewModel.subscribeToCreator(profile, pin) { ok -> if (ok) showClubDialog = false }
                                }
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                Triple(isBlocked, if (isBlocked) "Desbloquear" else "Bloquear", Icons.Rounded.Block) to { viewModel.toggleBlockUser(uid, isBlocked) },
                                Triple(isRestricted, if (isRestricted) "Restrição ativa" else "Restringir", Icons.Rounded.Shield) to { viewModel.toggleRestrictUser(uid, isRestricted) }
                            ).forEach { (item, action) ->
                                val (active, label, icon) = item
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (active) ZuppyPink.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, if (active) ZuppyPink.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable(onClick = action)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(icon, null, tint = if (active) ZuppyPink else ZuppyBlueGray, modifier = Modifier.size(15.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (active) ZuppyPink else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Permanent Highlights Row (cleanly separated from avatar offset)
        if (highlights.isNotEmpty() || isOwnProfile) {
            item(key = "highlights") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Destaques",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (isOwnProfile) {
                            TextButton(
                                onClick = { showHighlightsManager = true },
                                modifier = Modifier.testTag("manage_highlights_button")
                            ) {
                                Text(
                                    text = "Gerenciar",
                                    color = ZuppyNeonBlue,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (isOwnProfile) {
                            item(key = "add_highlight") {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(74.dp)
                                        .clickable { showHighlightsManager = true }
                                        .testTag("add_highlight_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(62.dp)
                                            .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "Fixar Story em Destaque",
                                            tint = ZuppyPink,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Text(
                                        text = "Novo",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                        items(highlights, key = { it.id }) { story ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(74.dp)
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
                                Spacer(modifier = Modifier.height(5.dp))
                                Text(
                                    text = story.highlightTitle.ifBlank { "Destaque" },
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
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
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = ZuppyPink,
                indicator = { tabPositions ->
                    val safeIdx = activeTab.coerceIn(0, tabPositions.lastIndex)
                    if (tabPositions.isNotEmpty()) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[safeIdx]),
                            height = 2.5.dp,
                            color = ZuppyPink
                        )
                    }
                },
                modifier = Modifier.padding(top = 8.dp)
            ) {
                tabItems.forEachIndexed { idx, (label, icon) ->
                    val selected = activeTab == idx
                    Tab(
                        selected = selected,
                        onClick = { activeTab = idx },
                        selectedContentColor = ZuppyPink,
                        unselectedContentColor = ZuppyBlueGray,
                        text = { Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                        icon = { Icon(icon, null, modifier = Modifier.size(18.dp)) }
                    )
                }
            }
        }

        val gridItems = when {
            activeTab == 0 -> userPosts.map { Triple(it.mediaKeys.firstOrNull().orEmpty(), it.caption, it as Any?) }
            isOwnProfile && activeTab == 1 -> savedPosts.map { Triple(it.mediaKeys.firstOrNull().orEmpty(), it.caption, it as Any?) }
            else -> highlights.map { Triple(it.mediaKey, it.highlightTitle, it as Any?) }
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
                    row.forEach { (mediaKey, desc, rawItem) ->
                        val postOpt = rawItem as? Post
                        val storyOpt = rawItem as? Story
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    when {
                                        postOpt != null -> {
                                            viewModel.checkPostLiked(postOpt.id)
                                            viewingPostId = postOpt.id
                                        }
                                        storyOpt != null -> onOpenStory(storyOpt)
                                    }
                                }
                                .testTag("profile_grid_item")
                        ) {
                            ZuppyMediaImage(
                                mediaKey = mediaKey,
                                contentDescription = desc.ifBlank { "Abrir publicação" },
                                modifier = Modifier.matchParentSize()
                            )
                            if (postOpt?.pinned == true) {
                                Surface(
                                    color = Color.Black.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp)
                                ) {
                                    Text(
                                        text = "Fixado",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ZuppyNeonBlue,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (isOwnProfile && activeTab == 0 && postOpt != null) {
                                IconButton(
                                    onClick = { viewModel.togglePostPinned(postOpt) },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .testTag("profile_grid_pin_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.62f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PushPin,
                                            contentDescription = if (postOpt.pinned) "Desafixar publicação" else "Fixar publicação no topo",
                                            tint = if (postOpt.pinned) ZuppyNeonBlue else Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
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

    // Post / Photo Viewer Dialog
    viewingPost?.let { post ->
        val isSaved = post.id in privateInfo?.savedPostIds.orEmpty()
        PostViewerDialog(
            post = post,
            authorBadge = verifiedBadgeMap[post.authorId],
            isOwnPost = post.authorId == viewModel.currentUserId,
            isLiked = post.id in likedPostIds,
            isSaved = isSaved,
            onDismiss = { viewingPostId = null },
            onToggleLike = { viewModel.toggleLikePost(post) },
            onOpenComments = { commentingPostId = post.id },
            onToggleSave = { viewModel.toggleSavePost(post.id, isSaved) },
            onTogglePin = { viewModel.togglePostPinned(post) },
            allUsers = users,
            onOpenMention = { mentionedUid ->
                viewingPostId = null
                onOpenProfile(mentionedUid)
            }
        )
    }

    commentingPost?.let { post ->
        CommentsSheet(
            title = "Comentários (${post.commentsCount})",
            commentsFlow = remember(post.id) { viewModel.observePostComments(post.id) },
            currentUid = viewModel.currentUser.uid,
            verifiedBadgeMap = verifiedBadgeMap,
            allUsers = users,
            onOpenProfile = { targetId ->
                commentingPostId = null
                onOpenProfile(targetId)
            },
            onDismiss = { commentingPostId = null },
            onSend = { text -> viewModel.addPostComment(post, text) },
            onReportComment = { comment, reason ->
                val snippet = comment.text.trim().take(80)
                val formatted = "[Comentário de @${comment.authorHandle}] $reason" +
                    if (snippet.isNotBlank()) " · \"$snippet\"" else ""
                viewModel.submitReport("COMMENT", comment.id, formatted.take(300))
            }
        )
    }

    // Edit Profile Modal Sheet
    if (showEditSheet) {
        EditProfileSheet(
            profile = profile,
            allUsers = users,
            currentUserId = viewModel.currentUserId,
            onDismiss = { showEditSheet = false },
            onSave = { name, handle, bio, bioLink, avatar, cover, priv ->
                viewModel.updateProfile(name, handle, bio, avatar, cover, priv, bioLink)
                showEditSheet = false
            }
        )
    }

    if (showBannerSheet && isOwnProfile) {
        BannerPickerSheet(
            currentCoverKey = profile.coverKey,
            onDismiss = { showBannerSheet = false },
            onSelectBanner = { newCoverKey ->
                viewModel.updateProfile(
                    displayName = profile.displayName,
                    handle = profile.handle,
                    bio = profile.bio,
                    avatarKey = profile.avatarKey,
                    coverKey = newCoverKey,
                    privateAccount = profile.privateAccount,
                    bioLink = profile.bioLink
                )
                showBannerSheet = false
            }
        )
    }

    if (showQrDialog) {
        ProfileQrDialog(
            profile = profile,
            onDismiss = { showQrDialog = false }
        )
    }

    if (showInsightsSheet) {
        val badge = profile.activeBadgeType()
        if (badge != null) {
            CreatorInsightsSheet(
                posts = userPosts,
                badgeType = badge,
                onManagePromotion = { post ->
                    showInsightsSheet = false
                    managingPromoPost = post
                },
                onDismiss = { showInsightsSheet = false }
            )
        }
    }

    managingPromoPost?.let { post ->
        val badge = profile.activeBadgeType()
        if (badge != null) {
            PromotePostDialog(
                post = post,
                badgeType = badge,
                onPromote = { label, hours -> viewModel.setPostPromoted(post, true, label, hours) },
                onStopPromotion = { viewModel.setPostPromoted(post, false) },
                onDismiss = { managingPromoPost = null }
            )
        }
    }

    if (showHighlightsManager && isOwnProfile) {
        HighlightsManagerDialog(
            stories = ownStories,
            onToggleHighlight = { story, title, permanent ->
                viewModel.toggleHighlight(story, title, permanent)
            },
            onDismiss = { showHighlightsManager = false }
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
                Text("Conta e segurança", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("E-mail protegido (PII isolado)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = privateInfo?.email.orEmpty().ifBlank { viewModel.currentUser.email.orEmpty() },
                            style = MaterialTheme.typography.bodySmall,
                            color = ZuppyNeonBlue
                        )
                        Text(
                            text = "Seu e-mail nunca é exposto no perfil público — apenas você e o sistema de segurança têm acesso.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                // Discrete verification entry moved here from main profile actions
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            showSafetySheet = false
                            onOpenVerification()
                        }
                        .testTag("profile_verification_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Verified, contentDescription = null, tint = ZuppyNeonBlue, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Selo de Autenticidade e Verificado", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Gerencie ou solicite a verificação da sua conta",
                                style = MaterialTheme.typography.bodySmall,
                                color = ZuppyBlueGray
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = ZuppyBlueGray)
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
                                profile.avatarKey, profile.coverKey, it, profile.bioLink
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
                                if (targetUserUid.isNotBlank() && targetUserUid != viewModel.currentUserId) {
                                    val rowIsFollowing = follows.any {
                                        it.followerId == viewModel.currentUserId && it.targetId == targetUserUid
                                    }
                                    val rowFollowsMe = follows.any {
                                        it.followerId == targetUserUid && it.targetId == viewModel.currentUserId
                                    }
                                    if (rowIsFollowing) {
                                        TextButton(
                                            onClick = { viewModel.toggleFollow(user, true) },
                                            modifier = Modifier.testTag("follow_list_action_$targetUserUid")
                                        ) {
                                            Text("Seguindo", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(ZuppyBrandBrush)
                                                .clickable { viewModel.toggleFollow(user, false) }
                                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                                .testTag("follow_list_action_$targetUserUid"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (rowFollowsMe) "Seguir de volta" else "Seguir",
                                                color = Color.White,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = "Abrir perfil de ${user.displayName}",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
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
private fun StatPill(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = ZuppyBlueGray,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProfileSheet(
    profile: UserProfile,
    allUsers: List<UserProfile> = emptyList(),
    currentUserId: String = "",
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember(profile.uid) { mutableStateOf(profile.displayName) }
    var handle by remember(profile.uid) { mutableStateOf(profile.handle) }
    var bio by remember(profile.uid) { mutableStateOf(profile.bio) }
    var bioLink by remember(profile.uid) { mutableStateOf(profile.bioLink) }
    var bioLinkError by remember(profile.uid) { mutableStateOf<String?>(null) }
    var avatarKey by remember(profile.uid) { mutableStateOf(profile.avatarKey) }
    var coverKey by remember(profile.uid) { mutableStateOf(profile.coverKey) }
    var privateAccount by remember(profile.uid) { mutableStateOf(profile.privateAccount) }
    var isSavingMedia by remember(profile.uid) { mutableStateOf(false) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ZuppyAvatar(
                    avatarKey = avatarKey,
                    displayName = name.ifBlank { profile.displayName },
                    size = 64.dp
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                ) {
                    ZuppyMediaImage(
                        mediaKey = coverKey,
                        contentDescription = "Capa do perfil",
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("edit_profile_pick_avatar_button")
                ) { Text("Foto perfil") }
                OutlinedButton(
                    onClick = { coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("edit_profile_pick_cover_button")
                ) { Text("Foto capa") }
            }
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nome") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = handle, onValueChange = { handle = it }, label = { Text("Usuário (@)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it },
                label = { Text("Biografia") },
                supportingText = { Text("Use @usuario para mencionar alguém na bio") },
                minLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_profile_bio_input")
            )
            val bioMentionQuery = remember(bio) { extractActiveMentionQuery(bio) }
            if (bioMentionQuery != null) {
                MentionSuggestionsRow(
                    query = bioMentionQuery,
                    users = allUsers,
                    currentUserId = currentUserId.ifBlank { profile.uid },
                    onSelect = { user ->
                        bio = applyMentionSuggestion(bio, user.handle)
                    }
                )
            }
            OutlinedTextField(
                value = bioLink,
                onValueChange = {
                    bioLink = it
                    bioLinkError = null
                },
                label = { Text("Link na bio (site, loja, canal)") },
                placeholder = { Text("https://seusite.com") },
                isError = bioLinkError != null,
                supportingText = bioLinkError?.let { err -> { Text(err) } },
                leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_profile_biolink_input")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Conta privada")
                Switch(checked = privateAccount, onCheckedChange = { privateAccount = it })
            }
            Button(
                enabled = !isSavingMedia,
                onClick = {
                    val trimmed = bioLink.trim()
                    val candidate = when {
                        trimmed.isEmpty() -> ""
                        trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true) -> trimmed
                        trimmed.contains("://") || trimmed.contains("javascript:", ignoreCase = true) || trimmed.contains("data:", ignoreCase = true) -> null
                        else -> "https://$trimmed"
                    }
                    if (candidate == null || (candidate.isNotEmpty() && !Regex("^https?://[^\\s]+$").matches(candidate))) {
                        bioLinkError = "Use um endereço válido começando com https://"
                    } else if (candidate.length > 200) {
                        bioLinkError = "O link deve ter no máximo 200 caracteres."
                    } else {
                        isSavingMedia = true
                        scope.launch {
                            val finalAvatar = MediaCompressor.ensureCloudMediaKey(
                                context = context,
                                rawKey = avatarKey,
                                maxDim = MediaCompressor.MAX_AVATAR_DIM,
                                maxChars = MediaCompressor.MAX_AVATAR_CHARS
                            ) ?: profile.avatarKey
                            val finalCover = MediaCompressor.ensureCloudMediaKey(
                                context = context,
                                rawKey = coverKey,
                                maxDim = MediaCompressor.MAX_COVER_DIM,
                                maxChars = MediaCompressor.MAX_COVER_CHARS
                            ) ?: profile.coverKey
                            isSavingMedia = false
                            onSave(name, handle, bio, candidate, finalAvatar, finalCover, privateAccount)
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) { Text(if (isSavingMedia) "Enviando imagens..." else "Salvar alterações") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BannerPickerSheet(
    currentCoverKey: String,
    onDismiss: () -> Unit,
    onSelectBanner: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isUploadingBanner by remember { mutableStateOf(false) }
    val bannerPresets = remember {
        ZuppyMediaCatalog.presetChoices.filter { (key, _) ->
            key in setOf("cover", "rooftop", "studio")
        }
    }
    val bannerPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null && !isUploadingBanner) {
            isUploadingBanner = true
            scope.launch {
                val uploaded = MediaCompressor.compressUriToDataUrl(
                    context = context,
                    uri = uri,
                    maxDim = MediaCompressor.MAX_COVER_DIM,
                    maxChars = MediaCompressor.MAX_COVER_CHARS
                )
                isUploadingBanner = false
                if (uploaded != null) {
                    onSelectBanner(uploaded)
                } else {
                    Toast.makeText(context, "Não foi possível preparar a imagem do banner.", Toast.LENGTH_SHORT).show()
                }
            }
        }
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Alterar banner do perfil",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Escolha uma foto da sua galeria ou um banner pronto da Zuppy.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            ) {
                ZuppyMediaImage(
                    mediaKey = currentCoverKey,
                    contentDescription = "Prévia do banner atual",
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, ZuppyDarkBg.copy(alpha = 0.72f))
                            )
                        )
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ZuppyDarkBg.copy(alpha = 0.75f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Prévia atual",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ZuppyBrandBrush)
                    .clickable {
                        bannerPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                    .testTag("banner_pick_gallery_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Escolher da galeria",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            Text(
                text = "Banners Zuppy",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                bannerPresets.forEach { (key, label) ->
                    val isSelected = currentCoverKey == key ||
                        (currentCoverKey.isBlank() && key == "cover")
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectBanner(key) }
                            .testTag("banner_preset_$key"),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) ZuppyPink else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(14.dp)
                                )
                        ) {
                            ZuppyMediaImage(
                                mediaKey = key,
                                contentDescription = label,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .clip(CircleShape)
                                        .background(ZuppyDarkBg.copy(alpha = 0.85f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Selecionado",
                                        tint = ZuppyPink,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) ZuppyPink else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (currentCoverKey.isNotBlank() && currentCoverKey != "cover") {
                TextButton(
                    onClick = { onSelectBanner("cover") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("banner_restore_default_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = ZuppyNeonBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Restaurar banner padrão",
                        color = ZuppyNeonBlue,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun HighlightsManagerDialog(
    stories: List<Story>,
    onToggleHighlight: (Story, String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var editingStory by remember { mutableStateOf<Story?>(null) }
    var titleInput by remember { mutableStateOf("Destaque") }
    val presetTitles = remember { listOf("Viagens", "Novidades", "Dicas", "Favoritos") }

    if (editingStory != null) {
        val story = editingStory!!
        AlertDialog(
            onDismissRequest = { editingStory = null },
            title = { Text("Título do Destaque") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it.take(30) },
                        label = { Text("Nome no perfil") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(presetTitles) { preset ->
                            FilterChip(
                                selected = titleInput == preset,
                                onClick = { titleInput = preset },
                                label = { Text(preset) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onToggleHighlight(story, titleInput.trim().ifBlank { "Destaque" }, true)
                        editingStory = null
                    }
                ) { Text("Fixar") }
            },
            dismissButton = {
                TextButton(onClick = { editingStory = null }) { Text("Cancelar") }
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Gerenciar Destaques") },
        text = {
            if (stories.isEmpty()) {
                Text(
                    "Publique um Story primeiro para fixá-lo nos Destaques do seu perfil.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(stories, key = { it.id }) { story ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ZuppyMediaImage(
                                    mediaKey = story.mediaKey,
                                    contentDescription = story.caption,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (story.permanentHighlight) story.highlightTitle.ifBlank { "Destaque" } else "Story ativo",
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = story.caption.ifBlank { if (story.permanentHighlight) "Fixado no perfil" else "Expira em 24h" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (story.permanentHighlight) {
                                    TextButton(onClick = { onToggleHighlight(story, "", false) }) {
                                        Text("Remover", color = MaterialTheme.colorScheme.error)
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            titleInput = story.highlightTitle.ifBlank { "Novidades" }
                                            editingStory = story
                                        },
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Fixar")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Concluir") }
        }
    )
}
