package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Story
import com.example.data.UiState
import com.example.data.formatRelativeTime
import com.example.ui.ZuppyViewModel
import com.example.ui.components.EmojiBurstEvent
import com.example.ui.components.FloatingEmojiBurstOverlay
import com.example.ui.components.MentionableText
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.ZuppyAvatar
import com.example.ui.components.ZuppyMediaImage
import com.example.ui.theme.ZuppyAmber
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyMint
import com.example.ui.theme.ZuppyStoryBrush

private const val STORY_DURATION_MS = 8_000f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryViewerDialog(
    story: Story,
    viewModel: ZuppyViewModel,
    onDismiss: () -> Unit,
    onOpenProfile: ((String) -> Unit)? = null,
    onOpenHashtag: ((String) -> Unit)? = null
) {
    val storiesState by viewModel.storiesState.collectAsStateWithLifecycle()
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val allUsers = (usersState as? UiState.Success)?.data.orEmpty()
    val haptic = LocalHapticFeedback.current
    val emojiBursts = remember { mutableStateListOf<EmojiBurstEvent>() }
    var nextEmojiBurstId by remember { mutableLongStateOf(0L) }

    val authorGroups = remember(storiesState, story.id, story.authorId, story.permanentHighlight, story.highlightTitle) {
        val loaded = (storiesState as? UiState.Success)?.data.orEmpty()
        if (story.permanentHighlight) {
            val matching = loaded.filter { candidate ->
                candidate.authorId == story.authorId &&
                    candidate.permanentHighlight &&
                    candidate.highlightTitle == story.highlightTitle
            }.sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
            listOf(
                when {
                    matching.isEmpty() -> listOf(story)
                    matching.any { it.id == story.id } -> matching
                    else -> matching + story
                }
            )
        } else {
            val active = loaded.filter { !it.permanentHighlight }
                .let { list -> if (list.any { it.id == story.id }) list else list + story }
            val grouped = active
                .groupBy { it.authorId }
                .mapValues { (_, list) -> list.sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE } }
            val orderedAuthors = grouped.entries
                .sortedWith(
                    compareByDescending<Map.Entry<String, List<Story>>> { it.key == story.authorId }
                        .thenByDescending { it.value.maxOfOrNull { s -> s.createdAt?.seconds ?: 0L } ?: 0L }
                )
            orderedAuthors.map { it.value }.ifEmpty { listOf(listOf(story)) }
        }
    }

    var currentStoryId by remember(story.id) { mutableStateOf(story.id) }
    val currentAuthorIndex = authorGroups.indexOfFirst { group ->
        group.any { it.id == currentStoryId }
    }.takeIf { it >= 0 } ?: 0
    val authorStories = authorGroups.getOrNull(currentAuthorIndex) ?: listOf(story)
    val currentIndex = authorStories.indexOfFirst { it.id == currentStoryId }.takeIf { it >= 0 } ?: 0
    val currentStory = authorStories.getOrNull(currentIndex) ?: story

    val views by remember(currentStory.id) { viewModel.observeStoryViews(currentStory.id) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val authorBadge = allUsers.firstOrNull { it.uid == currentStory.authorId }?.activeBadgeType()
    val isOwnStory = currentStory.authorId == viewModel.currentUserId

    var progress by remember(currentStory.id) { mutableFloatStateOf(0f) }
    var isHolding by remember { mutableStateOf(false) }
    var replyText by remember(currentStory.id) { mutableStateOf("") }
    var showViewersSheet by remember { mutableStateOf(false) }
    var showHighlightDialog by remember(currentStory.id) { mutableStateOf(false) }

    val latestAuthorGroups by rememberUpdatedState(authorGroups)
    val latestAuthorIndex by rememberUpdatedState(currentAuthorIndex)
    val latestAuthorStories by rememberUpdatedState(authorStories)
    val latestCurrentIndex by rememberUpdatedState(currentIndex)
    val latestOnDismiss by rememberUpdatedState(onDismiss)

    val isPaused = showViewersSheet || showHighlightDialog || replyText.isNotEmpty() || isHolding

    LaunchedEffect(currentStory.id) {
        viewModel.recordStoryView(currentStory)
    }

    LaunchedEffect(currentStory.id, isPaused) {
        if (isPaused) return@LaunchedEffect
        var lastFrameNanos = 0L
        while (progress < 1f) {
            withFrameNanos { frameNanos ->
                if (lastFrameNanos != 0L) {
                    val deltaMs = ((frameNanos - lastFrameNanos) / 1_000_000f).coerceIn(0f, 100f)
                    progress = (progress + deltaMs / STORY_DURATION_MS).coerceIn(0f, 1f)
                }
                lastFrameNanos = frameNanos
            }
        }
        val storiesList = latestAuthorStories
        val idx = latestCurrentIndex
        val groups = latestAuthorGroups
        val aIdx = latestAuthorIndex
        when {
            idx < storiesList.lastIndex -> currentStoryId = storiesList[idx + 1].id
            aIdx < groups.lastIndex -> currentStoryId = groups[aIdx + 1].first().id
            else -> latestOnDismiss()
        }
    }

    val goPrevious: () -> Unit = {
        when {
            currentIndex > 0 -> currentStoryId = authorStories[currentIndex - 1].id
            currentAuthorIndex > 0 -> currentStoryId = authorGroups[currentAuthorIndex - 1].last().id
            else -> progress = 0f
        }
    }

    val goNext: () -> Unit = {
        when {
            currentIndex < authorStories.lastIndex -> currentStoryId = authorStories[currentIndex + 1].id
            currentAuthorIndex < authorGroups.lastIndex -> currentStoryId = authorGroups[currentAuthorIndex + 1].first().id
            else -> onDismiss()
        }
    }

    val goPreviousAuthor: () -> Unit = {
        if (currentAuthorIndex > 0) {
            currentStoryId = authorGroups[currentAuthorIndex - 1].first().id
        } else {
            progress = 0f
        }
    }

    val goNextAuthor: () -> Unit = {
        if (currentAuthorIndex < authorGroups.lastIndex) {
            currentStoryId = authorGroups[currentAuthorIndex + 1].first().id
        } else {
            onDismiss()
        }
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
            AnimatedContent(
                targetState = currentStory,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "story_transition",
                modifier = Modifier.fillMaxSize()
            ) { displayedStory ->
                ZuppyMediaImage(
                    mediaKey = displayedStory.mediaKey,
                    contentDescription = displayedStory.caption,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.72f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.8f)
                            )
                        )
                    )
            )

            // Tap left/right to navigate between stories; swipe left/right to switch authors; hold to pause
            var wasLongHold by remember { mutableStateOf(false) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(currentStory.id, authorGroups.size) {
                        var totalDragX = 0f
                        detectHorizontalDragGestures(
                            onDragStart = {
                                totalDragX = 0f
                                isHolding = true
                            },
                            onDragCancel = {
                                totalDragX = 0f
                                isHolding = false
                            },
                            onDragEnd = {
                                isHolding = false
                                when {
                                    totalDragX <= -90f -> goNextAuthor()
                                    totalDragX >= 90f -> goPreviousAuthor()
                                }
                                totalDragX = 0f
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                totalDragX += dragAmount
                            }
                        )
                    }
                    .pointerInput(currentStory.id, authorStories.size, authorGroups.size) {
                        detectTapGestures(
                            onPress = {
                                val downAt = System.currentTimeMillis()
                                wasLongHold = false
                                isHolding = true
                                try {
                                    tryAwaitRelease()
                                } finally {
                                    wasLongHold = (System.currentTimeMillis() - downAt) >= 280L
                                    isHolding = false
                                }
                            },
                            onTap = { offset ->
                                if (wasLongHold) return@detectTapGestures
                                if (offset.x < size.width * 0.32f) {
                                    goPrevious()
                                } else {
                                    goNext()
                                }
                            }
                        )
                    }
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StoryProgressBar(
                        totalSegments = authorStories.size,
                        currentIndex = currentIndex,
                        currentProgress = progress,
                        modifier = Modifier.fillMaxWidth()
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
                                avatarKey = currentStory.authorAvatarKey,
                                displayName = currentStory.authorName,
                                size = 38.dp
                            )
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = currentStory.authorName,
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    if (authorBadge != null) VerifiedBadge(badgeType = authorBadge)
                                }
                                Text(
                                    text = buildString {
                                        if (currentStory.permanentHighlight) {
                                            append("Destaque: ${currentStory.highlightTitle.ifBlank { "Perfil" }}")
                                        } else {
                                            append("${formatRelativeTime(currentStory.createdAt)} · 24h")
                                        }
                                        if (isHolding) append(" · Pausado")
                                    },
                                    color = Color.White.copy(alpha = 0.85f),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isOwnStory) {
                                IconButton(
                                    onClick = { showHighlightDialog = true }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bookmark,
                                        contentDescription = "Salvar em Destaque",
                                        tint = if (currentStory.permanentHighlight) ZuppyAmber else Color.White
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
                    if (currentStory.caption.isNotBlank()) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            MentionableText(
                                text = currentStory.caption,
                                users = allUsers,
                                onOpenProfile = { uid ->
                                    if (onOpenProfile != null) {
                                        onDismiss()
                                        onOpenProfile(uid)
                                    }
                                },
                                onOpenHashtag = onOpenHashtag?.let { openTag ->
                                    { tag ->
                                        onDismiss()
                                        openTag(tag)
                                    }
                                },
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
                        listOf("🔥", "❤️", "😂", "👏", "✨").forEachIndexed { idx, emoji ->
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        nextEmojiBurstId += 1L
                                        val bias = (idx + 0.5f) / 5f
                                        emojiBursts.add(
                                            EmojiBurstEvent(
                                                id = nextEmojiBurstId,
                                                emoji = emoji,
                                                horizontalBias = bias.coerceIn(0.14f, 0.86f)
                                            )
                                        )
                                        if (isOwnStory) {
                                            viewModel.recordStoryView(currentStory, reactionEmoji = emoji)
                                        } else {
                                            viewModel.replyToStory(currentStory, text = "", reactionEmoji = emoji)
                                        }
                                    }
                                    .testTag("story_quick_reaction_$idx")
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
                                    text = "${views.size.coerceAtLeast(currentStory.viewsCount.toInt())} visualizações",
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
                                        viewModel.replyToStory(currentStory, replyText)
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

                FloatingEmojiBurstOverlay(
                    events = emojiBursts,
                    onEventFinished = { finishedId ->
                        emojiBursts.removeAll { it.id == finishedId }
                    },
                    modifier = Modifier.testTag("story_emoji_burst_overlay")
                )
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
                val sortedViews = remember(views) {
                    views.sortedByDescending { it.viewedAt?.seconds ?: 0L }
                }
                Text(
                    text = "Quem visualizou (${sortedViews.size})",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(
                    modifier = Modifier.height(280.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (sortedViews.isEmpty()) {
                        item {
                            Text(
                                "Nenhuma visualização registrada ainda.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 16.dp)
                            )
                        }
                    } else {
                        items(sortedViews, key = { it.id }) { viewer ->
                            val viewerProfile = allUsers.firstOrNull {
                                it.uid == viewer.userId || it.id == viewer.userId
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(enabled = viewer.userId.isNotBlank() && onOpenProfile != null) {
                                        showViewersSheet = false
                                        onDismiss()
                                        onOpenProfile?.invoke(viewer.userId)
                                    }
                                    .padding(horizontal = 6.dp, vertical = 8.dp)
                                    .testTag("story_viewer_row_${viewer.userId}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ZuppyAvatar(
                                    avatarKey = viewerProfile?.avatarKey ?: "mascot",
                                    displayName = viewerProfile?.displayName ?: viewer.viewerName,
                                    size = 42.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = viewerProfile?.displayName ?: viewer.viewerName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        viewerProfile?.activeBadgeType()?.let { badge ->
                                            VerifiedBadge(badgeType = badge, size = 15.dp)
                                        }
                                    }
                                    Text(
                                        text = "@${viewerProfile?.handle?.ifBlank { viewer.viewerHandle } ?: viewer.viewerHandle} · ${formatRelativeTime(viewer.viewedAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (viewer.reactionEmoji.isNotBlank()) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = viewer.reactionEmoji,
                                            fontSize = 20.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showHighlightDialog) {
        var titleInput by remember(currentStory.id) { mutableStateOf(currentStory.highlightTitle.ifBlank { "Novidades" }) }
        val presets = remember { listOf("Viagens", "Novidades", "Dicas", "Favoritos") }
        AlertDialog(
            onDismissRequest = { showHighlightDialog = false },
            title = { Text(if (currentStory.permanentHighlight) "Editar Destaque" else "Fixar nos Destaques") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it.take(30) },
                        label = { Text("Título do destaque") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(presets) { preset ->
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
                        viewModel.toggleHighlight(currentStory, titleInput.trim().ifBlank { "Destaque" }, true)
                        showHighlightDialog = false
                    }
                ) {
                    Text(if (currentStory.permanentHighlight) "Salvar título" else "Fixar")
                }
            },
            dismissButton = {
                Row {
                    if (currentStory.permanentHighlight) {
                        TextButton(
                            onClick = {
                                viewModel.toggleHighlight(currentStory, "", false)
                                showHighlightDialog = false
                            }
                        ) {
                            Text("Remover", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    TextButton(onClick = { showHighlightDialog = false }) { Text("Cancelar") }
                }
            }
        )
    }
}

@Composable
private fun StoryProgressBar(
    totalSegments: Int,
    currentIndex: Int,
    currentProgress: Float,
    modifier: Modifier = Modifier
) {
    val count = totalSegments.coerceAtLeast(1)
    val safeIndex = currentIndex.coerceIn(0, count - 1)
    val safeProgress = currentProgress.coerceIn(0f, 1f)
    val segmentShape = RoundedCornerShape(999.dp)

    Row(
        modifier = modifier
            .testTag("story_progress_bar")
            .semantics {
                contentDescription = "Progresso do story ${safeIndex + 1} de $count"
                progressBarRangeInfo = ProgressBarRangeInfo(safeProgress, 0f..1f)
            },
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        repeat(count) { index ->
            val fillFraction = when {
                index < safeIndex -> 1f
                index == safeIndex -> safeProgress
                else -> 0f
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(segmentShape)
                    .background(Color.White.copy(alpha = 0.30f))
                    .testTag("story_progress_segment_$index")
            ) {
                if (fillFraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fillFraction)
                            .clip(segmentShape)
                            .background(ZuppyStoryBrush)
                    )
                }
            }
        }
    }
}
