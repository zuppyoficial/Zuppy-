package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DataRequest
import com.example.data.DataRequestType
import com.example.data.LegalAcceptance
import com.example.data.LegalDocId
import com.example.data.LegalDocument
import com.example.data.LegalDocumentVersion
import com.example.data.LegalPolicyRules
import com.example.ui.theme.ZuppyAmber
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyMint
import com.example.ui.theme.ZuppyViolet

/**
 * Admin panel section: DOCUMENTOS E POLÍTICAS.
 * Only Principal Admins (SUPER_ADMIN) can edit and publish new versions.
 * Previous versions are never deleted and show acceptance counts per version.
 */
@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.adminLegalDocumentsTab(
    isPrincipalAdmin: Boolean,
    documents: Map<String, LegalDocument>,
    allAcceptances: List<LegalAcceptance>,
    selectedHistoryDocId: String,
    versionsHistory: List<LegalDocumentVersion>,
    dataRequests: List<DataRequest>,
    onSelectHistoryDoc: (String) -> Unit,
    onEditDocument: (LegalDocument) -> Unit,
    onPreviewDocument: (LegalDocument) -> Unit,
    onPreviewVersion: (LegalDocumentVersion) -> Unit,
    onRespondDataRequest: (DataRequest, String, String) -> Unit
) {
    item(key = "legal_header") {
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Description, null, tint = ZuppyCoral)
                    Text("DOCUMENTOS E POLÍTICAS", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = if (isPrincipalAdmin) {
                        "Edite Termos de Uso, Política de Privacidade (LGPD) e Sobre o Zuppy. Cada publicação gera nova versão numerada sem apagar versões anteriores."
                    } else {
                        "Somente o Administrador Principal pode publicar alterações em documentos oficiais. Você pode consultar o histórico abaixo."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    val orderedDocs = LegalDocId.entries.mapNotNull { documents[it.id] }
    items(orderedDocs, key = { "ldoc_${it.effectiveId}" }) { doc ->
        val countsByVersion = remember(allAcceptances, doc.effectiveId) {
            LegalPolicyRules.countUniqueUsersByVersion(allAcceptances, doc.effectiveId)
        }
        val currentVersionAccepts = countsByVersion[doc.version] ?: 0
        val totalUniqueUsers = allAcceptances
            .filter { it.docId == doc.effectiveId }
            .map { it.userId }
            .distinct()
            .size

        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(
                        imageVector = when (doc.effectiveId) {
                            LegalDocId.TERMS_OF_USE.id -> Icons.Rounded.Description
                            LegalDocId.PRIVACY_POLICY.id -> Icons.Rounded.PrivacyTip
                            else -> Icons.Rounded.Info
                        },
                        contentDescription = null,
                        tint = when (doc.effectiveId) {
                            LegalDocId.TERMS_OF_USE.id -> ZuppyCoral
                            LegalDocId.PRIVACY_POLICY.id -> ZuppyMint
                            else -> ZuppyViolet
                        }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(doc.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Versão ativa: v${doc.version} (#${doc.versionNumber}) · ${if (doc.requiresReacceptance) "Exige reaceite" else "Informativo"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (doc.requiresReacceptance) ZuppyAmber else ZuppyMint
                        )
                    }
                }

                if (doc.changelog.isNotBlank()) {
                    Text(
                        text = "Última alteração: ${doc.changelog}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (doc.effectiveId != LegalDocId.ABOUT_ZUPPY.id) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Aceites na v${doc.version}: $currentVersionAccepts usuário(s)",
                                style = MaterialTheme.typography.labelMedium,
                                color = ZuppyMint,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Total histórico: $totalUniqueUsers",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = { onPreviewDocument(doc) }) {
                        Text("Visualizar")
                    }
                    OutlinedButton(onClick = { onSelectHistoryDoc(doc.effectiveId) }) {
                        Icon(Icons.Rounded.History, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Versões")
                    }
                    if (isPrincipalAdmin) {
                        Button(
                            onClick = { onEditDocument(doc) },
                            modifier = Modifier.testTag("admin_edit_doc_${doc.effectiveId}")
                        ) {
                            Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Editar e publicar")
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.Lock, null, tint = ZuppyAmber, modifier = Modifier.size(16.dp))
                            Text("Restrito ao Principal", style = MaterialTheme.typography.labelSmall, color = ZuppyAmber)
                        }
                    }
                }
            }
        }
    }

    // Version history section (immutable archive)
    item(key = "legal_history_header") {
        val docName = LegalDocId.fromId(selectedHistoryDocId)?.defaultTitle ?: selectedHistoryDocId
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
            Text(
                text = "Histórico de Versões — $docName",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LegalDocId.entries.forEach { entry ->
                    FilterChip(
                        selected = selectedHistoryDocId == entry.id,
                        onClick = { onSelectHistoryDoc(entry.id) },
                        label = { Text(entry.defaultTitle) }
                    )
                }
            }
        }
    }

    val historyCounts = LegalPolicyRules.countUniqueUsersByVersion(allAcceptances, selectedHistoryDocId)
    if (versionsHistory.isEmpty()) {
        item(key = "legal_history_empty") {
            Text(
                text = "A versão atual (v${documents[selectedHistoryDocId]?.version ?: "1.0"}) é a versão inicial. Ao publicar uma nova versão, o arquivo imutável das versões anteriores aparecerá aqui.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        items(versionsHistory, key = { "ver_${it.docId}_${it.id}" }) { ver ->
            val acceptedCount = historyCounts[ver.version] ?: 0
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.History, null, tint = ZuppyViolet, modifier = Modifier.size(22.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "v${ver.version} (#${ver.versionNumber}) · ${ver.title}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${ver.changelog.ifBlank { "Versão arquivada" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${LegalPolicyRules.formatTimestampBr(ver.publishedAt)} · por ${ver.updatedByName.ifBlank { "Admin" }}" +
                                if (ver.docId != LegalDocId.ABOUT_ZUPPY.id) " · $acceptedCount aceite(s)" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = ZuppyMint
                        )
                    }
                    TextButton(onClick = { onPreviewVersion(ver) }) {
                        Text("Ler")
                    }
                }
            }
        }
    }

    // LGPD Data Requests Queue
    item(key = "lgpd_admin_header") {
        Row(
            modifier = Modifier.padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.Shield, null, tint = ZuppyMint, modifier = Modifier.size(20.dp))
            Text(
                text = "Solicitações LGPD (${dataRequests.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }

    if (dataRequests.isEmpty()) {
        item(key = "lgpd_admin_empty") {
            Text(
                text = "Nenhuma solicitação de acesso, correção ou exclusão de dados recebida até o momento.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        items(dataRequests, key = { "dreq_${it.id}" }) { req ->
            val typeInfo = DataRequestType.fromKey(req.requestType)
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(typeInfo.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = req.status,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (req.status == "COMPLETED") ZuppyMint else ZuppyAmber,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "${req.userName.ifBlank { "Usuário" }} · ${req.userEmail}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(req.details, style = MaterialTheme.typography.bodySmall)
                    if (req.responseNote.isNotBlank()) {
                        Text("Nota: ${req.responseNote}", style = MaterialTheme.typography.bodySmall, color = ZuppyMint)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onRespondDataRequest(req, "IN_REVIEW", "Solicitação recebida e em análise.") }) {
                            Text("Em análise")
                        }
                        Button(onClick = { onRespondDataRequest(req, "COMPLETED", "Solicitação atendida pela equipe responsável.") }) {
                            Text("Concluir")
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun EditLegalDocumentDialog(
    initialDoc: LegalDocument,
    onDismiss: () -> Unit,
    onPublish: (LegalDocument) -> Unit
) {
    val suggestedVersionNum = remember(initialDoc) { LegalPolicyRules.nextVersionNumber(initialDoc) }
    val suggestedVersionLabel = remember(initialDoc) {
        val parts = initialDoc.version.split(".")
        if (parts.size == 2 && parts[1].toIntOrNull() != null) {
            "${parts[0]}.${parts[1].toInt() + 1}"
        } else {
            "$suggestedVersionNum.0"
        }
    }

    var title by remember(initialDoc) { mutableStateOf(initialDoc.title) }
    var version by remember(initialDoc) { mutableStateOf(suggestedVersionLabel) }
    var summary by remember(initialDoc) { mutableStateOf(initialDoc.summary) }
    var content by remember(initialDoc) { mutableStateOf(initialDoc.content) }
    var changelog by remember(initialDoc) { mutableStateOf("") }
    var requiresReacceptance by remember(initialDoc) {
        mutableStateOf(initialDoc.effectiveId != LegalDocId.ABOUT_ZUPPY.id)
    }
    var launchDate by remember(initialDoc) { mutableStateOf(initialDoc.launchDate) }
    var contactEmail by remember(initialDoc) { mutableStateOf(initialDoc.contactEmail) }
    var dpoEmail by remember(initialDoc) { mutableStateOf(initialDoc.dpoEmail) }
    var controllerName by remember(initialDoc) { mutableStateOf(initialDoc.controllerName) }
    var controllerDoc by remember(initialDoc) { mutableStateOf(initialDoc.controllerDocument) }
    var controllerAddress by remember(initialDoc) { mutableStateOf(initialDoc.controllerAddress) }
    var copyrightText by remember(initialDoc) { mutableStateOf(initialDoc.copyrightText) }

    val canPublish = title.trim().length >= 2 &&
        version.trim().isNotEmpty() &&
        content.trim().length >= 10 &&
        changelog.trim().length >= 3

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Publish, null, tint = ZuppyCoral)
                Text("Publicar Nova Versão")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Versão anterior (v${initialDoc.version}) será mantida intacta no histórico imutável.",
                    style = MaterialTheme.typography.labelSmall,
                    color = ZuppyMint
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 120) title = it },
                    label = { Text("Título") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = version,
                    onValueChange = { if (it.length <= 20) version = it },
                    label = { Text("Nova versão (ex: 1.1, 2.0)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("legal_editor_version_input")
                )
                OutlinedTextField(
                    value = changelog,
                    onValueChange = { if (it.length <= 300) changelog = it },
                    label = { Text("Resumo da alteração (obrigatório)*") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("legal_editor_changelog_input")
                )
                if (initialDoc.effectiveId != LegalDocId.ABOUT_ZUPPY.id) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Exigir nova aceitação", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            Text(
                                "Solicita que usuários leiam e aceitem antes de continuar.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = requiresReacceptance,
                            onCheckedChange = { requiresReacceptance = it },
                            modifier = Modifier.testTag("legal_editor_reaccept_switch")
                        )
                    }
                }
                OutlinedTextField(
                    value = summary,
                    onValueChange = { if (it.length <= 400) summary = it },
                    label = { Text("Resumo curto") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { if (it.length <= 18000) content = it },
                    label = { Text("Texto completo do documento") },
                    minLines = 6,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth().testTag("legal_editor_content_input")
                )
                HorizontalDivider()
                Text("Dados institucionais e responsável", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = controllerName,
                    onValueChange = { controllerName = it },
                    label = { Text("Razão social / Responsável") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = controllerDoc,
                    onValueChange = { controllerDoc = it },
                    label = { Text("CNPJ / CPF") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = controllerAddress,
                    onValueChange = { controllerAddress = it },
                    label = { Text("Endereço") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contactEmail,
                    onValueChange = { contactEmail = it },
                    label = { Text("E-mail de contato") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dpoEmail,
                    onValueChange = { dpoEmail = it },
                    label = { Text("E-mail do Encarregado (DPO)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (initialDoc.effectiveId == LegalDocId.ABOUT_ZUPPY.id) {
                    OutlinedTextField(
                        value = launchDate,
                        onValueChange = { launchDate = it },
                        label = { Text("Data de lançamento") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = copyrightText,
                    onValueChange = { copyrightText = it },
                    label = { Text("Direitos autorais") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onPublish(
                        initialDoc.copy(
                            title = title,
                            version = version,
                            versionNumber = suggestedVersionNum,
                            summary = summary,
                            content = content,
                            changelog = changelog,
                            requiresReacceptance = requiresReacceptance,
                            launchDate = launchDate,
                            contactEmail = contactEmail,
                            dpoEmail = dpoEmail,
                            controllerName = controllerName,
                            controllerDocument = controllerDoc,
                            controllerAddress = controllerAddress,
                            copyrightText = copyrightText
                        )
                    )
                },
                enabled = canPublish,
                modifier = Modifier.testTag("legal_editor_publish_button")
            ) {
                Text("Publicar v$version")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
