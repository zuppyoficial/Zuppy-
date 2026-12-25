package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberSwipeToDismissBoxState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppNotification
import com.example.data.UiState
import com.example.data.buildVerifiedBadgeMap
import com.example.data.formatRelativeTime
import com.example.ui.ZuppyViewModel
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.ZuppyAvatar
import com.example.ui.theme.ZuppyAmber
import com.example.ui.theme.ZuppyBrandBrush
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyMint
import com.example.ui.theme.ZuppyViolet
import com.google.firebase.Timestamp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar

private sealed interface NotificationListEntry {
    data class SectionHeader(val key: String, val label: String) : NotificationListEntry
    data class Item(val notification: AppNotification) : NotificationListEntry
}

private fun notificationDayBucket(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return "Anteriores"
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { time = date }
    val sameYear = now.get(Calendar.YEAR) == target.get(Calendar.YEAR)
    val dayDiff = now.get(Calendar.DAY_OF_YEAR) - target.get(Calendar.DAY_OF_YEAR)
    return when {
        sameYear && dayDiff == 0 -> "Hoje"
        sameYear && dayDiff == 1 -> "Ontem"
        else -> {
            val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
            if (
                yesterday.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
                yesterday.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
            ) {
                "Ontem"
            } else {
                "Anteriores"
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    viewModel: ZuppyViewModel,
    onOpenProfile: (String) -> Unit = {},
    onOpenPost: (String) -> Unit = {},
    onOpenStory: (String) -> Unit = {},
    onOpenMessageNotification: (AppNotification) -> Unit = {}
) {
    val state by viewModel.notificationsState.collectAsStateWithLifecycle()
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val followsState by viewModel.followsState.collectAsStateWithLifecycle()
    val postsState by viewModel.feedPostsState.collectAsStateWithLifecycle()
    val storiesState by viewModel.storiesState.collectAsStateWithLifecycle()
    val notifications = (state as? UiState.Success)?.data.orEmpty()
    val allUsers = (usersState as? UiState.Success)?.data.orEmpty()
    val follows = (followsState as? UiState.Success)?.data.orEmpty()
    val knownPostIds = remember(postsState) {
        (postsState as? UiState.Success)?.data.orEmpty().map { it.id }.toSet()
    }
    val knownStoryIds = remember(storiesState) {
        (storiesState as? UiState.Success)?.data.orEmpty().map { it.id }.toSet()
    }
    val verifiedBadgeMap = remember(allUsers) { buildVerifiedBadgeMap(allUsers) }
    val unreadLikes = remember(notifications) { notifications.count { !it.read && it.type == "LIKE" } }
    val unreadComments = remember(notifications) { notifications.count { !it.read && (it.type == "COMMENT" || it.type == "REPLY") } }
    val unreadFollows = remember(notifications) { notifications.count { !it.read && it.type == "FOLLOW" } }
    val unreadMessages = remember(notifications) { notifications.count { !it.read && it.type == "MESSAGE" } }
    val unreadTotal = remember(notifications) { notifications.count { !it.read } }
    val readTotal = remember(notifications) { notifications.count { it.read } }

    var selectedCategory by remember { mutableIntStateOf(0) } // 0=Todas, 1=Curtidas, 2=Comentários, 3=Seguidores, 4=Mensagens
    var showClearReadDialog by remember { mutableStateOf(false) }

    val filteredNotifications = remember(notifications, selectedCategory) {
        when (selectedCategory) {
            1 -> notifications.filter { it.type == "LIKE" }
            2 -> notifications.filter { it.type == "COMMENT" || it.type == "REPLY" }
            3 -> notifications.filter { it.type == "FOLLOW" }
            4 -> notifications.filter { it.type == "MESSAGE" }
            else -> notifications
        }
    }

    val groupedEntries = remember(filteredNotifications) {
        val bucketOrder = listOf("Hoje", "Ontem", "Anteriores")
        val grouped = filteredNotifications.groupBy { notificationDayBucket(it.createdAt) }
        buildList {
            bucketOrder.forEach { bucket ->
                val list = grouped[bucket].orEmpty()
                if (list.isNotEmpty()) {
                    add(NotificationListEntry.SectionHeader(key = "header_$bucket", label = bucket))
                    list.forEach { add(NotificationListEntry.Item(it)) }
                }
            }
        }
    }

    var isRefreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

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
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            item(key = "notif_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Notificações", style = MaterialTheme.typography.headlineMedium)
                            if (unreadTotal > 0) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = ZuppyCoral
                                ) {
                                    Text(
                                        text = if (unreadTotal > 99) "99+" else unreadTotal.toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        if (unreadTotal > 0 && readTotal == 0) {
                            TextButton(
                                onClick = { viewModel.markAllNotificationsRead() },
                                modifier = Modifier.testTag("notif_mark_all_read_button")
                            ) {
                                Text("Marcar lidas")
                            }
                        } else if (readTotal > 0 && unreadTotal == 0) {
                            TextButton(
                                onClick = { showClearReadDialog = true },
                                modifier = Modifier.testTag("notif_clear_read_button")
                            ) {
                                Text("Limpar lidas", color = ZuppyCoral)
                            }
                        }
                    }
                    if (unreadTotal > 0 && readTotal > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { viewModel.markAllNotificationsRead() },
                                modifier = Modifier.testTag("notif_mark_all_read_button")
                            ) {
                                Text("Marcar lidas")
                            }
                            TextButton(
                                onClick = { showClearReadDialog = true },
                                modifier = Modifier.testTag("notif_clear_read_button")
                            ) {
                                Text("Limpar lidas", color = ZuppyCoral)
                            }
                        }
                    }
                }
            }

            if (unreadLikes > 0 || unreadComments > 0 || unreadFollows > 0) {
                item(key = "notif_summary_counters") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ZuppyCoral.copy(alpha = 0.14f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Rounded.Favorite, null, tint = ZuppyCoral, modifier = Modifier.size(16.dp))
                                Text("$unreadLikes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ZuppyCoral)
                                Text("Curtidas", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ZuppyMint.copy(alpha = 0.14f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Rounded.ChatBubble, null, tint = ZuppyMint, modifier = Modifier.size(16.dp))
                                Text("$unreadComments", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ZuppyMint)
                                Text("Comentários", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ZuppyViolet.copy(alpha = 0.14f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Rounded.PersonAdd, null, tint = ZuppyViolet, modifier = Modifier.size(16.dp))
                                Text("$unreadFollows", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ZuppyViolet)
                                Text("Seguidores", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            item(key = "notif_filter_chips") {
                val chips = listOf(
                    if (unreadTotal > 0) "Todas ($unreadTotal)" else "Todas",
                    if (unreadLikes > 0) "Curtidas ($unreadLikes)" else "Curtidas",
                    if (unreadComments > 0) "Comentários ($unreadComments)" else "Comentários",
                    if (unreadFollows > 0) "Seguidores ($unreadFollows)" else "Seguidores",
                    if (unreadMessages > 0) "Mensagens ($unreadMessages)" else "Mensagens"
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(chips.size, key = { it }) { idx ->
                        FilterChip(
                            selected = selectedCategory == idx,
                            onClick = { selectedCategory = idx },
                            label = { Text(chips[idx]) },
                            modifier = Modifier.testTag("notif_filter_chip_$idx")
                        )
                    }
                }
            }

            if (groupedEntries.isEmpty()) {
                item(key = "empty_notif") {
                    EmptyStateCard(
                        icon = Icons.Rounded.Notifications,
                        title = "Tudo tranquilo por aqui",
                        subtitle = "Novos seguidores, curtidas, comentários, marcações e mensagens aparecerão em tempo real.",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                items(
                    items = groupedEntries,
                    key = { entry ->
                        when (entry) {
                            is NotificationListEntry.SectionHeader -> entry.key
                            is NotificationListEntry.Item -> entry.notification.id
                        }
                    }
                ) { entry ->
                    when (entry) {
                        is NotificationListEntry.SectionHeader -> {
                            Text(
                                text = entry.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                                    .testTag("notif_section_${entry.label.lowercase()}")
                            )
                        }
                        is NotificationListEntry.Item -> {
                            val notif = entry.notification
                            val dismissState = rememberSwipeToDismissBoxState(
                                confirmValueChange = { value ->
                                    if (value == SwipeToDismissBoxValue.EndToStart) {
                                        viewModel.deleteNotification(notif.id)
                                        true
                                    } else {
                                        false
                                    }
                                }
                            )
                            SwipeToDismissBox(
                                state = dismissState,
                                enableDismissFromStartToEnd = false,
                                enableDismissFromEndToStart = true,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                backgroundContent = {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(MaterialTheme.shapes.medium)
                                            .background(ZuppyCoral)
                                            .padding(horizontal = 20.dp),
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "Excluir",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.Delete,
                                                contentDescription = "Excluir notificação",
                                                tint = Color.White
                                            )
                                        }
                                    }
                                }
                            ) {
                                NotificationCardRow(
                                    notif = notif,
                                    verifiedBadge = verifiedBadgeMap[notif.actorId],
                                    viewModel = viewModel,
                                    allUsers = allUsers,
                                    follows = follows,
                                    knownPostIds = knownPostIds,
                                    knownStoryIds = knownStoryIds,
                                    onOpenProfile = onOpenProfile,
                                    onOpenPost = onOpenPost,
                                    onOpenStory = onOpenStory,
                                    onOpenMessageNotification = onOpenMessageNotification
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearReadDialog) {
        AlertDialog(
            onDismissRequest = { showClearReadDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Limpar notificações lidas?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "As notificações já lidas serão removidas da sua lista. As não lidas continuarão visíveis."
                )
            },
            dismissButton = {
                TextButton(onClick = { showClearReadDialog = false }) { Text("Cancelar") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearReadNotifications()
                        showClearReadDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ZuppyCoral),
                    modifier = Modifier.testTag("notif_clear_read_confirm_button")
                ) {
                    Text("Limpar")
                }
            }
        )
    }
}

@Composable
private fun NotificationCardRow(
    notif: AppNotification,
    verifiedBadge: com.example.data.VerificationBadgeType?,
    viewModel: ZuppyViewModel,
    allUsers: List<com.example.data.UserProfile>,
    follows: List<com.example.data.FollowEdge>,
    knownPostIds: Set<String>,
    knownStoryIds: Set<String>,
    onOpenProfile: (String) -> Unit,
    onOpenPost: (String) -> Unit,
    onOpenStory: (String) -> Unit,
    onOpenMessageNotification: (AppNotification) -> Unit
) {
    val (icon, tint) = notificationStyle(notif.type)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("notification_item_${notif.id}"),
        shape = MaterialTheme.shapes.medium,
        color = if (!notif.read) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
        onClick = {
            if (!notif.read) viewModel.markNotificationRead(notif.id)
            when {
                notif.type == "MESSAGE" -> onOpenMessageNotification(notif)
                notif.type == "STORY_MENTION" && notif.targetId.isNotBlank() && notif.targetId in knownStoryIds ->
                    onOpenStory(notif.targetId)
                notif.type in setOf("LIKE", "COMMENT", "REPLY", "TAG") &&
                    notif.targetId.isNotBlank() &&
                    notif.targetId in knownPostIds ->
                    onOpenPost(notif.targetId)
                notif.type == "TAG" &&
                    notif.targetId.isNotBlank() &&
                    allUsers.any { it.uid.ifBlank { it.id } == notif.targetId } ->
                    onOpenProfile(notif.targetId)
                notif.actorId.isNotBlank() -> onOpenProfile(notif.actorId)
            }
        },
        enabled = notif.type == "MESSAGE" || notif.actorId.isNotBlank() || notif.targetId.isNotBlank()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box {
                ZuppyAvatar(
                    avatarKey = notif.actorAvatarKey,
                    displayName = notif.actorName,
                    size = 46.dp
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(tint),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = notif.actorName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    verifiedBadge?.let { badge -> VerifiedBadge(badgeType = badge) }
                }
                Text(
                    text = notif.message,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = formatRelativeTime(notif.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (notif.type == "FOLLOW" && notif.actorId.isNotBlank() && notif.actorId != viewModel.currentUserId) {
                val actorProfile = allUsers.firstOrNull { it.uid.ifBlank { it.id } == notif.actorId }
                val actorFollowsMe = follows.any {
                    it.followerId == notif.actorId && it.targetId == viewModel.currentUserId
                }
                val iFollowActor = follows.any {
                    it.followerId == viewModel.currentUserId && it.targetId == notif.actorId
                }
                if (actorProfile != null) {
                    if (iFollowActor) {
                        TextButton(
                            onClick = { viewModel.toggleFollow(actorProfile, true) },
                            modifier = Modifier.testTag("notif_follow_action_${notif.actorId}")
                        ) {
                            Text(
                                text = "Seguindo",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .background(ZuppyBrandBrush)
                                .clickable { viewModel.toggleFollow(actorProfile, false) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("notif_follow_action_${notif.actorId}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (actorFollowsMe) "Seguir de volta" else "Seguir",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            if (!notif.read) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(ZuppyCoral)
                )
            }
        }
    }
}

private fun notificationStyle(type: String): Pair<ImageVector, Color> = when (type) {
    "FOLLOW" -> Icons.Rounded.PersonAdd to ZuppyViolet
    "LIKE" -> Icons.Rounded.Favorite to ZuppyCoral
    "COMMENT", "REPLY" -> Icons.Rounded.ChatBubble to ZuppyMint
    "TAG" -> Icons.Rounded.AlternateEmail to ZuppyAmber
    "MESSAGE" -> Icons.Rounded.Forum to ZuppyMint
    "STORY_MENTION" -> Icons.Rounded.AutoAwesome to ZuppyCoral
    "MODERATION" -> Icons.Rounded.Gavel to ZuppyAmber
    else -> Icons.Rounded.Notifications to ZuppyViolet
}
