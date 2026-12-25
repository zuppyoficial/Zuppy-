package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Post
import com.example.data.UiState
import com.example.data.VerificationBadgeType
import com.example.data.buildVerifiedBadgeMap
import com.example.ui.ZuppyViewModel
import com.example.ui.components.BadgeMeaningDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PromotePostDialog
import com.example.ui.components.SharePostSheet
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyViolet
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PollsDebatesScreen(
    viewModel: ZuppyViewModel,
    onOpenCreatePoll: () -> Unit,
    onOpenProfile: (String) -> Unit,
    onOpenHashtag: ((String) -> Unit)? = null
) {
    val postsState by viewModel.feedPostsState.collectAsStateWithLifecycle()
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val privateInfoState by viewModel.privateInfoState.collectAsStateWithLifecycle()
    val likedPostIds by viewModel.likedPostIds.collectAsStateWithLifecycle()

    val users = (usersState as? UiState.Success)?.data.orEmpty()
    val verifiedBadgeMap = remember(users) { buildVerifiedBadgeMap(users) }
    val blockedIds = (privateInfoState as? UiState.Success)?.data?.blockedUserIds.orEmpty()
    val savedIds = (privateInfoState as? UiState.Success)?.data?.savedPostIds.orEmpty()

    var selectedFilter by remember { mutableIntStateOf(0) } // 0=Tudo, 1=Enquetes, 2=Debates
    var isRefreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    var commentingPost by remember { mutableStateOf<Post?>(null) }
    var sharingPost by remember { mutableStateOf<Post?>(null) }
    var promotingPost by remember { mutableStateOf<Post?>(null) }
    var editingPost by remember { mutableStateOf<Post?>(null) }
    var reportingPost by remember { mutableStateOf<Post?>(null) }
    var inspectingBadge by remember { mutableStateOf<Pair<VerificationBadgeType, String>?>(null) }
    val myVerifiedBadge = verifiedBadgeMap[viewModel.currentUserId] ?: viewModel.currentProfile.activeBadgeType()
    val canIPromote = myVerifiedBadge != null

    val debateTags = remember { setOf("debate", "enquete", "opiniao", "opinião", "pergunta", "votacao", "votação") }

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
            modifier = Modifier
                .fillMaxSize()
                .testTag("polls_debates_list"),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            item(key = "polls_header_card") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ZuppyViolet.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ZuppyViolet.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Poll,
                            contentDescription = null,
                            tint = ZuppyViolet,
                            modifier = Modifier.size(30.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Enquetes e debates",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Vote nas enquetes da comunidade e entre nas conversas mais comentadas.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = onOpenCreatePoll,
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("create_poll_cta_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Criar", modifier = Modifier.padding(start = 4.dp))
                        }
                    }
                }
            }

            item(key = "polls_filter_chips") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val tabs = listOf("Tudo", "Enquetes", "Debates")
                    items(tabs.size, key = { it }) { idx ->
                        FilterChip(
                            selected = selectedFilter == idx,
                            onClick = { selectedFilter = idx },
                            label = { Text(tabs[idx]) },
                            leadingIcon = if (idx == 1) {
                                { Icon(Icons.Rounded.Poll, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else if (idx == 2) {
                                { Icon(Icons.Rounded.Forum, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            modifier = Modifier.testTag("polls_filter_chip_$idx")
                        )
                    }
                }
            }

            when (val state = postsState) {
                is UiState.Loading -> {
                    item(key = "polls_loading") {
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
                    item(key = "polls_error") {
                        EmptyStateCard(
                            icon = Icons.Rounded.Forum,
                            title = "Erro ao carregar enquetes",
                            subtitle = state.message,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                is UiState.Success -> {
                    val visiblePosts = state.data.filter { it.authorId !in blockedIds }
                    val isDebate: (Post) -> Boolean = { p ->
                        p.commentsCount > 0L ||
                            p.caption.contains("?") ||
                            p.hashtags.any { it.lowercase() in debateTags }
                    }
                    val filtered = when (selectedFilter) {
                        1 -> visiblePosts.filter { it.hasPoll() }
                        2 -> visiblePosts.filter { !it.hasPoll() && isDebate(it) }
                            .sortedByDescending { it.commentsCount }
                        else -> visiblePosts.filter { it.hasPoll() || isDebate(it) }
                            .sortedWith(
                                compareByDescending<Post> { it.hasPoll() }
                                    .thenByDescending { it.commentsCount }
                            )
                    }

                    if (filtered.isEmpty()) {
                        item(key = "polls_empty") {
                            EmptyStateCard(
                                icon = if (selectedFilter == 2) Icons.Rounded.Forum else Icons.Rounded.Poll,
                                title = if (selectedFilter == 2) "Nenhum debate ainda" else "Nenhuma enquete aberta",
                                subtitle = "Que tal puxar um assunto novo ou criar uma votação para a galera decidir?",
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Button(
                                    onClick = onOpenCreatePoll,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.testTag("empty_create_poll_button")
                                ) {
                                    Text("Criar primeira enquete")
                                }
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { post ->
                            val author = users.firstOrNull { it.uid == post.authorId }
                            LaunchedEffect(post.id) { viewModel.checkPostLiked(post.id) }
                            val pollVotes by remember(post.id, post.pollQuestion) {
                                if (post.hasPoll()) viewModel.observePollVotes(post.id)
                                else flowOf(emptyList())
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
                                onOpenHashtag = onOpenHashtag,
                                canPromote = canIPromote && post.authorId == viewModel.currentUserId,
                                pollVotes = pollVotes,
                                onVotePoll = { idx -> viewModel.voteOnPoll(post.id, idx) },
                                onTogglePin = { viewModel.togglePostPinned(post) },
                                onPromote = { promotingPost = post },
                                onLike = { viewModel.toggleLikePost(post) },
                                onComment = { commentingPost = post },
                                onShare = { sharingPost = post },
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
    }

    commentingPost?.let { post ->
        CommentsSheet(
            title = "Debate e comentários (${post.commentsCount})",
            commentsFlow = remember(post.id) { viewModel.observePostComments(post.id) },
            currentUid = viewModel.currentUserId,
            verifiedBadgeMap = verifiedBadgeMap,
            allUsers = users,
            onOpenProfile = { targetId ->
                commentingPost = null
                onOpenProfile(targetId)
            },
            onOpenHashtag = { tag ->
                commentingPost = null
                onOpenHashtag?.invoke(tag)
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
            }
        )
    }

    editingPost?.let { post ->
        var caption by remember(post.id) { mutableStateOf(post.caption) }
        var location by remember(post.id) { mutableStateOf(post.location) }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { editingPost = null },
            title = { Text("Editar publicação") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    androidx.compose.material3.OutlinedTextField(
                        value = caption,
                        onValueChange = { caption = it },
                        label = { Text("Legenda e #hashtags") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    androidx.compose.material3.OutlinedTextField(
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
                androidx.compose.material3.TextButton(onClick = { editingPost = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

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
        }
    }
}
