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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.WorkspacePremium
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
import com.example.data.CreatorPoolSnapshot
import com.example.data.CreatorSubscription
import com.example.data.GiftTransaction
import com.example.data.MonetizationFormatting
import com.example.data.MonetizationViewEvent
import com.example.data.PaidEconomyConfig
import com.example.data.PaidFormatting
import com.example.data.PostPromotionOrder
import com.example.data.PurchaseReceipt
import com.example.data.SponsoredAd
import com.example.data.UserPremiumSubscription

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.adminEconomyTab(
    isPrincipal: Boolean,
    config: PaidEconomyConfig,
    ads: List<SponsoredAd>,
    receipts: List<PurchaseReceipt>,
    promoOrders: List<PostPromotionOrder>,
    premiumSubs: List<UserPremiumSubscription>,
    gifts: List<GiftTransaction>,
    creatorSubs: List<CreatorSubscription>,
    viewEvents: List<MonetizationViewEvent>,
    latestPool: CreatorPoolSnapshot?,
    subTab: String,
    onSelectSubTab: (String) -> Unit,
    onSaveConfig: (PaidEconomyConfig) -> Unit,
    onSaveAd: (SponsoredAd) -> Unit,
    onToggleAdStatus: (String, String) -> Unit,
    onDeleteAd: (String) -> Unit,
    onProcessRefund: (PurchaseReceipt, Boolean, String) -> Unit,
    onUpdatePromoOrder: (String, String, String) -> Unit,
    onPublishPool: (String, Long, Int, Long, Long) -> Unit
) {
    val refundPending = receipts.count { it.status == "REFUND_REQUESTED" }
    val promoPending = promoOrders.count { it.status == "PENDING_REVIEW" }

    item {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MzNavyCard,
            border = BorderStroke(1.dp, MzPink.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.WorkspacePremium, null, tint = MzNeonBlue)
                    Text(
                        "Economia, Premium & Anúncios",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White
                    )
                }
                Text(
                    "Configure preços, taxas da Zuppy, anúncios, reembolsos e o fundo mensal de monetização de criadores (sem R$ 0,05 fixo).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MzMuted
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "PLANS" to "Planos & Taxas",
                        "ADS" to "Anúncios (${ads.size})",
                        "PROMOS" to "Promoções ($promoPending)",
                        "REVENUE" to "Receitas & Reemb. ($refundPending)",
                        "POOL" to "Fundo Mensal"
                    ).forEach { (key, label) ->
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
                            modifier = Modifier.testTag("admin_eco_tab_$key")
                        )
                    }
                }
            }
        }
    }

    when (subTab) {
        "PLANS" -> {
            item {
                AdminEconomyPlansEditor(
                    isPrincipal = isPrincipal,
                    config = config,
                    onSave = onSaveConfig
                )
            }
        }

        "ADS" -> {
            item {
                AdminCreateAdCard(onCreate = onSaveAd)
            }
            if (ads.isEmpty()) {
                item {
                    Surface(shape = RoundedCornerShape(14.dp), color = MzNavyCard, modifier = Modifier.fillMaxWidth()) {
                        Text("Nenhum anúncio criado ainda.", color = MzMuted, modifier = Modifier.padding(16.dp))
                    }
                }
            } else {
                items(ads, key = { it.id }) { ad ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MzNavyCard,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${ad.advertiserName} · ${ad.placement}", color = Color.White, fontWeight = FontWeight.Bold)
                                StatusPill(ad.status)
                            }
                            Text(ad.title, color = MzNeonBlue, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Impressões: ${ad.impressionsCount} · Cliques: ${ad.clicksCount} · Orçamento: ${MonetizationFormatting.formatCentsBrl(ad.budgetCents)}",
                                color = MzMuted,
                                style = MaterialTheme.typography.labelSmall
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onToggleAdStatus(ad.id, if (ad.status == "ACTIVE") "PAUSED" else "ACTIVE") },
                                    border = BorderStroke(1.dp, MzNeonBlue),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MzNeonBlue),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text(if (ad.status == "ACTIVE") "Pausar" else "Ativar") }
                                OutlinedButton(
                                    onClick = { onDeleteAd(ad.id) },
                                    border = BorderStroke(1.dp, MzPink),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MzPink),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Icon(Icons.Rounded.Delete, "Remover") }
                            }
                        }
                    }
                }
            }
        }

        "PROMOS" -> {
            if (promoOrders.isEmpty()) {
                item {
                    Surface(shape = RoundedCornerShape(14.dp), color = MzNavyCard, modifier = Modifier.fillMaxWidth()) {
                        Text("Nenhum pedido de promoção enviado.", color = MzMuted, modifier = Modifier.padding(16.dp))
                    }
                }
            } else {
                items(promoOrders, key = { it.id }) { order ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MzNavyCard,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.Campaign, null, tint = MzNeonBlue, modifier = Modifier.size(18.dp))
                                    Text("${order.ownerName} (${order.accountType})", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                                StatusPill(order.status)
                            }
                            Text(
                                "${order.label} · ${order.objective} · ${order.durationHours}h · ${MonetizationFormatting.formatCentsBrl(order.priceCents)}",
                                color = MzMuted,
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (order.status == "PENDING_REVIEW") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onUpdatePromoOrder(order.id, "ACTIVE", "Promoção aprovada pela moderação.") },
                                        colors = ButtonDefaults.buttonColors(containerColor = MzEmerald, contentColor = Color.Black),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) { Text("Aprovar") }
                                    OutlinedButton(
                                        onClick = { onUpdatePromoOrder(order.id, "REJECTED", "Não atende às regras de anúncio.") },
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

        "REVENUE" -> {
            val totalGross = receipts.filter { it.status != "REFUNDED" }.sumOf { it.amountCents }
            val totalZuppyFee = receipts.filter { it.status != "REFUNDED" }.sumOf { it.zuppyFeeCents }
            val totalRefunded = receipts.filter { it.status == "REFUNDED" }.sumOf { it.amountCents }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        EcoStatCard("Receita bruta", MonetizationFormatting.formatCentsBrl(totalGross), MzNeonBlue, Modifier.weight(1f))
                        EcoStatCard("Receita Zuppy", MonetizationFormatting.formatCentsBrl(totalZuppyFee), MzEmerald, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        EcoStatCard("Premium ativos", "${premiumSubs.count { it.isActive }}", MzViolet, Modifier.weight(1f))
                        EcoStatCard("Reembolsado", MonetizationFormatting.formatCentsBrl(totalRefunded), MzPink, Modifier.weight(1f))
                    }
                    Text(
                        "Presentes enviados: ${gifts.size} · Clubes de criadores: ${creatorSubs.count { it.isActive }}",
                        color = MzMuted,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            items(receipts.take(30), key = { it.id }) { rec ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MzNavyCard,
                    border = BorderStroke(
                        1.dp,
                        if (rec.status == "REFUND_REQUESTED") MzAmber else Color.White.copy(alpha = 0.08f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.ReceiptLong, null, tint = MzNeonBlue, modifier = Modifier.size(16.dp))
                                Text("${rec.itemTitle} (@${rec.userHandle})", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                            Text(MonetizationFormatting.formatCentsBrl(rec.amountCents), color = MzEmerald, fontWeight = FontWeight.Bold)
                        }
                        Text(PaidFormatting.receiptStatusLabel(rec.status), color = MzMuted, style = MaterialTheme.typography.labelSmall)
                        if (rec.refundReason.isNotBlank()) {
                            Text("Motivo reembolso: ${rec.refundReason}", color = MzAmber, style = MaterialTheme.typography.bodySmall)
                        }
                        if (rec.status == "REFUND_REQUESTED") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onProcessRefund(rec, true, "Reembolso aprovado pelo Admin.") },
                                    colors = ButtonDefaults.buttonColors(containerColor = MzEmerald, contentColor = Color.Black),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text("Aprovar reemb.") }
                                OutlinedButton(
                                    onClick = { onProcessRefund(rec, false, "Não elegível pelas regras de uso.") },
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

        "POOL" -> {
            item {
                val eligibleGross = receipts.filter { it.status != "REFUNDED" }.sumOf { it.zuppyFeeCents }
                val qualifiedViews = viewEvents.count { it.status == "VALID" }.toLong()
                AdminMonthlyPoolCard(
                    isPrincipal = isPrincipal,
                    config = config,
                    latestPool = latestPool,
                    eligibleGrossCents = eligibleGross,
                    qualifiedViews = qualifiedViews,
                    onPublish = onPublishPool
                )
            }
        }
    }
}

@Composable
private fun EcoStatCard(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MzNavyCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MzMuted)
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = accent)
        }
    }
}

