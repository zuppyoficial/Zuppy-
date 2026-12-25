package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Post
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.isCurrentlyOnline
import com.example.ui.ZuppyViewModel
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.ZuppyAvatar
import com.example.ui.components.ZuppyMediaImage
import com.example.ui.components.rememberPresenceNowMs
import com.example.ui.theme.ZuppyBlueGray
import com.example.ui.theme.ZuppyBrandBrush
import com.example.ui.theme.ZuppyCardBorder
import com.example.ui.theme.ZuppyNeonBlue
import com.example.ui.theme.ZuppyPink
import com.example.ui.theme.ZuppyViolet
import com.example.ui.theme.ZuppyVioletSoft

@Composable
fun DiscoverScreen(
    viewModel: ZuppyViewModel,
    onOpenProfile: (String) -> Unit
) {
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val postsState by viewModel.feedPostsState.collectAsStateWithLifecycle()
    val followsState by viewModel.followsState.collectAsStateWithLifecycle()
    val privateInfoState by viewModel.privateInfoState.collectAsStateWithLifecycle()
    val userSettingsState by viewModel.userSettingsState.collectAsStateWithLifecycle()
    val pendingHashtag by viewModel.discoverHashtagFilter.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("") }
    var filterTab by remember { mutableIntStateOf(0) } // 0=Tudo, 1=Usuários, 2=#Hashtags, 3=Publicações, 4=Fotos, 5=Carrossel, 6=Enquetes
    var onlyVerified by remember { mutableStateOf(false) }
    var selectedPost by remember { mutableStateOf<Post?>(null) }

    LaunchedEffect(pendingHashtag) {
        val tag = pendingHashtag
        if (!tag.isNullOrBlank()) {
            query = "#$tag"
            filterTab = 3
            viewModel.consumeDiscoverHashtagFilter()
        }
    }

    val rawUsers = (usersState as? UiState.Success)?.data.orEmpty()
    val users = remember(rawUsers) {
        rawUsers
            .distinctBy { it.uid.ifBlank { it.id } }
            .distinctBy { it.handle.trim().lowercase().ifBlank { it.uid.ifBlank { it.id } } }
    }
    val posts = (postsState as? UiState.Success)?.data.orEmpty()
    val follows = (followsState as? UiState.Success)?.data.orEmpty()
    val blockedIds = (privateInfoState as? UiState.Success)?.data?.blockedUserIds.orEmpty()
    val showOthersOnline = (userSettingsState as? UiState.Success)?.data?.viewOthersOnlineStatus ?: true
    val presenceNowMs = rememberPresenceNowMs()

    val trendingTags by remember(posts) {
        derivedStateOf {
            posts.flatMap { it.hashtags }
                .map { it.trim().lowercase().removePrefix("#") }
                .filter { it.isNotBlank() && it != "reels" && it != "video" && it != "vídeo" }
                .groupingBy { it }
                .eachCount()
                .entries
                .sortedByDescending { it.value }
                .map { it.key }
                .distinct()
                .take(10)
        }
    }

    val cleanQuery = query.trim().lowercase().removePrefix("#").removePrefix("@")

    val verifiedUserIds = remember(users) {
        users.filter { it.activeBadgeType() != null }.map { it.uid.ifBlank { it.id } }.toSet()
    }

    val filteredUsers = users.filter { user ->
        val uid = user.uid.ifBlank { user.id }
        uid !in blockedIds &&
            !user.banned &&
            (!onlyVerified || user.activeBadgeType() != null) &&
            (cleanQuery.isBlank() ||
                user.displayName.lowercase().contains(cleanQuery) ||
                user.handle.lowercase().contains(cleanQuery))
    }

    val filteredPosts = posts.filter { post ->
        val matchesCategory = when (filterTab) {
            4 -> post.mediaType == "PHOTO" && !post.hasPoll()
            5 -> post.mediaType == "CAROUSEL"
            6 -> post.hasPoll()
            else -> true
        }
        post.authorId !in blockedIds &&
            matchesCategory &&
            (!onlyVerified || post.authorId in verifiedUserIds) &&
            (cleanQuery.isBlank() ||
                post.caption.lowercase().contains(cleanQuery) ||
                post.pollQuestion.lowercase().contains(cleanQuery) ||
                post.hashtags.any { it.lowercase().contains(cleanQuery) } ||
                post.authorHandle.lowercase().contains(cleanQuery))
    }

    val bgColor = MaterialTheme.colorScheme.background

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        item(key = "search_bar") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(
                            text = "Buscar pessoas, #hashtags ou posts...",
                            color = ZuppyBlueGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = ZuppyBlueGray,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Limpar busca", tint = ZuppyBlueGray)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = ZuppyVioletSoft,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        cursorColor = ZuppyPink
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .heightIn(min = 48.dp)
                        .testTag("discover_search_input")
                )

                Box(modifier = Modifier.fillMaxWidth()) {
                    LazyRow(
                        contentPadding = PaddingValues(start = 16.dp, end = 28.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item(key = "verified_toggle") {
                            DiscoverFilterPill(
                                label = "Verificados",
                                selected = onlyVerified,
                                onClick = { onlyVerified = !onlyVerified },
                                modifier = Modifier.testTag("discover_filter_verified")
                            )
                        }
                        itemsIndexed(
                            listOf("Tudo", "Usuários", "#Hashtags", "Publicações", "Fotos", "Carrossel", "Enquetes")
                        ) { idx, label ->
                            DiscoverFilterPill(
                                label = label,
                                selected = filterTab == idx,
                                onClick = { filterTab = idx }
                            )
                        }
                    }
                    // Subtle right-edge fade to indicate horizontal scroll
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(24.dp)
                            .height(48.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color.Transparent, bgColor)
                                )
                            )
                    )
                }
            }
        }

        if ((filterTab == 0 || filterTab == 2) && trendingTags.isNotEmpty()) {
            item(key = "trending_tags") {
                Column(modifier = Modifier.padding(top = 6.dp, bottom = 6.dp)) {
                    Text(
                        text = "Em alta no Zuppy",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(modifier = Modifier.fillMaxWidth()) {
                        LazyRow(
                            contentPadding = PaddingValues(start = 16.dp, end = 28.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(trendingTags, key = { _, tag -> tag }) { idx, tag ->
                                val active = cleanQuery == tag
                                val accentColor = if (idx % 2 == 0) ZuppyNeonBlue else ZuppyPink
                                val chipShape = RoundedCornerShape(999.dp)
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(chipShape)
                                        .clickable { query = if (active) "" else "#$tag" },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = if (active) {
                                            Modifier
                                                .clip(chipShape)
                                                .background(ZuppyBrandBrush)
                                        } else {
                                            Modifier
                                                .clip(chipShape)
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                        }
                                    ) {
                                        Surface(
                                            shape = chipShape,
                                            color = Color.Transparent,
                                            border = if (active) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                        ) {
                                            Text(
                                                text = "#$tag",
                                                color = if (active) Color.White else accentColor,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontSize = 13.sp,
                                                    fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold
                                                ),
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .width(24.dp)
                                .height(48.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(Color.Transparent, bgColor)
                                    )
                                )
                        )
                    }
                }
            }
        }

        if (filterTab == 0 || filterTab == 1) {
            item(key = "recommended_creators") {
                val creators = filteredUsers
                    .filter { it.uid.ifBlank { it.id } != viewModel.currentUserId }
                    .distinctBy { it.uid.ifBlank { it.id } }
                    .distinctBy { it.handle.trim().lowercase().ifBlank { it.uid.ifBlank { it.id } } }
                    .ifEmpty { filteredUsers }
                if (creators.isNotEmpty()) {
                    Column(modifier = Modifier.padding(vertical = 10.dp)) {
                        Text(
                            text = "Criadores recomendados",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(creators, key = { it.uid.ifBlank { it.id } }) { user ->
                                val targetUid = user.uid.ifBlank { user.id }
                                val isFollowing = follows.any {
                                    it.followerId == viewModel.currentUserId && it.targetId == targetUid
                                }
                                val followsMe = follows.any {
                                    it.followerId == targetUid && it.targetId == viewModel.currentUserId
                                }
                                CreatorRecommendationCard(
                                    user = user,
                                    isMe = targetUid == viewModel.currentUserId,
                                    isFollowing = isFollowing,
                                    followsMe = followsMe,
                                    showOnline = targetUid == viewModel.currentUserId || showOthersOnline,
                                    presenceNowMs = presenceNowMs,
                                    onOpen = { onOpenProfile(targetUid) },
                                    onToggleFollow = { viewModel.toggleFollow(user, isFollowing) }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (filterTab == 0 || filterTab >= 2) {
            item(key = "explore_title") {
                Text(
                    text = "Explorar publicações",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            if (filteredPosts.isEmpty()) {
                item(key = "explore_empty") {
                    EmptyStateCard(
                        icon = Icons.Rounded.Explore,
                        title = "Nada encontrado",
                        subtitle = "Tente outra palavra-chave ou explore uma hashtag em alta.",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                val chunked = filteredPosts.chunked(3)
                items(chunked) { rowPosts ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowPosts.forEach { post ->
                            val isCarousel = post.mediaType == "CAROUSEL" || post.mediaKeys.size > 1
                            val isPoll = post.hasPoll()
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .clickable { selectedPost = post }
                            ) {
                                ZuppyMediaImage(
                                    mediaKey = post.mediaKeys.firstOrNull().orEmpty(),
                                    contentDescription = post.caption,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (isCarousel || isPoll) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color.Black.copy(alpha = 0.62f),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isPoll) Icons.Rounded.Poll else Icons.Rounded.Collections,
                                            contentDescription = if (isPoll) "Enquete" else "Carrossel",
                                            tint = Color.White,
                                            modifier = Modifier
                                                .padding(4.dp)
                                                .size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                        repeat(3 - rowPosts.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    selectedPost?.let { post ->
        AlertDialog(
            onDismissRequest = { selectedPost = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("@${post.authorHandle}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ZuppyMediaImage(
                        mediaKey = post.mediaKeys.firstOrNull().orEmpty(),
                        contentDescription = post.caption,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Text(
                        text = post.caption.ifBlank { post.pollQuestion.ifBlank { "Publicação no Zuppy" } },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Favorite, contentDescription = null, tint = ZuppyPink, modifier = Modifier.size(16.dp))
                            Text("${post.likesCount}", style = MaterialTheme.typography.labelLarge, color = ZuppyPink)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.ChatBubble, contentDescription = null, tint = ZuppyNeonBlue, modifier = Modifier.size(15.dp))
                            Text("${post.commentsCount}", style = MaterialTheme.typography.labelLarge, color = ZuppyNeonBlue)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    selectedPost = null
                    onOpenProfile(post.authorId)
                }) { Text("Ver perfil") }
            },
            dismissButton = {
                TextButton(onClick = { selectedPost = null }) {
                    Text("Fechar", color = ZuppyBlueGray)
                }
            }
        )
    }
}

@Composable
private fun DiscoverFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pillShape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(pillShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = if (selected) {
                Modifier
                    .clip(pillShape)
                    .background(ZuppyBrandBrush)
            } else {
                Modifier
                    .clip(pillShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            }
        ) {
            Surface(
                shape = pillShape,
                color = Color.Transparent,
                border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (selected) Color.White else ZuppyBlueGray,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun CreatorRecommendationCard(
    user: UserProfile,
    isMe: Boolean,
    isFollowing: Boolean,
    followsMe: Boolean,
    showOnline: Boolean,
    presenceNowMs: Long,
    onOpen: () -> Unit,
    onToggleFollow: () -> Unit
) {
    val cardShape = RoundedCornerShape(18.dp)
    Surface(
        shape = cardShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)),
        tonalElevation = 1.dp,
        modifier = Modifier
            .width(154.dp)
            .clip(cardShape)
            .clickable(onClick = onOpen)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ZuppyAvatar(
                avatarKey = user.avatarKey,
                displayName = user.displayName,
                size = 56.dp,
                online = showOnline && user.isCurrentlyOnline(presenceNowMs)
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = user.displayName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    user.activeBadgeType()?.let { badge ->
                        Spacer(modifier = Modifier.width(3.dp))
                        VerifiedBadge(badgeType = badge, size = 14.dp)
                    }
                }
                Text(
                    text = "@${user.handle}",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = ZuppyBlueGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!isMe) {
                val btnShape = RoundedCornerShape(999.dp)
                if (isFollowing) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        OutlinedButton(
                            onClick = onToggleFollow,
                            shape = btnShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                        ) {
                            Text(
                                text = "Seguindo",
                                color = ZuppyBlueGray,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(btnShape)
                            .clickable(onClick = onToggleFollow),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(btnShape)
                                .background(ZuppyBrandBrush),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (followsMe) "Seguir de volta" else "Seguir",
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

