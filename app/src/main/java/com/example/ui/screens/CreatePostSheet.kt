package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PostDraft
import com.example.data.PostDraftsStore
import com.example.data.ZuppyMediaCatalog
import com.example.ui.ZuppyViewModel
import com.example.ui.components.ZuppyMediaImage
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyMint
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateContentSheet(
    viewModel: ZuppyViewModel,
    initialMode: Int = 0, // 0 = Post, 1 = Story, 2 = Reel, 3 = Enquete (Post+Poll), 4 = Rascunhos
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var mode by remember { mutableIntStateOf(if (initialMode in 0..2) initialMode else 0) }
    var caption by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var isVideoPost by remember { mutableStateOf(false) }
    var enablePoll by remember { mutableStateOf(initialMode == 3) }
    var pollQuestion by remember { mutableStateOf("") }
    val pollOptions = remember { mutableStateListOf("", "") }
    var highlightTitle by remember { mutableStateOf("") }
    var saveAsHighlight by remember { mutableStateOf(false) }
    var musicTitle by remember { mutableStateOf("Aurora Neon") }
    var musicArtist by remember { mutableStateOf("Zuppy Beats") }
    var activeDraftId by remember { mutableStateOf<String?>(null) }
    var showDrafts by remember { mutableStateOf(initialMode == 4) }
    var drafts by remember { mutableStateOf(PostDraftsStore.load(context, viewModel.currentUserId)) }
    var draftMessage by remember { mutableStateOf<String?>(null) }

    val selectedMedia = remember { mutableStateListOf("rooftop") }

    // Zero-permission Android Photo Picker
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val uriStr = uri.toString()
            if (mode == 0 && selectedMedia.size < 5) {
                selectedMedia.add(0, uriStr)
            } else {
                selectedMedia.clear()
                selectedMedia.add(uriStr)
            }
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
                                            isVideoPost = d.isVideo
                                            selectedMedia.clear()
                                            selectedMedia.addAll(d.mediaKeys.ifEmpty { listOf("rooftop") })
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
                                                    append("${d.mediaKeys.size} mídia(s)")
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

            // Pick from device gallery (zero permission Photo Picker)
            OutlinedButton(
                onClick = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = stringResource(R.string.cd_pick_media))
                Spacer(modifier = Modifier.size(8.dp))
                Text("Escolher foto da galeria")
            }

            // Preset studio media selector (supports multi-select carousel up to 5)
            Text(
                text = if (mode == 0) "Ou selecione até 5 mídias (Carrossel)" else "Escolha a mídia",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(ZuppyMediaCatalog.presetChoices, key = { it.first }) { (key, label) ->
                    val chosen = key in selectedMedia
                    Box(
                        modifier = Modifier
                            .size(width = 96.dp, height = 84.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                width = if (chosen) 2.5.dp else 1.dp,
                                color = if (chosen) ZuppyCoral else MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                if (mode == 0) {
                                    if (chosen && selectedMedia.size > 1) {
                                        selectedMedia.remove(key)
                                    } else if (!chosen && selectedMedia.size < 5) {
                                        selectedMedia.add(key)
                                    }
                                } else {
                                    selectedMedia.clear()
                                    selectedMedia.add(key)
                                }
                            }
                    ) {
                        ZuppyMediaImage(
                            mediaKey = key,
                            contentDescription = label,
                            modifier = Modifier.matchParentSize()
                        )
                        if (chosen) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = ZuppyMint,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(20.dp)
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it },
                label = { Text("Legenda, #hashtags e @marcações") },
                minLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_caption_input")
            )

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
                        Text("Marcar como vídeo", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = isVideoPost, onCheckedChange = { isVideoPost = it })
                    }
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
                            isVideo = isVideoPost,
                            mediaKeys = selectedMedia.toList().ifEmpty { listOf("rooftop") },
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

            Button(
                onClick = {
                    val mediaList = selectedMedia.toList().ifEmpty { listOf("rooftop") }
                    when (mode) {
                        0 -> {
                            val cleanOpts = if (enablePoll) pollOptions.map { it.trim() }.filter { it.isNotBlank() } else emptyList()
                            val q = if (enablePoll && cleanOpts.size >= 2) pollQuestion.trim() else ""
                            viewModel.createPost(
                                caption = caption,
                                location = location,
                                mediaKeys = mediaList,
                                mediaType = if (isVideoPost) "VIDEO" else if (mediaList.size > 1) "CAROUSEL" else "PHOTO",
                                pollQuestion = q,
                                pollOptions = if (q.isNotBlank()) cleanOpts else emptyList()
                            )
                            activeDraftId?.let { id ->
                                drafts = PostDraftsStore.delete(context, viewModel.currentUserId, id)
                            }
                        }
                        1 -> viewModel.createStory(
                            mediaKey = mediaList.first(),
                            caption = caption,
                            highlightTitle = highlightTitle,
                            permanent = saveAsHighlight
                        )
                        2 -> viewModel.createReel(
                            mediaKey = mediaList.first(),
                            caption = caption,
                            musicTitle = musicTitle,
                            musicArtist = musicArtist
                        )
                    }
                    onDismiss()
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("publish_content_button")
            ) {
                Text(
                    when (mode) {
                        0 -> if (enablePoll && pollQuestion.isNotBlank()) "Publicar com enquete" else "Publicar no Feed"
                        1 -> "Publicar Story"
                        else -> "Publicar Reel"
                    }
                )
            }
        }
    }
}
