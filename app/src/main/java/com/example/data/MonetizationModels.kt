package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class MonetizationConfig(
    @DocumentId val id: String = "global",
    val programEnabled: Boolean = true,
    val ratePerViewCents: Long = 0L, // Referência variável do fundo mensal (sem R$ 0,05 fixo garantido)
    val minFollowers: Long = 1000L,
    val minAgeYears: Int = 18,
    val minWithdrawalCents: Long = 5000L, // R$ 50,00
    val minWatchSeconds: Int = 8,
    val maxValidViewsPerUserPerVideoDay: Int = 1,
    val maxValidViewsPerCreatorPerDay: Int = 5000,
    val maxRiskScoreBeforeReview: Int = 60,
    val engagementRewardsEnabled: Boolean = true,
    val watchRewardCents: Long = 10L, // R$ 0,10 por assistir publicação/vídeo
    val commentRewardCents: Long = 10L, // R$ 0,10 por comentar em publicação
    val likeRewardCents: Long = 20L, // R$ 0,20 por curtir publicação
    val dailyEngagementCapCents: Long = 500L, // Limite diário antifraude (R$ 5,00/dia)
    val requireAge18ForRewards: Boolean = true,
    val minEngagedDaysWindow: Int = 30,
    val minEngagedActionsLast30Days: Int = 5,
    val disclaimerText: String = "Para ganhar em reais é necessário ter 18 anos ou mais e manter uma conta engajada nos últimos 30 dias. As recompensas (assistir R$ 0,10, comentar R$ 0,10 e curtir R$ 0,20) valem 1x por publicação, sem autoengajamento e sujeitas a limite diário e antifraude.",
    val updatedByUid: String = "",
    val updatedByName: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CreatorMonetizationAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val avatarKey: String = "mascot",
    // NOT_ENROLLED, PENDING, APPROVED, REJECTED, SUSPENDED, DEMONETIZED
    val status: String = "PENDING",
    val declaredAge: Int = 0,
    val birthDateDeclared: String = "",
    val identityConfirmed: Boolean = false,
    val originalContentConfirmed: Boolean = false,
    val payoutConfigured: Boolean = false,
    val maskedPayoutHint: String = "",
    val followersSnapshot: Long = 0L,
    val verifiedSnapshot: Boolean = false,
    val severeViolationRecent: Boolean = false,
    val validViewsTotal: Long = 0L,
    val invalidViewsBlocked: Long = 0L,
    val totalEarnedCents: Long = 0L,
    val availableBalanceCents: Long = 0L,
    val reservedBalanceCents: Long = 0L,
    val totalPaidCents: Long = 0L,
    val riskScore: Int = 0,
    val statusReason: String = "",
    val reviewedByUid: String = "",
    val reviewedByName: String = "",
    val reviewedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isApproved: Boolean get() = status == "APPROVED"
    val isRestricted: Boolean get() = status == "SUSPENDED" || status == "DEMONETIZED"
    val isPending: Boolean get() = status == "PENDING"
}

