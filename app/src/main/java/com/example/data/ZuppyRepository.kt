package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date
import java.util.Locale

class ZuppyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Usuário precisa estar conectado com Google.")

    private fun <T> Flow<T>.logFirestoreErrors(op: OperationType, path: String, expectedUid: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: (error as? Exception)
            if (root != null && auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(root, op, path)
            }
            throw error
        }

    // --- Profile & Auth Sync ---

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        val userRef = db.collection("users").document(uid)
        val privateRef = userRef.collection("private").document("info")
        val settingsRef = userRef.collection("settings").document("preferences")
        var firstError: Exception? = null

        val existingSettings: UserSettings? = try {
            val settingsSnap = settingsRef.get().await()
            if (settingsSnap.exists()) {
                settingsSnap.toObject(UserSettings::class.java, est) ?: UserSettings()
            } else {
                null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "users/$uid/settings/preferences")
            firstError = firstError ?: e
            null
        }

        try {
            val snap = userRef.get().await()
            if (!snap.exists()) {
                val baseHandle = (user.email?.substringBefore("@") ?: user.displayName ?: "zuppy")
                    .lowercase(Locale.ROOT)
                    .replace(Regex("[^a-z0-9._]"), "")
                    .take(20)
                    .ifBlank { "zuppyuser" }
                val handle = if (baseHandle.length < 3) "${baseHandle}zup" else baseHandle
                val displayName = user.displayName?.trim().orEmpty().ifBlank { "Criador Zuppy" }.take(60)
                val payload = mapOf(
                    "uid" to uid,
                    "displayName" to displayName,
                    "handle" to handle,
                    "bio" to "Olá! Cheguei no Zuppy ✨",
                    "avatarKey" to "mascot",
                    "coverKey" to "cover",
                    "privateAccount" to false,
                    "verified" to false,
                    "badgeType" to "NONE",
                    "online" to true,
                    "lastSeenAt" to FieldValue.serverTimestamp(),
                    "suspended" to false,
                    "profileCompleted" to false,
                    "followersCount" to 0L,
                    "followingCount" to 0L,
                    "postsCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(payload).await()
            } else {
                val shouldShowOnline = existingSettings?.showOnlineStatus ?: true
                userRef.update(
                    mapOf(
                        "online" to shouldShowOnline,
                        "lastSeenAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            firstError = firstError ?: e
        }

        try {
            val privSnap = privateRef.get().await()
            if (!privSnap.exists()) {
                val privPayload = mapOf(
                    "email" to (user.email ?: "").take(120),
                    "blockedUserIds" to emptyList<String>(),
                    "restrictedUserIds" to emptyList<String>(),
                    "savedPostIds" to emptyList<String>(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                privateRef.set(privPayload).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/private/info")
            firstError = firstError ?: e
        }

        try {
            // Initialize owner settings document and record login session entry
            val timestampLabel = java.text.SimpleDateFormat("dd/MM HH:mm", Locale("pt", "BR")).format(Date())
            val loginEntry = "Android • Google • $timestampLabel"
            if (existingSettings == null) {
                val initialSettings = UserSettings(loginHistory = listOf(loginEntry))
                settingsRef.set(initialSettings.toFirestoreMap(FieldValue.serverTimestamp())).await()
            } else {
                val updatedLogins = (listOf(loginEntry) + existingSettings.loginHistory).take(30)
                settingsRef.set(existingSettings.copy(loginHistory = updatedLogins).toFirestoreMap(FieldValue.serverTimestamp())).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/settings/preferences")
            firstError = firstError ?: e
        }

        return if (firstError == null) Result.success(Unit) else Result.failure(firstError)
    }

    fun observeUsers(uid: String): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { snap -> snap.toObjects(UserProfile::class.java, est) }
            .logFirestoreErrors(OperationType.LIST, "users", uid)

    fun observePrivateInfo(uid: String): Flow<UserPrivateInfo?> = flow {
        emitAll(
            db.collection("users").document(uid).collection("private").document("info")
                .snapshots()
                .map { snap -> snap.toObject(UserPrivateInfo::class.java, est) }
                .logFirestoreErrors(OperationType.GET, "users/$uid/private/info", uid)
        )
    }

    fun observeFollows(uid: String): Flow<List<FollowEdge>> =
        db.collection("follows")
            .snapshots()
            .map { snap -> snap.toObjects(FollowEdge::class.java, est) }
            .logFirestoreErrors(OperationType.LIST, "follows", uid)

    suspend fun updateProfile(
        displayName: String,
        handle: String,
        bio: String,
        avatarKey: String,
        coverKey: String,
        privateAccount: Boolean,
        bioLink: String = ""
    ): Result<Unit> = runCatchingMutation(OperationType.UPDATE, "users") {
        val uid = requireUserId()
        val safeName = displayName.trim().take(60).ifBlank { "Criador Zuppy" }
        val safeHandle = handle.trim().lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9._]"), "").take(30).ifBlank { "zuppyuser" }
        val rawLink = bioLink.trim()
        val normalizedLink = when {
            rawLink.isEmpty() -> ""
            rawLink.startsWith("http://", ignoreCase = true) || rawLink.startsWith("https://", ignoreCase = true) -> rawLink
            rawLink.contains("://") -> throw IllegalArgumentException("Use apenas links http:// ou https:// na bio.")
            rawLink.contains("javascript:", ignoreCase = true) || rawLink.contains("data:", ignoreCase = true) ->
                throw IllegalArgumentException("Link inválido. Use um endereço https:// válido.")
            else -> "https://$rawLink"
        }
        if (normalizedLink.isNotEmpty()) {
            if (normalizedLink.length > 200 || !Regex("^https?://[^\\s]+$").matches(normalizedLink)) {
                throw IllegalArgumentException("Informe um link válido (ex.: https://seusite.com).")
            }
        }
        val previousSnap = runCatching { db.collection("users").document(uid).get().await() }.getOrNull()
        val oldMentions = extractMentions(previousSnap?.getString("bio").orEmpty()).toSet()
        val trimmedBio = bio.trim().take(240)
        val newMentions = extractMentions(trimmedBio).filter { it !in oldMentions }
        val normalizedHandle = if (safeHandle.length < 2) "${safeHandle}z" else safeHandle
        val normalizedAvatar = com.example.util.MediaCompressor.sanitizeMediaKey(avatarKey, 220_000, "mascot")
        val normalizedCover = com.example.util.MediaCompressor.sanitizeMediaKey(coverKey, 220_000, "cover")
        db.collection("users").document(uid).update(
            mapOf(
                "displayName" to safeName,
                "handle" to normalizedHandle,
                "bio" to trimmedBio,
                "bioLink" to normalizedLink,
                "avatarKey" to normalizedAvatar,
                "coverKey" to normalizedCover,
                "privateAccount" to privateAccount,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        if (newMentions.isNotEmpty()) {
            val actor = UserProfile(
                uid = uid,
                displayName = safeName,
                handle = normalizedHandle,
                avatarKey = normalizedAvatar
            )
            notifyMentionedUsers(
                handles = newMentions,
                actor = actor,
                message = "@$normalizedHandle mencionou você na biografia.",
                targetId = uid
            )
        }
    }

    suspend fun isHandleAvailable(rawHandle: String, currentUid: String): Result<Boolean> =
        try {
            val safeHandle = normalizeUsernameHandle(rawHandle)
            if (validateUsernameHandle(safeHandle) != null) {
                Result.success(false)
            } else {
                val matches = db.collection("users")
                    .whereEqualTo("handle", safeHandle)
                    .get()
                    .await()
                Result.success(matches.documents.none { it.id != currentUid })
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "users")
            Result.failure(e)
        }

    suspend fun completeProfileOnboarding(
        user: FirebaseUser,
        displayName: String,
        rawHandle: String
    ): Result<Unit> = runCatchingMutation(OperationType.WRITE, "users/${user.uid}") {
        val uid = requireUserId()
        val safeName = displayName.trim()
        validateDisplayName(safeName)?.let { throw IllegalArgumentException(it) }
        val safeHandle = normalizeUsernameHandle(rawHandle)
        validateUsernameHandle(safeHandle)?.let { throw IllegalArgumentException(it) }

        val matches = db.collection("users")
            .whereEqualTo("handle", safeHandle)
            .get()
            .await()
        if (matches.documents.any { it.id != uid }) {
            throw IllegalArgumentException("O nome de usuário @$safeHandle já está em uso. Escolha outro.")
        }

        val userRef = db.collection("users").document(uid)
        val snap = userRef.get().await()
        if (snap.exists()) {
            userRef.update(
                mapOf(
                    "displayName" to safeName,
                    "handle" to safeHandle,
                    "profileCompleted" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            val payload = mapOf(
                "uid" to uid,
                "displayName" to safeName,
                "handle" to safeHandle,
                "bio" to "Olá! Cheguei no Zuppy ✨",
                "avatarKey" to "mascot",
                "coverKey" to "cover",
                "privateAccount" to false,
                "verified" to false,
                "badgeType" to "NONE",
                "online" to true,
                "lastSeenAt" to FieldValue.serverTimestamp(),
                "suspended" to false,
                "profileCompleted" to true,
                "followersCount" to 0L,
                "followingCount" to 0L,
                "postsCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userRef.set(payload).await()
        }
    }

    suspend fun toggleFollow(myProfile: UserProfile, target: UserProfile, isCurrentlyFollowing: Boolean): Result<Unit> =
        runCatchingMutation(OperationType.WRITE, "follows") {
            val uid = requireUserId()
            if (uid == target.uid) return@runCatchingMutation
            val edgeId = "${uid}_${target.uid}"
            val edgeRef = db.collection("follows").document(edgeId)
            if (isCurrentlyFollowing) {
                edgeRef.delete().await()
                db.collection("users").document(uid).update(
                    mapOf("followingCount" to FieldValue.increment(-1), "updatedAt" to FieldValue.serverTimestamp())
                ).await()
                if (target.followersCount > 0L) {
                    db.collection("users").document(target.uid).update(
                        mapOf("followersCount" to FieldValue.increment(-1), "updatedAt" to FieldValue.serverTimestamp())
                    ).await()
                }
            } else {
                edgeRef.set(
                    mapOf(
                        "followerId" to uid,
                        "targetId" to target.uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                db.collection("users").document(uid).update(
                    mapOf("followingCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())
                ).await()
                db.collection("users").document(target.uid).update(
                    mapOf("followersCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())
                ).await()
                sendNotification(
                    recipientId = target.uid,
                    actor = myProfile,
                    type = "FOLLOW",
                    message = "${myProfile.displayName} começou a seguir você",
                    targetId = uid
                )
            }
        }

    suspend fun toggleSavePost(postId: String, currentlySaved: Boolean): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "users/private") {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("private").document("info")
            val op = if (currentlySaved) FieldValue.arrayRemove(postId) else FieldValue.arrayUnion(postId)
            ref.update(mapOf("savedPostIds" to op, "updatedAt" to FieldValue.serverTimestamp())).await()
        }

    suspend fun toggleBlockUser(targetUid: String, currentlyBlocked: Boolean): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "users/private") {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("private").document("info")
            val op = if (currentlyBlocked) FieldValue.arrayRemove(targetUid) else FieldValue.arrayUnion(targetUid)
            ref.update(mapOf("blockedUserIds" to op, "updatedAt" to FieldValue.serverTimestamp())).await()
        }

    suspend fun toggleRestrictUser(targetUid: String, currentlyRestricted: Boolean): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "users/private") {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("private").document("info")
            val op = if (currentlyRestricted) FieldValue.arrayRemove(targetUid) else FieldValue.arrayUnion(targetUid)
            ref.update(mapOf("restrictedUserIds" to op, "updatedAt" to FieldValue.serverTimestamp())).await()
        }

    // --- Posts & Carousel ---

    fun observeFeedPosts(uid: String): Flow<List<Post>> =
        db.collection("posts")
            .whereEqualTo("hidden", false)
            .snapshots()
            .map { snap ->
                snap.toObjects(Post::class.java, est)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "posts", uid)

    fun observeAllPostsForAdmin(uid: String): Flow<List<Post>> =
        db.collection("posts")
            .snapshots()
            .map { snap ->
                snap.toObjects(Post::class.java, est)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "posts", uid)

    fun observePostComments(postId: String, uid: String): Flow<List<Comment>> =
        db.collection("posts").document(postId).collection("comments")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .snapshots()
            .map { snap -> snap.toObjects(Comment::class.java, est) }
            .logFirestoreErrors(OperationType.LIST, "posts/$postId/comments", uid)

    suspend fun createPost(
        author: UserProfile,
        caption: String,
        location: String,
        mediaKeys: List<String>,
        mediaType: String,
        pollQuestion: String = "",
        pollOptions: List<String> = emptyList()
    ): Result<String> {
        val path = "posts"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("posts").document()
            val safeMedia = mediaKeys.filter { it.isNotBlank() }.take(5).ifEmpty { listOf("rooftop") }
            val resolvedType = when {
                safeMedia.size > 1 -> "CAROUSEL"
                else -> "PHOTO"
            }
            val hashtags = extractHashtags(caption)
            val tagged = extractMentions(caption)
            val cleanPollQ = pollQuestion.trim().take(160)
            val cleanPollOpts = pollOptions.map { it.trim().take(60) }.filter { it.isNotBlank() }.take(4)
            val payload = mutableMapOf<String, Any>(
                "authorId" to uid,
                "authorName" to author.displayName.take(60).ifBlank { "Criador Zuppy" },
                "authorHandle" to author.handle.take(30).ifBlank { "zuppy" },
                "authorAvatarKey" to com.example.util.MediaCompressor.sanitizeMediaKey(author.avatarKey, 220_000, ""),
                "caption" to caption.trim().take(1000),
                "hashtags" to hashtags,
                "taggedUsers" to tagged,
                "location" to location.trim().take(80),
                "mediaKeys" to safeMedia,
                "mediaType" to resolvedType,
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "sharesCount" to 0L,
                "hidden" to false,
                "pinned" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanPollQ.isNotBlank() && cleanPollOpts.size >= 2) {
                payload["pollQuestion"] = cleanPollQ
                payload["pollOptions"] = cleanPollOpts
            }
            docRef.set(payload).await()
            db.collection("users").document(uid).update(
                mapOf("postsCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            if (tagged.isNotEmpty()) {
                val senderHandle = author.handle.trim().ifBlank { "zuppy" }
                notifyMentionedUsers(
                    handles = tagged,
                    actor = author,
                    message = "@$senderHandle mencionou você em uma publicação.",
                    targetId = docRef.id
                )
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePostPinned(postId: String, pinned: Boolean): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "posts/$postId") {
            requireUserId()
            db.collection("posts").document(postId).update(
                mapOf(
                    "pinned" to pinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun setPostPromoted(
        postId: String,
        promoted: Boolean,
        label: String = "Destaque",
        durationHours: Int = 24
    ): Result<Unit> = runCatchingMutation(OperationType.UPDATE, "posts/$postId") {
        requireUserId()
        val payload = if (promoted) {
            val expiresAt = Timestamp(Date(System.currentTimeMillis() + durationHours.coerceIn(1, 720) * 3600L * 1000L))
            mapOf<String, Any>(
                "promoted" to true,
                "promotedLabel" to label.trim().ifBlank { "Destaque" }.take(30),
                "promotedUntil" to expiresAt,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        } else {
            mapOf<String, Any?>(
                "promoted" to false,
                "promotedLabel" to "",
                "promotedUntil" to null,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        }
        db.collection("posts").document(postId).update(payload).await()
    }

    fun observePollVotes(postId: String, uid: String): Flow<List<PollVote>> =
        db.collection("posts").document(postId).collection("pollVotes")
            .snapshots()
            .map { snap -> snap.toObjects(PollVote::class.java, est) }
            .logFirestoreErrors(OperationType.LIST, "posts/$postId/pollVotes", uid)

    suspend fun voteOnPoll(postId: String, optionIndex: Int): Result<Unit> =
        runCatchingMutation(OperationType.WRITE, "posts/$postId/pollVotes") {
            val uid = requireUserId()
            val safeIndex = optionIndex.coerceIn(0, 3)
            db.collection("posts").document(postId).collection("pollVotes").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "optionIndex" to safeIndex,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    fun observeAnnouncements(uid: String): Flow<List<OfficialAnnouncement>> =
        db.collection("announcements")
            .snapshots()
            .map { snap ->
                snap.toObjects(OfficialAnnouncement::class.java, est)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "announcements", uid)

    suspend fun publishAnnouncement(
        admin: UserProfile,
        title: String,
        message: String,
        severity: String
    ): Result<String> {
        val path = "announcements"
        return try {
            val uid = requireUserId()
            val safeSeverity = if (severity in setOf("INFO", "UPDATE", "ALERT")) severity else "INFO"
            val docRef = db.collection("announcements").document()
            docRef.set(
                mapOf(
                    "title" to title.trim().take(80),
                    "message" to message.trim().take(280),
                    "severity" to safeSeverity,
                    "active" to true,
                    "authorUid" to uid,
                    "authorName" to admin.displayName.take(80).ifBlank { "Zuppy Oficial" },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun setAnnouncementActive(announcementId: String, active: Boolean): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "announcements/$announcementId") {
            requireUserId()
            db.collection("announcements").document(announcementId).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun deleteAnnouncement(announcementId: String): Result<Unit> =
        runCatchingMutation(OperationType.DELETE, "announcements/$announcementId") {
            requireUserId()
            db.collection("announcements").document(announcementId).delete().await()
        }

    suspend fun updatePost(postId: String, caption: String, location: String): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "posts/$postId") {
            val uid = requireUserId()
            val prevPostSnap = runCatching { db.collection("posts").document(postId).get().await() }.getOrNull()
            val oldMentions = extractMentions(prevPostSnap?.getString("caption").orEmpty()).toSet()
            val newTagged = extractMentions(caption)
            val addedMentions = newTagged.filter { it !in oldMentions }
            db.collection("posts").document(postId).update(
                mapOf(
                    "caption" to caption.trim().take(1000),
                    "hashtags" to extractHashtags(caption),
                    "taggedUsers" to newTagged,
                    "location" to location.trim().take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (addedMentions.isNotEmpty()) {
                val actorSnap = runCatching { db.collection("users").document(uid).get().await() }.getOrNull()
                val actor = actorSnap?.toObject(UserProfile::class.java)
                    ?: UserProfile(uid = uid, displayName = "Zuppy", handle = "zuppy")
                val senderHandle = actor.handle.trim().ifBlank { "zuppy" }
                notifyMentionedUsers(
                    handles = addedMentions,
                    actor = actor,
                    message = "@$senderHandle mencionou você em uma publicação.",
                    targetId = postId
                )
            }
        }

    suspend fun deletePost(postId: String, authorId: String): Result<Unit> =
        runCatchingMutation(OperationType.DELETE, "posts/$postId") {
            val uid = requireUserId()
            db.collection("posts").document(postId).delete().await()
            if (uid == authorId) {
                db.collection("users").document(uid).update(
                    mapOf("postsCount" to FieldValue.increment(-1), "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
        }

    suspend fun toggleLikePost(post: Post, myProfile: UserProfile): Result<Boolean> {
        val path = "posts/${post.id}/likes"
        return try {
            val uid = requireUserId()
            val likeRef = db.collection("posts").document(post.id).collection("likes").document(uid)
            val snap = likeRef.get().await()
            val nowLiked = !snap.exists()
            if (nowLiked) {
                likeRef.set(mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
                db.collection("posts").document(post.id).update(
                    mapOf("likesCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())
                ).await()
                if (post.authorId != uid) {
                    sendNotification(
                        recipientId = post.authorId,
                        actor = myProfile,
                        type = "LIKE",
                        message = "${myProfile.displayName} curtiu sua publicação",
                        targetId = post.id
                    )
                }
            } else {
                likeRef.delete().await()
                if (post.likesCount > 0L) {
                    db.collection("posts").document(post.id).update(
                        mapOf("likesCount" to FieldValue.increment(-1), "updatedAt" to FieldValue.serverTimestamp())
                    ).await()
                }
            }
            // Track liked posts inside owner's settings for "Sua atividade"
            runCatching {
                val sRef = db.collection("users").document(uid).collection("settings").document("preferences")
                val current = sRef.get().await().toObject(UserSettings::class.java, est) ?: UserSettings()
                val nextLikes = if (nowLiked) (listOf(post.id) + current.likedPostIds).distinct().take(200)
                else current.likedPostIds.filterNot { it == post.id }
                sRef.set(current.copy(likedPostIds = nextLikes).toFirestoreMap(FieldValue.serverTimestamp())).await()
            }
            Result.success(nowLiked)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun isPostLikedByMe(postId: String, uid: String): Boolean = try {
        db.collection("posts").document(postId).collection("likes").document(uid).get().await().exists()
    } catch (_: Exception) {
        false
    }

    suspend fun addPostComment(post: Post, author: UserProfile, text: String): Result<Unit> =
        runCatchingMutation(OperationType.CREATE, "posts/${post.id}/comments") {
            val uid = requireUserId()
            val cleanText = text.trim().take(500)
            require(cleanText.isNotEmpty()) { "Comentário vazio." }
            db.collection("posts").document(post.id).collection("comments").document().set(
                mapOf(
                    "authorId" to uid,
                    "authorName" to author.displayName.take(60),
                    "authorHandle" to author.handle.take(30),
                    "authorAvatarKey" to com.example.util.MediaCompressor.sanitizeMediaKey(author.avatarKey, 220_000, ""),
                    "text" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("posts").document(post.id).update(
                mapOf("commentsCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            if (post.authorId != uid) {
                sendNotification(
                    recipientId = post.authorId,
                    actor = author,
                    type = "COMMENT",
                    message = "${author.displayName} comentou: \"${cleanText.take(40)}\"",
                    targetId = post.id
                )
            }
            val commentMentions = extractMentions(cleanText)
            if (commentMentions.isNotEmpty()) {
                val senderHandle = author.handle.trim().ifBlank { "zuppy" }
                notifyMentionedUsers(
                    handles = commentMentions,
                    actor = author,
                    message = "@$senderHandle mencionou você em um comentário.",
                    targetId = post.id,
                    type = "TAG",
                    excludeUids = setOf(post.authorId)
                )
            }
            // Track comment inside owner's settings for "Sua atividade"
            runCatching {
                val sRef = db.collection("users").document(uid).collection("settings").document("preferences")
                val current = sRef.get().await().toObject(UserSettings::class.java, est) ?: UserSettings()
                val entry = "Em @${post.authorHandle}: \"${cleanText.take(80)}\""
                val nextComments = (listOf(entry) + current.commentedHistory).take(100)
                sRef.set(current.copy(commentedHistory = nextComments).toFirestoreMap(FieldValue.serverTimestamp())).await()
            }
        }

    suspend fun toggleCommentLike(postId: String, comment: Comment): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "posts/$postId/comments/${comment.id}") {
            val uid = requireUserId()
            val ref = db.collection("posts").document(postId).collection("comments").document(comment.id)
            val alreadyLiked = comment.isLikedBy(uid)
            val fieldValue: Any = if (alreadyLiked) FieldValue.delete() else true
            ref.update(com.google.firebase.firestore.FieldPath.of("likeUsers", uid), fieldValue).await()
        }

    suspend fun toggleCommentReaction(postId: String, comment: Comment, emoji: String): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "posts/$postId/comments/${comment.id}") {
            val uid = requireUserId()
            require(emoji in COMMENT_REACTION_EMOJIS) { "Emoji não suportado." }
            val ref = db.collection("posts").document(postId).collection("comments").document(comment.id)
            val currentEmoji = comment.reactionBy(uid)
            val fieldValue: Any = if (currentEmoji == emoji) FieldValue.delete() else emoji
            ref.update(com.google.firebase.firestore.FieldPath.of("reactionUsers", uid), fieldValue).await()
        }

    suspend fun sharePostToUser(
        post: Post,
        sender: UserProfile,
        target: UserProfile,
        note: String = ""
    ): Result<Unit> = runCatchingMutation(OperationType.WRITE, "chats") {
        val uid = requireUserId()
        val targetUid = target.uid.ifBlank { target.id }
        val chat = getOrCreateChat(sender, target).getOrThrow()
        val sorted = chat.participantIds
        val authorTag = if (post.authorHandle.isNotBlank()) "@${post.authorHandle}" else post.authorName
        val cleanNote = note.trim().take(240)
        val msgPayload = mutableMapOf<String, Any>(
            "participantIds" to sorted,
            "senderId" to uid,
            "messageType" to "POST_SHARE",
            "sharedPostId" to post.id.take(128),
            "sharedPostAuthor" to authorTag.take(80),
            "sharedPostCaption" to post.caption.trim().take(240),
            "seen" to false,
            "deleted" to false,
            "audioDurationSec" to 0L,
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (cleanNote.isNotBlank()) msgPayload["text"] = cleanNote
        val firstMedia = post.mediaKeys.firstOrNull().orEmpty()
        if (firstMedia.isNotBlank()) msgPayload["mediaKey"] = firstMedia.take(500)

        db.collection("chats").document(chat.id).collection("messages").document().set(msgPayload).await()
        val preview = if (cleanNote.isNotBlank()) {
            "📤 $authorTag: ${cleanNote.take(80)}"
        } else {
            "📤 Compartilhou um post de $authorTag"
        }
        db.collection("chats").document(chat.id).update(
            mapOf(
                "lastMessageText" to preview.take(120),
                "lastMessageType" to "POST_SHARE",
                "lastSenderId" to uid,
                "unreadBy" to listOf(targetUid),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        runCatching {
            db.collection("posts").document(post.id).update(
                mapOf("sharesCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }
        if (targetUid != uid) {
            sendNotification(
                recipientId = targetUid,
                actor = sender,
                type = "MESSAGE",
                message = "${sender.displayName} compartilhou uma publicação com você",
                targetId = chat.id
            )
        }
    }

    suspend fun incrementPostShare(postId: String): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "posts/$postId") {
            requireUserId()
            db.collection("posts").document(postId).update(
                mapOf("sharesCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun incrementPromoViews(postId: String) {
        if (postId.isBlank()) return
        runCatching {
            requireUserId()
            db.collection("posts").document(postId).update(
                mapOf("promoViewsCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }
    }

    suspend fun incrementPromoClicks(postId: String) {
        if (postId.isBlank()) return
        runCatching {
            requireUserId()
            db.collection("posts").document(postId).update(
                mapOf("promoClicksCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }
    }

    // --- Stories & Highlights ---

    fun observeStories(uid: String): Flow<List<Story>> =
        db.collection("stories")
            .snapshots()
            .map { snap ->
                val nowMs = System.currentTimeMillis()
                snap.toObjects(Story::class.java, est)
                    .filter { it.permanentHighlight || (it.expiresAt?.toDate()?.time ?: Long.MAX_VALUE) > nowMs }
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "stories", uid)

    fun observeStoryViews(storyId: String, uid: String): Flow<List<StoryView>> =
        db.collection("stories").document(storyId).collection("views")
            .snapshots()
            .map { snap ->
                snap.toObjects(StoryView::class.java, est)
                    .sortedByDescending { it.viewedAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "stories/$storyId/views", uid)

    suspend fun createStory(
        author: UserProfile,
        mediaKey: String,
        caption: String,
        highlightTitle: String,
        permanentHighlight: Boolean
    ): Result<Unit> = runCatchingMutation(OperationType.CREATE, "stories") {
        val uid = requireUserId()
        val expires = Timestamp(Date(System.currentTimeMillis() + 24L * 3600L * 1000L))
        val payload = mapOf(
            "authorId" to uid,
            "authorName" to author.displayName.take(60),
            "authorHandle" to author.handle.take(30),
            "authorAvatarKey" to com.example.util.MediaCompressor.sanitizeMediaKey(author.avatarKey, 220_000, ""),
            "mediaKey" to com.example.util.MediaCompressor.sanitizeMediaKey(mediaKey, 250_000, "rooftop"),
            "caption" to caption.trim().take(240),
            "highlightTitle" to highlightTitle.trim().take(40),
            "permanentHighlight" to permanentHighlight,
            "viewsCount" to 0L,
            "expiresAt" to expires,
            "createdAt" to FieldValue.serverTimestamp()
        )
        val storyRef = db.collection("stories").document()
        storyRef.set(payload).await()
        val storyMentions = extractMentions(caption)
        if (storyMentions.isNotEmpty()) {
            val senderHandle = author.handle.trim().ifBlank { "zuppy" }
            notifyMentionedUsers(
                handles = storyMentions,
                actor = author,
                message = "@$senderHandle mencionou você em um story.",
                targetId = storyRef.id,
                type = "STORY_MENTION"
            )
        }
    }

    suspend fun recordStoryView(story: Story, viewer: UserProfile, reactionEmoji: String = ""): Result<Unit> =
        runCatchingMutation(OperationType.WRITE, "stories/${story.id}/views") {
            val uid = requireUserId()
            val ref = db.collection("stories").document(story.id).collection("views").document(uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val map = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "viewerName" to viewer.displayName.take(60),
                    "viewerHandle" to viewer.handle.take(30),
                    "viewedAt" to FieldValue.serverTimestamp()
                )
                if (reactionEmoji.isNotBlank()) map["reactionEmoji"] = reactionEmoji.take(16)
                ref.set(map).await()
                db.collection("stories").document(story.id).update(
                    mapOf("viewsCount" to FieldValue.increment(1))
                ).await()
            } else if (reactionEmoji.isNotBlank()) {
                ref.update(
                    mapOf("reactionEmoji" to reactionEmoji.take(16), "viewedAt" to FieldValue.serverTimestamp())
                ).await()
            }
            if (reactionEmoji.isNotBlank() && story.authorId != uid) {
                sendNotification(
                    recipientId = story.authorId,
                    actor = viewer,
                    type = "STORY_MENTION",
                    message = "${viewer.displayName} reagiu $reactionEmoji ao seu story",
                    targetId = story.id
                )
            }
        }

    suspend fun toggleStoryHighlight(storyId: String, title: String, permanent: Boolean): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "stories/$storyId") {
            requireUserId()
            db.collection("stories").document(storyId).update(
                mapOf(
                    "highlightTitle" to title.trim().take(40),
                    "permanentHighlight" to permanent
                )
            ).await()
        }

    // --- Zuppy Vídeos ---

    fun observeReels(uid: String): Flow<List<Reel>> =
        db.collection("reels")
            .snapshots()
            .map { snap ->
                snap.toObjects(Reel::class.java, est)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "reels", uid)

    fun observeReelComments(reelId: String, uid: String): Flow<List<Comment>> =
        db.collection("reels").document(reelId).collection("comments")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .snapshots()
            .map { snap -> snap.toObjects(Comment::class.java, est) }
            .logFirestoreErrors(OperationType.LIST, "reels/$reelId/comments", uid)

    suspend fun createReel(
        author: UserProfile,
        mediaKey: String,
        caption: String,
        musicTitle: String,
        musicArtist: String
    ): Result<Unit> = runCatchingMutation(OperationType.CREATE, "reels") {
        val uid = requireUserId()
        val reelPayload = mapOf(
                "authorId" to uid,
                "authorName" to author.displayName.take(60),
                "authorHandle" to author.handle.take(30),
                "authorAvatarKey" to com.example.util.MediaCompressor.sanitizeMediaKey(author.avatarKey, 220_000, ""),
                "mediaKey" to com.example.util.MediaCompressor.sanitizeMediaKey(mediaKey, 250_000, "studio"),
                "caption" to caption.trim().take(500),
                "musicTitle" to musicTitle.trim().take(80).ifBlank { "Neon Vibes" },
                "musicArtist" to musicArtist.trim().take(80).ifBlank { "Zuppy Audio" },
                "viewsCount" to 0L,
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "sharesCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp()
            )
        val reelRef = db.collection("reels").document()
        reelRef.set(reelPayload).await()
        val reelMentions = extractMentions(caption)
        if (reelMentions.isNotEmpty()) {
            val senderHandle = author.handle.trim().ifBlank { "zuppy" }
            notifyMentionedUsers(
                handles = reelMentions,
                actor = author,
                message = "@$senderHandle mencionou você em um Reel.",
                targetId = reelRef.id,
                type = "TAG"
            )
        }
    }

    suspend fun deleteReel(reelId: String): Result<Unit> =
        runCatchingMutation(OperationType.DELETE, "reels/$reelId") {
            requireUserId()
            db.collection("reels").document(reelId).delete().await()
        }

    suspend fun incrementReelView(reelId: String): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "reels/$reelId") {
            requireUserId()
            db.collection("reels").document(reelId).update(
                mapOf("viewsCount" to FieldValue.increment(1))
            ).await()
        }

    suspend fun toggleLikeReel(reel: Reel, myProfile: UserProfile): Result<Boolean> {
        return try {
            val uid = requireUserId()
            val ref = db.collection("reels").document(reel.id).collection("likes").document(uid)
            val snap = ref.get().await()
            val liked = !snap.exists()
            if (liked) {
                ref.set(mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
                db.collection("reels").document(reel.id).update(
                    mapOf("likesCount" to FieldValue.increment(1))
                ).await()
                if (reel.authorId != uid) {
                    sendNotification(
                        recipientId = reel.authorId,
                        actor = myProfile,
                        type = "LIKE",
                        message = "${myProfile.displayName} curtiu seu Reel",
                        targetId = reel.id
                    )
                }
            } else {
                ref.delete().await()
                if (reel.likesCount > 0L) {
                    db.collection("reels").document(reel.id).update(
                        mapOf("likesCount" to FieldValue.increment(-1))
                    ).await()
                }
            }
            Result.success(liked)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "reels/${reel.id}/likes")
            Result.failure(e)
        }
    }

    suspend fun addReelComment(reel: Reel, author: UserProfile, text: String): Result<Unit> =
        runCatchingMutation(OperationType.CREATE, "reels/${reel.id}/comments") {
            val uid = requireUserId()
            val cleanText = text.trim().take(500)
            require(cleanText.isNotEmpty()) { "Comentário vazio." }
            db.collection("reels").document(reel.id).collection("comments").document().set(
                mapOf(
                    "authorId" to uid,
                    "authorName" to author.displayName.take(60),
                    "authorHandle" to author.handle.take(30),
                    "authorAvatarKey" to com.example.util.MediaCompressor.sanitizeMediaKey(author.avatarKey, 220_000, ""),
                    "text" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("reels").document(reel.id).update(
                mapOf("commentsCount" to FieldValue.increment(1))
            ).await()
            if (reel.authorId != uid) {
                sendNotification(
                    recipientId = reel.authorId,
                    actor = author,
                    type = "COMMENT",
                    message = "${author.displayName} comentou no seu Reel",
                    targetId = reel.id
                )
            }
            val reelCommentMentions = extractMentions(cleanText)
            if (reelCommentMentions.isNotEmpty()) {
                val senderHandle = author.handle.trim().ifBlank { "zuppy" }
                notifyMentionedUsers(
                    handles = reelCommentMentions,
                    actor = author,
                    message = "@$senderHandle mencionou você em um comentário de Reel.",
                    targetId = reel.id,
                    type = "TAG",
                    excludeUids = setOf(reel.authorId)
                )
            }
        }

    // --- Direct Messages ---

    fun observeChats(uid: String): Flow<List<ChatThread>> =
        db.collection("chats")
            .whereArrayContains("participantIds", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ChatThread::class.java, est)
                    .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "chats", uid)

    fun observeMessages(chatId: String, uid: String): Flow<List<ChatMessage>> =
        db.collection("chats").document(chatId).collection("messages")
            .whereArrayContains("participantIds", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ChatMessage::class.java, est)
                    .sortedBy { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "chats/$chatId/messages", uid)

    suspend fun getOrCreateChat(me: UserProfile, other: UserProfile): Result<ChatThread> {
        return try {
            val uid = requireUserId()
            val myUid = me.uid.ifBlank { uid }.trim()
            val otherUid = other.uid.ifBlank { other.id }.trim()
            require(otherUid.isNotBlank() && otherUid != myUid) {
                "Usuário inválido para conversa."
            }
            val sorted = listOf(myUid, otherUid).sorted()
            val chatId = "${sorted[0]}_${sorted[1]}"
            val ref = db.collection("chats").document(chatId)
            val snap = ref.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(ChatThread::class.java, est)
                    ?: error("Falha ao abrir conversa.")
                return Result.success(existing)
            }
            val userA = if (myUid == sorted[0]) me else other
            val userB = if (myUid == sorted[0]) other else me
            val userAName = userA.displayName.trim().take(60).ifBlank { "Usuário Zuppy" }
            val userAHandle = userA.handle.trim().take(30)
            val userAAvatarKey = userA.avatarKey.trim().take(500)
            val userBName = userB.displayName.trim().take(60).ifBlank { "Usuário Zuppy" }
            val userBHandle = userB.handle.trim().take(30)
            val userBAvatarKey = userB.avatarKey.trim().take(500)

            ref.set(
                mapOf(
                    "participantIds" to sorted,
                    "userAId" to sorted[0],
                    "userAName" to userAName,
                    "userAHandle" to userAHandle,
                    "userAAvatarKey" to userAAvatarKey,
                    "userBId" to sorted[1],
                    "userBName" to userBName,
                    "userBHandle" to userBHandle,
                    "userBAvatarKey" to userBAvatarKey,
                    "lastMessageText" to "Conversa iniciada",
                    "lastMessageType" to "TEXT",
                    "lastSenderId" to myUid,
                    "unreadBy" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val nowTs = Timestamp.now()
            val created = ChatThread(
                id = chatId,
                participantIds = sorted,
                userAId = sorted[0],
                userAName = userAName,
                userAHandle = userAHandle,
                userAAvatarKey = userAAvatarKey,
                userBId = sorted[1],
                userBName = userBName,
                userBHandle = userBHandle,
                userBAvatarKey = userBAvatarKey,
                lastMessageText = "Conversa iniciada",
                lastMessageType = "TEXT",
                lastSenderId = myUid,
                unreadBy = emptyList(),
                createdAt = nowTs,
                updatedAt = nowTs
            )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "chats")
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        chat: ChatThread,
        sender: UserProfile,
        text: String,
        mediaKey: String = "",
        messageType: String = "TEXT",
        audioDurationSec: Long = 0L,
        audioDataUrl: String = "",
        replyToMessageId: String = "",
        replyToText: String = "",
        replyToSenderId: String = "",
        sharedPostId: String = "",
        sharedPostAuthor: String = "",
        sharedPostCaption: String = "",
        forwarded: Boolean = false
    ): Result<Unit> = runCatchingMutation(OperationType.CREATE, "chats/${chat.id}/messages") {
        val uid = requireUserId()
        val otherUid = chat.otherUserId(uid)
        val msgPayload = mutableMapOf<String, Any>(
            "participantIds" to chat.participantIds,
            "senderId" to uid,
            "messageType" to messageType,
            "seen" to false,
            "deleted" to false,
            "forwarded" to forwarded,
            "audioDurationSec" to audioDurationSec.coerceIn(0L, 600L),
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (text.isNotBlank()) msgPayload["text"] = text.trim().take(1000)
        if (mediaKey.isNotBlank()) msgPayload["mediaKey"] = com.example.util.MediaCompressor.sanitizeMediaKey(mediaKey, 220_000, "")
        if (audioDataUrl.isNotBlank() && audioDataUrl.length <= 200_000) {
            msgPayload["audioDataUrl"] = audioDataUrl
        }
        if (replyToMessageId.isNotBlank()) {
            msgPayload["replyToMessageId"] = replyToMessageId.take(128)
            msgPayload["replyToText"] = replyToText.trim().take(200)
            msgPayload["replyToSenderId"] = replyToSenderId.take(128)
        }
        if (sharedPostId.isNotBlank()) msgPayload["sharedPostId"] = sharedPostId.take(128)
        if (sharedPostAuthor.isNotBlank()) msgPayload["sharedPostAuthor"] = sharedPostAuthor.trim().take(80)
        if (sharedPostCaption.isNotBlank()) msgPayload["sharedPostCaption"] = sharedPostCaption.trim().take(240)

        db.collection("chats").document(chat.id).collection("messages").document().set(msgPayload).await()
        val preview = when (messageType) {
            "PHOTO" -> "📷 Foto"
            "AUDIO" -> "🎤 Áudio (${audioDurationSec}s)"
            "STICKER" -> "✨ Figurinha: $text"
            "POST_SHARE" -> "📤 Publicação compartilhada"
            else -> text.trim().take(120)
        }
        db.collection("chats").document(chat.id).update(
            mapOf(
                "lastMessageText" to preview,
                "lastMessageType" to messageType,
                "lastSenderId" to uid,
                "unreadBy" to listOf(otherUid),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        if (otherUid != uid) {
            sendNotification(
                recipientId = otherUid,
                actor = sender,
                type = "MESSAGE",
                message = "${sender.displayName}: $preview",
                targetId = chat.id
            )
        }
    }

    suspend fun markChatSeen(chat: ChatThread, messages: List<ChatMessage>): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "chats/${chat.id}") {
            val uid = requireUserId()
            if (uid in chat.unreadBy) {
                db.collection("chats").document(chat.id).update(
                    mapOf("unreadBy" to FieldValue.arrayRemove(uid), "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
            messages.filter { it.senderId != uid && !it.seen }.take(20).forEach { msg ->
                db.collection("chats").document(chat.id).collection("messages").document(msg.id)
                    .update(mapOf("seen" to true)).await()
            }
        }

    suspend fun softDeleteChatMessage(chatId: String, messageId: String): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "chats/$chatId/messages/$messageId") {
            db.collection("chats").document(chatId).collection("messages").document(messageId)
                .update(
                    mapOf(
                        "deleted" to true,
                        "text" to "",
                        "mediaKey" to "",
                        "audioDataUrl" to ""
                    )
                ).await()
        }

    suspend fun toggleChatMessageReaction(
        chatId: String,
        message: ChatMessage,
        emoji: String
    ): Result<Unit> = runCatchingMutation(OperationType.UPDATE, "chats/$chatId/messages/${message.id}") {
        val uid = requireUserId()
        require(emoji in CHAT_REACTION_EMOJIS) { "Emoji não suportado." }
        val ref = db.collection("chats").document(chatId).collection("messages").document(message.id)
        val currentEmoji = message.reactionBy(uid)
        val value: Any = if (currentEmoji == emoji) FieldValue.delete() else emoji
        ref.update(com.google.firebase.firestore.FieldPath.of("reactions", uid), value).await()
    }

    suspend fun editChatMessage(
        chat: ChatThread,
        message: ChatMessage,
        newText: String
    ): Result<Unit> = runCatchingMutation(OperationType.UPDATE, "chats/${chat.id}/messages/${message.id}") {
        val uid = requireUserId()
        val cleanText = newText.trim().take(1000)
        require(cleanText.isNotEmpty()) { "A mensagem não pode ficar vazia." }
        require(message.canEditBy(uid)) { "O prazo de 15 minutos para editar esta mensagem expirou." }
        db.collection("chats").document(chat.id).collection("messages").document(message.id)
            .update(
                mapOf(
                    "text" to cleanText,
                    "editedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        if (chat.lastSenderId == uid && chat.lastMessageType == "TEXT" &&
            chat.lastMessageText.trim() == message.text.trim().take(120)
        ) {
            db.collection("chats").document(chat.id)
                .update(mapOf("lastMessageText" to cleanText.take(120)))
                .await()
        }
    }

    suspend fun toggleChatPinned(chatId: String, currentlyPinned: Boolean): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "chats/$chatId") {
            val uid = requireUserId()
            val updateValue = if (currentlyPinned) FieldValue.arrayRemove(uid) else FieldValue.arrayUnion(uid)
            db.collection("chats").document(chatId)
                .update(mapOf("pinnedBy" to updateValue))
                .await()
        }

    suspend fun toggleChatMuted(chatId: String, currentlyMuted: Boolean): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "chats/$chatId") {
            val uid = requireUserId()
            val updateValue = if (currentlyMuted) FieldValue.arrayRemove(uid) else FieldValue.arrayUnion(uid)
            db.collection("chats").document(chatId)
                .update(mapOf("mutedBy" to updateValue))
                .await()
        }

    suspend fun forwardMessageToChat(
        targetChat: ChatThread,
        sender: UserProfile,
        message: ChatMessage
    ): Result<Unit> = sendMessage(
        chat = targetChat,
        sender = sender,
        text = message.text,
        mediaKey = message.mediaKey,
        messageType = message.messageType,
        audioDurationSec = message.audioDurationSec,
        audioDataUrl = message.audioDataUrl,
        sharedPostId = message.sharedPostId,
        sharedPostAuthor = message.sharedPostAuthor,
        sharedPostCaption = message.sharedPostCaption,
        forwarded = true
    )

    suspend fun updateChatTyping(chatId: String, isTyping: Boolean): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "chats/$chatId") {
            val uid = requireUserId()
            if (chatId.isBlank()) return@runCatchingMutation
            val value: Any = if (isTyping) System.currentTimeMillis() else FieldValue.delete()
            db.collection("chats").document(chatId)
                .update(com.google.firebase.firestore.FieldPath.of("typingBy", uid), value)
                .await()
        }

    suspend fun adminHideChatMessage(targetId: String, reason: String): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "chats/messages/$targetId") {
            val (chatId, messageId) = parseChatMessageTargetId(targetId)
                ?: throw IllegalArgumentException("Identificador de mensagem inválido.")
            val cleanReason = reason.trim().take(300).ifBlank { "Mensagem ocultada pela moderação." }
            db.collection("chats").document(chatId).collection("messages").document(messageId)
                .update(
                    mapOf(
                        "hiddenByAdmin" to true,
                        "moderationReason" to cleanReason
                    )
                ).await()
            logAdminAction(
                action = "CHAT_MESSAGE_HIDDEN",
                targetType = "MESSAGE",
                targetId = targetId,
                details = "Mensagem ocultada pela moderação: $cleanReason"
            )
        }

    suspend fun markNotificationRead(notifId: String): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "notifications/$notifId") {
            if (notifId.isBlank()) return@runCatchingMutation
            db.collection("notifications").document(notifId)
                .update(mapOf("read" to true)).await()
        }

    private fun parseChatMessageTargetId(targetId: String): Pair<String, String>? {
        val clean = targetId.trim()
        if (clean.contains("__")) {
            val idx = clean.lastIndexOf("__")
            val chatId = clean.substring(0, idx)
            val msgId = clean.substring(idx + 2)
            if (chatId.isNotBlank() && msgId.isNotBlank()) return chatId to msgId
        }
        val idx = clean.lastIndexOf('_')
        if (idx > 0 && idx < clean.lastIndex) {
            return clean.substring(0, idx) to clean.substring(idx + 1)
        }
        return null
    }

    // --- Notifications ---

    fun observeNotifications(uid: String): Flow<List<AppNotification>> =
        db.collection("notifications")
            .whereEqualTo("recipientId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(AppNotification::class.java, est)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "notifications", uid)

    private suspend fun sendNotification(
        recipientId: String,
        actor: UserProfile,
        type: String,
        message: String,
        targetId: String
    ) {
        try {
            val uid = auth.currentUser?.uid ?: return
            db.collection("notifications").document().set(
                mapOf(
                    "recipientId" to recipientId,
                    "actorId" to uid,
                    "actorName" to actor.displayName.take(60).ifBlank { "Zuppy" },
                    "actorHandle" to actor.handle.take(30).ifBlank { "zuppy" },
                    "actorAvatarKey" to com.example.util.MediaCompressor.sanitizeMediaKey(actor.avatarKey, 220_000, ""),
                    "type" to type,
                    "message" to message.take(200),
                    "targetId" to targetId.take(128),
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notifications")
        }
    }

    private suspend fun notifyMentionedUsers(
        handles: List<String>,
        actor: UserProfile,
        message: String,
        targetId: String,
        type: String = "TAG",
        excludeUids: Set<String> = emptySet()
    ) {
        val currentUid = auth.currentUser?.uid ?: return
        val notifiedUids = mutableSetOf<String>()
        handles.map { it.trim().trimStart('@').lowercase(Locale.ROOT) }
            .filter { it.isNotBlank() }
            .distinct()
            .take(10)
            .forEach { handle ->
                try {
                    val matches = db.collection("users")
                        .whereEqualTo("handle", handle)
                        .get()
                        .await()
                    matches.documents.forEach { doc ->
                        val recipientId = doc.id
                        if (recipientId.isNotBlank() &&
                            recipientId != currentUid &&
                            recipientId !in excludeUids &&
                            notifiedUids.add(recipientId)
                        ) {
                            sendNotification(
                                recipientId = recipientId,
                                actor = actor,
                                type = type,
                                message = message.take(200),
                                targetId = targetId
                            )
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Best-effort mention notification; never fail the parent mutation.
                }
            }
    }

    suspend fun markAllNotificationsRead(notifications: List<AppNotification>): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "notifications") {
            requireUserId()
            notifications.filter { !it.read }.take(30).forEach { notif ->
                db.collection("notifications").document(notif.id)
                    .update(mapOf("read" to true)).await()
            }
        }

    suspend fun deleteNotification(notifId: String): Result<Unit> =
        runCatchingMutation(OperationType.DELETE, "notifications/$notifId") {
            requireUserId()
            if (notifId.isBlank()) return@runCatchingMutation
            db.collection("notifications").document(notifId).delete().await()
        }

    suspend fun clearReadNotifications(notifications: List<AppNotification>): Result<Unit> =
        runCatchingMutation(OperationType.DELETE, "notifications") {
            requireUserId()
            val toDelete = notifications.filter { it.read && it.id.isNotBlank() }.take(40)
            if (toDelete.isEmpty()) return@runCatchingMutation
            val batch = db.batch()
            toDelete.forEach { notif ->
                batch.delete(db.collection("notifications").document(notif.id))
            }
            batch.commit().await()
        }

    // --- Reports & Admin Moderation ---

    suspend fun createReport(targetType: String, targetId: String, reason: String): Result<Unit> =
        runCatchingMutation(OperationType.CREATE, "reports") {
            val uid = requireUserId()
            db.collection("reports").document().set(
                mapOf(
                    "reporterId" to uid,
                    "targetType" to targetType,
                    "targetId" to targetId.take(128),
                    "reason" to reason.trim().take(300).ifBlank { "Conteúdo impróprio" },
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    fun observeReportsForAdmin(uid: String): Flow<List<SafetyReport>> =
        db.collection("reports")
            .snapshots()
            .map { snap ->
                snap.toObjects(SafetyReport::class.java, est)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "reports", uid)

    sealed interface AdminAccessResult {
        data class Authorized(val role: AdminRole) : AdminAccessResult
        data class InvitePending(val invite: AdminInvite) : AdminAccessResult
        data class Suspended(val role: AdminRole) : AdminAccessResult
        data object Denied : AdminAccessResult
    }

    fun observeAdmins(uid: String): Flow<List<AdminRole>> =
        db.collection("admins")
            .snapshots()
            .map { snap ->
                snap.toObjects(AdminRole::class.java, est)
                    .sortedWith(
                        compareBy<AdminRole>(
                            { when (it.role) { "SUPER_ADMIN" -> 0; "ADMIN" -> 1; else -> 2 } },
                            { it.displayName.lowercase(Locale.ROOT) }
                        )
                    )
            }
            .logFirestoreErrors(OperationType.LIST, "admins", uid)

    fun observeAdminInvites(uid: String): Flow<List<AdminInvite>> =
        db.collection("adminInvites")
            .snapshots()
            .map { snap ->
                snap.toObjects(AdminInvite::class.java, est)
                    .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "adminInvites", uid)

    fun observeMyPendingInvite(email: String, uid: String): Flow<AdminInvite?> {
        val cleanEmail = normalizeEmail(email)
        if (cleanEmail.length < 5) return flow {}
        return db.collection("adminInvites")
            .whereEqualTo("email", cleanEmail)
            .snapshots()
            .map { snap ->
                snap.toObjects(AdminInvite::class.java, est)
                    .firstOrNull { it.status == "PENDING" }
            }
            .catch { emit(null) }
    }

    fun isPrincipalAdminEmail(email: String?): Boolean =
        normalizeEmail(email) in PRINCIPAL_ADMIN_EMAILS

    suspend fun resolveAdminAccess(
        user: FirebaseUser,
        forceRefreshToken: Boolean = false
    ): AdminAccessResult {
        val (claimEmail, claimVerified) = try {
            if (forceRefreshToken) {
                runCatching { user.reload().await() }
            }
            val tokenResult = user.getIdToken(forceRefreshToken).await()
            val email = ((tokenResult.claims["email"] as? String) ?: user.email).orEmpty()
            val verified = (tokenResult.claims["email_verified"] as? Boolean) ?: user.isEmailVerified
            email to verified
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            user.email.orEmpty() to user.isEmailVerified
        }

        val normalizedEmail = normalizeEmail(claimEmail)

        if (isPrincipalAdminEmail(normalizedEmail) && claimVerified) {
            val safeDisplayName = (user.displayName ?: "").trim().ifBlank { "Admin Principal Zuppy" }.take(80)
            val fallbackRole = AdminRole(
                id = user.uid,
                uid = user.uid,
                displayName = safeDisplayName,
                email = normalizedEmail,
                avatarKey = "mascot",
                role = "SUPER_ADMIN",
                status = "ACTIVE",
                permissions = AdminPermission.allKeys,
                addedBy = user.uid
            )
            // Keep principal admin registered and lastAccessAt updated in /admins/{uid}
            val resolved = runCatching {
                val ref = db.collection("admins").document(user.uid)
                val snap = ref.get().await()
                if (!snap.exists()) {
                    ref.set(
                        mapOf(
                            "uid" to user.uid.take(128),
                            "displayName" to safeDisplayName,
                            "email" to normalizedEmail,
                            "avatarKey" to "mascot",
                            "role" to "SUPER_ADMIN",
                            "status" to "ACTIVE",
                            "permissions" to AdminPermission.allKeys,
                            "addedBy" to user.uid.take(128),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "lastAccessAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    fallbackRole
                } else {
                    val existing = snap.toObject(AdminRole::class.java, est) ?: fallbackRole
                    val updatedName = (user.displayName ?: existing.displayName).trim().ifBlank { "Admin Principal Zuppy" }.take(80)
                    runCatching {
                        ref.update(
                            mapOf(
                                "displayName" to updatedName,
                                "email" to normalizedEmail,
                                "status" to "ACTIVE",
                                "permissions" to AdminPermission.allKeys,
                                "lastAccessAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                    existing.copy(
                        displayName = updatedName,
                        email = normalizedEmail,
                        status = "ACTIVE",
                        role = "SUPER_ADMIN",
                        permissions = AdminPermission.allKeys
                    )
                }
            }.getOrDefault(fallbackRole)
            return AdminAccessResult.Authorized(resolved)
        }

        // Check existing admin/moderator record in /admins/{uid}
        val existingAdmin = try {
            val snap = db.collection("admins").document(user.uid).get().await()
            if (snap.exists()) snap.toObject(AdminRole::class.java, est) else null
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }

        if (existingAdmin != null) {
            if (existingAdmin.role == "SUPER_ADMIN") {
                return AdminAccessResult.Denied
            }
            return if (existingAdmin.isActive) {
                runCatching {
                    db.collection("admins").document(user.uid).update(
                        mapOf("lastAccessAt" to FieldValue.serverTimestamp())
                    ).await()
                }
                AdminAccessResult.Authorized(existingAdmin)
            } else {
                AdminAccessResult.Suspended(existingAdmin)
            }
        }

        // Check if this verified Google account has a PENDING admin invitation
        if (claimVerified && normalizedEmail.length >= 5) {
            val pendingInvite = try {
                val inviteRef = db.collection("adminInvites").document(inviteDocIdForEmail(normalizedEmail))
                val snap = inviteRef.get().await()
                val inv = if (snap.exists()) snap.toObject(AdminInvite::class.java, est) else null
                inv?.takeIf { it.status == "PENDING" }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            if (pendingInvite != null) {
                return AdminAccessResult.InvitePending(pendingInvite)
            }
        }

        return AdminAccessResult.Denied
    }

    suspend fun isUserAdmin(user: FirebaseUser, forceRefreshToken: Boolean = false): Boolean =
        resolveAdminAccess(user, forceRefreshToken) is AdminAccessResult.Authorized

    fun observeAuditLogsForAdmin(uid: String): Flow<List<AdminAuditLog>> =
        db.collection("auditLogs")
            .snapshots()
            .map { snap ->
                snap.toObjects(AdminAuditLog::class.java, est)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "auditLogs", uid)

    suspend fun logAdminAction(
        action: String,
        targetType: String,
        targetId: String,
        details: String
    ) {
        val user = auth.currentUser ?: return
        runCatching {
            db.collection("auditLogs").document().set(
                mapOf(
                    "adminUid" to user.uid.take(128),
                    "adminName" to (user.displayName ?: "Admin Zuppy").trim().take(80),
                    "adminEmail" to (user.email ?: "").trim().take(120),
                    "action" to action.trim().take(60),
                    "targetType" to targetType.trim().take(40),
                    "targetId" to targetId.trim().take(128),
                    "details" to details.trim().take(300),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    fun observePlatformSettings(): Flow<PlatformSettings> =
        db.collection("platformSettings").document("global")
            .snapshots()
            .map { snap ->
                snap.toObject(PlatformSettings::class.java, est) ?: PlatformSettings()
            }

    suspend fun savePlatformSettings(settings: PlatformSettings): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "platformSettings/global") {
            val uid = requireUserId()
            val user = auth.currentUser
            val cleanName = settings.appName.trim().take(40).ifBlank { "Zuppy" }
            val cleanTagline = settings.tagline.trim().take(140)
            val cleanLogo = settings.logoKey.trim().take(500).ifBlank { "mascot" }
            val cleanPrimary = settings.primaryColorHex.trim().take(9).ifBlank { "#1D9BF0" }
            val cleanAccent = settings.accentColorHex.trim().take(9).ifBlank { "#2563EB" }
            db.collection("platformSettings").document("global").set(
                mapOf(
                    "appName" to cleanName,
                    "tagline" to cleanTagline,
                    "logoKey" to cleanLogo,
                    "primaryColorHex" to cleanPrimary,
                    "accentColorHex" to cleanAccent,
                    "registrationsEnabled" to settings.registrationsEnabled,
                    "maintenanceMode" to settings.maintenanceMode,
                    "requireLegalAcceptance" to settings.requireLegalAcceptance,
                    "updatedByUid" to uid,
                    "updatedByName" to (user?.displayName ?: "Proprietário").trim().take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction(
                "UPDATE_PLATFORM_SETTINGS",
                "PLATFORM",
                "global",
                "Configurações salvas: nome=$cleanName, cadastros=${if (settings.registrationsEnabled) "ON" else "OFF"}, manutenção=${if (settings.maintenanceMode) "ON" else "OFF"}"
            )
        }

    suspend fun loadUserEmailsForSuperAdmin(userIds: List<String>): Map<String, String> {
        val result = mutableMapOf<String, String>()
        userIds.distinct().take(120).forEach { targetUid ->
            if (targetUid.isBlank()) return@forEach
            runCatching {
                val snap = db.collection("users").document(targetUid)
                    .collection("private").document("info").get().await()
                val email = snap.getString("email").orEmpty().trim()
                if (email.isNotBlank()) result[targetUid] = email
            }
        }
        return result
    }

    suspend fun updateReportStatus(
        reportId: String,
        status: String,
        priority: String? = null,
        resolutionNote: String = ""
    ): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "reports/$reportId") {
            val uid = requireUserId()
            val cleanStatus = status.uppercase(Locale.ROOT).takeIf {
                it in setOf("OPEN", "IN_REVIEW", "REVIEWED", "APPROVED", "REMOVED", "REJECTED", "DISMISSED", "RESOLVED")
            } ?: "REVIEWED"
            val cleanNote = resolutionNote.trim().take(300)
            val payload = mutableMapOf<String, Any>(
                "status" to cleanStatus,
                "resolvedBy" to uid,
                "resolutionNote" to cleanNote,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            priority?.uppercase(Locale.ROOT)?.takeIf { it in setOf("HIGH", "MEDIUM", "LOW") }?.let {
                payload["priority"] = it
            }
            db.collection("reports").document(reportId).update(payload).await()
            val detail = buildString {
                append("Denúncia marcada como ${AdminAnalytics.reportStatusLabel(cleanStatus)}")
                priority?.let { append(" (prioridade ${AdminAnalytics.reportPriorityLabel(it)})") }
                if (cleanNote.isNotBlank()) append(" — $cleanNote")
            }
            logAdminAction("REPORT_$cleanStatus", "REPORT", reportId, detail.take(300))
        }

    suspend fun adminToggleUserSuspended(
        targetUid: String,
        suspend: Boolean,
        reason: String = "",
        durationHours: Long? = null
    ): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "users/$targetUid") {
            val actorUid = requireUserId()
            if (targetUid.isBlank()) {
                throw IllegalArgumentException("ID do usuário inválido.")
            }
            if (targetUid == actorUid) {
                throw IllegalArgumentException("Você não pode suspender a própria conta administrativa.")
            }
            val cleanReason = reason.trim().take(300)
            if (suspend && cleanReason.length < 5) {
                throw IllegalArgumentException("Informe uma justificativa com pelo menos 5 caracteres para suspender a conta.")
            }
            val untilTimestamp = if (suspend && durationHours != null && durationHours > 0L) {
                Timestamp(java.util.Date(System.currentTimeMillis() + durationHours * 3_600_000L))
            } else {
                null
            }
            val updates = mutableMapOf<String, Any?>(
                "suspended" to suspend,
                "suspendReason" to if (suspend) cleanReason else "",
                "suspendedUntil" to untilTimestamp,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (suspend) {
                updates["online"] = false
            } else {
                updates["banned"] = false
                updates["banReason"] = ""
                updates["bannedAt"] = null
            }
            db.collection("users").document(targetUid).update(updates).await()
            val deadlineText = untilTimestamp?.let { " até ${formatFullDateTime(it)}" }.orEmpty()
            val details = if (suspend) {
                "Conta suspensa pela moderação$deadlineText" + if (cleanReason.isNotBlank()) " — $cleanReason" else ""
            } else {
                "Conta reativada pela moderação" + if (cleanReason.isNotBlank()) " — $cleanReason" else ""
            }
            logAdminAction(
                if (suspend) "SUSPEND_USER" else "REACTIVATE_USER",
                "USER",
                targetUid,
                details.take(300)
            )
            val actorName = auth.currentUser?.displayName?.trim()?.take(60)?.ifBlank { "Moderação Zuppy" } ?: "Moderação Zuppy"
            sendNotification(
                recipientId = targetUid,
                actor = UserProfile(uid = actorUid, displayName = actorName, handle = "zuppy_admin"),
                type = "MODERATION",
                message = if (suspend) {
                    "Sua conta foi suspensa$deadlineText: $cleanReason. Você pode enviar uma apelação."
                } else {
                    "Sua conta foi reativada pela moderação. Bem-vindo(a) de volta!"
                },
                targetId = targetUid
            )
        }

    suspend fun adminWarnUser(
        targetUid: String,
        reason: String
    ): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "users/$targetUid") {
            val actorUid = requireUserId()
            if (targetUid.isBlank()) {
                throw IllegalArgumentException("ID do usuário inválido.")
            }
            if (targetUid == actorUid) {
                throw IllegalArgumentException("Você não pode enviar advertência para a própria conta.")
            }
            val cleanReason = reason.trim().take(300)
            if (cleanReason.length < 5) {
                throw IllegalArgumentException("Informe um motivo com pelo menos 5 caracteres para advertir o usuário.")
            }
            db.collection("users").document(targetUid).update(
                mapOf(
                    "warningsCount" to FieldValue.increment(1),
                    "lastWarningReason" to cleanReason,
                    "lastWarningAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction(
                "WARN_USER",
                "USER",
                targetUid,
                "Advertência enviada — $cleanReason".take(300)
            )
            val actorName = auth.currentUser?.displayName?.trim()?.take(60)?.ifBlank { "Moderação Zuppy" } ?: "Moderação Zuppy"
            sendNotification(
                recipientId = targetUid,
                actor = UserProfile(uid = actorUid, displayName = actorName, handle = "zuppy_admin"),
                type = "MODERATION",
                message = "Advertência da moderação: $cleanReason",
                targetId = targetUid
            )
        }

    suspend fun adminBanUser(
        targetUid: String,
        ban: Boolean,
        reason: String
    ): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "users/$targetUid") {
            val actorUid = requireUserId()
            if (targetUid.isBlank()) {
                throw IllegalArgumentException("ID do usuário inválido.")
            }
            if (targetUid == actorUid) {
                throw IllegalArgumentException("Você não pode banir a própria conta administrativa.")
            }
            val cleanReason = reason.trim().take(300)
            if (ban && cleanReason.length < 5) {
                throw IllegalArgumentException("Informe uma justificativa com pelo menos 5 caracteres para banir a conta.")
            }
            val updates = mutableMapOf<String, Any?>(
                "banned" to ban,
                "suspended" to ban,
                "banReason" to if (ban) cleanReason else "",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (ban) {
                updates["bannedAt"] = FieldValue.serverTimestamp()
                updates["suspendedUntil"] = null
                updates["online"] = false
            } else {
                updates["suspendReason"] = ""
                updates["suspendedUntil"] = null
                updates["bannedAt"] = null
            }
            db.collection("users").document(targetUid).update(updates).await()
            logAdminAction(
                if (ban) "BAN_USER" else "UNBAN_USER",
                "USER",
                targetUid,
                (if (ban) "Conta BANIDA — $cleanReason" else "Banimento revogado" + if (cleanReason.isNotBlank()) " — $cleanReason" else "").take(300)
            )
            val actorName = auth.currentUser?.displayName?.trim()?.take(60)?.ifBlank { "Moderação Zuppy" } ?: "Moderação Zuppy"
            sendNotification(
                recipientId = targetUid,
                actor = UserProfile(uid = actorUid, displayName = actorName, handle = "zuppy_admin"),
                type = "MODERATION",
                message = if (ban) {
                    "Sua conta foi banida: $cleanReason. Você pode enviar uma apelação."
                } else {
                    "O banimento da sua conta foi revogado pela moderação."
                },
                targetId = targetUid
            )
        }

    fun observeMyModerationAppeals(uid: String): Flow<List<ModerationAppeal>> =
        db.collection("moderationAppeals")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ModerationAppeal::class.java, est)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "moderationAppeals", uid)

    fun observeAllModerationAppealsForAdmin(uid: String): Flow<List<ModerationAppeal>> =
        db.collection("moderationAppeals")
            .snapshots()
            .map { snap ->
                snap.toObjects(ModerationAppeal::class.java, est)
                    .sortedWith(
                        compareBy<ModerationAppeal> { if (it.status == "PENDING") 0 else 1 }
                            .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                    )
            }
            .logFirestoreErrors(OperationType.LIST, "moderationAppeals", uid)

    suspend fun submitModerationAppeal(
        user: UserProfile,
        message: String
    ): Result<Unit> = runCatchingMutation(OperationType.CREATE, "moderationAppeals") {
        val uid = requireUserId()
        val cleanMessage = message.trim().take(1000)
        if (cleanMessage.length < 10) {
            throw IllegalArgumentException("Explique sua contestação com pelo menos 10 caracteres.")
        }
        val actionType = if (user.banned) "BAN" else "SUSPENSION"
        val originalReason = if (user.banned) user.banReason else user.suspendReason
        val payload = mutableMapOf<String, Any>(
            "userId" to uid,
            "userName" to user.displayName.trim().take(60).ifBlank { "Usuário Zuppy" },
            "userHandle" to user.handle.trim().take(30).ifBlank { "usuario" },
            "actionType" to actionType,
            "originalReason" to originalReason.trim().take(300),
            "appealMessage" to cleanMessage,
            "status" to "PENDING",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (user.avatarKey.isNotBlank()) {
            payload["userAvatarKey"] = user.avatarKey.trim().take(500)
        }
        db.collection("moderationAppeals").document().set(payload).await()
    }

    suspend fun adminReviewModerationAppeal(
        appeal: ModerationAppeal,
        approve: Boolean,
        responseNote: String
    ): Result<Unit> = runCatchingMutation(OperationType.UPDATE, "moderationAppeals/${appeal.id}") {
        val actorUid = requireUserId()
        val cleanResponse = responseNote.trim().take(500)
        if (cleanResponse.length < 5) {
            throw IllegalArgumentException("Escreva uma resposta com pelo menos 5 caracteres.")
        }
        val actorName = auth.currentUser?.displayName?.trim()?.take(80)?.ifBlank { "Admin Zuppy" } ?: "Admin Zuppy"
        val newStatus = if (approve) "APPROVED" else "REJECTED"
        db.collection("moderationAppeals").document(appeal.id).update(
            mapOf(
                "status" to newStatus,
                "adminResponse" to cleanResponse,
                "reviewedByUid" to actorUid,
                "reviewedByName" to actorName,
                "reviewedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        if (approve && appeal.userId.isNotBlank() && appeal.userId != actorUid) {
            db.collection("users").document(appeal.userId).update(
                mapOf<String, Any?>(
                    "suspended" to false,
                    "suspendReason" to "",
                    "banned" to false,
                    "banReason" to "",
                    "bannedAt" to null,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        logAdminAction(
            if (approve) "APPROVE_APPEAL" else "REJECT_APPEAL",
            "APPEAL",
            appeal.id,
            "${if (approve) "Apelação aprovada e conta reativada" else "Apelação recusada"} (@${appeal.userHandle}) — $cleanResponse".take(300)
        )

        if (appeal.userId.isNotBlank()) {
            sendNotification(
                recipientId = appeal.userId,
                actor = UserProfile(uid = actorUid, displayName = actorName.take(60), handle = "zuppy_admin"),
                type = "MODERATION",
                message = if (approve) {
                    "Sua apelação foi aprovada! Sua conta foi reativada."
                } else {
                    "Sua apelação foi analisada e recusada: $cleanResponse"
                },
                targetId = appeal.id
            )
        }
    }

    suspend fun adminToggleUserVerified(
        targetUid: String,
        verified: Boolean,
        badgeType: String = if (verified) VerificationBadgeType.VERIFIED.code else "NONE",
        reason: String = ""
    ): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "users/$targetUid") {
            requireUserId()
            val safeBadge = if (verified) {
                VerificationBadgeType.fromCode(badgeType).code
            } else {
                "NONE"
            }
            val cleanReason = reason.trim().take(200)
            db.collection("users").document(targetUid).update(
                mapOf(
                    "verified" to verified,
                    "badgeType" to safeBadge,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val badgeTitle = VerificationBadgeType.fromCode(safeBadge).title
            val detailText = if (verified) {
                "$badgeTitle concedido" + if (cleanReason.isNotBlank()) " — $cleanReason" else ""
            } else {
                "Selo de verificação revogado" + if (cleanReason.isNotBlank()) " — $cleanReason" else ""
            }
            logAdminAction(
                if (verified) "VERIFY_USER" else "REVOKE_VERIFICATION",
                "USER",
                targetUid,
                detailText.take(300)
            )
        }

    suspend fun adminTogglePostHidden(
        postId: String,
        hidden: Boolean,
        reason: String = ""
    ): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "posts/$postId") {
            requireUserId()
            val cleanReason = reason.trim().take(300)
            db.collection("posts").document(postId).update(
                mapOf(
                    "hidden" to hidden,
                    "moderationReason" to if (hidden) cleanReason else "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val detail = if (hidden) {
                "Publicação ocultada" + if (cleanReason.isNotBlank()) " — $cleanReason" else ""
            } else {
                "Publicação restaurada após revisão" + if (cleanReason.isNotBlank()) " — $cleanReason" else ""
            }
            logAdminAction(
                if (hidden) "HIDE_POST" else "RESTORE_POST",
                "POST",
                postId,
                detail.take(300)
            )
        }

    suspend fun adminDeletePostWithReason(post: Post, reason: String): Result<Unit> =
        runCatchingMutation(OperationType.DELETE, "posts/${post.id}") {
            requireUserId()
            val cleanReason = reason.trim().take(300)
            db.collection("posts").document(post.id).delete().await()
            logAdminAction(
                "DELETE_POST",
                "POST",
                post.id,
                ("Publicação de @${post.authorHandle} removida" + if (cleanReason.isNotBlank()) " — $cleanReason" else "").take(300)
            )
        }

    suspend fun adminDeleteReel(reelId: String, reason: String = ""): Result<Unit> =
        runCatchingMutation(OperationType.DELETE, "reels/$reelId") {
            requireUserId()
            val cleanReason = reason.trim().take(300)
            db.collection("reels").document(reelId).delete().await()
            logAdminAction(
                "DELETE_REEL",
                "REEL",
                reelId,
                ("Reel removido pela moderação" + if (cleanReason.isNotBlank()) " — $cleanReason" else "").take(300)
            )
        }

    suspend fun adminDeleteStory(storyId: String, reason: String = ""): Result<Unit> =
        runCatchingMutation(OperationType.DELETE, "stories/$storyId") {
            requireUserId()
            val cleanReason = reason.trim().take(300)
            db.collection("stories").document(storyId).delete().await()
            logAdminAction(
                "DELETE_STORY",
                "STORY",
                storyId,
                ("Story removido pela moderação" + if (cleanReason.isNotBlank()) " — $cleanReason" else "").take(300)
            )
        }

    suspend fun adminLogModerationReview(
        targetType: String,
        targetId: String,
        decision: String,
        note: String
    ): Result<Unit> =
        runCatchingMutation(OperationType.CREATE, "auditLogs") {
            requireUserId()
            val cleanNote = note.trim().take(240)
            logAdminAction(
                "REVIEW_DECISION",
                targetType.take(40),
                targetId.take(128),
                ("Decisão revisada ($decision)" + if (cleanNote.isNotBlank()) " — $cleanNote" else "").take(300)
            )
        }

    suspend fun loadAllCommentsForAdmin(posts: List<Post>, reels: List<Reel>): List<AdminCommentItem> {
        val result = mutableListOf<AdminCommentItem>()
        posts.take(25).forEach { post ->
            runCatching {
                val snap = db.collection("posts").document(post.id).collection("comments").get().await()
                snap.toObjects(Comment::class.java, est).forEach { c ->
                    result.add(
                        AdminCommentItem(
                            id = c.id,
                            parentType = "POST",
                            parentId = post.id,
                            parentLabel = "Post @${post.authorHandle}",
                            authorId = c.authorId,
                            authorName = c.authorName,
                            authorHandle = c.authorHandle,
                            text = c.text,
                            createdAt = c.createdAt
                        )
                    )
                }
            }
        }
        reels.take(25).forEach { reel ->
            runCatching {
                val snap = db.collection("reels").document(reel.id).collection("comments").get().await()
                snap.toObjects(Comment::class.java, est).forEach { c ->
                    result.add(
                        AdminCommentItem(
                            id = c.id,
                            parentType = "REEL",
                            parentId = reel.id,
                            parentLabel = "Reel @${reel.authorHandle}",
                            authorId = c.authorId,
                            authorName = c.authorName,
                            authorHandle = c.authorHandle,
                            text = c.text,
                            createdAt = c.createdAt
                        )
                    )
                }
            }
        }
        return result.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    }

    suspend fun adminDeleteComment(item: AdminCommentItem, reason: String = ""): Result<Unit> {
        val col = if (item.parentType == "REEL") "reels" else "posts"
        val cleanReason = reason.trim().take(300)
        return runCatchingMutation(OperationType.DELETE, "$col/${item.parentId}/comments/${item.id}") {
            requireUserId()
            db.collection(col).document(item.parentId)
                .collection("comments").document(item.id).delete().await()
            logAdminAction(
                "DELETE_COMMENT",
                "COMMENT",
                item.id,
                ("Comentário de @${item.authorHandle} removido (${item.parentLabel})" + if (cleanReason.isNotBlank()) " — $cleanReason" else "").take(300)
            )
        }
    }

    suspend fun adminAddRole(
        targetUid: String,
        displayName: String,
        email: String = "",
        avatarKey: String = "mascot",
        role: String,
        permissions: List<String> = AdminPermission.defaultsForRole(role)
    ): Result<Unit> =
        runCatchingMutation(OperationType.CREATE, "admins/$targetUid") {
            val uid = requireUserId()
            val safeRole = if (role in setOf("ADMIN", "MODERATOR")) role else "MODERATOR"
            val cleanPerms = permissions.filter { it in AdminPermission.allKeys }.distinct()
            val payload = mutableMapOf<String, Any>(
                "uid" to targetUid.take(128),
                "displayName" to displayName.trim().take(80).ifBlank { "Admin Zuppy" },
                "email" to normalizeEmail(email).take(120),
                "avatarKey" to avatarKey.ifBlank { "mascot" }.take(500),
                "role" to safeRole,
                "status" to "ACTIVE",
                "permissions" to cleanPerms,
                "addedBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "lastAccessAt" to FieldValue.serverTimestamp()
            )
            db.collection("admins").document(targetUid).set(payload).await()
            logAdminAction(
                "ADD_ADMIN",
                "ADMIN",
                targetUid,
                "$displayName adicionado como ${roleDisplayName(safeRole)} (${cleanPerms.size} permissões)"
            )
        }

    suspend fun adminUpdateRole(
        target: AdminRole,
        newRole: String,
        newStatus: String,
        newPermissions: List<String>
    ): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "admins/${target.uid}") {
            requireUserId()
            require(!target.isPrincipal) {
                "O Administrador Principal é protegido e não pode ser alterado ou rebaixado por terceiros."
            }
            val safeRole = if (newRole in setOf("ADMIN", "MODERATOR")) newRole else "MODERATOR"
            val safeStatus = if (newStatus in setOf("ACTIVE", "SUSPENDED")) newStatus else "ACTIVE"
            val cleanPerms = newPermissions.filter { it in AdminPermission.allKeys }.distinct()
            db.collection("admins").document(target.uid).update(
                mapOf(
                    "role" to safeRole,
                    "status" to safeStatus,
                    "permissions" to cleanPerms
                )
            ).await()
            logAdminAction(
                "UPDATE_ADMIN",
                "ADMIN",
                target.uid,
                "${target.displayName} atualizado: ${roleDisplayName(safeRole)}, status=$safeStatus, ${cleanPerms.size} permissões"
            )
        }

    suspend fun adminRemoveRole(target: AdminRole): Result<Unit> =
        runCatchingMutation(OperationType.DELETE, "admins/${target.uid}") {
            requireUserId()
            require(!target.isPrincipal) {
                "O Administrador Principal é protegido contra remoção."
            }
            db.collection("admins").document(target.uid).delete().await()
            logAdminAction(
                "REMOVE_ADMIN",
                "ADMIN",
                target.uid,
                "${target.displayName} (${roleDisplayName(target.role)}) removido da equipe administrativa"
            )
        }

    suspend fun sendAdminInvite(
        email: String,
        inviteeName: String,
        role: String,
        permissions: List<String>,
        inviterName: String
    ): Result<Unit> = runCatchingMutation(OperationType.CREATE, "adminInvites") {
        val uid = requireUserId()
        val cleanEmail = normalizeEmail(email)
        require(cleanEmail.length >= 5 && cleanEmail.contains("@") && cleanEmail.contains(".")) {
            "Informe um e-mail válido."
        }
        require(!isPrincipalAdminEmail(cleanEmail)) {
            "Este e-mail já é o Administrador Principal."
        }
        val safeRole = if (role in setOf("ADMIN", "MODERATOR")) role else "MODERATOR"
        val cleanPerms = permissions.filter { it in AdminPermission.allKeys }.distinct()
        require(cleanPerms.isNotEmpty()) {
            "Selecione ao menos uma permissão para o convite."
        }
        val docId = inviteDocIdForEmail(cleanEmail)
        val ref = db.collection("adminInvites").document(docId)
        val existingSnap = ref.get().await()
        if (existingSnap.exists()) {
            val existing = existingSnap.toObject(AdminInvite::class.java, est)
            if (existing?.status == "PENDING") {
                throw IllegalStateException("Já existe um convite pendente para $cleanEmail.")
            }
            if (existing?.status == "ACCEPTED") {
                throw IllegalStateException("Esta conta já aceitou um convite administrativo.")
            }
            // Re-activate cancelled or declined invite
            ref.update(
                mapOf(
                    "inviteeName" to inviteeName.trim().take(80),
                    "role" to safeRole,
                    "permissions" to cleanPerms,
                    "status" to "PENDING",
                    "invitedBy" to uid,
                    "invitedByName" to inviterName.trim().take(80),
                    "acceptedByUid" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.set(
                mapOf(
                    "email" to cleanEmail,
                    "inviteeName" to inviteeName.trim().take(80),
                    "role" to safeRole,
                    "permissions" to cleanPerms,
                    "status" to "PENDING",
                    "invitedBy" to uid,
                    "invitedByName" to inviterName.trim().take(80),
                    "acceptedByUid" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        logAdminAction(
            "SEND_ADMIN_INVITE",
            "INVITE",
            docId,
            "Convite enviado para $cleanEmail como ${roleDisplayName(safeRole)}"
        )
    }

    suspend fun cancelAdminInvite(invite: AdminInvite): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "adminInvites/${invite.id}") {
            requireUserId()
            db.collection("adminInvites").document(invite.id).update(
                mapOf(
                    "status" to "CANCELLED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction(
                "CANCEL_ADMIN_INVITE",
                "INVITE",
                invite.id,
                "Convite cancelado para ${invite.email}"
            )
        }

    suspend fun acceptAdminInvite(
        invite: AdminInvite,
        user: FirebaseUser,
        avatarKey: String
    ): Result<AdminRole> {
        return try {
            val cleanEmail = normalizeEmail(user.email)
            require(user.isEmailVerified && cleanEmail == normalizeEmail(invite.email)) {
                "Entre com a conta Google verificada correspondente ao convite (${invite.email})."
            }
            val displayName = (user.displayName ?: invite.inviteeName.ifBlank { "Admin Zuppy" }).trim().take(80)
            // 1. Create /admins/{uid} FIRST so rule validates against PENDING invite
            val adminRef = db.collection("admins").document(user.uid)
            adminRef.set(
                mapOf(
                    "uid" to user.uid.take(128),
                    "displayName" to displayName,
                    "email" to cleanEmail,
                    "avatarKey" to avatarKey.ifBlank { "mascot" }.take(500),
                    "role" to invite.role,
                    "status" to "ACTIVE",
                    "permissions" to invite.permissions,
                    "addedBy" to invite.invitedBy,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "lastAccessAt" to FieldValue.serverTimestamp()
                )
            ).await()
            // 2. Mark invite as ACCEPTED
            db.collection("adminInvites").document(invite.id).update(
                mapOf(
                    "status" to "ACCEPTED",
                    "acceptedByUid" to user.uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            // 3. Audit trail
            logAdminAction(
                "ACCEPT_ADMIN_INVITE",
                "ADMIN",
                user.uid,
                "$displayName ($cleanEmail) aceitou convite como ${roleDisplayName(invite.role)}"
            )
            val created = AdminRole(
                id = user.uid,
                uid = user.uid,
                displayName = displayName,
                email = cleanEmail,
                avatarKey = avatarKey.ifBlank { "mascot" },
                role = invite.role,
                status = "ACTIVE",
                permissions = invite.permissions,
                addedBy = invite.invitedBy
            )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "admins/${user.uid}")
            Result.failure(e)
        }
    }

    suspend fun declineAdminInvite(invite: AdminInvite): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "adminInvites/${invite.id}") {
            val uid = requireUserId()
            db.collection("adminInvites").document(invite.id).update(
                mapOf(
                    "status" to "DECLINED",
                    "acceptedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // --- Authenticity & Verification Seal Requests ---

    fun observeMyVerificationRequests(uid: String): Flow<List<VerificationRequest>> =
        db.collection("verificationRequests")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(VerificationRequest::class.java, est)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "verificationRequests", uid)

    fun observeAllVerificationRequestsForAdmin(uid: String): Flow<List<VerificationRequest>> =
        db.collection("verificationRequests")
            .snapshots()
            .map { snap ->
                snap.toObjects(VerificationRequest::class.java, est)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "verificationRequests", uid)

    fun observeVerificationHistory(requestId: String, uid: String): Flow<List<VerificationHistoryEntry>> =
        db.collection("verificationRequests").document(requestId)
            .collection("history")
            .whereEqualTo("requestOwnerUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(VerificationHistoryEntry::class.java, est)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "verificationRequests/$requestId/history", uid)

    fun observeVerificationHistoryForAdmin(requestId: String, adminUid: String): Flow<List<VerificationHistoryEntry>> =
        db.collection("verificationRequests").document(requestId)
            .collection("history")
            .snapshots()
            .map { snap ->
                snap.toObjects(VerificationHistoryEntry::class.java, est)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "verificationRequests/$requestId/history", adminUid)

    suspend fun submitVerificationRequest(
        author: UserProfile,
        fullName: String,
        badgeType: String,
        category: String,
        justification: String,
        contactPhone: String = "",
        rawLinks: String = "",
        evidence: VerificationEvidenceDraft? = null
    ): Result<Unit> = runCatchingMutation(OperationType.CREATE, "verificationRequests") {
        val uid = requireUserId()
        val firebaseUser = auth.currentUser
        val cleanHandle = author.handle.trim().take(30).let { if (it.length >= 2) it else "zuppy" }
        val safeBadge = VerificationBadgeType.fromCode(badgeType).code
        val safeCategory = if (category in VerificationCatalog.allowedCategoryCodes) category else "CRIADOR"
        val validatedLinks = VerificationValidation.parseAndValidateOfficialLinks(rawLinks).getOrThrow()
        VerificationValidation.validateSubmission(
            fullName = fullName,
            handle = cleanHandle,
            badgeType = safeBadge,
            category = safeCategory,
            justification = justification,
            contactPhone = contactPhone,
            rawLinks = rawLinks
        ).getOrThrow()
        if (evidence != null) {
            VerificationValidation.validateEvidenceMetadata(
                fileName = evidence.fileName,
                mimeType = evidence.mimeType,
                sizeBytes = evidence.sizeBytes
            ).getOrThrow()
            require(evidence.dataBase64.length in 1..VerificationCatalog.MAX_EVIDENCE_BASE64_LEN) {
                "Documento excede o limite seguro de envio (200 KB)."
            }
        }

        val reqRef = db.collection("verificationRequests").document()
        val cleanEmail = (firebaseUser?.email ?: "").trim().take(120)
        val emailVerified = firebaseUser?.isEmailVerified == true
        val cleanPhone = contactPhone.trim().take(24)

        val payload = mapOf(
            "userId" to uid,
            "displayName" to author.displayName.trim().take(60).ifBlank { "Criador Zuppy" },
            "handle" to cleanHandle,
            "avatarKey" to com.example.util.MediaCompressor.sanitizeMediaKey(author.avatarKey, 220_000, ""),
            "fullName" to fullName.trim().take(80),
            "badgeType" to safeBadge,
            "category" to safeCategory,
            "justification" to justification.trim().take(600),
            "contactEmail" to cleanEmail,
            "emailVerified" to emailVerified,
            "contactPhone" to cleanPhone,
            "officialLinks" to validatedLinks,
            "hasEvidence" to (evidence != null),
            "evidenceStatus" to if (evidence != null) "ATTACHED" else "NONE",
            "evidenceRetentionDays" to VerificationCatalog.DEFAULT_RETENTION_DAYS,
            "status" to "PENDING",
            "userResponse" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        reqRef.set(payload).await()

        if (evidence != null) {
            val expiryMillis = VerificationValidation.computeRetentionExpiryMillis(
                baseMillis = System.currentTimeMillis(),
                days = VerificationCatalog.DEFAULT_RETENTION_DAYS
            )
            reqRef.collection("evidence").document("doc").set(
                mapOf(
                    "ownerUid" to uid,
                    "fileName" to evidence.fileName.trim().take(120),
                    "mimeType" to evidence.mimeType.trim().lowercase(Locale.ROOT),
                    "sizeBytes" to evidence.sizeBytes,
                    "dataBase64" to evidence.dataBase64,
                    "retentionDays" to VerificationCatalog.DEFAULT_RETENTION_DAYS,
                    "retentionExpiresAt" to Timestamp(Date(expiryMillis)),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        reqRef.collection("history").document().set(
            mapOf(
                "requestOwnerUid" to uid,
                "actorUid" to uid,
                "actorName" to author.displayName.trim().take(80).ifBlank { "Usuário" },
                "actorRole" to "USER",
                "action" to "SUBMITTED",
                "previousStatus" to "NONE",
                "newStatus" to "PENDING",
                "badgeType" to safeBadge,
                "note" to "Solicitação enviada para análise da equipe autorizada.",
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun resubmitVerificationInfo(
        request: VerificationRequest,
        author: UserProfile,
        responseText: String,
        contactPhone: String,
        rawLinks: String,
        evidence: VerificationEvidenceDraft? = null
    ): Result<Unit> = runCatchingMutation(OperationType.UPDATE, "verificationRequests/${request.id}") {
        val uid = requireUserId()
        require(request.userId == uid) { "Você só pode responder à sua própria solicitação." }
        require(VerificationValidation.canUserRespondToRequest(request.status)) {
            "Esta solicitação não está aguardando informações adicionais."
        }
        val cleanResponse = responseText.trim().take(600)
        require(cleanResponse.length >= 5) {
            "Descreva as informações adicionais em pelo menos 5 caracteres."
        }
        val validatedLinks = VerificationValidation.parseAndValidateOfficialLinks(rawLinks).getOrThrow()
        if (evidence != null) {
            VerificationValidation.validateEvidenceMetadata(
                fileName = evidence.fileName,
                mimeType = evidence.mimeType,
                sizeBytes = evidence.sizeBytes
            ).getOrThrow()
            require(evidence.dataBase64.length in 1..VerificationCatalog.MAX_EVIDENCE_BASE64_LEN) {
                "Documento excede o limite seguro de envio (200 KB)."
            }
        }

        val reqRef = db.collection("verificationRequests").document(request.id)
        if (evidence != null) {
            val evRef = reqRef.collection("evidence").document("doc")
            // Evidence docs are immutable by rule, so delete previous copy before storing updated doc.
            runCatching { evRef.delete().await() }
            val expiryMillis = VerificationValidation.computeRetentionExpiryMillis(
                baseMillis = System.currentTimeMillis(),
                days = VerificationCatalog.DEFAULT_RETENTION_DAYS
            )
            evRef.set(
                mapOf(
                    "ownerUid" to uid,
                    "fileName" to evidence.fileName.trim().take(120),
                    "mimeType" to evidence.mimeType.trim().lowercase(Locale.ROOT),
                    "sizeBytes" to evidence.sizeBytes,
                    "dataBase64" to evidence.dataBase64,
                    "retentionDays" to VerificationCatalog.DEFAULT_RETENTION_DAYS,
                    "retentionExpiresAt" to Timestamp(Date(expiryMillis)),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        val hasEv = request.hasEvidence || evidence != null
        val evStatus = if (evidence != null) "ATTACHED" else request.evidenceStatus.ifBlank { "NONE" }

        reqRef.update(
            mapOf(
                "status" to "PENDING",
                "userResponse" to cleanResponse,
                "contactPhone" to contactPhone.trim().take(24),
                "officialLinks" to validatedLinks,
                "hasEvidence" to hasEv,
                "evidenceStatus" to evStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        reqRef.collection("history").document().set(
            mapOf(
                "requestOwnerUid" to uid,
                "actorUid" to uid,
                "actorName" to author.displayName.trim().take(80).ifBlank { "Usuário" },
                "actorRole" to "USER",
                "action" to "RESUBMITTED",
                "previousStatus" to request.status,
                "newStatus" to "PENDING",
                "badgeType" to request.badgeType,
                "note" to cleanResponse.take(500),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun getVerificationEvidence(
        request: VerificationRequest,
        isAdminAccess: Boolean
    ): Result<VerificationEvidence?> = try {
        requireUserId()
        val snap = db.collection("verificationRequests")
            .document(request.id)
            .collection("evidence")
            .document("doc")
            .get()
            .await()
        val evidence = if (snap.exists()) snap.toObject(VerificationEvidence::class.java, est) else null
        if (isAdminAccess && evidence != null) {
            logAdminAction(
                action = "VIEW_VERIFICATION_DOC",
                targetType = "VERIFICATION_DOC",
                targetId = request.id,
                details = "Acesso administrativo ao documento (${evidence.fileName}) de @${request.handle}".take(300)
            )
        }
        Result.success(evidence)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.GET, "verificationRequests/${request.id}/evidence/doc")
        Result.failure(e)
    }

    suspend fun deleteVerificationEvidence(
        request: VerificationRequest,
        actorProfile: UserProfile,
        actorRole: String,
        isAdminAction: Boolean
    ): Result<Unit> = runCatchingMutation(
        OperationType.DELETE,
        "verificationRequests/${request.id}/evidence/doc"
    ) {
        val uid = requireUserId()
        val reqRef = db.collection("verificationRequests").document(request.id)
        runCatching { reqRef.collection("evidence").document("doc").delete().await() }
        reqRef.update(
            mapOf(
                "hasEvidence" to false,
                "evidenceStatus" to "DELETED_LGPD",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        val safeActorRole = if (isAdminAction) {
            actorRole.takeIf { it in setOf("SUPER_ADMIN", "ADMIN", "MODERATOR") } ?: "ADMIN"
        } else {
            "USER"
        }
        reqRef.collection("history").document().set(
            mapOf(
                "requestOwnerUid" to request.userId,
                "actorUid" to uid,
                "actorName" to actorProfile.displayName.trim().take(80).ifBlank { "Usuário" },
                "actorRole" to safeActorRole,
                "action" to "DOC_DELETED",
                "previousStatus" to request.status,
                "newStatus" to request.status,
                "badgeType" to request.badgeType,
                "note" to if (isAdminAction) {
                    "Documento comprobatório excluído pela administração (LGPD)."
                } else {
                    "Documento comprobatório excluído a pedido do titular (LGPD)."
                },
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()

        if (isAdminAction) {
            logAdminAction(
                action = "DELETE_VERIFICATION_DOC",
                targetType = "VERIFICATION_DOC",
                targetId = request.id,
                details = "Documento comprobatório de @${request.handle} excluído (LGPD)"
            )
        }
    }

    suspend fun adminReviewVerificationRequest(
        request: VerificationRequest,
        reviewerProfile: UserProfile,
        reviewerRole: String,
        newStatus: String,
        grantedBadgeType: String,
        decisionReason: String,
        checklistKeys: List<String>,
        purgeEvidenceNow: Boolean
    ): Result<Unit> = runCatchingMutation(OperationType.UPDATE, "verificationRequests/${request.id}") {
        val adminUid = requireUserId()
        require(newStatus in setOf("APPROVED", "REJECTED", "NEEDS_INFO", "REVOKED")) {
            "Decisão administrativa inválida."
        }
        val cleanReason = VerificationValidation.validateDecision(newStatus, decisionReason).getOrThrow()
        val safeBadge = VerificationBadgeType.fromCode(grantedBadgeType).code
        val badgeTitle = VerificationBadgeType.fromCode(safeBadge).title
        val safeRole = reviewerRole.takeIf { it in setOf("SUPER_ADMIN", "ADMIN", "MODERATOR") } ?: "ADMIN"
        val reviewerDisplayName = reviewerProfile.displayName.trim().take(80).ifBlank { "Administrador Zuppy" }

        val reqRef = db.collection("verificationRequests").document(request.id)
        val shouldPurgeDoc = purgeEvidenceNow && request.hasEvidence && newStatus in setOf("APPROVED", "REJECTED", "REVOKED")
        if (shouldPurgeDoc) {
            runCatching { reqRef.collection("evidence").document("doc").delete().await() }
        }

        val updates = mutableMapOf<String, Any>(
            "status" to newStatus,
            "badgeType" to safeBadge,
            "reviewedBy" to adminUid,
            "reviewerName" to reviewerDisplayName,
            "reviewedAt" to FieldValue.serverTimestamp(),
            "decisionReason" to cleanReason,
            "reviewChecklist" to checklistKeys.distinct().take(15),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (newStatus == "NEEDS_INFO") {
            updates["additionalInfoRequested"] = cleanReason
        }
        if (shouldPurgeDoc) {
            updates["hasEvidence"] = false
            updates["evidenceStatus"] = "DELETED_LGPD"
        }
        reqRef.update(updates).await()

        when (newStatus) {
            "APPROVED" -> {
                db.collection("users").document(request.userId).update(
                    mapOf(
                        "verified" to true,
                        "badgeType" to safeBadge,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                sendNotification(
                    recipientId = request.userId,
                    actor = reviewerProfile,
                    type = "TAG",
                    message = "Parabéns! Seu $badgeTitle foi aprovado pela equipe do Zuppy.".take(200),
                    targetId = request.id
                )
            }
            "REVOKED" -> {
                db.collection("users").document(request.userId).update(
                    mapOf(
                        "verified" to false,
                        "badgeType" to "NONE",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                sendNotification(
                    recipientId = request.userId,
                    actor = reviewerProfile,
                    type = "REPLY",
                    message = "Seu selo de verificação foi revogado. Motivo: $cleanReason".take(200),
                    targetId = request.id
                )
            }
            "NEEDS_INFO" -> {
                sendNotification(
                    recipientId = request.userId,
                    actor = reviewerProfile,
                    type = "REPLY",
                    message = "Precisamos de informações adicionais para sua solicitação de selo: $cleanReason".take(200),
                    targetId = request.id
                )
            }
            else -> {
                sendNotification(
                    recipientId = request.userId,
                    actor = reviewerProfile,
                    type = "REPLY",
                    message = "Sua solicitação de selo não foi aprovada. Motivo: $cleanReason".take(200),
                    targetId = request.id
                )
            }
        }

        reqRef.collection("history").document().set(
            mapOf(
                "requestOwnerUid" to request.userId,
                "actorUid" to adminUid,
                "actorName" to reviewerDisplayName,
                "actorRole" to safeRole,
                "action" to newStatus,
                "previousStatus" to request.status,
                "newStatus" to newStatus,
                "badgeType" to safeBadge,
                "note" to cleanReason,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()

        val auditAction = when (newStatus) {
            "APPROVED" -> "APPROVE_VERIFICATION"
            "REJECTED" -> "REJECT_VERIFICATION"
            "NEEDS_INFO" -> "REQUEST_VERIFICATION_INFO"
            else -> "REVOKE_VERIFICATION"
        }
        val auditDetails = when (newStatus) {
            "APPROVED" -> "$badgeTitle aprovado para @${request.handle}: $cleanReason"
            "REJECTED" -> "Solicitação recusada para @${request.handle}: $cleanReason"
            "NEEDS_INFO" -> "Info adicional solicitada para @${request.handle}: $cleanReason"
            else -> "Selo revogado de @${request.handle}: $cleanReason"
        }
        logAdminAction(
            action = auditAction,
            targetType = "VERIFICATION",
            targetId = request.id,
            details = auditDetails.take(300)
        )
        if (shouldPurgeDoc) {
            logAdminAction(
                action = "DELETE_VERIFICATION_DOC",
                targetType = "VERIFICATION_DOC",
                targetId = request.id,
                details = "Documento de @${request.handle} excluído automaticamente após decisão (LGPD)"
            )
        }
    }

    // --- Full Menu Settings, Collections, Favorites, Archive & Activity ---

    fun observeUserSettings(uid: String): Flow<UserSettings> =
        db.collection("users").document(uid).collection("settings").document("preferences")
            .snapshots()
            .map { snap -> snap.toObject(UserSettings::class.java, est) ?: UserSettings() }
            .logFirestoreErrors(OperationType.GET, "users/$uid/settings/preferences", uid)

    suspend fun saveUserSettings(settings: UserSettings): Result<Unit> =
        runCatchingMutation(OperationType.WRITE, "users/settings/preferences") {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("settings").document("preferences")
                .set(settings.toFirestoreMap(FieldValue.serverTimestamp()))
                .await()
        }

    suspend fun setOnlineStatus(online: Boolean): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "users/online") {
            val uid = requireUserId()
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "online" to online,
                        "lastSeenAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
        }

    suspend fun setOnlineStatusSafe(online: Boolean, expectedUid: String) {
        if (expectedUid.isBlank() || auth.currentUser?.uid != expectedUid) return
        try {
            db.collection("users").document(expectedUid)
                .update(
                    mapOf(
                        "online" to online,
                        "lastSeenAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Presence pings are best-effort and must never disrupt navigation or sign-out.
        }
    }

    fun observeSavedCollections(uid: String): Flow<List<SavedCollection>> =
        db.collection("users").document(uid).collection("collections")
            .snapshots()
            .map { snap ->
                snap.toObjects(SavedCollection::class.java, est)
                    .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "users/$uid/collections", uid)

    suspend fun createSavedCollection(name: String): Result<Unit> =
        runCatchingMutation(OperationType.CREATE, "users/collections") {
            val uid = requireUserId()
            val cleanName = name.trim().take(40)
            require(cleanName.isNotEmpty()) { "Informe um nome para a coleção." }
            db.collection("users").document(uid).collection("collections").document().set(
                mapOf(
                    "name" to cleanName,
                    "postIds" to emptyList<String>(),
                    "reelIds" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun deleteSavedCollection(collectionId: String): Result<Unit> =
        runCatchingMutation(OperationType.DELETE, "users/collections/$collectionId") {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("collections").document(collectionId)
                .delete().await()
        }

    suspend fun toggleItemInCollection(
        collection: SavedCollection,
        postId: String? = null,
        reelId: String? = null
    ): Result<Unit> = runCatchingMutation(OperationType.UPDATE, "users/collections/${collection.id}") {
        val uid = requireUserId()
        val nextPosts = if (postId != null) {
            if (postId in collection.postIds) collection.postIds.filterNot { it == postId }
            else (collection.postIds + postId).distinct().take(100)
        } else collection.postIds
        val nextReels = if (reelId != null) {
            if (reelId in collection.reelIds) collection.reelIds.filterNot { it == reelId }
            else (collection.reelIds + reelId).distinct().take(100)
        } else collection.reelIds
        db.collection("users").document(uid).collection("collections").document(collection.id)
            .update(
                mapOf(
                    "postIds" to nextPosts,
                    "reelIds" to nextReels,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
    }

    // --- One-Tap Starter Community Pack (authored strictly under signed-in user UID) ---

    suspend fun publishStarterPack(author: UserProfile): Result<Unit> =
        runCatchingMutation(OperationType.WRITE, "starter_pack") {
            createPost(
                author = author,
                caption = "Final de tarde incrível no terraço! ✨ Qual o seu lugar favorito para assistir o pôr do sol? #zuppy #sunset #lifestyle",
                location = "Rio de Janeiro, Brasil",
                mediaKeys = listOf("rooftop", "cover"),
                mediaType = "CAROUSEL"
            )
            createPost(
                author = author,
                caption = "Bastidores criativos no estúdio com luz neon e música boa. #criadores #zuppy #estudio",
                location = "São Paulo, Brasil",
                mediaKeys = listOf("studio"),
                mediaType = "PHOTO"
            )
            createStory(
                author = author,
                mediaKey = "mascot",
                caption = "Bem-vindo ao Zuppy! 🦊✨",
                highlightTitle = "Início",
                permanentHighlight = true
            )
            createReel(
                author = author,
                mediaKey = "studio",
                caption = "Energia do estúdio para começar a semana! #zuppyvideos #criatividade",
                musicTitle = "Aurora Neon",
                musicArtist = "Zuppy Beats"
            )
            createReel(
                author = author,
                mediaKey = "rooftop",
                caption = "Golden hour direto do rooftop 🌅 #viagem #sunset",
                musicTitle = "Brisa Dourada",
                musicArtist = "Zuppy Sound"
            )
        }

    // --- Help Center Support Tickets & Live Chat ---

    fun observeUserSupportTickets(uid: String): Flow<List<SupportTicket>> =
        db.collection("supportTickets")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(SupportTicket::class.java, est)
                    .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "supportTickets", uid)

    fun observeAllSupportTicketsForAdmin(uid: String): Flow<List<SupportTicket>> =
        db.collection("supportTickets")
            .snapshots()
            .map { snap ->
                snap.toObjects(SupportTicket::class.java, est)
                    .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "supportTickets", uid)

    fun observeSupportMessages(
        ticketId: String,
        ticketOwnerUid: String,
        viewerUid: String,
        isAdmin: Boolean
    ): Flow<List<SupportMessage>> {
        val base = db.collection("supportTickets").document(ticketId).collection("messages")
        val query = if (isAdmin) base else base.whereEqualTo("ticketOwnerUid", ticketOwnerUid)
        return query
            .snapshots()
            .map { snap ->
                snap.toObjects(SupportMessage::class.java, est)
                    .sortedBy { it.createdAt ?: Timestamp(Long.MAX_VALUE / 2, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "supportTickets/$ticketId/messages", viewerUid)
    }

    suspend fun createSupportTicket(
        user: UserProfile,
        subject: String,
        category: String,
        firstMessage: String,
        attachmentDataUrl: String = ""
    ): Result<SupportTicket> = try {
        val uid = requireUserId()
        val cleanSubject = subject.trim().take(100)
        val cleanMessage = firstMessage.trim().take(1000)
        val allowedCategories = setOf(
            "PROBLEMA", "CONTA", "ERRO", "SEGURANCA",
            "DENUNCIA", "PAGAMENTOS", "SUGESTAO", "OUTRO"
        )
        val validCategory = if (category in allowedCategories) category else "PROBLEMA"
        val cleanName = user.displayName.trim().take(60).ifBlank { "Usuário Zuppy" }
        val cleanHandle = user.handle.trim().take(30).ifBlank { "usuario" }
        val preview = cleanMessage.take(500)
        val safeAttachment = attachmentDataUrl.takeIf {
            it.isNotBlank() && it.length <= 220_000 && it.startsWith("data:image/")
        }.orEmpty()

        val ticketRef = db.collection("supportTickets").document()
        val ticketPayload = mutableMapOf<String, Any>(
            "userId" to uid,
            "userName" to cleanName,
            "userHandle" to cleanHandle,
            "subject" to cleanSubject,
            "category" to validCategory,
            "status" to "OPEN",
            "lastMessageText" to preview,
            "lastSenderRole" to "USER",
            "unreadByAdmin" to true,
            "unreadByUser" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (user.avatarKey.isNotBlank()) {
            ticketPayload["userAvatarKey"] = user.avatarKey.trim().take(500)
        }
        // Write ticket first so rules get() on the message subcollection sees the created ticket doc.
        ticketRef.set(ticketPayload).await()

        val msgPayload = mutableMapOf<String, Any>(
            "ticketOwnerUid" to uid,
            "senderId" to uid,
            "senderName" to cleanName,
            "senderRole" to "USER",
            "text" to cleanMessage,
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (safeAttachment.isNotBlank()) {
            msgPayload["attachmentDataUrl"] = safeAttachment
        }
        ticketRef.collection("messages").document().set(msgPayload).await()

        Result.success(
            SupportTicket(
                id = ticketRef.id,
                userId = uid,
                userName = cleanName,
                userHandle = cleanHandle,
                userAvatarKey = user.avatarKey.trim().take(500),
                subject = cleanSubject,
                category = validCategory,
                status = "OPEN",
                lastMessageText = preview,
                lastSenderRole = "USER",
                unreadByAdmin = true,
                unreadByUser = false,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "supportTickets")
        Result.failure(e)
    }

    suspend fun sendSupportMessage(
        ticket: SupportTicket,
        sender: UserProfile,
        text: String,
        asAdmin: Boolean,
        attachmentDataUrl: String = ""
    ): Result<Unit> = runCatchingMutation(OperationType.CREATE, "supportTickets/${ticket.id}/messages") {
        val uid = requireUserId()
        val safeAttachment = attachmentDataUrl.takeIf {
            it.isNotBlank() && it.length <= 220_000 && it.startsWith("data:image/")
        }.orEmpty()
        val cleanText = text.trim().take(1000).ifBlank {
            if (safeAttachment.isNotBlank()) "Captura de tela anexada" else ""
        }
        if (cleanText.isBlank()) return@runCatchingMutation
        val senderName = if (asAdmin) {
            (auth.currentUser?.displayName ?: sender.displayName).trim().take(60).ifBlank { "Suporte Zuppy" }
        } else {
            sender.displayName.trim().take(60).ifBlank { "Usuário Zuppy" }
        }
        val senderRole = if (asAdmin) "ADMIN" else "USER"
        val ownerUid = ticket.userId.ifBlank { uid }

        val msgPayload = mutableMapOf<String, Any>(
            "ticketOwnerUid" to ownerUid,
            "senderId" to uid,
            "senderName" to senderName,
            "senderRole" to senderRole,
            "text" to cleanText,
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (safeAttachment.isNotBlank()) {
            msgPayload["attachmentDataUrl"] = safeAttachment
        }
        db.collection("supportTickets").document(ticket.id)
            .collection("messages").document()
            .set(msgPayload).await()

        val preview = cleanText.take(500)
        if (asAdmin) {
            val nextStatus = if (ticket.status == "OPEN") "IN_PROGRESS" else ticket.status
            db.collection("supportTickets").document(ticket.id).update(
                mapOf(
                    "status" to nextStatus,
                    "lastMessageText" to preview,
                    "lastSenderRole" to "ADMIN",
                    "unreadByAdmin" to false,
                    "unreadByUser" to true,
                    "assignedAdminUid" to uid.take(128),
                    "assignedAdminName" to senderName.take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (ownerUid != uid) {
                sendNotification(
                    recipientId = ownerUid,
                    actor = sender.copy(
                        displayName = "Suporte Zuppy",
                        handle = "suportezuppy"
                    ),
                    type = "MESSAGE",
                    message = "Suporte Zuppy: ${cleanText.take(140)}",
                    targetId = ticket.id
                )
            }
        } else {
            val nextStatus = if (ticket.status == "RESOLVED") "OPEN" else ticket.status
            db.collection("supportTickets").document(ticket.id).update(
                mapOf(
                    "status" to nextStatus,
                    "lastMessageText" to preview,
                    "lastSenderRole" to "USER",
                    "unreadByAdmin" to true,
                    "unreadByUser" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun markSupportTicketRead(ticket: SupportTicket, asAdmin: Boolean): Result<Unit> =
        runCatchingMutation(OperationType.UPDATE, "supportTickets/${ticket.id}") {
            if (asAdmin && ticket.unreadByAdmin) {
                db.collection("supportTickets").document(ticket.id).update(
                    mapOf(
                        "unreadByAdmin" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else if (!asAdmin && ticket.unreadByUser) {
                db.collection("supportTickets").document(ticket.id).update(
                    mapOf(
                        "unreadByUser" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

    suspend fun updateSupportTicketStatus(
        ticket: SupportTicket,
        newStatus: String,
        asAdmin: Boolean,
        adminName: String = ""
    ): Result<Unit> = runCatchingMutation(OperationType.UPDATE, "supportTickets/${ticket.id}") {
        val uid = requireUserId()
        if (asAdmin) {
            val safeStatus = if (newStatus in setOf("OPEN", "IN_PROGRESS", "WAITING_USER", "RESOLVED")) newStatus else "OPEN"
            db.collection("supportTickets").document(ticket.id).update(
                mapOf(
                    "status" to safeStatus,
                    "unreadByAdmin" to false,
                    "assignedAdminUid" to uid.take(128),
                    "assignedAdminName" to adminName.trim().take(80).ifBlank { "Suporte Zuppy" },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction(
                action = "SUPPORT_STATUS_UPDATE",
                targetType = "SUPPORT_TICKET",
                targetId = ticket.id,
                details = "Chamado \"${ticket.subject.take(60)}\" de @${ticket.userHandle} alterado para ${supportStatusLabel(safeStatus)}."
            )
        } else if (newStatus in setOf("OPEN", "RESOLVED")) {
            db.collection("supportTickets").document(ticket.id).update(
                mapOf(
                    "status" to newStatus,
                    "lastSenderRole" to "USER",
                    "unreadByAdmin" to true,
                    "unreadByUser" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun rateSupportTicket(
        ticket: SupportTicket,
        rating: Int,
        feedback: String
    ): Result<Unit> = runCatchingMutation(OperationType.UPDATE, "supportTickets/${ticket.id}") {
        requireUserId()
        val safeRating = rating.coerceIn(0, 5)
        val safeFeedback = if (feedback in setOf("HELPFUL", "NEEDS_HELP")) feedback else "HELPFUL"
        db.collection("supportTickets").document(ticket.id).update(
            mapOf(
                "userRating" to safeRating,
                "resolutionFeedback" to safeFeedback,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    private suspend fun runCatchingMutation(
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

    companion object {
        const val ADMIN_EMAIL = "weslleyizidro0@gmail.com"
        val PRINCIPAL_ADMIN_EMAILS: Set<String> = setOf(
            "weslleyizidro0@gmail.com"
        )

        fun normalizeEmail(email: String?): String =
            email?.trim()?.lowercase(Locale.ROOT).orEmpty()

        fun inviteDocIdForEmail(email: String): String =
            "inv_" + normalizeEmail(email).replace(Regex("[^a-z0-9]"), "_").take(110)
    }
}
