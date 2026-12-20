package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Locale

enum class VerificationBadgeType(
    val code: String,
    val title: String,
    val shortLabel: String,
    val meaning: String
) {
    VERIFIED(
        code = "VERIFIED",
        title = "Selo Verificado",
        shortLabel = "Verificado",
        meaning = "Confirma que a identidade do titular desta conta foi analisada e confirmada pela equipe autorizada do Zuppy."
    ),
    CREATOR(
        code = "CREATOR",
        title = "Selo Criador",
        shortLabel = "Criador",
        meaning = "Identifica criadores de conteúdo digital autênticos e ativos avaliados e aprovados pela equipe do Zuppy."
    ),
    OFFICIAL(
        code = "OFFICIAL",
        title = "Selo Oficial",
        shortLabel = "Oficial",
        meaning = "Identifica empresas, marcas, organizações e instituições cuja representação oficial foi confirmada pelo Zuppy."
    );

    companion object {
        val validCodes: Set<String> = entries.map { it.code }.toSet()

        fun fromCode(code: String?): VerificationBadgeType =
            entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) } ?: VERIFIED

        fun fromCodeOrNull(code: String?): VerificationBadgeType? {
            if (code.isNullOrBlank() || code.equals("NONE", ignoreCase = true)) return null
            return entries.firstOrNull { it.code.equals(code.trim(), ignoreCase = true) }
        }
    }
}

fun resolveUserBadgeType(verified: Boolean, badgeType: String?): VerificationBadgeType? {
    if (!verified) return null
    return VerificationBadgeType.fromCodeOrNull(badgeType) ?: VerificationBadgeType.VERIFIED
}

fun buildVerifiedBadgeMap(users: List<UserProfile>): Map<String, VerificationBadgeType> =
    users.mapNotNull { user ->
        val badge = resolveUserBadgeType(user.verified, user.badgeType)
        if (badge != null) user.uid to badge else null
    }.toMap()

data class VerificationCriterion(
    val key: String,
    val label: String,
    val description: String
)

object VerificationCatalog {
    const val PROFILE_COMPLETION_DISCLAIMER =
        "O preenchimento do perfil ajuda na organização da conta, mas NÃO comprova identidade e nunca gera aprovação automática."

    const val LGPD_EVIDENCE_NOTICE =
        "Minimização LGPD: envie documento apenas se necessário. Arquivos são protegidos, inacessíveis a outros usuários e excluídos em até 30 dias após a decisão (ou imediatamente quando solicitado/concluído)."

    const val DEFAULT_RETENTION_DAYS = 30
    const val MAX_EVIDENCE_SIZE_BYTES = 200L * 1024L // 200 KB raw (~270 KB Base64 safe for Firestore)
    const val MAX_EVIDENCE_BASE64_LEN = 300_000
    const val MAX_OFFICIAL_LINKS = 5

    val allowedEvidenceMimeTypes = setOf(
        "image/jpeg",
        "image/png",
        "image/webp",
        "application/pdf"
    )

    val categories: List<Pair<String, String>> = listOf(
        "CRIADOR" to "Criador de conteúdo",
        "ARTISTA" to "Artista",
        "MARCA" to "Marca / Empresa",
        "ORGANIZACAO" to "Organização / Instituição",
        "IMPRENSA" to "Imprensa / Jornalismo",
        "FIGURA_PUBLICA" to "Figura pública",
        "COMUNIDADE" to "Comunidade"
    )

    val allowedCategoryCodes: Set<String> = categories.map { it.first }.toSet()

    fun categoryLabel(code: String): String =
        categories.firstOrNull { it.first == code }?.second ?: code

    val analysisCriteria: List<VerificationCriterion> = listOf(
        VerificationCriterion(
            key = "IDENTITY_CONFIRMED",
            label = "Confirmação de identidade",
            description = "Titularidade da conta confirmada por evidência ou validação oficial."
        ),
        VerificationCriterion(
            key = "PROFILE_NAME_DATA",
            label = "Nome e dados do perfil",
            description = "Nome completo, @usuário e informações do perfil consistentes entre si."
        ),
        VerificationCriterion(
            key = "EMAIL_PHONE_CHECK",
            label = "Verificação de e-mail e telefone",
            description = "E-mail autenticado verificado e contato telefônico checado quando informado."
        ),
        VerificationCriterion(
            key = "FAKE_PROFILE_CHECK",
            label = "Análise de perfis falsos",
            description = "Checagem contra contas duplicadas, paródias não identificadas ou imitação."
        ),
        VerificationCriterion(
            key = "REPORTS_HISTORY",
            label = "Histórico de denúncias relevantes",
            description = "Ausência de violações graves ou padrão recorrente de denúncias confirmadas."
        ),
        VerificationCriterion(
            key = "AUTHENTICITY_REVIEW",
            label = "Autenticidade do perfil",
            description = "Originalidade do conteúdo, presença real e aderência ao tipo de selo pedido."
        ),
        VerificationCriterion(
            key = "JUSTIFICATION_REVIEW",
            label = "Justificativa da solicitação",
            description = "Motivo claro, links oficiais verificáveis e coerência com a categoria."
        )
    )

    fun statusLabel(status: String): String = when (status) {
        "APPROVED" -> "APROVADO"
        "REJECTED" -> "RECUSADO"
        "NEEDS_INFO" -> "INFO SOLICITADA"
        "REVOKED" -> "REVOGADO"
        else -> "PENDENTE"
    }
}