@Keep
@IgnoreExtraProperties
data class CreatorPayoutAccount(
    @DocumentId val id: String = "payoutAccount",
    val userId: String = "",
    val accountHolderName: String = "",
    // CPF, CNPJ, EMAIL, PHONE, RANDOM, BANK
    val pixKeyType: String = "CPF",
    val pixKeyValue: String = "",
    val pixKeyMasked: String = "",
    val bankName: String = "",
    val bankBranch: String = "",
    val bankAccountLast4: String = "",
    val cpfLast4: String = "",
    val identityConfirmed: Boolean = false,
    val documentVerifiedStatus: String = "PENDING", // PENDING, VERIFIED, REJECTED
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MonetizationViewEvent(
    @DocumentId val id: String = "",
    val videoId: String = "",
    val videoCaption: String = "",
    val creatorId: String = "",
    val viewerId: String = "",
    val watchSeconds: Int = 0,
    val dayKey: String = "",
    // VALID, FLAGGED, REJECTED
    val status: String = "VALID",
    // OK, SELF_VIEW, DUPLICATE_DAY, SHORT_WATCH, DAILY_CAP, BOT_PATTERN, CREATOR_NOT_APPROVED
    val invalidReason: String = "OK",
    val earnedCents: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PayoutRequest(
    @DocumentId val id: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val creatorHandle: String = "",
    val amountCents: Long = 0L,
    val pixKeyType: String = "CPF",
    val pixKeyMasked: String = "",
    val accountHolderName: String = "",
    // PENDING, APPROVED, PAID, REJECTED
    val status: String = "PENDING",
    val adminNote: String = "",
    val receiptRef: String = "",
    val processedByUid: String = "",
    val processedByName: String = "",
    val processedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MonetizationAppeal(
    @DocumentId val id: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val creatorHandle: String = "",
    val previousStatus: String = "SUSPENDED",
    val originalReason: String = "",
    val appealMessage: String = "",
    // PENDING, APPROVED, REJECTED
    val status: String = "PENDING",
    val adminResponse: String = "",
    val reviewedByUid: String = "",
    val reviewedByName: String = "",
    val reviewedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class MonetizationEligibilityCheck(
    val followersOk: Boolean,
    val followersCurrent: Long,
    val followersRequired: Long,
    val verifiedOk: Boolean,
    val ageOk: Boolean,
    val ageDeclared: Int,
    val ageRequired: Int,
    val originalContentOk: Boolean,
    val noSevereViolationsOk: Boolean
) {
    val allEligible: Boolean
        get() = followersOk && verifiedOk && ageOk && originalContentOk && noSevereViolationsOk
    val passedCount: Int
        get() = listOf(followersOk, verifiedOk, ageOk, originalContentOk, noSevereViolationsOk).count { it }
}

data class VideoMonetizationBreakdown(
    val videoId: String,
    val caption: String,
    val totalRawViews: Long,
    val validViews: Long,
    val blockedViews: Long,
    val earnedCents: Long
)

object MonetizationFormatting {
    private val brLocale = Locale("pt", "BR")

    fun formatCentsBrl(cents: Long): String {
        val formatter = NumberFormat.getCurrencyInstance(brLocale)
        return formatter.format(cents / 100.0)
    }

    fun maskPixKey(type: String, rawValue: String): String {
        val clean = rawValue.trim()
        if (clean.isBlank()) return ""
        return when (type.uppercase(Locale.ROOT)) {
            "CPF" -> {
                val digits = clean.filter { it.isDigit() }
                if (digits.length >= 11) "***.***.${digits.substring(6, 9)}-${digits.takeLast(2)}"
                else "***${clean.takeLast(4)}"
            }
            "CNPJ" -> {
                val digits = clean.filter { it.isDigit() }
                if (digits.length >= 14) "**.***.***/${digits.substring(8, 12)}-${digits.takeLast(2)}"
                else "***${clean.takeLast(4)}"
            }
            "EMAIL" -> {
                val parts = clean.split("@")
                if (parts.size == 2) "${parts[0].take(2)}***@${parts[1]}" else "***"
            }
            "PHONE" -> {
                val digits = clean.filter { it.isDigit() }
                if (digits.length >= 4) "(**) *****-${digits.takeLast(4)}" else "***${clean.takeLast(2)}"
            }
            "RANDOM" -> {
                if (clean.length > 8) "${clean.take(4)}••••${clean.takeLast(4)}" else "••••"
            }
            else -> if (clean.length > 4) "••••${clean.takeLast(4)}" else "••••"
        }
    }

    fun statusLabel(status: String): String = when (status.uppercase(Locale.ROOT)) {
        "APPROVED" -> "Aprovada"
        "PENDING" -> "Em análise"
        "REJECTED" -> "Recusada"
        "SUSPENDED" -> "Suspensa"
        "DEMONETIZED" -> "Desmonetizada"
        "PAID" -> "Pago"
        else -> "Não inscrita"
    }

    fun invalidReasonLabel(reason: String): String = when (reason.uppercase(Locale.ROOT)) {
        "SELF_VIEW" -> "Autoengajamento"
        "DUPLICATE_DAY" -> "Visualização repetida"
        "SHORT_WATCH" -> "Tempo mínimo não atingido"
        "DAILY_CAP" -> "Limite diário atingido"
        "BOT_PATTERN" -> "Suspeita de bot"
        "CREATOR_NOT_APPROVED" -> "Conta não aprovada"
        else -> "Válida"
    }

    fun engagementActionLabel(action: String): String = when (action.uppercase(Locale.ROOT)) {
        "WATCH" -> "Assistiu publicação"
        "COMMENT" -> "Comentou publicação"
        "LIKE" -> "Curtiu publicação"
        else -> action
    }

    fun engagementStatusLabel(status: String): String = when (status.uppercase(Locale.ROOT)) {
        "CREDITED" -> "Creditado"
        "BLOCKED_SELF" -> "Autoengajamento bloqueado"
        "BLOCKED_DAILY_CAP" -> "Limite diário atingido"
        "BLOCKED_BURST" -> "Bloqueado (antifraude)"
        "BLOCKED_INELIGIBLE" -> "Requer 18+ e conta engajada (30 dias)"
        else -> status
    }
}

@Keep
@IgnoreExtraProperties
data class EngagementRewardEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorId: String = "",
    val targetId: String = "",
    // WATCH, COMMENT, LIKE
    val actionType: String = "WATCH",
    val amountCents: Long = 0L,
    val dayKey: String = "",
    // CREDITED, BLOCKED_SELF, BLOCKED_DAILY_CAP, BLOCKED_BURST
    val status: String = "CREDITED",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class UserRewardSummary(
    val totalCreditedCents: Long = 0L,
    val todayCreditedCents: Long = 0L,
    val watchCount: Int = 0,
    val commentCount: Int = 0,
    val likeCount: Int = 0,
    val blockedCount: Int = 0
)

data class RewardsEligibilityStatus(
    val ageOk: Boolean,
    val declaredAge: Int,
    val minAgeRequired: Int,
    val engagedLast30DaysOk: Boolean,
    val engagedActionsCount: Int,
    val requiredActionsCount: Int,
    val windowDays: Int,
    val postsCount: Int = 0,
    val storiesCount: Int = 0,
    val reelsCount: Int = 0,
    val followsCount: Int = 0,
    val engagementEventsCount: Int = 0
) {
    val allEligible: Boolean get() = ageOk && engagedLast30DaysOk
}
