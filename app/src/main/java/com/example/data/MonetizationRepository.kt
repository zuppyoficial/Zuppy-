package com.example.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MonetizationRepository(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore
) {
    private val recentViewTimestamps = mutableListOf<Long>()

    private fun requireUid(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Usuário não autenticado.")

    private fun todayKey(): String =
        SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())

    // --- Real-time Observers ---

    fun observeConfig(): Flow<MonetizationConfig> = callbackFlow {
        val reg = db.collection("monetizationConfig").document("global")
            .addSnapshotListener { snap, _ ->
                val cfg = snap?.toObject(MonetizationConfig::class.java) ?: MonetizationConfig()
                trySend(cfg)
            }
        awaitClose { reg.remove() }
    }

    fun observeMyAccount(uid: String): Flow<CreatorMonetizationAccount?> = callbackFlow {
        if (uid.isBlank()) {
            trySend(null)
            awaitClose { }
            return@callbackFlow
        }
        val reg = db.collection("creatorMonetization").document(uid)
            .addSnapshotListener { snap, _ ->
                trySend(snap?.toObject(CreatorMonetizationAccount::class.java))
            }
        awaitClose { reg.remove() }
    }

    fun observeMyPayoutAccount(uid: String): Flow<CreatorPayoutAccount?> = callbackFlow {
        if (uid.isBlank()) {
            trySend(null)
            awaitClose { }
            return@callbackFlow
        }
        val reg = db.collection("creatorMonetization").document(uid)
            .collection("private").document("payoutAccount")
            .addSnapshotListener { snap, _ ->
                trySend(snap?.toObject(CreatorPayoutAccount::class.java))
            }
        awaitClose { reg.remove() }
    }

    fun observeMyViewEvents(uid: String): Flow<List<MonetizationViewEvent>> = callbackFlow {
        if (uid.isBlank()) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val reg = db.collection("monetizationViewEvents")
            .whereEqualTo("creatorId", uid)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(MonetizationViewEvent::class.java) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeMyPayoutRequests(uid: String): Flow<List<PayoutRequest>> = callbackFlow {
        if (uid.isBlank()) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val reg = db.collection("payoutRequests")
            .whereEqualTo("creatorId", uid)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(PayoutRequest::class.java) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeMyAppeals(uid: String): Flow<List<MonetizationAppeal>> = callbackFlow {
        if (uid.isBlank()) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val reg = db.collection("monetizationAppeals")
            .whereEqualTo("creatorId", uid)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(MonetizationAppeal::class.java) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    // --- Admin Observers ---

    fun observeAllAccountsForAdmin(): Flow<List<CreatorMonetizationAccount>> = callbackFlow {
        val reg = db.collection("creatorMonetization")
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(CreatorMonetizationAccount::class.java) }
                    ?.sortedByDescending { it.updatedAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeAllPayoutRequestsForAdmin(): Flow<List<PayoutRequest>> = callbackFlow {
        val reg = db.collection("payoutRequests")
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(PayoutRequest::class.java) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeAllAppealsForAdmin(): Flow<List<MonetizationAppeal>> = callbackFlow {
        val reg = db.collection("monetizationAppeals")
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(MonetizationAppeal::class.java) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeAllViewEventsForAdmin(): Flow<List<MonetizationViewEvent>> = callbackFlow {
        val reg = db.collection("monetizationViewEvents")
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(MonetizationViewEvent::class.java) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeMyEngagementRewards(uid: String): Flow<List<EngagementRewardEvent>> = callbackFlow {
        if (uid.isBlank()) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val reg = db.collection("engagementRewardEvents")
            .whereEqualTo("userId", uid)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(EngagementRewardEvent::class.java) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeAllEngagementRewardsForAdmin(): Flow<List<EngagementRewardEvent>> = callbackFlow {
        val reg = db.collection("engagementRewardEvents")
            .limit(250)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(EngagementRewardEvent::class.java) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    // --- Creator Mutations ---

    suspend fun submitApplication(
        profile: UserProfile,
        followersCount: Long,
        declaredAge: Int,
        birthDateDeclared: String,
        identityConfirmed: Boolean,
        originalContentConfirmed: Boolean,
        existingAccount: CreatorMonetizationAccount?,
        config: MonetizationConfig
    ): Result<Unit> = runCatchingSafe {
        val uid = requireUid()
        require(config.programEnabled) { "O programa de monetização está temporariamente pausado." }
        require(followersCount >= config.minFollowers) {
            "Você precisa de pelo menos ${config.minFollowers} seguidores para solicitar."
        }
        require(profile.activeBadgeType() != null) {
            "Sua conta precisa estar verificada/aprovada antes de solicitar."
        }
        require(declaredAge >= config.minAgeYears) {
            "Idade mínima exigida: ${config.minAgeYears} anos."
        }
        require(identityConfirmed) { "Confirme sua identidade para continuar." }
        require(originalContentConfirmed) { "Confirme que publica conteúdo original." }
        require(!profile.suspended && !profile.banned) {
            "Sua conta possui restrição ativa e não pode ingressar agora."
        }

        val docRef = db.collection("creatorMonetization").document(uid)
        if (existingAccount == null) {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "displayName" to profile.displayName.take(60).ifBlank { "Criador" },
                    "handle" to profile.handle.take(30),
                    "avatarKey" to profile.avatarKey.take(220_000),
                    "status" to "PENDING",
                    "declaredAge" to declaredAge.coerceIn(0, 120),
                    "birthDateDeclared" to birthDateDeclared.trim().take(20),
                    "identityConfirmed" to true,
                    "originalContentConfirmed" to true,
                    "payoutConfigured" to false,
                    "maskedPayoutHint" to "",
                    "followersSnapshot" to followersCount.coerceAtLeast(0L),
                    "verifiedSnapshot" to true,
                    "severeViolationRecent" to false,
                    "validViewsTotal" to 0L,
                    "invalidViewsBlocked" to 0L,
                    "totalEarnedCents" to 0L,
                    "availableBalanceCents" to 0L,
                    "reservedBalanceCents" to 0L,
                    "totalPaidCents" to 0L,
                    "riskScore" to 0,
                    "statusReason" to "",
                    "reviewedByUid" to "",
                    "reviewedByName" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            require(existingAccount.status == "REJECTED") {
                "Já existe uma solicitação ativa ou em análise para esta conta."
            }
            docRef.update(
                mapOf(
                    "declaredAge" to declaredAge.coerceIn(0, 120),
                    "birthDateDeclared" to birthDateDeclared.trim().take(20),
                    "identityConfirmed" to true,
                    "originalContentConfirmed" to true,
                    "followersSnapshot" to followersCount.coerceAtLeast(0L),
                    "verifiedSnapshot" to true,
                    "status" to "PENDING",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    /**
     * Persists the user's declared age/birth date for earning rewards without
     * falsely approving creator payout monetization.
     */
    suspend fun saveDeclaredAge(
        profile: UserProfile,
        existingAccount: CreatorMonetizationAccount?,
        declaredAge: Int,
        birthDateDeclared: String,
        followersCount: Long
    ): Result<Unit> = runCatchingSafe {
        val uid = requireUid()
        val safeAge = declaredAge.coerceIn(0, 120)
        require(safeAge in 13..120) { "Informe uma idade válida (13 a 120 anos)." }
        val docRef = db.collection("creatorMonetization").document(uid)
        if (existingAccount == null) {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "displayName" to profile.displayName.take(60).ifBlank { "Usuário Zuppy" },
                    "handle" to profile.handle.take(30),
                    "avatarKey" to profile.avatarKey.take(220_000),
                    "status" to "PENDING",
                    "declaredAge" to safeAge,
                    "birthDateDeclared" to birthDateDeclared.trim().take(20),
                    "identityConfirmed" to false,
                    "originalContentConfirmed" to false,
                    "payoutConfigured" to false,
                    "maskedPayoutHint" to "",
                    "followersSnapshot" to followersCount.coerceAtLeast(0L),
                    "verifiedSnapshot" to profile.verified,
                    "severeViolationRecent" to false,
                    "validViewsTotal" to 0L,
                    "invalidViewsBlocked" to 0L,
                    "totalEarnedCents" to 0L,
                    "availableBalanceCents" to 0L,
                    "reservedBalanceCents" to 0L,
                    "totalPaidCents" to 0L,
                    "riskScore" to 0,
                    "statusReason" to "",
                    "reviewedByUid" to "",
                    "reviewedByName" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            docRef.update(
                mapOf(
                    "declaredAge" to safeAge,
                    "birthDateDeclared" to birthDateDeclared.trim().take(20),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun savePayoutAccount(
        accountHolderName: String,
        pixKeyType: String,
        pixKeyValue: String,
        bankName: String,
        bankBranch: String,
        bankAccountLast4: String,
        cpfLast4: String,
        identityConfirmed: Boolean,
        existingSummary: CreatorMonetizationAccount?
    ): Result<Unit> = runCatchingSafe {
        val uid = requireUid()
        val cleanHolder = accountHolderName.trim().take(100)
        val cleanType = pixKeyType.uppercase(Locale.ROOT)
        val cleanKey = pixKeyValue.trim().take(120)
        require(cleanHolder.length >= 3) { "Informe o nome completo do titular." }
        require(cleanType in setOf("CPF", "CNPJ", "EMAIL", "PHONE", "RANDOM", "BANK")) { "Tipo de chave inválido." }
        require(cleanKey.isNotBlank() || cleanType == "BANK") { "Informe a chave Pix." }
        require(identityConfirmed) { "Confirme que a conta pertence a você." }

        val masked = if (cleanType == "BANK") {
            "${bankName.trim().take(24)} ••••${bankAccountLast4.filter { it.isDigit() }.takeLast(4)}"
        } else {
            MonetizationFormatting.maskPixKey(cleanType, cleanKey)
        }

        db.collection("creatorMonetization").document(uid)
            .collection("private").document("payoutAccount")
            .set(
                mapOf(
                    "userId" to uid,
                    "accountHolderName" to cleanHolder,
                    "pixKeyType" to cleanType,
                    "pixKeyValue" to cleanKey,
                    "pixKeyMasked" to masked,
                    "bankName" to bankName.trim().take(60),
                    "bankBranch" to bankBranch.filter { it.isDigit() }.take(8),
                    "bankAccountLast4" to bankAccountLast4.filter { it.isDigit() }.takeLast(4),
                    "cpfLast4" to cpfLast4.filter { it.isDigit() }.takeLast(4),
                    "identityConfirmed" to true,
                    "documentVerifiedStatus" to "PENDING",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

        if (existingSummary != null) {
            db.collection("creatorMonetization").document(uid)
                .update(
                    mapOf(
                        "payoutConfigured" to true,
                        "maskedPayoutHint" to "$cleanType · $masked",
                        "identityConfirmed" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }
    }

    suspend fun recordVideoView(
        video: Reel,
        watchSeconds: Int,
        config: MonetizationConfig
    ): Result<Unit> = runCatchingSafe {
        val viewerId = requireUid()
        if (video.id.isBlank() || video.authorId.isBlank()) return@runCatchingSafe
        val dayKey = todayKey()
        val eventId = "${video.id}_${viewerId}_$dayKey".take(128)
        val eventRef = db.collection("monetizationViewEvents").document(eventId)

        // Rapid burst / bot heuristic (more than 12 view submissions in 60s on this device)
        val nowMs = System.currentTimeMillis()
        synchronized(recentViewTimestamps) {
            recentViewTimestamps.removeAll { nowMs - it > 60_000L }
            recentViewTimestamps.add(nowMs)
        }
        val suspiciousBurst = synchronized(recentViewTimestamps) { recentViewTimestamps.size > 12 }

        val (status, reason, earnedCents) = when {
            viewerId == video.authorId -> Triple("REJECTED", "SELF_VIEW", 0L)
            suspiciousBurst -> Triple("FLAGGED", "BOT_PATTERN", 0L)
            watchSeconds < config.minWatchSeconds -> Triple("REJECTED", "SHORT_WATCH", 0L)
            !config.programEnabled -> Triple("REJECTED", "CREATOR_NOT_APPROVED", 0L)
            else -> Triple("VALID", "OK", 0L) // Cálculo feito via fundo mensal proporcional, sem R$ 0,05 fixo garantido
        }

        // Deterministic document ID blocks duplicate daily views per viewer/video.
        eventRef.set(
            mapOf(
                "videoId" to video.id.take(128),
                "videoCaption" to video.caption.trim().take(160),
                "creatorId" to video.authorId.take(128),
                "viewerId" to viewerId,
                "watchSeconds" to watchSeconds.coerceIn(0, 600),
                "dayKey" to dayKey,
                "status" to status,
                "invalidReason" to reason,
                "earnedCents" to earnedCents,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    /**
     * Records a one-time engagement reward for a user on a publication:
     * WATCH = R$ 0,10 (10 cents), COMMENT = R$ 0,10 (10 cents), LIKE = R$ 0,20 (20 cents).
     * Uses a deterministic document ID so the same user cannot earn twice for the same action/post.
     * Returns credited cents (>0) when newly credited, or 0 if already rewarded or blocked.
     */
    suspend fun recordEngagementReward(
        actionType: String,
        targetId: String,
        authorId: String,
        config: MonetizationConfig,
        todayCreditedSoFarCents: Long,
        isEligibleForRewards: Boolean = true
    ): Long {
        if (!config.engagementRewardsEnabled || !isEligibleForRewards) return 0L
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return 0L
        if (targetId.isBlank() || authorId.isBlank()) return 0L
        val cleanAction = actionType.uppercase(Locale.ROOT)
        if (cleanAction !in setOf("WATCH", "COMMENT", "LIKE")) return 0L
        val amountCents = when (cleanAction) {
            "LIKE" -> config.likeRewardCents.coerceIn(0L, 200L)
            "COMMENT" -> config.commentRewardCents.coerceIn(0L, 200L)
            else -> config.watchRewardCents.coerceIn(0L, 200L)
        }
        if (amountCents <= 0L) return 0L

        val eventId = "${cleanAction}_${targetId}_$uid".take(128)
        val ref = db.collection("engagementRewardEvents").document(eventId)

        // Never duplicate or overwrite existing reward event.
        val existing = runCatching { ref.get().await() }.getOrNull()
        if (existing != null && existing.exists()) return 0L

        // Antifraud: block self-engagement.
        if (uid == authorId) return 0L

        // Antifraud: block rapid bursts (>20 reward actions in 60s).
        val nowMs = System.currentTimeMillis()
        val suspiciousBurst = synchronized(recentViewTimestamps) {
            recentViewTimestamps.removeAll { nowMs - it > 60_000L }
            recentViewTimestamps.add(nowMs)
            recentViewTimestamps.size > 20
        }

        val dayKey = todayKey()
        val (status, credited) = when {
            suspiciousBurst -> "BLOCKED_BURST" to 0L
            todayCreditedSoFarCents + amountCents > config.dailyEngagementCapCents -> "BLOCKED_DAILY_CAP" to 0L
            else -> "CREDITED" to amountCents
        }

        return try {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "authorId" to authorId.take(128),
                    "targetId" to targetId.take(128),
                    "actionType" to cleanAction,
                    "amountCents" to credited,
                    "dayKey" to dayKey,
                    "status" to status,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            credited
        } catch (_: Exception) {
            0L
        }
    }

    suspend fun requestWithdrawal(
        account: CreatorMonetizationAccount,
        payoutAccount: CreatorPayoutAccount,
        amountCents: Long,
        config: MonetizationConfig
    ): Result<Unit> = runCatchingSafe {
        val uid = requireUid()
        require(account.isApproved) { "Sua conta não está ativa para saques." }
        require(payoutAccount.identityConfirmed && payoutAccount.pixKeyMasked.isNotBlank()) {
            "Cadastre uma chave Pix ou conta bancária antes de sacar."
        }
        require(amountCents >= config.minWithdrawalCents) {
            "O saque mínimo é ${MonetizationFormatting.formatCentsBrl(config.minWithdrawalCents)}."
        }
        require(amountCents <= account.availableBalanceCents) {
            "Saldo disponível insuficiente para este valor."
        }

        db.collection("payoutRequests").document().set(
            mapOf(
                "creatorId" to uid,
                "creatorName" to account.displayName.take(60),
                "creatorHandle" to account.handle.take(30),
                "amountCents" to amountCents,
                "pixKeyType" to payoutAccount.pixKeyType,
                "pixKeyMasked" to payoutAccount.pixKeyMasked.take(80),
                "accountHolderName" to payoutAccount.accountHolderName.take(100),
                "status" to "PENDING",
                "adminNote" to "",
                "receiptRef" to "",
                "processedByUid" to "",
                "processedByName" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun submitAppeal(
        account: CreatorMonetizationAccount,
        message: String
    ): Result<Unit> = runCatchingSafe {
        val uid = requireUid()
        val cleanMsg = message.trim().take(600)
        require(cleanMsg.length >= 10) { "Descreva seu recurso com pelo menos 10 caracteres." }
        require(account.status in setOf("SUSPENDED", "DEMONETIZED", "REJECTED")) {
            "Não há restrição ativa para recorrer."
        }
        db.collection("monetizationAppeals").document().set(
            mapOf(
                "creatorId" to uid,
                "creatorName" to account.displayName.take(60),
                "creatorHandle" to account.handle.take(30),
                "previousStatus" to account.status,
                "originalReason" to account.statusReason.take(300),
                "appealMessage" to cleanMsg,
                "status" to "PENDING",
                "adminResponse" to "",
                "reviewedByUid" to "",
                "reviewedByName" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // --- Admin Mutations ---

    suspend fun adminSaveConfig(admin: UserProfile, config: MonetizationConfig): Result<Unit> =
        runCatchingSafe {
            val uid = requireUid()
            db.collection("monetizationConfig").document("global").set(
                mapOf(
                    "programEnabled" to config.programEnabled,
                    "ratePerViewCents" to config.ratePerViewCents.coerceIn(0L, 500L),
                    "minFollowers" to config.minFollowers.coerceIn(0L, 10_000_000L),
                    "minAgeYears" to config.minAgeYears.coerceIn(13, 99),
                    "minWithdrawalCents" to config.minWithdrawalCents.coerceIn(100L, 10_000_000L),
                    "minWatchSeconds" to config.minWatchSeconds.coerceIn(3, 180),
                    "maxValidViewsPerUserPerVideoDay" to config.maxValidViewsPerUserPerVideoDay.coerceIn(1, 10),
                    "maxValidViewsPerCreatorPerDay" to config.maxValidViewsPerCreatorPerDay.coerceIn(10, 1_000_000),
                    "maxRiskScoreBeforeReview" to config.maxRiskScoreBeforeReview.coerceIn(10, 100),
                    "engagementRewardsEnabled" to config.engagementRewardsEnabled,
                    "watchRewardCents" to config.watchRewardCents.coerceIn(0L, 200L),
                    "commentRewardCents" to config.commentRewardCents.coerceIn(0L, 200L),
                    "likeRewardCents" to config.likeRewardCents.coerceIn(0L, 200L),
                    "dailyEngagementCapCents" to config.dailyEngagementCapCents.coerceIn(0L, 100_000L),
                    "requireAge18ForRewards" to config.requireAge18ForRewards,
                    "minEngagedDaysWindow" to config.minEngagedDaysWindow.coerceIn(1, 90),
                    "minEngagedActionsLast30Days" to config.minEngagedActionsLast30Days.coerceIn(0, 100),
                    "disclaimerText" to config.disclaimerText.trim().take(320),
                    "updatedByUid" to uid,
                    "updatedByName" to admin.displayName.take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun adminUpdateCreatorStatus(
        admin: UserProfile,
        account: CreatorMonetizationAccount,
        newStatus: String,
        reason: String
    ): Result<Unit> = runCatchingSafe {
        val uid = requireUid()
        require(newStatus in setOf("APPROVED", "REJECTED", "SUSPENDED", "DEMONETIZED"))
        db.collection("creatorMonetization").document(account.userId)
            .update(
                mapOf(
                    "status" to newStatus,
                    "statusReason" to reason.trim().take(300),
                    "reviewedByUid" to uid,
                    "reviewedByName" to admin.displayName.take(80),
                    "reviewedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
    }

    suspend fun adminSyncAuditedMetrics(
        account: CreatorMonetizationAccount,
        allEvents: List<MonetizationViewEvent>,
        allPayouts: List<PayoutRequest>,
        config: MonetizationConfig
    ): Result<Unit> = runCatchingSafe {
        requireUid()
        val creatorEvents = allEvents.filter { it.creatorId == account.userId }
        val creatorPayouts = allPayouts.filter { it.creatorId == account.userId }
        val rawValid = creatorEvents.filter { it.status == "VALID" }
        // Respect configurable daily cap per creator
        val validByDay = rawValid.groupBy { it.dayKey }
        val cappedValid = validByDay.values.flatMap { dayEvents ->
            dayEvents.take(config.maxValidViewsPerCreatorPerDay.coerceAtLeast(10))
        }
        val blockedCount = (creatorEvents.size - cappedValid.size).coerceAtLeast(0).toLong()
        val flaggedCount = creatorEvents.count { it.status == "FLAGGED" || it.invalidReason == "BOT_PATTERN" }
        val selfOrDupCount = creatorEvents.count { it.invalidReason in setOf("SELF_VIEW", "DUPLICATE_DAY") }
        val computedRisk = ((flaggedCount * 20) + (selfOrDupCount * 8)).coerceIn(0, 100)

        val earnedCents = cappedValid.sumOf { it.earnedCents.coerceAtLeast(0L) }
        val paidCents = creatorPayouts.filter { it.status == "PAID" }.sumOf { it.amountCents }
        val reservedCents = creatorPayouts.filter { it.status in setOf("PENDING", "APPROVED") }.sumOf { it.amountCents }
        val availableCents = (earnedCents - paidCents - reservedCents).coerceAtLeast(0L)

        db.collection("creatorMonetization").document(account.userId)
            .update(
                mapOf(
                    "validViewsTotal" to cappedValid.size.toLong(),
                    "invalidViewsBlocked" to blockedCount,
                    "totalEarnedCents" to earnedCents,
                    "totalPaidCents" to paidCents,
                    "reservedBalanceCents" to reservedCents,
                    "availableBalanceCents" to availableCents,
                    "riskScore" to computedRisk,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
    }

    suspend fun adminProcessPayoutRequest(
        admin: UserProfile,
        request: PayoutRequest,
        newStatus: String,
        note: String,
        receiptRef: String
    ): Result<Unit> = runCatchingSafe {
        val uid = requireUid()
        require(newStatus in setOf("APPROVED", "PAID", "REJECTED"))
        db.collection("payoutRequests").document(request.id)
            .update(
                mapOf(
                    "status" to newStatus,
                    "adminNote" to note.trim().take(300),
                    "receiptRef" to receiptRef.trim().take(120),
                    "processedByUid" to uid,
                    "processedByName" to admin.displayName.take(80),
                    "processedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
    }

    suspend fun adminReviewAppeal(
        admin: UserProfile,
        appeal: MonetizationAppeal,
        approve: Boolean,
        response: String
    ): Result<Unit> = runCatchingSafe {
        val uid = requireUid()
        val newStatus = if (approve) "APPROVED" else "REJECTED"
        db.collection("monetizationAppeals").document(appeal.id)
            .update(
                mapOf(
                    "status" to newStatus,
                    "adminResponse" to response.trim().take(300),
                    "reviewedByUid" to uid,
                    "reviewedByName" to admin.displayName.take(80),
                    "reviewedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        if (approve) {
            db.collection("creatorMonetization").document(appeal.creatorId)
                .update(
                    mapOf(
                        "status" to "APPROVED",
                        "statusReason" to "Recurso aprovado: ${response.trim().take(200)}",
                        "reviewedByUid" to uid,
                        "reviewedByName" to admin.displayName.take(80),
                        "reviewedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }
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