object VerificationValidation {

    fun parseAndValidateOfficialLinks(raw: String): Result<List<String>> {
        val entries = raw
            .split("\n", ",", ";")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()

        if (entries.size > VerificationCatalog.MAX_OFFICIAL_LINKS) {
            return Result.failure(
                IllegalArgumentException("Informe no máximo ${VerificationCatalog.MAX_OFFICIAL_LINKS} links oficiais.")
            )
        }

        val normalized = entries.map { link ->
            val lower = link.lowercase(Locale.ROOT)
            val validPrefix = lower.startsWith("https://") || lower.startsWith("http://")
            if (!validPrefix || link.length > 240 || link.contains(" ")) {
                return Result.failure(
                    IllegalArgumentException("Link inválido: \"$link\". Use endereços iniciando com https:// ou http://.")
                )
            }
            link
        }
        return Result.success(normalized)
    }

    fun validateEvidenceMetadata(
        fileName: String,
        mimeType: String,
        sizeBytes: Long
    ): Result<Unit> {
        val cleanName = fileName.trim()
        if (cleanName.isBlank() || cleanName.length > 120) {
            return Result.failure(IllegalArgumentException("Nome do documento inválido."))
        }
        val cleanMime = mimeType.trim().lowercase(Locale.ROOT)
        if (cleanMime !in VerificationCatalog.allowedEvidenceMimeTypes) {
            return Result.failure(
                IllegalArgumentException("Formato não suportado. Use JPG, PNG, WebP ou PDF.")
            )
        }
        if (sizeBytes <= 0L || sizeBytes > VerificationCatalog.MAX_EVIDENCE_SIZE_BYTES) {
            return Result.failure(
                IllegalArgumentException("O arquivo deve ter no máximo 200 KB para proteção e minimização de dados (LGPD).")
            )
        }
        return Result.success(Unit)
    }

    fun validateSubmission(
        fullName: String,
        handle: String,
        badgeType: String,
        category: String,
        justification: String,
        contactPhone: String,
        rawLinks: String
    ): Result<List<String>> {
        if (fullName.trim().length < 3 || fullName.trim().length > 80) {
            return Result.failure(IllegalArgumentException("Informe seu nome completo (3 a 80 caracteres)."))
        }
        if (handle.trim().length < 2 || handle.trim().length > 30) {
            return Result.failure(IllegalArgumentException("Nome de usuário inválido."))
        }
        if (badgeType !in VerificationBadgeType.validCodes) {
            return Result.failure(IllegalArgumentException("Selecione um tipo de selo válido."))
        }
        if (category !in VerificationCatalog.allowedCategoryCodes) {
            return Result.failure(IllegalArgumentException("Selecione uma categoria válida."))
        }
        if (justification.trim().length < 10 || justification.trim().length > 600) {
            return Result.failure(
                IllegalArgumentException("Explique o motivo da solicitação (entre 10 e 600 caracteres).")
            )
        }
        val cleanPhone = contactPhone.trim()
        if (cleanPhone.isNotBlank() && (cleanPhone.length < 8 || cleanPhone.length > 24)) {
            return Result.failure(IllegalArgumentException("Telefone de contato inválido."))
        }
        return parseAndValidateOfficialLinks(rawLinks)
    }

    fun validateDecision(newStatus: String, reason: String): Result<String> {
        val cleanReason = reason.trim().take(500)
        val requiresDetailedReason = newStatus in setOf("REJECTED", "NEEDS_INFO", "REVOKED")
        if (requiresDetailedReason && cleanReason.length < 5) {
            return Result.failure(
                IllegalArgumentException("Informe uma justificativa clara (mínimo 5 caracteres) para registrar esta decisão.")
            )
        }
        if (newStatus == "APPROVED" && cleanReason.isBlank()) {
            return Result.failure(
                IllegalArgumentException("Adicione uma breve justificativa da aprovação para fins de auditoria.")
            )
        }
        return Result.success(cleanReason)
    }

    fun canUserRespondToRequest(status: String): Boolean = status == "NEEDS_INFO"

    fun computeRetentionExpiryMillis(baseMillis: Long, days: Int = VerificationCatalog.DEFAULT_RETENTION_DAYS): Long {
        val safeDays = days.coerceIn(1, 90)
        return baseMillis + safeDays.toLong() * 24L * 60L * 60L * 1000L
    }

    fun countRelevantReportsForUser(
        userId: String,
        userPostIds: Set<String>,
        userReelIds: Set<String>,
        userStoryIds: Set<String>,
        reports: List<SafetyReport>
    ): Int = reports.count { report ->
        when (report.targetType) {
            "USER" -> report.targetId == userId
            "POST" -> report.targetId in userPostIds
            "REEL" -> report.targetId in userReelIds
            "STORY" -> report.targetId in userStoryIds
            else -> false
        }
    }
}

data class VerificationEvidenceDraft(
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val dataBase64: String
)

@Keep
@IgnoreExtraProperties
data class VerificationEvidence(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val fileName: String = "",
    val mimeType: String = "",
    val sizeBytes: Long = 0L,
    val dataBase64: String = "",
    val retentionDays: Int = VerificationCatalog.DEFAULT_RETENTION_DAYS,
    val retentionExpiresAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VerificationHistoryEntry(
    @DocumentId val id: String = "",
    val requestOwnerUid: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val actorRole: String = "",
    val action: String = "",
    val previousStatus: String = "",
    val newStatus: String = "",
    val badgeType: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