@Composable
private fun AdminEconomyPlansEditor(
    isPrincipal: Boolean,
    config: PaidEconomyConfig,
    onSave: (PaidEconomyConfig) -> Unit
) {
    var premiumPrice by remember(config) { mutableStateOf(config.premiumMonthlyPriceCents.toString()) }
    var giftFee by remember(config) { mutableStateOf(config.zuppyGiftFeePercent.toString()) }
    var subFee by remember(config) { mutableStateOf(config.zuppyCreatorSubFeePercent.toString()) }
    var creatorSubPrice by remember(config) { mutableStateOf(config.creatorSubDefaultPriceCents.toString()) }
    var poolPct by remember(config) { mutableStateOf(config.creatorPoolRevenueSharePercent.toString()) }
    var promo24 by remember(config) { mutableStateOf(config.promotePost24hPriceCents.toString()) }
    var promo72 by remember(config) { mutableStateOf(config.promotePost72hPriceCents.toString()) }
    var promo7d by remember(config) { mutableStateOf(config.promotePost7dPriceCents.toString()) }
    var adsEnabled by remember(config) { mutableStateOf(config.adsEnabled) }
    var giftsEnabled by remember(config) { mutableStateOf(config.giftsEnabled) }
    var premiumEnabled by remember(config) { mutableStateOf(config.premiumEnabled) }
    var postPublishCoins by remember(config) { mutableStateOf(config.postPublishCoinsReward.toString()) }
    var dailyPostCoinsLimit by remember(config) { mutableStateOf(config.dailyPostCoinsLimit.toString()) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MzNavyCard,
        border = BorderStroke(1.dp, MzViolet.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Preços e Porcentagens (em centavos)", color = Color.White, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Zuppy Premium ativo", color = Color.White)
                Switch(checked = premiumEnabled, onCheckedChange = { premiumEnabled = it }, enabled = isPrincipal, colors = SwitchDefaults.colors(checkedTrackColor = MzEmerald, checkedThumbColor = Color.White))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Presentes / Moedas ativos", color = Color.White)
                Switch(checked = giftsEnabled, onCheckedChange = { giftsEnabled = it }, enabled = isPrincipal, colors = SwitchDefaults.colors(checkedTrackColor = MzEmerald, checkedThumbColor = Color.White))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Anúncios ativos", color = Color.White)
                Switch(checked = adsEnabled, onCheckedChange = { adsEnabled = it }, enabled = isPrincipal, colors = SwitchDefaults.colors(checkedTrackColor = MzEmerald, checkedThumbColor = Color.White))
            }
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = premiumPrice, onValueChange = { premiumPrice = it.filter(Char::isDigit) }, label = { Text("Premium/mês (cent.)") }, enabled = isPrincipal, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = mzFieldColors(), modifier = Modifier.weight(1f))
                OutlinedTextField(value = creatorSubPrice, onValueChange = { creatorSubPrice = it.filter(Char::isDigit) }, label = { Text("Clube/mês (cent.)") }, enabled = isPrincipal, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = mzFieldColors(), modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = giftFee, onValueChange = { giftFee = it.filter(Char::isDigit) }, label = { Text("% Zuppy Presentes") }, enabled = isPrincipal, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = mzFieldColors(), modifier = Modifier.weight(1f))
                OutlinedTextField(value = subFee, onValueChange = { subFee = it.filter(Char::isDigit) }, label = { Text("% Zuppy Clube") }, enabled = isPrincipal, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = mzFieldColors(), modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = promo24, onValueChange = { promo24 = it.filter(Char::isDigit) }, label = { Text("Promo 24h") }, enabled = isPrincipal, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = mzFieldColors(), modifier = Modifier.weight(1f))
                OutlinedTextField(value = promo72, onValueChange = { promo72 = it.filter(Char::isDigit) }, label = { Text("Promo 3d") }, enabled = isPrincipal, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = mzFieldColors(), modifier = Modifier.weight(1f))
                OutlinedTextField(value = promo7d, onValueChange = { promo7d = it.filter(Char::isDigit) }, label = { Text("Promo 7d") }, enabled = isPrincipal, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = mzFieldColors(), modifier = Modifier.weight(1f))
            }
            OutlinedTextField(value = poolPct, onValueChange = { poolPct = it.filter(Char::isDigit) }, label = { Text("% da receita para Fundo Mensal de Criadores") }, enabled = isPrincipal, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = mzFieldColors(), modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = postPublishCoins, onValueChange = { postPublishCoins = it.filter(Char::isDigit) }, label = { Text("Moedas por post") }, enabled = isPrincipal, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = mzFieldColors(), modifier = Modifier.weight(1f))
                OutlinedTextField(value = dailyPostCoinsLimit, onValueChange = { dailyPostCoinsLimit = it.filter(Char::isDigit) }, label = { Text("Limite posts/dia") }, enabled = isPrincipal, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = mzFieldColors(), modifier = Modifier.weight(1f))
            }
            if (isPrincipal) {
                Button(
                    onClick = {
                        onSave(
                            config.copy(
                                premiumEnabled = premiumEnabled,
                                giftsEnabled = giftsEnabled,
                                adsEnabled = adsEnabled,
                                premiumMonthlyPriceCents = (premiumPrice.toLongOrNull() ?: 1990L).coerceIn(100L, 100_000L),
                                creatorSubDefaultPriceCents = (creatorSubPrice.toLongOrNull() ?: 1490L).coerceIn(100L, 100_000L),
                                zuppyGiftFeePercent = (giftFee.toIntOrNull() ?: 20).coerceIn(0, 80),
                                zuppyCreatorSubFeePercent = (subFee.toIntOrNull() ?: 15).coerceIn(0, 80),
                                promotePost24hPriceCents = (promo24.toLongOrNull() ?: 990L).coerceIn(100L, 500_000L),
                                promotePost72hPriceCents = (promo72.toLongOrNull() ?: 2490L).coerceIn(100L, 500_000L),
                                promotePost7dPriceCents = (promo7d.toLongOrNull() ?: 4990L).coerceIn(100L, 1_000_000L),
                                creatorPoolRevenueSharePercent = (poolPct.toIntOrNull() ?: 35).coerceIn(5, 80),
                                postPublishCoinsReward = (postPublishCoins.toLongOrNull() ?: 10L).coerceIn(0L, 1000L),
                                dailyPostCoinsLimit = (dailyPostCoinsLimit.toIntOrNull() ?: 10).coerceIn(0, 100)
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MzPink, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("Salvar planos e taxas", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminCreateAdCard(onCreate: (SponsoredAd) -> Unit) {
    var advertiser by remember { mutableStateOf("") }
    var handle by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var cta by remember { mutableStateOf("Conhecer") }
    var budget by remember { mutableStateOf("5000") }
    var placement by remember { mutableStateOf("BOTH") }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MzNavyCard,
        border = BorderStroke(1.dp, MzNeonBlue.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Criar anúncio patrocinado", color = Color.White, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = advertiser, onValueChange = { advertiser = it }, label = { Text("Anunciante") }, colors = mzFieldColors(), modifier = Modifier.weight(1f))
                OutlinedTextField(value = handle, onValueChange = { handle = it }, label = { Text("@usuario") }, colors = mzFieldColors(), modifier = Modifier.weight(1f))
            }
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título do anúncio") }, colors = mzFieldColors(), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Texto curto") }, colors = mzFieldColors(), modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = cta, onValueChange = { cta = it }, label = { Text("Botão") }, colors = mzFieldColors(), modifier = Modifier.weight(1f))
                OutlinedTextField(value = budget, onValueChange = { budget = it.filter(Char::isDigit) }, label = { Text("Orçamento (cent.)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = mzFieldColors(), modifier = Modifier.weight(1f))
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("FEED" to "Feed", "VIDEO" to "Zuppy Vídeos", "BOTH" to "Ambos").forEach { (k, lbl) ->
                    FilterChip(selected = placement == k, onClick = { placement = k }, label = { Text(lbl) })
                }
            }
            Button(
                onClick = {
                    if (advertiser.isNotBlank() && title.isNotBlank()) {
                        onCreate(
                            SponsoredAd(
                                advertiserName = advertiser.trim(),
                                advertiserHandle = handle.trim(),
                                title = title.trim(),
                                bodyText = body.trim(),
                                ctaText = cta.trim().ifBlank { "Saiba mais" },
                                placement = placement,
                                budgetCents = budget.toLongOrNull() ?: 0L,
                                status = "ACTIVE"
                            )
                        )
                        advertiser = ""; handle = ""; title = ""; body = ""
                    }
                },
                enabled = advertiser.isNotBlank() && title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = MzPink, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) { Text("Publicar anúncio", fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun AdminMonthlyPoolCard(
    isPrincipal: Boolean,
    config: PaidEconomyConfig,
    latestPool: CreatorPoolSnapshot?,
    eligibleGrossCents: Long,
    qualifiedViews: Long,
    onPublish: (String, Long, Int, Long, Long) -> Unit
) {
    val monthKey = remember { PaidFormatting.currentMonthKey() }
    var sharePct by remember(config) { mutableStateOf(config.creatorPoolRevenueSharePercent.toString()) }
    var bonusCents by remember(config) { mutableStateOf(config.creatorPoolBonusCents.toString()) }
    val computedPool = ((eligibleGrossCents * (sharePct.toIntOrNull() ?: 35)) / 100L) + (bonusCents.toLongOrNull() ?: 0L)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MzNavyCard,
        border = BorderStroke(1.dp, MzNeonBlue.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.MonetizationOn, null, tint = MzNeonBlue)
                Text("Fundo Mensal de Criadores ($monthKey)", color = Color.White, fontWeight = FontWeight.Bold)
            }
            Text(
                "Alimentado por parte da receita real da Zuppy (assinaturas, promoções, anúncios e taxas). Não promete R$ 0,05 fixo por visualização.",
                color = MzMuted,
                style = MaterialTheme.typography.bodySmall
            )
            Text("Receita elegível atual: ${MonetizationFormatting.formatCentsBrl(eligibleGrossCents)}", color = Color.White)
            Text("Views válidas auditadas: $qualifiedViews", color = MzNeonBlue)
            Text("Previsão do fundo: ${MonetizationFormatting.formatCentsBrl(computedPool)}", color = MzEmerald, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black))
            latestPool?.let {
                Text("Último publicado (${it.monthKey}): ${MonetizationFormatting.formatCentsBrl(it.totalPoolCents)}", color = MzMuted, style = MaterialTheme.typography.labelSmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = sharePct, onValueChange = { sharePct = it.filter(Char::isDigit) }, label = { Text("% da receita") }, enabled = isPrincipal, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = mzFieldColors(), modifier = Modifier.weight(1f))
                OutlinedTextField(value = bonusCents, onValueChange = { bonusCents = it.filter(Char::isDigit) }, label = { Text("Bônus (centavos)") }, enabled = isPrincipal, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = mzFieldColors(), modifier = Modifier.weight(1f))
            }
            if (isPrincipal) {
                Button(
                    onClick = {
                        onPublish(
                            monthKey,
                            eligibleGrossCents,
                            (sharePct.toIntOrNull() ?: 35).coerceIn(5, 80),
                            bonusCents.toLongOrNull() ?: 0L,
                            qualifiedViews
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MzPink, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("Publicar fundo mensal", fontWeight = FontWeight.Bold) }
            }
            Spacer(Modifier.height(2.dp))
        }
    }
}
