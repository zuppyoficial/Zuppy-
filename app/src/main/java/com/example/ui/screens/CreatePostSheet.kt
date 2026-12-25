package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Drafts
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.PostDraft
import com.example.data.PostDraftsStore
import com.example.data.UiState
import com.example.ui.ZuppyViewModel
import com.example.ui.components.MentionSuggestionsRow
import com.example.ui.components.ZuppyMediaImage
import com.example.ui.components.applyMentionSuggestion
import androidx.compose.runtime.rememberCoroutineScope
import com.example.ui.components.extractActiveMentionQuery
import com.example.ui.theme.ZuppyMint
import com.example.util.MediaCompressor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateContentSheet(
    viewModel: ZuppyViewModel,
    initialMode: Int = 0, // 0 = Post, 1 = Story, 2 = Reel, 3 = Enquete (Post+Poll), 4 = Rascunhos
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val allUsers = (usersState as? UiState.Success)?.data.orEmpty()
    var mode by remember { mutableIntStateOf(if (initialMode in 0..2) initialMode else 0) }
    var isUploading by remember { mutableStateOf(false) }
    var uploadError by remember { mutableStateOf<String?>(null) }
    var caption by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var enablePoll by remember { mutableStateOf(initialMode == 3) }
    var pollQuestion by remember { mutableStateOf("") }
    val pollOptions = remember { mutableStateListOf("", "") }
    var highlightTitle by remember { mutableStateOf("") }
    var saveAsHighlight by remember { mutableStateOf(false) }
    var musicTitle by remember { mutableStateOf("Aurora Neon") }
    var musicArtist by remember { mutableStateOf("Zuppy Beats") }
    var activeDraftId by remember { mutableStateOf<String?>(null) }
    var showDrafts by remember { mutableStateOf(initialMode == 4) }
    var drafts by remember { mutableStateOf<List<PostDraft>>(emptyList()) }
    LaunchedEffect(context, viewModel.currentUserId) {
        drafts = withContext(Dispatchers.IO) {
            PostDraftsStore.load(context, viewModel.currentUserId)
        }
    }
    var draftMessage by remember { mutableStateOf<String?>(null) }

    val selectedMedia = remember { mutableStateListOf<String>() }

    // Zero-permission Android Photo Picker (photos only from device gallery)
    val singlePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedMedia.clear()
            selectedMedia.add(uri.toString())
        }
    }
    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(5)
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            val remaining = (5 - selectedMedia.size).coerceAtLeast(0)
            uris.map { it.toString() }
                .filter { it !in selectedMedia }
                .take(remaining)
                .forEach { selectedMedia.add(it) }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Criar no Zuppy",
                    style = MaterialTheme.typography.headlineMedium
                )
                if (drafts.isNotEmpty() || mode == 0) {
                    TextButton(
                        onClick = { showDrafts = !showDrafts },
                        modifier = Modifier.testTag("toggle_drafts_button")
                    ) {
                        Icon(Icons.Rounded.Drafts, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Rascunhos (${drafts.size})")
                    }
                }
            }

            // Saved drafts drawer
            AnimatedVisibility(visible = showDrafts) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Seus rascunhos salvos",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (drafts.isEmpty()) {
                            Text(
                                text = "Nenhum rascunho salvo ainda.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            drafts.forEach { d ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            mode = 0
                                            activeDraftId = d.id
                                            caption = d.caption
                                            location = d.location
                                            selectedMedia.clear()
                                            selectedMedia.addAll(
                                                d.mediaKeys.filter { it.startsWith("content://") || it.startsWith("http") || it.startsWith("file://") }
                                            )
                                            enablePoll = d.pollQuestion.isNotBlank()
                                            pollQuestion = d.pollQuestion
                                            pollOptions.clear()
                                            pollOptions.addAll(d.pollOptions.ifEmpty { listOf("", "") })
                                            while (pollOptions.size < 2) pollOptions.add("")
                                            showDrafts = false
                                            draftMessage = "Rascunho carregado!"
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = d.caption.ifBlank { d.pollQuestion.ifBlank { "Rascunho sem legenda" } },
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = buildString {
                                                    append("${d.mediaKeys.size} foto(s)")
                                                    if (d.pollQuestion.isNotBlank()) append(" · com enquete")
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                drafts = PostDraftsStore.delete(context, viewModel.currentUserId, d.id)
                                                if (activeDraftId == d.id) activeDraftId = null
                                            }
                                        ) {
                                            Icon(
                                                Icons.Rounded.Delete,
                                                contentDescription = "Excluir rascunho",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            draftMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelMedium,
                    color = ZuppyMint
                )
            }

            // Mode Tabs
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Publicação", "Story", "Reel").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = mode == idx,
                        onClick = { mode = idx },
                        label = { Text(label) }
                    )
                }
            }

            // Pick strictly photos from device gallery (zero permission Photo Picker)
            OutlinedButton(
                onClick = {
                    val req = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    if (mode == 0) {
                        if (selectedMedia.size < 5) multiPhotoPicker.launch(req)
                    } else {
                        singlePhotoPicker.launch(req)
                    }
                },
                enabled = mode != 0 || selectedMedia.size < 5,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pick_gallery_media_button")
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = stringResource(R.string.cd_pick_media))
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    if (mode == 0) "Escolher fotos da galeria (${selectedMedia.size}/5)"
                    else "Escolher foto da galeria"
                )
            }

            if (selectedMedia.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Nenhuma foto selecionada. Escolha imagens da sua galeria para publicar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(selectedMedia.toList(), key = { it }) { uriStr ->
                        Box(
                            modifier = Modifier
                                .size(width = 104.dp, height = 96.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(14.dp)
                                )
                        ) {
                            ZuppyMediaImage(
                                mediaKey = uriStr,
                                contentDescription = "Foto selecionada da galeria",
                                modifier = Modifier.matchParentSize()
                            )
                            IconButton(
                                onClick = { selectedMedia.remove(uriStr) },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(2.dp)
                                    .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remover foto selecionada",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it },
                label = { Text("Legenda, #hashtags e @menções") },
                supportingText = { Text("Digite @usuario para mencionar alguém na publicação") },
                minLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_caption_input")
            )
            val activeMentionQuery = remember(caption) { extractActiveMentionQuery(caption) }
            if (activeMentionQuery != null) {
                MentionSuggestionsRow(
                    query = activeMentionQuery,
                    users = allUsers,
                    currentUserId = viewModel.currentUserId,
                    onSelect = { user ->
                        caption = applyMentionSuggestion(caption, user.handle)
                    }
                )
            }

            when (mode) {
                0 -> {
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text("Localização (opcional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Poll, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Adicionar enquete interativa", style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(
                            checked = enablePoll,
                            onCheckedChange = { enablePoll = it },
                            modifier = Modifier.testTag("toggle_poll_switch")
                        )
                    }
                    AnimatedVisibility(visible = enablePoll) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = pollQuestion,
                                onValueChange = { pollQuestion = it.take(160) },
                                label = { Text("Pergunta da enquete") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("poll_question_input")
                            )
                            pollOptions.forEachIndexed { index, value ->
                                OutlinedTextField(
                                    value = value,
                                    onValueChange = { pollOptions[index] = it.take(60) },
                                    label = { Text("Opção ${index + 1}") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("poll_option_input_$index")
                                )
                            }
                            if (pollOptions.size < 4) {
                                TextButton(onClick = { pollOptions.add("") }) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Adicionar opção (máx. 4)")
                                }
                            }
                        }
                    }
                }

                1 -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Salvar como Destaque permanente", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = saveAsHighlight, onCheckedChange = { saveAsHighlight = it })
                    }
                    if (saveAsHighlight) {
                        OutlinedTextField(
                            value = highlightTitle,
                            onValueChange = { highlightTitle = it },
                            label = { Text("Título do destaque") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                2 -> {
                    OutlinedTextField(
                        value = musicTitle,
                        onValueChange = { musicTitle = it },
                        label = { Text("Música / Áudio") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = musicArtist,
                        onValueChange = { musicArtist = it },
                        label = { Text("Artista / Criador do áudio") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            if (mode == 0) {
                OutlinedButton(
                    onClick = {
                        val draft = PostDraft(
                            id = activeDraftId ?: UUID.randomUUID().toString(),
                            caption = caption,
                            location = location,
                            isVideo = false,
                            mediaKeys = selectedMedia.toList(),
                            pollQuestion = if (enablePoll) pollQuestion.trim() else "",
                            pollOptions = if (enablePoll) pollOptions.toList() else emptyList()
                        )
                        drafts = PostDraftsStore.save(context, viewModel.currentUserId, draft)
                        activeDraftId = draft.id
                        draftMessage = "Rascunho salvo neste dispositivo!"
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_draft_button")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Salvar rascunho")
                }
            }

            uploadError?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                enabled = selectedMedia.isNotEmpty() && !isUploading,
                onClick = {
                    val mediaList = selectedMedia.toList()
                    if (mediaList.isEmpty() || isUploading) return@Button
                    uploadError = null
                    isUploading = true
                    scope.launch {
                        when (mode) {
                            0 -> {
                                val uploaded = mediaList.mapNotNull { key ->
                                    MediaCompressor.ensureCloudMediaKey(
                                        context = context,
                                        rawKey = key,
                                        maxDim = MediaCompressor.MAX_POST_PHOTO_DIM,
                                        maxChars = MediaCompressor.MAX_POST_PHOTO_CHARS
                                    )
                                }
                                if (uploaded.isEmpty()) {
                                    isUploading = false
                                    uploadError = "Não foi possível preparar a imagem. Tente escolher outra foto."
                                    return@launch
                                }
                                val cleanOpts = if (enablePoll) pollOptions.map { it.trim() }.filter { it.isNotBlank() } else emptyList()
                                val q = if (enablePoll && cleanOpts.size >= 2) pollQuestion.trim() else ""
                                viewModel.createPost(
                                    caption = caption,
                                    location = location,
                                    mediaKeys = uploaded,
                                    mediaType = if (uploaded.size > 1) "CAROUSEL" else "PHOTO",
                                    pollQuestion = q,
                                    pollOptions = if (q.isNotBlank()) cleanOpts else emptyList()
                                )
                                activeDraftId?.let { id ->
                                    drafts = PostDraftsStore.delete(context, viewModel.currentUserId, id)
                                }
                            }
                            1 -> {
                                val uploaded = MediaCompressor.ensureCloudMediaKey(
                                    context = context,
                                    rawKey = mediaList.first(),
                                    maxDim = MediaCompressor.MAX_STORY_REEL_DIM,
                                    maxChars = MediaCompressor.MAX_STORY_REEL_CHARS
                                )
                                if (uploaded == null) {
                                    isUploading = false
                                    uploadError = "Não foi possível preparar a foto do story."
                                    return@launch
                                }
                                viewModel.createStory(
                                    mediaKey = uploaded,
                                    caption = caption,
                                    highlightTitle = highlightTitle,
                                    permanent = saveAsHighlight
                                )
                            }
                            2 -> {
                                val uploaded = MediaCompressor.ensureCloudMediaKey(
                                    context = context,
                                    rawKey = mediaList.first(),
                                    maxDim = MediaCompressor.MAX_STORY_REEL_DIM,
                                    maxChars = MediaCompressor.MAX_STORY_REEL_CHARS
                                )
                                if (uploaded == null) {
                                    isUploading = false
                                    uploadError = "Não foi possível preparar a capa do Reel."
                                    return@launch
                                }
                                viewModel.createReel(
                                    mediaKey = uploaded,
                                    caption = caption,
                                    musicTitle = musicTitle,
                                    musicArtist = musicArtist
                                )
                            }
                        }
                        isUploading = false
                        onDismiss()
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("publish_content_button")
            ) {
                Text(
                    when {
                        isUploading -> "Enviando imagem..."
                        mode == 0 -> if (enablePoll && pollQuestion.isNotBlank()) "Publicar com enquete" else "Publicar no Feed"
                        mode == 1 -> "Publicar Story"
                        else -> "Publicar Reel"
                    }
                )
            }
        }
    }
}
