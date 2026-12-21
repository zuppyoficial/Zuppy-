package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Story
import com.example.data.UiState
import com.example.data.formatRelativeTime
import com.example.ui.ZuppyViewModel
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.ZuppyAvatar
import com.example.ui.components.ZuppyMediaImage
import com.example.ui.theme.ZuppyAmber
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyMint
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryViewerDialog(
    story: Story,
    viewModel: ZuppyViewModel,
    onDismiss: () -> Unit
) {
    val views by remember(story.id) { viewModel.observeStoryViews(story.id) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val authorBadge = (usersState as? UiState.Success)?.data
        ?.firstOrNull { it.uid == story.authorId }?.activeBadgeType()
    val isOwnStory = story.authorId == viewModel.currentUserId

    var progress by remember(story.id) { mutableFloatStateOf(0f) }
    var replyText by remember { mutableStateOf("") }
    var showViewersSheet by remember { mutableStateOf(false) }

    LaunchedEffect(story.id) {
        viewModel.recordStoryView(story)
        val steps = 100
        for (i in 1..steps) {
            if (!showViewersSheet && replyText.isEmpty()) {
                progress = i / steps.toFloat()
            }
            delay(80L)
        }
        if (!showViewersSheet && replyText.isEmpty()) onDismiss()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            ZuppyMediaImage(
                mediaKey = story.mediaKey,
                contentDescription = story.caption,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.65f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.8f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(CircleShape),
                        color = ZuppyCoral,
                        trackColor = Color.White.copy(alpha = 0.35f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ZuppyAvatar(
                                avatarKey = story.authorAvatarKey,
                                displayName = story.authorName,
                                size = 38.dp
                            )
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = story.authorName,
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    if (authorBadge != null) VerifiedBadge(badgeType = authorBadge)
                                }
                                Text(
                                    text = if (story.permanentHighlight) {
                                        "Destaque: ${story.highlightTitle.ifBlank { "Perfil" }}"
                                    } else {
                                        "${formatRelativeTime(story.createdAt)} · 24h"
                                    },
                                    color = Color.White.copy(alpha = 0.8f),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isOwnStory) {
                                IconButton(
                                    onClick = {
                                        viewModel.toggleHighlight(
                                            story = story,
                                            title = story.highlightTitle.ifBlank { "Destaque" },
                                            permanent = !story.permanentHighlight
                                        )
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bookmark,
                                        contentDescription = "Salvar em Destaque",
                                        tint = if (story.permanentHighlight) ZuppyAmber else Color.White
                                    )
                                }
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = Color.White)
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (story.caption.isNotBlank()) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = story.caption,
                                color = Color.White,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }

                    // Quick emoji reactions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        listOf("🔥", "❤️", "😂", "👏", "✨").forEach { emoji ->
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable {
                                        if (isOwnStory) {
                                            viewModel.recordStoryView(story, reactionEmoji = emoji)
                                        } else {
                                            viewModel.replyToStory(story, text = "", reactionEmoji = emoji)
                                        }
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(text = emoji, fontSize = 22.sp)
                                }
                            }
                        }
                    }

                    // Viewers button (for owner) & reply input
                    if (isOwnStory) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier
                                .align(Alignment.Start)
                                .clickable { showViewersSheet = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Visibility, null, tint = ZuppyMint, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "${views.size.coerceAtLeast(story.viewsCount.toInt())} visualizações",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = replyText,
                                onValueChange = { replyText = it },
                                placeholder = { Text("Responder ao story...", color = Color.White.copy(alpha = 0.7f)) },
                                singleLine = true,
                                shape = RoundedCornerShape(999.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = ZuppyMint,
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    if (replyText.isNotBlank()) {
                                        viewModel.replyToStory(story, replyText)
                                        replyText = ""
                                    }
                                },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(ZuppyCoral)
                            ) {
                                Icon(Icons.Rounded.Send, contentDescription = "Enviar", tint = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showViewersSheet) {
        ModalBottomSheet(
            onDismissRequest = { showViewersSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text("Quem visualizou (${views.size})", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(
                    modifier = Modifier.height(240.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (views.isEmpty()) {
                        item {
                            Text(
                                "Nenhuma visualização registrada ainda.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(views, key = { it.id }) { viewer ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(viewer.viewerName, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "@${viewer.viewerHandle} · ${formatRelativeTime(viewer.viewedAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (viewer.reactionEmoji.isNotBlank()) {
                                    Text(viewer.reactionEmoji, fontSize = 22.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
