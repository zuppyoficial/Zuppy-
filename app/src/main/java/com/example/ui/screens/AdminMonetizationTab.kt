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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CreatorMonetizationAccount
import com.example.data.EngagementRewardEvent
import com.example.data.MonetizationAppeal
import com.example.data.MonetizationConfig
import com.example.data.MonetizationFormatting
import com.example.data.MonetizationViewEvent
import com.example.data.PayoutRequest

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.adminMonetizationTab(
    isPrincipal: Boolean,
    config: MonetizationConfig,
    accounts: List<CreatorMonetizationAccount>,
    payoutRequests: List<PayoutRequest>,
    appeals: List<MonetizationAppeal>,
    viewEvents: List<MonetizationViewEvent>,
    engagementRewards: List<EngagementRewardEvent> = emptyList(),
    subTab: String,
    onSelectSubTab: (String) -> Unit,
    onSaveConfig: (MonetizationConfig) -> Unit,
    onUpdateCreatorStatus: (CreatorMonetizationAccount, String, String) -> Unit,
    onSyncCreatorMetrics: (CreatorMonetizationAccount) -> Unit,
    onOpenPayoutAction: (PayoutRequest, String) -> Unit,
    onOpenAppealReview: (MonetizationAppeal, Boolean) -> Unit,
    onOpenStatusReasonDialog: (CreatorMonetizationAccount, String) -> Unit
) {
    val pendingAccounts = accounts.count { it.status == "PENDING" }
    val pendingPayouts = payoutRequests.count { it.status == "PENDING" || it.status == "APPROVED" }
    val pendingAppeals = appeals.count { it.status == "PENDING" }

    item {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MzNavyCard,
            border = BorderStroke(1.dp, MzViolet.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.MonetizationOn, null, tint = MzNeonBlue)
                    Text(
                        "Gestão de Monetização",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White
                    )
                }
                Text(
                    "Aprove criadores, suspenda ou desmonetize contas, audite visualizações antifraude, processe saques Pix e configure limites.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MzMuted
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val tabs = listOf(
                        "REPORTS" to "Relatórios",
                        "CREATORS" to "Criadores ($pendingAccounts)",
                        "PAYOUTS" to "Saques ($pendingPayouts)",
                        "APPEALS" to "Recursos ($pendingAppeals)",
                        "RULES" to "Antifraude & Regras"
                    )
                    tabs.forEach { (key, label) ->
                        FilterChip(
                            selected = subTab == key,
                            onClick = { onSelectSubTab(key) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MzPink,
                                selectedLabelColor = Color.White,
                                containerColor = MzNavyElevated,
                                labelColor = MzMuted
                            ),
                            modifier = Modifier.testTag("admin_mz_tab_$key")
                        )
                    }
                }
            }
        }
    }

    when (subTab) {
        "REPORTS" -> {
            val approvedCount = accounts.count { it.status == "APPROVED" }
            val restrictedCount = accounts.count { it.isRestricted }
            val totalValidViews = viewEvents.count { it.status == "VALID" }.toLong()
            val totalBlockedViews = viewEvents.count { it.status != "VALID" }.toLong()
            val botAlerts = viewEvents.count { it.invalidReason == "BOT_PATTERN" || it.status == "FLAGGED" }
            val selfDupAlerts = viewEvents.count { it.invalidReason in setOf("SELF_VIEW", "DUPLICATE_DAY") }
            val totalEarnedCents = accounts.sumOf { it.totalEarnedCents }
            val totalPaidCents = payoutRequests.filter { it.status == "PAID" }.sumOf { it.amountCents }
            val totalPendingCents = payoutRequests.filter { it.status in setOf("PENDING", "APPROVED") }.sumOf { it.amountCents }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        AdminMzStatCard("Aprovados", "$approvedCount / ${accounts.size}", MzEmerald, Modifier.weight(1f))
                        AdminMzStatCard("Restritos", "$restrictedCount", MzPink, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        AdminMzStatCard("Views válidas", "$totalValidViews", MzNeonBlue, Modifier.weight(1f))
                        AdminMzStatCard("Views bloqueadas", "$totalBlockedViews", MzAmber, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        AdminMzStatCard("Total gerado", MonetizationFormatting.formatCentsBrl(totalEarnedCents), MzViolet, Modifier.weight(1f))
                        AdminMzStatCard("Total pago", MonetizationFormatting.formatCentsBrl(totalPaidCents), MzEmerald, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        AdminMzStatCard("Saques pendentes", MonetizationFormatting.formatCentsBrl(totalPendingCents), MzAmber, Modifier.weight(1f))
                        AdminMzStatCard("Alertas bot/auto", "${botAlerts + selfDupAlerts}", MzPink, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        AdminMzStatCard(
                            "Engaj. pago",
                            MonetizationFormatting.formatCentsBrl(engagementRewards.filter { it.status == "CREDITED" }.sumOf { it.amountCents }),
                            MzNeonBlue,
                            Modifier.weight(1f)
                        )
                        AdminMzStatCard(
                            "Engaj. bloqueado",
                            "${engagementRewards.count { it.status != "CREDITED" }}",
                            MzAmber,
                            Modifier.weight(1f)
                        )
                    }
                }
            }
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MzNavyCard,
                    border = BorderStroke(1.dp, MzNeonBlue.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Analytics, null, tint = MzNeonBlue)
                        Text(
                            "Modelo atual: Fundo mensal alimentado por parte da receita (sem R$ 0,05 fixo por visualização) · Saque mínimo: ${MonetizationFormatting.formatCentsBrl(config.minWithdrawalCents)} · Mínimo de seguidores: ${config.minFollowers}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White
                        )
                    }
                }
            }
        }

        "CREATORS" -> {
            if (accounts.isEmpty()) {
                item {
                    EmptyAdminMzCard("Nenhum criador solicitou monetização ainda.")
                }
            } else {
                items(accounts, key = { it.userId.ifBlank { it.id } }) { acc ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MzNavyCard,
                        border = BorderStroke(
                            1.dp,
                            if (acc.riskScore >= config.maxRiskScoreBeforeReview) MzPink.copy(alpha = 0.6f)
                            else Color.White.copy(alpha = 0.1f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${acc.displayName} (@${acc.handle})",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "Seguidores: ${acc.followersSnapshot} · Idade: ${acc.declaredAge} · Risco: ${acc.riskScore}/100",
                                        color = if (acc.riskScore >= config.maxRiskScoreBeforeReview) MzAmber else MzMuted,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                StatusPill(acc.status)
                            }
                            Text(
                                "Válidas: ${acc.validViewsTotal} · Bloqueadas: ${acc.invalidViewsBlocked} · Disponível: ${MonetizationFormatting.formatCentsBrl(acc.availableBalanceCents)} · Pago: ${MonetizationFormatting.formatCentsBrl(acc.totalPaidCents)}",
                                color = MzNeonBlue,
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (acc.maskedPayoutHint.isNotBlank()) {
                                Text("Pix/Conta: ${acc.maskedPayoutHint}", color = MzMuted, style = MaterialTheme.typography.labelSmall)
                            }
                            if (acc.statusReason.isNotBlank()) {
                                Text("Obs.: ${acc.statusReason}", color = MzPink, style = MaterialTheme.typography.labelSmall)
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (acc.status != "APPROVED") {
                                    Button(
                                        onClick = { onUpdateCreatorStatus(acc, "APPROVED", "Conta aprovada pela moderação Zuppy.") },
                                        colors = ButtonDefaults.buttonColors(containerColor = MzEmerald, contentColor = Color.Black),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Aprovar")
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onSyncCreatorMetrics(acc) },
                                    border = BorderStroke(1.dp, MzNeonBlue),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MzNeonBlue),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Auditar")
                                }
                                OutlinedButton(
                                    onClick = { onOpenStatusReasonDialog(acc, "SUSPENDED") },
                                    border = BorderStroke(1.dp, MzAmber),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MzAmber),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Suspender")
                                }
                                OutlinedButton(
                                    onClick = { onOpenStatusReasonDialog(acc, "DEMONETIZED") },
                                    border = BorderStroke(1.dp, MzPink),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MzPink),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Desmonetizar")
                                }
                            }
                        }
                    }
                }
            }
        }

        "PAYOUTS" -> {
            if (payoutRequests.isEmpty()) {
                item { EmptyAdminMzCard("Nenhuma solicitação de saque registrada.") }
            } else {
                items(payoutRequests, key = { it.id }) { req ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MzNavyCard,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        "${req.creatorName} (@${req.creatorHandle})",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        MonetizationFormatting.formatCentsBrl(req.amountCents),
                                        color = MzEmerald,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                                    )
                                }
                                StatusPill(req.status)
                            }
                            Text(
                                "Titular: ${req.accountHolderName} · ${req.pixKeyType}: ${req.pixKeyMasked}",
                                color = MzMuted,
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (req.receiptRef.isNotBlank()) {
                                Text("Comprovante: ${req.receiptRef}", color = MzNeonBlue, style = MaterialTheme.typography.labelSmall)
                            }
                            if (req.status == "PENDING" || req.status == "APPROVED") {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (req.status == "PENDING") {
                                        OutlinedButton(
                                            onClick = { onOpenPayoutAction(req, "APPROVED") },
                                            border = BorderStroke(1.dp, MzNeonBlue),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MzNeonBlue),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("Aprovar") }
                                    }
                                    Button(
                                        onClick = { onOpenPayoutAction(req, "PAID") },
                                        colors = ButtonDefaults.buttonColors(containerColor = MzEmerald, contentColor = Color.Black),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Payments, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Marcar pago")
                                    }
                                    OutlinedButton(
                                        onClick = { onOpenPayoutAction(req, "REJECTED") },
                                        border = BorderStroke(1.dp, MzPink),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MzPink),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) { Text("Recusar") }
                                }
                            }
                        }
                    }
                }
            }
        }

        "APPEALS" -> {
            if (appeals.isEmpty()) {
                item { EmptyAdminMzCard("Nenhum recurso de monetização aberto.") }
            } else {
                items(appeals, key = { it.id }) { ap ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MzNavyCard,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Gavel, null, tint = MzNeonBlue, modifier = Modifier.size(18.dp))
                                    Text("${ap.creatorName} (@${ap.creatorHandle})", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                                StatusPill(ap.status)
                            }
                            Text("Motivo anterior: ${ap.originalReason.ifBlank { ap.previousStatus }}", color = MzPink, style = MaterialTheme.typography.labelSmall)
                            Text(ap.appealMessage, color = Color.White, style = MaterialTheme.typography.bodySmall)
                            if (ap.adminResponse.isNotBlank()) {
                                Text("Resposta: ${ap.adminResponse}", color = MzNeonBlue, style = MaterialTheme.typography.labelSmall)
                            }
                            if (ap.status == "PENDING") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onOpenAppealReview(ap, true) },
                                        colors = ButtonDefaults.buttonColors(containerColor = MzEmerald, contentColor = Color.Black),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) { Text("Aprovar") }
                                    OutlinedButton(
                                        onClick = { onOpenAppealReview(ap, false) },
                                        border = BorderStroke(1.dp, MzPink),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MzPink),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) { Text("Recusar") }
                                }
                            }
                        }
                    }
                }
            }
        }

        "RULES" -> {
            item {
                AdminMonetizationConfigEditor(
                    isPrincipal = isPrincipal,
                    config = config,
                    onSave = onSaveConfig
                )
            }
        }
    }
}

