package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PostAdd
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.ZupiAiFeature
import com.example.ai.ZupiAiFormatting
import com.example.ai.ZupiCreativeDraft
import com.example.ai.ZupiCreativeKind
import com.example.ui.ZuppyViewModel
import com.example.ui.components.AiGeneratedBadge
import com.example.ui.components.ZupiFoxAvatar

private data class ZupiSupportMessage(
    val isUser: Boolean,
    val text: String,
    val needsHuman: Boolean = false
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ZupiAssistantScreen(
    viewModel: ZuppyViewModel,
    initialTab: Int = 0, // 0 = Criar, 1 = Suporte, 2 = Privacidade
    onBack: () -> Unit,
    onOpenCreateComposer: (mode: Int) -> Unit = {}
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val aiConfig by viewModel.aiConfigState.collectAsStateWithLifecycle()
    val aiPrivacy by viewModel.myAiPrivacyState.collectAsStateWithLifecycle()
    val aiTickets by viewModel.myAiSupportTicketsState.collectAsStateWithLifecycle()

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }

    // Creative tab state
    var creativeKind by remember { mutableStateOf(ZupiCreativeKind.CAPTION) }
    var topic by remember { mutableStateOf("") }
    var tone by remember { mutableStateOf("Descontraído") }
    var isGenerating by remember { mutableStateOf(false) }
    var creativeError by remember { mutableStateOf<String?>(null) }
    var currentDraft by remember { mutableStateOf<ZupiCreativeDraft?>(null) }
    var editableResult by remember { mutableStateOf("") }
    var copiedFeedback by remember { mutableStateOf<String?>(null) }

    // Support tab state
    val supportMessages = remember {
        mutableStateListOf(
            ZupiSupportMessage(
                isUser = false,
                text = "Oi! Eu sou a Zupi. Posso tirar dúvidas rápidas sobre conta, Premium, monetização, privacidade e segurança. Se preferir, você também pode encaminhar para a equipe humana a qualquer momento."
            )
        )
    }
    var supportInput by remember { mutableStateOf("") }
    var isAskingSupport by remember { mutableStateOf(false) }
    var supportError by remember { mutableStateOf<String?>(null) }
    var lastQuestionForEscalation by remember { mutableStateOf("") }
    var lastReplyForEscalation by remember { mutableStateOf("") }
    var escalatedNotice by remember { mutableStateOf<String?>(null) }

    val todayUsed = if (aiPrivacy.dailyUsageDate == ZupiAiFormatting.todayDateKey()) aiPrivacy.dailyUsageCount else 0L

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFF0B1026)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF141B3E), Color(0xFF2B1452), Color(0xFF0F2547))
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("zupi_screen_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Voltar",
                            tint = Color.White
                        )
                    }
                    ZupiFoxAvatar(size = 42.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Zupi IA",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Assistente criativa, suporte e privacidade",
                            style = MaterialTheme.typography.labelSmall,
                            color = MzNeonBlue
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MzPink.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, MzPink.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "$todayUsed/${aiConfig.dailyLimitPerUser} hoje",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color(0xFF101634),
                contentColor = MzNeonBlue
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Criar") },
                    modifier = Modifier.testTag("zupi_tab_create")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Suporte") },
                    modifier = Modifier.testTag("zupi_tab_support")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Privacidade") },
                    modifier = Modifier.testTag("zupi_tab_privacy")
                )
            }

            when (selectedTab) {
                0 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MzNavyCard,
                                border = BorderStroke(1.dp, MzViolet.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    ZupiFoxAvatar(size = 48.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Crie com ajuda da Zupi",
                                            color = Color.White,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            "Peça legendas, hashtags, ideias de posts, stories, enquetes ou roteiros de Zuppy Vídeos. Tudo é editável antes de publicar.",
                                            color = MzMuted,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }

                        if (!aiConfig.assistantEnabled) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MzPink.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, MzPink.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "O Assistente Zupi está temporariamente desativado pela equipe administrativa.",
                                        color = Color.White,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }

                        item {
                            Text(
                                "O que você quer criar?",
                                color = Color.White,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ZupiCreativeKind.entries.forEach { k ->
                                    FilterChip(
                                        selected = creativeKind == k,
                                        onClick = { creativeKind = k },
                                        label = { Text(k.label) },
                                        modifier = Modifier.testTag("zupi_kind_${k.key.lowercase()}")
                                    )
                                }
                            }
                        }

                        item {
                            OutlinedTextField(
                                value = topic,
                                onValueChange = { topic = it },
                                label = { Text("Descreva sua ideia") },
                                placeholder = { Text(creativeKind.hint) },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("zupi_topic_input")
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Descontraído", "Engraçado", "Inspirador", "Profissional").forEach { t ->
                                    FilterChip(
                                        selected = tone == t,
                                        onClick = { tone = t },
                                        label = { Text(t) }
                                    )
                                }
                            }
                        }

                        item {
                            Button(
                                enabled = aiConfig.assistantEnabled && topic.isNotBlank() && !isGenerating,
                                onClick = {
                                    creativeError = null
                                    copiedFeedback = null
                                    isGenerating = true
                                    viewModel.zupiGenerateCreative(
                                        kind = creativeKind,
                                        topic = topic.trim(),
                                        tone = tone
                                    ) { result ->
                                        isGenerating = false
                                        result.onSuccess { draft ->
                                            currentDraft = draft
                                            editableResult = buildString {
                                                append(draft.content.trim())
                                                if (draft.pollQuestion.isNotBlank()) {
                                                    append("\n\nEnquete: ").append(draft.pollQuestion)
                                                    draft.pollOptions.forEach { opt ->
                                                        append("\n• ").append(opt)
                                                    }
                                                }
                                                if (draft.hashtags.isNotEmpty() && draft.hashtags.none { draft.content.contains(it, ignoreCase = true) }) {
                                                    append("\n\n").append(draft.hashtags.joinToString(" "))
                                                }
                                            }
                                        }.onFailure { err ->
                                            creativeError = err.localizedMessage ?: "Não foi possível gerar agora."
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MzPink),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("zupi_generate_button")
                            ) {
                                if (isGenerating) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Zupi está criando...")
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Gerar com a Zupi")
                                }
                            }
                            creativeError?.let {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(it, color = Color(0xFFFF8AA6), style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        if (editableResult.isNotBlank() || currentDraft != null) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MzNavyCard,
                                    border = BorderStroke(1.dp, MzNeonBlue.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AiGeneratedBadge("Sugerido por IA · Zupi")
                                            currentDraft?.modelUsed?.takeIf { it.isNotBlank() }?.let { m ->
                                                Text(m, style = MaterialTheme.typography.labelSmall, color = MzMuted)
                                            }
                                        }
                                        OutlinedTextField(
                                            value = editableResult,
                                            onValueChange = { editableResult = it },
                                            label = { Text("Edite como quiser antes de publicar") },
                                            minLines = 4,
                                            maxLines = 10,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("zupi_editable_result")
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                    cm.setPrimaryClip(ClipData.newPlainText("Zupi IA", editableResult))
                                                    copiedFeedback = "Texto copiado!"
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("zupi_copy_button")
                                            ) {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Copiar")
                                            }
                                            Button(
                                                onClick = {
                                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                    cm.setPrimaryClip(ClipData.newPlainText("Zupi IA", editableResult))
                                                    val targetMode = when (creativeKind) {
                                                        ZupiCreativeKind.STORY -> 1
                                                        ZupiCreativeKind.VIDEO_SCRIPT -> 2
                                                        ZupiCreativeKind.POLL -> 3
                                                        else -> 0
                                                    }
                                                    onOpenCreateComposer(targetMode)
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = MzViolet),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("zupi_open_composer_button")
                                            ) {
                                                Icon(Icons.Rounded.PostAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Publicar")
                                            }
                                        }
                                        copiedFeedback?.let {
                                            Text(it, color = MzEmerald, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        "Como funciona a monetização?",
                                        "Como cancelar o Premium?",
                                        "Mensagens privadas treinam IA?",
                                        "Como denunciar um golpe?"
                                    ).forEach { q ->
                                        FilterChip(
                                            selected = false,
                                            onClick = { supportInput = q },
                                            label = { Text(q, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                            }

                            items(supportMessages) { msg ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (msg.isUser) MzViolet else MzNavyCard,
                                        border = if (msg.isUser) null else BorderStroke(1.dp, MzNeonBlue.copy(alpha = 0.3f)),
                                        modifier = Modifier.fillMaxWidth(0.86f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (!msg.isUser) {
                                                AiGeneratedBadge("Suporte Inteligente · Zupi", accent = MzNeonBlue)
                                            }
                                            Text(msg.text, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                                            if (msg.needsHuman) {
                                                OutlinedButton(
                                                    onClick = {
                                                        viewModel.escalateAiSupportToHuman(
                                                            question = lastQuestionForEscalation.ifBlank { msg.text },
                                                            aiDraftReply = msg.text,
                                                            reason = "Zupi recomendou atendimento humano"
                                                        ) { res ->
                                                            escalatedNotice = res.fold(
                                                                onSuccess = { "Chamado enviado para a equipe humana!" },
                                                                onFailure = { it.localizedMessage ?: "Erro ao abrir chamado." }
                                                            )
                                                        }
                                                    },
                                                    modifier = Modifier.height(48.dp)
                                                ) {
                                                    Icon(Icons.Rounded.SupportAgent, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Falar com humano")
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            escalatedNotice?.let {
                                item {
                                    Text(it, color = MzEmerald, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            supportError?.let {
                                item {
                                    Text(it, color = Color(0xFFFF8AA6), style = MaterialTheme.typography.bodySmall)
                                }
                            }

                            if (aiTickets.isNotEmpty()) {
                                item {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        "Seus chamados humanos",
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                items(aiTickets, key = { it.id }) { t ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MzNavyCard,
                                        border = BorderStroke(1.dp, MzViolet.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    ZupiAiFormatting.supportStatusLabel(t.status),
                                                    color = if (t.status == "RESOLVED") MzEmerald else MzNeonBlue,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    ZupiAiFormatting.formatDateTime(t.createdAt),
                                                    color = MzMuted,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                            Text(t.question, color = Color.White, style = MaterialTheme.typography.bodySmall)
                                            if (t.adminReply.isNotBlank()) {
                                                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                                                Text(
                                                    "Equipe (${t.handledByName.ifBlank { "Zuppy" }}): ${t.adminReply}",
                                                    color = MzEmerald,
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Input bar
                        Surface(color = Color(0xFF101634)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = supportInput,
                                        onValueChange = { supportInput = it },
                                        placeholder = { Text("Pergunte à Zupi...") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("zupi_support_input")
                                    )
                                    Button(
                                        enabled = aiConfig.supportEnabled && supportInput.isNotBlank() && !isAskingSupport,
                                        onClick = {
                                            val q = supportInput.trim()
                                            supportInput = ""
                                            supportError = null
                                            escalatedNotice = null
                                            lastQuestionForEscalation = q
                                            val history = supportMessages.map { (if (it.isUser) "user" else "model") to it.text }
                                            supportMessages.add(ZupiSupportMessage(isUser = true, text = q))
                                            isAskingSupport = true
                                            viewModel.askZupiSupport(q, history) { res ->
                                                isAskingSupport = false
                                                res.onSuccess { ans ->
                                                    lastReplyForEscalation = ans.reply
                                                    supportMessages.add(
                                                        ZupiSupportMessage(
                                                            isUser = false,
                                                            text = ans.reply,
                                                            needsHuman = ans.needsHuman
                                                        )
                                                    )
                                                }.onFailure { err ->
                                                    supportError = err.localizedMessage ?: "Erro no suporte inteligente."
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = MzPink),
                                        modifier = Modifier
                                            .height(52.dp)
                                            .testTag("zupi_support_send_button")
                                    ) {
                                        if (isAskingSupport) {
                                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                                        } else {
                                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Enviar")
                                        }
                                    }
                                }
                                OutlinedButton(
                                    enabled = lastQuestionForEscalation.isNotBlank() || supportInput.isNotBlank(),
                                    onClick = {
                                        val q = supportInput.trim().ifBlank { lastQuestionForEscalation }
                                        if (q.isBlank()) return@OutlinedButton
                                        viewModel.escalateAiSupportToHuman(
                                            question = q,
                                            aiDraftReply = lastReplyForEscalation,
                                            reason = "Encaminhado manualmente pelo usuário"
                                        ) { res ->
                                            escalatedNotice = res.fold(
                                                onSuccess = { "Chamado aberto para a equipe humana!" },
                                                onFailure = { it.localizedMessage ?: "Falha ao encaminhar." }
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("zupi_escalate_human_button")
                                ) {
                                    Icon(Icons.Rounded.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Encaminhar dúvida para equipe humana")
                                }
                            }
                        }
                    }
                }

                2 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MzNavyCard,
                                border = BorderStroke(1.dp, MzNeonBlue.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = MzNeonBlue)
                                        Text(
                                            "Privacidade das mensagens privadas",
                                            color = Color.White,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        "Por padrão, suas mensagens privadas NUNCA são usadas para treinar modelos de IA nem enviadas para análise sem seu consentimento explícito.",
                                        color = MzMuted,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "Permitir treino com minhas DMs",
                                            color = Color.White,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Switch(
                                            checked = aiPrivacy.allowPrivateMessagesTraining,
                                            onCheckedChange = { checked ->
                                                viewModel.saveAiPrivacy(
                                                    allowPrivateMessagesTraining = checked,
                                                    allowAiSuggestionsLabel = aiPrivacy.allowAiSuggestionsLabel,
                                                    preferredLanguage = aiPrivacy.preferredLanguage
                                                )
                                            },
                                            modifier = Modifier.testTag("zupi_dm_training_switch")
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MzNavyCard,
                                border = BorderStroke(1.dp, MzViolet.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        "Idioma padrão de tradução",
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf("Português", "Inglês", "Espanhol", "Francês").forEach { lang ->
                                            FilterChip(
                                                selected = aiPrivacy.preferredLanguage == lang,
                                                onClick = {
                                                    viewModel.saveAiPrivacy(
                                                        allowPrivateMessagesTraining = aiPrivacy.allowPrivateMessagesTraining,
                                                        allowAiSuggestionsLabel = aiPrivacy.allowAiSuggestionsLabel,
                                                        preferredLanguage = lang
                                                    )
                                                },
                                                label = { Text(lang) }
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "Sinalizar conteúdo criado com IA",
                                            color = Color.White,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Switch(
                                            checked = aiPrivacy.allowAiSuggestionsLabel,
                                            onCheckedChange = { checked ->
                                                viewModel.saveAiPrivacy(
                                                    allowPrivateMessagesTraining = aiPrivacy.allowPrivateMessagesTraining,
                                                    allowAiSuggestionsLabel = checked,
                                                    preferredLanguage = aiPrivacy.preferredLanguage
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MzNavyCard,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.Security, contentDescription = null, tint = MzPink)
                                        Text(
                                            "Uso diário e status dos recursos",
                                            color = Color.White,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    val progress = (todayUsed.toFloat() / aiConfig.dailyLimitPerUser.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        color = MzNeonBlue,
                                        trackColor = Color.White.copy(alpha = 0.12f),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        "$todayUsed de ${aiConfig.dailyLimitPerUser} chamadas utilizadas hoje",
                                        color = MzMuted,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                    ZupiAiFeature.entries.forEach { feat ->
                                        val enabled = aiConfig.isFeatureEnabled(feat)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(feat.label, color = Color.White, style = MaterialTheme.typography.bodySmall)
                                            Text(
                                                if (enabled) "Ativo" else "Desativado",
                                                color = if (enabled) MzEmerald else MzPink,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        aiConfig.noticeText,
                                        color = MzMuted,
                                        style = MaterialTheme.typography.labelSmall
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
