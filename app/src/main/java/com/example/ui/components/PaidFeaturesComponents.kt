package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.MonetizationFormatting
import com.example.data.PaidEconomyConfig
import com.example.data.PaidFormatting
import com.example.data.Post
import com.example.data.PurchaseReceipt
import com.example.data.SponsoredAd
import com.example.data.UserProfile
import com.example.data.VirtualGiftItem
import com.example.data.ZuppyGiftCatalog
import com.example.ui.screens.MzEmerald
import com.example.ui.screens.MzMuted
import com.example.ui.screens.MzNavyCard
import com.example.ui.screens.MzNavyElevated
import com.example.ui.screens.MzNeonBlue
import com.example.ui.screens.MzPink
import com.example.ui.screens.MzViolet
import com.example.ui.screens.mzFieldColors
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun TransparentPurchaseConfirmDialog(
    title: String,
    priceCents: Long,
    benefits: String,
    renewalInfo: String,
    cancellationInfo: String,
    requireParentalPin: Boolean,
    confirmLabel: String = "Confirmar",
    onDismiss: () -> Unit,
    onConfirm: (pin: String?) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MzNavyCard,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        icon = { Icon(Icons.Rounded.WorkspacePremium, null, tint = MzNeonBlue) },
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Valor transparente: ${MonetizationFormatting.formatCentsBrl(priceCents)}",
                    color = MzEmerald,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
                Text("Benefícios: $benefits", style = MaterialTheme.typography.bodySmall, color = Color.White)
                Text("Renovação: $renewalInfo", style = MaterialTheme.typography.bodySmall, color = MzMuted)
                Text("Cancelamento: $cancellationInfo", style = MaterialTheme.typography.bodySmall, color = MzMuted)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MzViolet.copy(alpha = 0.2f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Rounded.Shield, null, tint = MzNeonBlue, modifier = Modifier.size(16.dp))
                        Text(
                            "Sem cobrança escondida: o recibo é salvo imediatamente no seu histórico. Neste ambiente, a operação é registrada internamente na Zuppy sem cobrar cartão real.",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
                if (requireParentalPin) {
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { pin = it.filter(Char::isDigit).take(4) },
                        label = { Text("PIN do Controle Parental (4 dígitos)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        colors = mzFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("purchase_parental_pin_input")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(pin.takeIf { requireParentalPin }) },
                enabled = !requireParentalPin || pin.length == 4,
                colors = ButtonDefaults.buttonColors(containerColor = MzPink, contentColor = Color.White),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_transparent_purchase_button")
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SendGiftDialog(
    recipientName: String,
    coinBalance: Long,
    config: PaidEconomyConfig,
    onDismiss: () -> Unit,
    onOpenStore: () -> Unit,
    onSend: (VirtualGiftItem) -> Unit
) {
    var selectedGift by remember { mutableStateOf(ZuppyGiftCatalog.gifts.first()) }
    val feePct = config.zuppyGiftFeePercent.coerceIn(0, 80)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MzNavyCard,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        icon = { Icon(Icons.Rounded.CardGiftcard, null, tint = MzPink) },
        title = { Text("Presentear $recipientName", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Seu saldo: $coinBalance moedas Zuppy · Taxa Zuppy: $feePct% (${100 - feePct}% vai para o criador)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MzNeonBlue
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ZuppyGiftCatalog.gifts.forEach { gift ->
                        val selected = selectedGift.id == gift.id
                        FilterChip(
                            selected = selected,
                            onClick = { selectedGift = gift },
                            label = { Text("${gift.emoji} ${gift.name} (${gift.coins})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MzPink,
                                selectedLabelColor = Color.White,
                                containerColor = MzNavyElevated,
                                labelColor = Color.White
                            ),
                            modifier = Modifier.testTag("gift_chip_${gift.id}")
                        )
                    }
                }
                if (coinBalance < selectedGift.coins) {
                    OutlinedButton(
                        onClick = onOpenStore,
                        border = BorderStroke(1.dp, MzNeonBlue),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MzNeonBlue),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text("Adquirir moedas na Loja Zuppy")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSend(selectedGift) },
                enabled = coinBalance >= selectedGift.coins,
                colors = ButtonDefaults.buttonColors(containerColor = MzPink, contentColor = Color.White),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_send_gift_button")
            ) {
                Text("Enviar (${selectedGift.coins} moedas)", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Fechar", color = MzMuted)
            }
        }
    )
}

@Composable
fun SponsoredAdCard(
    ad: SponsoredAd,
    onImpression: () -> Unit,
    onClickCta: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(ad.id) { onImpression() }
    val accent = when (ad.accentColorKey) {
        "PINK" -> MzPink
        "VIOLET" -> MzViolet
        else -> MzNeonBlue
    }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MzNavyCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("sponsored_ad_${ad.id}")
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(accent.copy(alpha = 0.14f), Color.Transparent)
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ad.advertiserName.ifBlank { "Anunciante Zuppy" },
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall
                    )
                    if (ad.advertiserHandle.isNotBlank()) {
                        Text("@${ad.advertiserHandle}", color = MzMuted, style = MaterialTheme.typography.labelSmall)
                    }
                }
                Surface(shape = CircleShape, color = accent.copy(alpha = 0.22f)) {
                    Text(
                        text = "Patrocinado",
                        color = accent,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Text(ad.title, color = Color.White, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
            if (ad.bodyText.isNotBlank()) {
                Text(ad.bodyText, color = MzMuted, style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = onClickCta,
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(ad.ctaText.ifBlank { "Saiba mais" }, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun CreatorClubSubscribeDialog(
    creator: UserProfile,
    config: PaidEconomyConfig,
    requireParentalPin: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (pin: String?) -> Unit
) {
    val feePct = config.zuppyCreatorSubFeePercent.coerceIn(0, 80)
    TransparentPurchaseConfirmDialog(
        title = "Clube de @${creator.handle.ifBlank { creator.displayName }}",
        priceCents = config.creatorSubDefaultPriceCents,
        benefits = "Selo de apoiador, acesso aos conteúdos e interações exclusivas deste criador (${100 - feePct}% vai para o criador · taxa Zuppy $feePct%).",
        renewalInfo = "Mensal automática.",
        cancellationInfo = "Cancele quando quiser em Zuppy Premium & Loja → Clube & Compras.",
        requireParentalPin = requireParentalPin,
        confirmLabel = "Assinar Clube",
        onDismiss = onDismiss,
        onConfirm = onConfirm
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaidPostPromotionDialog(
    post: Post,
    config: PaidEconomyConfig,
    requireParentalPin: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (label: String, objective: String, accountType: String, durationHours: Int, pin: String?) -> Unit
) {
    val labels = listOf("Destaque", "Empresa", "Criador", "Novidade")
    val objectives = listOf("Mais alcance no feed", "Visitas ao perfil", "Lançamento")
    val durations = listOf(
        24 to ("24h · " + MonetizationFormatting.formatCentsBrl(config.promotePost24hPriceCents)),
        72 to ("3 dias · " + MonetizationFormatting.formatCentsBrl(config.promotePost72hPriceCents)),
        168 to ("7 dias · " + MonetizationFormatting.formatCentsBrl(config.promotePost7dPriceCents))
    )
    var selectedLabel by remember { mutableStateOf("Destaque") }
    var selectedObjective by remember { mutableStateOf(objectives.first()) }
    var accountType by remember { mutableStateOf("USER") }
    var selectedHours by remember { mutableIntStateOf(72) }
    var pin by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MzNavyCard,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        icon = { Icon(Icons.Rounded.Campaign, null, tint = MzNeonBlue) },
        title = { Text("Impulsionar publicação", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Para usuários e empresas. Sujeito à revisão da equipe Zuppy antes de ser exibido como destaque (sem promessa de alcance garantido).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MzMuted
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = accountType == "USER",
                        onClick = { accountType = "USER" },
                        label = { Text("Usuário") }
                    )
                    FilterChip(
                        selected = accountType == "BUSINESS",
                        onClick = { accountType = "BUSINESS" },
                        label = { Text("Empresa") }
                    )
                }
                Text("Rótulo", style = MaterialTheme.typography.labelMedium, color = MzMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    labels.forEach { l ->
                        FilterChip(selected = selectedLabel == l, onClick = { selectedLabel = l }, label = { Text(l) })
                    }
                }
                Text("Objetivo", style = MaterialTheme.typography.labelMedium, color = MzMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    objectives.forEach { o ->
                        FilterChip(selected = selectedObjective == o, onClick = { selectedObjective = o }, label = { Text(o) })
                    }
                }
                Text("Duração e preço transparente", style = MaterialTheme.typography.labelMedium, color = MzMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    durations.forEach { (h, text) ->
                        FilterChip(selected = selectedHours == h, onClick = { selectedHours = h }, label = { Text(text) })
                    }
                }
                if (requireParentalPin) {
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { pin = it.filter(Char::isDigit).take(4) },
                        label = { Text("PIN Parental (4 dígitos)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        colors = mzFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedLabel, selectedObjective, accountType, selectedHours, pin.takeIf { requireParentalPin }) },
                enabled = !requireParentalPin || pin.length == 4,
                colors = ButtonDefaults.buttonColors(containerColor = MzPink, contentColor = Color.White),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Enviar pedido", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancelar", color = MzMuted)
            }
        }
    )
}

@Composable
fun ReceiptDetailDialog(
    receipt: PurchaseReceipt,
    onDismiss: () -> Unit,
    onRequestRefund: (String) -> Unit
) {
    val fmt = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR")) }
    var refundReason by remember { mutableStateOf("") }
    var showRefundField by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MzNavyCard,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        icon = { Icon(Icons.Rounded.ReceiptLong, null, tint = MzNeonBlue) },
        title = { Text("Recibo de compra", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Item: ${receipt.itemTitle}", fontWeight = FontWeight.Bold, color = Color.White)
                Text("Tipo: ${PaidFormatting.itemTypeLabel(receipt.itemType)}", style = MaterialTheme.typography.bodySmall, color = MzMuted)
                Text("Valor: ${MonetizationFormatting.formatCentsBrl(receipt.amountCents)}", color = MzEmerald, fontWeight = FontWeight.Bold)
                Text("Renovação: ${receipt.renewalInfo}", style = MaterialTheme.typography.bodySmall, color = MzMuted)
                Text("Taxa Zuppy: ${MonetizationFormatting.formatCentsBrl(receipt.zuppyFeeCents)} · Repasse criador: ${MonetizationFormatting.formatCentsBrl(receipt.creatorNetCents)}", style = MaterialTheme.typography.labelSmall, color = MzMuted)
                receipt.createdAt?.toDate()?.let {
                    Text("Data: ${fmt.format(it)}", style = MaterialTheme.typography.labelSmall, color = MzMuted)
                }
                Text("Status: ${PaidFormatting.receiptStatusLabel(receipt.status)}", style = MaterialTheme.typography.bodySmall, color = MzNeonBlue)
                Text("Código: ${receipt.id.take(12)}", style = MaterialTheme.typography.labelSmall, color = MzMuted)
                if (receipt.adminNote.isNotBlank()) {
                    Text("Obs. Admin: ${receipt.adminNote}", style = MaterialTheme.typography.bodySmall, color = MzNeonBlue)
                }
                if (receipt.status == "COMPLETED" && showRefundField) {
                    Spacer(Modifier.height(4.dp))
                    OutlinedTextField(
                        value = refundReason,
                        onValueChange = { refundReason = it },
                        label = { Text("Motivo do reembolso") },
                        minLines = 2,
                        colors = mzFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            if (receipt.status == "COMPLETED") {
                Button(
                    onClick = {
                        if (!showRefundField) showRefundField = true
                        else if (refundReason.trim().length >= 5) onRequestRefund(refundReason.trim())
                    },
                    enabled = !showRefundField || refundReason.trim().length >= 5,
                    colors = ButtonDefaults.buttonColors(containerColor = MzPink, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(if (!showRefundField) "Solicitar reembolso" else "Enviar pedido")
                }
            } else {
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Fechar", color = MzNeonBlue)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Fechar", color = MzMuted)
            }
        }
    )
}
