package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.ZupiCreativeDraft
import com.example.ai.ZupiCreativeKind
import com.example.ui.screens.MzNavyCard
import com.example.ui.screens.MzNeonBlue
import com.example.ui.screens.MzPink
import com.example.ui.screens.MzViolet

@Composable
fun ZupiFoxAvatar(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    contentDescription: String = "Avatar da raposinha Zupi"
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_zuppy_mascot_1797739265829)
    } else {
        null
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(listOf(MzPink, MzViolet, MzNeonBlue))
            )
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = R.drawable.img_zuppy_mascot_1797739265829,
            contentDescription = contentDescription,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
        )
    }
}

@Composable
fun AiGeneratedBadge(
    label: String = "Sugerido por IA · Zupi",
    modifier: Modifier = Modifier,
    accent: Color = MzNeonBlue
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun AiTranslateActionChip(
    isLoading: Boolean,
    isShowingTranslation: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(enabled = !isLoading, onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = if (isShowingTranslation) MzViolet.copy(alpha = 0.18f) else Color.Transparent,
        border = BorderStroke(
            1.dp,
            if (isShowingTranslation) MzViolet.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(12.dp),
                    strokeWidth = 1.8.dp,
                    color = MzNeonBlue
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Translate,
                    contentDescription = null,
                    tint = if (isShowingTranslation) MzNeonBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = when {
                    isLoading -> "Traduzindo..."
                    isShowingTranslation -> "Ver original"
                    else -> "Traduzir com IA"
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (isShowingTranslation) MzNeonBlue else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ZupiQuickComposerDialog(
    initialKind: ZupiCreativeKind,
    isGenerating: Boolean,
    error: String?,
    draft: ZupiCreativeDraft?,
    onGenerate: (ZupiCreativeKind, String, String) -> Unit,
    onApply: (caption: String, pollQuestion: String, pollOptions: List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedKind by remember(initialKind) { mutableStateOf(initialKind) }
    var topic by remember { mutableStateOf("") }
    var tone by remember { mutableStateOf("Descontraído") }
    var editableCaption by remember(draft) {
        mutableStateOf(
            draft?.let { d ->
                buildString {
                    append(d.content.trim())
                    if (d.hashtags.isNotEmpty() && d.hashtags.none { d.content.contains(it, ignoreCase = true) }) {
                        append("\n\n")
                        append(d.hashtags.joinToString(" "))
                    }
                }
            }.orEmpty()
        )
    }
    var editablePollQuestion by remember(draft) { mutableStateOf(draft?.pollQuestion.orEmpty()) }
    var editablePollOptionsText by remember(draft) {
        mutableStateOf(draft?.pollOptions?.joinToString("\n").orEmpty())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MzNavyCard,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ZupiFoxAvatar(size = 38.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Criar com a Zupi IA",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Edite tudo antes de publicar",
                        color = MzNeonBlue,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ZupiCreativeKind.entries.forEach { k ->
                        FilterChip(
                            selected = selectedKind == k,
                            onClick = { selectedKind = k },
                            label = { Text(k.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Sobre o quê?") },
                    placeholder = { Text(selectedKind.hint) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("zupi_dialog_topic_input"),
                    maxLines = 2
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Descontraído", "Engraçado", "Inspirador", "Profissional").forEach { t ->
                        FilterChip(
                            selected = tone == t,
                            onClick = { tone = t },
                            label = { Text(t, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Button(
                    enabled = topic.isNotBlank() && !isGenerating,
                    onClick = { onGenerate(selectedKind, topic.trim(), tone) },
                    colors = ButtonDefaults.buttonColors(containerColor = MzPink),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("zupi_dialog_generate_button")
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Zupi pensando...")
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Gerar sugestão")
                    }
                }
                error?.let {
                    Text(it, color = Color(0xFFFF8AA6), style = MaterialTheme.typography.bodySmall)
                }
                if (draft != null || editableCaption.isNotBlank()) {
                    AiGeneratedBadge("Sugerido por IA · edite livremente")
                    OutlinedTextField(
                        value = editableCaption,
                        onValueChange = { editableCaption = it },
                        label = { Text("Texto editável") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("zupi_dialog_result_input")
                    )
                    if (selectedKind == ZupiCreativeKind.POLL || editablePollQuestion.isNotBlank()) {
                        OutlinedTextField(
                            value = editablePollQuestion,
                            onValueChange = { editablePollQuestion = it },
                            label = { Text("Pergunta da enquete") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editablePollOptionsText,
                            onValueChange = { editablePollOptionsText = it },
                            label = { Text("Opções (1 por linha)") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (editableCaption.isNotBlank() || editablePollQuestion.isNotBlank()) {
                Button(
                    onClick = {
                        val opts = editablePollOptionsText.lines().map { it.trim() }.filter { it.isNotBlank() }.take(4)
                        onApply(editableCaption.trim(), editablePollQuestion.trim(), opts)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MzViolet),
                    modifier = Modifier.testTag("zupi_dialog_apply_button")
                ) {
                    Text("Usar no rascunho")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Fechar", color = Color.White.copy(alpha = 0.8f))
            }
        }
    )
}
