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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Pix
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.example.data.CreatorPayoutAccount
import com.example.data.MonetizationConfig
import com.example.data.MonetizationFormatting

internal val MzNavyDeep = Color(0xFF0B1026)
internal val MzNavyCard = Color(0xFF131A3A)
internal val MzNavyElevated = Color(0xFF1B244F)
internal val MzPink = Color(0xFFFF2E7E)
internal val MzViolet = Color(0xFF7C3AED)
internal val MzNeonBlue = Color(0xFF00D4FF)
internal val MzEmerald = Color(0xFF10B981)
internal val MzAmber = Color(0xFFF59E0B)
internal val MzMuted = Color(0xFFA8B3CF)

@Composable
internal fun mzFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedBorderColor = MzNeonBlue,
    unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
    focusedLabelColor = MzNeonBlue,
    unfocusedLabelColor = MzMuted,
    cursorColor = MzNeonBlue,
    focusedContainerColor = MzNavyElevated,
    unfocusedContainerColor = MzNavyElevated
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PayoutAccountDialog(
    existing: CreatorPayoutAccount?,
    onDismiss: () -> Unit,
    onSave: (
        holderName: String,
        pixType: String,
        pixValue: String,
        bankName: String,
        bankBranch: String,
        bankAccountLast4: String,
        cpfLast4: String,
        identityConfirmed: Boolean
    ) -> Unit
) {
    val types = listOf("CPF" to "CPF", "CNPJ" to "CNPJ", "EMAIL" to "E-mail", "PHONE" to "Telefone", "RANDOM" to "Aleatória", "BANK" to "Banco")
    var holderName by remember { mutableStateOf(existing?.accountHolderName.orEmpty()) }
    var pixType by remember { mutableStateOf(existing?.pixKeyType ?: "CPF") }
    var pixValue by remember { mutableStateOf("") }
    var bankName by remember { mutableStateOf(existing?.bankName.orEmpty()) }
    var bankBranch by remember { mutableStateOf(existing?.bankBranch.orEmpty()) }
    var bankAccountLast4 by remember { mutableStateOf(existing?.bankAccountLast4.orEmpty()) }
    var cpfLast4 by remember { mutableStateOf(existing?.cpfLast4.orEmpty()) }
    var identityConfirmed by remember { mutableStateOf(existing?.identityConfirmed ?: false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MzNavyCard,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        icon = { Icon(Icons.Rounded.Pix, contentDescription = null, tint = MzNeonBlue) },
        title = {
            Text(
                text = if (existing == null) "Cadastrar Pix / Conta" else "Atualizar recebimento",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Seus dados ficam armazenados em cofre privado e sempre aparecem mascarados. A conta deve pertencer ao titular verificado.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MzMuted
                )
                OutlinedTextField(
                    value = holderName,
                    onValueChange = { holderName = it; errorMsg = null },
                    label = { Text("Nome completo do titular") },
                    singleLine = true,
                    colors = mzFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Tipo de recebimento", style = MaterialTheme.typography.labelMedium, color = MzMuted)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    types.forEach { (key, label) ->
                        FilterChip(
                            selected = pixType == key,
                            onClick = { pixType = key; errorMsg = null },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MzViolet,
                                selectedLabelColor = Color.White,
                                containerColor = MzNavyElevated,
                                labelColor = MzMuted
                            )
                        )
                    }
                }
                if (pixType == "BANK") {
                    OutlinedTextField(
                        value = bankName,
                        onValueChange = { bankName = it; errorMsg = null },
                        label = { Text("Nome do banco") },
                        singleLine = true,
                        colors = mzFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = bankBranch,
                            onValueChange = { bankBranch = it.filter(Char::isDigit).take(8) },
                            label = { Text("Agência") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = mzFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = bankAccountLast4,
                            onValueChange = { bankAccountLast4 = it.filter(Char::isDigit).take(4) },
                            label = { Text("4 últimos díg.") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = mzFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = pixValue,
                        onValueChange = { pixValue = it; errorMsg = null },
                        label = {
                            Text(
                                if (existing != null && existing.pixKeyType == pixType)
                                    "Nova chave Pix (atual: ${existing.pixKeyMasked})"
                                else "Chave Pix"
                            )
                        },
                        singleLine = true,
                        colors = mzFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("monetization_pix_input")
                    )
                }
                OutlinedTextField(
                    value = cpfLast4,
                    onValueChange = { cpfLast4 = it.filter(Char::isDigit).take(4) },
                    label = { Text("Últimos 4 dígitos do CPF (identidade)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = mzFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = identityConfirmed,
                        onCheckedChange = { identityConfirmed = it; errorMsg = null },
                        colors = CheckboxDefaults.colors(checkedColor = MzPink, uncheckedColor = MzMuted)
                    )
                    Text(
                        text = "Confirmo que esta conta pertence à minha identidade verificada.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White
                    )
                }
                errorMsg?.let {
                    Text(it, color = MzPink, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val effectiveKey = pixValue.trim().ifBlank {
                        if (existing != null && existing.pixKeyType == pixType) existing.pixKeyValue else ""
                    }
                    when {
                        holderName.trim().length < 3 -> errorMsg = "Informe o nome completo do titular."
                        pixType != "BANK" && effectiveKey.isBlank() -> errorMsg = "Informe sua chave Pix."
                        pixType == "BANK" && (bankName.isBlank() || bankAccountLast4.length < 4) ->
                            errorMsg = "Informe o banco e os 4 últimos dígitos da conta."
                        cpfLast4.length < 4 -> errorMsg = "Informe os 4 últimos dígitos do CPF para validação."
                        !identityConfirmed -> errorMsg = "Marque a confirmação de identidade."
                        else -> onSave(
                            holderName.trim(),
                            pixType,
                            effectiveKey,
                            bankName.trim(),
                            bankBranch.trim(),
                            bankAccountLast4.trim(),
                            cpfLast4.trim(),
                            true
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MzPink, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("monetization_save_payout_button")
            ) {
                Text("Salvar com segurança", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancelar", color = MzMuted)
            }
        }
    )
}

@Composable
internal fun WithdrawalRequestDialog(
    availableBalanceCents: Long,
    maskedPayoutHint: String,
    config: MonetizationConfig,
    onDismiss: () -> Unit,
    onRequest: (Long) -> Unit
) {
    var rawAmount by remember {
        mutableStateOf(
            if (availableBalanceCents >= config.minWithdrawalCents) {
                String.format(java.util.Locale.US, "%.2f", availableBalanceCents / 100.0).replace('.', ',')
            } else {
                ""
            }
        )
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MzNavyCard,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        icon = { Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = MzEmerald) },
        title = { Text("Solicitar saque", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Saldo disponível: ${MonetizationFormatting.formatCentsBrl(availableBalanceCents)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MzEmerald,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Destino: $maskedPayoutHint\nSaque mínimo: ${MonetizationFormatting.formatCentsBrl(config.minWithdrawalCents)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MzMuted
                )
                OutlinedTextField(
                    value = rawAmount,
                    onValueChange = { rawAmount = it; errorMsg = null },
                    label = { Text("Valor em R$ (ex.: 50,00)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = mzFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("monetization_withdraw_amount_input")
                )
                Text(
                    text = "Todo saque passa por auditoria antifraude antes do pagamento. Não há prazo fixo nem garantia de ganhos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MzMuted
                )
                errorMsg?.let {
                    Text(it, color = MzPink, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val normalized = rawAmount.trim().replace("R$", "").replace(" ", "").replace(",", ".")
                    val parsed = normalized.toDoubleOrNull()
                    val cents = parsed?.let { Math.round(it * 100.0) } ?: -1L
                    when {
                        cents <= 0L -> errorMsg = "Informe um valor válido."
                        cents < config.minWithdrawalCents -> errorMsg =
                            "Saque mínimo de ${MonetizationFormatting.formatCentsBrl(config.minWithdrawalCents)}."
                        cents > availableBalanceCents -> errorMsg = "Valor maior que o saldo disponível."
                        else -> onRequest(cents)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MzEmerald, contentColor = Color.Black),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("monetization_confirm_withdraw_button")
            ) {
                Text("Confirmar saque", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancelar", color = MzMuted)
            }
        }
    )
}
