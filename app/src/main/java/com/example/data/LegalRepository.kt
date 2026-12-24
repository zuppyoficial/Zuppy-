package com.example.data

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class LegalRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun <T> Flow<T>.logSafe(
        op: OperationType,
        path: String,
        expectedUid: String? = null
    ): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            if (expectedUid == null || auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(firestoreError ?: error, op, path)
            }
            throw error
        }

    /**
     * Publicly readable current legal documents merged over factual defaults so documents are
     * always available even before the Principal Admin publishes an edit.
     */
    fun observeLegalDocuments(): Flow<Map<String, LegalDocument>> =
        db.collection("legalDocuments")
            .snapshots()
            .map { snap ->
                val merged = DefaultLegalDocuments.defaultMap().toMutableMap()
                snap.toObjects(LegalDocument::class.java, est).forEach { doc ->
                    val key = doc.effectiveId
                    if (key.isNotBlank() && doc.content.isNotBlank()) {
                        merged[key] = doc.copy(docId = key)
                    }
                }
                merged.toMap()
            }
            .logSafe(OperationType.LIST, "legalDocuments")

    fun observeDocumentVersions(docId: String): Flow<List<LegalDocumentVersion>> =
        db.collection("legalDocuments")
            .document(docId)
            .collection("versions")
            .snapshots()
            .map { snap ->
                snap.toObjects(LegalDocumentVersion::class.java, est)
                    .sortedByDescending { it.versionNumber }
            }
            .logSafe(OperationType.LIST, "legalDocuments/$docId/versions")

    fun observeUserAcceptances(uid: String): Flow<List<LegalAcceptance>> {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            return flowOf(emptyList())
        }
        return db.collection("legalAcceptances")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(LegalAcceptance::class.java, est)
                    .sortedByDescending { it.acceptedAt ?: Timestamp(0, 0) }
            }
            .logSafe(OperationType.LIST, "legalAcceptances", expectedUid = uid)
    }

    fun observeAllAcceptancesForAdmin(expectedUid: String? = null): Flow<List<LegalAcceptance>> =
        db.collection("legalAcceptances")
            .snapshots()
            .map { snap ->
                snap.toObjects(LegalAcceptance::class.java, est)
                    .sortedByDescending { it.acceptedAt ?: Timestamp(0, 0) }
            }
            .logSafe(OperationType.LIST, "legalAcceptances/admin", expectedUid = expectedUid)

    fun observeUserDataRequests(uid: String): Flow<List<DataRequest>> {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            return flowOf(emptyList())
        }
        return db.collection("dataRequests")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(DataRequest::class.java, est)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logSafe(OperationType.LIST, "dataRequests", expectedUid = uid)
    }

    fun observeAllDataRequestsForAdmin(expectedUid: String? = null): Flow<List<DataRequest>> =
        db.collection("dataRequests")
            .snapshots()
            .map { snap ->
                snap.toObjects(DataRequest::class.java, est)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logSafe(OperationType.LIST, "dataRequests/admin", expectedUid = expectedUid)

    /**
     * Records immutable acceptance entries with server timestamp, document version, and user identity.
     * Privacy Policy acknowledgment is strictly separated from optional communications consent.
     */
    suspend fun recordAcceptances(
        user: FirebaseUser,
        termsDoc: LegalDocument?,
        privacyDoc: LegalDocument?,
        optionalCommunicationsGranted: Boolean?,
        optionalDocVersion: LegalDocument? = null
    ): Result<Unit> = runCatchingLegal(OperationType.CREATE, "legalAcceptances") {
        val uid = user.uid
        val email = ZuppyRepository.normalizeEmail(user.email)
        val displayName = (user.displayName ?: "Usuário Zuppy").trim().ifBlank { "Usuário Zuppy" }.take(80)

        val candidates = buildList<Pair<String, Map<String, Any>>> {
            if (termsDoc != null) {
                val id = LegalPolicyRules.acceptanceDocId(
                    docId = termsDoc.effectiveId,
                    uid = uid,
                    kind = AcceptanceKind.REQUIRED_TERMS.key,
                    versionNumber = termsDoc.versionNumber
                )
                add(
                    id to mapOf(
                        "userId" to uid,
                        "userEmail" to email,
                        "userName" to displayName,
                        "docId" to termsDoc.effectiveId,
                        "version" to termsDoc.version,
                        "versionNumber" to termsDoc.versionNumber,
                        "kind" to AcceptanceKind.REQUIRED_TERMS.key,
                        "optionalConsentGranted" to false,
                        "acceptedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (privacyDoc != null) {
                val id = LegalPolicyRules.acceptanceDocId(
                    docId = privacyDoc.effectiveId,
                    uid = uid,
                    kind = AcceptanceKind.PRIVACY_ACKNOWLEDGMENT.key,
                    versionNumber = privacyDoc.versionNumber
                )
                add(
                    id to mapOf(
                        "userId" to uid,
                        "userEmail" to email,
                        "userName" to displayName,
                        "docId" to privacyDoc.effectiveId,
                        "version" to privacyDoc.version,
                        "versionNumber" to privacyDoc.versionNumber,
                        "kind" to AcceptanceKind.PRIVACY_ACKNOWLEDGMENT.key,
                        "optionalConsentGranted" to false,
                        "acceptedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (optionalCommunicationsGranted != null && optionalDocVersion != null) {
                val id = LegalPolicyRules.acceptanceDocId(
                    docId = optionalDocVersion.effectiveId,
                    uid = uid,
                    kind = AcceptanceKind.OPTIONAL_COMMUNICATIONS.key,
                    versionNumber = optionalDocVersion.versionNumber
                )
                add(
                    id to mapOf(
                        "userId" to uid,
                        "userEmail" to email,
                        "userName" to displayName,
                        "docId" to optionalDocVersion.effectiveId,
                        "version" to optionalDocVersion.version,
                        "versionNumber" to optionalDocVersion.versionNumber,
                        "kind" to AcceptanceKind.OPTIONAL_COMMUNICATIONS.key,
                        "optionalConsentGranted" to optionalCommunicationsGranted,
                        "acceptedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }.distinctBy { it.first }

        if (candidates.isEmpty()) return@runCatchingLegal

        // legalAcceptances are strictly immutable (allow update, delete: if false).
        // Calling set() on an existing deterministic doc ID evaluates as an update and fails
        // the whole batch with PERMISSION_DENIED (e.g., when an existing user signs in again).
        val existingIds = db.collection("legalAcceptances")
            .whereEqualTo("userId", uid)
            .get()
            .await()
            .documents
            .map { it.id }
            .toSet()

        val toWrite = candidates.filter { (id, _) -> id !in existingIds }
        if (toWrite.isEmpty()) return@runCatchingLegal

        val batch = db.batch()
        toWrite.forEach { (id, payload) ->
            batch.set(db.collection("legalAcceptances").document(id), payload)
        }
        batch.commit().await()
    }

    /**
     * Publishes a new version of a legal/institutional document.
     * - Archives the previous baseline version if the versions subcollection is empty (never loses v1.0).
     * - Creates an immutable version snapshot document for the new release.
     * - Updates the active document and logs an immutable audit log entry.
     */
    suspend fun publishLegalDocumentUpdate(
        updated: LegalDocument,
        adminUser: FirebaseUser,
        adminDisplayName: String,
        previousDoc: LegalDocument?
    ): Result<Unit> = runCatchingLegal(OperationType.WRITE, "legalDocuments/${updated.effectiveId}") {
        val docId = updated.effectiveId
        require(docId.isNotBlank()) { "Documento inválido." }
        require(updated.title.trim().length in 2..120) { "Informe um título válido." }
        require(updated.version.trim().length in 1..20) { "Informe o número da versão (ex: 1.1)." }
        require(updated.content.trim().length >= 10) { "O conteúdo do documento não pode ficar vazio." }
        require(updated.changelog.trim().length in 3..300) { "Descreva brevemente o que mudou (histórico)." }

        val docRef = db.collection("legalDocuments").document(docId)
        val versionsRef = docRef.collection("versions")

        // Ensure baseline previous version is preserved before publishing the new one
        if (previousDoc != null) {
            val prevVersionId = LegalPolicyRules.versionDocId(previousDoc.versionNumber, previousDoc.version)
            val prevSnap = versionsRef.document(prevVersionId).get().await()
            if (!prevSnap.exists()) {
                versionsRef.document(prevVersionId).set(
                    buildVersionPayload(
                        doc = previousDoc,
                        docId = docId,
                        updatedByUid = previousDoc.updatedByUid.ifBlank { adminUser.uid },
                        updatedByName = previousDoc.updatedByName.ifBlank { adminDisplayName },
                        updatedByEmail = previousDoc.updatedByEmail.ifBlank { ZuppyRepository.normalizeEmail(adminUser.email) }
                    )
                ).await()
            }
        }

        val cleanEmail = ZuppyRepository.normalizeEmail(adminUser.email)
        val cleanAdminName = adminDisplayName.trim().ifBlank { "Admin Principal Zuppy" }.take(80)

        val newVersionNumber = if (previousDoc != null && updated.versionNumber <= previousDoc.versionNumber) {
            previousDoc.versionNumber + 1L
        } else {
            updated.versionNumber.coerceAtLeast(1L)
        }
        val finalized = updated.copy(
            docId = docId,
            title = updated.title.trim().take(120),
            version = updated.version.trim().take(20),
            versionNumber = newVersionNumber,
            summary = updated.summary.trim().take(400),
            content = updated.content.trim().take(18000),
            changelog = updated.changelog.trim().take(300),
            appName = updated.appName.trim().ifBlank { "Zuppy" }.take(60),
            launchDate = updated.launchDate.trim().take(80),
            contactEmail = updated.contactEmail.trim().take(120),
            dpoEmail = updated.dpoEmail.trim().take(120),
            controllerName = updated.controllerName.trim().take(160),
            controllerDocument = updated.controllerDocument.trim().take(80),
            controllerAddress = updated.controllerAddress.trim().take(240),
            copyrightText = updated.copyrightText.trim().take(160)
        )

        val newVersionDocId = LegalPolicyRules.versionDocId(finalized.versionNumber, finalized.version)
        val batch = db.batch()
        batch.set(
            versionsRef.document(newVersionDocId),
            buildVersionPayload(
                doc = finalized,
                docId = docId,
                updatedByUid = adminUser.uid,
                updatedByName = cleanAdminName,
                updatedByEmail = cleanEmail
            )
        )
        batch.set(
            docRef,
            mapOf(
                "docId" to docId,
                "title" to finalized.title,
                "version" to finalized.version,
                "versionNumber" to finalized.versionNumber,
                "summary" to finalized.summary,
                "content" to finalized.content,
                "changelog" to finalized.changelog,
                "requiresReacceptance" to finalized.requiresReacceptance,
                "appName" to finalized.appName,
                "launchDate" to finalized.launchDate,
                "contactEmail" to finalized.contactEmail,
                "dpoEmail" to finalized.dpoEmail,
                "controllerName" to finalized.controllerName,
                "controllerDocument" to finalized.controllerDocument,
                "controllerAddress" to finalized.controllerAddress,
                "copyrightText" to finalized.copyrightText,
                "updatedByUid" to adminUser.uid,
                "updatedByName" to cleanAdminName,
                "updatedByEmail" to cleanEmail,
                "publishedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            db.collection("auditLogs").document(),
            mapOf(
                "adminUid" to adminUser.uid,
                "adminName" to cleanAdminName,
                "adminEmail" to cleanEmail,
                "action" to "PUBLISH_LEGAL_DOC",
                "targetType" to "LEGAL_DOC",
                "targetId" to docId,
                "details" to "${finalized.title} v${finalized.version} (reaceite: ${if (finalized.requiresReacceptance) "sim" else "não"}) — ${finalized.changelog}".take(300),
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
    }

    private fun buildVersionPayload(
        doc: LegalDocument,
        docId: String,
        updatedByUid: String,
        updatedByName: String,
        updatedByEmail: String
    ): Map<String, Any> = mapOf(
        "docId" to docId,
        "title" to doc.title.take(120),
        "version" to doc.version.take(20),
        "versionNumber" to doc.versionNumber.coerceAtLeast(1L),
        "summary" to doc.summary.take(400),
        "content" to doc.content.take(18000),
        "changelog" to doc.changelog.ifBlank { "Registro de versão preservado" }.take(300),
        "requiresReacceptance" to doc.requiresReacceptance,
        "appName" to doc.appName.ifBlank { "Zuppy" }.take(60),
        "launchDate" to doc.launchDate.take(80),
        "contactEmail" to doc.contactEmail.take(120),
        "dpoEmail" to doc.dpoEmail.take(120),
        "controllerName" to doc.controllerName.take(160),
        "controllerDocument" to doc.controllerDocument.take(80),
        "controllerAddress" to doc.controllerAddress.take(240),
        "copyrightText" to doc.copyrightText.take(160),
        "updatedByUid" to updatedByUid.take(128),
        "updatedByName" to updatedByName.take(80),
        "updatedByEmail" to updatedByEmail.take(120),
        "publishedAt" to FieldValue.serverTimestamp()
    )

    suspend fun submitDataRequest(
        user: FirebaseUser,
        type: DataRequestType,
        details: String
    ): Result<Unit> = runCatchingLegal(OperationType.CREATE, "dataRequests") {
        val cleanDetails = details.trim().take(1000)
        require(cleanDetails.length >= 10) { "Descreva sua solicitação com pelo menos 10 caracteres." }
        val payload = mapOf(
            "userId" to user.uid,
            "userEmail" to ZuppyRepository.normalizeEmail(user.email),
            "userName" to (user.displayName ?: "Usuário Zuppy").trim().ifBlank { "Usuário Zuppy" }.take(80),
            "requestType" to type.key,
            "details" to cleanDetails,
            "status" to "OPEN",
            "responseNote" to "",
            "resolvedBy" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("dataRequests").document().set(payload).await()
    }

    suspend fun adminUpdateDataRequest(
        requestId: String,
        status: String,
        responseNote: String,
        adminUser: FirebaseUser,
        adminDisplayName: String
    ): Result<Unit> = runCatchingLegal(OperationType.UPDATE, "dataRequests/$requestId") {
        val validStatus = status.takeIf { it in setOf("OPEN", "IN_REVIEW", "COMPLETED", "REJECTED") }
            ?: "IN_REVIEW"
        db.collection("dataRequests").document(requestId).update(
            mapOf(
                "status" to validStatus,
                "responseNote" to responseNote.trim().take(600),
                "resolvedBy" to adminUser.uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        db.collection("auditLogs").document().set(
            mapOf(
                "adminUid" to adminUser.uid,
                "adminName" to adminDisplayName.trim().ifBlank { "Admin Principal Zuppy" }.take(80),
                "adminEmail" to ZuppyRepository.normalizeEmail(adminUser.email),
                "action" to "UPDATE_DATA_REQUEST",
                "targetType" to "DATA_REQUEST",
                "targetId" to requestId,
                "details" to "Status alterado para $validStatus".take(300),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    private suspend fun runCatchingLegal(
        op: OperationType,
        path: String,
        block: suspend () -> Unit
    ): Result<Unit> = try {
        block()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }
}
