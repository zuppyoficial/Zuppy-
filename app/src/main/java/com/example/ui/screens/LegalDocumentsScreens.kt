package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.R
import com.example.data.AcceptanceKind
import com.example.data.DataRequest
import com.example.data.DataRequestType
import com.example.data.DefaultLegalDocuments
import com.example.data.LegalAcceptance
import com.example.data.LegalDocId
import com.example.data.LegalDocument
import com.example.data.LegalPolicyRules
import com.example.ui.theme.ZuppyAmber
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyMint
import com.example.ui.theme.ZuppyStoryBrush
import com.example.ui.theme.ZuppyViolet

/**
 * Full-screen official reader for Termos de Uso and Política de Privacidade (LGPD).
 * Renders structured sections, highlights pending administrative fields, and shows real version metadata.
 */
@Composable
fun LegalDocumentScreen(
    document: LegalDocument,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPrivacy = document.effectiveId == LegalDocId.PRIVACY_POLICY.id
    val sections = remember(document.content) { splitDocumentIntoSections(document.content) }
    val pendingNoticeCount = remember(document.content) {
        Regex("\\[PENDENTE:[^\\]]+\\]").findAll(document.content).count()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(color = MaterialTheme.colorScheme.background, tonalElevation = 1.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("legal_doc_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back)
                    )
                }
                Icon(
                    imageVector = if (isPrivacy) Icons.Rounded.PrivacyTip else Icons.Rounded.Description,
                    contentDescription = null,
                    tint = if (isPrivacy) ZuppyMint else ZuppyCoral,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = document.title.ifBlank {
                        if (isPrivacy) "Política de Privacidade" else "Termos de Uso"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("legal_doc_content_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "doc_meta") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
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
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = (if (isPrivacy) ZuppyMint else ZuppyCoral).copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "Versão ${document.version} (#${document.versionNumber})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isPrivacy) ZuppyMint else ZuppyCoral,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            if (document.requiresReacceptance) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = ZuppyAmber.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "Exige aceite",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ZuppyAmber,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        if (document.summary.isNotBlank()) {
                            Text(
                                text = document.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        val publishedText = if (document.publishedAt != null) {
                            "Publicado em ${LegalPolicyRules.formatTimestampBr(document.publishedAt)}"
                        } else {
                            "Versão base do aplicativo · Aguardando confirmação institucional final"
                        }
                        Text(
                            text = publishedText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (document.changelog.isNotBlank()) {
                            Text(
                                text = "Alteração desta versão: ${document.changelog}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (pendingNoticeCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ZuppyAmber.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        Icons.Rounded.Warning,
                                        contentDescription = null,
                                        tint = ZuppyAmber,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Há $pendingNoticeCount campo(s) pendente(s) de preenchimento oficial (marcados como [PENDENTE: ...]). Nenhum dado empresarial ou e-mail foi inventado.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            items(sections.withIndex().toList(), key = { "sec_${it.index}" }) { (_, section) ->
                val (heading, body) = section
                val hasPending = body.contains("[PENDENTE:")
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (heading.isNotBlank()) {
                            Text(
                                text = heading,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isPrivacy) ZuppyMint else ZuppyCoral
                            )
                        }
                        Text(
                            text = body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (hasPending) {
                            Text(
                                text = "Atualize campos [PENDENTE: ...] em Painel Admin > Documentos e Políticas.",
                                style = MaterialTheme.typography.labelSmall,
                                color = ZuppyAmber
                            )
                        }
                    }
                }
            }

            item(key = "doc_footer_controller") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Identificação do Responsável",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Controlador: ${document.controllerName.ifBlank { DefaultLegalDocuments.PENDING_CONTROLLER_NAME }}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Documento: ${document.controllerDocument.ifBlank { DefaultLegalDocuments.PENDING_CONTROLLER_DOCUMENT }}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Endereço: ${document.controllerAddress.ifBlank { DefaultLegalDocuments.PENDING_CONTROLLER_ADDRESS }}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Contato administrativo: ${document.contactEmail.ifBlank { DefaultLegalDocuments.REAL_PRINCIPAL_CONTACT }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ZuppyMint
                        )
                        Text(
                            text = "Encarregado (DPO): ${document.dpoEmail.ifBlank { DefaultLegalDocuments.PENDING_DPO_EMAIL }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ZuppyAmber
                        )
                    }
                }
            }
        }
    }
}

