package com.example.ai

import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ZupiAiFeature(val key: String, val label: String) {
    ASSISTANT("ASSISTANT", "Assistente Zupi"),
    MODERATION("MODERATION", "Moderação IA"),
    SUPPORT("SUPPORT", "Suporte Inteligente"),
    TRANSLATION("TRANSLATION", "Tradução"),
    ACCESSIBILITY("ACCESSIBILITY", "Descrição de fotos"),
    VIDEO_CAPTIONS("VIDEO_CAPTIONS", "Legendas de vídeos")
}

enum class ZupiCreativeKind(val key: String, val label: String, val hint: String) {
    CAPTION("CAPTION", "Legenda", "Ex.: café da tarde com pôr do sol no terraço"),
    HASHTAGS("HASHTAGS", "Hashtags", "Ex.: moda urbana neon em São Paulo"),
    POST_IDEA("POST_IDEA", "Ideia de post", "Ex.: rotina de estudos para criadores"),
    STORY("STORY", "Story", "Ex.: bastidores de uma gravação hoje"),
    POLL("POLL", "Enquete", "Ex.: qual tema de vídeo postar amanhã"),
    VIDEO_SCRIPT("VIDEO_SCRIPT", "Zuppy Vídeo", "Ex.: dica rápida de edição no celular em 30s")
}

data class AiPlatformConfig(
    val assistantEnabled: Boolean = true,
    val moderationEnabled: Boolean = true,
    val supportEnabled: Boolean = true,
    val translationEnabled: Boolean = true,
    val accessibilityEnabled: Boolean = true,
    val videoCaptionsEnabled: Boolean = true,
    val dailyLimitPerUser: Long = 25L,
    val monthlyBudgetCents: Long = 50_000L, // R$ 500,00 padrão
    val estimatedCostPerCallMicroBrl: Long = 5_000L, // R$ 0,005 por chamada (1.000.000 micro = R$ 1,00)
    val requireHumanReviewSeriousCases: Boolean = true,
    val noticeText: String = "Recursos inteligentes operados pela Zupi com transparência. Conteúdos gerados ou sugeridos por IA são sinalizados e mensagens privadas não são usadas para treinamento sem consentimento.",
    val updatedByUid: String = "",
    val updatedByName: String = "",
    val updatedAt: Timestamp? = null
) {
    fun isFeatureEnabled(feature: ZupiAiFeature): Boolean = when (feature) {
        ZupiAiFeature.ASSISTANT -> assistantEnabled
        ZupiAiFeature.MODERATION -> moderationEnabled
        ZupiAiFeature.SUPPORT -> supportEnabled
        ZupiAiFeature.TRANSLATION -> translationEnabled
        ZupiAiFeature.ACCESSIBILITY -> accessibilityEnabled
        ZupiAiFeature.VIDEO_CAPTIONS -> videoCaptionsEnabled
    }
}

data class UserAiPrivacySettings(
    val userId: String = "",
    val allowPrivateMessagesTraining: Boolean = false, // Sempre DESLIGADO por padrão
    val allowAiSuggestionsLabel: Boolean = true,
    val preferredLanguage: String = "Português",
    val dailyUsageDate: String = "",
    val dailyUsageCount: Long = 0L,
    val updatedAt: Timestamp? = null
)

data class AiDecisionLog(
    val id: String = "",
    val userId: String = "",
    val userHandle: String = "",
    val feature: String = "ASSISTANT",
    val modelUsed: String = "",
    val status: String = "SUCCESS", // SUCCESS, BLOCKED_DISABLED, BLOCKED_LIMIT, BLOCKED_BUDGET, ERROR
    val decisionSummary: String = "",
    val estimatedCostMicroBrl: Long = 0L,
    val requiresHumanReview: Boolean = false,
    val createdAt: Timestamp? = null
)

