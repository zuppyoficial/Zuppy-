package com.example.ui.screens

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.UiState
import com.example.data.VerificationBadgeType
import com.example.data.VerificationCatalog
import com.example.data.VerificationEvidenceDraft
import com.example.data.VerificationRequest
import com.example.data.VerificationValidation
import com.example.data.formatRelativeTime
import com.example.ui.ZuppyViewModel
import com.example.ui.components.BadgeMeaningDialog
import com.example.ui.components.BadgeTypePill
import com.example.ui.components.BadgeTypesShowcaseCard
import com.example.ui.components.ZuppyPillBadge
import com.example.ui.components.badgeColorFor
import com.example.ui.components.badgeIconFor
import com.example.ui.theme.ZuppyAmber
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyMint
import com.example.ui.theme.ZuppyViolet

private fun readEvidenceFromUri(context: Context, uri: Uri): Result<VerificationEvidenceDraft> = runCatching {
    val resolver = context.contentResolver
    val mimeType = resolver.getType(uri).orEmpty().ifBlank { "application/octet-stream" }
    var fileName = "documento"
    var reportedSize = -1L
    resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
        if (c.moveToFirst()) {
            val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
            if (nameIdx >= 0) fileName = c.getString(nameIdx) ?: fileName
            if (sizeIdx >= 0 && !c.isNull(sizeIdx)) reportedSize = c.getLong(sizeIdx)
        }
    }
    if (reportedSize > VerificationCatalog.MAX_EVIDENCE_SIZE_BYTES) {
        throw IllegalArgumentException("O arquivo deve ter no máximo 200 KB (minimização LGPD).")
    }
    val maxBytes = VerificationCatalog.MAX_EVIDENCE_SIZE_BYTES.toInt()
    val bytes = resolver.openInputStream(uri)?.use { input ->
        val buffer = java.io.ByteArrayOutputStream()
        val chunk = ByteArray(8192)
        var total = 0
        while (true) {
            val read = input.read(chunk)
            if (read <= 0) break
            total += read
            if (total > maxBytes) {
                throw IllegalArgumentException("O arquivo deve ter no máximo 200 KB (minimização LGPD).")
            }
            buffer.write(chunk, 0, read)
        }
        buffer.toByteArray()
    } ?: throw IllegalStateException("Não foi possível ler o arquivo selecionado.")
    val actualSize = if (reportedSize > 0L) reportedSize else bytes.size.toLong()
    VerificationValidation.validateEvidenceMetadata(fileName, mimeType, actualSize).getOrThrow()
    val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
    if (encoded.length > VerificationCatalog.MAX_EVIDENCE_BASE64_LEN) {
        throw IllegalArgumentException("O arquivo codificado excede o limite seguro.")
    }
    VerificationEvidenceDraft(
        fileName = fileName.take(120),
        mimeType = mimeType,
        sizeBytes = bytes.size.toLong(),
        dataBase64 = encoded
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VerificationStationScreen(
    viewModel: ZuppyViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val postsState by viewModel.feedPostsState.collectAsStateWithLifecycle()
    val myRequestsState by viewModel.myVerificationRequestsState.collectAsStateWithLifecycle()

    val users = (usersState as? UiState.Success)?.data.orEmpty()
    val profile = users.firstOrNull { it.uid == viewModel.currentUserId } ?: viewModel.currentProfile
    val activeBadge = profile.activeBadgeType()
    val userPostsCount = (postsState as? UiState.Success)?.data.orEmpty()
        .count { it.authorId == viewModel.currentUserId }
    val myRequests = (myRequestsState as? UiState.Success)?.data.orEmpty()
    val hasPending = myRequests.any { it.status == "PENDING" }
    val needsInfoRequest = myRequests.firstOrNull { it.status == "NEEDS_INFO" }

    var fullName by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var selectedBadgeType by remember { mutableStateOf(VerificationBadgeType.VERIFIED) }
    var selectedCategory by remember { mutableStateOf("CRIADOR") }
    var contactPhone by remember { mutableStateOf("") }
    var officialLinksRaw by remember { mutableStateOf("") }
    var justification by remember { mutableStateOf("") }
    var attachedEvidence by remember { mutableStateOf<VerificationEvidenceDraft?>(null) }
    var formError by remember { mutableStateOf<String?>(null) }
    var infoDialogBadge by remember { mutableStateOf<VerificationBadgeType?>(null) }

    // For NEEDS_INFO resubmission
    var responseText by remember(needsInfoRequest?.id) { mutableStateOf("") }
    var responsePhone by remember(needsInfoRequest?.id) { mutableStateOf(needsInfoRequest?.contactPhone.orEmpty()) }
    var responseLinks by remember(needsInfoRequest?.id) { mutableStateOf(needsInfoRequest?.officialLinks?.joinToString("\n").orEmpty()) }
    var responseEvidence by remember(needsInfoRequest?.id) { mutableStateOf<VerificationEvidenceDraft?>(null) }
    var responseError by remember(needsInfoRequest?.id) { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()

    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) { readEvidenceFromUri(context, uri) }
                result
                    .onSuccess {
                        attachedEvidence = it
                        formError = null
                    }
                    .onFailure {
                        formError = it.message ?: "Não foi possível anexar o documento."
                    }
            }
        }
    }

    val responseDocPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) { readEvidenceFromUri(context, uri) }
                result
                    .onSuccess {
                        responseEvidence = it
                        responseError = null
                    }
                    .onFailure {
                        responseError = it.message ?: "Não foi possível anexar o documento."
                    }
            }
        }
    }

    infoDialogBadge?.let { type ->
        BadgeMeaningDialog(
            badgeType = type,
            ownerName = if (activeBadge == type) profile.displayName else null,
            onDismiss = { infoDialogBadge = null }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("verification_back_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.cd_back))
            }
            Icon(
                imageVector = if (activeBadge != null) badgeIconFor(activeBadge) else Icons.Rounded.Verified,
                contentDescription = null,
                tint = if (activeBadge != null) badgeColorFor(activeBadge) else ZuppyMint,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.verification_station_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Status Card
            item(key = "hero_status") {
                val (badgeTitle, badgeDesc, accent) = when {
                    activeBadge != null -> Triple(
                        "${activeBadge.title} Ativo",
                        "${activeBadge.meaning} Visível no perfil, feed, comentários e Reels.",
                        badgeColorFor(activeBadge)
                    )
                    needsInfoRequest != null -> Triple(
                        "Informações Adicionais Solicitadas",
                        "A equipe administrativa pediu dados complementares para concluir sua análise.",
                        ZuppyCoral
                    )
                    hasPending -> Triple(
                        "Solicitação em Análise Manual",
                        "A equipe autorizada está analisando seu pedido com base nos critérios de autenticidade e segurança.",
                        ZuppyAmber
                    )
                    else -> Triple(
                        "Solicite seu Selo do Zuppy",
                        "Nenhuma conta é aprovada automaticamente. Todos os pedidos passam por análise manual segura.",
                        ZuppyViolet
                    )
                }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(accent.copy(alpha = 0.22f), Color.Transparent)
                                )
                            )
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when {
                                        activeBadge != null -> badgeIconFor(activeBadge)
                                        needsInfoRequest != null -> Icons.Rounded.Warning
                                        hasPending -> Icons.Rounded.HourglassTop
                                        else -> Icons.Rounded.Verified
                                    },
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(badgeTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = badgeDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (activeBadge != null) {
                            BadgeTypePill(
                                badgeType = activeBadge,
                                onClick = { infoDialogBadge = activeBadge }
                            )
                        }
                    }
                }
            }

            // Three badge categories showcase
            item(key = "badge_types_showcase") {
                BadgeTypesShowcaseCard(modifier = Modifier.fillMaxWidth())
            }

            // Profile preparation + Real verification criteria
            item(key = "checklist") {
                val profileChecks = listOf(
                    "Conta Google autenticada" to true,
                    "Foto de perfil definida" to profile.avatarKey.isNotBlank(),
                    "Biografia preenchida" to profile.bio.isNotBlank(),
                    "Ao menos 1 publicação no feed" to (userPostsCount > 0)
                )
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Critérios de Verificação", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                        // Explicit warning: profile completion != proof of identity
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ZuppyAmber.copy(alpha = 0.12f)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Rounded.Info, null, tint = ZuppyAmber, modifier = Modifier.size(18.dp))
                                Text(
                                    text = VerificationCatalog.PROFILE_COMPLETION_DISCLAIMER,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Text(
                            text = "Preparo básico do perfil",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        profileChecks.forEach { (label, completed) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (completed) ZuppyMint else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (completed) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Text(
                            text = "Análise obrigatória da equipe (7 critérios)",
                            style = MaterialTheme.typography.labelLarge,
                            color = ZuppyMint
                        )
                        VerificationCatalog.analysisCriteria.forEach { criterion ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Security,
                                    contentDescription = null,
                                    tint = ZuppyViolet,
                                    modifier = Modifier.padding(top = 2.dp).size(16.dp)
                                )
                                Column {
                                    Text(
                                        text = criterion.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = criterion.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // NEEDS_INFO response form
            if (needsInfoRequest != null && activeBadge == null) {
                item(key = "needs_info_form") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ZuppyCoral.copy(alpha = 0.5f), MaterialTheme.shapes.large)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Responder pedido de informações",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = ZuppyCoral
                            )
                            Text(
                                text = needsInfoRequest.additionalInfoRequested.ifBlank { needsInfoRequest.decisionReason },
                                style = MaterialTheme.typography.bodyMedium
                            )
                            OutlinedTextField(
                                value = responseText,
                                onValueChange = { if (it.length <= 600) responseText = it },
                                label = { Text("Informações adicionais") },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth().testTag("verification_response_input")
                            )
                            OutlinedTextField(
                                value = responsePhone,
                                onValueChange = { if (it.length <= 24) responsePhone = it },
                                label = { Text("Telefone de contato (opcional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = responseLinks,
                                onValueChange = { responseLinks = it },
                                label = { Text("Links oficiais (1 por linha)") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        responseDocPicker.launch(
                                            arrayOf("image/jpeg", "image/png", "image/webp", "application/pdf")
                                        )
                                    }
                                ) {
                                    Icon(Icons.Rounded.AttachFile, null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (responseEvidence != null) "Trocar anexo" else "Anexar documento")
                                }
                                responseEvidence?.let { ev ->
                                    Text(
                                        text = ev.fileName,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            if (responseError != null) {
                                Text(responseError.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                            }
                            Button(
                                onClick = {
                                    viewModel.resubmitVerificationInfo(
                                        request = needsInfoRequest,
                                        responseText = responseText,
                                        contactPhone = responsePhone,
                                        rawLinks = responseLinks,
                                        evidence = responseEvidence
                                    ) {
                                        responseText = ""
                                        responseEvidence = null
                                        responseError = null
                                    }
                                },
                                enabled = responseText.trim().length >= 5,
                                colors = ButtonDefaults.buttonColors(containerColor = ZuppyMint, contentColor = Color.Black),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("Reenviar para análise", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // New Request Submission Form
            if (activeBadge == null && !hasPending && needsInfoRequest == null) {
                item(key = "request_form") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Formulário de Solicitação",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )

                            OutlinedTextField(
                                value = fullName,
                                onValueChange = { if (it.length <= 80) fullName = it },
                                label = { Text("Nome completo *") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("verification_fullname_input")
                            )

                            OutlinedTextField(
                                value = "@${profile.handle}",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Nome de usuário (vinculado à conta)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text(
                                text = "Tipo de selo desejado *",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                VerificationBadgeType.entries.forEach { badge ->
                                    val selected = selectedBadgeType == badge
                                    val accent = badgeColorFor(badge)
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(
                                                width = if (selected) 1.5.dp else 0.dp,
                                                color = if (selected) accent else Color.Transparent,
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { selectedBadgeType = badge }
                                            .testTag("badge_option_${badge.code.lowercase()}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = badgeIconFor(badge),
                                                contentDescription = null,
                                                tint = accent,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(badge.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                Text(
                                                    badge.meaning,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (selected) {
                                                Icon(Icons.Rounded.CheckCircle, null, tint = accent, modifier = Modifier.size(20.dp))
                                            }
                                        }
                                    }
                                }
                            }

                            Text(
                                text = "Categoria do perfil *",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                VerificationCatalog.categories.forEach { (code, label) ->
                                    FilterChip(
                                        selected = selectedCategory == code,
                                        onClick = { selectedCategory = code },
                                        label = { Text(label) }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = contactPhone,
                                onValueChange = { if (it.length <= 24) contactPhone = it },
                                label = { Text("Telefone para confirmação (opcional)") },
                                placeholder = { Text("+55 (11) 99999-9999") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("verification_phone_input")
                            )

                            OutlinedTextField(
                                value = officialLinksRaw,
                                onValueChange = { officialLinksRaw = it },
                                label = { Text("Links de páginas oficiais (opcional, 1 por linha)") },
                                placeholder = { Text("https://seusite.com.br") },
                                leadingIcon = { Icon(Icons.Rounded.Link, null) },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth().testTag("verification_links_input")
                            )

                            OutlinedTextField(
                                value = justification,
                                onValueChange = { if (it.length <= 600) justification = it },
                                label = { Text("Motivo da solicitação *") },
                                placeholder = { Text("Explique sua autenticidade, atuação e relevância...") },
                                minLines = 3,
                                supportingText = { Text("${justification.trim().length}/600 (mínimo 10 caracteres)") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("verification_justification_input")
                            )

                            // Protected supporting document upload (zero-permission OpenDocument)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.Lock, null, tint = ZuppyMint, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = "Documento comprobatório (opcional)",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = VerificationCatalog.LGPD_EVIDENCE_NOTICE,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                docPicker.launch(
                                                    arrayOf("image/jpeg", "image/png", "image/webp", "application/pdf")
                                                )
                                            },
                                            modifier = Modifier.testTag("attach_evidence_button")
                                        ) {
                                            Icon(Icons.Rounded.AttachFile, null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(if (attachedEvidence == null) "Selecionar arquivo" else "Trocar arquivo")
                                        }
                                        if (attachedEvidence != null) {
                                            TextButton(onClick = { attachedEvidence = null }) {
                                                Text("Remover", color = ZuppyCoral)
                                            }
                                        }
                                    }
                                    attachedEvidence?.let { ev ->
                                        Text(
                                            text = "Anexado: ${ev.fileName} (${ev.sizeBytes / 1024L} KB)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ZuppyMint
                                        )
                                    }
                                }
                            }

                            if (formError != null) {
                                Text(
                                    text = formError.orEmpty(),
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            Button(
                                onClick = {
                                    val check = VerificationValidation.validateSubmission(
                                        fullName = fullName,
                                        handle = profile.handle,
                                        badgeType = selectedBadgeType.code,
                                        category = selectedCategory,
                                        justification = justification,
                                        contactPhone = contactPhone,
                                        rawLinks = officialLinksRaw
                                    )
                                    if (check.isFailure) {
                                        formError = check.exceptionOrNull()?.message
                                        return@Button
                                    }
                                    formError = null
                                    viewModel.submitVerificationRequest(
                                        fullName = fullName,
                                        badgeType = selectedBadgeType.code,
                                        category = selectedCategory,
                                        justification = justification,
                                        contactPhone = contactPhone,
                                        rawLinks = officialLinksRaw,
                                        evidence = attachedEvidence
                                    ) {
                                        justification = ""
                                        contactPhone = ""
                                        officialLinksRaw = ""
                                        attachedEvidence = null
                                    }
                                },
                                enabled = fullName.trim().length >= 3 && justification.trim().length >= 10,
                                colors = ButtonDefaults.buttonColors(containerColor = ZuppyMint, contentColor = Color.Black),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("submit_verification_button")
                            ) {
                                Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Enviar para Análise", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // History of requests
            item(key = "history_title") {
                Text("Minhas Solicitações", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            if (myRequests.isEmpty()) {
                item(key = "history_empty") {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Você ainda não enviou nenhuma solicitação de selo.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(myRequests, key = { it.id }) { req ->
                    MyVerificationRequestCard(
                        request = req,
                        onDeleteEvidence = {
                            viewModel.deleteVerificationEvidence(req, isAdminAction = false)
                        },
                        onInspectBadge = { infoDialogBadge = it }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(64.dp)) }
        }
    }
}

@Composable
private fun MyVerificationRequestCard(
    request: VerificationRequest,
    onDeleteEvidence: () -> Unit,
    onInspectBadge: (VerificationBadgeType) -> Unit
) {
    val badgeType = VerificationBadgeType.fromCode(request.badgeType)
    val statusAccent = when (request.status) {
        "APPROVED" -> ZuppyMint
        "REJECTED", "REVOKED" -> ZuppyCoral
        "NEEDS_INFO" -> ZuppyAmber
        else -> ZuppyViolet
    }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BadgeTypePill(badgeType = badgeType, onClick = { onInspectBadge(badgeType) })
                ZuppyPillBadge(
                    label = VerificationCatalog.statusLabel(request.status),
                    containerColor = statusAccent.copy(alpha = 0.2f),
                    contentColor = statusAccent
                )
            }
            if (request.fullName.isNotBlank()) {
                Text(
                    text = "${request.fullName} · ${VerificationCatalog.categoryLabel(request.category)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = VerificationCatalog.categoryLabel(request.category),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(request.justification, style = MaterialTheme.typography.bodyMedium)
            if (request.decisionReason.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusAccent.copy(alpha = 0.1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Parecer da equipe" + if (request.reviewerName.isNotBlank()) " (${request.reviewerName})" else "",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusAccent
                        )
                        Text(request.decisionReason, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Enviado ${formatRelativeTime(request.createdAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (request.hasEvidence) {
                    TextButton(onClick = onDeleteEvidence) {
                        Icon(Icons.Rounded.Delete, null, tint = ZuppyCoral, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Excluir anexo (LGPD)", color = ZuppyCoral, style = MaterialTheme.typography.labelSmall)
                    }
                } else if (request.evidenceStatus == "DELETED_LGPD") {
                    Text(
                        text = "Anexo excluído (LGPD)",
                        style = MaterialTheme.typography.labelSmall,
                        color = ZuppyMint
                    )
                }
            }
        }
    }
}