private fun splitDocumentIntoSections(content: String): List<Pair<String, String>> {
    val lines = content.lines()
    val sections = mutableListOf<Pair<String, String>>()
    var currentHeading = ""
    val buffer = StringBuilder()
    val headingRegex = Regex("^\\d{1,2}\\.\\s+.+")

    fun flush() {
        val text = buffer.toString().trim()
        if (currentHeading.isNotBlank() || text.isNotBlank()) {
            sections.add(currentHeading to text)
        }
        buffer.clear()
    }

    lines.forEach { rawLine ->
        val line = rawLine.trimEnd()
        if (headingRegex.matches(line.trim())) {
            flush()
            currentHeading = line.trim()
        } else {
            if (buffer.isNotEmpty()) buffer.append('\n')
            buffer.append(line)
        }
    }
    flush()
    return sections
}

/**
 * Official institutional "Sobre o Zuppy" screen displaying logo, mascot, real version, features,
 * launch date, contact info, copyright, and shortcuts to legal docs.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutZuppyOfficialScreen(
    document: LegalDocument,
    connectedEmail: String,
    onBack: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(color = MaterialTheme.colorScheme.background, tonalElevation = 1.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("about_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back)
                    )
                }
                Icon(Icons.Rounded.Info, null, tint = ZuppyViolet, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sobre o Zuppy", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "about_hero") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Image(
                                    painter = painterResource(R.drawable.zuppy_app_icon_1797739265111),
                                    contentDescription = "Logotipo oficial do Zuppy",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                )
                                Text("Logotipo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .background(ZuppyStoryBrush)
                                        .padding(3.dp)
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.img_zuppy_mascot_1797739265829),
                                        contentDescription = "Mascote oficial do Zuppy",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                }
                                Text("Mascote", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Text(
                            text = document.appName.ifBlank { "Zuppy" },
                            style = MaterialTheme.typography.headlineLarge.copy(
                                brush = ZuppyStoryBrush,
                                fontWeight = FontWeight.ExtraBold
                            )
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ZuppyMint.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "Versão ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE}) · Doc v${document.version}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ZuppyMint,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = document.content.ifBlank { DefaultLegalDocuments.aboutZuppy.content },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            item(key = "about_features") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Funcionalidades oficiais",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DefaultLegalDocuments.appFeatures.forEach { feature ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = ZuppyMint,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(feature, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "about_info") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Informações institucionais", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        AboutInfoRow("Nome", document.appName.ifBlank { "Zuppy" })
                        AboutInfoRow("Versão do app", "${BuildConfig.VERSION_NAME} (Android)")
                        AboutInfoRow("Data de lançamento", document.launchDate.ifBlank { DefaultLegalDocuments.PENDING_LAUNCH_DATE })
                        AboutInfoRow("Contato administrativo", document.contactEmail.ifBlank { DefaultLegalDocuments.REAL_PRINCIPAL_CONTACT })
                        AboutInfoRow("Encarregado (DPO)", document.dpoEmail.ifBlank { DefaultLegalDocuments.PENDING_DPO_EMAIL })
                        AboutInfoRow("Responsável legal", document.controllerName.ifBlank { DefaultLegalDocuments.PENDING_CONTROLLER_NAME })
                        AboutInfoRow("Documento", document.controllerDocument.ifBlank { DefaultLegalDocuments.PENDING_CONTROLLER_DOCUMENT })
                        AboutInfoRow("Direitos autorais", document.copyrightText.ifBlank { DefaultLegalDocuments.aboutZuppy.copyrightText })
                        if (connectedEmail.isNotBlank()) {
                            AboutInfoRow("Conta conectada", connectedEmail)
                        }
                    }
                }
            }

            item(key = "about_legal_links") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenTerms,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Termos de Uso", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenPrivacy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Privacidade", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutInfoRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = if (value.contains("[PENDENTE:")) ZuppyAmber else MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * LGPD user rights & privacy request screen + audit of user's own accepted document versions.
 */
