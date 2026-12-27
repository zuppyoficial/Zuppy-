package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PostAdd
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Toll
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.MonetizationFormatting
import com.example.data.PaidFormatting
import com.example.data.UiState
import com.example.ui.ZuppyViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun WalletStatementScreen(
    viewModel: ZuppyViewModel,
    onBack: () -> Unit,
    onOpenPremiumStore: () -> Unit = {},
    onOpenMonetization: () -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    val engagementRewards by viewModel.myEngagementRewardsState.collectAsStateWithLifecycle()
    val mzConfig by viewModel.monetizationConfigState.collectAsStateWithLifecycle()
    val paidConfig by viewModel.paidEconomyConfigState.collectAsStateWithLifecycle()
    val myWallet by viewModel.myWalletState.collectAsStateWithLifecycle()
    val myMonetization by viewModel.myMonetizationAccountState.collectAsStateWithLifecycle()
    val postsState by viewModel.feedPostsState.collectAsStateWithLifecycle()
    val storiesState by viewModel.storiesState.collectAsStateWithLifecycle()
    val reelsState by viewModel.reelsState.collectAsStateWithLifecycle()
    val followsState by viewModel.followsState.collectAsStateWithLifecycle()
    val receipts by viewModel.myReceiptsState.collectAsStateWithLifecycle()

    val uid = viewModel.currentUserId
    var selectedPeriod by remember { mutableStateOf(WalletPeriod.ALL) }
    var selectedFilter by remember { mutableStateOf(WalletFilter.ALL) }
    var hideBalance by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showAgeDialog by remember { mutableStateOf(false) }
    var selectedEntry by remember { mutableStateOf<WalletStatementEntry?>(null) }

    val eligibility = remember(
        mzConfig, myMonetization, postsState, storiesState, reelsState, followsState, engagementRewards
    ) { viewModel.computeRewardsEligibility(mzConfig) }

    val ptBr = remember { Locale("pt", "BR") }
    val dayKeyFmt = remember { SimpleDateFormat("yyyyMMdd", Locale.US) }
    val timeFmt = remember { SimpleDateFormat("HH:mm", ptBr) }
    val dateTimeFmt = remember { SimpleDateFormat("dd/MM/yyyy 'às' HH:mm", ptBr) }
    val shortDayFmt = remember { SimpleDateFormat("EEE", ptBr) }
    val shortDateFmt = remember { SimpleDateFormat("dd/MM", ptBr) }

    val todayKey = remember { dayKeyFmt.format(Date()) }
    val yesterdayKey = remember {
        Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }.time.let(dayKeyFmt::format)
    }
    val periodCutoffMs = remember(selectedPeriod) {
        selectedPeriod.days?.let { System.currentTimeMillis() - (it * 86_400_000L) } ?: 0L
    }

    val myPosts = remember(postsState, uid) {
        (postsState as? UiState.Success)?.data.orEmpty()
            .filter { it.authorId == uid }
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }

    val periodRewards = remember(engagementRewards, periodCutoffMs) {
        if (periodCutoffMs <= 0L) engagementRewards
        else engagementRewards.filter { (it.createdAt?.toDate()?.time ?: 0L) >= periodCutoffMs }
    }

    val allTimeCreditedCents = remember(engagementRewards) {
        engagementRewards.filter { it.status == "CREDITED" }.sumOf { it.amountCents }
    }
    val todayCreditedCents = remember(engagementRewards, todayKey) {
        engagementRewards.filter { it.status == "CREDITED" && it.dayKey == todayKey }.sumOf { it.amountCents }
    }

    val periodTotals = remember(periodRewards) {
        val credited = periodRewards.filter { it.status == "CREDITED" }
        val likes = credited.filter { it.actionType == "LIKE" }
        val comments = credited.filter { it.actionType == "COMMENT" }
        val watches = credited.filter { it.actionType == "WATCH" }
        object {
            val totalCents = credited.sumOf { it.amountCents }
            val likeCents = likes.sumOf { it.amountCents }
            val likeCount = likes.size
            val commentCents = comments.sumOf { it.amountCents }
            val commentCount = comments.size
            val watchCents = watches.sumOf { it.amountCents }
            val watchCount = watches.size
            val blockedCount = periodRewards.count { it.status != "CREDITED" }
        }
    }

    val chartPoints = remember(engagementRewards, todayKey) {
        val credited = engagementRewards.filter { it.status == "CREDITED" }
        (6 downTo 0).map { offset ->
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -offset) }
            val dKey = dayKeyFmt.format(cal.time)
            val dayEvents = credited.filter { it.dayKey == dKey }
            val rawShort = shortDayFmt.format(cal.time).replace(".", "").take(3)
                .replaceFirstChar { it.uppercaseChar() }
            DailyEarningsPoint(
                dayKey = dKey,
                shortLabel = if (offset == 0) "Hoje" else rawShort,
                fullDateLabel = shortDateFmt.format(cal.time),
                amountCents = dayEvents.sumOf { it.amountCents },
                actionsCount = dayEvents.size,
                isToday = dKey == todayKey
            )
        }
    }

    val postCoinsEntries = remember(myPosts, paidConfig.postPublishCoinsReward, paidConfig.dailyPostCoinsLimit) {
        val rewardPerPost = paidConfig.postPublishCoinsReward.coerceAtLeast(0L)
        val dailyLimit = paidConfig.dailyPostCoinsLimit.coerceAtLeast(0)
        val byDay = myPosts.groupBy { p -> p.createdAt?.toDate()?.let(dayKeyFmt::format) ?: todayKey }
        val list = mutableListOf<WalletStatementEntry>()
        byDay.forEach { (dKey, postsInDay) ->
            postsInDay.sortedBy { it.createdAt?.toDate()?.time ?: 0L }.forEachIndexed { idx, post ->
                val tsMs = post.createdAt?.toDate()?.time ?: 0L
                val earned = if (rewardPerPost > 0L && idx < dailyLimit) rewardPerPost else 0L
                val preview = post.caption.trim().replace("\n", " ").take(46)
                    .ifBlank { if (post.pollQuestion.isNotBlank()) "Enquete: ${post.pollQuestion.take(36)}" else "Publicação no feed" }
                val dateFmtStr = if (tsMs > 0L) dateTimeFmt.format(Date(tsMs)) else "Recente"
                list += WalletStatementEntry(
                    id = "post_coin_${post.id}",
                    referenceId = "POST-${post.id.take(10).uppercase(Locale.ROOT)}",
                    kind = if (earned > 0L) EntryKind.POST_COINS else EntryKind.BLOCKED,
                    title = if (earned > 0L) "Moedas por publicação" else "Limite diário de moedas",
                    subtitle = "$preview · $dateFmtStr",
                    statusLabel = if (earned > 0L) "Creditado" else "Limite diário",
                    detailNote = if (earned > 0L) {
                        "Bônus estimado de +$earned moedas Zuppy pela publicação \"$preview\" dentro do limite de $dailyLimit posts bonificados por dia."
                    } else {
                        "Esta publicação ultrapassou o limite diário de $dailyLimit publicações bonificadas com moedas."
                    },
                    dateFormatted = dateFmtStr,
                    amountLabel = if (earned > 0L) "+$earned moedas" else "0 moedas",
                    accent = if (earned > 0L) MzPink else MzAmber,
                    icon = Icons.Rounded.PostAdd,
                    timestampMs = tsMs,
                    dayKey = dKey,
                    isPositive = earned > 0L
                )
            }
        }
        list
    }

    val totalPostCoinsEstimated = remember(postCoinsEntries) {
        postCoinsEntries.count { it.kind == EntryKind.POST_COINS } * paidConfig.postPublishCoinsReward.coerceAtLeast(0L)
    }
    val postsRewardedToday = remember(postCoinsEntries, todayKey) {
        postCoinsEntries.count { it.dayKey == todayKey && it.kind == EntryKind.POST_COINS }
    }

    val allEntries = remember(engagementRewards, postCoinsEntries, receipts) {
        val rewardEntries = engagementRewards.map { ev ->
            val tsMs = ev.createdAt?.toDate()?.time ?: 0L
            val dKey = ev.dayKey.ifBlank { if (tsMs > 0L) dayKeyFmt.format(Date(tsMs)) else todayKey }
            val dateFmtStr = if (tsMs > 0L) dateTimeFmt.format(Date(tsMs)) else "Agora"
            val timeLabel = if (tsMs > 0L) {
                if (dKey == todayKey || dKey == yesterdayKey) timeFmt.format(Date(tsMs)) else dateFmtStr
            } else "Agora"

            val isCredited = ev.status == "CREDITED"
            val (kind, accent, icon) = when {
                !isCredited -> Triple(EntryKind.BLOCKED, MzAmber, Icons.Rounded.Block)
                ev.actionType == "LIKE" -> Triple(EntryKind.LIKE, MzPink, Icons.Rounded.Favorite)
                ev.actionType == "COMMENT" -> Triple(EntryKind.COMMENT, MzViolet, Icons.Rounded.ChatBubbleOutline)
                else -> Triple(EntryKind.WATCH, MzNeonBlue, Icons.Rounded.PlayCircle)
            }
            val statusTxt = MonetizationFormatting.engagementStatusLabel(ev.status)
            WalletStatementEntry(
                id = "eng_${ev.id.ifBlank { "${ev.actionType}_${ev.targetId}_$dKey" }}",
                referenceId = ev.id.ifBlank { "${ev.actionType}_${ev.targetId}_$dKey" }.take(24),
                kind = kind,
                title = MonetizationFormatting.engagementActionLabel(ev.actionType),
                subtitle = "$statusTxt · $timeLabel",
                statusLabel = statusTxt,
                detailNote = if (isCredited) {
                    "Recompensa creditada automaticamente (${MonetizationFormatting.formatCentsBrl(ev.amountCents)}). Cada usuário recebe 1x por publicação e por tipo de ação."
                } else {
                    "Esta ação não foi creditada: $statusTxt. Regras antifraude protegem o saldo da comunidade."
                },
                dateFormatted = dateFmtStr,
                amountLabel = if (isCredited) "+${MonetizationFormatting.formatCentsBrl(ev.amountCents)}" else "R$ 0,00",
                accent = accent,
                icon = icon,
                timestampMs = tsMs,
                dayKey = dKey,
                isPositive = isCredited
            )
        }

        val receiptEntries = receipts.map { rec ->
            val tsMs = rec.createdAt?.toDate()?.time ?: 0L
            val dKey = if (tsMs > 0L) dayKeyFmt.format(Date(tsMs)) else todayKey
            val dateFmtStr = if (tsMs > 0L) dateTimeFmt.format(Date(tsMs)) else "Recente"
            val stTxt = PaidFormatting.receiptStatusLabel(rec.status)
            WalletStatementEntry(
                id = "rec_${rec.id}",
                referenceId = "REC-${rec.id.take(10).uppercase(Locale.ROOT)}",
                kind = EntryKind.RECEIPT,
                title = rec.itemTitle.ifBlank { "Movimentação Zuppy" },
                subtitle = "$stTxt · $dateFmtStr",
                statusLabel = stTxt,
                detailNote = rec.description.ifBlank { "Recibo registrado na Loja Zuppy (${rec.renewalInfo})." },
                dateFormatted = dateFmtStr,
                amountLabel = MonetizationFormatting.formatCentsBrl(rec.amountCents),
                accent = MzNeonBlue,
                icon = Icons.Rounded.ReceiptLong,
                timestampMs = tsMs,
                dayKey = dKey,
                isPositive = rec.status == "REFUNDED"
            )
        }

        (rewardEntries + postCoinsEntries + receiptEntries).sortedByDescending { it.timestampMs }
    }

    val filteredEntries = remember(allEntries, selectedPeriod, selectedFilter, searchQuery, periodCutoffMs) {
        val q = searchQuery.trim().lowercase(ptBr)
        allEntries.filter { entry ->
            val inPeriod = periodCutoffMs <= 0L || entry.timestampMs == 0L || entry.timestampMs >= periodCutoffMs
            val inFilter = when (selectedFilter) {
                WalletFilter.ALL -> true
                WalletFilter.BRL -> entry.kind in setOf(EntryKind.LIKE, EntryKind.COMMENT, EntryKind.WATCH)
                WalletFilter.LIKE -> entry.kind == EntryKind.LIKE
                WalletFilter.COMMENT -> entry.kind == EntryKind.COMMENT
                WalletFilter.WATCH -> entry.kind == EntryKind.WATCH
                WalletFilter.COINS -> entry.kind == EntryKind.POST_COINS || entry.kind == EntryKind.RECEIPT
                WalletFilter.BLOCKED -> entry.kind == EntryKind.BLOCKED
            }
            val inSearch = q.isBlank() ||
                entry.title.lowercase(ptBr).contains(q) ||
                entry.subtitle.lowercase(ptBr).contains(q) ||
                entry.referenceId.lowercase(ptBr).contains(q)
            inPeriod && inFilter && inSearch
        }
    }

    val groupedEntries = remember(filteredEntries, todayKey, yesterdayKey) {
        filteredEntries.groupBy { entry ->
            when (entry.dayKey) {
                todayKey -> "Hoje"
                yesterdayKey -> "Ontem"
                else -> "Anteriores"
            }
        }
    }

    val dailyCapProgressTarget = remember(todayCreditedCents, mzConfig.dailyEngagementCapCents) {
        if (mzConfig.dailyEngagementCapCents <= 0L) 0f
        else (todayCreditedCents.toFloat() / mzConfig.dailyEngagementCapCents.toFloat()).coerceIn(0f, 1f)
    }
    val dailyCapProgress by animateFloatAsState(
        targetValue = dailyCapProgressTarget,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 260f),
        label = "daily_cap_progress"
    )
    val remainingTodayCents = (mzConfig.dailyEngagementCapCents - todayCreditedCents).coerceAtLeast(0L)

    fun shareStatementSummary() {
        val summary = buildString {
            appendLine("Resumo da Carteira Zuppy (${selectedPeriod.label})")
            appendLine("Saldo acumulado: ${MonetizationFormatting.formatCentsBrl(allTimeCreditedCents)}")
            appendLine("Ganho no período: ${MonetizationFormatting.formatCentsBrl(periodTotals.totalCents)}")
            appendLine("• Curtidas: ${MonetizationFormatting.formatCentsBrl(periodTotals.likeCents)} (${periodTotals.likeCount})")
            appendLine("• Comentários: ${MonetizationFormatting.formatCentsBrl(periodTotals.commentCents)} (${periodTotals.commentCount})")
            appendLine("• Visualizações: ${MonetizationFormatting.formatCentsBrl(periodTotals.watchCents)} (${periodTotals.watchCount})")
            appendLine("Moedas Zuppy: ${myWallet?.coinBalance ?: 0L} (+${paidConfig.postPublishCoinsReward}/post)")
            appendLine("Registros no extrato: ${filteredEntries.size}")
        }
        runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Extrato Carteira Zuppy")
                putExtra(Intent.EXTRA_TEXT, summary)
            }
            context.startActivity(Intent.createChooser(intent, "Compartilhar resumo"))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(MzNavyDeep, Color(0xFF0F1433), MzNavyDeep)))
            .navigationBarsPadding()
    ) {
        // Top App Bar
        Surface(
            color = MzNavyCard.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("wallet_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Voltar", tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Carteira & Extrato",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White
                    )
                    Text(
                        text = "Ganhos em reais e moedas por postagem",
                        style = MaterialTheme.typography.labelSmall,
                        color = MzNeonBlue
                    )
                }
                IconButton(
                    onClick = { shareStatementSummary() },
                    modifier = Modifier.testTag("wallet_share_summary_button")
                ) {
                    Icon(Icons.Rounded.Share, "Compartilhar resumo", tint = MzNeonBlue)
                }
                IconButton(
                    onClick = onOpenPremiumStore,
                    modifier = Modifier.testTag("wallet_open_store_button")
                ) {
                    Icon(Icons.Rounded.Storefront, "Loja Zuppy", tint = MzPink)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Balance Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.Transparent,
                    border = BorderStroke(
                        1.dp,
                        Brush.linearGradient(listOf(MzNeonBlue.copy(alpha = 0.7f), MzPink.copy(alpha = 0.6f)))
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("wallet_hero_card")
                ) {
                    Box(
                        modifier = Modifier
                            .background(
                                Brush.linearGradient(listOf(Color(0xFF151C42), Color(0xFF1E174A), Color(0xFF12193A)))
                            )
                            .drawBehind {
                                drawCircle(
                                    color = MzPink.copy(alpha = 0.16f),
                                    radius = size.maxDimension * 0.44f,
                                    center = Offset(size.width * 0.92f, size.height * 0.16f)
                                )
                                drawCircle(
                                    color = MzNeonBlue.copy(alpha = 0.13f),
                                    radius = size.maxDimension * 0.36f,
                                    center = Offset(size.width * 0.08f, size.height * 0.92f)
                                )
                            }
                            .padding(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Rounded.AccountBalanceWallet, null, tint = MzNeonBlue, modifier = Modifier.size(16.dp))
                                        Text("Saldo acumulado em reais", style = MaterialTheme.typography.labelMedium, color = MzMuted)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = if (hideBalance) "R$ •••••" else MonetizationFormatting.formatCentsBrl(allTimeCreditedCents),
                                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Black),
                                            color = Color.White
                                        )
                                        IconButton(
                                            onClick = { hideBalance = !hideBalance },
                                            modifier = Modifier.testTag("wallet_toggle_visibility_button")
                                        ) {
                                            Icon(
                                                imageVector = if (hideBalance) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                                contentDescription = if (hideBalance) "Mostrar saldo" else "Ocultar saldo",
                                                tint = MzMuted,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                                StatusPill(status = if (mzConfig.engagementRewardsEnabled) "APPROVED" else "SUSPENDED")
                            }

                            // Daily limit progress
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        text = if (hideBalance) "Hoje: R$ ••••"
                                        else "Hoje: ${MonetizationFormatting.formatCentsBrl(todayCreditedCents)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MzEmerald
                                    )
                                    Text(
                                        text = if (hideBalance) "Disponível: R$ ••••"
                                        else "Resta ${MonetizationFormatting.formatCentsBrl(remainingTodayCents)} de ${MonetizationFormatting.formatCentsBrl(mzConfig.dailyEngagementCapCents)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MzMuted
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { dailyCapProgress },
                                    color = MzNeonBlue,
                                    trackColor = Color.White.copy(alpha = 0.1f),
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(99.dp))
                                )
                            }

                            // Coins sub-card
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White.copy(alpha = 0.06f),
                                border = BorderStroke(1.dp, MzPink.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier.size(38.dp).clip(CircleShape).background(MzPink.copy(alpha = 0.18f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Toll, null, tint = MzPink, modifier = Modifier.size(20.dp))
                                        }
                                        Column {
                                            Text(
                                                "${myWallet?.coinBalance ?: 0L} moedas Zuppy",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = Color.White
                                            )
                                            Text(
                                                "+${paidConfig.postPublishCoinsReward} por post · Hoje: $postsRewardedToday/${paidConfig.dailyPostCoinsLimit} posts",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MzMuted
                                            )
                                        }
                                    }
                                    Text(
                                        text = "+$totalPostCoinsEstimated",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                        color = MzPink
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Eligibility Card (18+ & engaged account in last 30 days)
            item {
                val engProgress = if (eligibility.requiredActionsCount <= 0) 1f
                else (eligibility.engagedActionsCount.toFloat() / eligibility.requiredActionsCount.toFloat()).coerceIn(0f, 1f)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MzNavyCard,
                    border = BorderStroke(
                        1.dp,
                        if (eligibility.allEligible) MzEmerald.copy(alpha = 0.5f) else MzAmber.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("wallet_eligibility_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Shield, null, tint = if (eligibility.allEligible) MzEmerald else MzAmber, modifier = Modifier.size(18.dp))
                                Text("Requisitos para ganhar em reais", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                            }
                            StatusPill(status = if (eligibility.allEligible) "APPROVED" else "PENDING")
                        }
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                if (eligibility.ageOk) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                null,
                                tint = if (eligibility.ageOk) MzEmerald else MzAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Idade mínima: ${eligibility.minAgeRequired} anos", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
                                Text(
                                    when {
                                        eligibility.ageOk && eligibility.declaredAge > 0 -> "Confirmada (${eligibility.declaredAge} anos)"
                                        eligibility.ageOk -> "Regra opcional desativada no momento"
                                        eligibility.declaredAge > 0 -> "Idade informada: ${eligibility.declaredAge} anos (mín. ${eligibility.minAgeRequired})"
                                        else -> "Confirme sua idade para liberar os ganhos"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (eligibility.ageOk) MzEmerald else MzMuted
                                )
                            }
                            if (!eligibility.ageOk) {
                                OutlinedButton(
                                    onClick = { showAgeDialog = true },
                                    border = BorderStroke(1.dp, MzNeonBlue),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MzNeonBlue),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("wallet_confirm_age_button")
                                ) {
                                    Text("Informar", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                }
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    if (eligibility.engagedLast30DaysOk) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    null,
                                    tint = if (eligibility.engagedLast30DaysOk) MzEmerald else MzAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Conta engajada nos últimos ${eligibility.windowDays} dias", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
                                    Text(
                                        "${eligibility.engagedActionsCount} / ${eligibility.requiredActionsCount} atividades (${eligibility.postsCount} posts · ${eligibility.storiesCount} stories · ${eligibility.reelsCount} vídeos · ${eligibility.followsCount} conexões)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (eligibility.engagedLast30DaysOk) MzEmerald else MzMuted
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = { engProgress },
                                color = if (eligibility.engagedLast30DaysOk) MzEmerald else MzAmber,
                                trackColor = Color.White.copy(alpha = 0.1f),
                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(99.dp))
                            )
                        }
                    }
                }
            }

            // 7-Day Interactive Spark Bar Chart
            item {
                WalletEarningsChartCard(points = chartPoints, hideBalance = hideBalance)
            }

            // Period Selector
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Período:", style = MaterialTheme.typography.labelMedium, color = MzMuted)
                    WalletPeriod.entries.forEach { period ->
                        val selected = selectedPeriod == period
                        FilterChip(
                            selected = selected,
                            onClick = { selectedPeriod = period },
                            label = { Text(period.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MzViolet,
                                selectedLabelColor = Color.White,
                                containerColor = MzNavyCard,
                                labelColor = MzMuted
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = Color.White.copy(alpha = 0.14f),
                                selectedBorderColor = MzNeonBlue
                            ),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("wallet_period_${period.key}")
                        )
                    }
                }
            }

            // Breakdown tiles by action
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    WalletBreakdownTile(
                        icon = Icons.Rounded.Favorite,
                        label = "Curtidas",
                        amount = if (hideBalance) "R$ ••••" else MonetizationFormatting.formatCentsBrl(periodTotals.likeCents),
                        meta = "${periodTotals.likeCount} · ${MonetizationFormatting.formatCentsBrl(mzConfig.likeRewardCents)}",
                        accent = MzPink,
                        selected = selectedFilter == WalletFilter.LIKE,
                        modifier = Modifier.weight(1f),
                        onClick = { selectedFilter = if (selectedFilter == WalletFilter.LIKE) WalletFilter.ALL else WalletFilter.LIKE }
                    )
                    WalletBreakdownTile(
                        icon = Icons.Rounded.ChatBubbleOutline,
                        label = "Comentários",
                        amount = if (hideBalance) "R$ ••••" else MonetizationFormatting.formatCentsBrl(periodTotals.commentCents),
                        meta = "${periodTotals.commentCount} · ${MonetizationFormatting.formatCentsBrl(mzConfig.commentRewardCents)}",
                        accent = MzViolet,
                        selected = selectedFilter == WalletFilter.COMMENT,
                        modifier = Modifier.weight(1f),
                        onClick = { selectedFilter = if (selectedFilter == WalletFilter.COMMENT) WalletFilter.ALL else WalletFilter.COMMENT }
                    )
                    WalletBreakdownTile(
                        icon = Icons.Rounded.PlayCircle,
                        label = "Views",
                        amount = if (hideBalance) "R$ ••••" else MonetizationFormatting.formatCentsBrl(periodTotals.watchCents),
                        meta = "${periodTotals.watchCount} · ${MonetizationFormatting.formatCentsBrl(mzConfig.watchRewardCents)}",
                        accent = MzNeonBlue,
                        selected = selectedFilter == WalletFilter.WATCH,
                        modifier = Modifier.weight(1f),
                        onClick = { selectedFilter = if (selectedFilter == WalletFilter.WATCH) WalletFilter.ALL else WalletFilter.WATCH }
                    )
                }
            }

            // Segmented distribution bar
            if (periodTotals.totalCents > 0L) {
                item {
                    WalletDistributionBar(
                        likeCents = periodTotals.likeCents,
                        commentCents = periodTotals.commentCents,
                        watchCents = periodTotals.watchCents
                    )
                }
            }

            // Creator monetization shortcut
            if (myMonetization?.isApproved == true || myMonetization?.isRestricted == true) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MzNavyCard,
                        border = BorderStroke(1.dp, MzNeonBlue.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onOpenMonetization)
                            .testTag("wallet_open_monetization_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.MonetizationOn, null, tint = MzNeonBlue, modifier = Modifier.size(22.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Monetização de Criador", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                Text("Gerenciar saques Pix e fundo mensal de vídeos", style = MaterialTheme.typography.labelSmall, color = MzMuted)
                            }
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MzNeonBlue)
                        }
                    }
                }
            }

            // Statement Header + Search Toggle + Category Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Extrato detalhado", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = Color.White)
                            Text("${filteredEntries.size} registro${if (filteredEntries.size == 1) "" else "s"} · toque para detalhes", style = MaterialTheme.typography.labelSmall, color = MzMuted)
                        }
                        IconButton(
                            onClick = {
                                showSearch = !showSearch
                                if (!showSearch) searchQuery = ""
                            },
                            modifier = Modifier.testTag("wallet_search_toggle_button")
                        ) {
                            Icon(
                                if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search,
                                if (showSearch) "Fechar busca" else "Buscar no extrato",
                                tint = MzNeonBlue
                            )
                        }
                    }
                    AnimatedVisibility(visible = showSearch) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Buscar por ação, post ou código") },
                            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = MzMuted) },
                            trailingIcon = if (searchQuery.isNotBlank()) {
                                {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Rounded.Close, "Limpar busca", tint = MzMuted)
                                    }
                                }
                            } else null,
                            singleLine = true,
                            colors = mzFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("wallet_search_input")
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 2.dp)) {
                        items(WalletFilter.entries) { filter ->
                            val selected = selectedFilter == filter
                            FilterChip(
                                selected = selected,
                                onClick = { selectedFilter = filter },
                                label = {
                                    Text(
                                        if (filter == WalletFilter.BLOCKED && periodTotals.blockedCount > 0)
                                            "${filter.label} (${periodTotals.blockedCount})"
                                        else filter.label,
                                        maxLines = 1
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MzPink,
                                    selectedLabelColor = Color.White,
                                    containerColor = MzNavyCard,
                                    labelColor = MzMuted
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = Color.White.copy(alpha = 0.14f),
                                    selectedBorderColor = MzPink
                                ),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("wallet_filter_${filter.key}")
                            )
                        }
                    }
                }
            }

            // Statement List grouped by date
            if (filteredEntries.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MzNavyCard,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.AccountBalanceWallet, null, tint = MzNeonBlue.copy(alpha = 0.7f), modifier = Modifier.size(40.dp))
                            Text(
                                if (searchQuery.isNotBlank()) "Nenhum resultado para \"$searchQuery\""
                                else "Nenhuma movimentação neste filtro",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                "Curta, comente, assista publicações ou poste conteúdo novo para acompanhar seus ganhos em tempo real.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MzMuted
                            )
                        }
                    }
                }
            } else {
                listOf("Hoje", "Ontem", "Anteriores").forEach { groupTitle ->
                    val groupItems = groupedEntries[groupTitle].orEmpty()
                    if (groupItems.isNotEmpty()) {
                        item(key = "header_$groupTitle") {
                            Text(
                                text = groupTitle,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MzNeonBlue,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        items(groupItems, key = { it.id }) { entry ->
                            WalletStatementRow(
                                entry = entry,
                                hideBalance = hideBalance,
                                onClick = { selectedEntry = entry }
                            )
                        }
                    }
                }
            }

            // Transparent Rules Note
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MzViolet.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, MzViolet.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Rounded.Info, null, tint = MzNeonBlue, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Regras transparentes: para ganhar em reais é necessário ter ${eligibility.minAgeRequired}+ anos e conta engajada nos últimos ${eligibility.windowDays} dias (${eligibility.requiredActionsCount}+ atividades). Curtir (${MonetizationFormatting.formatCentsBrl(mzConfig.likeRewardCents)}), comentar (${MonetizationFormatting.formatCentsBrl(mzConfig.commentRewardCents)}) e assistir (${MonetizationFormatting.formatCentsBrl(mzConfig.watchRewardCents)}) rendem 1x por publicação/ação, sem autoengajamento. Cada nova postagem rende +${paidConfig.postPublishCoinsReward} moedas (até ${paidConfig.dailyPostCoinsLimit} posts/dia).",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }
    }

    selectedEntry?.let { entry ->
        WalletEntryDetailSheet(entry = entry, onDismiss = { selectedEntry = null })
    }

    if (showAgeDialog) {
        WalletAgeConfirmDialog(
            initialAge = myMonetization?.declaredAge ?: 0,
            initialBirthDate = myMonetization?.birthDateDeclared.orEmpty(),
            eligibility = eligibility,
            onDismiss = { showAgeDialog = false },
            onSave = { age, birth ->
                viewModel.confirmRewardsAge(age, birth)
                showAgeDialog = false
            }
        )
    }
}
