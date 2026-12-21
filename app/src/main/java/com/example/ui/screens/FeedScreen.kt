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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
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
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.ZuppyAvatar
import com.example.ui.components.ZuppyMediaImage
import com.example.ui.components.ZuppyPillBadge
import com.example.ui.theme.ZuppyBrandBrush
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyMint
import com.example.ui.theme.ZuppyViolet
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    viewModel: ZuppyViewModel,
    onOpenCreateStory: () -> Unit,
    onOpenCreateMode: (Int) -> Unit = { onOpenCreateStory() },
    onOpenStory: (Story) -> Unit,
    onOpenProfile: (String) -> Unit
) {
    val postsState by viewModel.feedPostsState.collectAsStateWithLifecycle()
    val announcementsState by viewModel.announcementsState.collectAsStateWithLifecycle()
    val storiesState by viewModel.storiesState.collectAsStateWithLifecycle()
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val privateInfoState by viewModel.privateInfoState.collectAsStateWithLifecycle()
    val likedPostIds by viewModel.likedPostIds.collectAsStateWithLifecycle()

    val users = (usersState as? UiState.Success)?.data.orEmpty()
    val verifiedBadgeMap = remember(users) { buildVerifiedBadgeMap(users) }
    val blockedIds = (privateInfoState as? UiState.Success)?.data?.blockedUserIds.orEmpty()
    val savedIds = (privateInfoState as? UiState.Success)?.data?.savedPostIds.orEmpty()
    val stories = (storiesState as? UiState.Success)?.data.orEmpty()
        .filter { it.authorId !in blockedIds }
    val activeAnnouncements = (announcementsState as? UiState.Success)?.data.orEmpty()
        .filter { it.active }

    var dismissedAnnouncementIds by remember { mutableStateOf(setOf<String>()) }
    val topAnnouncement = activeAnnouncements.firstOrNull { it.id !in dismissedAnnouncementIds }

    var commentingPost by remember { mutableStateOf<Post?>(null) }
    var editingPost by remember { mutableStateOf<Post?>(null) }
    var reportingPost by remember { mutableStateOf<Post?>(null) }
    var inspectingBadge by remember { mutableStateOf<Pair<VerificationBadgeType, String>?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        if (topAnnouncement != null) {
            item(key = "announcement_${topAnnouncement.id}") {
                val accent = when (topAnnouncement.severity) {
                    "ALERT" -> ZuppyCoral
                    "UPDATE" -> ZuppyMint
                    else -> ZuppyViolet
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
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val shortcuts = listOf(
                    Triple(0, "Novo post", Icons.Rounded.Add),
                    Triple(3, "Enquete", Icons.Rounded.Poll),
                    Triple(1, "Story", Icons.Rounded.AutoAwesome),
                    Triple(4, "Rascunhos", Icons.Rounded.Drafts)
                )
                items(shortcuts, key = { it.first }) { (mode, label, icon) ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .clickable { onOpenCreateMode(mode) }
                            .testTag("feed_shortcut_$mode")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(icon, contentDescription = null, tint = ZuppyCoral, modifier = Modifier.size(16.dp))
                            Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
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
                val visiblePosts = state.data.filter { it.authorId !in blockedIds }
                if (visiblePosts.isEmpty()) {
                    item(key = "empty_feed") {
                        EmptyStateCard(
                            icon = Icons.Rounded.AutoAwesome,
                            title = stringResource(R.string.empty_feed_title),
                            subtitle = stringResource(R.string.empty_feed_desc),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = { viewModel.publishStarterPack() },
                                modifier = Modifier.testTag("publish_starter_pack_button"),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text("Publicar boas-vindas com 1 toque")
                            }
                        }
                    }
                } else {
                    items(visiblePosts, key = { it.id }) { post ->
                        val author = users.firstOrNull { it.uid == post.authorId }
                        LaunchedEffect(post.id) {
                            viewModel.checkPostLiked(post.id)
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
                            pollVotes = pollVotes,
                            onVotePoll = { idx -> viewModel.voteOnPoll(post.id, idx) },
                            onTogglePin = { viewModel.togglePostPinned(post) },
                            onLike = { viewModel.toggleLikePost(post) },
                            onComment = { commentingPost = post },
                            onShare = { viewModel.sharePost(post) },
                            onSave = { viewModel.toggleSavePost(post.id, post.id in savedIds) },
                            onOpenAuthor = { onOpenProfile(post.authorId) },
                            onInspectBadge = { badge -> inspectingBadge = badge to post.authorName },
                            onEdit = { editingPost = post },
                            onDelete = { viewModel.deletePost(post) },
                            onReport = { reportingPost = post }
                        )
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
            onDismiss = { commentingPost = null },
            onSend = { text -> viewModel.addPostComment(post, text) },
            onReportComment = { comment, reason ->
                val snippet = comment.text.trim().take(80)
                val formatted = "[Comentário de @${comment.authorHandle}] $reason" +
                    if (snippet.isNotBlank()) " · \"$snippet\"" else ""
                viewModel.submitReport("COMMENT", comment.id, formatted.take(300))
            }
        )
    }

    inspectingBadge?.let { (badge, ownerName) ->
        BadgeMeaningDialog(
            badgeType = badge,
            ownerName = ownerName,
            onDismiss = { inspectingBadge = null }
        )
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
                        label = { Text("Legenda e #hashtags") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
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
            .padding(vertical = 10.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "add_story") {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(72.dp)
                    .clickable(onClick = onCreateStory)
                    .testTag("add_story_button")
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    ZuppyAvatar(
                        avatarKey = currentProfile.avatarKey,
                        displayName = "Seu story",
                        size = 58.dp
                    )
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(ZuppyBrandBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Adicionar story",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Seu story",
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        items(stories, key = { it.id }) { story ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(72.dp)
                    .clickable { onOpenStory(story) }
            ) {
                ZuppyAvatar(
                    avatarKey = story.authorAvatarKey,
                    displayName = story.authorName,
                    size = 54.dp,
                    showStoryRing = true
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = story.authorHandle.ifBlank { story.authorName },
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    verifiedBadgeMap[story.authorId]?.let { badge ->
                        VerifiedBadge(badgeType = badge, size = 14.dp)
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
    pollVotes: List<PollVote> = emptyList(),
    onVotePoll: (Int) -> Unit = {},
    onTogglePin: () -> Unit = {},
    onLike: () -> Unit,
    onComment: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit,
    onOpenAuthor: () -> Unit,
    onInspectBadge: ((VerificationBadgeType) -> Unit)? = null,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onReport: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var showHeartBurst by remember { mutableStateOf(false) }

    LaunchedEffect(showHeartBurst) {
        if (showHeartBurst) {
            delay(700L)
            showHeartBurst = false
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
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
                        size = 40.dp,
                        showStoryRing = false
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = post.authorName,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "Fixado",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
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
                                    tint = ZuppyMint,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = post.location,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Text(
                                    text = "@${post.authorHandle} · ${formatRelativeTime(post.createdAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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

            // Media (Single / Carousel / Video badge)
            val slides = post.mediaKeys.ifEmpty { listOf("rooftop") }
            val pagerState = rememberPagerState(pageCount = { slides.size })
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3.4f)
                    .padding(horizontal = 10.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .pointerInput(post.id, isLiked) {
                        detectTapGestures(
                            onDoubleTap = {
                                showHeartBurst = true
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

                if (post.mediaType == "VIDEO") {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.Black.copy(alpha = 0.62f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = ZuppyMint, modifier = Modifier.size(16.dp))
                            Text("Vídeo", color = Color.White, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                // Double-tap heart animation
                androidx.compose.animation.AnimatedVisibility(
                    visible = showHeartBurst,
                    enter = scaleIn(spring(dampingRatio = 0.5f)) + fadeIn(),
                    exit = scaleOut() + fadeOut(),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = ZuppyCoral,
                        modifier = Modifier.size(92.dp)
                    )
                }
            }

            // Carousel indicator dots
            if (slides.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    repeat(slides.size) { idx ->
                        val active = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .height(6.dp)
                                .width(if (active) 18.dp else 6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) ZuppyCoral else MaterialTheme.colorScheme.outline
                                )
                        )
                    }
                }
            }

            // Action row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onLike, modifier = Modifier.testTag("like_post_${post.id}")) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = stringResource(R.string.cd_like),
                        tint = if (isLiked) ZuppyCoral else MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = post.likesCount.toString(),
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(onClick = onComment, modifier = Modifier.testTag("comment_post_${post.id}")) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = stringResource(R.string.cd_comment)
                    )
                }
                Text(
                    text = post.commentsCount.toString(),
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(onClick = onShare) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = stringResource(R.string.cd_share)
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onSave, modifier = Modifier.testTag("save_post_${post.id}")) {
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = stringResource(R.string.cd_save),
                        tint = if (isSaved) ZuppyMint else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Caption & Hashtags
            if (post.caption.isNotBlank()) {
                val formatted = buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append("@${post.authorHandle}  ")
                    }
                    post.caption.split(" ").forEachIndexed { idx, word ->
                        if (idx > 0) append(" ")
                        when {
                            word.startsWith("#") -> withStyle(SpanStyle(color = ZuppyMint, fontWeight = FontWeight.SemiBold)) { append(word) }
                            word.startsWith("@") -> withStyle(SpanStyle(color = ZuppyViolet, fontWeight = FontWeight.SemiBold)) { append(word) }
                            else -> append(word)
                        }
                    }
                }
                Text(
                    text = formatted,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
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
                                            color = if (selected) ZuppyCoral else ZuppyMint,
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatRelativeTime(post.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (post.mediaType == "CAROUSEL") {
                    ZuppyPillBadge(
                        label = "Carrossel",
                        containerColor = ZuppyViolet.copy(alpha = 0.16f),
                        contentColor = ZuppyViolet
                    )
                }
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
    onDismiss: () -> Unit,
    onSend: (String) -> Unit,
    onReportComment: ((com.example.data.Comment, String) -> Unit)? = null
) {
    val comments by commentsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    var draft by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<com.example.data.Comment?>(null) }
    var reportingComment by remember { mutableStateOf<com.example.data.Comment?>(null) }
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
                                size = 30.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(
                                            SpanStyle(
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        ) {
                                            append(handleLabel)
                                        }
                                        if (badge != null) {
                                            append(" ")
                                            appendInlineContent("badge", "[verificado]")
                                        }
                                        append(" ")
                                        withStyle(
                                            SpanStyle(
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Normal,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        ) {
                                            append(c.text)
                                        }
                                    },
                                    inlineContent = inlineContentMap,
                                    lineHeight = 18.sp
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.padding(top = 2.dp)
                                ) {
                                    Text(
                                        text = formatRelativeTime(c.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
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
                                            .testTag("comment_reply_button")
                                    )
                                    if (onReportComment != null && (currentUid.isBlank() || c.authorId != currentUid)) {
                                        Text(
                                            text = "Denunciar",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.9f),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clickable { reportingComment = c }
                                                .testTag("comment_report_button")
                                        )
                                    }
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
