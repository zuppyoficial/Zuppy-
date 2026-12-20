package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PlatformSettings
import com.example.data.ZuppyMediaCatalog
import com.example.data.formatFullDateTime
import com.example.ui.components.ZuppyMediaImage
import com.example.ui.components.ZuppyPillBadge

private val officialColorPresets = listOf(
    Triple("Azul Zuppy", "#1D9BF0", "#2563EB"),
    Triple("Azul Royal", "#2563EB", "#0EA5E9"),
    Triple("Preto & Azul", "#3B82F6", "#111827"),
    Triple("Ciano Tech", "#0284C7", "#38BDF8")
)

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.adminPlatformSettingsTab(
    currentSettings: PlatformSettings,
    isPrincipalAdmin: Boolean,
    onSaveSettings: (PlatformSettings) -> Unit,
    onOpenLegalDocs: () -> Unit
) {
    item {
        PlatformSettingsEditorCard(
            currentSettings = currentSettings,
            isPrincipalAdmin = isPrincipalAdmin,
            onSaveSettings = onSaveSettings,
            onOpenLegalDocs = onOpenLegalDocs
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlatformSettingsEditorCard(
    currentSettings: PlatformSettings,
    isPrincipalAdmin: Boolean,
    onSaveSettings: (PlatformSettings) -> Unit,
    onOpenLegalDocs: () -> Unit
) {
    var appName by remember(currentSettings) { mutableStateOf(currentSettings.appName) }
    var tagline by remember(currentSettings) { mutableStateOf(currentSettings.tagline) }
    var logoKey by remember(currentSettings) { mutableStateOf(currentSettings.logoKey) }
    var primaryHex by remember(currentSettings) { mutableStateOf(currentSettings.primaryColorHex) }
    var accentHex by remember(currentSettings) { mutableStateOf(currentSettings.accentColorHex) }
    var registrationsEnabled by remember(currentSettings) { mutableStateOf(currentSettings.registrationsEnabled) }
    var maintenanceMode by remember(currentSettings) { mutableStateOf(currentSettings.maintenanceMode) }
    var requireLegalAcceptance by remember(currentSettings) { mutableStateOf(currentSettings.requireLegalAcceptance) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Settings, null, tint = MaterialTheme.colorScheme.primary)
                        Text("Configurações da Plataforma", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    if (!isPrincipalAdmin) {
                        ZuppyPillBadge("Somente leitura", AdminStatusWarning.copy(alpha = 0.14f), AdminStatusWarning)
                    }
                }

                if (!isPrincipalAdmin) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Lock, null, tint = AdminStatusWarning, modifier = Modifier.size(16.dp))
                        Text(
                            "Apenas o Proprietário / Administrador Principal pode alterar as configurações globais.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedTextField(
                    value = appName,
                    onValueChange = { appName = it.take(40) },
                    label = { Text("Nome da rede social") },
                    enabled = isPrincipalAdmin,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tagline,
                    onValueChange = { tagline = it.take(140) },
                    label = { Text("Descrição / slogan oficial") },
                    enabled = isPrincipalAdmin,
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Logotipo oficial", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ZuppyMediaCatalog.presetChoices.forEach { (key, label) ->
                        val selected = logoKey == key
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier.clickable(enabled = isPrincipalAdmin) { logoKey = key }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ZuppyMediaImage(
                                    mediaKey = key,
                                    contentDescription = label,
                                    modifier = Modifier.size(28.dp).clip(CircleShape)
                                )
                                Text(label, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Palette, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text("Cores oficiais", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    officialColorPresets.forEach { (label, pHex, aHex) ->
                        FilterChip(
                            selected = primaryHex.equals(pHex, true) && accentHex.equals(aHex, true),
                            onClick = {
                                if (isPrincipalAdmin) {
                                    primaryHex = pHex
                                    accentHex = aHex
                                }
                            },
                            label = { Text(label) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(parseHexColorOrDefault(pHex, AdminPrimaryBlue))
                                        .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                                )
                            }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = primaryHex,
                        onValueChange = { primaryHex = it.take(9) },
                        label = { Text("Cor primária (Hex)") },
                        enabled = isPrincipalAdmin,
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = accentHex,
                        onValueChange = { accentHex = it.take(9) },
                        label = { Text("Cor secundária (Hex)") },
                        enabled = isPrincipalAdmin,
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text("Configurações gerais", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                SettingToggleRow(
                    title = "Permitir novos cadastros",
                    subtitle = "Habilita criação de novas contas no aplicativo",
                    checked = registrationsEnabled,
                    enabled = isPrincipalAdmin,
                    onCheckedChange = { registrationsEnabled = it }
                )
                SettingToggleRow(
                    title = "Modo manutenção",
                    subtitle = "Exibe aviso de manutenção na plataforma",
                    checked = maintenanceMode,
                    enabled = isPrincipalAdmin,
                    onCheckedChange = { maintenanceMode = it }
                )
                SettingToggleRow(
                    title = "Exigir aceite de termos atualizados",
                    subtitle = "Mantém o bloqueio até reaceitação de documentos legais",
                    checked = requireLegalAcceptance,
                    enabled = isPrincipalAdmin,
                    onCheckedChange = { requireLegalAcceptance = it }
                )

                if (currentSettings.updatedByName.isNotBlank()) {
                    Text(
                        text = "Última atualização: ${currentSettings.updatedByName} · ${formatFullDateTime(currentSettings.updatedAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (isPrincipalAdmin) {
                    Button(
                        onClick = {
                            onSaveSettings(
                                currentSettings.copy(
                                    appName = appName.trim().ifBlank { "Zuppy" },
                                    tagline = tagline.trim(),
                                    logoKey = logoKey,
                                    primaryColorHex = primaryHex.trim(),
                                    accentColorHex = accentHex.trim(),
                                    registrationsEnabled = registrationsEnabled,
                                    maintenanceMode = maintenanceMode,
                                    requireLegalAcceptance = requireLegalAcceptance
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Save, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Salvar configurações no servidor")
                    }
                }
            }
        }

        // Legal documents quick links
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Gavel, null, tint = MaterialTheme.colorScheme.primary)
                    Text("Documentos Jurídicos e Regras da Comunidade", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Text(
                    "Gerencie Termos de Uso, Política de Privacidade (LGPD), Regras da Comunidade e versões publicadas diretamente no editor oficial.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(onClick = onOpenLegalDocs, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Description, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Abrir Documentos e Políticas")
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}
