package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.SwitchAccount
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.ModerationAppeal
import com.example.data.UserProfile
import com.example.data.appealActionTypeLabel
import com.example.data.appealStatusLabel
import com.example.data.formatFullDateTime
import com.example.ui.components.ZuppyPillBadge
import com.example.ui.theme.ZuppyAmber
import com.example.ui.theme.ZuppyDanger
import com.example.ui.theme.ZuppyMint

@Composable
fun AccountRestrictedScreen(
    profile: UserProfile,
    appeals: List<ModerationAppeal>,
    onSubmitAppeal: (String, (Result<Unit>) -> Unit) -> Unit,
    onSwitchAccount: () -> Unit,
    onSignOut: () -> Unit
) {
    val isBanned = profile.banned
    val accentColor = if (isBanned) ZuppyDanger else ZuppyAmber
    val reasonText = (if (isBanned) profile.banReason else profile.suspendReason)
        .ifBlank { if (isBanned) profile.suspendReason else "" }
        .ifBlank { "Violação das diretrizes da comunidade Zuppy." }

    val latestAppeal = appeals.firstOrNull()
    val hasPendingAppeal = appeals.any { it.status == "PENDING" }

    var message by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }
    var submittedSuccess by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Status icon header
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isBanned) Icons.Rounded.Block else Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(40.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ZuppyPillBadge(
                    label = if (isBanned) "CONTA BANIDA" else "CONTA SUSPENSA",
                    containerColor = accentColor.copy(alpha = 0.16f),
                    contentColor = accentColor
                )
                Text(
                    text = if (isBanned) "Sua conta foi banida" else "Sua conta foi suspensa",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "@${profile.handle} · ${profile.displayName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            // Reason Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Gavel,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Motivo informado pela moderação",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = reasonText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (isBanned && profile.bannedAt != null) {
                        Text(
                            text = "Registrado em ${formatFullDateTime(profile.bannedAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (!isBanned && profile.suspendedUntil != null) {
                        Text(
                            text = "Prazo da suspensão: até ${formatFullDateTime(profile.suspendedUntil)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = ZuppyAmber,
                            modifier = Modifier.testTag("restricted_suspended_until")
                        )
                    } else if (!isBanned) {
                        Text(
                            text = "Prazo da suspensão: indeterminado",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (profile.warningsCount > 0L || profile.lastWarningReason.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ZuppyAmber.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Advertências registradas: ${profile.warningsCount.coerceAtLeast(1L)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ZuppyAmber
                                )
                                if (profile.lastWarningReason.isNotBlank()) {
                                    Text(
                                        text = "Último aviso: ${profile.lastWarningReason}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    Text(
                        text = "Enquanto a restrição estiver ativa, você não poderá publicar, comentar, curtir ou enviar mensagens.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Latest appeal status card
            if (latestAppeal != null) {
                val stColor = when (latestAppeal.status) {
                    "APPROVED" -> ZuppyMint
                    "REJECTED" -> ZuppyDanger
                    else -> ZuppyAmber
                }
                val stIcon = when (latestAppeal.status) {
                    "APPROVED" -> Icons.Rounded.CheckCircle
                    "REJECTED" -> Icons.Rounded.Block
                    else -> Icons.Rounded.HourglassTop
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, stColor.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("restricted_latest_appeal_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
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
                                Icon(stIcon, null, tint = stColor, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Sua última apelação (${appealActionTypeLabel(latestAppeal.actionType)})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            ZuppyPillBadge(
                                label = appealStatusLabel(latestAppeal.status),
                                containerColor = stColor.copy(alpha = 0.15f),
                                contentColor = stColor
                            )
                        }
                        Text(
                            text = latestAppeal.appealMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (latestAppeal.adminResponse.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = stColor.copy(alpha = 0.10f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Resposta da moderação",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = stColor
                                    )
                                    Text(
                                        text = latestAppeal.adminResponse,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        if (latestAppeal.status == "PENDING") {
                            Text(
                                text = "Sua contestação está na fila da equipe administrativa. Você receberá uma resposta assim que for analisada.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Appeal submission form (available when no appeal is currently pending)
            if (!hasPendingAppeal) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Fazer apelação",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Discorda do motivo informado? Explique claramente o que aconteceu e por que sua conta deve ser reativada.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = message,
                            onValueChange = {
                                message = it.take(1000)
                                formError = null
                                submittedSuccess = false
                            },
                            label = { Text("Sua defesa / contestação") },
                            placeholder = { Text("Conte por que você discorda da suspensão ou banimento...") },
                            minLines = 4,
                            maxLines = 7,
                            isError = formError != null,
                            supportingText = {
                                val err = formError
                                if (err != null) {
                                    Text(err)
                                } else {
                                    Text("${message.trim().length}/1000 caracteres (mín. 10)")
                                }
                            },
                            enabled = !isSubmitting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("appeal_message_input")
                        )
                        if (submittedSuccess) {
                            Text(
                                text = "Apelação enviada com sucesso! Aguarde a análise da moderação.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ZuppyMint,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Button(
                            onClick = {
                                val clean = message.trim()
                                if (clean.length < 10) {
                                    formError = "Explique sua apelação com pelo menos 10 caracteres."
                                    return@Button
                                }
                                isSubmitting = true
                                formError = null
                                onSubmitAppeal(clean) { result ->
                                    isSubmitting = false
                                    result
                                        .onSuccess {
                                            message = ""
                                            submittedSuccess = true
                                        }
                                        .onFailure { err ->
                                            formError = err.message ?: "Erro ao enviar apelação. Tente novamente."
                                        }
                                }
                            },
                            enabled = !isSubmitting,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("submit_appeal_button")
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Enviando...")
                            } else {
                                Icon(Icons.AutoMirrored.Rounded.Send, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Enviar apelação")
                            }
                        }
                    }
                }
            }

            // Account switch / Sign out actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onSwitchAccount,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("restricted_switch_account_button")
                ) {
                    Icon(Icons.Rounded.SwitchAccount, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Trocar conta")
                }
                TextButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("restricted_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, null, modifier = Modifier.size(18.dp), tint = ZuppyDanger)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sair", color = ZuppyDanger)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
