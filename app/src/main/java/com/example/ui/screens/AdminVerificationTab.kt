package com.example.ui.screens

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Post
import com.example.data.Reel
import com.example.data.SafetyReport
import com.example.data.Story
import com.example.data.UserProfile
import com.example.data.VerificationBadgeType
import com.example.data.VerificationCatalog
import com.example.data.VerificationEvidence
import com.example.data.VerificationHistoryEntry
import com.example.data.VerificationRequest
import com.example.data.VerificationValidation
import com.example.data.formatRelativeTime
import com.example.ui.components.BadgeTypePill
import com.example.ui.components.ZuppyAvatar
import com.example.ui.components.ZuppyPillBadge
import com.example.ui.components.badgeColorFor
import com.example.ui.components.badgeIconFor
import com.example.ui.theme.ZuppyAmber
import com.example.ui.theme.ZuppyCoral
import com.example.ui.theme.ZuppyMint
import com.example.ui.theme.ZuppyViolet
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.adminVerificationCenterTab(
    requests: List<VerificationRequest>,
    selectedFilter: String,
    onSelectFilter: (String) -> Unit,
    users: List<UserProfile>,
    posts: List<Post>,
    reels: List<Reel>,
    stories: List<Story>,
    reports: List<SafetyReport>,
    onOpenReview: (VerificationRequest) -> Unit,
    onOpenEvidence: (VerificationRequest) -> Unit,
    onDeleteEvidence: (VerificationRequest) -> Unit,
    onOpenHistory: (VerificationRequest) -> Unit
) {
    val pendingList = requests.filter { it.status == "PENDING" || it.status == "NEEDS_INFO" }
    val approvedList = requests.filter { it.status == "APPROVED" }
    val rejectedList = requests.filter { it.status == "REJECTED" || it.status == "REVOKED" }
    val historyList = requests.sortedByDescending { it.reviewedAt ?: it.updatedAt ?: it.createdAt }

    val activeList = when (selectedFilter) {
        "APPROVED" -> approvedList
        "REJECTED" -> rejectedList
        "HISTORY" -> historyList
        else -> pendingList
    }

    item(key = "verification_center_header") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Central de Análise de Verificações",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ZuppyViolet.copy(alpha = 0.12f)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Shield, null, tint = ZuppyViolet, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Nenhuma solicitação é aprovada automaticamente. Documentos e decisões são registrados na auditoria (LGPD).",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = selectedFilter == "PENDING",
                    onClick = { onSelectFilter("PENDING") },
                    label = { Text("Pendentes (${pendingList.size})") },
                    modifier = Modifier.testTag("admin_verif_filter_pending")
                )
                FilterChip(
                    selected = selectedFilter == "APPROVED",
                    onClick = { onSelectFilter("APPROVED") },
                    label = { Text("Aprovadas (${approvedList.size})") },
                    modifier = Modifier.testTag("admin_verif_filter_approved")
                )
                FilterChip(
                    selected = selectedFilter == "REJECTED",
                    onClick = { onSelectFilter("REJECTED") },
                    label = { Text("Recusadas/Revog. (${rejectedList.size})") },
                    modifier = Modifier.testTag("admin_verif_filter_rejected")
                )
                FilterChip(
                    selected = selectedFilter == "HISTORY",
                    onClick = { onSelectFilter("HISTORY") },
                    label = { Text("Histórico (${historyList.size})") },
                    modifier = Modifier.testTag("admin_verif_filter_history")
                )
            }
        }
    }

    if (activeList.isEmpty()) {
        item(key = "verification_center_empty") {
            Text(
                text = "Nenhuma solicitação encontrada nesta fila.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        }
    } else {
        items(activeList, key = { "vr_${it.id}" }) { req ->
            val targetUser = users.firstOrNull { it.uid == req.userId }
            val userPostIds = posts.filter { it.authorId == req.userId }.map { it.id }.toSet()
            val userReelIds = reels.filter { it.authorId == req.userId }.map { it.id }.toSet()
            val userStoryIds = stories.filter { it.authorId == req.userId }.map { it.id }.toSet()
            val reportCount = VerificationValidation.countRelevantReportsForUser(
                userId = req.userId,
                userPostIds = userPostIds,
                userReelIds = userReelIds,
                userStoryIds = userStoryIds,
                reports = reports
            )
            val badgeType = VerificationBadgeType.fromCode(req.badgeType)
            val statusAccent = when (req.status) {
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            ZuppyAvatar(req.avatarKey, req.displayName, size = 42.dp)
                            Column {
                                Text(
                                    text = req.fullName.ifBlank { req.displayName },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "@${req.handle} · ${VerificationCatalog.categoryLabel(req.category)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ZuppyMint
                                )
                            }
                        }
                        ZuppyPillBadge(
                            label = VerificationCatalog.statusLabel(req.status),
                            containerColor = statusAccent.copy(alpha = 0.2f),
                            contentColor = statusAccent
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BadgeTypePill(badgeType = badgeType)
                        if (reportCount > 0) {
                            ZuppyPillBadge(
                                label = "$reportCount denúncia(s)",
                                containerColor = ZuppyCoral.copy(alpha = 0.16f),
                                contentColor = ZuppyCoral
                            )
                        } else {
                            ZuppyPillBadge(
                                label = "0 denúncias",
                                containerColor = ZuppyMint.copy(alpha = 0.14f),
                                contentColor = ZuppyMint
                            )
                        }
                    }

                    // Key verification data
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (req.contactEmail.isNotBlank()) {
                            Text(
                                text = "E-mail: ${req.contactEmail} (${if (req.emailVerified) "verificado" else "não verificado"})",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (req.emailVerified) ZuppyMint else ZuppyAmber
                            )
                        }
                        if (req.contactPhone.isNotBlank()) {
                            Text(
                                text = "Telefone informado: ${req.contactPhone}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "Posts: ${userPostIds.size} · Seguidores: ${targetUser?.followersCount ?: 0} · Perfil completo não prova identidade",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Text(req.justification, style = MaterialTheme.typography.bodyMedium)

                    if (req.officialLinks.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            req.officialLinks.forEach { link ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Link, null, tint = ZuppyViolet, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = link,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ZuppyViolet
                                    )
                                }
                            }
                        }
                    }

                    if (req.userResponse.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ZuppyMint.copy(alpha = 0.1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Resposta complementar do solicitante:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = ZuppyMint)
                                Text(req.userResponse, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    // Protected evidence controls
                    if (req.hasEvidence || req.evidenceStatus == "DELETED_LGPD") {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Lock, null, tint = if (req.hasEvidence) ZuppyMint else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = if (req.hasEvidence) "Documento protegido anexo" else "Documento excluído (LGPD)",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                                if (req.hasEvidence) {
                                    Row {
                                        TextButton(onClick = { onOpenEvidence(req) }) {
                                            Text("Abrir", color = ZuppyMint)
                                        }
                                        TextButton(onClick = { onDeleteEvidence(req) }) {
                                            Text("Excluir", color = ZuppyCoral)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Decision metadata
                    if (req.reviewerName.isNotBlank() || req.decisionReason.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = statusAccent.copy(alpha = 0.1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                val reviewedDate = req.reviewedAt?.toDate()?.let {
                                    SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR")).format(it)
                                } ?: formatRelativeTime(req.updatedAt)
                                Text(
                                    text = "Decisão: ${req.reviewerName.ifBlank { "Administrador" }} · $reviewedDate",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = statusAccent
                                )
                                if (req.decisionReason.isNotBlank()) {
                                    Text(req.decisionReason, style = MaterialTheme.typography.bodySmall)
                                }
                                if (req.reviewChecklist.isNotEmpty()) {
                                    Text(
                                        text = "${req.reviewChecklist.size}/${VerificationCatalog.analysisCriteria.size} critérios conferidos",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "Enviado ${formatRelativeTime(req.createdAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Button(
                            onClick = { onOpenReview(req) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (req.status == "APPROVED") ZuppyCoral else ZuppyMint,
                                contentColor = if (req.status == "APPROVED") Color.White else Color.Black
                            ),
                            modifier = Modifier.testTag("admin_review_btn_${req.id}")
                        ) {
                            Icon(
                                imageVector = if (req.status == "APPROVED") Icons.Rounded.Block else Icons.Rounded.Verified,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (req.status == "APPROVED") "Gerir / Revogar" else "Analisar")
                        }
                        OutlinedButton(onClick = { onOpenHistory(req) }) {
                            Icon(Icons.Rounded.History, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Histórico")
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminVerificationReviewDialog(
    request: VerificationRequest,
    onDismiss: () -> Unit,
    onSubmitDecision: (newStatus: String, badgeType: String, reason: String, checklist: List<String>, purgeDoc: Boolean) -> Unit
) {
    var selectedBadge by remember(request.id) { mutableStateOf(VerificationBadgeType.fromCode(request.badgeType)) }
    var checkedCriteria by remember(request.id) { mutableStateOf(request.reviewChecklist.toSet()) }
    var reason by remember(request.id) { mutableStateOf("") }
    var purgeDoc by remember(request.id) { mutableStateOf(request.hasEvidence) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val submit: (String) -> Unit = { status ->
        val check = VerificationValidation.validateDecision(status, reason)
        if (check.isFailure) {
            validationError = check.exceptionOrNull()?.message
        } else {
            validationError = null
            onSubmitDecision(status, selectedBadge.code, reason, checkedCriteria.toList(), purgeDoc)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Análise: @${request.handle}", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Tipo de selo a conceder / manter:",
                    style = MaterialTheme.typography.labelLarge
                )
                VerificationBadgeType.entries.forEach { badge ->
                    val selected = selectedBadge == badge
                    val accent = badgeColorFor(badge)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(if (selected) 1.dp else 0.dp, if (selected) accent else Color.Transparent, RoundedCornerShape(10.dp))
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedBadge = badge }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(badgeIconFor(badge), null, tint = accent, modifier = Modifier.size(18.dp))
                            Text(badge.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                HorizontalDivider()

                Text(
                    text = "Checklist de verificação (${checkedCriteria.size}/${VerificationCatalog.analysisCriteria.size})",
                    style = MaterialTheme.typography.labelLarge
                )
                VerificationCatalog.analysisCriteria.forEach { crit ->
                    val checked = crit.key in checkedCriteria
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                checkedCriteria = if (checked) checkedCriteria - crit.key else checkedCriteria + crit.key
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                checkedCriteria = if (it) checkedCriteria + crit.key else checkedCriteria - crit.key
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(crit.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text(crit.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                OutlinedTextField(
                    value = reason,
                    onValueChange = { if (it.length <= 500) reason = it },
                    label = { Text("Justificativa da decisão *") },
                    placeholder = { Text("Descreva os motivos da aprovação, pedido ou recusa...") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("admin_decision_reason_input")
                )

                if (request.hasEvidence) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { purgeDoc = !purgeDoc }
                    ) {
                        Checkbox(checked = purgeDoc, onCheckedChange = { purgeDoc = it })
                        Text(
                            text = "Excluir documento comprobatório após decisão final (recomendado pela LGPD)",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                if (validationError != null) {
                    Text(validationError.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                // Decision Buttons inside scrollable area so all 3-4 options fit safely on small phones
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = { submit("APPROVED") },
                        colors = ButtonDefaults.buttonColors(containerColor = ZuppyMint, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth().testTag("admin_approve_seal_btn")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Aprovar ${selectedBadge.shortLabel}")
                    }
                    OutlinedButton(
                        onClick = { submit("NEEDS_INFO") },
                        modifier = Modifier.fillMaxWidth().testTag("admin_needs_info_btn")
                    ) {
                        Text("Solicitar informações adicionais", color = ZuppyAmber)
                    }
                    if (request.status == "APPROVED") {
                        Button(
                            onClick = { submit("REVOKED") },
                            colors = ButtonDefaults.buttonColors(containerColor = ZuppyCoral),
                            modifier = Modifier.fillMaxWidth().testTag("admin_revoke_seal_btn")
                        ) {
                            Icon(Icons.Rounded.Block, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Revogar Selo")
                        }
                    } else {
                        OutlinedButton(
                            onClick = { submit("REJECTED") },
                            modifier = Modifier.fillMaxWidth().testTag("admin_reject_seal_btn")
                        ) {
                            Text("Recusar solicitação", color = ZuppyCoral)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Fechar") }
        }
    )
}

@Composable
internal fun AdminEvidencePreviewDialog(
    request: VerificationRequest,
    evidence: VerificationEvidence,
    onDeleteLgpd: () -> Unit,
    onDismiss: () -> Unit
) {
    val decodedBitmap = remember(evidence.dataBase64, evidence.mimeType) {
        if (evidence.mimeType.startsWith("image/")) {
            runCatching {
                val bytes = Base64.decode(evidence.dataBase64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }.getOrNull()
        } else null
    }
    val expiryStr = evidence.retentionExpiresAt?.toDate()?.let {
        SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")).format(it)
    } ?: "30 dias"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Documento Protegido", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Arquivo: ${evidence.fileName}\nTipo: ${evidence.mimeType} · ${evidence.sizeBytes / 1024L} KB\nRetenção máxima (LGPD): até $expiryStr",
                    style = MaterialTheme.typography.bodySmall
                )
                if (decodedBitmap != null) {
                    Image(
                        bitmap = decodedBitmap.asImageBitmap(),
                        contentDescription = "Documento comprobatório de @${request.handle}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black)
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Description, null, tint = ZuppyMint)
                            Text(
                                text = "Documento PDF recebido (${evidence.sizeBytes / 1024L} KB). Acesso registrado na auditoria.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
                Text(
                    text = "Este acesso foi gravado no log imutável de auditoria administrativa.",
                    style = MaterialTheme.typography.labelSmall,
                    color = ZuppyAmber
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDeleteLgpd) {
                Icon(Icons.Rounded.Delete, null, tint = ZuppyCoral, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Excluir agora (LGPD)", color = ZuppyCoral)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Fechar") }
        }
    )
}

@Composable
internal fun AdminVerificationHistoryDialog(
    request: VerificationRequest,
    historyFlow: Flow<List<VerificationHistoryEntry>>,
    onDismiss: () -> Unit
) {
    val entries by historyFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val fmt = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR")) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Histórico: @${request.handle}", fontWeight = FontWeight.Bold) },
        text = {
            if (entries.isEmpty()) {
                Text(
                    "Nenhum evento detalhado encontrado ainda para esta solicitação.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(entries, key = { it.id }) { e ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(e.action, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = ZuppyMint)
                                    val dateText = e.createdAt?.toDate()?.let { fmt.format(it) } ?: "agora"
                                    Text(dateText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    text = "${e.actorName} (${e.actorRole})",
                                    style = MaterialTheme.typography.labelSmall
                                )
                                if (e.note.isNotBlank()) {
                                    Text(e.note, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Fechar") }
        }
    )
}

@Composable
internal fun AdminManualBadgeDialog(
    user: UserProfile,
    onDismiss: () -> Unit,
    onSave: (verified: Boolean, badgeType: String, reason: String) -> Unit
) {
    var selectedBadge by remember(user.uid) {
        mutableStateOf(user.activeBadgeType() ?: VerificationBadgeType.VERIFIED)
    }
    var reason by remember(user.uid) { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Gerir Selo: @${user.handle}", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Selecione a categoria do selo e registre a justificativa para auditoria:", style = MaterialTheme.typography.bodySmall)
                VerificationBadgeType.entries.forEach { badge ->
                    val selected = selectedBadge == badge
                    val accent = badgeColorFor(badge)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedBadge = badge }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(badgeIconFor(badge), null, tint = accent, modifier = Modifier.size(18.dp))
                            Text(badge.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = { if (it.length <= 200) reason = it },
                    label = { Text("Justificativa *") },
                    singleLine = false,
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (err != null) Text(err.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (reason.trim().length < 5) {
                        err = "Informe uma justificativa (mínimo 5 caracteres)."
                    } else {
                        onSave(true, selectedBadge.code, reason)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ZuppyMint, contentColor = Color.Black)
            ) { Text("Aplicar ${selectedBadge.shortLabel}") }
        },
        dismissButton = {
            Row {
                if (user.verified) {
                    TextButton(onClick = {
                        if (reason.trim().length < 5) {
                            err = "Informe o motivo da revogação (mínimo 5 caracteres)."
                        } else {
                            onSave(false, "NONE", reason)
                        }
                    }) { Text("Revogar", color = ZuppyCoral) }
                }
                TextButton(onClick = onDismiss) { Text("Cancelar") }
            }
        }
    )
}
