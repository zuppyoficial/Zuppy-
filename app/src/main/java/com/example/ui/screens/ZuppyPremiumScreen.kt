package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.MonetizationFormatting
import com.example.data.PaidFormatting
import com.example.data.PurchaseReceipt
import com.example.data.ZuppyGiftCatalog
import com.example.ui.ZuppyViewModel
import com.example.ui.components.ReceiptDetailDialog
import com.example.ui.components.TransparentPurchaseConfirmDialog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class PendingCoinPurchase(
    val coins: Long,
    val priceCents: Long,
    val name: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ZuppyPremiumScreen(
    viewModel: ZuppyViewModel,
    initialTab: String = "PREMIUM",
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val config by viewModel.paidEconomyConfigState.collectAsStateWithLifecycle()
    val premium by viewModel.myPremiumState.collectAsStateWithLifecycle()
    val wallet by viewModel.myWalletState.collectAsStateWithLifecycle()
    val receipts by viewModel.myReceiptsState.collectAsStateWithLifecycle()
    val creatorSubs by viewModel.myCreatorSubscriptionsState.collectAsStateWithLifecycle()
    val receivedGifts by viewModel.myReceivedGiftsState.collectAsStateWithLifecycle()
    val latestPool by viewModel.latestCreatorPoolState.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(initialTab) }
    var confirmPremium by remember { mutableStateOf(false) }
    var pendingCoinPack by remember { mutableStateOf<PendingCoinPurchase?>(null) }
    var selectedReceipt by remember { mutableStateOf<PurchaseReceipt?>(null) }

    val parentalRequired = wallet?.parentalControlEnabled == true && !wallet?.parentalPinHash.isNullOrBlank()
    val dateFmt = remember { SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(MzNavyDeep, Color(0xFF12183E), MzNavyDeep)))
    ) {
        // Header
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
                IconButton(onClick = onBack, modifier = Modifier.testTag("premium_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Voltar", tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Zuppy Premium & Loja",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White
                    )
                    Text(
                        text = "O básico da Zuppy é sempre gratuito",
                        style = MaterialTheme.typography.labelSmall,
                        color = MzNeonBlue
                    )
                }
                Surface(shape = CircleShape, color = MzViolet.copy(alpha = 0.35f)) {
                    Text(
                        text = "${wallet?.coinBalance ?: 0L} moedas",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Sub-tab selector
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "PREMIUM" to "Premium",
                "COINS" to "Moedas & Presentes",
                "CLUBS" to "Clube & Recibos",
                "PARENTAL" to "Parental"
            ).forEach { (key, label) ->
                FilterChip(
                    selected = activeTab == key,
                    onClick = { activeTab = key },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MzPink,
                        selectedLabelColor = Color.White,
                        containerColor = MzNavyCard,
                        labelColor = MzMuted
                    ),
                    modifier = Modifier.testTag("premium_tab_$key")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Transparency banner
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MzViolet.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, MzViolet.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Rounded.Shield, null, tint = MzNeonBlue, modifier = Modifier.size(18.dp))
                        Text(
                            text = config.rulesSummaryPt,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }

            when (activeTab) {
                "PREMIUM" -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(
                                    Brush.linearGradient(listOf(MzViolet, MzPink, Color(0xFF1A255E)))
                                )
                                .padding(20.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.WorkspacePremium, null, tint = Color.White)
                                        Text(
                                            "Zuppy Premium",
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                                            color = Color.White
                                        )
                                    }
                                    if (premium?.isActive == true) {
                                        Surface(shape = CircleShape, color = MzEmerald.copy(alpha = 0.3f)) {
                                            Text(
                                                "ATIVO",
                                                color = Color.White,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${MonetizationFormatting.formatCentsBrl(config.premiumMonthlyPriceCents)} / mês",
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                                    color = Color.White
                                )
                                Text(
                                    text = config.premiumBenefitsText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.92f)
                                )
                                Text(
                                    text = if (premium?.isActive == true) {
                                        val renewStr = premium?.renewsAtMs?.takeIf { it > 0L }?.let { dateFmt.format(Date(it)) } ?: "30 dias"
                                        "Renovação: $renewStr · Cancele quando quiser sem multa."
                                    } else {
                                        "Renovação mensal transparente · Cancelamento livre em 1 toque."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                                if (premium?.isActive == true) {
                                    OutlinedButton(
                                        onClick = { viewModel.cancelZuppyPremium() },
                                        border = BorderStroke(1.dp, Color.White),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("cancel_premium_button")
                                    ) {
                                        Text("Cancelar assinatura mensal", fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Button(
                                        onClick = { confirmPremium = true },
                                        enabled = config.premiumEnabled && wallet?.purchasesBlockedForMinor != true,
                                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = MzNavyDeep),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("subscribe_premium_button")
                                    ) {
                                        Text("Assinar Zuppy Premium", fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                        }
                    }

                    // Personalization section (Themes, Icons, Profile Accent)
                    item {
                        var chosenTheme by remember(premium?.selectedTheme) {
                            mutableStateOf(premium?.selectedTheme ?: "MIDNIGHT_NEON")
                        }
                        var chosenIcon by remember(premium?.selectedAppIcon) {
                            mutableStateOf(premium?.selectedAppIcon ?: "PREMIUM_NEON")
                        }
                        var tagline by remember(premium?.profileTagline) {
                            mutableStateOf(premium?.profileTagline.orEmpty())
                        }
                        val accentHex = ZuppyGiftCatalog.themePresets.firstOrNull { it.id == chosenTheme }?.accentHex ?: "#00D4FF"

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MzNavyCard,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Palette, null, tint = MzNeonBlue)
                                    Text("Temas, Ícones e Perfil Personalizado", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ZuppyGiftCatalog.themePresets.forEach { preset ->
                                        FilterChip(
                                            selected = chosenTheme == preset.id,
                                            onClick = { chosenTheme = preset.id },
                                            label = { Text(preset.name) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MzViolet,
                                                selectedLabelColor = Color.White,
                                                containerColor = MzNavyElevated,
                                                labelColor = MzMuted
                                            )
                                        )
                                    }
                                }
                                Text("Ícone exclusivo do app", color = MzMuted, style = MaterialTheme.typography.labelMedium)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ZuppyGiftCatalog.appIcons.forEach { (id, label) ->
                                        FilterChip(
                                            selected = chosenIcon == id,
                                            onClick = { chosenIcon = id },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = tagline,
                                    onValueChange = { tagline = it.take(60) },
                                    label = { Text("Frase de destaque do perfil") },
                                    singleLine = true,
                                    colors = mzFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        viewModel.updatePremiumPersonalization(chosenTheme, chosenIcon, accentHex, tagline)
                                    },
                                    enabled = premium?.isActive == true,
                                    colors = ButtonDefaults.buttonColors(containerColor = MzPink, contentColor = Color.White),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Text(if (premium?.isActive == true) "Salvar visual Premium" else "Disponível no Zuppy Premium")
                                }
                            }
                        }
                    }
                }

                "COINS" -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MzNavyCard,
                            border = BorderStroke(1.dp, MzNeonBlue.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Sua carteira Zuppy", color = MzMuted, style = MaterialTheme.typography.labelMedium)
                                Text(
                                    text = "${wallet?.coinBalance ?: 0L} moedas",
                                    color = MzNeonBlue,
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black)
                                )
                                Text(
                                    text = "Presentes virtuais: taxa Zuppy de ${config.zuppyGiftFeePercent}% · ${100 - config.zuppyGiftFeePercent}% vai para o criador.",
                                    color = MzMuted,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                    val packs = listOf(
                        PendingCoinPurchase(config.coinPackSmallCoins, config.coinPackSmallPriceCents, "Pacote Inicial (${config.coinPackSmallCoins} moedas)"),
                        PendingCoinPurchase(config.coinPackMediumCoins, config.coinPackMediumPriceCents, "Pacote Popular (${config.coinPackMediumCoins} moedas)"),
                        PendingCoinPurchase(config.coinPackLargeCoins, config.coinPackLargePriceCents, "Pacote Criador (${config.coinPackLargeCoins} moedas)")
                    )
                    items(packs, key = { it.name }) { pack ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MzNavyCard,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pack.name, color = Color.White, fontWeight = FontWeight.Bold)
                                    Text("Compra única · sem renovação", color = MzMuted, style = MaterialTheme.typography.labelSmall)
                                }
                                Button(
                                    onClick = { pendingCoinPack = pack },
                                    enabled = config.giftsEnabled && wallet?.purchasesBlockedForMinor != true,
                                    colors = ButtonDefaults.buttonColors(containerColor = MzPink, contentColor = Color.White),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(MonetizationFormatting.formatCentsBrl(pack.priceCents), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (receivedGifts.isNotEmpty()) {
                        item {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.CardGiftcard, null, tint = MzPink)
                                Text("Presentes recebidos", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                        items(receivedGifts.take(15), key = { it.id }) { g ->
                            Surface(shape = RoundedCornerShape(14.dp), color = MzNavyCard, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${g.giftEmoji} ${g.giftName} de @${g.senderHandle}", color = Color.White, fontWeight = FontWeight.SemiBold)
                                        Text("${g.coinsAmount} moedas · taxa Zuppy ${g.zuppyFeePercent}%", color = MzMuted, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Text(MonetizationFormatting.formatCentsBrl(g.creatorNetCents), color = MzEmerald, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                "CLUBS" -> {
                    latestPool?.let { pool ->
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MzNavyCard,
                                border = BorderStroke(1.dp, MzNeonBlue.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Rounded.MonetizationOn, null, tint = MzNeonBlue)
                                        Text("Fundo Mensal de Criadores (${pool.monthKey})", color = MzNeonBlue, fontWeight = FontWeight.Bold)
                                    }
                                    Text(
                                        "${MonetizationFormatting.formatCentsBrl(pool.totalPoolCents)} (${pool.revenueSharePercent}% da receita elegível + bônus)",
                                        color = Color.White,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        "Distribuído proporcionalmente sem prometer R$ 0,05 fixo por visualização.",
                                        color = MzMuted,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    }

                    item { Text("Assinaturas de criadores (Clube)", color = Color.White, fontWeight = FontWeight.Bold) }
                    if (creatorSubs.isEmpty()) {
                        item {
                            Surface(shape = RoundedCornerShape(14.dp), color = MzNavyCard, modifier = Modifier.fillMaxWidth()) {
                                Text("Você ainda não assina nenhum criador.", color = MzMuted, modifier = Modifier.padding(14.dp))
                            }
                        }
                    } else {
                        items(creatorSubs, key = { it.id }) { sub ->
                            Surface(shape = RoundedCornerShape(14.dp), color = MzNavyCard, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${sub.creatorName} (@${sub.creatorHandle})", color = Color.White, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${MonetizationFormatting.formatCentsBrl(sub.priceCents)}/mês · ${PaidFormatting.receiptStatusLabel(sub.status)}",
                                            color = MzMuted,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                    if (sub.isActive) {
                                        OutlinedButton(
                                            onClick = { viewModel.cancelCreatorSub(sub.id) },
                                            border = BorderStroke(1.dp, MzPink),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MzPink),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("Cancelar") }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.ReceiptLong, null, tint = MzNeonBlue)
                            Text("Histórico de compras e recibos", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (receipts.isEmpty()) {
                        item {
                            Surface(shape = RoundedCornerShape(14.dp), color = MzNavyCard, modifier = Modifier.fillMaxWidth()) {
                                Text("Nenhuma compra registrada até agora.", color = MzMuted, modifier = Modifier.padding(14.dp))
                            }
                        }
                    } else {
                        items(receipts, key = { it.id }) { rec ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MzNavyCard,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { selectedReceipt = rec }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rec.itemTitle, color = Color.White, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${PaidFormatting.receiptStatusLabel(rec.status)} · ${rec.renewalInfo}",
                                            color = MzMuted,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                    Text(
                                        MonetizationFormatting.formatCentsBrl(rec.amountCents),
                                        color = MzEmerald,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                "PARENTAL" -> {
                    item {
                        var enabled by remember(wallet?.parentalControlEnabled) {
                            mutableStateOf(wallet?.parentalControlEnabled ?: false)
                        }
                        var blockMinor by remember(wallet?.purchasesBlockedForMinor) {
                            mutableStateOf(wallet?.purchasesBlockedForMinor ?: false)
                        }
                        var limitReais by remember(wallet?.parentalMonthlyLimitCents) {
                            mutableStateOf(((wallet?.parentalMonthlyLimitCents ?: 5000L) / 100L).toString())
                        }
                        var pin by remember { mutableStateOf("") }

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MzNavyCard,
                            border = BorderStroke(1.dp, MzViolet.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.FamilyRestroom, null, tint = MzNeonBlue)
                                    Text("Controle Parental de Compras", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    "Defina um PIN de 4 dígitos, limite mensal ou bloqueie compras para contas de menores de idade.",
                                    color = MzMuted,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Exigir PIN em compras", color = Color.White)
                                    Switch(
                                        checked = enabled,
                                        onCheckedChange = { enabled = it },
                                        colors = SwitchDefaults.colors(checkedTrackColor = MzEmerald, checkedThumbColor = Color.White)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Bloquear compras (menor)", color = Color.White)
                                    Switch(
                                        checked = blockMinor,
                                        onCheckedChange = { blockMinor = it },
                                        colors = SwitchDefaults.colors(checkedTrackColor = MzPink, checkedThumbColor = Color.White)
                                    )
                                }
                                OutlinedTextField(
                                    value = limitReais,
                                    onValueChange = { limitReais = it.filter(Char::isDigit) },
                                    label = { Text("Limite mensal em R$") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = mzFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = pin,
                                    onValueChange = { pin = it.filter(Char::isDigit).take(4) },
                                    label = { Text("Novo PIN de 4 dígitos (opcional se já salvo)") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                    colors = mzFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        val limitCents = (limitReais.toLongOrNull() ?: 50L) * 100L
                                        viewModel.saveParentalControls(enabled, pin.takeIf { it.isNotBlank() }, limitCents, blockMinor)
                                        pin = ""
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MzPink, contentColor = Color.White),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Salvar Controle Parental", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (confirmPremium) {
        TransparentPurchaseConfirmDialog(
            title = "Ativar Zuppy Premium",
            priceCents = config.premiumMonthlyPriceCents,
            benefits = config.premiumBenefitsText,
            renewalInfo = "Mensal automática.",
            cancellationInfo = "Cancele em 1 toque quando quiser, sem multa.",
            requireParentalPin = parentalRequired,
            confirmLabel = "Ativar Premium",
            onDismiss = { confirmPremium = false },
            onConfirm = { pin ->
                viewModel.subscribeZuppyPremium(pin) { ok ->
                    if (ok) confirmPremium = false
                }
            }
        )
    }

    pendingCoinPack?.let { pack ->
        TransparentPurchaseConfirmDialog(
            title = pack.name,
            priceCents = pack.priceCents,
            benefits = "${pack.coins} moedas Zuppy para presentes virtuais a criadores.",
            renewalInfo = "Compra única (sem renovação).",
            cancellationInfo = "Reembolso pode ser solicitado no histórico de recibos.",
            requireParentalPin = parentalRequired,
            confirmLabel = "Confirmar moedas",
            onDismiss = { pendingCoinPack = null },
            onConfirm = { pin ->
                viewModel.buyZuppyCoins(pack.coins, pack.priceCents, pack.name, pin) { ok ->
                    if (ok) pendingCoinPack = null
                }
            }
        )
    }

    selectedReceipt?.let { rec ->
        ReceiptDetailDialog(
            receipt = rec,
            onDismiss = { selectedReceipt = null },
            onRequestRefund = { reason ->
                viewModel.requestPurchaseRefund(rec, reason)
                selectedReceipt = null
            }
        )
    }
}
