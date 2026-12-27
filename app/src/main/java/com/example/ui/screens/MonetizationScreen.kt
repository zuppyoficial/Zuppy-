package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Pix
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Toll
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.MonetizationConfig
import com.example.data.MonetizationFormatting
import com.example.data.UiState
import com.example.data.UserRewardSummary
import com.example.data.VideoMonetizationBreakdown
import com.example.ui.ZuppyViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MonetizationScreen(
    viewModel: ZuppyViewModel,
    onBack: () -> Unit,
    onOpenVerification: () -> Unit = {}
) {
    BackHandler(onBack = onBack)

    val config by viewModel.monetizationConfigState.collectAsStateWithLifecycle()
    val account by viewModel.myMonetizationAccountState.collectAsStateWithLifecycle()
    val payoutAccount by viewModel.myPayoutAccountState.collectAsStateWithLifecycle()
    val viewEvents by viewModel.myMonetizationViewEventsState.collectAsStateWithLifecycle()
    val payoutRequests by viewModel.myPayoutRequestsState.collectAsStateWithLifecycle()
    val appeals by viewModel.myMonetizationAppealsState.collectAsStateWithLifecycle()
    val latestPool by viewModel.latestCreatorPoolState.collectAsStateWithLifecycle()
    val engagementRewards by viewModel.myEngagementRewardsState.collectAsStateWithLifecycle()
    val paidConfig by viewModel.paidEconomyConfigState.collectAsStateWithLifecycle()
    val myWallet by viewModel.myWalletState.collectAsStateWithLifecycle()
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val followsState by viewModel.followsState.collectAsStateWithLifecycle()
    val reelsState by viewModel.reelsState.collectAsStateWithLifecycle()

    val myProfile = (usersState as? UiState.Success)?.data
        ?.firstOrNull { it.uid == viewModel.currentUserId } ?: viewModel.currentProfile
    val followersCount = remember(followsState, viewModel.currentUserId) {
        (followsState as? UiState.Success)?.data
            ?.count { it.targetId == viewModel.currentUserId }?.toLong() ?: 0L
    }
    val myReels = remember(reelsState, viewModel.currentUserId) {
        (reelsState as? UiState.Success)?.data
            ?.filter { it.authorId == viewModel.currentUserId }
            .orEmpty()
    }

    val videoBreakdowns = remember(viewEvents, myReels) {
        val grouped = viewEvents.groupBy { it.videoId }
        val fromEvents = grouped.map { (vid, events) ->
            val reel = myReels.firstOrNull { it.id == vid }
            VideoMonetizationBreakdown(
                videoId = vid,
                caption = reel?.caption?.ifBlank { events.firstOrNull()?.videoCaption.orEmpty() }
                    ?: events.firstOrNull()?.videoCaption?.ifBlank { "Zuppy Vídeo" } ?: "Zuppy Vídeo",
                totalRawViews = events.size.toLong(),
                validViews = events.count { it.status == "VALID" }.toLong(),
                blockedViews = events.count { it.status != "VALID" }.toLong(),
                earnedCents = events.filter { it.status == "VALID" }.sumOf { it.earnedCents }
            )
        }
        val missingReels = myReels.filter { r -> grouped.keys.none { it == r.id } }.map { r ->
            VideoMonetizationBreakdown(
                videoId = r.id,
                caption = r.caption.ifBlank { "Zuppy Vídeo" },
                totalRawViews = r.viewsCount.toLong(),
                validViews = 0L,
                blockedViews = 0L,
                earnedCents = 0L
            )
        }
        (fromEvents + missingReels).sortedByDescending { it.earnedCents }
    }

    val validEventsCount = remember(viewEvents) { viewEvents.count { it.status == "VALID" }.toLong() }
    val blockedEventsCount = remember(viewEvents) { viewEvents.count { it.status != "VALID" }.toLong() }
    val todayDayKey = remember { SimpleDateFormat("yyyyMMdd", Locale.US).format(Date()) }
    val rewardSummary = remember(engagementRewards, todayDayKey) {
        val credited = engagementRewards.filter { it.status == "CREDITED" }
        UserRewardSummary(
            totalCreditedCents = credited.sumOf { it.amountCents },
            todayCreditedCents = credited.filter { it.dayKey == todayDayKey }.sumOf { it.amountCents },
            watchCount = credited.count { it.actionType == "WATCH" },
            commentCount = credited.count { it.actionType == "COMMENT" },
            likeCount = credited.count { it.actionType == "LIKE" },
            blockedCount = engagementRewards.count { it.status != "CREDITED" }
        )
    }

    var showPayoutDialog by remember { mutableStateOf(false) }
    var showWithdrawDialog by remember { mutableStateOf(false) }
    var ageInput by remember { mutableStateOf(account?.declaredAge?.takeIf { it > 0 }?.toString().orEmpty()) }
    var birthDateInput by remember { mutableStateOf(account?.birthDateDeclared.orEmpty()) }
    var identityCheck by remember { mutableStateOf(account?.identityConfirmed ?: false) }
    var originalCheck by remember { mutableStateOf(account?.originalContentConfirmed ?: false) }
    var appealText by remember { mutableStateOf("") }

    val declaredAgeInt = ageInput.filter(Char::isDigit).toIntOrNull() ?: 0
    val eligibility = remember(myProfile, followersCount, declaredAgeInt, originalCheck, config) {
        viewModel.computeMonetizationEligibility(myProfile, followersCount, declaredAgeInt, originalCheck, config)
    }

    val dateFmt = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR")) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(MzNavyDeep, Color(0xFF101535), MzNavyDeep)))
    ) {
        // Top Bar
        Surface(
            color = MzNavyCard.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("monetization_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Voltar", tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Monetização",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White
                    )
                    Text(
                        text = "Fundo mensal variável alimentado por parte da receita da Zuppy",
                        style = MaterialTheme.typography.labelSmall,
                        color = MzNeonBlue
                    )
                }
                StatusPill(status = account?.status ?: "NOT_ENROLLED")
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Disclaimer (Mandatory: never promise guaranteed earnings)
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MzViolet.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, MzViolet.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Rounded.Info, null, tint = MzNeonBlue, modifier = Modifier.size(18.dp))
                        Text(
                            text = config.disclaimerText.ifBlank {
                                "A monetização funciona por fundo mensal alimentado por parte da receita da Zuppy. Não há valor fixo por visualização (como R$ 0,05) nem garantia de ganhos."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }

            latestPool?.let { pool ->
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MzNavyCard,
                        border = BorderStroke(1.dp, MzNeonBlue.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Fundo Mensal de Criadores (${pool.monthKey})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MzNeonBlue
                            )
                            Text(
                                text = "Fundo estimado: ${MonetizationFormatting.formatCentsBrl(pool.totalPoolCents)} (${pool.revenueSharePercent}% da receita elegível + bônus)",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White
                            )
                            Text(
                                text = "Visualizações qualificadas no mês: ${pool.totalQualifiedViews} · Rateio proporcional sujeito à auditoria antifraude.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MzMuted
                            )
                        }
                    }
                }
            }

            // Recompensas de Engajamento & Moedas por Publicação
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MzNavyCard,
                    border = BorderStroke(1.dp, MzPink.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("engagement_rewards_card")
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.MonetizationOn, null, tint = MzPink, modifier = Modifier.size(20.dp))
                                Text(
                                    text = "Recompensas de Engajamento",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White
                                )
                            }
                            StatusPill(status = if (config.engagementRewardsEnabled) "APPROVED" else "SUSPENDED")
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MzNavyElevated,
                                border = BorderStroke(1.dp, MzNeonBlue.copy(alpha = 0.35f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Saldo acumulado", style = MaterialTheme.typography.labelSmall, color = MzMuted)
                                    Text(
                                        MonetizationFormatting.formatCentsBrl(rewardSummary.totalCreditedCents),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                        color = MzNeonBlue
                                    )
                                    Text(
                                        "Hoje: ${MonetizationFormatting.formatCentsBrl(rewardSummary.todayCreditedCents)} / ${MonetizationFormatting.formatCentsBrl(config.dailyEngagementCapCents)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.78f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MzNavyElevated,
                                border = BorderStroke(1.dp, MzViolet.copy(alpha = 0.45f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Moedas Zuppy", style = MaterialTheme.typography.labelSmall, color = MzMuted)
                                    Text(
                                        "${myWallet?.coinBalance ?: 0L} moedas",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                        color = MzPink
                                    )
                                    Text(
                                        "+${paidConfig.postPublishCoinsReward} por post (máx. ${paidConfig.dailyPostCoinsLimit}/dia)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.78f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                Triple(Icons.Rounded.PlayCircle, "Assistir", "${MonetizationFormatting.formatCentsBrl(config.watchRewardCents)} (${rewardSummary.watchCount})"),
                                Triple(Icons.Rounded.ChatBubbleOutline, "Comentar", "${MonetizationFormatting.formatCentsBrl(config.commentRewardCents)} (${rewardSummary.commentCount})"),
                                Triple(Icons.Rounded.Favorite, "Curtir", "${MonetizationFormatting.formatCentsBrl(config.likeRewardCents)} (${rewardSummary.likeCount})")
                            ).forEach { (icon, title, subtitle) ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.White.copy(alpha = 0.05f),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Icon(icon, title, tint = MzNeonBlue, modifier = Modifier.size(16.dp))
                                        Text(title, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                        Text(
                                            subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MzEmerald,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Toll, null, tint = MzPink, modifier = Modifier.size(15.dp))
                            Text(
                                text = "Cada publicação nova rende +${paidConfig.postPublishCoinsReward} moedas Zuppy automaticamente (até ${paidConfig.dailyPostCoinsLimit} posts/dia). Para ganhar em reais: 18+ anos e conta engajada nos últimos ${config.minEngagedDaysWindow} dias.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }

                        if (engagementRewards.isNotEmpty()) {
                            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                            Text(
                                "Histórico recente de engajamento",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MzNeonBlue
                            )
                            engagementRewards.take(5).forEach { ev ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            MonetizationFormatting.engagementActionLabel(ev.actionType),
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color.White
                                        )
                                        Text(
                                            "${MonetizationFormatting.engagementStatusLabel(ev.status)}${ev.createdAt?.toDate()?.let { " · ${dateFmt.format(it)}" }.orEmpty()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (ev.status == "CREDITED") MzMuted else MzAmber
                                        )
                                    }
                                    Text(
                                        text = if (ev.status == "CREDITED") "+${MonetizationFormatting.formatCentsBrl(ev.amountCents)}" else "R$ 0,00",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (ev.status == "CREDITED") MzEmerald else MzMuted
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Antifraude: 1 recompensa por publicação e por tipo de ação, sem autoengajamento e sujeito ao limite diário (${rewardSummary.blockedCount} bloqueadas).",
                            style = MaterialTheme.typography.labelSmall,
                            color = MzMuted
                        )
                    }
                }
            }

            if (!config.programEnabled) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MzAmber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, MzAmber.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Warning, null, tint = MzAmber)
                            Text(
                                "O programa está temporariamente pausado pela equipe Zuppy.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            when {
                // --- RESTRICTED (SUSPENDED / DEMONETIZED) ---
                account?.isRestricted == true -> {
                    val restricted = account!!
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MzPink.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, MzPink.copy(alpha = 0.6f)),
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
                                    Icon(Icons.Rounded.Warning, null, tint = MzPink)
                                    Text(
                                        text = if (restricted.status == "DEMONETIZED") "Conta desmonetizada" else "Monetização suspensa",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                                Text(
                                    text = restricted.statusReason.ifBlank {
                                        "Identificamos irregularidades ou pendências de elegibilidade. Novos ganhos e saques ficam pausados durante a revisão."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                                Text(
                                    text = "Risco antifraude: ${restricted.riskScore}/100 · Bloqueadas: ${restricted.invalidViewsBlocked}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MzMuted
                                )
                            }
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MzNavyCard,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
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
                                    Icon(Icons.Rounded.Gavel, null, tint = MzNeonBlue)
                                    Text(
                                        "Enviar recurso",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                                Text(
                                    "Explique por que sua monetização deve ser reativada. Nossa equipe revisa manualmente cada caso.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MzMuted
                                )
                                OutlinedTextField(
                                    value = appealText,
                                    onValueChange = { appealText = it },
                                    label = { Text("Justificativa do recurso (mín. 10 caracteres)") },
                                    minLines = 3,
                                    maxLines = 5,
                                    colors = mzFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("monetization_appeal_input")
                                )
                                Button(
                                    onClick = {
                                        viewModel.submitMonetizationAppeal(appealText) { ok, _ ->
                                            if (ok) appealText = ""
                                        }
                                    },
                                    enabled = appealText.trim().length >= 10,
                                    colors = ButtonDefaults.buttonColors(containerColor = MzViolet, contentColor = Color.White),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("monetization_send_appeal_button")
                                ) {
                                    Text("Enviar recurso", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (appeals.isNotEmpty()) {
                        item {
                            Text(
                                "Histórico de recursos",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                        items(appeals, key = { it.id }) { ap ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MzNavyCard,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Recurso", color = Color.White, fontWeight = FontWeight.SemiBold)
                                        StatusPill(ap.status)
                                    }
                                    Text(ap.appealMessage, color = MzMuted, style = MaterialTheme.typography.bodySmall)
                                    if (ap.adminResponse.isNotBlank()) {
                                        Text(
                                            "Resposta da equipe: ${ap.adminResponse}",
                                            color = MzNeonBlue,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // --- APPROVED DASHBOARD ---
                account?.isApproved == true -> {
                    val acc = account!!
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(MzViolet, MzPink, Color(0xFF1F2A6B))
                                    )
                                )
                                .padding(20.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Saldo disponível",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                    Icon(Icons.Rounded.MonetizationOn, null, tint = Color.White)
                                }
                                Text(
                                    text = MonetizationFormatting.formatCentsBrl(acc.availableBalanceCents),
                                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Black),
                                    color = Color.White
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Reservado", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
                                        Text(
                                            MonetizationFormatting.formatCentsBrl(acc.reservedBalanceCents),
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Total ganho", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
                                        Text(
                                            MonetizationFormatting.formatCentsBrl(acc.totalEarnedCents),
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Total pago", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
                                        Text(
                                            MonetizationFormatting.formatCentsBrl(acc.totalPaidCents),
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = { showWithdrawDialog = true },
                                        enabled = acc.availableBalanceCents >= config.minWithdrawalCents && payoutAccount?.identityConfirmed == true,
                                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = MzNavyDeep),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("monetization_withdraw_button")
                                    ) {
                                        Icon(Icons.Rounded.AccountBalanceWallet, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Sacar", fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = { showPayoutDialog = true },
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.75f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("monetization_payout_config_button")
                                    ) {
                                        Icon(Icons.Rounded.Pix, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (payoutAccount == null) "Configurar Pix" else "Editar Pix", maxLines = 1)
                                    }
                                }
                                Text(
                                    text = "Saque mínimo: ${MonetizationFormatting.formatCentsBrl(config.minWithdrawalCents)} · Recebimento: ${
                                        payoutAccount?.let { "${it.pixKeyType} ${it.pixKeyMasked}" }
                                            ?: acc.maskedPayoutHint.ifBlank { "Não configurado" }
                                    }",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }

                    // KPI row (Views & Antifraud)
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            KpiMiniCard(
                                label = "Views válidas",
                                value = "${maxOf(acc.validViewsTotal, validEventsCount)}",
                                accent = MzNeonBlue,
                                modifier = Modifier.weight(1f)
                            )
                            KpiMiniCard(
                                label = "Bloqueadas",
                                value = "${maxOf(acc.invalidViewsBlocked, blockedEventsCount)}",
                                accent = MzPink,
                                modifier = Modifier.weight(1f)
                            )
                            KpiMiniCard(
                                label = "Antifraude",
                                value = "Risco ${acc.riskScore}",
                                accent = if (acc.riskScore >= config.maxRiskScoreBeforeReview) MzAmber else MzEmerald,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Per-video breakdown
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.PlayCircle, null, tint = MzNeonBlue)
                            Text(
                                "Ganhos transparentes por vídeo",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                    if (videoBreakdowns.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MzNavyCard,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Nenhum Zuppy Vídeo com visualizações auditadas ainda.",
                                    color = MzMuted,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(videoBreakdowns, key = { it.videoId }) { vb ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MzNavyCard,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MzViolet.copy(alpha = 0.25f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.PlayCircle, null, tint = MzNeonBlue)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = vb.caption,
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${vb.validViews} válidas · ${vb.blockedViews} filtradas",
                                            color = MzMuted,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Text(
                                        text = MonetizationFormatting.formatCentsBrl(vb.earnedCents),
                                        color = MzEmerald,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Withdrawal History
                    item {
                        Text(
                            "Histórico de saques",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                    if (payoutRequests.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MzNavyCard,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Você ainda não solicitou nenhum saque.",
                                    color = MzMuted,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(payoutRequests, key = { it.id }) { req ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MzNavyCard,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            MonetizationFormatting.formatCentsBrl(req.amountCents),
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        StatusPill(req.status)
                                    }
                                    Text(
                                        "${req.pixKeyType} · ${req.pixKeyMasked}",
                                        color = MzMuted,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    req.createdAt?.toDate()?.let { dt ->
                                        Text(
                                            "Solicitado em ${dateFmt.format(dt)}",
                                            color = MzMuted,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                    if (req.receiptRef.isNotBlank()) {
                                        Text("Comprovante: ${req.receiptRef}", color = MzEmerald, style = MaterialTheme.typography.labelSmall)
                                    }
                                    if (req.adminNote.isNotBlank()) {
                                        Text("Nota: ${req.adminNote}", color = MzNeonBlue, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }

                    // Recent Antifraud Audit Log
                    if (viewEvents.isNotEmpty()) {
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Shield, null, tint = MzViolet, modifier = Modifier.size(18.dp))
                                Text(
                                    "Últimas visualizações auditadas",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                        items(viewEvents.take(15), key = { it.id }) { ev ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MzNavyCard,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            ev.videoCaption.ifBlank { "Zuppy Vídeo" },
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                        Text(
                                            "${ev.watchSeconds}s · ${MonetizationFormatting.invalidReasonLabel(ev.invalidReason)}",
                                            color = MzMuted,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                    Text(
                                        text = if (ev.status == "VALID") "+${MonetizationFormatting.formatCentsBrl(ev.earnedCents)}" else "Bloqueada",
                                        color = if (ev.status == "VALID") MzEmerald else MzPink,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }
                }

                // --- NOT ENROLLED / PENDING / REJECTED ---
                else -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MzNavyCard,
                            border = BorderStroke(1.dp, MzNeonBlue.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Lock, null, tint = MzNeonBlue)
                                    Text(
                                        text = when (account?.status) {
                                            "PENDING" -> "Solicitação em análise"
                                            "REJECTED" -> "Solicitação recusada — revise e reenvie"
                                            else -> "Elegibilidade para criadores"
                                        },
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                                Text(
                                    text = "O painel completo de Monetização no perfil é liberado exclusivamente para contas aprovadas (${eligibility.passedCount}/5 requisitos atendidos).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MzMuted
                                )
                                if (account?.status == "REJECTED" && !account?.statusReason.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MzPink.copy(alpha = 0.14f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            "Motivo: ${account?.statusReason}",
                                            color = MzPink,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                                EligibilityRow(
                                    ok = eligibility.followersOk,
                                    title = "Mínimo de ${eligibility.followersRequired} seguidores",
                                    subtitle = "Atualmente: ${eligibility.followersCurrent} seguidores"
                                )
                                EligibilityRow(
                                    ok = eligibility.verifiedOk,
                                    title = "Conta verificada / aprovada",
                                    subtitle = if (eligibility.verifiedOk) "Selo ativo no perfil" else "Solicite seu selo de verificação",
                                    actionLabel = if (!eligibility.verifiedOk) "Verificar" else null,
                                    onAction = onOpenVerification
                                )
                                EligibilityRow(
                                    ok = eligibility.ageOk,
                                    title = "Idade mínima (${eligibility.ageRequired}+ anos)",
                                    subtitle = if (eligibility.ageDeclared > 0) "Declarada: ${eligibility.ageDeclared} anos" else "Informe abaixo para validar"
                                )
                                EligibilityRow(
                                    ok = eligibility.originalContentOk,
                                    title = "Conteúdo 100% original",
                                    subtitle = "Sem repostagem indevida ou bots"
                                )
                                EligibilityRow(
                                    ok = eligibility.noSevereViolationsOk,
                                    title = "Sem violação grave recente",
                                    subtitle = if (eligibility.noSevereViolationsOk) "Conta em boa conformidade" else "Restrição ativa detectada"
                                )
                            }
                        }
                    }

                    if (account?.status != "PENDING") {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MzNavyCard,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        "Enviar candidatura",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedTextField(
                                            value = ageInput,
                                            onValueChange = { ageInput = it.filter(Char::isDigit).take(3) },
                                            label = { Text("Idade") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            colors = mzFieldColors(),
                                            modifier = Modifier
                                                .weight(0.45f)
                                                .testTag("monetization_age_input")
                                        )
                                        OutlinedTextField(
                                            value = birthDateInput,
                                            onValueChange = { birthDateInput = it.take(10) },
                                            label = { Text("Nascimento (DD/MM/AAAA)") },
                                            singleLine = true,
                                            colors = mzFieldColors(),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(
                                            checked = identityCheck,
                                            onCheckedChange = { identityCheck = it },
                                            colors = CheckboxDefaults.colors(checkedColor = MzPink, uncheckedColor = MzMuted)
                                        )
                                        Text(
                                            "Confirmo minha identidade e maioridade.",
                                            color = Color.White,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(
                                            checked = originalCheck,
                                            onCheckedChange = { originalCheck = it },
                                            colors = CheckboxDefaults.colors(checkedColor = MzPink, uncheckedColor = MzMuted)
                                        )
                                        Text(
                                            "Declaro que meus Zuppy Vídeos são conteúdo original e sem autoengajamento.",
                                            color = Color.White,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            viewModel.submitMonetizationApplication(
                                                profile = myProfile,
                                                followersCount = followersCount,
                                                declaredAge = declaredAgeInt,
                                                birthDateDeclared = birthDateInput,
                                                identityConfirmed = identityCheck,
                                                originalContentConfirmed = originalCheck
                                            )
                                        },
                                        enabled = config.programEnabled && eligibility.allEligible && identityCheck,
                                        colors = ButtonDefaults.buttonColors(containerColor = MzPink, contentColor = Color.White),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("monetization_apply_button")
                                    ) {
                                        Text("Solicitar aprovação", fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = { showPayoutDialog = true },
                                        border = BorderStroke(1.dp, MzNeonBlue.copy(alpha = 0.6f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MzNeonBlue),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Pix, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            if (payoutAccount == null) "Pré-cadastrar Pix / Conta"
                                            else "Pix cadastrado: ${payoutAccount?.pixKeyMasked}"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showPayoutDialog) {
        PayoutAccountDialog(
            existing = payoutAccount,
            onDismiss = { showPayoutDialog = false },
            onSave = { holder, type, value, bank, branch, acctLast4, cpfLast4, confirmed ->
                viewModel.savePayoutAccount(holder, type, value, bank, branch, acctLast4, cpfLast4, confirmed) { ok, _ ->
                    if (ok) showPayoutDialog = false
                }
            }
        )
    }

    if (showWithdrawDialog && account != null) {
        WithdrawalRequestDialog(
            availableBalanceCents = account!!.availableBalanceCents,
            maskedPayoutHint = payoutAccount?.let { "${it.pixKeyType} · ${it.pixKeyMasked}" }
                ?: account!!.maskedPayoutHint,
            config = config,
            onDismiss = { showWithdrawDialog = false },
            onRequest = { cents ->
                viewModel.requestMonetizationWithdrawal(cents) { ok, _ ->
                    if (ok) showWithdrawDialog = false
                }
            }
        )
    }
}

@Composable
private fun KpiMiniCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MzNavyCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MzMuted, maxLines = 1)
            Text(
                value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun EligibilityRow(
    ok: Boolean,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (ok) MzEmerald else MzMuted,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
            Text(subtitle, color = MzMuted, style = MaterialTheme.typography.labelSmall)
        }
        if (actionLabel != null && onAction != null) {
            OutlinedButton(
                onClick = onAction,
                border = BorderStroke(1.dp, MzNeonBlue),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MzNeonBlue),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
internal fun StatusPill(status: String) {
    val (bg, fg) = when (status.uppercase(Locale.ROOT)) {
        "APPROVED", "PAID" -> MzEmerald.copy(alpha = 0.2f) to MzEmerald
        "PENDING" -> MzAmber.copy(alpha = 0.2f) to MzAmber
        "SUSPENDED", "DEMONETIZED", "REJECTED" -> MzPink.copy(alpha = 0.22f) to MzPink
        else -> Color.White.copy(alpha = 0.12f) to MzMuted
    }
    Surface(shape = CircleShape, color = bg) {
        Text(
            text = MonetizationFormatting.statusLabel(status),
            color = fg,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
