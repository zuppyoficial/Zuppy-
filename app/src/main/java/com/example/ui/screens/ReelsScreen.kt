package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Visibility
import com.example.ui.components.AiGeneratedBadge
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Reel
import com.example.data.UiState
import com.example.ui.ZuppyViewModel
import com.example.ui.components.EmptyStateCard
import com.example.data.VerificationBadgeType
import com.example.data.buildVerifiedBadgeMap
import com.example.ui.components.BadgeMeaningDialog
import com.example.ui.components.FloatingHeartOverlay
import com.example.ui.components.HeartBurstEvent
import com.example.ui.components.MentionableText
import com.example.ui.components.SendGiftDialog
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.ZuppyAvatar
import com.example.ui.components.ZuppyMediaImage
import com.example.ui.theme.ZuppyBrandBrush
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyMint

@Composable
fun ReelsScreen(
    viewModel: ZuppyViewModel,
    onOpenCreateReel: () -> Unit,
    onOpenProfile: (String) -> Unit,
    onOpenHashtag: ((String) -> Unit)? = null
) {
    val reelsState by viewModel.reelsState.collectAsStateWithLifecycle()
    val likedReelIds by viewModel.likedReelIds.collectAsStateWithLifecycle()
    val followsState by viewModel.followsState.collectAsStateWithLifecycle()
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val monetizationConfig by viewModel.monetizationConfigState.collectAsStateWithLifecycle()
    val sponsoredAds by viewModel.sponsoredAdsState.collectAsStateWithLifecycle()
    val paidConfig by viewModel.paidEconomyConfigState.collectAsStateWithLifecycle()
    val myWallet by viewModel.myWalletState.collectAsStateWithLifecycle()
    val videoAd = remember(sponsoredAds, paidConfig.adsEnabled) {
        if (!paidConfig.adsEnabled) null
        else sponsoredAds.firstOrNull { it.status == "ACTIVE" && it.placement in setOf("VIDEO", "BOTH") }
    }
    val aiConfig by viewModel.aiConfigState.collectAsStateWithLifecycle()
    var giftingReel by remember { mutableStateOf<Reel?>(null) }
    var captioningReel by remember { mutableStateOf<Reel?>(null) }
    var generatedReelCaption by remember { mutableStateOf<String?>(null) }
    var isGeneratingCaption by remember { mutableStateOf(false) }
    var captionError by remember { mutableStateOf<String?>(null) }

    val follows = (followsState as? UiState.Success)?.data.orEmpty()
    val users = (usersState as? UiState.Success)?.data.orEmpty()
    val verifiedBadgeMap = remember(users) { buildVerifiedBadgeMap(users) }
    var commentingReel by remember { mutableStateOf<Reel?>(null) }
    var deletingReel by remember { mutableStateOf<Reel?>(null) }
    var inspectingBadge by remember { mutableStateOf<Pair<VerificationBadgeType, String>?>(null) }

    when (val state = reelsState) {
        is UiState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ZuppyCoral)
            }
        }

        is UiState.Error -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyStateCard(
                    icon = Icons.Rounded.PlayCircle,
                    title = "Erro ao carregar Reels",
                    subtitle = state.message
                )
            }
        }

        is UiState.Success -> {
            val reels = state.data
            if (reels.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 80.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyStateCard(
                        icon = Icons.Rounded.PlayCircle,
                        title = "Zuppy Vídeos",
                        subtitle = "Crie o primeiro vídeo curto vertical com música e acompanhe visualizações em tempo real."
                    ) {
                        Button(onClick = onOpenCreateReel, shape = RoundedCornerShape(16.dp)) {
                            Text("Publicar primeiro vídeo")
                        }
                    }
                }
            } else {
                val pagerState = rememberPagerState(pageCount = { reels.size })
                val discTransition = rememberInfiniteTransition(label = "disc")
                val discRotation by discTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(4200, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "rotation"
                )

                VerticalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                ) { page ->
                    val reel = reels[page]
                    val isLiked = reel.id in likedReelIds
                    val isFollowing = follows.any {
                        it.followerId == viewModel.currentUserId && it.targetId == reel.authorId
                    }
                    val targetProfile = users.firstOrNull { it.uid == reel.authorId }

                    LaunchedEffect(reel.id, pagerState.currentPage, monetizationConfig.minWatchSeconds) {
                        if (pagerState.currentPage == page) {
                            viewModel.markReelViewed(reel.id)
                            val watchSec = monetizationConfig.minWatchSeconds.coerceAtLeast(3)
                            kotlinx.coroutines.delay(watchSec * 1000L)
                            if (pagerState.currentPage == page) {
                                viewModel.recordZuppyVideoView(reel, watchSec)
                            }
                        }
                    }

                    val heartBursts = remember(reel.id) { mutableStateListOf<HeartBurstEvent>() }
                    var nextHeartId by remember(reel.id) { mutableLongStateOf(0L) }
                    val haptic = LocalHapticFeedback.current

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(reel.id, isLiked) {
                                detectTapGestures(
                                    onDoubleTap = { tapOffset ->
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        nextHeartId += 1L
                                        heartBursts.add(
                                            HeartBurstEvent(
                                                id = nextHeartId,
                                                origin = tapOffset
                                            )
                                        )
                                        if (!isLiked) viewModel.toggleLikeReel(reel)
                                    }
                                )
                            }
                    ) {
                        ZuppyMediaImage(
                            mediaKey = reel.mediaKey,
                            contentDescription = reel.caption,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Black.copy(alpha = 0.3f),
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.85f)
                                        )
                                    )
                                )
                        )

                        // Views indicator at top
                        Surface(
                            color = Color.Black.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 16.dp, end = 16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Visibility, null, tint = ZuppyMint, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "${reel.viewsCount} views",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        if (videoAd != null && page == 0) {
                            LaunchedEffect(videoAd.id) { viewModel.trackAdImpression(videoAd.id) }
                            Surface(
                                color = Color(0xCC131A3A),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(top = 16.dp, start = 16.dp)
                                    .clickable { viewModel.trackAdClick(videoAd.id) }
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text("Patrocinado · ${videoAd.advertiserName}", color = Color(0xFF00D4FF), style = MaterialTheme.typography.labelSmall)
                                    Text(videoAd.title, color = Color.White, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }

                        // Right action column
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 12.dp, bottom = 104.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                IconButton(
                                    onClick = { viewModel.toggleLikeReel(reel) },
                                    modifier = Modifier.testTag("like_reel_${reel.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = "Curtir Reel",
                                        tint = if (isLiked) ZuppyCoral else Color.White,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                Text("${reel.likesCount}", color = Color.White, style = MaterialTheme.typography.labelMedium)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                IconButton(onClick = { commentingReel = reel }) {
                                    Icon(
                                        imageVector = Icons.Outlined.ChatBubbleOutline,
                                        contentDescription = "Comentar Reel",
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Text("${reel.commentsCount}", color = Color.White, style = MaterialTheme.typography.labelMedium)
                            }
                            IconButton(onClick = { viewModel.sharePost(com.example.data.Post(id = reel.id)) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Share,
                                    contentDescription = "Compartilhar Reel",
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            if (aiConfig.videoCaptionsEnabled) {
                                IconButton(
                                    onClick = {
                                        captioningReel = reel
                                        generatedReelCaption = null
                                        captionError = null
                                        isGeneratingCaption = true
                                        viewModel.generateVideoCaptionsWithAi(
                                            contextText = reel.caption.ifBlank { "Zuppy Vídeo de @${reel.authorHandle}" },
                                            musicInfo = "${reel.musicTitle} - ${reel.musicArtist}",
                                            coverBitmap = null
                                        ) { res ->
                                            isGeneratingCaption = false
                                            res.onSuccess { generatedReelCaption = it.text }
                                                .onFailure { captionError = it.localizedMessage ?: "Erro ao gerar legenda." }
                                        }
                                    },
                                    modifier = Modifier.testTag("ai_caption_reel_${reel.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ClosedCaption,
                                        contentDescription = "Legenda automática IA",
                                        tint = Color(0xFF00D4FF),
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            if (paidConfig.giftsEnabled && reel.authorId != viewModel.currentUserId) {
                                IconButton(
                                    onClick = { giftingReel = reel },
                                    modifier = Modifier.testTag("gift_reel_${reel.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CardGiftcard,
                                        contentDescription = "Enviar presente",
                                        tint = Color(0xFFFF2E7E),
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            if (reel.authorId == viewModel.currentUserId) {
                                IconButton(
                                    onClick = { deletingReel = reel },
                                    modifier = Modifier.testTag("delete_reel_${reel.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Excluir meu Reel",
                                        tint = ZuppyCoral,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .rotate(discRotation)
                                    .clip(CircleShape)
                                    .background(ZuppyBrandBrush)
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Bottom creator & audio info
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth(0.78f)
                                .padding(start = 16.dp, bottom = 104.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ZuppyAvatar(
                                    avatarKey = reel.authorAvatarKey,
                                    displayName = reel.authorName,
                                    size = 40.dp,
                                    onClick = { onOpenProfile(reel.authorId) }
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.clickable { onOpenProfile(reel.authorId) }
                                ) {
                                    Text(
                                        text = "@${reel.authorHandle}",
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    val reelBadge = verifiedBadgeMap[reel.authorId]
                                    if (reelBadge != null) {
                                        VerifiedBadge(
                                            badgeType = reelBadge,
                                            size = 16.dp,
                                            onClick = { inspectingBadge = reelBadge to "@${reel.authorHandle}" }
                                        )
                                    }
                                }
                                if (reel.authorId != viewModel.currentUserId && targetProfile != null) {
                                    val followsMe = follows.any {
                                        it.followerId == reel.authorId && it.targetId == viewModel.currentUserId
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (isFollowing) Color.White.copy(alpha = 0.25f) else ZuppyCoral,
                                        modifier = Modifier.clickable {
                                            viewModel.toggleFollow(targetProfile, isFollowing)
                                        }
                                    ) {
                                        Text(
                                            text = when {
                                                isFollowing -> "Seguindo"
                                                followsMe -> "Seguir de volta"
                                                else -> "Seguir"
                                            },
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                            if (reel.caption.isNotBlank()) {
                                MentionableText(
                                    text = reel.caption,
                                    users = users,
                                    onOpenProfile = onOpenProfile,
                                    onOpenHashtag = onOpenHashtag,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    maxLines = 3
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.Black.copy(alpha = 0.55f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.MusicNote, null, tint = ZuppyMint, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "${reel.musicTitle} · ${reel.musicArtist}",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }

                        FloatingHeartOverlay(
                            events = heartBursts,
                            onEventFinished = { finishedId ->
                                heartBursts.removeAll { it.id == finishedId }
                            },
                            modifier = Modifier.testTag("reel_heart_overlay_${reel.id}")
                        )
                    }
                }
            }
        }
    }

    commentingReel?.let { reel ->
        CommentsSheet(
            title = "Comentários do Reel",
            commentsFlow = remember(reel.id) { viewModel.observeReelComments(reel.id) },
            currentUid = viewModel.currentUser.uid,
            verifiedBadgeMap = verifiedBadgeMap,
            allUsers = users,
            onOpenProfile = { targetId ->
                commentingReel = null
                onOpenProfile(targetId)
            },
            onOpenHashtag = { tag ->
                commentingReel = null
                onOpenHashtag?.invoke(tag)
            },
            onDismiss = { commentingReel = null },
            onSend = { viewModel.addReelComment(reel, it) },
            onReportComment = { comment, reason ->
                val snippet = comment.text.trim().take(80)
                val formatted = "[Comentário de @${comment.authorHandle}] $reason" +
                    if (snippet.isNotBlank()) " · \"$snippet\"" else ""
                viewModel.submitReport("COMMENT", comment.id, formatted.take(300))
            }
        )
    }

    inspectingBadge?.let { (badge, owner) ->
        BadgeMeaningDialog(
            badgeType = badge,
            ownerName = owner,
            onDismiss = { inspectingBadge = null }
        )
    }

    giftingReel?.let { reel ->
        SendGiftDialog(
            recipientName = reel.authorName.ifBlank { "Criador" },
            coinBalance = myWallet?.coinBalance ?: 0L,
            config = paidConfig,
            onDismiss = { giftingReel = null },
            onOpenStore = { giftingReel = null },
            onSend = { gift ->
                viewModel.sendVirtualGift(
                    recipientId = reel.authorId,
                    recipientName = reel.authorName.ifBlank { "Criador" },
                    targetType = "REEL",
                    targetId = reel.id,
                    gift = gift
                ) { ok -> if (ok) giftingReel = null }
            }
        )
    }

    captioningReel?.let { reel ->
        AlertDialog(
            onDismissRequest = { captioningReel = null },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Legenda automática (IA)")
                    AiGeneratedBadge("Sugestão baseada no contexto do vídeo")
                }
            },
            text = {
                when {
                    isGeneratingCaption -> Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp))
                        Text("A Zupi está preparando a legenda...")
                    }
                    captionError != null -> Text(captionError!!, color = ZuppyCoral)
                    else -> Text(generatedReelCaption.orEmpty().ifBlank { "Nenhuma legenda gerada." })
                }
            },
            confirmButton = {
                TextButton(onClick = { captioningReel = null }) { Text("Fechar") }
            }
        )
    }

    deletingReel?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingReel = null },
            title = { Text("Excluir Reel?") },
            text = { Text("Este Reel será removido permanentemente.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteReel(target)
                        deletingReel = null
                    },
                    modifier = Modifier.testTag("confirm_delete_reel_button")
                ) {
                    Text("Excluir", color = ZuppyCoral)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingReel = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
