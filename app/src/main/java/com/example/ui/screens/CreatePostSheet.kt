package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ZuppyMediaCatalog
import com.example.ui.ZuppyViewModel
import com.example.ui.components.ZuppyMediaImage
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyMint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateContentSheet(
    viewModel: ZuppyViewModel,
    initialMode: Int = 0, // 0 = Post/Carousel, 1 = Story, 2 = Reel
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var mode by remember { mutableIntStateOf(initialMode) }
    var caption by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var isVideoPost by remember { mutableStateOf(false) }
    var highlightTitle by remember { mutableStateOf("") }
    var saveAsHighlight by remember { mutableStateOf(false) }
    var musicTitle by remember { mutableStateOf("Aurora Neon") }
    var musicArtist by remember { mutableStateOf("Zuppy Beats") }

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
            Text(
                text = "Criar no Zuppy",
                style = MaterialTheme.typography.headlineMedium
            )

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
            Button(
                onClick = {
                    val mediaList = selectedMedia.toList().ifEmpty { listOf("rooftop") }
                    when (mode) {
                        0 -> viewModel.createPost(
                            caption = caption,
                            location = location,
                            mediaKeys = mediaList,
                            mediaType = if (isVideoPost) "VIDEO" else if (mediaList.size > 1) "CAROUSEL" else "PHOTO"
                        )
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
                        0 -> "Publicar no Feed"
                        1 -> "Publicar Story"
                        else -> "Publicar Reel"
                    }
                )
            }
        }
    }
}
