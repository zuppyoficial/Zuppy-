package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.AiDecisionLog
import com.example.ai.AiModerationFlag
import com.example.ai.AiPlatformConfig
import com.example.ai.AiSupportTicket
import com.example.ai.ZupiAiFormatting
import com.example.ui.components.ZupiFoxAvatar

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.adminAiTab(
    config: AiPlatformConfig,
    flags: List<AiModerationFlag>,
    tickets: List<AiSupportTicket>,
    logs: List<AiDecisionLog>,
    subTab: String,
    onSelectSubTab: (String) -> Unit,
    onSaveConfig: (AiPlatformConfig) -> Unit,
    onRunManualScan: (text: String, onDone: (String) -> Unit) -> Unit,
    onReviewFlag: (flagId: String, status: String, notes: String) -> Unit,
    onReplyTicket: (ticketId: String, reply: String, status: String) -> Unit
) {
    val pendingFlagsCount = flags.count { it.status == "PENDING_REVIEW" }
    val openTicketsCount = tickets.count { it.status != "RESOLVED" }
    val totalEstimatedMicroBrl = logs.sumOf { it.estimatedCostMicroBrl }

    item(key = "ai_admin_header") {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MzNavyCard,
            border = BorderStroke(1.dp, MzNeonBlue.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ZupiFoxAvatar(size = 42.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Central de IA & Zupi",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "Limites, custos, revisão humana, logs de decisão e ativação por recurso.",
                            color = MzMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "CONFIG" to "Recursos",
                        "FLAGS" to "Revisão ($pendingFlagsCount)",
                        "SUPPORT" to "Suporte ($openTicketsCount)",
                        "LOGS" to "Logs (${logs.size})"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = subTab == key,
                            onClick = { onSelectSubTab(key) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("admin_ai_subtab_${key.lowercase()}")
                        )
                    }
                }
            }
        }
    }

    when (subTab) {
        "CONFIG" -> {
            item(key = "ai_admin_config_card") {
                AdminAiConfigCard(config = config, onSaveConfig = onSaveConfig)
            }
        }

        "FLAGS" -> {
            item(key = "ai_admin_manual_scan") {
                AdminAiManualScanCard(onRunManualScan = onRunManualScan)
            }
            if (flags.isEmpty()) {
                item(key = "ai_admin_flags_empty") {
                    Text(
                        "Nenhum conteúdo sinalizado pela IA até o momento.",
                        color = MzMuted,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            } else {
                items(flags, key = { "flag_${it.id}" }) { flag ->
                    AdminAiFlagCard(flag = flag, onReview = onReviewFlag)
                }
            }
        }

        "SUPPORT" -> {
            if (tickets.isEmpty()) {
                item(key = "ai_admin_support_empty") {
                    Text(
                        "Nenhum chamado encaminhado para atendimento humano.",
                        color = MzMuted,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            } else {
                items(tickets, key = { "ai_ticket_${it.id}" }) { ticket ->
                    AdminAiSupportTicketCard(ticket = ticket, onReply = onReplyTicket)
                }
            }
        }

        "LOGS" -> {
            item(key = "ai_admin_logs_kpis") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MzNavyCard,
                    border = BorderStroke(1.dp, MzViolet.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "Resumo de uso e custo estimado",
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Chamadas registradas: ${logs.size} · Custo est.: ${ZupiAiFormatting.formatMicroBrl(totalEstimatedMicroBrl)} / orçamento ${ZupiAiFormatting.formatBrlCents(config.monthlyBudgetCents)}",
                            color = MzNeonBlue,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            "Os logs nunca armazenam o conteúdo de mensagens privadas.",
                            color = MzMuted,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
            items(logs.take(60), key = { "ai_log_${it.id}" }) { log ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MzNavyCard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "${ZupiAiFormatting.featureLabel(log.feature)} · @${log.userHandle.ifBlank { "usuario" }}",
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                ZupiAiFormatting.formatDateTime(log.createdAt),
                                color = MzMuted,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Text(log.decisionSummary, color = MzMuted, style = MaterialTheme.typography.bodySmall)
                        Text(
                            "Status: ${log.status} · Modelo: ${log.modelUsed.ifBlank { "—" }} · Custo est.: ${ZupiAiFormatting.formatMicroBrl(log.estimatedCostMicroBrl)}",
                            color = if (log.status == "SUCCESS") MzEmerald else MzPink,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminAiConfigCard(
    config: AiPlatformConfig,
    onSaveConfig: (AiPlatformConfig) -> Unit
) {
    var assistantEnabled by remember(config) { mutableStateOf(config.assistantEnabled) }
    var moderationEnabled by remember(config) { mutableStateOf(config.moderationEnabled) }
    var supportEnabled by remember(config) { mutableStateOf(config.supportEnabled) }
    var translationEnabled by remember(config) { mutableStateOf(config.translationEnabled) }
    var accessibilityEnabled by remember(config) { mutableStateOf(config.accessibilityEnabled) }
    var videoCaptionsEnabled by remember(config) { mutableStateOf(config.videoCaptionsEnabled) }
    var requireHumanReview by remember(config) { mutableStateOf(config.requireHumanReviewSeriousCases) }
    var dailyLimit by remember(config) { mutableStateOf(config.dailyLimitPerUser.toString()) }
    var monthlyBudget by remember(config) { mutableStateOf((config.monthlyBudgetCents / 100L).toString()) }
    var costPerCallMicro by remember(config) { mutableStateOf(config.estimatedCostPerCallMicroBrl.toString()) }
    var noticeText by remember(config) { mutableStateOf(config.noticeText) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MzNavyCard,
        border = BorderStroke(1.dp, MzViolet.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Ativação por recurso",
                color = Color.White,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            AiSwitchRow("Assistente Zupi (criação)", assistantEnabled) { assistantEnabled = it }
            AiSwitchRow("Moderação IA (revisão humana)", moderationEnabled) { moderationEnabled = it }
            AiSwitchRow("Suporte Inteligente", supportEnabled) { supportEnabled = it }
            AiSwitchRow("Tradução de posts e comentários", translationEnabled) { translationEnabled = it }
            AiSwitchRow("Descrição de fotos (acessibilidade)", accessibilityEnabled) { accessibilityEnabled = it }
            AiSwitchRow("Legenda automática em vídeos", videoCaptionsEnabled) { videoCaptionsEnabled = it }
            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
            AiSwitchRow("Exigir revisão humana em casos sérios", requireHumanReview) { requireHumanReview = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = dailyLimit,
                    onValueChange = { dailyLimit = it.filter(Char::isDigit) },
                    label = { Text("Limite/usuário/dia") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = monthlyBudget,
                    onValueChange = { monthlyBudget = it.filter(Char::isDigit) },
                    label = { Text("Orçamento R$/mês") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = costPerCallMicro,
                onValueChange = { costPerCallMicro = it.filter(Char::isDigit) },
                label = { Text("Custo estimado/chamada (micro R$)") },
                supportingText = { Text("Ex.: 5000 = R$ 0,005 por chamada") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = noticeText,
                onValueChange = { noticeText = it.take(320) },
                label = { Text("Aviso público de transparência") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    onSaveConfig(
                        config.copy(
                            assistantEnabled = assistantEnabled,
                            moderationEnabled = moderationEnabled,
                            supportEnabled = supportEnabled,
                            translationEnabled = translationEnabled,
                            accessibilityEnabled = accessibilityEnabled,
                            videoCaptionsEnabled = videoCaptionsEnabled,
                            requireHumanReviewSeriousCases = requireHumanReview,
                            dailyLimitPerUser = (dailyLimit.toLongOrNull() ?: 25L).coerceIn(1L, 500L),
                            monthlyBudgetCents = ((monthlyBudget.toLongOrNull() ?: 500L) * 100L).coerceAtLeast(0L),
                            estimatedCostPerCallMicroBrl = (costPerCallMicro.toLongOrNull() ?: 5000L).coerceIn(0L, 1_000_000L),
                            noticeText = noticeText.trim()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = MzPink),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_ai_save_config_button")
            ) {
                Text("Salvar configurações de IA")
            }
        }
    }
}

@Composable
private fun AiSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Color.White, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun AdminAiManualScanCard(
    onRunManualScan: (text: String, onDone: (String) -> Unit) -> Unit
) {
    var text by remember { mutableStateOf("") }
    var scanning by remember { mutableStateOf(false) }
    var resultText by remember { mutableStateOf<String?>(null) }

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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = MzNeonBlue, modifier = Modifier.size(18.dp))
                Text("Triagem de moderação IA", color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Text(
                "A IA sinaliza spam, golpes, assédio, contas falsas e conteúdo proibido para revisão humana. Nunca bane sozinha em casos sérios.",
                color = MzMuted,
                style = MaterialTheme.typography.labelSmall
            )
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Texto para analisar") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                enabled = text.isNotBlank() && !scanning,
                onClick = {
                    scanning = true
                    resultText = null
                    onRunManualScan(text.trim()) { msg ->
                        scanning = false
                        resultText = msg
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MzViolet),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                if (scanning) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Analisando...")
                } else {
                    Text("Analisar com IA")
                }
            }
            resultText?.let {
                Text(it, color = MzNeonBlue, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun AdminAiFlagCard(
    flag: AiModerationFlag,
    onReview: (flagId: String, status: String, notes: String) -> Unit
) {
    val accent = when (flag.severity) {
        "CRITICAL", "HIGH" -> MzPink
        "MEDIUM" -> Color(0xFFFFB547)
        else -> MzNeonBlue
    }
    var showReviewNotes by remember { mutableStateOf<String?>(null) }
    var notes by remember { mutableStateOf("") }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MzNavyCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "${ZupiAiFormatting.categoryLabel(flag.category)} · ${ZupiAiFormatting.severityLabel(flag.severity)} (${flag.confidencePercent}%)",
                    color = accent,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    ZupiAiFormatting.flagStatusLabel(flag.status),
                    color = Color.White.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.labelSmall
                )
            }
            Text(
                "Autor: @${flag.authorHandle.ifBlank { "desconhecido" }} · Tipo: ${flag.contentType}",
                color = MzMuted,
                style = MaterialTheme.typography.labelSmall
            )
            Text(flag.snippet, color = Color.White, style = MaterialTheme.typography.bodySmall)
            Text("IA: ${flag.explanation}", color = MzNeonBlue, style = MaterialTheme.typography.bodySmall)
            if (flag.status == "PENDING_REVIEW") {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { showReviewNotes = "DISMISSED" },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Dispensar", style = MaterialTheme.typography.labelSmall) }
                    OutlinedButton(
                        onClick = { showReviewNotes = "WARNED" },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Avisar", style = MaterialTheme.typography.labelSmall) }
                    Button(
                        onClick = { showReviewNotes = "ESCALATED_HUMAN" },
                        colors = ButtonDefaults.buttonColors(containerColor = MzPink),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Ação manual", style = MaterialTheme.typography.labelSmall) }
                }
            } else if (flag.reviewNotes.isNotBlank()) {
                Text(
                    "Revisado por ${flag.reviewerName.ifBlank { "Admin" }}: ${flag.reviewNotes}",
                    color = MzEmerald,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }

    showReviewNotes?.let { status ->
        AlertDialog(
            onDismissRequest = { showReviewNotes = null },
            containerColor = MzNavyCard,
            title = { Text("Registrar revisão humana", color = Color.White) },
            text = {
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observação do revisor") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReview(flag.id, status, notes.ifBlank { ZupiAiFormatting.flagStatusLabel(status) })
                        showReviewNotes = null
                        notes = ""
                    }
                ) { Text("Confirmar") }
            },
            dismissButton = {
                TextButton(onClick = { showReviewNotes = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun AdminAiSupportTicketCard(
    ticket: AiSupportTicket,
    onReply: (ticketId: String, reply: String, status: String) -> Unit
) {
    var replyText by remember { mutableStateOf(ticket.adminReply) }
    var expanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MzNavyCard,
        border = BorderStroke(1.dp, MzViolet.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "${ticket.userName.ifBlank { "Usuário" }} (@${ticket.userHandle})",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    ZupiAiFormatting.supportStatusLabel(ticket.status),
                    color = if (ticket.status == "RESOLVED") MzEmerald else MzNeonBlue,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            Text(ticket.question, color = Color.White, style = MaterialTheme.typography.bodySmall)
            if (ticket.aiDraftReply.isNotBlank()) {
                Text("Rascunho Zupi: ${ticket.aiDraftReply}", color = MzMuted, style = MaterialTheme.typography.labelSmall)
            }
            if (expanded) {
                OutlinedTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    label = { Text("Resposta humana") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            onReply(ticket.id, replyText, "IN_PROGRESS")
                            expanded = false
                        },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Em análise") }
                    Button(
                        onClick = {
                            onReply(ticket.id, replyText, "RESOLVED")
                            expanded = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MzPink),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Resolver") }
                }
            } else {
                OutlinedButton(
                    onClick = { expanded = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.SupportAgent, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (ticket.adminReply.isBlank()) "Responder chamado" else "Editar resposta")
                }
            }
        }
    }
}