data class AiModerationFlag(
    val id: String = "",
    val contentType: String = "POST", // POST, COMMENT, PROFILE, REEL, MANUAL_CHECK
    val contentId: String = "",
    val authorId: String = "",
    val authorHandle: String = "",
    val reportedByUid: String = "",
    val snippet: String = "",
    val category: String = "NONE", // NONE, SPAM, SCAM, HARASSMENT, FAKE_ACCOUNT, PROHIBITED
    val severity: String = "LOW", // LOW, MEDIUM, HIGH, CRITICAL
    val confidencePercent: Long = 0L,
    val explanation: String = "",
    val recommendedAction: String = "HUMAN_REVIEW", // APPROVE, WARN, HUMAN_REVIEW (nunca auto-ban)
    val requiresHumanReview: Boolean = true,
    val status: String = "PENDING_REVIEW", // PENDING_REVIEW, DISMISSED, WARNED, ESCALATED_HUMAN
    val reviewerUid: String = "",
    val reviewerName: String = "",
    val reviewNotes: String = "",
    val modelUsed: String = "",
    val createdAt: Timestamp? = null,
    val reviewedAt: Timestamp? = null
)

data class AiSupportTicket(
    val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userHandle: String = "",
    val question: String = "",
    val aiDraftReply: String = "",
    val reason: String = "Encaminhado pelo usuário",
    val status: String = "OPEN", // OPEN, IN_PROGRESS, RESOLVED
    val adminReply: String = "",
    val handledByName: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class ZupiCreativeDraft(
    val kind: ZupiCreativeKind,
    val title: String,
    val content: String,
    val hashtags: List<String>,
    val pollQuestion: String = "",
    val pollOptions: List<String> = emptyList(),
    val modelUsed: String = ""
)

data class AiModerationResult(
    val flagged: Boolean,
    val category: String,
    val severity: String,
    val confidencePercent: Int,
    val explanation: String,
    val recommendedAction: String,
    val requiresHumanReview: Boolean,
    val modelUsed: String
)

data class AiSupportReply(
    val reply: String,
    val needsHuman: Boolean,
    val modelUsed: String
)

data class AiTextResult(
    val text: String,
    val modelUsed: String
)

sealed interface ZupiUiState<out T> {
    data object Idle : ZupiUiState<Nothing>
    data object Loading : ZupiUiState<Nothing>
    data class Streaming(val text: String) : ZupiUiState<Nothing>
    data class Success<T>(val data: T) : ZupiUiState<T>
    data class Error(val message: String) : ZupiUiState<Nothing>
}

object ZupiAiFormatting {
    private val ptBr = Locale("pt", "BR")

    fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun currentMonthKey(): String =
        SimpleDateFormat("yyyy-MM", Locale.US).format(Date())

    fun formatBrlCents(cents: Long): String {
        val fmt = NumberFormat.getCurrencyInstance(ptBr)
        return fmt.format(cents / 100.0)
    }

    fun formatMicroBrl(micro: Long): String {
        val fmt = NumberFormat.getCurrencyInstance(ptBr)
        fmt.minimumFractionDigits = 3
        fmt.maximumFractionDigits = 4
        return fmt.format(micro / 1_000_000.0)
    }

    fun categoryLabel(code: String): String = when (code.uppercase(Locale.ROOT)) {
        "SPAM" -> "Spam"
        "SCAM" -> "Golpe / Fraude"
        "HARASSMENT" -> "Assédio"
        "FAKE_ACCOUNT" -> "Conta falsa"
        "PROHIBITED" -> "Conteúdo proibido"
        else -> "Sem violação"
    }

    fun severityLabel(code: String): String = when (code.uppercase(Locale.ROOT)) {
        "CRITICAL" -> "Crítica"
        "HIGH" -> "Alta"
        "MEDIUM" -> "Média"
        else -> "Baixa"
    }

    fun flagStatusLabel(code: String): String = when (code.uppercase(Locale.ROOT)) {
        "PENDING_REVIEW" -> "Aguardando revisão humana"
        "DISMISSED" -> "Dispensado"
        "WARNED" -> "Aviso enviado"
        "ESCALATED_HUMAN" -> "Encaminhado para ação manual"
        else -> code
    }

    fun supportStatusLabel(code: String): String = when (code.uppercase(Locale.ROOT)) {
        "OPEN" -> "Aberto"
        "IN_PROGRESS" -> "Em análise humana"
        "RESOLVED" -> "Resolvido"
        else -> code
    }

    fun featureLabel(code: String): String =
        ZupiAiFeature.entries.firstOrNull { it.key == code }?.label ?: code

    fun formatDateTime(ts: Timestamp?): String {
        if (ts == null) return "agora"
        return SimpleDateFormat("dd/MM HH:mm", ptBr).format(ts.toDate())
    }
}
