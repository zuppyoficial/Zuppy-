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
    val ratePerViewCents: Long = 5L, // R$ 0,05 per valid Zuppy Video view
    val minFollowers: Long = 1000L,
    val minAgeYears: Int = 18,
    val minWithdrawalCents: Long = 5000L, // R$ 50,00
    val minWatchSeconds: Int = 8,
    val maxValidViewsPerUserPerVideoDay: Int = 1,
    val maxValidViewsPerCreatorPerDay: Int = 5000,
    val maxRiskScoreBeforeReview: Int = 60,
    val disclaimerText: String = "Os valores dependem exclusivamente de visualizações válidas e auditoria antifraude. Não há garantia de ganhos.",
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
}
