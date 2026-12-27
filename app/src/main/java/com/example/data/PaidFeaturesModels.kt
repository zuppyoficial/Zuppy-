package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class PaidEconomyConfig(
    @DocumentId val id: String = "global",
    val premiumEnabled: Boolean = true,
    val premiumMonthlyPriceCents: Long = 1990L, // R$ 19,90/mês
    val premiumBenefitsText: String = "Selo especial Premium • Temas exclusivos azul-marinho/rosa/roxo/neon • Ícones exclusivos do app • Perfil personalizado com destaque",
    val coinPackSmallCoins: Long = 100L,
    val coinPackSmallPriceCents: Long = 490L, // R$ 4,90
    val coinPackMediumCoins: Long = 500L,
    val coinPackMediumPriceCents: Long = 1990L, // R$ 19,90
    val coinPackLargeCoins: Long = 1200L,
    val coinPackLargePriceCents: Long = 3990L, // R$ 39,90
    val coinUnitValueCents: Long = 4L, // valor de referência por moeda para repasse ao criador
    val zuppyGiftFeePercent: Int = 20,
    val zuppyCreatorSubFeePercent: Int = 15,
    val creatorSubDefaultPriceCents: Long = 1490L, // R$ 14,90/mês
    val promotePost24hPriceCents: Long = 990L,
    val promotePost72hPriceCents: Long = 2490L,
    val promotePost7dPriceCents: Long = 4990L,
    val creatorPoolRevenueSharePercent: Int = 35,
    val creatorPoolBonusCents: Long = 0L,
    val adsEnabled: Boolean = true,
    val giftsEnabled: Boolean = true,
    val creatorSubsEnabled: Boolean = true,
    val promotionsEnabled: Boolean = true,
    val postPublishCoinsReward: Long = 10L, // 10 moedas ganhas por publicação criada
    val dailyPostCoinsLimit: Int = 10, // Limite diário antifraude de posts bonificados
    val rulesSummaryPt: String = "O uso básico da Zuppy é sempre gratuito. Cada publicação criada rende 10 moedas (sujeito a limite diário antifraude). Assinaturas exibem valor, renovação e opção de cancelamento a qualquer momento antes da confirmação. O fundo mensal de monetização de criadores é alimentado por parte da receita elegível da plataforma — não há valor fixo garantido por visualização.",
    val updatedByUid: String = "",
    val updatedByName: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPremiumSubscription(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val handle: String = "",
    // ACTIVE, CANCELLED, EXPIRED
    val status: String = "ACTIVE",
    val planName: String = "Zuppy Premium Mensal",
    val priceCents: Long = 1990L,
    val autoRenew: Boolean = true,
    val renewsAtMs: Long = 0L,
    val cancelledAtMs: Long = 0L,
    val selectedTheme: String = "MIDNIGHT_NEON",
    val selectedAppIcon: String = "PREMIUM_NEON",
    val profileAccentHex: String = "#00D4FF",
    val profileTagline: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isActive: Boolean
        get() = status == "ACTIVE" && (renewsAtMs == 0L || renewsAtMs > System.currentTimeMillis() || autoRenew)
}

@Keep
@IgnoreExtraProperties
data class UserWallet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val coinBalance: Long = 0L,
    val totalCoinsPurchased: Long = 0L,
    val totalCoinsSpent: Long = 0L,
    val totalGiftsReceivedCoins: Long = 0L,
    val totalCreatorEarnedCents: Long = 0L,
    val parentalControlEnabled: Boolean = false,
    val parentalPinHash: String = "",
    val parentalMonthlyLimitCents: Long = 5000L, // R$ 50,00 padrão se ativado
    val parentalSpentThisMonthCents: Long = 0L,
    val parentalMonthKey: String = "",
    val purchasesBlockedForMinor: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GiftTransaction(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderHandle: String = "",
    val recipientId: String = "",
    val recipientName: String = "",
    // POST, REEL, PROFILE
    val targetType: String = "POST",
    val targetId: String = "",
    val giftId: String = "",
    val giftName: String = "",
    val giftEmoji: String = "✨",
    val coinsAmount: Long = 0L,
    val grossValueCents: Long = 0L,
    val zuppyFeePercent: Int = 20,
    val zuppyFeeCents: Long = 0L,
    val creatorNetCents: Long = 0L,
    // COMPLETED, FLAGGED, REFUNDED
    val status: String = "COMPLETED",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CreatorSubscription(
    @DocumentId val id: String = "",
    val subscriberId: String = "",
    val subscriberName: String = "",
    val subscriberHandle: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val creatorHandle: String = "",
    val priceCents: Long = 1490L,
    val zuppyFeePercent: Int = 15,
    val zuppyFeeCents: Long = 0L,
    val creatorNetCents: Long = 0L,
    // ACTIVE, CANCELLED
    val status: String = "ACTIVE",
    val autoRenew: Boolean = true,
    val renewsAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isActive: Boolean get() = status == "ACTIVE"
}

@Keep
@IgnoreExtraProperties
data class SponsoredAd(
    @DocumentId val id: String = "",
    val advertiserName: String = "",
    val advertiserHandle: String = "",
    val title: String = "",
    val bodyText: String = "",
    val ctaText: String = "Saiba mais",
    // FEED, VIDEO, BOTH
    val placement: String = "FEED",
    // PINK, NEON_BLUE, VIOLET
    val accentColorKey: String = "NEON_BLUE",
    val budgetCents: Long = 0L,
    val impressionsCount: Long = 0L,
    val clicksCount: Long = 0L,
    // ACTIVE, PAUSED, PENDING_REVIEW, ENDED
    val status: String = "ACTIVE",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PostPromotionOrder(
    @DocumentId val id: String = "",
    val postId: String = "",
    val postCaption: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val ownerHandle: String = "",
    // USER, BUSINESS
    val accountType: String = "USER",
    val label: String = "Destaque",
    val objective: String = "Alcance no feed",
    val durationHours: Int = 72,
    val priceCents: Long = 2490L,
    // PENDING_REVIEW, ACTIVE, COMPLETED, REJECTED, REFUNDED
    val status: String = "ACTIVE",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PurchaseReceipt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userHandle: String = "",
    // PREMIUM, COINS, PROMOTION, CREATOR_SUB, GIFT
    val itemType: String = "PREMIUM",
    val itemTitle: String = "",
    val description: String = "",
    val amountCents: Long = 0L,
    val renewalInfo: String = "Compra única",
    val zuppyFeeCents: Long = 0L,
    val creatorNetCents: Long = 0L,
    // COMPLETED, REFUND_REQUESTED, REFUNDED, CANCELLED
    val status: String = "COMPLETED",
    val refundReason: String = "",
    val adminNote: String = "",
    val paymentMode: String = "REGISTRO_ZUPPY",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CreatorPoolSnapshot(
    @DocumentId val id: String = "",
    val monthKey: String = "",
    val grossRevenueCents: Long = 0L,
    val revenueSharePercent: Int = 35,
    val bonusCents: Long = 0L,
    val totalPoolCents: Long = 0L,
    val totalQualifiedViews: Long = 0L,
    val estimatedSharePerViewCents: Long = 0L, // apenas referência histórica/estimada, nunca valor fixo garantido
    val distributed: Boolean = false,
    val updatedByUid: String = "",
    val updatedByName: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class VirtualGiftItem(
    val id: String,
    val name: String,
    val emoji: String,
    val coins: Long,
    val tagline: String
)

data class PremiumThemePreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val accentHex: String
)

object ZuppyGiftCatalog {
    val gifts = listOf(
        VirtualGiftItem("spark", "Faísca da Zupi", "✨", 10L, "Apoio rápido"),
        VirtualGiftItem("neon_heart", "Coração Neon", "💖", 25L, "Muito carinho"),
        VirtualGiftItem("violet_star", "Estrela Roxa", "🌟", 50L, "Destaque no post"),
        VirtualGiftItem("zuppy_crown", "Coroa Zuppy", "👑", 100L, "Fã número 1"),
        VirtualGiftItem("cyber_rocket", "Foguete Cyber", "🚀", 250L, "Impulso épico"),
        VirtualGiftItem("thunder_gem", "Raio Lendário", "⚡", 500L, "Apoio máximo")
    )

    val themePresets = listOf(
        PremiumThemePreset("MIDNIGHT_NEON", "Noite Azul Neon", "Azul-marinho com brilho ciano", "#00D4FF"),
        PremiumThemePreset("ROSE_QUARTZ", "Rosa Elétrico", "Contraste rosa neon vibrante", "#FF2E7E"),
        PremiumThemePreset("VIOLET_CYBER", "Roxo Cyber", "Degradê violeta futurista", "#7C3AED"),
        PremiumThemePreset("AURORA_MIX", "Aurora Zuppy", "Combinação neon completa", "#FF5FA2")
    )

    val appIcons = listOf(
        "DEFAULT" to "Clássico",
        "PREMIUM_NEON" to "Neon Azul",
        "PREMIUM_PINK" to "Rosa Star",
        "PREMIUM_VIOLET" to "Roxo VIP"
    )
}

object PaidFormatting {
    fun currentMonthKey(): String =
        SimpleDateFormat("yyyy-MM", Locale.US).format(Date())

    fun hashPin(uid: String, pin: String): String {
        val raw = "zuppy_pin_v1:${uid.trim()}:${pin.trim()}"
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun receiptStatusLabel(status: String): String = when (status.uppercase(Locale.ROOT)) {
        "COMPLETED" -> "Concluída"
        "ACTIVE" -> "Ativa"
        "PAUSED" -> "Pausada"
        "ENDED" -> "Encerrada"
        "PENDING_REVIEW" -> "Em revisão"
        "REFUND_REQUESTED" -> "Reembolso solicitado"
        "REFUNDED" -> "Reembolsada"
        "CANCELLED" -> "Cancelada"
        "REJECTED" -> "Recusada"
        "FLAGGED" -> "Sinalizada"
        else -> status
    }

    fun itemTypeLabel(type: String): String = when (type.uppercase(Locale.ROOT)) {
        "PREMIUM" -> "Zuppy Premium"
        "COINS" -> "Moedas Zuppy"
        "PROMOTION" -> "Promover publicação"
        "CREATOR_SUB" -> "Clube do Criador"
        "GIFT" -> "Presente virtual"
        else -> "Recurso Zuppy"
    }
}
