package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Post
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.ZuppyViewModel
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.ZuppyAvatar
import com.example.ui.components.ZuppyMediaImage
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyMint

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

    var query by remember { mutableStateOf("") }
    var filterTab by remember { mutableIntStateOf(0) } // 0=Tudo, 1=Usuários, 2=#Hashtags, 3=Publicações, 4=Fotos, 5=Carrossel, 6=Enquetes
    var onlyVerified by remember { mutableStateOf(false) }
    var selectedPost by remember { mutableStateOf<Post?>(null) }

    val users = (usersState as? UiState.Success)?.data.orEmpty()
    val posts = (postsState as? UiState.Success)?.data.orEmpty()
    val follows = (followsState as? UiState.Success)?.data.orEmpty()
    val blockedIds = (privateInfoState as? UiState.Success)?.data?.blockedUserIds.orEmpty()
    val showOthersOnline = (userSettingsState as? UiState.Success)?.data?.viewOthersOnlineStatus ?: true

    val trendingTags by remember(posts) {
        derivedStateOf {
            posts.flatMap { it.hashtags }
                .groupingBy { it }
                .eachCount()
                .entries
                .sortedByDescending { it.value }
                .map { it.key }
                .take(10)
                .ifEmpty { listOf("zuppy", "sunset", "criadores", "reels", "lifestyle") }
        }
    }

    val cleanQuery = query.trim().lowercase().removePrefix("#").removePrefix("@")

    val verifiedUserIds = remember(users) {
        users.filter { it.activeBadgeType() != null }.map { it.uid.ifBlank { it.id } }.toSet()
    }

    val filteredUsers = users.filter { user ->
        user.uid !in blockedIds &&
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
                post.hashtags.any { it.contains(cleanQuery) } ||
                post.authorHandle.lowercase().contains(cleanQuery))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        item(key = "search_bar") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Buscar pessoas, #hashtags ou posts...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("discover_search_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item(key = "verified_toggle") {
                        FilterChip(
                            selected = onlyVerified,
                            onClick = { onlyVerified = !onlyVerified },
                            label = { Text("Verificados") },
                            modifier = Modifier.testTag("discover_filter_verified")
                        )
                    }
                    items(
                        listOf("Tudo", "Usuários", "#Hashtags", "Publicações", "Fotos", "Carrossel", "Enquetes")
                            .withIndex()
                            .toList()
                    ) { (idx, label) ->
                        FilterChip(
                            selected = filterTab == idx,
                            onClick = { filterTab = idx },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        if (filterTab == 0 || filterTab == 2) {
            item(key = "trending_tags") {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    Text("Em alta no Zuppy", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(trendingTags, key = { it }) { tag ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (cleanQuery == tag) ZuppyCoral else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.clickable {
                                    query = if (cleanQuery == tag) "" else "#$tag"
                                }
                            ) {
                                Text(
                                    text = "#$tag",
                                    color = if (cleanQuery == tag) MaterialTheme.colorScheme.onPrimary else ZuppyMint,
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (filterTab == 0 || filterTab == 1) {
            item(key = "recommended_creators") {
                val creators = filteredUsers.filter { it.uid != viewModel.currentUserId }
                    .ifEmpty { filteredUsers }
                if (creators.isNotEmpty()) {
                    Column(modifier = Modifier.padding(vertical = 12.dp)) {
                        Text(
                            text = "Criadores recomendados",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(creators, key = { it.uid }) { user ->
                                val isFollowing = follows.any {
                                    it.followerId == viewModel.currentUserId && it.targetId == user.uid
                                }
                                CreatorRecommendationCard(
                                    user = user,
                                    isMe = user.uid == viewModel.currentUserId,
                                    isFollowing = isFollowing,
                                    showOnline = user.uid == viewModel.currentUserId || showOthersOnline,
                                    onOpen = { onOpenProfile(user.uid) },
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
                    style = MaterialTheme.typography.titleMedium,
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
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedPost = post }
                            ) {
                                ZuppyMediaImage(
                                    mediaKey = post.mediaKeys.firstOrNull().orEmpty(),
                                    contentDescription = post.caption,
                                    modifier = Modifier.fillMaxSize()
                                )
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
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { selectedPost = null },
            title = { Text("@${post.authorHandle}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ZuppyMediaImage(
                        mediaKey = post.mediaKeys.firstOrNull().orEmpty(),
                        contentDescription = post.caption,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Text(post.caption.ifBlank { "Publicação no Zuppy" })
                    Text(
                        "❤️ ${post.likesCount}   💬 ${post.commentsCount}",
                        style = MaterialTheme.typography.labelLarge,
                        color = ZuppyMint
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    selectedPost = null
                    onOpenProfile(post.authorId)
                }) { Text("Ver perfil") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { selectedPost = null }) {
                    Text("Fechar")
                }
            }
        )
    }
}

@Composable
private fun CreatorRecommendationCard(
    user: UserProfile,
    isMe: Boolean,
    isFollowing: Boolean,
    showOnline: Boolean,
    onOpen: () -> Unit,
    onToggleFollow: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier
            .width(152.dp)
            .clickable(onClick = onOpen)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ZuppyAvatar(
                avatarKey = user.avatarKey,
                displayName = user.displayName,
                size = 56.dp,
                online = showOnline && user.online
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = user.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                user.activeBadgeType()?.let { badge -> VerifiedBadge(badgeType = badge) }
            }
            Text(
                text = "@${user.handle}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            if (!isMe) {
                if (isFollowing) {
                    OutlinedButton(
                        onClick = onToggleFollow,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Seguindo", maxLines = 1) }
                } else {
                    Button(
                        onClick = onToggleFollow,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ZuppyCoral),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Seguir", maxLines = 1) }
                }
            }
        }
    }
}
