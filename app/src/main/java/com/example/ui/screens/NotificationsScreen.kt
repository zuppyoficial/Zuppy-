package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.remember
import com.example.data.AppNotification
import com.example.data.UiState
import com.example.data.formatRelativeTime
import com.example.ui.ZuppyViewModel
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.ZuppyAvatar
import com.example.ui.theme.ZuppyAmber
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyMint
import com.example.ui.theme.ZuppyViolet

@Composable
fun NotificationsScreen(
    viewModel: ZuppyViewModel,
    onOpenProfile: (String) -> Unit = {},
    onOpenMessageNotification: (AppNotification) -> Unit = {}
) {
    val state by viewModel.notificationsState.collectAsStateWithLifecycle()
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val notifications = (state as? UiState.Success)?.data.orEmpty()
    val verifiedBadgeMap = remember(usersState) {
        com.example.data.buildVerifiedBadgeMap((usersState as? UiState.Success)?.data.orEmpty())
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        item(key = "notif_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Notificações", style = MaterialTheme.typography.headlineMedium)
                if (notifications.any { !it.read }) {
                    TextButton(onClick = { viewModel.markAllNotificationsRead() }) {
                        Text("Marcar lidas")
                    }
                }
            }
        }

        if (notifications.isEmpty()) {
            item(key = "empty_notif") {
                EmptyStateCard(
                    icon = Icons.Rounded.Notifications,
                    title = "Tudo tranquilo por aqui",
                    subtitle = "Novos seguidores, curtidas, comentários, marcações e mensagens aparecerão em tempo real.",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            items(notifications, key = { it.id }) { notif ->
                val (icon, tint) = notificationStyle(notif.type)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .testTag("notification_item_${notif.id}"),
                    shape = MaterialTheme.shapes.medium,
                    color = if (!notif.read) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
                    onClick = {
                        if (!notif.read) viewModel.markNotificationRead(notif.id)
                        if (notif.type == "MESSAGE") {
                            onOpenMessageNotification(notif)
                        } else if (notif.actorId.isNotBlank()) {
                            onOpenProfile(notif.actorId)
                        }
                    },
                    enabled = notif.type == "MESSAGE" || notif.actorId.isNotBlank()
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
                                    style = MaterialTheme.typography.titleSmall
                                )
                                verifiedBadgeMap[notif.actorId]?.let { badge -> VerifiedBadge(badgeType = badge) }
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
    else -> Icons.Rounded.Notifications to ZuppyViolet
}
