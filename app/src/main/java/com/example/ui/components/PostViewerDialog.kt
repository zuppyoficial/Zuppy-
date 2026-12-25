package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.Post
import com.example.data.UserProfile
import com.example.data.VerificationBadgeType
import com.example.data.formatRelativeTime
import com.example.ui.theme.ZuppyAmber
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyMint

@Composable
fun PostViewerDialog(
    post: Post,
    authorBadge: VerificationBadgeType? = null,
    isOwnPost: Boolean,
    isLiked: Boolean,
    isSaved: Boolean,
    onDismiss: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    onToggleSave: () -> Unit,
    onTogglePin: () -> Unit,
    allUsers: List<UserProfile> = emptyList(),
    onOpenMention: ((String) -> Unit)? = null,
    onOpenHashtag: ((String) -> Unit)? = null
) {
    val mediaList = post.mediaKeys.ifEmpty { listOf("rooftop") }
    val pagerState = rememberPagerState(pageCount = { mediaList.size })
    var zoomedSlideIndex by remember { mutableStateOf<Int?>(null) }
    val heartBursts = remember { mutableStateListOf<HeartBurstEvent>() }
    var nextHeartId by remember { mutableLongStateOf(0L) }
    val haptic = LocalHapticFeedback.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp)
                .heightIn(max = 680.dp)
                .testTag("profile_post_viewer_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ZuppyAvatar(
                        avatarKey = post.authorAvatarKey,
                        displayName = post.authorName,
                        size = 36.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = post.authorName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (authorBadge != null) {
                                VerifiedBadge(badgeType = authorBadge, size = 14.dp)
                            }
                            if (post.pinned) {
                                ZuppyPillBadge(
                                    label = "Fixado",
                                    containerColor = ZuppyAmber.copy(alpha = 0.2f),
                                    contentColor = ZuppyAmber
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "@${post.authorHandle} · ${formatRelativeTime(post.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("post_viewer_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Fechar publicação"
                        )
                    }
                }

                // Media carousel / full photo
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .background(Color.Black)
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
                                    if (!isLiked) onToggleLike()
                                }
                            )
                        }
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        ZuppyMediaImage(
                            mediaKey = mediaList[page],
                            contentDescription = post.caption.ifBlank { "Foto da publicação" },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    if (mediaList.size > 1) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "${pagerState.currentPage + 1}/${mediaList.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = { zoomedSlideIndex = pagerState.currentPage },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .size(48.dp)
                            .background(Color.Black.copy(alpha = 0.52f), CircleShape)
                            .testTag("post_viewer_zoom_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomIn,
                            contentDescription = "Ampliar foto",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    FloatingHeartOverlay(
                        events = heartBursts,
                        onEventFinished = { finishedId ->
                            heartBursts.removeAll { it.id == finishedId }
                        },
                        modifier = Modifier.testTag("post_viewer_heart_overlay_${post.id}")
                    )
                }

                zoomedSlideIndex?.let { startPage ->
                    ZoomablePhotoDialog(
                        mediaKeys = mediaList,
                        initialPage = startPage,
                        contentDescription = post.caption.ifBlank { "Foto da publicação" },
                        onDismiss = { zoomedSlideIndex = null }
                    )
                }

                // Actions row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onToggleLike,
                        modifier = Modifier.testTag("post_viewer_like_button")
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Curtir",
                            tint = if (isLiked) ZuppyCoral else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "${post.likesCount}",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(
                        onClick = onOpenComments,
                        modifier = Modifier.testTag("post_viewer_comments_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = "Comentários"
                        )
                    }
                    Text(
                        text = "${post.commentsCount}",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    if (isOwnPost) {
                        TextButton(
                            onClick = onTogglePin,
                            modifier = Modifier.testTag("post_viewer_pin_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = null,
                                tint = if (post.pinned) ZuppyAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (post.pinned) "Desafixar" else "Fixar",
                                color = if (post.pinned) ZuppyAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                    IconButton(
                        onClick = onToggleSave,
                        modifier = Modifier.testTag("post_viewer_save_button")
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "Salvar",
                            tint = if (isSaved) ZuppyMint else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Location & caption
                if (post.location.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = ZuppyMint,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = post.location,
                            style = MaterialTheme.typography.labelSmall,
                            color = ZuppyMint
                        )
                    }
                }
                if (post.caption.isNotBlank()) {
                    MentionableText(
                        text = post.caption,
                        users = allUsers,
                        onOpenProfile = { uid -> onOpenMention?.invoke(uid) },
                        onOpenHashtag = onOpenHashtag,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}
