package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

private const val TAG = "ZupiAiRepository"

class ZupiAiRepository(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore,
    private val service: ZupiAiService = ZupiAiService()
) {
    private fun uid(): String = auth.currentUser?.uid.orEmpty()

    fun observeAiConfig(): Flow<AiPlatformConfig> = callbackFlow {
        val reg = db.collection("aiConfig").document("global")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w(TAG, "observeAiConfig error: ${err.message}")
                    trySend(AiPlatformConfig())
                    return@addSnapshotListener
                }
                if (snap == null || !snap.exists()) {
                    trySend(AiPlatformConfig())
                    return@addSnapshotListener
                }
                trySend(
                    AiPlatformConfig(
                        assistantEnabled = snap.getBoolean("assistantEnabled") ?: true,
                        moderationEnabled = snap.getBoolean("moderationEnabled") ?: true,
                        supportEnabled = snap.getBoolean("supportEnabled") ?: true,
                        translationEnabled = snap.getBoolean("translationEnabled") ?: true,
                        accessibilityEnabled = snap.getBoolean("accessibilityEnabled") ?: true,
                        videoCaptionsEnabled = snap.getBoolean("videoCaptionsEnabled") ?: true,
                        dailyLimitPerUser = snap.getLong("dailyLimitPerUser") ?: 25L,
                        monthlyBudgetCents = snap.getLong("monthlyBudgetCents") ?: 50_000L,
                        estimatedCostPerCallMicroBrl = snap.getLong("estimatedCostPerCallMicroBrl") ?: 5_000L,
                        requireHumanReviewSeriousCases = snap.getBoolean("requireHumanReviewSeriousCases") ?: true,
                        noticeText = snap.getString("noticeText").orEmpty().ifBlank { AiPlatformConfig().noticeText },
                        updatedByUid = snap.getString("updatedByUid").orEmpty(),
                        updatedByName = snap.getString("updatedByName").orEmpty(),
                        updatedAt = snap.getTimestamp("updatedAt")
                    )
                )
            }
        awaitClose { reg.remove() }
    }

    fun observeMyAiPrivacy(): Flow<UserAiPrivacySettings> = callbackFlow {
        val currentUid = uid()
        if (currentUid.isBlank()) {
            trySend(UserAiPrivacySettings())
            close()
            return@callbackFlow
        }
        val reg = db.collection("userAiPrivacy").document(currentUid)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null || !snap.exists()) {
                    trySend(UserAiPrivacySettings(userId = currentUid))
                    return@addSnapshotListener
                }
                trySend(
                    UserAiPrivacySettings(
                        userId = currentUid,
                        allowPrivateMessagesTraining = snap.getBoolean("allowPrivateMessagesTraining") ?: false,
                        allowAiSuggestionsLabel = snap.getBoolean("allowAiSuggestionsLabel") ?: true,
                        preferredLanguage = snap.getString("preferredLanguage").orEmpty().ifBlank { "Português" },
                        dailyUsageDate = snap.getString("dailyUsageDate").orEmpty(),
                        dailyUsageCount = snap.getLong("dailyUsageCount") ?: 0L,
                        updatedAt = snap.getTimestamp("updatedAt")
                    )
                )
            }
        awaitClose { reg.remove() }
    }

    fun observeDecisionLogs(): Flow<List<AiDecisionLog>> = callbackFlow {
        val reg = db.collection("aiDecisionLogs")
            .limit(120)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w(TAG, "observeDecisionLogs error: ${err.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents.orEmpty().map { d ->
                    AiDecisionLog(
                        id = d.id,
                        userId = d.getString("userId").orEmpty(),
                        userHandle = d.getString("userHandle").orEmpty(),
                        feature = d.getString("feature").orEmpty(),
                        modelUsed = d.getString("modelUsed").orEmpty(),
                        status = d.getString("status").orEmpty(),
                        decisionSummary = d.getString("decisionSummary").orEmpty(),
                        estimatedCostMicroBrl = d.getLong("estimatedCostMicroBrl") ?: 0L,
                        requiresHumanReview = d.getBoolean("requiresHumanReview") ?: false,
                        createdAt = d.getTimestamp("createdAt")
                    )
                }.sortedByDescending { it.createdAt?.seconds ?: 0L }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeModerationFlags(): Flow<List<AiModerationFlag>> = callbackFlow {
        val reg = db.collection("aiModerationFlags")
            .limit(150)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w(TAG, "observeModerationFlags error: ${err.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents.orEmpty().map { d ->
                    AiModerationFlag(
                        id = d.id,
                        contentType = d.getString("contentType").orEmpty(),
                        contentId = d.getString("contentId").orEmpty(),
                        authorId = d.getString("authorId").orEmpty(),
                        authorHandle = d.getString("authorHandle").orEmpty(),
                        reportedByUid = d.getString("reportedByUid").orEmpty(),
                        snippet = d.getString("snippet").orEmpty(),
                        category = d.getString("category").orEmpty(),
                        severity = d.getString("severity").orEmpty(),
                        confidencePercent = d.getLong("confidencePercent") ?: 0L,
                        explanation = d.getString("explanation").orEmpty(),
                        recommendedAction = d.getString("recommendedAction").orEmpty(),
                        requiresHumanReview = d.getBoolean("requiresHumanReview") ?: true,
                        status = d.getString("status").orEmpty(),
                        reviewerUid = d.getString("reviewerUid").orEmpty(),
                        reviewerName = d.getString("reviewerName").orEmpty(),
                        reviewNotes = d.getString("reviewNotes").orEmpty(),
                        modelUsed = d.getString("modelUsed").orEmpty(),
                        createdAt = d.getTimestamp("createdAt"),
                        reviewedAt = d.getTimestamp("reviewedAt")
                    )
                }.sortedByDescending { it.createdAt?.seconds ?: 0L }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeSupportTickets(isAdmin: Boolean): Flow<List<AiSupportTicket>> = callbackFlow {
        val currentUid = uid()
        if (currentUid.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val query = if (isAdmin) {
            db.collection("aiSupportTickets").limit(120)
        } else {
            db.collection("aiSupportTickets").whereEqualTo("userId", currentUid).limit(50)
        }
        val reg = query.addSnapshotListener { snap, err ->
            if (err != null) {
                Log.w(TAG, "observeSupportTickets error: ${err.message}")
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snap?.documents.orEmpty().map { d ->
                AiSupportTicket(
                    id = d.id,
                    userId = d.getString("userId").orEmpty(),
                    userName = d.getString("userName").orEmpty(),
                    userHandle = d.getString("userHandle").orEmpty(),
                    question = d.getString("question").orEmpty(),
                    aiDraftReply = d.getString("aiDraftReply").orEmpty(),
                    reason = d.getString("reason").orEmpty(),
                    status = d.getString("status").orEmpty(),
                    adminReply = d.getString("adminReply").orEmpty(),
                    handledByName = d.getString("handledByName").orEmpty(),
                    createdAt = d.getTimestamp("createdAt"),
                    updatedAt = d.getTimestamp("updatedAt")
                )
            }.sortedByDescending { it.createdAt?.seconds ?: 0L }
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    suspend fun savePrivacySettings(
        allowPrivateMessagesTraining: Boolean,
        allowAiSuggestionsLabel: Boolean,
        preferredLanguage: String
    ): Result<Unit> = runCatching {
        val currentUid = uid().ifBlank { error("Faça login para salvar preferências de IA.") }
        db.collection("userAiPrivacy").document(currentUid).set(
            mapOf(
                "userId" to currentUid,
                "allowPrivateMessagesTraining" to allowPrivateMessagesTraining,
                "allowAiSuggestionsLabel" to allowAiSuggestionsLabel,
                "preferredLanguage" to preferredLanguage.take(30),
                "updatedAt" to Timestamp.now()
            ),
            SetOptions.merge()
        ).await()
    }

    private suspend fun checkAndReserveQuota(
        config: AiPlatformConfig,
        privacy: UserAiPrivacySettings,
        feature: ZupiAiFeature,
        userHandle: String
    ) {
        if (!config.isFeatureEnabled(feature)) {
            logDecision(feature, "", "BLOCKED_DISABLED", "Recurso desativado pelo Admin.", 0L, false, userHandle)
            error("${feature.label} está temporariamente desativado pela equipe.")
        }
        val today = ZupiAiFormatting.todayDateKey()
        val usedToday = if (privacy.dailyUsageDate == today) privacy.dailyUsageCount else 0L
        if (usedToday >= config.dailyLimitPerUser) {
            logDecision(feature, "", "BLOCKED_LIMIT", "Limite diário atingido ($usedToday/${config.dailyLimitPerUser}).", 0L, false, userHandle)
            error("Você atingiu o limite diário de ${config.dailyLimitPerUser} usos de IA hoje.")
        }
        val currentUid = uid()
        if (currentUid.isNotBlank()) {
            runCatching {
                db.collection("userAiPrivacy").document(currentUid).set(
                    mapOf(
                        "userId" to currentUid,
                        "allowPrivateMessagesTraining" to privacy.allowPrivateMessagesTraining,
                        "allowAiSuggestionsLabel" to privacy.allowAiSuggestionsLabel,
                        "preferredLanguage" to privacy.preferredLanguage,
                        "dailyUsageDate" to today,
                        "dailyUsageCount" to (usedToday + 1L),
                        "updatedAt" to Timestamp.now()
                    ),
                    SetOptions.merge()
                ).await()
            }
        }
    }

    private suspend fun logDecision(
        feature: ZupiAiFeature,
        modelUsed: String,
        status: String,
        summary: String,
        costMicroBrl: Long,
        requiresHumanReview: Boolean,
        userHandle: String
    ) {
        val currentUid = uid().ifBlank { return }
        runCatching {
            val id = UUID.randomUUID().toString()
            db.collection("aiDecisionLogs").document(id).set(
                mapOf(
                    "userId" to currentUid,
                    "userHandle" to userHandle.take(30),
                    "feature" to feature.key,
                    "modelUsed" to modelUsed.take(60),
                    "status" to status,
                    "decisionSummary" to summary.take(240),
                    "estimatedCostMicroBrl" to costMicroBrl.coerceAtLeast(0L),
                    "requiresHumanReview" to requiresHumanReview,
                    "createdAt" to Timestamp.now()
                )
            ).await()
        }
    }

    suspend fun generateCreative(
        config: AiPlatformConfig,
        privacy: UserAiPrivacySettings,
        kind: ZupiCreativeKind,
        topic: String,
        tone: String,
        userHandle: String
    ): Result<ZupiCreativeDraft> = try {
        checkAndReserveQuota(config, privacy, ZupiAiFeature.ASSISTANT, userHandle)
        val draft = service.generateCreativeContent(kind, topic, tone)
        logDecision(
            ZupiAiFeature.ASSISTANT,
            draft.modelUsed,
            "SUCCESS",
            "Rascunho ${kind.label} sugerido por IA (editável).",
            config.estimatedCostPerCallMicroBrl,
            false,
            userHandle
        )
        Result.success(draft)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logDecision(ZupiAiFeature.ASSISTANT, "", "ERROR", e.localizedMessage.orEmpty().take(120), 0L, false, userHandle)
        Result.failure(e)
    }

    suspend fun askSupport(
        config: AiPlatformConfig,
        privacy: UserAiPrivacySettings,
        question: String,
        history: List<Pair<String, String>>,
        userHandle: String
    ): Result<AiSupportReply> = try {
        checkAndReserveQuota(config, privacy, ZupiAiFeature.SUPPORT, userHandle)
        val reply = service.answerSupportQuestion(question, history)
        logDecision(
            ZupiAiFeature.SUPPORT,
            reply.modelUsed,
            "SUCCESS",
            if (reply.needsHuman) "Suporte IA recomendou encaminhamento humano." else "Dúvida simples respondida pela Zupi.",
            config.estimatedCostPerCallMicroBrl,
            reply.needsHuman,
            userHandle
        )
        Result.success(reply)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logDecision(ZupiAiFeature.SUPPORT, "", "ERROR", e.localizedMessage.orEmpty().take(120), 0L, false, userHandle)
        Result.failure(e)
    }

    suspend fun escalateSupportToHuman(
        userName: String,
        userHandle: String,
        question: String,
        aiDraftReply: String,
        reason: String
    ): Result<Unit> = runCatching {
        val currentUid = uid().ifBlank { error("Faça login para abrir chamado.") }
        val id = UUID.randomUUID().toString()
        val now = Timestamp.now()
        db.collection("aiSupportTickets").document(id).set(
            mapOf(
                "userId" to currentUid,
                "userName" to userName.take(60),
                "userHandle" to userHandle.take(30),
                "question" to question.trim().take(1000),
                "aiDraftReply" to aiDraftReply.trim().take(1200),
                "reason" to reason.trim().take(200),
                "status" to "OPEN",
                "adminReply" to "",
                "handledByName" to "",
                "createdAt" to now,
                "updatedAt" to now
            )
        ).await()
    }

    suspend fun translateText(
        config: AiPlatformConfig,
        privacy: UserAiPrivacySettings,
        originalText: String,
        targetLanguage: String,
        userHandle: String
    ): Result<AiTextResult> = try {
        checkAndReserveQuota(config, privacy, ZupiAiFeature.TRANSLATION, userHandle)
        val res = service.translateText(originalText, targetLanguage)
        logDecision(
            ZupiAiFeature.TRANSLATION,
            res.modelUsed,
            "SUCCESS",
            "Tradução solicitada para $targetLanguage.",
            config.estimatedCostPerCallMicroBrl,
            false,
            userHandle
        )
        Result.success(res)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logDecision(ZupiAiFeature.TRANSLATION, "", "ERROR", e.localizedMessage.orEmpty().take(120), 0L, false, userHandle)
        Result.failure(e)
    }

    suspend fun describePhoto(
        config: AiPlatformConfig,
        privacy: UserAiPrivacySettings,
        bitmap: Bitmap,
        extraContext: String,
        userHandle: String
    ): Result<AiTextResult> = try {
        checkAndReserveQuota(config, privacy, ZupiAiFeature.ACCESSIBILITY, userHandle)
        val res = service.describeImageForAccessibility(bitmap, extraContext)
        logDecision(
            ZupiAiFeature.ACCESSIBILITY,
            res.modelUsed,
            "SUCCESS",
            "Descrição de acessibilidade gerada por IA.",
            config.estimatedCostPerCallMicroBrl,
            false,
            userHandle
        )
        Result.success(res)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logDecision(ZupiAiFeature.ACCESSIBILITY, "", "ERROR", e.localizedMessage.orEmpty().take(120), 0L, false, userHandle)
        Result.failure(e)
    }

    suspend fun generateVideoCaptions(
        config: AiPlatformConfig,
        privacy: UserAiPrivacySettings,
        contextText: String,
        musicInfo: String,
        coverBitmap: Bitmap?,
        userHandle: String
    ): Result<AiTextResult> = try {
        checkAndReserveQuota(config, privacy, ZupiAiFeature.VIDEO_CAPTIONS, userHandle)
        val res = service.generateVideoCaptions(contextText, musicInfo, coverBitmap)
        logDecision(
            ZupiAiFeature.VIDEO_CAPTIONS,
            res.modelUsed,
            "SUCCESS",
            "Legenda automática sugerida para Zuppy Vídeo.",
            config.estimatedCostPerCallMicroBrl,
            false,
            userHandle
        )
        Result.success(res)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logDecision(ZupiAiFeature.VIDEO_CAPTIONS, "", "ERROR", e.localizedMessage.orEmpty().take(120), 0L, false, userHandle)
        Result.failure(e)
    }

    suspend fun scanAndFlagForHumanReview(
        config: AiPlatformConfig,
        privacy: UserAiPrivacySettings,
        contentType: String,
        contentId: String,
        authorId: String,
        authorHandle: String,
        textToAnalyze: String,
        userHandle: String
    ): Result<AiModerationResult> = try {
        checkAndReserveQuota(config, privacy, ZupiAiFeature.MODERATION, userHandle)
        // Safeguard: never auto-send private messages to AI moderation without consent.
        if (contentType == "PRIVATE_MESSAGE" && !privacy.allowPrivateMessagesTraining) {
            error("Mensagens privadas não são analisadas sem consentimento explícito.")
        }
        val res = service.moderateContent(contentType, textToAnalyze)
        if (res.flagged) {
            val id = UUID.randomUUID().toString()
            db.collection("aiModerationFlags").document(id).set(
                mapOf(
                    "contentType" to contentType.take(24),
                    "contentId" to contentId.take(128),
                    "authorId" to authorId.take(128),
                    "authorHandle" to authorHandle.take(30),
                    "reportedByUid" to uid(),
                    "snippet" to textToAnalyze.trim().take(280),
                    "category" to res.category,
                    "severity" to res.severity,
                    "confidencePercent" to res.confidencePercent,
                    "explanation" to res.explanation.take(400),
                    "recommendedAction" to res.recommendedAction,
                    "requiresHumanReview" to true, // Sempre exige revisão humana
                    "status" to "PENDING_REVIEW",
                    "reviewerUid" to "",
                    "reviewerName" to "",
                    "reviewNotes" to "",
                    "modelUsed" to res.modelUsed,
                    "createdAt" to Timestamp.now()
                )
            ).await()
        }
        logDecision(
            ZupiAiFeature.MODERATION,
            res.modelUsed,
            "SUCCESS",
            if (res.flagged) "Sinalizado (${res.category}/${res.severity}) para revisão humana." else "Conteúdo sem risco detectado.",
            config.estimatedCostPerCallMicroBrl,
            res.flagged,
            userHandle
        )
        Result.success(res)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logDecision(ZupiAiFeature.MODERATION, "", "ERROR", e.localizedMessage.orEmpty().take(120), 0L, false, userHandle)
        Result.failure(e)
    }

    // --- Admin Controls ---

    suspend fun adminSaveAiConfig(config: AiPlatformConfig, adminName: String): Result<Unit> = runCatching {
        val currentUid = uid().ifBlank { error("Sessão expirada.") }
        db.collection("aiConfig").document("global").set(
            mapOf(
                "assistantEnabled" to config.assistantEnabled,
                "moderationEnabled" to config.moderationEnabled,
                "supportEnabled" to config.supportEnabled,
                "translationEnabled" to config.translationEnabled,
                "accessibilityEnabled" to config.accessibilityEnabled,
                "videoCaptionsEnabled" to config.videoCaptionsEnabled,
                "dailyLimitPerUser" to config.dailyLimitPerUser.coerceIn(1L, 500L),
                "monthlyBudgetCents" to config.monthlyBudgetCents.coerceIn(0L, 100_000_000L),
                "estimatedCostPerCallMicroBrl" to config.estimatedCostPerCallMicroBrl.coerceIn(0L, 1_000_000L),
                "requireHumanReviewSeriousCases" to config.requireHumanReviewSeriousCases,
                "noticeText" to config.noticeText.trim().take(320),
                "updatedByUid" to currentUid,
                "updatedByName" to adminName.take(60),
                "updatedAt" to Timestamp.now()
            )
        ).await()
    }

    suspend fun adminReviewModerationFlag(
        flagId: String,
        newStatus: String,
        notes: String,
        reviewerName: String
    ): Result<Unit> = runCatching {
        val currentUid = uid().ifBlank { error("Sessão expirada.") }
        db.collection("aiModerationFlags").document(flagId).update(
            mapOf(
                "status" to newStatus,
                "reviewNotes" to notes.trim().take(300),
                "reviewerUid" to currentUid,
                "reviewerName" to reviewerName.take(60),
                "reviewedAt" to Timestamp.now()
            )
        ).await()
    }

    suspend fun adminReplySupportTicket(
        ticketId: String,
        reply: String,
        status: String,
        handlerName: String
    ): Result<Unit> = runCatching {
        db.collection("aiSupportTickets").document(ticketId).update(
            mapOf(
                "adminReply" to reply.trim().take(1000),
                "status" to status,
                "handledByName" to handlerName.take(60),
                "updatedAt" to Timestamp.now()
            )
        ).await()
    }
}