@Composable
fun LgpdDataRequestScreen(
    requestType: DataRequestType,
    acceptances: List<LegalAcceptance>,
    userRequests: List<DataRequest>,
    privacyDoc: LegalDocument,
    onBack: () -> Unit,
    onSubmitRequest: (DataRequestType, String, () -> Unit) -> Unit
) {
    var details by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    val myRequestsOfType = userRequests.filter { it.requestType == requestType.key }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(color = MaterialTheme.colorScheme.background, tonalElevation = 1.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.cd_back))
                }
                Icon(
                    imageVector = if (requestType == DataRequestType.PRIVACY_CONTACT) Icons.Rounded.MailOutline else Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = if (requestType == DataRequestType.DELETE_ACCOUNT) MaterialTheme.colorScheme.error else ZuppyMint,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(requestType.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "lgpd_form") {
                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(requestType.description, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "Canal administrativo: ${privacyDoc.contactEmail.ifBlank { DefaultLegalDocuments.REAL_PRINCIPAL_CONTACT }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ZuppyMint
                        )
                        Text(
                            text = "Encarregado (DPO): ${privacyDoc.dpoEmail.ifBlank { DefaultLegalDocuments.PENDING_DPO_EMAIL }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ZuppyAmber
                        )
                        OutlinedTextField(
                            value = details,
                            onValueChange = { if (it.length <= 1000) details = it },
                            label = {
                                Text(
                                    when (requestType) {
                                        DataRequestType.ACCESS_DATA -> "Descreva quais dados deseja consultar"
                                        DataRequestType.CORRECT_DATA -> "Informe quais dados precisam ser corrigidos"
                                        DataRequestType.DELETE_ACCOUNT -> "Confirme o motivo ou observações da exclusão"
                                        DataRequestType.PRIVACY_CONTACT -> "Escreva sua dúvida ou solicitação"
                                    }
                                )
                            },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("lgpd_request_input")
                        )
                        Button(
                            onClick = {
                                submitting = true
                                onSubmitRequest(requestType, details) {
                                    submitting = false
                                    details = ""
                                }
                            },
                            enabled = !submitting && details.trim().length >= 10,
                            shape = RoundedCornerShape(14.dp),
                            colors = if (requestType == DataRequestType.DELETE_ACCOUNT) {
                                ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            } else {
                                ButtonDefaults.buttonColors()
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("lgpd_request_submit")
                        ) {
                            Text(if (submitting) "Registrando..." else "Enviar solicitação")
                        }
                    }
                }
            }

            if (acceptances.isNotEmpty()) {
                item(key = "lgpd_acceptances") {
                    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Seus registros de aceite", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            acceptances.take(8).forEach { acc ->
                                val kindLabel = AcceptanceKind.entries.firstOrNull { it.key == acc.kind }?.label ?: acc.kind
                                Text(
                                    text = "• $kindLabel (v${acc.version}) — ${LegalPolicyRules.formatTimestampBr(acc.acceptedAt)}" +
                                        if (acc.kind == AcceptanceKind.OPTIONAL_COMMUNICATIONS.key) {
                                            if (acc.optionalConsentGranted) " [Ativado]" else " [Não ativado]"
                                        } else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (myRequestsOfType.isNotEmpty()) {
                item(key = "lgpd_history_title") {
                    Text("Suas solicitações anteriores", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                items(myRequestsOfType, key = { it.id }) { req ->
                    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when (req.status) {
                                        "OPEN" -> "ABERTA"
                                        "IN_REVIEW" -> "EM ANÁLISE"
                                        "COMPLETED" -> "CONCLUÍDA"
                                        "REJECTED" -> "RECUSADA"
                                        else -> req.status
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = when (req.status) {
                                        "COMPLETED" -> ZuppyMint
                                        "REJECTED" -> MaterialTheme.colorScheme.error
                                        else -> ZuppyAmber
                                    }
                                )
                                Text(
                                    text = LegalPolicyRules.formatTimestampBr(req.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(req.details, style = MaterialTheme.typography.bodySmall)
                            if (req.responseNote.isNotBlank()) {
                                Text(
                                    text = "Resposta: ${req.responseNote}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ZuppyMint
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Mandatory re-acceptance modal displayed when the Principal Admin publishes a new document version
 * with requiresReacceptance = true.
 */
@Composable
fun LegalReacceptanceDialog(
    pendingDocuments: List<LegalDocument>,
    onOpenDocument: (LegalDocument) -> Unit,
    onAccept: (
        termsAccepted: Boolean,
        privacyAck: Boolean,
        optionalConsent: Boolean,
        onComplete: (Result<Unit>) -> Unit
    ) -> Unit,
    onSignOut: () -> Unit
) {
    val needsTerms = pendingDocuments.any { it.effectiveId == LegalDocId.TERMS_OF_USE.id }
    val needsPrivacy = pendingDocuments.any { it.effectiveId == LegalDocId.PRIVACY_POLICY.id }

    // Checkboxes ALWAYS start unchecked!
    var termsChecked by remember(pendingDocuments) { mutableStateOf(false) }
    var privacyChecked by remember(pendingDocuments) { mutableStateOf(false) }
    var optionalCommsChecked by remember(pendingDocuments) { mutableStateOf(false) }
    var isSubmitting by remember(pendingDocuments) { mutableStateOf(false) }
    var errorMessage by remember(pendingDocuments) { mutableStateOf<String?>(null) }

    val canContinue = !isSubmitting && (!needsTerms || termsChecked) && (!needsPrivacy || privacyChecked)

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false, usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .testTag("legal_reacceptance_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.Lock, null, tint = ZuppyCoral, modifier = Modifier.size(26.dp))
                    Text(
                        text = "Atualização dos Documentos",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "Os documentos oficiais do Zuppy foram atualizados e exigem sua leitura e nova aceitação para continuar usando o aplicativo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                pendingDocuments.forEach { doc ->
                    val isTerms = doc.effectiveId == LegalDocId.TERMS_OF_USE.id
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = if (isTerms) termsChecked else privacyChecked,
                                    enabled = !isSubmitting,
                                    onCheckedChange = {
                                        errorMessage = null
                                        if (isTerms) termsChecked = it else privacyChecked = it
                                    },
                                    modifier = Modifier.testTag(if (isTerms) "reaccept_terms_checkbox" else "reaccept_privacy_checkbox")
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isTerms) {
                                            "Li e aceito os Termos de Uso (v${doc.version})"
                                        } else {
                                            "Li e estou ciente da Política de Privacidade (v${doc.version})"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Ler documento completo",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ZuppyMint,
                                        textDecoration = TextDecoration.Underline,
                                        modifier = Modifier
                                            .clickable(enabled = !isSubmitting) { onOpenDocument(doc) }
                                            .padding(vertical = 2.dp)
                                            .testTag(if (isTerms) "reaccept_terms_link" else "reaccept_privacy_link")
                                    )
                                }
                            }
                            if (doc.changelog.isNotBlank()) {
                                Text(
                                    text = "Resumo: ${doc.changelog}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 12.dp, bottom = 4.dp)
                                )
                            }
                        }
                    }
                }

                // Separate optional consent (never pre-selected, independent of Privacy Policy acknowledgment)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = optionalCommsChecked,
                        enabled = !isSubmitting,
                        onCheckedChange = { optionalCommsChecked = it },
                        modifier = Modifier.testTag("reaccept_optional_checkbox")
                    )
                    Text(
                        text = "(Opcional) Aceito receber novidades e comunicações sobre o Zuppy.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                errorMessage?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        isSubmitting = true
                        errorMessage = null
                        onAccept(termsChecked, privacyChecked, optionalCommsChecked) { result ->
                            isSubmitting = false
                            result.onFailure { err ->
                                errorMessage = err.message ?: "Não foi possível registrar seu aceite. Tente novamente."
                            }
                        }
                    },
                    enabled = canContinue,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("reaccept_confirm_button")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Salvando...")
                    } else {
                        Text("Confirmar e continuar")
                    }
                }

                TextButton(
                    onClick = onSignOut,
                    enabled = !isSubmitting,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sair da conta")
                }
            }
        }
    }
}