@Composable
private fun AdminMzStatCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MzNavyCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MzMuted)
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = accent)
        }
    }
}

@Composable
private fun EmptyAdminMzCard(text: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MzNavyCard,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            color = MzMuted,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(18.dp)
        )
    }
}

@Composable
private fun AdminMonetizationConfigEditor(
    isPrincipal: Boolean,
    config: MonetizationConfig,
    onSave: (MonetizationConfig) -> Unit
) {
    var enabled by remember(config) { mutableStateOf(config.programEnabled) }
    var rateCents by remember(config) { mutableStateOf(config.ratePerViewCents.toString()) }
    var minFollowers by remember(config) { mutableStateOf(config.minFollowers.toString()) }
    var minAge by remember(config) { mutableStateOf(config.minAgeYears.toString()) }
    var minWithdrawCents by remember(config) { mutableStateOf(config.minWithdrawalCents.toString()) }
    var minWatchSec by remember(config) { mutableStateOf(config.minWatchSeconds.toString()) }
    var maxDailyPerCreator by remember(config) { mutableStateOf(config.maxValidViewsPerCreatorPerDay.toString()) }
    var maxRisk by remember(config) { mutableStateOf(config.maxRiskScoreBeforeReview.toString()) }
    var engagementEnabled by remember(config) { mutableStateOf(config.engagementRewardsEnabled) }
    var watchRewardCents by remember(config) { mutableStateOf(config.watchRewardCents.toString()) }
    var commentRewardCents by remember(config) { mutableStateOf(config.commentRewardCents.toString()) }
    var likeRewardCents by remember(config) { mutableStateOf(config.likeRewardCents.toString()) }
    var dailyEngagementCapCents by remember(config) { mutableStateOf(config.dailyEngagementCapCents.toString()) }
    var requireAge18 by remember(config) { mutableStateOf(config.requireAge18ForRewards) }
    var engagedWindowDays by remember(config) { mutableStateOf(config.minEngagedDaysWindow.toString()) }
    var engagedMinActions by remember(config) { mutableStateOf(config.minEngagedActionsLast30Days.toString()) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MzNavyCard,
        border = BorderStroke(1.dp, MzViolet.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Shield, null, tint = MzNeonBlue)
                Text("Limites e Antifraude", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            }
            if (!isPrincipal) {
                Surface(shape = RoundedCornerShape(12.dp), color = MzAmber.copy(alpha = 0.14f), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Warning, null, tint = MzAmber, modifier = Modifier.size(18.dp))
                        Text("Apenas o Admin Principal pode alterar regras financeiras globais.", color = Color.White, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Programa ativo", color = Color.White, fontWeight = FontWeight.SemiBold)
                Switch(
                    checked = enabled,
                    onCheckedChange = { enabled = it },
                    enabled = isPrincipal,
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = MzEmerald)
                )
            }
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = rateCents,
                    onValueChange = { rateCents = it.filter(Char::isDigit) },
                    label = { Text("Ref. estimada (centavos, não fixo)") },
                    enabled = isPrincipal,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = mzFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = minFollowers,
                    onValueChange = { minFollowers = it.filter(Char::isDigit) },
                    label = { Text("Seguidores mín.") },
                    enabled = isPrincipal,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = mzFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = minAge,
                    onValueChange = { minAge = it.filter(Char::isDigit) },
                    label = { Text("Idade mínima") },
                    enabled = isPrincipal,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = mzFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = minWithdrawCents,
                    onValueChange = { minWithdrawCents = it.filter(Char::isDigit) },
                    label = { Text("Saque mín. (centavos)") },
                    enabled = isPrincipal,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = mzFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = minWatchSec,
                    onValueChange = { minWatchSec = it.filter(Char::isDigit) },
                    label = { Text("Tempo mín. view (s)") },
                    enabled = isPrincipal,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = mzFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = maxDailyPerCreator,
                    onValueChange = { maxDailyPerCreator = it.filter(Char::isDigit) },
                    label = { Text("Limite views/dia criador") },
                    enabled = isPrincipal,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = mzFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = maxRisk,
                onValueChange = { maxRisk = it.filter(Char::isDigit) },
                label = { Text("Limite de risco antifraude (10–100)") },
                enabled = isPrincipal,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = mzFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Recompensas de engajamento", color = Color.White, fontWeight = FontWeight.SemiBold)
                Switch(
                    checked = engagementEnabled,
                    onCheckedChange = { engagementEnabled = it },
                    enabled = isPrincipal,
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = MzEmerald)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = watchRewardCents,
                    onValueChange = { watchRewardCents = it.filter(Char::isDigit) },
                    label = { Text("Assistir (cent.)") },
                    enabled = isPrincipal,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = mzFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = commentRewardCents,
                    onValueChange = { commentRewardCents = it.filter(Char::isDigit) },
                    label = { Text("Comentar (cent.)") },
                    enabled = isPrincipal,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = mzFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = likeRewardCents,
                    onValueChange = { likeRewardCents = it.filter(Char::isDigit) },
                    label = { Text("Curtir (cent.)") },
                    enabled = isPrincipal,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = mzFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = dailyEngagementCapCents,
                onValueChange = { dailyEngagementCapCents = it.filter(Char::isDigit) },
                label = { Text("Teto diário de engajamento (centavos)") },
                enabled = isPrincipal,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = mzFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Exigir 18+ para ganhar em reais", color = Color.White, fontWeight = FontWeight.SemiBold)
                Switch(
                    checked = requireAge18,
                    onCheckedChange = { requireAge18 = it },
                    enabled = isPrincipal,
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = MzEmerald)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = engagedWindowDays,
                    onValueChange = { engagedWindowDays = it.filter(Char::isDigit) },
                    label = { Text("Janela (dias)") },
                    enabled = isPrincipal,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = mzFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = engagedMinActions,
                    onValueChange = { engagedMinActions = it.filter(Char::isDigit) },
                    label = { Text("Ações mín. engaj.") },
                    enabled = isPrincipal,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = mzFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }
            if (isPrincipal) {
                Button(
                    onClick = {
                        onSave(
                            config.copy(
                                programEnabled = enabled,
                                ratePerViewCents = (rateCents.toLongOrNull() ?: 0L).coerceIn(0L, 500L),
                                minFollowers = (minFollowers.toLongOrNull() ?: 1000L).coerceIn(0L, 10_000_000L),
                                minAgeYears = (minAge.toIntOrNull() ?: 18).coerceIn(13, 99),
                                minWithdrawalCents = (minWithdrawCents.toLongOrNull() ?: 5000L).coerceIn(100L, 10_000_000L),
                                minWatchSeconds = (minWatchSec.toIntOrNull() ?: 8).coerceIn(3, 180),
                                maxValidViewsPerCreatorPerDay = (maxDailyPerCreator.toIntOrNull() ?: 5000).coerceIn(10, 1_000_000),
                                maxRiskScoreBeforeReview = (maxRisk.toIntOrNull() ?: 60).coerceIn(10, 100),
                                engagementRewardsEnabled = engagementEnabled,
                                watchRewardCents = (watchRewardCents.toLongOrNull() ?: 10L).coerceIn(0L, 1000L),
                                commentRewardCents = (commentRewardCents.toLongOrNull() ?: 10L).coerceIn(0L, 1000L),
                                likeRewardCents = (likeRewardCents.toLongOrNull() ?: 20L).coerceIn(0L, 1000L),
                                dailyEngagementCapCents = (dailyEngagementCapCents.toLongOrNull() ?: 500L).coerceIn(0L, 100_000L),
                                requireAge18ForRewards = requireAge18,
                                minEngagedDaysWindow = (engagedWindowDays.toIntOrNull() ?: 30).coerceIn(1, 90),
                                minEngagedActionsLast30Days = (engagedMinActions.toIntOrNull() ?: 5).coerceIn(0, 100)
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MzPink, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("admin_mz_save_config_button")
                ) {
                    Text("Salvar regras e limites", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
internal fun AdminMonetizationReasonDialog(
    title: String,
    hint: String,
    showReceiptField: Boolean = false,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (note: String, receipt: String) -> Unit
) {
    var note by remember { mutableStateOf("") }
    var receipt by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MzNavyCard,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(hint) },
                    minLines = 2,
                    colors = mzFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (showReceiptField) {
                    OutlinedTextField(
                        value = receipt,
                        onValueChange = { receipt = it },
                        label = { Text("Código / comprovante do Pix") },
                        singleLine = true,
                        colors = mzFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(note.trim(), receipt.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = MzPink, contentColor = Color.White),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(confirmLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancelar", color = MzMuted)
            }
        }
    )
}
