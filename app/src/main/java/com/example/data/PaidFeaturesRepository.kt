package com.example.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlin.math.roundToLong

class PaidFeaturesRepository(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore
) {
    private val recentFinancialActions = mutableListOf<Long>()

    private fun requireUid(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Usuário não autenticado.")

    private fun checkRapidBurstAntifraud() {
        val now = System.currentTimeMillis()
        synchronized(recentFinancialActions) {
            recentFinancialActions.removeAll { now - it > 60_000L }
            require(recentFinancialActions.size < 10) {
                "Muitas operações seguidas detectadas pelo antifraude. Aguarde alguns segundos."
            }
            recentFinancialActions.add(now)
        }
    }

    private fun enforceParentalLimit(
        wallet: UserWallet?,
        amountCents: Long,
        parentalPin: String?
    ) {
        if (wallet == null) return
        if (wallet.purchasesBlockedForMinor) {
            throw IllegalStateException("Compras bloqueadas para conta de menor de idade. Peça liberação no Controle Parental.")
        }
        if (wallet.parentalControlEnabled && amountCents > 0L) {
            if (wallet.parentalPinHash.isNotBlank()) {
                val supplied = parentalPin?.trim().orEmpty()
                require(supplied.length == 4 && PaidFormatting.hashPin(wallet.userId, supplied) == wallet.parentalPinHash) {
                    "PIN do Controle Parental inválido ou não informado."
                }
            }
            val currentMonth = PaidFormatting.currentMonthKey()
            val spentSoFar = if (wallet.parentalMonthKey == currentMonth) wallet.parentalSpentThisMonthCents else 0L
            if (wallet.parentalMonthlyLimitCents > 0L && (spentSoFar + amountCents) > wallet.parentalMonthlyLimitCents) {
                throw IllegalStateException(
                    "Limite mensal do Controle Parental excedido (${MonetizationFormatting.formatCentsBrl(wallet.parentalMonthlyLimitCents)})."
                )
            }
        }
    }

    // --- Real-time Observers ---

    fun observeEconomyConfig(): Flow<PaidEconomyConfig> = callbackFlow {
        val reg = db.collection("paidEconomyConfig").document("global")
            .addSnapshotListener { snap, _ ->
                trySend(snap?.toObject(PaidEconomyConfig::class.java) ?: PaidEconomyConfig())
            }
        awaitClose { reg.remove() }
    }

    fun observeMyPremium(uid: String): Flow<UserPremiumSubscription?> = callbackFlow {
        if (uid.isBlank()) {
            trySend(null); awaitClose { }; return@callbackFlow
        }
        val reg = db.collection("premiumSubscriptions").document(uid)
            .addSnapshotListener { snap, _ ->
                trySend(snap?.toObject(UserPremiumSubscription::class.java))
            }
        awaitClose { reg.remove() }
    }

    fun observeMyWallet(uid: String): Flow<UserWallet?> = callbackFlow {
        if (uid.isBlank()) {
            trySend(null); awaitClose { }; return@callbackFlow
        }
        val reg = db.collection("userWallets").document(uid)
            .addSnapshotListener { snap, _ ->
                trySend(snap?.toObject(UserWallet::class.java))
            }
        awaitClose { reg.remove() }
    }

    fun observeMyReceipts(uid: String): Flow<List<PurchaseReceipt>> = callbackFlow {
        if (uid.isBlank()) {
            trySend(emptyList()); awaitClose { }; return@callbackFlow
        }
        val reg = db.collection("purchaseReceipts")
            .whereEqualTo("userId", uid)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(PurchaseReceipt::class.java) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeMyCreatorSubscriptions(uid: String): Flow<List<CreatorSubscription>> = callbackFlow {
        if (uid.isBlank()) {
            trySend(emptyList()); awaitClose { }; return@callbackFlow
        }
        val reg = db.collection("creatorSubscriptions")
            .whereEqualTo("subscriberId", uid)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(CreatorSubscription::class.java) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeMyReceivedGifts(uid: String): Flow<List<GiftTransaction>> = callbackFlow {
        if (uid.isBlank()) {
            trySend(emptyList()); awaitClose { }; return@callbackFlow
        }
        val reg = db.collection("giftTransactions")
            .whereEqualTo("recipientId", uid)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(GiftTransaction::class.java) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeActiveSponsoredAds(): Flow<List<SponsoredAd>> = callbackFlow {
        val reg = db.collection("sponsoredAds")
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(SponsoredAd::class.java) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeLatestCreatorPool(): Flow<CreatorPoolSnapshot?> = callbackFlow {
        val reg = db.collection("creatorPoolSnapshots")
            .addSnapshotListener { snap, _ ->
                val latest = snap?.documents
                    ?.mapNotNull { it.toObject(CreatorPoolSnapshot::class.java) }
                    ?.maxByOrNull { it.monthKey }
                trySend(latest)
            }
        awaitClose { reg.remove() }
    }

    // --- Admin Observers ---

    fun observeAllReceiptsForAdmin(): Flow<List<PurchaseReceipt>> = callbackFlow {
        val reg = db.collection("purchaseReceipts")
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(PurchaseReceipt::class.java) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeAllPromotionOrdersForAdmin(): Flow<List<PostPromotionOrder>> = callbackFlow {
        val reg = db.collection("postPromotionOrders")
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(PostPromotionOrder::class.java) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeAllPremiumSubsForAdmin(): Flow<List<UserPremiumSubscription>> = callbackFlow {
        val reg = db.collection("premiumSubscriptions")
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(UserPremiumSubscription::class.java) }
                    ?.sortedByDescending { it.updatedAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeAllGiftsForAdmin(): Flow<List<GiftTransaction>> = callbackFlow {
        val reg = db.collection("giftTransactions")
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(GiftTransaction::class.java) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeAllCreatorSubsForAdmin(): Flow<List<CreatorSubscription>> = callbackFlow {
        val reg = db.collection("creatorSubscriptions")
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(CreatorSubscription::class.java) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    // --- User Actions ---

    suspend fun subscribePremium(
        profile: UserProfile,
        config: PaidEconomyConfig,
        wallet: UserWallet?,
        parentalPin: String? = null
    ): Result<Unit> = runCatchingSafe {
        val uid = requireUid()
        require(config.premiumEnabled) { "O Zuppy Premium está temporariamente pausado." }
        checkRapidBurstAntifraud()
        enforceParentalLimit(wallet, config.premiumMonthlyPriceCents, parentalPin)

        val renewsAt = System.currentTimeMillis() + 30L * 24L * 60L * 60L * 1000L
        db.collection("premiumSubscriptions").document(uid).set(
            mapOf(
                "userId" to uid,
                "displayName" to profile.displayName.take(60).ifBlank { "Usuário" },
                "handle" to profile.handle.take(30),
                "status" to "ACTIVE",
                "planName" to "Zuppy Premium Mensal",
                "priceCents" to config.premiumMonthlyPriceCents,
                "autoRenew" to true,
                "renewsAtMs" to renewsAt,
                "cancelledAtMs" to 0L,
                "selectedTheme" to "MIDNIGHT_NEON",
                "selectedAppIcon" to "PREMIUM_NEON",
                "profileAccentHex" to "#00D4FF",
                "profileTagline" to "Membro Zuppy Premium",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        recordReceiptAndMonthlySpend(
            uid = uid,
            profile = profile,
            wallet = wallet,
            itemType = "PREMIUM",
            itemTitle = "Zuppy Premium Mensal",
            description = "Selo especial, temas, ícones e perfil personalizado.",
            amountCents = config.premiumMonthlyPriceCents,
            renewalInfo = "Renovação mensal automática (cancele quando quiser)",
            zuppyFeeCents = config.premiumMonthlyPriceCents,
            creatorNetCents = 0L
        )
    }

    suspend fun updatePremiumPersonalization(
        selectedTheme: String,
        selectedAppIcon: String,
        profileAccentHex: String,
        profileTagline: String
    ): Result<Unit> = runCatchingSafe {
        val uid = requireUid()
        db.collection("premiumSubscriptions").document(uid).update(
            mapOf(
                "selectedTheme" to selectedTheme.take(40),
                "selectedAppIcon" to selectedAppIcon.take(40),
                "profileAccentHex" to profileAccentHex.take(12),
                "profileTagline" to profileTagline.trim().take(60),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun cancelPremiumSubscription(): Result<Unit> = runCatchingSafe {
        val uid = requireUid()
        db.collection("premiumSubscriptions").document(uid).update(
            mapOf(
                "status" to "CANCELLED",
                "autoRenew" to false,
                "cancelledAtMs" to System.currentTimeMillis(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun buyCoinPack(
        profile: UserProfile,
        wallet: UserWallet?,
        coins: Long,
        priceCents: Long,
        packName: String,
        parentalPin: String? = null
    ): Result<Unit> = runCatchingSafe {
        val uid = requireUid()
        require(coins > 0L && priceCents > 0L) { "Pacote inválido." }
        checkRapidBurstAntifraud()
        enforceParentalLimit(wallet, priceCents, parentalPin)

        val monthKey = PaidFormatting.currentMonthKey()
        val prevSpent = if (wallet?.parentalMonthKey == monthKey) wallet.parentalSpentThisMonthCents else 0L
        val newBalance = (wallet?.coinBalance ?: 0L) + coins
        val newPurchased = (wallet?.totalCoinsPurchased ?: 0L) + coins

        db.collection("userWallets").document(uid).set(
            mapOf(
                "userId" to uid,
                "coinBalance" to newBalance,
                "totalCoinsPurchased" to newPurchased,
                "totalCoinsSpent" to (wallet?.totalCoinsSpent ?: 0L),
                "totalGiftsReceivedCoins" to (wallet?.totalGiftsReceivedCoins ?: 0L),
                "totalCreatorEarnedCents" to (wallet?.totalCreatorEarnedCents ?: 0L),
                "parentalControlEnabled" to (wallet?.parentalControlEnabled ?: false),
                "parentalPinHash" to (wallet?.parentalPinHash.orEmpty()),
                "parentalMonthlyLimitCents" to (wallet?.parentalMonthlyLimitCents ?: 5000L),
                "parentalSpentThisMonthCents" to (prevSpent + priceCents),
                "parentalMonthKey" to monthKey,
                "purchasesBlockedForMinor" to (wallet?.purchasesBlockedForMinor ?: false),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        recordReceiptInternal(
            uid = uid,
            profile = profile,
            itemType = "COINS",
            itemTitle = packName,
            description = "$coins moedas Zuppy adicionadas à sua carteira para presentes virtuais.",
            amountCents = priceCents,
            renewalInfo = "Compra única (sem renovação)",
            zuppyFeeCents = priceCents,
            creatorNetCents = 0L
        )
    }

    /**
     * Awards bonus Zuppy Coins (default 10 moedas) when a creator publishes a post.
     * Preserves all parental-control and spending fields on the wallet document.
     */
    suspend fun grantPostPublishCoins(
        wallet: UserWallet?,
        coins: Long
    ): Result<Long> = runCatching {
        val uid = requireUid()
        val reward = coins.coerceIn(0L, 100L)
        if (reward <= 0L) return@runCatching 0L
        val monthKey = PaidFormatting.currentMonthKey()
        val prevBalance = wallet?.coinBalance ?: 0L
        db.collection("userWallets").document(uid).set(
            mapOf(
                "userId" to uid,
                "coinBalance" to (prevBalance + reward),
                "totalCoinsPurchased" to (wallet?.totalCoinsPurchased ?: 0L),
                "totalCoinsSpent" to (wallet?.totalCoinsSpent ?: 0L),
                "totalGiftsReceivedCoins" to (wallet?.totalGiftsReceivedCoins ?: 0L),
                "totalCreatorEarnedCents" to (wallet?.totalCreatorEarnedCents ?: 0L),
                "parentalControlEnabled" to (wallet?.parentalControlEnabled ?: false),
                "parentalPinHash" to (wallet?.parentalPinHash.orEmpty()),
                "parentalMonthlyLimitCents" to (wallet?.parentalMonthlyLimitCents ?: 5000L),
                "parentalSpentThisMonthCents" to (wallet?.parentalSpentThisMonthCents ?: 0L),
                "parentalMonthKey" to (wallet?.parentalMonthKey.orEmpty().ifBlank { monthKey }),
                "purchasesBlockedForMinor" to (wallet?.purchasesBlockedForMinor ?: false),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        reward
    }

    suspend fun sendVirtualGift(
        sender: UserProfile,
        senderWallet: UserWallet?,
        recipientId: String,
        recipientName: String,
        targetType: String,
        targetId: String,
        gift: VirtualGiftItem,
        config: PaidEconomyConfig
    ): Result<Unit> = runCatchingSafe {
        val uid = requireUid()
        require(config.giftsEnabled) { "Presentes virtuais estão temporariamente desativados." }
        require(recipientId.isNotBlank() && recipientId != uid) {
            "Antifraude: não é permitido enviar presente para a própria conta."
        }
        checkRapidBurstAntifraud()
        val currentCoins = senderWallet?.coinBalance ?: 0L
        require(currentCoins >= gift.coins) {
            "Saldo insuficiente (${currentCoins} moedas). Adquira mais moedas na Loja Zuppy."
        }

        val grossCents = (gift.coins * config.coinUnitValueCents.coerceAtLeast(1L))
        val feePct = config.zuppyGiftFeePercent.coerceIn(0, 80)
        val feeCents = (grossCents * feePct / 100.0).roundToLong()
        val netCents = (grossCents - feeCents).coerceAtLeast(0L)

        // Debit sender wallet
        db.collection("userWallets").document(uid).update(
            mapOf(
                "coinBalance" to (currentCoins - gift.coins).coerceAtLeast(0L),
                "totalCoinsSpent" to ((senderWallet?.totalCoinsSpent ?: 0L) + gift.coins),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        // Create gift transaction record
        db.collection("giftTransactions").document().set(
            mapOf(
                "senderId" to uid,
                "senderName" to sender.displayName.take(60).ifBlank { "Usuário" },
                "senderHandle" to sender.handle.take(30),
                "recipientId" to recipientId.take(128),
                "recipientName" to recipientName.take(60).ifBlank { "Criador" },
                "targetType" to targetType.take(20),
                "targetId" to targetId.take(128),
                "giftId" to gift.id,
                "giftName" to gift.name,
                "giftEmoji" to gift.emoji,
                "coinsAmount" to gift.coins,
                "grossValueCents" to grossCents,
                "zuppyFeePercent" to feePct,
                "zuppyFeeCents" to feeCents,
                "creatorNetCents" to netCents,
                "status" to "COMPLETED",
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()

        recordReceiptInternal(
            uid = uid,
            profile = sender,
            itemType = "GIFT",
            itemTitle = "${gift.emoji} ${gift.name}",
            description = "Enviado para $recipientName (${gift.coins} moedas · taxa Zuppy $feePct%).",
            amountCents = grossCents,
            renewalInfo = "Envio único",
            zuppyFeeCents = feeCents,
            creatorNetCents = netCents
        )
    }

    suspend fun subscribeToCreator(
        subscriber: UserProfile,
        wallet: UserWallet?,
        creator: UserProfile,
        config: PaidEconomyConfig,
        parentalPin: String? = null
    ): Result<Unit> = runCatchingSafe {
        val uid = requireUid()
        val creatorId = creator.uid.ifBlank { creator.id }
        require(config.creatorSubsEnabled) { "Assinaturas de criadores estão pausadas." }
        require(creatorId.isNotBlank() && creatorId != uid) {
            "Antifraude: não é possível assinar o próprio perfil."
        }
        checkRapidBurstAntifraud()
        val price = config.creatorSubDefaultPriceCents.coerceAtLeast(100L)
        enforceParentalLimit(wallet, price, parentalPin)

        val feePct = config.zuppyCreatorSubFeePercent.coerceIn(0, 80)
        val feeCents = (price * feePct / 100.0).roundToLong()
        val netCents = (price - feeCents).coerceAtLeast(0L)
        val renewsAt = System.currentTimeMillis() + 30L * 24L * 60L * 60L * 1000L
        val docId = "${uid}_$creatorId".take(128)

        db.collection("creatorSubscriptions").document(docId).set(
            mapOf(
                "subscriberId" to uid,
                "subscriberName" to subscriber.displayName.take(60),
                "subscriberHandle" to subscriber.handle.take(30),
                "creatorId" to creatorId,
                "creatorName" to creator.displayName.take(60),
                "creatorHandle" to creator.handle.take(30),
                "priceCents" to price,
                "zuppyFeePercent" to feePct,
                "zuppyFeeCents" to feeCents,
                "creatorNetCents" to netCents,
                "status" to "ACTIVE",
                "autoRenew" to true,
                "renewsAtMs" to renewsAt,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        recordReceiptAndMonthlySpend(
            uid = uid,
            profile = subscriber,
            wallet = wallet,
            itemType = "CREATOR_SUB",
            itemTitle = "Clube @${creator.handle.ifBlank { creator.displayName }}",
            description = "Apoio mensal ao criador (taxa Zuppy $feePct%).",
            amountCents = price,
            renewalInfo = "Renovação mensal automática (cancele quando quiser)",
            zuppyFeeCents = feeCents,
            creatorNetCents = netCents
        )
    }

    suspend fun cancelCreatorSubscription(subId: String): Result<Unit> = runCatchingSafe {
        requireUid()
        db.collection("creatorSubscriptions").document(subId).update(
            mapOf(
                "status" to "CANCELLED",
                "autoRenew" to false,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun createPostPromotionOrder(
        owner: UserProfile,
        wallet: UserWallet?,
        post: Post,
        label: String,
        objective: String,
        accountType: String,
        durationHours: Int,
        config: PaidEconomyConfig,
        parentalPin: String? = null
    ): Result<Unit> = runCatchingSafe {
        val uid = requireUid()
        require(config.promotionsEnabled) { "Promoção de publicações está temporariamente pausada." }
        checkRapidBurstAntifraud()
        val price = when (durationHours) {
            24 -> config.promotePost24hPriceCents
            168 -> config.promotePost7dPriceCents
            else -> config.promotePost72hPriceCents
        }
        enforceParentalLimit(wallet, price, parentalPin)

        db.collection("postPromotionOrders").document().set(
            mapOf(
                "postId" to post.id.take(128),
                "postCaption" to post.caption.trim().take(120),
                "ownerId" to uid,
                "ownerName" to owner.displayName.take(60),
                "ownerHandle" to owner.handle.take(30),
                "accountType" to if (accountType == "BUSINESS") "BUSINESS" else "USER",
                "label" to label.trim().take(30),
                "objective" to objective.trim().take(60),
                "durationHours" to durationHours.coerceIn(24, 720),
                "priceCents" to price,
                "status" to "PENDING_REVIEW",
                "adminNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        recordReceiptAndMonthlySpend(
            uid = uid,
            profile = owner,
            wallet = wallet,
            itemType = "PROMOTION",
            itemTitle = "Promover publicação ($durationHours h)",
            description = "$label · $objective · sujeito à revisão da equipe.",
            amountCents = price,
            renewalInfo = "Compra única",
            zuppyFeeCents = price,
            creatorNetCents = 0L
        )
    }

    suspend fun saveParentalControls(
        wallet: UserWallet?,
        enabled: Boolean,
        newPin: String?,
        monthlyLimitCents: Long,
        blockMinorPurchases: Boolean
    ): Result<Unit> = runCatchingSafe {
        val uid = requireUid()
        val pinHash = if (!newPin.isNullOrBlank()) {
            require(newPin.length == 4 && newPin.all(Char::isDigit)) { "O PIN deve ter 4 dígitos numéricos." }
            PaidFormatting.hashPin(uid, newPin)
        } else {
            wallet?.parentalPinHash.orEmpty()
        }
        db.collection("userWallets").document(uid).set(
            mapOf(
                "userId" to uid,
                "coinBalance" to (wallet?.coinBalance ?: 0L),
                "totalCoinsPurchased" to (wallet?.totalCoinsPurchased ?: 0L),
                "totalCoinsSpent" to (wallet?.totalCoinsSpent ?: 0L),
                "totalGiftsReceivedCoins" to (wallet?.totalGiftsReceivedCoins ?: 0L),
                "totalCreatorEarnedCents" to (wallet?.totalCreatorEarnedCents ?: 0L),
                "parentalControlEnabled" to enabled,
                "parentalPinHash" to pinHash,
                "parentalMonthlyLimitCents" to monthlyLimitCents.coerceIn(0L, 10_000_000L),
                "parentalSpentThisMonthCents" to (wallet?.parentalSpentThisMonthCents ?: 0L),
                "parentalMonthKey" to (wallet?.parentalMonthKey?.ifBlank { PaidFormatting.currentMonthKey() }
                    ?: PaidFormatting.currentMonthKey()),
                "purchasesBlockedForMinor" to blockMinorPurchases,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun requestRefund(receipt: PurchaseReceipt, reason: String): Result<Unit> = runCatchingSafe {
        requireUid()
        val clean = reason.trim().take(300)
        require(clean.length >= 5) { "Explique brevemente o motivo do reembolso." }
        db.collection("purchaseReceipts").document(receipt.id).update(
            mapOf(
                "status" to "REFUND_REQUESTED",
                "refundReason" to clean,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun recordAdImpression(adId: String) {
        runCatching {
            db.collection("sponsoredAds").document(adId).update(
                "impressionsCount", FieldValue.increment(1L)
            ).await()
        }
    }

    suspend fun recordAdClick(adId: String) {
        runCatching {
            db.collection("sponsoredAds").document(adId).update(
                "clicksCount", FieldValue.increment(1L)
            ).await()
        }
    }

    // --- Admin Actions ---

    suspend fun adminSaveEconomyConfig(admin: UserProfile, config: PaidEconomyConfig): Result<Unit> =
        runCatchingSafe {
            val uid = requireUid()
            db.collection("paidEconomyConfig").document("global").set(
                mapOf(
                    "premiumEnabled" to config.premiumEnabled,
                    "premiumMonthlyPriceCents" to config.premiumMonthlyPriceCents.coerceIn(100L, 100_000L),
                    "premiumBenefitsText" to config.premiumBenefitsText.trim().take(400),
                    "coinPackSmallCoins" to config.coinPackSmallCoins.coerceIn(10L, 100_000L),
                    "coinPackSmallPriceCents" to config.coinPackSmallPriceCents.coerceIn(100L, 100_000L),
                    "coinPackMediumCoins" to config.coinPackMediumCoins.coerceIn(10L, 200_000L),
                    "coinPackMediumPriceCents" to config.coinPackMediumPriceCents.coerceIn(100L, 200_000L),
                    "coinPackLargeCoins" to config.coinPackLargeCoins.coerceIn(10L, 500_000L),
                    "coinPackLargePriceCents" to config.coinPackLargePriceCents.coerceIn(100L, 500_000L),
                    "coinUnitValueCents" to config.coinUnitValueCents.coerceIn(1L, 100L),
                    "postPublishCoinsReward" to config.postPublishCoinsReward.coerceIn(0L, 100L),
                    "dailyPostCoinsLimit" to config.dailyPostCoinsLimit.coerceIn(1, 50),
                    "zuppyGiftFeePercent" to config.zuppyGiftFeePercent.coerceIn(0, 80),
                    "zuppyCreatorSubFeePercent" to config.zuppyCreatorSubFeePercent.coerceIn(0, 80),
                    "creatorSubDefaultPriceCents" to config.creatorSubDefaultPriceCents.coerceIn(100L, 100_000L),
                    "promotePost24hPriceCents" to config.promotePost24hPriceCents.coerceIn(100L, 500_000L),
                    "promotePost72hPriceCents" to config.promotePost72hPriceCents.coerceIn(100L, 500_000L),
                    "promotePost7dPriceCents" to config.promotePost7dPriceCents.coerceIn(100L, 1_000_000L),
                    "creatorPoolRevenueSharePercent" to config.creatorPoolRevenueSharePercent.coerceIn(5, 80),
                    "creatorPoolBonusCents" to config.creatorPoolBonusCents.coerceIn(0L, 100_000_000L),
                    "adsEnabled" to config.adsEnabled,
                    "giftsEnabled" to config.giftsEnabled,
                    "creatorSubsEnabled" to config.creatorSubsEnabled,
                    "promotionsEnabled" to config.promotionsEnabled,
                    "rulesSummaryPt" to config.rulesSummaryPt.trim().take(600),
                    "updatedByUid" to uid,
                    "updatedByName" to admin.displayName.take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun adminSaveSponsoredAd(admin: UserProfile, ad: SponsoredAd): Result<Unit> =
        runCatchingSafe {
            val uid = requireUid()
            val ref = if (ad.id.isBlank()) db.collection("sponsoredAds").document()
            else db.collection("sponsoredAds").document(ad.id)
            ref.set(
                mapOf(
                    "advertiserName" to ad.advertiserName.trim().take(60),
                    "advertiserHandle" to ad.advertiserHandle.trim().removePrefix("@").take(30),
                    "title" to ad.title.trim().take(80),
                    "bodyText" to ad.bodyText.trim().take(260),
                    "ctaText" to ad.ctaText.trim().take(30).ifBlank { "Saiba mais" },
                    "placement" to ad.placement.takeIf { it in setOf("FEED", "VIDEO", "BOTH") }.orEmpty().ifBlank { "FEED" },
                    "accentColorKey" to ad.accentColorKey.takeIf { it in setOf("PINK", "NEON_BLUE", "VIOLET") }.orEmpty().ifBlank { "NEON_BLUE" },
                    "budgetCents" to ad.budgetCents.coerceAtLeast(0L),
                    "impressionsCount" to ad.impressionsCount,
                    "clicksCount" to ad.clicksCount,
                    "status" to ad.status.takeIf { it in setOf("ACTIVE", "PAUSED", "PENDING_REVIEW", "ENDED") }.orEmpty().ifBlank { "ACTIVE" },
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun adminToggleAdStatus(adId: String, newStatus: String): Result<Unit> =
        runCatchingSafe {
            requireUid()
            require(newStatus in setOf("ACTIVE", "PAUSED", "ENDED"))
            db.collection("sponsoredAds").document(adId).update(
                mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun adminDeleteAd(adId: String): Result<Unit> = runCatchingSafe {
        requireUid()
        db.collection("sponsoredAds").document(adId).delete().await()
    }

    suspend fun adminProcessRefund(
        receipt: PurchaseReceipt,
        approve: Boolean,
        note: String
    ): Result<Unit> = runCatchingSafe {
        requireUid()
        db.collection("purchaseReceipts").document(receipt.id).update(
            mapOf(
                "status" to if (approve) "REFUNDED" else "COMPLETED",
                "adminNote" to note.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun adminUpdatePromotionOrderStatus(
        orderId: String,
        newStatus: String,
        note: String
    ): Result<Unit> = runCatchingSafe {
        requireUid()
        require(newStatus in setOf("ACTIVE", "REJECTED", "COMPLETED", "REFUNDED"))
        db.collection("postPromotionOrders").document(orderId).update(
            mapOf(
                "status" to newStatus,
                "adminNote" to note.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun adminPublishMonthlyCreatorPool(
        admin: UserProfile,
        monthKey: String,
        grossRevenueCents: Long,
        revenueSharePercent: Int,
        bonusCents: Long,
        totalQualifiedViews: Long
    ): Result<Unit> = runCatchingSafe {
        val uid = requireUid()
        val pct = revenueSharePercent.coerceIn(5, 80)
        val poolFromRev = (grossRevenueCents.coerceAtLeast(0L) * pct / 100.0).roundToLong()
        val totalPool = poolFromRev + bonusCents.coerceAtLeast(0L)
        val estPerView = if (totalQualifiedViews > 0L) (totalPool / totalQualifiedViews) else 0L

        db.collection("creatorPoolSnapshots").document(monthKey).set(
            mapOf(
                "monthKey" to monthKey,
                "grossRevenueCents" to grossRevenueCents.coerceAtLeast(0L),
                "revenueSharePercent" to pct,
                "bonusCents" to bonusCents.coerceAtLeast(0L),
                "totalPoolCents" to totalPool,
                "totalQualifiedViews" to totalQualifiedViews.coerceAtLeast(0L),
                "estimatedSharePerViewCents" to estPerView,
                "distributed" to false,
                "updatedByUid" to uid,
                "updatedByName" to admin.displayName.take(80),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // --- Helpers ---

    private suspend fun recordReceiptAndMonthlySpend(
        uid: String,
        profile: UserProfile,
        wallet: UserWallet?,
        itemType: String,
        itemTitle: String,
        description: String,
        amountCents: Long,
        renewalInfo: String,
        zuppyFeeCents: Long,
        creatorNetCents: Long
    ) {
        val monthKey = PaidFormatting.currentMonthKey()
        val prevSpent = if (wallet?.parentalMonthKey == monthKey) wallet.parentalSpentThisMonthCents else 0L
        db.collection("userWallets").document(uid).set(
            mapOf(
                "userId" to uid,
                "coinBalance" to (wallet?.coinBalance ?: 0L),
                "totalCoinsPurchased" to (wallet?.totalCoinsPurchased ?: 0L),
                "totalCoinsSpent" to (wallet?.totalCoinsSpent ?: 0L),
                "totalGiftsReceivedCoins" to (wallet?.totalGiftsReceivedCoins ?: 0L),
                "totalCreatorEarnedCents" to (wallet?.totalCreatorEarnedCents ?: 0L),
                "parentalControlEnabled" to (wallet?.parentalControlEnabled ?: false),
                "parentalPinHash" to (wallet?.parentalPinHash.orEmpty()),
                "parentalMonthlyLimitCents" to (wallet?.parentalMonthlyLimitCents ?: 5000L),
                "parentalSpentThisMonthCents" to (prevSpent + amountCents),
                "parentalMonthKey" to monthKey,
                "purchasesBlockedForMinor" to (wallet?.purchasesBlockedForMinor ?: false),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        recordReceiptInternal(
            uid = uid,
            profile = profile,
            itemType = itemType,
            itemTitle = itemTitle,
            description = description,
            amountCents = amountCents,
            renewalInfo = renewalInfo,
            zuppyFeeCents = zuppyFeeCents,
            creatorNetCents = creatorNetCents
        )
    }

    private suspend fun recordReceiptInternal(
        uid: String,
        profile: UserProfile,
        itemType: String,
        itemTitle: String,
        description: String,
        amountCents: Long,
        renewalInfo: String,
        zuppyFeeCents: Long,
        creatorNetCents: Long
    ) {
        db.collection("purchaseReceipts").document().set(
            mapOf(
                "userId" to uid,
                "userName" to profile.displayName.take(60).ifBlank { "Usuário" },
                "userHandle" to profile.handle.take(30),
                "itemType" to itemType,
                "itemTitle" to itemTitle.take(80),
                "description" to description.take(260),
                "amountCents" to amountCents.coerceAtLeast(0L),
                "renewalInfo" to renewalInfo.take(120),
                "zuppyFeeCents" to zuppyFeeCents.coerceAtLeast(0L),
                "creatorNetCents" to creatorNetCents.coerceAtLeast(0L),
                "status" to "COMPLETED",
                "refundReason" to "",
                "adminNote" to "",
                "paymentMode" to "REGISTRO_ZUPPY",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    private suspend inline fun runCatchingSafe(block: suspend () -> Unit): Result<Unit> = try {
        block()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
