package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Drafts
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Send
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material.icons.rounded.AddReaction
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.COMMENT_REACTION_EMOJIS
import com.example.data.OfficialAnnouncement
import com.example.data.PollVote
import com.example.data.Post
import com.example.data.Story
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.formatRelativeTime
import com.example.ui.ZuppyViewModel
import com.example.ui.components.EmptyStateCard
import com.example.data.VerificationBadgeType
import com.example.data.buildVerifiedBadgeMap
import com.example.ui.components.BadgeMeaningDialog
import androidx.compose.material.icons.rounded.Insights
import com.example.ui.components.CreatorInsightsSheet
import com.example.ui.components.FloatingHeartOverlay
import com.example.ui.components.HeartBurstEvent
import com.example.ui.components.ZoomablePhotoDialog
import com.example.ui.components.MentionSuggestionsRow
import com.example.ui.components.MentionableText
import com.example.ui.components.PaidPostPromotionDialog
import com.example.ui.components.PromotePostDialog
import com.example.ui.components.SendGiftDialog
import com.example.ui.components.SharePostSheet
import com.example.ui.components.SponsoredAdCard
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.AiGeneratedBadge
import com.example.ui.components.AiTranslateActionChip
import com.example.ui.components.ZuppyAvatar
import com.example.ui.components.ZuppyMediaImage
import com.example.ui.components.ZuppyPillBadge
import com.example.ui.components.applyMentionSuggestion
import com.example.ui.components.extractActiveMentionQuery
import com.example.ui.theme.ZuppyBlueGray
import com.example.ui.theme.ZuppyBrandBrush
import com.example.ui.theme.ZuppyCardBorder
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyNeonBlue
import com.example.ui.theme.ZuppyPink
import com.example.ui.theme.ZuppyViolet
import com.example.ui.theme.ZuppyVioletSoft
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    viewModel: ZuppyViewModel,
    onOpenCreateStory: () -> Unit,
    onOpenCreateMode: (Int) -> Unit = { onOpenCreateStory() },
    onOpenStory: (Story) -> Unit,
    onOpenProfile: (String) -> Unit,
    onOpenPremiumStore: () -> Unit = {},
    onOpenHashtagInDiscover: ((String) -> Unit)? = null
) {
    val postsState by viewModel.feedPostsState.collectAsStateWithLifecycle()
    val announcementsState by viewModel.announcementsState.collectAsStateWithLifecycle()
    val storiesState by viewModel.storiesState.collectAsStateWithLifecycle()
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val followsState by viewModel.followsState.collectAsStateWithLifecycle()
    val privateInfoState by viewModel.privateInfoState.collectAsStateWithLifecycle()
    val likedPostIds by viewModel.likedPostIds.collectAsStateWithLifecycle()
    val activeHashtagFilter by viewModel.activeHashtagFilter.collectAsStateWithLifecycle()
    val aiConfig by viewModel.aiConfigState.collectAsStateWithLifecycle()

    val users = (usersState as? UiState.Success)?.data.orEmpty()
    val follows = (followsState as? UiState.Success)?.data.orEmpty()
    val followerIdsOfMe = remember(follows, viewModel.currentUserId) {
        follows.filter { it.targetId == viewModel.currentUserId }.map { it.followerId }.toSet()
    }
    val myUid = viewModel.currentUserId
    val followingIds = remember(follows, myUid) {
        follows.filter { it.followerId == myUid }.map { it.targetId }.toSet()
    }
    val verifiedBadgeMap = remember(users) { buildVerifiedBadgeMap(users) }
    val blockedIds = (privateInfoState as? UiState.Success)?.data?.blockedUserIds.orEmpty()
    val savedIds = (privateInfoState as? UiState.Success)?.data?.savedPostIds.orEmpty()
    val stories = (storiesState as? UiState.Success)?.data.orEmpty()
        .filter { it.authorId !in blockedIds }
    val activeAnnouncements = (announcementsState as? UiState.Success)?.data.orEmpty()
        .filter { it.active }
    val suggestedUsers = remember(users, followingIds, blockedIds, myUid) {
        users.filter {
            val uid = it.uid.ifBlank { it.id }
            uid.isNotBlank() && uid != myUid && uid !in followingIds && uid !in blockedIds && !it.banned
        }.sortedByDescending { it.followersCount }.take(10)
    }

    var dismissedAnnouncementIds by remember { mutableStateOf(setOf<String>()) }
    val topAnnouncement = activeAnnouncements.firstOrNull { it.id !in dismissedAnnouncementIds }

    var feedTab by remember { mutableIntStateOf(0) } // 0 = Para você, 1 = Seguindo, 2 = Enquetes
    var isRefreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    var commentingPost by remember { mutableStateOf<Post?>(null) }
    var sharingPost by remember { mutableStateOf<Post?>(null) }
    var promotingPost by remember { mutableStateOf<Post?>(null) }
    var showInsightsSheet by remember { mutableStateOf(false) }
    var editingPost by remember { mutableStateOf<Post?>(null) }
    var reportingPost by remember { mutableStateOf<Post?>(null) }
    var inspectingBadge by remember { mutableStateOf<Pair<VerificationBadgeType, String>?>(null) }
    val myVerifiedBadge = verifiedBadgeMap[myUid] ?: viewModel.currentProfile.activeBadgeType()
    val canIPromote = myVerifiedBadge != null
    val sponsoredAds by viewModel.sponsoredAdsState.collectAsStateWithLifecycle()
    val paidConfig by viewModel.paidEconomyConfigState.collectAsStateWithLifecycle()
    val myWallet by viewModel.myWalletState.collectAsStateWithLifecycle()
    val feedAd = remember(sponsoredAds, paidConfig.adsEnabled) {
        if (!paidConfig.adsEnabled) null
        else sponsoredAds.firstOrNull { it.status == "ACTIVE" && it.placement in setOf("FEED", "BOTH") }
    }
    var giftingPost by remember { mutableStateOf<Post?>(null) }
    var paidPromotingPost by remember { mutableStateOf<Post?>(null) }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            scope.launch {
                isRefreshing = true
                delay(550)
                isRefreshing = false
            }
        },
        modifier = Modifier.fillMaxSize()
    ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        if (topAnnouncement != null) {
            item(key = "announcement_${topAnnouncement.id}") {
                val accent = when (topAnnouncement.severity) {
                    "ALERT" -> ZuppyPink
                    "UPDATE" -> ZuppyNeonBlue
                    else -> ZuppyVioletSoft
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("official_announcement_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Campaign,
                            contentDescription = "Aviso oficial",
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = topAnnouncement.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = topAnnouncement.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { dismissedAnnouncementIds = dismissedAnnouncementIds + topAnnouncement.id }
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Dispensar aviso")
                        }
                    }
                }
            }
        }

        // Stories Tray
        item(key = "stories_tray") {
            StoriesTray(
                currentProfile = viewModel.currentProfile,
                stories = stories,
                verifiedBadgeMap = verifiedBadgeMap,
                onCreateStory = onOpenCreateStory,
                onOpenStory = onOpenStory
            )
        }

        // Clean quick-action shortcuts
        item(key = "quick_shortcuts") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val shortcuts = listOf(
                    Triple(0, "Novo post", Icons.Rounded.Add),
                    Triple(3, "Enquete", Icons.Rounded.Poll),
                    Triple(1, "Story", Icons.Rounded.AutoAwesome),
                    Triple(4, "Rascunhos", Icons.Rounded.Drafts)
                )
                items(shortcuts, key = { it.first }) { (mode, label, icon) ->
                    val isPrimary = mode == 0
                    val pillShape = RoundedCornerShape(999.dp)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(pillShape)
                            .clickable { onOpenCreateMode(mode) }
                            .testTag("feed_shortcut_$mode"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .then(
                                    if (isPrimary) {
                                        Modifier
                                            .clip(pillShape)
                                            .background(ZuppyBrandBrush)
                                    } else {
                                        Modifier
                                            .clip(pillShape)
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                    }
                                )
                        ) {
                            Surface(
                                shape = pillShape,
                                color = Color.Transparent,
                                border = if (isPrimary) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (isPrimary) Color.White else when (mode) {
                                            3 -> ZuppyNeonBlue
                                            1 -> ZuppyVioletSoft
                                            else -> ZuppyPink
                                        },
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontSize = 13.sp,
                                            fontWeight = if (isPrimary) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        color = if (isPrimary) Color.White else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Feed tabs: Para você / Seguindo / Enquetes
        item(key = "feed_mode_tabs") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("Para você", "Seguindo", "Enquetes").forEachIndexed { idx, label ->
                    val selected = feedTab == idx
                    val tabShape = RoundedCornerShape(999.dp)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(tabShape)
                            .clickable { feedTab = idx }
                            .testTag("feed_tab_$idx"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier.then(
                                if (selected) {
                                    Modifier
                                        .clip(tabShape)
                                        .background(ZuppyBrandBrush)
                                } else {
                                    Modifier
                                        .clip(tabShape)
                                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
                                }
                            )
                        ) {
                            Surface(
                                shape = tabShape,
                                color = Color.Transparent,
                                border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 13.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) Color.White else ZuppyBlueGray,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!activeHashtagFilter.isNullOrBlank()) {
            val activeTag = activeHashtagFilter!!
            item(key = "feed_active_hashtag_chip") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ZuppyNeonBlue.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ZuppyNeonBlue.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("feed_active_hashtag_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Filtrando por #$activeTag",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = ZuppyNeonBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (onOpenHashtagInDiscover != null) {
                            TextButton(onClick = { onOpenHashtagInDiscover(activeTag) }) {
                                Text("Explorar", color = ZuppyVioletSoft)
                            }
                        }
                        IconButton(
                            onClick = { viewModel.setFeedHashtagFilter(null) },
                            modifier = Modifier.testTag("clear_feed_hashtag_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Limpar filtro de hashtag",
                                tint = ZuppyNeonBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        when (val state = postsState) {
            is UiState.Loading -> {
                item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = ZuppyCoral)
                    }
                }
            }

            is UiState.Error -> {
                item(key = "error") {
                    EmptyStateCard(
                        icon = Icons.Rounded.Flag,
                        title = "Ops, erro ao carregar feed",
                        subtitle = state.message,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            is UiState.Success -> {
                val basePosts = state.data.filter { it.authorId !in blockedIds }
                val tabPosts = when (feedTab) {
                    1 -> basePosts.filter { it.authorId in followingIds || it.authorId == myUid }
                    2 -> basePosts.filter { it.hasPoll() }
                    else -> basePosts.sortedByDescending { it.isActivelyPromoted() }
                }
                val visiblePosts = if (!activeHashtagFilter.isNullOrBlank()) {
                    val needle = activeHashtagFilter!!.lowercase()
                    tabPosts.filter { post ->
                        post.hashtags.any { it.trim().removePrefix("#").equals(needle, ignoreCase = true) } ||
                            post.caption.contains("#$needle", ignoreCase = true)
                    }
                } else {
                    tabPosts
                }
                if (visiblePosts.isEmpty()) {
                    item(key = "empty_feed") {
                        EmptyStateCard(
                            icon = when (feedTab) {
                                1 -> Icons.Rounded.PersonAdd
                                2 -> Icons.Rounded.Poll
                                else -> Icons.Rounded.AutoAwesome
                            },
                            title = when (feedTab) {
                                1 -> "Nada de quem você segue ainda"
                                2 -> "Nenhuma enquete por aqui ainda"
                                else -> stringResource(R.string.empty_feed_title)
                            },
                            subtitle = when (feedTab) {
                                1 -> "Siga mais pessoas nas sugestões abaixo para ver as publicações delas aqui."
                                2 -> "Crie uma enquete rápida para saber a opinião da galera no Zuppy."
                                else -> stringResource(R.string.empty_feed_desc)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            when (feedTab) {
                                1 -> Button(
                                    onClick = { feedTab = 0 },
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.testTag("switch_to_for_you_button")
                                ) {
                                    Text("Explorar Para você")
                                }
                                2 -> Button(
                                    onClick = { onOpenCreateMode(3) },
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.testTag("create_poll_from_empty_button")
                                ) {
                                    Text("Criar enquete")
                                }
                                else -> Button(
                                    onClick = { viewModel.publishStarterPack() },
                                    modifier = Modifier.testTag("publish_starter_pack_button"),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Text("Publicar boas-vindas com 1 toque")
                                }
                            }
                        }
                    }
                    if (suggestedUsers.isNotEmpty() && feedTab != 2) {
                        item(key = "suggested_users_empty") {
                            SuggestedUsersSection(
                                users = suggestedUsers,
                                followerIdsOfMe = followerIdsOfMe,
                                verifiedBadgeMap = verifiedBadgeMap,
                                onFollow = { target -> viewModel.toggleFollow(target, false) },
                                onOpenProfile = onOpenProfile
                            )
                        }
                    }
                } else {
                    visiblePosts.forEachIndexed { index, post ->
                        if (feedTab == 0 && index == 1 && suggestedUsers.isNotEmpty()) {
                            item(key = "suggested_users_inline") {
                                SuggestedUsersSection(
                                    users = suggestedUsers,
                                    followerIdsOfMe = followerIdsOfMe,
                                    verifiedBadgeMap = verifiedBadgeMap,
                                    onFollow = { target -> viewModel.toggleFollow(target, false) },
                                    onOpenProfile = onOpenProfile
                                )
                            }
                        }
                        if (feedTab == 0 && index == 2 && feedAd != null) {
                            item(key = "sponsored_feed_ad_${feedAd.id}") {
                                SponsoredAdCard(
                                    ad = feedAd,
                                    onImpression = { viewModel.trackAdImpression(feedAd.id) },
                                    onClickCta = {
                                        viewModel.trackAdClick(feedAd.id)
                                        val targetUser = users.firstOrNull { it.handle.equals(feedAd.advertiserHandle, ignoreCase = true) }
                                        if (targetUser != null) onOpenProfile(targetUser.uid.ifBlank { targetUser.id })
                                        else onOpenPremiumStore()
                                    }
                                )
                            }
                        }
                        item(key = post.id) {
                            val author = users.firstOrNull { it.uid == post.authorId }
                            LaunchedEffect(post.id) {
                                viewModel.checkPostLiked(post.id)
                                viewModel.recordPromoView(post)
                                viewModel.recordPostWatchReward(post)
                            }
                            val pollVotes by remember(post.id, post.pollQuestion) {
                                if (post.hasPoll()) viewModel.observePollVotes(post.id)
                                else kotlinx.coroutines.flow.flowOf(emptyList())
                            }.collectAsStateWithLifecycle(initialValue = emptyList())
                            PostCard(
                                post = post,
                                isOwnPost = post.authorId == viewModel.currentUserId,
                                badgeType = author?.activeBadgeType(),
                                isLiked = post.id in likedPostIds,
                                isSaved = post.id in savedIds,
                                myUid = viewModel.currentUserId,
                                allUsers = users,
                                onOpenMention = onOpenProfile,
                                onOpenHashtag = { tag -> viewModel.setFeedHashtagFilter(tag) },
                                canPromote = canIPromote && post.authorId == viewModel.currentUserId,
                                pollVotes = pollVotes,
                                onVotePoll = { idx -> viewModel.voteOnPoll(post.id, idx) },
                                onTogglePin = { viewModel.togglePostPinned(post) },
                                onPromote = { promotingPost = post },
                                onOpenMetrics = { showInsightsSheet = true },
                                onLike = { viewModel.toggleLikePost(post) },
                                onComment = {
                                    viewModel.recordPromoClick(post)
                                    commentingPost = post
                                },
                                onShare = {
                                    viewModel.recordPromoClick(post)
                                    sharingPost = post
                                },
                                onGift = if (paidConfig.giftsEnabled && post.authorId != viewModel.currentUserId) {
                                    { giftingPost = post }
                                } else null,
                                onSave = { viewModel.toggleSavePost(post.id, post.id in savedIds) },
                                onOpenAuthor = {
                                    viewModel.recordPromoClick(post)
                                    onOpenProfile(post.authorId)
                                },
                                onInspectBadge = { badge -> inspectingBadge = badge to post.authorName },
                                onEdit = { editingPost = post },
                                onDelete = { viewModel.deletePost(post) },
                                onReport = { reportingPost = post },
                                showTranslateAi = aiConfig.translationEnabled && post.caption.isNotBlank(),
                                onTranslateCaption = { original, done ->
                                    viewModel.translateTextWithAi(original) { res ->
                                        done(res.map { it.text })
                                    }
                                }
                            )
                        }
                    }
                    if ((feedTab == 0 && visiblePosts.size <= 1) || (feedTab == 1 && visiblePosts.size <= 3)) {
                        if (suggestedUsers.isNotEmpty()) {
                            item(key = "suggested_users_tail") {
                                SuggestedUsersSection(
                                    users = suggestedUsers,
                                    followerIdsOfMe = followerIdsOfMe,
                                    verifiedBadgeMap = verifiedBadgeMap,
                                    onFollow = { target -> viewModel.toggleFollow(target, false) },
                                    onOpenProfile = onOpenProfile
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    }

    // Comments Bottom Sheet
    commentingPost?.let { post ->
        CommentsSheet(
            title = "Comentários (${post.commentsCount})",
            commentsFlow = remember(post.id) { viewModel.observePostComments(post.id) },
            currentUid = viewModel.currentUser.uid,
            verifiedBadgeMap = verifiedBadgeMap,
            allUsers = users,
            onOpenProfile = { targetId ->
                commentingPost = null
                onOpenProfile(targetId)
            },
            onOpenHashtag = { tag ->
                commentingPost = null
                viewModel.setFeedHashtagFilter(tag)
            },
            onDismiss = { commentingPost = null },
            onSend = { text -> viewModel.addPostComment(post, text) },
            onToggleLikeComment = { comment -> viewModel.toggleCommentLike(post.id, comment) },
            onReactComment = { comment, emoji -> viewModel.toggleCommentReaction(post.id, comment, emoji) },
            onReportComment = { comment, reason ->
                val snippet = comment.text.trim().take(80)
                val formatted = "[Comentário de @${comment.authorHandle}] $reason" +
                    if (snippet.isNotBlank()) " · \"$snippet\"" else ""
                viewModel.submitReport("COMMENT", comment.id, formatted.take(300))
                if (aiConfig.moderationEnabled && comment.text.isNotBlank()) {
                    viewModel.scanContentForHumanReview(
                        contentType = "COMMENT",
                        contentId = comment.id,
                        authorId = comment.authorId,
                        authorHandle = comment.authorHandle,
                        textToAnalyze = comment.text
                    ) {}
                }
            },
            onTranslateComment = if (aiConfig.translationEnabled) {
                { text, done ->
                    viewModel.translateTextWithAi(text) { res -> done(res.map { it.text }) }
                }
            } else null
        )
    }

    // Share Post Sheet (Direct to Messages or Link)
    sharingPost?.let { post ->
        SharePostSheet(
            post = post,
            users = users,
            currentUid = viewModel.currentUserId,
            blockedIds = blockedIds,
            verifiedBadgeMap = verifiedBadgeMap,
            onSendToUser = { target, note -> viewModel.sharePostToUser(post, target, note) },
            onIncrementLinkShare = { viewModel.sharePost(post) },
            onDismiss = { sharingPost = null }
        )
    }

    inspectingBadge?.let { (badge, ownerName) ->
        BadgeMeaningDialog(
            badgeType = badge,
            ownerName = ownerName,
            onDismiss = { inspectingBadge = null }
        )
    }

    promotingPost?.let { post ->
        val badge = myVerifiedBadge
        if (badge != null) {
            PromotePostDialog(
                post = post,
                badgeType = badge,
                onPromote = { label, hours -> viewModel.setPostPromoted(post, true, label, hours) },
                onStopPromotion = { viewModel.setPostPromoted(post, false) },
                onDismiss = { promotingPost = null }
            )
        } else {
            paidPromotingPost = post
            promotingPost = null
        }
    }

    paidPromotingPost?.let { post ->
        PaidPostPromotionDialog(
            post = post,
            config = paidConfig,
            requireParentalPin = myWallet?.parentalControlEnabled == true && !myWallet?.parentalPinHash.isNullOrBlank(),
            onDismiss = { paidPromotingPost = null },
            onSubmit = { label, objective, accountType, hours, pin ->
                viewModel.submitPaidPromotionOrder(post, label, objective, accountType, hours, pin) { ok ->
                    if (ok) paidPromotingPost = null
                }
            }
        )
    }

    giftingPost?.let { post ->
        SendGiftDialog(
            recipientName = post.authorName.ifBlank { "Criador" },
            coinBalance = myWallet?.coinBalance ?: 0L,
            config = paidConfig,
            onDismiss = { giftingPost = null },
            onOpenStore = {
                giftingPost = null
                onOpenPremiumStore()
            },
            onSend = { gift ->
                viewModel.sendVirtualGift(
                    recipientId = post.authorId,
                    recipientName = post.authorName.ifBlank { "Criador" },
                    targetType = "POST",
                    targetId = post.id,
                    gift = gift
                ) { ok -> if (ok) giftingPost = null }
            }
        )
    }

    if (showInsightsSheet) {
        val badge = myVerifiedBadge
        if (badge != null) {
            val allPosts = (postsState as? UiState.Success)?.data.orEmpty()
            CreatorInsightsSheet(
                posts = allPosts.filter { it.authorId == viewModel.currentUserId },
                badgeType = badge,
                onManagePromotion = { post ->
                    showInsightsSheet = false
                    promotingPost = post
                },
                onDismiss = { showInsightsSheet = false }
            )
        }
    }

    // Edit Post Dialog
    editingPost?.let { post ->
        var caption by remember(post.id) { mutableStateOf(post.caption) }
        var location by remember(post.id) { mutableStateOf(post.location) }
        AlertDialog(
            onDismissRequest = { editingPost = null },
            title = { Text("Editar publicação") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = caption,
                        onValueChange = { caption = it },
                        label = { Text("Legenda, #hashtags e @menções") },
                        supportingText = { Text("Use @usuario para mencionar alguém") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val editMentionQuery = remember(caption) { extractActiveMentionQuery(caption) }
                    if (editMentionQuery != null) {
                        MentionSuggestionsRow(
                            query = editMentionQuery,
                            users = users,
                            currentUserId = viewModel.currentUserId,
                            onSelect = { user ->
                                caption = applyMentionSuggestion(caption, user.handle)
                            }
                        )
                    }
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text("Localização") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.editPost(post.id, caption, location)
                    editingPost = null
                }) { Text("Salvar") }
            },
            dismissButton = {
                TextButton(onClick = { editingPost = null }) { Text("Cancelar") }
            }
        )
    }

    // Report Post Dialog
    reportingPost?.let { post ->
        ReportDialog(
            targetLabel = "publicação de @${post.authorHandle}",
            onDismiss = { reportingPost = null },
            onSubmit = { reason ->
                viewModel.submitReport("POST", post.id, reason)
                reportingPost = null
            }
        )
    }
}

@Composable
private fun StoriesTray(
    currentProfile: UserProfile,
    stories: List<Story>,
    verifiedBadgeMap: Map<String, VerificationBadgeType> = emptyMap(),
    onCreateStory: () -> Unit,
    onOpenStory: (Story) -> Unit
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 8.dp),
        contentPadding = PaddingValues(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "add_story") {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(74.dp)
                    .clickable(onClick = onCreateStory)
                    .testTag("add_story_button")
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    ZuppyAvatar(
                        avatarKey = currentProfile.avatarKey,
                        displayName = "Seu story",
                        size = 56.dp,
                        showStoryRing = true
                    )
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.background)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(ZuppyBrandBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Adicionar story",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Seu story",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }

        items(stories, key = { it.id }) { story ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(74.dp)
                    .clickable { onOpenStory(story) }
            ) {
                ZuppyAvatar(
                    avatarKey = story.authorAvatarKey,
                    displayName = story.authorName,
                    size = 56.dp,
                    showStoryRing = true
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = story.authorHandle.ifBlank { story.authorName },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    verifiedBadgeMap[story.authorId]?.let { badge ->
                        Spacer(modifier = Modifier.width(2.dp))
                        VerifiedBadge(badgeType = badge, size = 12.dp)
                    }
                }
            }
        }
    }
}

@Composable
fun PostCard(
    post: Post,
    isOwnPost: Boolean,
    badgeType: VerificationBadgeType? = null,
    isLiked: Boolean,
    isSaved: Boolean,
    myUid: String = "",
    allUsers: List<UserProfile> = emptyList(),
    onOpenMention: ((String) -> Unit)? = null,
    onOpenHashtag: ((String) -> Unit)? = null,
    canPromote: Boolean = false,
    pollVotes: List<PollVote> = emptyList(),
    onVotePoll: (Int) -> Unit = {},
    onTogglePin: () -> Unit = {},
    onPromote: (() -> Unit)? = null,
    onOpenMetrics: (() -> Unit)? = null,
    onLike: () -> Unit,
    onComment: () -> Unit,
    onShare: () -> Unit,
    onGift: (() -> Unit)? = null,
    onSave: () -> Unit,
    onOpenAuthor: () -> Unit,
    onInspectBadge: ((VerificationBadgeType) -> Unit)? = null,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onReport: () -> Unit,
    showTranslateAi: Boolean = false,
    onTranslateCaption: ((String, (Result<String>) -> Unit) -> Unit)? = null
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var zoomedSlideIndex by remember { mutableStateOf<Int?>(null) }
    val heartBursts = remember { mutableStateListOf<HeartBurstEvent>() }
    var nextHeartId by remember { mutableLongStateOf(0L) }
    val haptic = LocalHapticFeedback.current
    val isPromoted = post.isActivelyPromoted()
    val promoAccent = ZuppyVioletSoft
    val cardShape = RoundedCornerShape(22.dp)
    val relativeTime = formatRelativeTime(post.createdAt)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        shape = cardShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isPromoted) 1.dp else 0.85.dp,
            color = if (isPromoted) ZuppyVioletSoft.copy(alpha = 0.42f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.78f)
        ),
        tonalElevation = 1.dp
    ) {
        Column {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenAuthor),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ZuppyAvatar(
                        avatarKey = post.authorAvatarKey,
                        displayName = post.authorName,
                        size = 42.dp,
                        showStoryRing = false
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = post.authorName,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (badgeType != null) {
                                VerifiedBadge(
                                    badgeType = badgeType,
                                    size = 16.dp,
                                    onClick = onInspectBadge?.let { cb -> { cb(badgeType) } }
                                )
                            }
                            if (post.pinned) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = ZuppyViolet.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "Fixado",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = ZuppyVioletSoft,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (isPromoted) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = ZuppyViolet.copy(alpha = 0.14f),
                                    border = BorderStroke(0.75.dp, ZuppyVioletSoft.copy(alpha = 0.28f)),
                                    modifier = Modifier.testTag("promoted_badge_${post.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Campaign,
                                            contentDescription = null,
                                            tint = ZuppyVioletSoft,
                                            modifier = Modifier.size(10.dp)
                                        )
                                        Text(
                                            text = "Promovido",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Medium
                                            ),
                                            color = ZuppyVioletSoft,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (post.location.isNotBlank()) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = ZuppyNeonBlue,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "${post.location} · $relativeTime",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = ZuppyBlueGray,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Text(
                                    text = "@${post.authorHandle} · $relativeTime",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = ZuppyBlueGray,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.cd_more_options)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        if (isOwnPost) {
                            if (canPromote && onPromote != null) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (isPromoted) "Gerenciar promoção" else "Promover publicação",
                                            fontWeight = FontWeight.SemiBold,
                                            color = promoAccent
                                        )
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.Campaign, null, tint = promoAccent) },
                                    onClick = {
                                        menuExpanded = false
                                        onPromote()
                                    },
                                    modifier = Modifier.testTag("menu_promote_post_${post.id}")
                                )
                                if (post.promoted && onOpenMetrics != null) {
                                    DropdownMenuItem(
                                        text = { Text("Ver métricas (${post.promoViewsCount} views)") },
                                        leadingIcon = { Icon(Icons.Rounded.Insights, null, tint = promoAccent) },
                                        onClick = {
                                            menuExpanded = false
                                            onOpenMetrics()
                                        },
                                        modifier = Modifier.testTag("menu_metrics_post_${post.id}")
                                    )
                                }
                            }
                            DropdownMenuItem(
                                text = { Text(if (post.pinned) "Desafixar do perfil" else "Fixar no topo do perfil") },
                                leadingIcon = { Icon(Icons.Rounded.PushPin, null) },
                                onClick = {
                                    menuExpanded = false
                                    onTogglePin()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Editar publicação") },
                                leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                                onClick = {
                                    menuExpanded = false
                                    onEdit()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Excluir", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    menuExpanded = false
                                    onDelete()
                                }
                            )
                        } else {
                            DropdownMenuItem(
                                text = { Text("Denunciar conteúdo") },
                                leadingIcon = { Icon(Icons.Rounded.Flag, null, tint = ZuppyCoral) },
                                onClick = {
                                    menuExpanded = false
                                    onReport()
                                }
                            )
                        }
                    }
                }
            }

            // Media (Single / Carousel)
            val slides = post.mediaKeys.ifEmpty { listOf("rooftop") }
            val pagerState = rememberPagerState(pageCount = { slides.size })
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3.4f)
                    .padding(horizontal = 10.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .pointerInput(post.id, isLiked, pagerState.currentPage) {
                        detectTapGestures(
                            onTap = {
                                zoomedSlideIndex = pagerState.currentPage
                            },
                            onDoubleTap = { tapOffset ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                nextHeartId += 1L
                                heartBursts.add(
                                    HeartBurstEvent(
                                        id = nextHeartId,
                                        origin = tapOffset
                                    )
                                )
                                if (!isLiked) onLike()
                            }
                        )
                    }
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    ZuppyMediaImage(
                        mediaKey = slides[page],
                        contentDescription = post.caption,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (slides.size > 1) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.62f),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "${pagerState.currentPage + 1}/${slides.size}",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Floating double-tap heart burst anchored to the tap location
                FloatingHeartOverlay(
                    events = heartBursts,
                    onEventFinished = { finishedId ->
                        heartBursts.removeAll { it.id == finishedId }
                    },
                    modifier = Modifier.testTag("floating_heart_overlay_${post.id}")
                )
            }

            zoomedSlideIndex?.let { startPage ->
                ZoomablePhotoDialog(
                    mediaKeys = slides,
                    initialPage = startPage,
                    contentDescription = post.caption.ifBlank { "Foto da publicação" },
                    onDismiss = { zoomedSlideIndex = null }
                )
            }

            // Carousel indicator dots
            if (slides.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(slides.size) { idx ->
                        val active = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .height(6.dp)
                                .width(if (active) 20.dp else 6.dp)
                                .clip(CircleShape)
                                .then(
                                    if (active) Modifier.background(ZuppyBrandBrush)
                                    else Modifier.background(MaterialTheme.colorScheme.outlineVariant)
                                )
                        )
                    }
                }
            }

            // Action row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onLike, modifier = Modifier.testTag("like_post_${post.id}")) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = stringResource(R.string.cd_like),
                        tint = if (isLiked) ZuppyPink else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(
                    text = post.likesCount.toString(),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = if (isLiked) ZuppyPink else ZuppyBlueGray
                )
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(onClick = onComment, modifier = Modifier.testTag("comment_post_${post.id}")) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = stringResource(R.string.cd_comment),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(
                    text = post.commentsCount.toString(),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = ZuppyBlueGray
                )
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(onClick = onShare) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = stringResource(R.string.cd_share),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
                if (onGift != null) {
                    IconButton(onClick = onGift, modifier = Modifier.testTag("gift_post_${post.id}")) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = "Enviar presente virtual",
                            tint = ZuppyPink,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onSave, modifier = Modifier.testTag("save_post_${post.id}")) {
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = stringResource(R.string.cd_save),
                        tint = if (isSaved) ZuppyNeonBlue else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Caption, @Mentions & #Hashtags
            if (post.caption.isNotBlank()) {
                var translatedCaption by remember(post.id) { mutableStateOf<String?>(null) }
                var showingTranslation by remember(post.id) { mutableStateOf(false) }
                var translating by remember(post.id) { mutableStateOf(false) }
                var translateError by remember(post.id) { mutableStateOf<String?>(null) }

                val displayCaption = if (showingTranslation && !translatedCaption.isNullOrBlank()) {
                    translatedCaption!!
                } else {
                    post.caption
                }
                MentionableText(
                    text = displayCaption,
                    users = allUsers,
                    onOpenProfile = { uid -> onOpenMention?.invoke(uid) },
                    leadingAuthorHandle = post.authorHandle,
                    leadingAuthorUid = post.authorId,
                    onOpenHashtag = onOpenHashtag,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
                if (showingTranslation && !translatedCaption.isNullOrBlank()) {
                    AiGeneratedBadge(
                        label = "Traduzido por IA · Zupi",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                    )
                }
                translateError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
                    )
                }
                if (showTranslateAi && onTranslateCaption != null) {
                    AiTranslateActionChip(
                        isLoading = translating,
                        isShowingTranslation = showingTranslation,
                        onClick = {
                            if (showingTranslation) {
                                showingTranslation = false
                            } else if (!translatedCaption.isNullOrBlank()) {
                                showingTranslation = true
                            } else {
                                translating = true
                                translateError = null
                                onTranslateCaption(post.caption) { res ->
                                    translating = false
                                    res.onSuccess {
                                        translatedCaption = it
                                        showingTranslation = true
                                    }.onFailure {
                                        translateError = it.localizedMessage ?: "Falha na tradução."
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                            .testTag("translate_post_${post.id}")
                    )
                }
            }

            if (post.hasPoll()) {
                val totalVotes = pollVotes.size
                val myVoteIndex = pollVotes.firstOrNull { it.userId == myUid }?.optionIndex?.toInt()
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Poll, contentDescription = null, tint = ZuppyCoral, modifier = Modifier.size(18.dp))
                            Text(
                                text = post.pollQuestion,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        post.pollOptions.forEachIndexed { idx, opt ->
                            val count = pollVotes.count { it.optionIndex.toInt() == idx }
                            val ratio = if (totalVotes > 0) count.toFloat() / totalVotes.toFloat() else 0f
                            val pct = (ratio * 100).toInt()
                            val selected = myVoteIndex == idx
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) ZuppyCoral.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) ZuppyCoral else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onVotePoll(idx) }
                                    .testTag("poll_vote_${post.id}_$idx")
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = opt,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (totalVotes > 0) {
                                            Text(
                                                text = "$pct%",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) ZuppyCoral else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (totalVotes > 0) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        LinearProgressIndicator(
                                            progress = { ratio },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(5.dp)
                                                .clip(CircleShape),
                                            color = if (selected) ZuppyPink else ZuppyNeonBlue,
                                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = if (totalVotes == 0) "Toque em uma opção para votar" else "$totalVotes voto(s) no total",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (post.mediaType == "CAROUSEL") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ZuppyPillBadge(
                        label = "Carrossel",
                        containerColor = ZuppyViolet.copy(alpha = 0.16f),
                        contentColor = ZuppyVioletSoft
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsSheet(
    title: String,
    commentsFlow: kotlinx.coroutines.flow.Flow<List<com.example.data.Comment>>,
    currentUid: String = "",
    verifiedBadgeMap: Map<String, VerificationBadgeType> = emptyMap(),
    allUsers: List<UserProfile> = emptyList(),
    onOpenProfile: ((String) -> Unit)? = null,
    onOpenHashtag: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
    onSend: (String) -> Unit,
    onToggleLikeComment: ((com.example.data.Comment) -> Unit)? = null,
    onReactComment: ((com.example.data.Comment, String) -> Unit)? = null,
    onReportComment: ((com.example.data.Comment, String) -> Unit)? = null,
    onTranslateComment: ((String, (Result<String>) -> Unit) -> Unit)? = null
) {
    val comments by commentsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    var draft by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<com.example.data.Comment?>(null) }
    var reactingCommentId by remember { mutableStateOf<String?>(null) }
    var reportingComment by remember { mutableStateOf<com.example.data.Comment?>(null) }
    var reportSentNotice by remember { mutableStateOf<String?>(null) }
    var inspectingBadge by remember { mutableStateOf<Pair<VerificationBadgeType, String>?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    inspectingBadge?.let { (badge, ownerName) ->
        BadgeMeaningDialog(
            badgeType = badge,
            ownerName = ownerName,
            onDismiss = { inspectingBadge = null }
        )
    }

    reportingComment?.let { comment ->
        ReportDialog(
            targetLabel = "comentário de @${comment.authorHandle.ifBlank { comment.authorName }}",
            onDismiss = { reportingComment = null },
            onSubmit = { reason ->
                onReportComment?.invoke(comment, reason)
                reportSentNotice = "Denúncia enviada para análise da equipe Zuppy."
                reportingComment = null
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            reportSentNotice?.let { notice ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ZuppyNeonBlue.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, ZuppyNeonBlue.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .testTag("comment_report_confirmation")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Flag,
                            contentDescription = null,
                            tint = ZuppyNeonBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = notice,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { reportSentNotice = null }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Fechar aviso",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (comments.isEmpty()) {
                    item {
                        Text(
                            text = "Nenhum comentário ainda. Seja o primeiro!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    }
                } else {
                    items(comments, key = { it.id }) { c ->
                        val handleLabel = c.authorHandle.ifBlank { c.authorName }
                        val badge = verifiedBadgeMap[c.authorId]
                        val inlineContentMap = remember(badge, c.authorName) {
                            if (badge != null) {
                                mapOf(
                                    "badge" to InlineTextContent(
                                        Placeholder(
                                            width = 14.sp,
                                            height = 14.sp,
                                            placeholderVerticalAlign = PlaceholderVerticalAlign.Center
                                        )
                                    ) {
                                        Box(
                                            modifier = Modifier.clickable {
                                                inspectingBadge = badge to c.authorName
                                            },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            VerifiedBadge(badgeType = badge, size = 12.dp)
                                        }
                                    }
                                )
                            } else {
                                emptyMap()
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ZuppyAvatar(
                                avatarKey = c.authorAvatarKey,
                                displayName = c.authorName,
                                size = 30.dp,
                                onClick = onOpenProfile?.let { open -> { open(c.authorId) } }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = handleLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = if (onOpenProfile != null) {
                                            Modifier.clickable { onOpenProfile(c.authorId) }
                                        } else {
                                            Modifier
                                        }
                                    )
                                    if (badge != null) {
                                        Box(
                                            modifier = Modifier.clickable {
                                                inspectingBadge = badge to c.authorName
                                            },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            VerifiedBadge(badgeType = badge, size = 12.dp)
                                        }
                                    }
                                }
                                var translatedComment by remember(c.id) { mutableStateOf<String?>(null) }
                                var showTransComment by remember(c.id) { mutableStateOf(false) }
                                var isTransComment by remember(c.id) { mutableStateOf(false) }
                                MentionableText(
                                    text = if (showTransComment && !translatedComment.isNullOrBlank()) translatedComment!! else c.text,
                                    users = allUsers,
                                    onOpenProfile = { uid -> onOpenProfile?.invoke(uid) },
                                    onOpenHashtag = onOpenHashtag,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 13.5.sp,
                                        lineHeight = 18.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (showTransComment && !translatedComment.isNullOrBlank()) {
                                    AiGeneratedBadge("Traduzido por IA · Zupi", modifier = Modifier.padding(top = 2.dp))
                                }
                                if (onTranslateComment != null && c.text.isNotBlank()) {
                                    AiTranslateActionChip(
                                        isLoading = isTransComment,
                                        isShowingTranslation = showTransComment,
                                        onClick = {
                                            if (showTransComment) {
                                                showTransComment = false
                                            } else if (!translatedComment.isNullOrBlank()) {
                                                showTransComment = true
                                            } else {
                                                isTransComment = true
                                                onTranslateComment(c.text) { res ->
                                                    isTransComment = false
                                                    res.onSuccess {
                                                        translatedComment = it
                                                        showTransComment = true
                                                    }
                                                }
                                            }
                                        },
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(top = 2.dp)
                                ) {
                                    Text(
                                        text = formatRelativeTime(c.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (onToggleLikeComment != null) {
                                        val isLikedByMe = c.isLikedBy(currentUid)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { onToggleLikeComment(c) }
                                                .padding(horizontal = 4.dp, vertical = 4.dp)
                                                .testTag("comment_like_button")
                                        ) {
                                            Icon(
                                                imageVector = if (isLikedByMe) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                                contentDescription = "Curtir comentário",
                                                tint = if (isLikedByMe) ZuppyCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            if (c.likesCount > 0) {
                                                Text(
                                                    text = c.likesCount.toString(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isLikedByMe) ZuppyCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                    if (onReactComment != null) {
                                        val myReaction = c.reactionBy(currentUid)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    reactingCommentId = if (reactingCommentId == c.id) null else c.id
                                                }
                                                .padding(horizontal = 4.dp, vertical = 4.dp)
                                                .testTag("comment_react_toggle")
                                        ) {
                                            if (myReaction.isNotBlank()) {
                                                Text(text = myReaction, fontSize = 13.sp)
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Rounded.AddReaction,
                                                    contentDescription = "Reagir ao comentário",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "Responder",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clickable {
                                                replyingTo = c
                                                val prefix = "@$handleLabel "
                                                if (!draft.startsWith(prefix, ignoreCase = true)) {
                                                    draft = prefix + draft.trimStart()
                                                }
                                            }
                                            .padding(horizontal = 4.dp, vertical = 4.dp)
                                            .testTag("comment_reply_button")
                                    )
                                    if (onReportComment != null) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { reportingComment = c }
                                                .padding(horizontal = 4.dp, vertical = 4.dp)
                                                .testTag("comment_report_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Flag,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "Denunciar",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }

                                val reactionCounts = remember(c.reactionUsers) { c.reactionCounts() }
                                if (reactionCounts.isNotEmpty() && onReactComment != null) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(top = 4.dp)
                                    ) {
                                        reactionCounts.forEach { (emoji, count) ->
                                            val mine = c.reactionBy(currentUid) == emoji
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (mine) ZuppyViolet.copy(alpha = 0.22f)
                                                else MaterialTheme.colorScheme.surfaceContainerHigh,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (mine) ZuppyViolet else MaterialTheme.colorScheme.outlineVariant
                                                ),
                                                modifier = Modifier.clickable { onReactComment(c, emoji) }
                                            ) {
                                                Text(
                                                    text = "$emoji $count",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                if (reactingCommentId == c.id && onReactComment != null) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.padding(top = 6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            COMMENT_REACTION_EMOJIS.forEach { emoji ->
                                                Text(
                                                    text = emoji,
                                                    fontSize = 18.sp,
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .clip(CircleShape)
                                                        .clickable {
                                                            onReactComment(c, emoji)
                                                            reactingCommentId = null
                                                        }
                                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            if (onReportComment != null) {
                                IconButton(
                                    onClick = { reportingComment = c },
                                    modifier = Modifier.testTag("comment_report_icon_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Flag,
                                        contentDescription = "Denunciar comentário de @$handleLabel",
                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            replyingTo?.let { target ->
                val targetHandle = target.authorHandle.ifBlank { target.authorName }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Respondendo a @$targetHandle",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                val prefix = "@$targetHandle "
                                if (draft.startsWith(prefix, ignoreCase = true)) {
                                    draft = draft.removePrefix(prefix)
                                }
                                replyingTo = null
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Cancelar resposta",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            val commentMentionQuery = remember(draft) { extractActiveMentionQuery(draft) }
            if (commentMentionQuery != null && allUsers.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                MentionSuggestionsRow(
                    query = commentMentionQuery,
                    users = allUsers,
                    currentUserId = currentUid,
                    onSelect = { user ->
                        draft = applyMentionSuggestion(draft, user.handle)
                    }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = {
                        Text(
                            replyingTo?.let {
                                "Responder a @${it.authorHandle.ifBlank { it.authorName }}..."
                            } ?: "Escreva um comentário..."
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("comment_input")
                )
                IconButton(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onSend(draft)
                            draft = ""
                            replyingTo = null
                        }
                    },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ZuppyBrandBrush)
                        .testTag("comment_send_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Send,
                        contentDescription = stringResource(R.string.cd_send),
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun ReportDialog(
    targetLabel: String,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    val reasons = listOf("Spam ou golpe", "Discurso de ódio", "Conteúdo impróprio", "Assédio ou bullying")
    var selected by remember { mutableStateOf(reasons.first()) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Denunciar $targetLabel") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                reasons.forEach { reason ->
                    Surface(
                        color = if (selected == reason) ZuppyCoral.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selected = reason }
                    ) {
                        Text(
                            text = reason,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Detalhes (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val finalReason = if (notes.isBlank()) selected else "$selected: $notes"
                onSubmit(finalReason)
            }) { Text("Enviar denúncia") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun SuggestedUsersSection(
    users: List<UserProfile>,
    followerIdsOfMe: Set<String>,
    verifiedBadgeMap: Map<String, VerificationBadgeType>,
    onFollow: (UserProfile) -> Unit,
    onOpenProfile: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("suggested_users_section")
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PersonAdd,
                    contentDescription = null,
                    tint = ZuppyViolet,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Sugestões para seguir",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(users, key = { it.uid.ifBlank { it.id } }) { user ->
                    val uid = user.uid.ifBlank { user.id }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .width(142.dp)
                            .clickable { onOpenProfile(uid) }
                            .testTag("suggested_user_card_$uid")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ZuppyAvatar(
                                avatarKey = user.avatarKey,
                                displayName = user.displayName,
                                size = 52.dp
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = user.displayName,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                verifiedBadgeMap[uid]?.let { badge ->
                                    VerifiedBadge(badgeType = badge, size = 12.dp)
                                }
                            }
                            Text(
                                text = "@${user.handle}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Button(
                                onClick = { onFollow(user) },
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("suggested_follow_button_$uid")
                            ) {
                                Text(
                                    text = if (uid in followerIdsOfMe) "Seguir de volta" else "Seguir",
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

