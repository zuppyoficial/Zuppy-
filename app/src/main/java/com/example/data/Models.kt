package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.example.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val handle: String = "",
    val bio: String = "",
    val bioLink: String = "",
    val avatarKey: String = "mascot",
    val coverKey: String = "cover",
    val privateAccount: Boolean = false,
    val verified: Boolean = false,
    val badgeType: String = "NONE",
    val online: Boolean = false,
    val lastSeenAt: Timestamp? = null,
    val suspended: Boolean = false,
    val suspendedUntil: Timestamp? = null,
    val banned: Boolean = false,
    val banReason: String = "",
    val suspendReason: String = "",
    val bannedAt: Timestamp? = null,
    val warningsCount: Long = 0L,
    val lastWarningReason: String = "",
    val lastWarningAt: Timestamp? = null,
    val profileCompleted: Boolean = true,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val postsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun activeBadgeType(): VerificationBadgeType? = resolveUserBadgeType(verified, badgeType)
    fun canPromotePosts(): Boolean = activeBadgeType() != null
}

private val RESERVED_USER_HANDLES = setOf(
    "admin", "administrador", "zuppy", "suporte", "support", "oficial", "official",
    "equipe", "moderacao", "sistema", "system", "help", "ajuda", "root"
)

fun normalizeUsernameHandle(raw: String): String =
    raw.trim()
        .removePrefix("@")
        .lowercase(Locale.ROOT)
        .replace(Regex("[^a-z0-9._]"), "")
        .take(24)

fun validateUsernameHandle(raw: String): String? {
    val clean = raw.trim().removePrefix("@").lowercase(Locale.ROOT)
    return when {
        clean.isEmpty() -> "Escolha um nome de usuário."
        clean.length < 3 -> "Use pelo menos 3 caracteres."
        clean.length > 24 -> "Use no máximo 24 caracteres."
        !Regex("^[a-z0-9._]+$").matches(clean) -> "Use apenas letras minúsculas, números, ponto (.) ou underline (_)."
        clean.startsWith(".") || clean.endsWith(".") -> "O nome de usuário não pode começar nem terminar com ponto."
        clean.contains("..") -> "Evite dois pontos seguidos (..)."
        clean in RESERVED_USER_HANDLES -> "Este nome de usuário é reservado. Escolha outro."
        else -> null
    }
}

fun validateDisplayName(raw: String): String? {
    val clean = raw.trim()
    return when {
        clean.isEmpty() -> "Digite seu nome."
        clean.length < 2 -> "Use pelo menos 2 caracteres no nome."
        clean.length > 60 -> "Use no máximo 60 caracteres no nome."
        else -> null
    }
}

const val ONLINE_STALE_MS: Long = 3L * 60L * 1000L

/**
 * Returns true only when the user explicitly has online=true, is not banned/suspended,
 * AND sent a presence heartbeat within the last 3 minutes via lastSeenAt.
 * Accounts missing lastSeenAt (e.g. stale legacy sessions) always evaluate as offline.
 */
fun UserProfile.isCurrentlyOnline(nowMs: Long = System.currentTimeMillis()): Boolean {
    if (!online || banned || suspended) return false
    val seenMs = lastSeenAt?.toDate()?.time ?: return false
    return (nowMs - seenMs) <= ONLINE_STALE_MS
}

@Keep
@IgnoreExtraProperties
data class UserPrivateInfo(
    @DocumentId val id: String = "",
    val email: String = "",
    val blockedUserIds: List<String> = emptyList(),
    val restrictedUserIds: List<String> = emptyList(),
    val savedPostIds: List<String> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FollowEdge(
    @DocumentId val id: String = "",
    val followerId: String = "",
    val targetId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Post(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorAvatarKey: String = "mascot",
    val caption: String = "",
    val hashtags: List<String> = emptyList(),
    val taggedUsers: List<String> = emptyList(),
    val location: String = "",
    val mediaKeys: List<String> = emptyList(),
    val mediaType: String = "PHOTO",
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val sharesCount: Long = 0L,
    val promoViewsCount: Long = 0L,
    val promoClicksCount: Long = 0L,
    val hidden: Boolean = false,
    val pinned: Boolean = false,
    val promoted: Boolean = false,
    val promotedLabel: String = "",
    val promotedUntil: Timestamp? = null,
    val pollQuestion: String = "",
    val pollOptions: List<String> = emptyList(),
    val moderationReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun hasPoll(): Boolean = pollQuestion.isNotBlank() && pollOptions.size >= 2
    fun isActivelyPromoted(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!promoted) return false
        val untilMs = promotedUntil?.toDate()?.time ?: return true
        return untilMs > nowMs
    }
    fun totalEngagements(): Long = (likesCount + commentsCount + sharesCount + promoClicksCount).coerceAtLeast(0L)
    fun engagementRatePercent(): Double {
        if (promoViewsCount <= 0L) return 0.0
        return (totalEngagements().toDouble() / promoViewsCount.toDouble()) * 100.0
    }
}

@Keep
@IgnoreExtraProperties
data class PollVote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val optionIndex: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OfficialAnnouncement(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val severity: String = "INFO", // INFO, UPDATE, ALERT
    val active: Boolean = true,
    val authorUid: String = "",
    val authorName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Comment(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorAvatarKey: String = "mascot",
    val text: String = "",
    val likeUsers: Map<String, Boolean> = emptyMap(),
    val reactionUsers: Map<String, String> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val likesCount: Int get() = likeUsers.count { it.value }
    fun isLikedBy(uid: String): Boolean = uid.isNotBlank() && likeUsers[uid] == true
    fun reactionBy(uid: String): String = if (uid.isBlank()) "" else reactionUsers[uid].orEmpty()
    fun reactionCounts(): List<Pair<String, Int>> =
        reactionUsers.values
            .filter { it in COMMENT_REACTION_EMOJIS }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }
}

val COMMENT_REACTION_EMOJIS: List<String> = listOf("❤️", "😂", "👏", "🔥", "😮", "😢")

@Keep
@IgnoreExtraProperties
data class Story(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorAvatarKey: String = "mascot",
    val mediaKey: String = "rooftop",
    val caption: String = "",
    val highlightTitle: String = "",
    val permanentHighlight: Boolean = false,
    val viewsCount: Long = 0L,
    val expiresAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoryView(
    @DocumentId val id: String = "",
    val userId: String = "",
    val viewerName: String = "",
    val viewerHandle: String = "",
    val reactionEmoji: String = "",
    @ServerTimestamp val viewedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Reel(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorAvatarKey: String = "mascot",
    val mediaKey: String = "studio",
    val caption: String = "",
    val musicTitle: String = "Neon Pulse",
    val musicArtist: String = "Zuppy Sound",
    val viewsCount: Long = 0L,
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val sharesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatThread(
    @DocumentId val id: String = "",
    val participantIds: List<String> = emptyList(),
    val userAId: String = "",
    val userAName: String = "",
    val userAHandle: String = "",
    val userAAvatarKey: String = "mascot",
    val userBId: String = "",
    val userBName: String = "",
    val userBHandle: String = "",
    val userBAvatarKey: String = "icon",
    val lastMessageText: String = "",
    val lastMessageType: String = "TEXT",
    val lastSenderId: String = "",
    val unreadBy: List<String> = emptyList(),
    val pinnedBy: List<String> = emptyList(),
    val mutedBy: List<String> = emptyList(),
    val typingBy: Map<String, Long> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun otherUserId(myUid: String): String = if (userAId == myUid) userBId else userAId
    fun otherName(myUid: String): String = if (userAId == myUid) userBName else userAName
    fun otherHandle(myUid: String): String = if (userAId == myUid) userBHandle else userAHandle
    fun otherAvatarKey(myUid: String): String = if (userAId == myUid) userBAvatarKey else userAAvatarKey
    fun isPinnedBy(myUid: String): Boolean = myUid.isNotBlank() && myUid in pinnedBy
    fun isMutedBy(myUid: String): Boolean = myUid.isNotBlank() && myUid in mutedBy
    fun isOtherTyping(myUid: String, nowMs: Long): Boolean {
        val otherId = otherUserId(myUid)
        if (otherId.isBlank()) return false
        val typedAt = typingBy[otherId] ?: return false
        return typedAt > 0L && (nowMs - typedAt) in -5_000L..6_500L
    }
}

val CHAT_REACTION_EMOJIS: List<String> = listOf("❤️", "😂", "👍", "🔥", "😮", "😢")
const val CHAT_EDIT_WINDOW_MS: Long = 15 * 60_000L

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val participantIds: List<String> = emptyList(),
    val senderId: String = "",
    val text: String = "",
    val mediaKey: String = "",
    val audioDataUrl: String = "",
    val replyToMessageId: String = "",
    val replyToText: String = "",
    val replyToSenderId: String = "",
    val sharedPostId: String = "",
    val sharedPostAuthor: String = "",
    val sharedPostCaption: String = "",
    val deleted: Boolean = false,
    val hiddenByAdmin: Boolean = false,
    val moderationReason: String = "",
    val reactions: Map<String, String> = emptyMap(),
    val forwarded: Boolean = false,
    val editedAt: Timestamp? = null,
    val messageType: String = "TEXT",
    val seen: Boolean = false,
    val audioDurationSec: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun reactionBy(uid: String): String = if (uid.isBlank()) "" else reactions[uid].orEmpty()
    fun reactionCounts(): List<Pair<String, Int>> =
        reactions.values
            .filter { it in CHAT_REACTION_EMOJIS }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }

    fun canEditBy(uid: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (uid.isBlank() || senderId != uid || deleted || hiddenByAdmin || messageType != "TEXT") return false
        val createdMs = createdAt?.toDate()?.time ?: return false
        return (nowMs - createdMs) in -60_000L..CHAT_EDIT_WINDOW_MS
    }

    fun editRemainingMinutes(nowMs: Long = System.currentTimeMillis()): Int {
        val createdMs = createdAt?.toDate()?.time ?: return 0
        val remainingMs = CHAT_EDIT_WINDOW_MS - (nowMs - createdMs)
        return ((remainingMs + 59_999L) / 60_000L).toInt().coerceIn(1, 15)
    }
}

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val actorId: String = "",
    val actorName: String = "",
    val actorHandle: String = "",
    val actorAvatarKey: String = "mascot",
    val type: String = "LIKE",
    val message: String = "",
    val targetId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SafetyReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "POST",
    val targetId: String = "",
    val reason: String = "",
    val status: String = "OPEN",
    val priority: String = "MEDIUM",
    val resolutionNote: String = "",
    val resolvedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformSettings(
    @DocumentId val id: String = "global",
    val appName: String = "Zuppy",
    val tagline: String = "Conecte-se, compartilhe momentos e descubra novos conteúdos.",
    val logoKey: String = "mascot",
    val primaryColorHex: String = "#1D9BF0",
    val accentColorHex: String = "#2563EB",
    val registrationsEnabled: Boolean = true,
    val maintenanceMode: Boolean = false,
    val requireLegalAcceptance: Boolean = true,
    val updatedByUid: String = "",
    val updatedByName: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class AdminPermission(val key: String, val label: String) {
    MANAGE_USERS("MANAGE_USERS", "Gerenciar usuários"),
    MANAGE_REPORTS("MANAGE_REPORTS", "Analisar denúncias"),
    MANAGE_POSTS("MANAGE_POSTS", "Remover publicações"),
    HIDE_CONTENT("HIDE_CONTENT", "Ocultar conteúdos"),
    MANAGE_COMMENTS("MANAGE_COMMENTS", "Moderar comentários"),
    MANAGE_STORIES_REELS("MANAGE_STORIES_REELS", "Stories e Reels"),
    MANAGE_VERIFICATIONS("MANAGE_VERIFICATIONS", "Verificações"),
    VIEW_STATS("VIEW_STATS", "Ver estatísticas"),
    MANAGE_TEAM("MANAGE_TEAM", "Gerenciar equipe"),
    VIEW_AUDIT_LOGS("VIEW_AUDIT_LOGS", "Ver auditoria");

    companion object {
        val allKeys: List<String> = entries.map { it.key }
        val defaultAdminKeys: List<String> = listOf(
            MANAGE_USERS.key,
            MANAGE_REPORTS.key,
            MANAGE_POSTS.key,
            HIDE_CONTENT.key,
            MANAGE_COMMENTS.key,
            MANAGE_STORIES_REELS.key,
            MANAGE_VERIFICATIONS.key,
            VIEW_STATS.key
        )
        val defaultModeratorKeys: List<String> = listOf(
            MANAGE_REPORTS.key,
            HIDE_CONTENT.key,
            MANAGE_COMMENTS.key
        )
        fun defaultsForRole(role: String): List<String> = when (role) {
            "SUPER_ADMIN" -> allKeys
            "ADMIN" -> defaultAdminKeys
            else -> defaultModeratorKeys
        }
        fun labelForKey(key: String): String =
            entries.firstOrNull { it.key == key }?.label ?: key
    }
}

fun roleDisplayName(role: String): String = when (role) {
    "SUPER_ADMIN" -> "Administrador Principal"
    "ADMIN" -> "Administrador Secundário"
    else -> "Moderador"
}

@Keep
@IgnoreExtraProperties
data class AdminRole(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val avatarKey: String = "mascot",
    val role: String = "MODERATOR",
    val status: String = "ACTIVE",
    val permissions: List<String> = emptyList(),
    val addedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val lastAccessAt: Timestamp? = null
) {
    val isPrincipal: Boolean
        get() = role == "SUPER_ADMIN" ||
            email.trim().lowercase(Locale.ROOT) in ZuppyRepository.PRINCIPAL_ADMIN_EMAILS

    val isActive: Boolean
        get() = status.isBlank() || status == "ACTIVE"

    fun hasPermission(perm: AdminPermission): Boolean {
        if (!isActive) return false
        if (isPrincipal) return true
        return perm.key in permissions
    }

    fun effectivePermissions(): List<String> =
        if (isPrincipal) AdminPermission.allKeys else permissions
}

@Keep
@IgnoreExtraProperties
data class AdminInvite(
    @DocumentId val id: String = "",
    val email: String = "",
    val inviteeName: String = "",
    val role: String = "MODERATOR",
    val permissions: List<String> = emptyList(),
    val status: String = "PENDING",
    val invitedBy: String = "",
    val invitedByName: String = "",
    val acceptedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VerificationRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val avatarKey: String = "mascot",
    val fullName: String = "",
    val badgeType: String = "VERIFIED",
    val category: String = "CRIADOR",
    val justification: String = "",
    val contactEmail: String = "",
    val emailVerified: Boolean = false,
    val contactPhone: String = "",
    val officialLinks: List<String> = emptyList(),
    val hasEvidence: Boolean = false,
    val evidenceStatus: String = "NONE",
    val evidenceRetentionDays: Int = VerificationCatalog.DEFAULT_RETENTION_DAYS,
    val status: String = "PENDING",
    val reviewedBy: String = "",
    val reviewerName: String = "",
    val reviewedAt: Timestamp? = null,
    val decisionReason: String = "",
    val additionalInfoRequested: String = "",
    val userResponse: String = "",
    val reviewChecklist: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserSettings(
    @DocumentId val id: String = "",
    val commentsControl: String = "TODOS",
    val tagsControl: String = "TODOS",
    val messagesControl: String = "TODOS",
    val followerApprovalRequired: Boolean = false,
    val showOnlineStatus: Boolean = true,
    val viewOthersOnlineStatus: Boolean = true,
    val hideStoryFromUserIds: List<String> = emptyList(),
    val notificationsEnabled: Boolean = true,
    val notifyLikes: Boolean = true,
    val notifyComments: Boolean = true,
    val notifyFollows: Boolean = true,
    val notifyMessages: Boolean = true,
    val dailyTimeLimitMinutes: Int = 0,
    val contentPreferences: List<String> = listOf("Arte", "Música", "Estilo de vida"),
    val language: String = "pt-BR",
    val themeMode: String = "DARK",
    val twoFactorEnabled: Boolean = false,
    val securityAlertsEnabled: Boolean = true,
    val favoriteUserIds: List<String> = emptyList(),
    val savedReelIds: List<String> = emptyList(),
    val archivedPostIds: List<String> = emptyList(),
    val archivedStoryIds: List<String> = emptyList(),
    val likedPostIds: List<String> = emptyList(),
    val commentedHistory: List<String> = emptyList(),
    val searchHistory: List<String> = emptyList(),
    val visitedLinks: List<String> = emptyList(),
    val loginHistory: List<String> = emptyList(),
    val deactivated: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toFirestoreMap(updatedAtValue: Any): Map<String, Any> = mapOf(
        "commentsControl" to commentsControl.takeIf { it in setOf("TODOS", "SEGUIDORES", "NINGUEM") }.orEmpty().ifBlank { "TODOS" },
        "tagsControl" to tagsControl.takeIf { it in setOf("TODOS", "SEGUIDORES", "NINGUEM") }.orEmpty().ifBlank { "TODOS" },
        "messagesControl" to messagesControl.takeIf { it in setOf("TODOS", "SEGUIDORES", "SOLICITACOES") }.orEmpty().ifBlank { "TODOS" },
        "followerApprovalRequired" to followerApprovalRequired,
        "showOnlineStatus" to showOnlineStatus,
        "viewOthersOnlineStatus" to viewOthersOnlineStatus,
        "hideStoryFromUserIds" to hideStoryFromUserIds.distinct().take(50),
        "notificationsEnabled" to notificationsEnabled,
        "notifyLikes" to notifyLikes,
        "notifyComments" to notifyComments,
        "notifyFollows" to notifyFollows,
        "notifyMessages" to notifyMessages,
        "dailyTimeLimitMinutes" to dailyTimeLimitMinutes.coerceIn(0, 600),
        "contentPreferences" to contentPreferences.distinct().take(30),
        "language" to language.takeIf { it in setOf("pt-BR", "en", "es") }.orEmpty().ifBlank { "pt-BR" },
        "themeMode" to themeMode.takeIf { it in setOf("DARK", "LIGHT") }.orEmpty().ifBlank { "DARK" },
        "twoFactorEnabled" to twoFactorEnabled,
        "securityAlertsEnabled" to securityAlertsEnabled,
        "favoriteUserIds" to favoriteUserIds.distinct().take(100),
        "savedReelIds" to savedReelIds.distinct().take(200),
        "archivedPostIds" to archivedPostIds.distinct().take(200),
        "archivedStoryIds" to archivedStoryIds.distinct().take(200),
        "likedPostIds" to likedPostIds.distinct().take(200),
        "commentedHistory" to commentedHistory.take(100),
        "searchHistory" to searchHistory.distinct().take(50),
        "visitedLinks" to visitedLinks.distinct().take(50),
        "loginHistory" to loginHistory.take(30),
        "deactivated" to deactivated,
        "updatedAt" to updatedAtValue
    )
}

@Keep
@IgnoreExtraProperties
data class SavedCollection(
    @DocumentId val id: String = "",
    val name: String = "",
    val postIds: List<String> = emptyList(),
    val reelIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminAuditLog(
    @DocumentId val id: String = "",
    val adminUid: String = "",
    val adminName: String = "",
    val adminEmail: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class AdminCommentItem(
    val id: String,
    val parentType: String, // "POST" or "REEL"
    val parentId: String,
    val parentLabel: String,
    val authorId: String,
    val authorName: String,
    val authorHandle: String,
    val text: String,
    val createdAt: Timestamp?
)

enum class AdminCheckState {
    CHECKING,
    AUTHORIZED,
    INVITE_PENDING,
    SUSPENDED,
    DENIED
}



object ZuppyMediaCatalog {
    val presetChoices = listOf(
        "rooftop" to "Pôr do Sol",
        "studio" to "Estúdio Neon",
        "cover" to "Aurora Zuppy",
        "mascot" to "Mascote Zuppy",
        "icon" to "Emblema Zuppy"
    )

    fun drawableForKey(key: String): Int? = when (key) {
        "rooftop" -> R.drawable.img_feed_rooftop_1797739266386
        "studio" -> R.drawable.img_feed_studio_1797739278486
        "cover" -> R.drawable.img_cover_banner_1797739278034
        "mascot" -> R.drawable.img_zuppy_mascot_1797739265829
        "icon" -> R.drawable.zuppy_app_icon_1797739265111
        else -> null
    }
}

fun formatRelativeTime(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return "agora"
    val diffSec = ((System.currentTimeMillis() - date.time) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "agora"
        diffSec < 3600L -> "${diffSec / 60L} min"
        diffSec < 86400L -> "${diffSec / 3600L} h"
        diffSec < 604800L -> "${diffSec / 86400L} d"
        else -> SimpleDateFormat("dd MMM", Locale("pt", "BR")).format(Date(date.time))
    }
}

fun formatShortDate(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return "—"
    return SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")).format(Date(date.time))
}

fun formatFullDateTime(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return "—"
    return SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR")).format(Date(date.time))
}

fun extractHashtags(text: String): List<String> =
    Regex("#([A-Za-z0-9_À-ÿ]+)")
        .findAll(text)
        .map { it.groupValues[1].lowercase(Locale.ROOT) }
        .distinct()
        .take(15)
        .toList()

fun extractMentions(text: String): List<String> =
    Regex("@([A-Za-z0-9_\\.]+)")
        .findAll(text)
        .map { it.groupValues[1].lowercase(Locale.ROOT) }
        .distinct()
        .take(15)
        .toList()

// --- Help Center Support Tickets & Live Chat ---

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userHandle: String = "",
    val userAvatarKey: String = "",
    val subject: String = "",
    val category: String = "PROBLEMA",
    val status: String = "OPEN",
    val lastMessageText: String = "",
    val lastSenderRole: String = "USER",
    val unreadByAdmin: Boolean = true,
    val unreadByUser: Boolean = false,
    val assignedAdminUid: String = "",
    val assignedAdminName: String = "",
    val userRating: Long = 0L,
    val resolutionFeedback: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportMessage(
    @DocumentId val id: String = "",
    val ticketOwnerUid: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderRole: String = "USER",
    val text: String = "",
    val attachmentDataUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

fun supportProtocolCode(ticketId: String): String {
    val clean = ticketId.filter { it.isLetterOrDigit() }.uppercase(Locale.ROOT)
    return if (clean.isBlank()) "#ZUP-000000" else "#ZUP-${clean.takeLast(6).padStart(6, '0')}"
}

fun sanitizeSupportMessageForUser(text: String): String {
    val lines = text.lines()
        .mapNotNull { raw ->
            val trimmed = raw.trim()
            when {
                trimmed.startsWith("ID da conversa:", ignoreCase = true) -> null
                trimmed.startsWith("ID do chamado:", ignoreCase = true) -> null
                trimmed.startsWith("ID do usuário:", ignoreCase = true) -> null
                trimmed.startsWith("UID:", ignoreCase = true) -> null
                else -> raw.replace(Regex("\\s*·\\s*ID:\\s*[^\\]]+"), "")
                    .replace(Regex("\\[Referente à conversa com (@[^\\s\\]]+)[^\\]]*\\]"), "Conversa relacionada: $1")
            }
        }
    return lines.joinToString("\n").trim()
}

fun supportCategoryLabel(category: String): String = when (category) {
    "PROBLEMA" -> "Problema"
    "CONTA" -> "Conta e acesso"
    "ERRO" -> "Erro no aplicativo"
    "SEGURANCA" -> "Segurança"
    "DENUNCIA" -> "Denúncia"
    "PAGAMENTOS" -> "Pagamentos"
    "SUGESTAO" -> "Sugestão"
    "OUTRO" -> "Outro"
    else -> category
}

fun supportStatusLabel(status: String): String = when (status) {
    "OPEN" -> "Aberto"
    "IN_PROGRESS" -> "Em análise"
    "WAITING_USER" -> "Aguardando resposta"
    "RESOLVED" -> "Resolvido"
    "CLOSED" -> "Encerrado"
    else -> status
}

fun formatMessageClockTime(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return "--:--"
    return SimpleDateFormat("HH:mm", Locale.forLanguageTag("pt-BR")).format(date)
}

fun formatChatDateSeparator(timestamp: Timestamp?, nowMs: Long = System.currentTimeMillis()): String {
    val date = timestamp?.toDate() ?: return "Hoje"
    val locale = Locale.forLanguageTag("pt-BR")
    val dayFmt = SimpleDateFormat("yyyyMMdd", locale)
    val msgDay = dayFmt.format(date)
    val today = dayFmt.format(Date(nowMs))
    val yesterday = dayFmt.format(Date(nowMs - 86_400_000L))
    return when (msgDay) {
        today -> "Hoje"
        yesterday -> "Ontem"
        else -> SimpleDateFormat("dd/MM/yyyy", locale).format(date)
    }
}

fun formatLastSeenLabel(lastSeenAt: Timestamp?, nowMs: Long = System.currentTimeMillis()): String {
    val seenDate = lastSeenAt?.toDate() ?: return ""
    val diffMs = (nowMs - seenDate.time).coerceAtLeast(0L)
    val locale = Locale.forLanguageTag("pt-BR")
    return when {
        diffMs < 60_000L -> "Visto por último agora"
        diffMs < 3_600_000L -> "Visto por último há ${(diffMs / 60_000L).coerceAtLeast(1)} min"
        else -> {
            val dayFmt = SimpleDateFormat("yyyyMMdd", locale)
            val hm = SimpleDateFormat("HH:mm", locale).format(seenDate)
            when (dayFmt.format(seenDate)) {
                dayFmt.format(Date(nowMs)) -> "Visto por último hoje às $hm"
                dayFmt.format(Date(nowMs - 86_400_000L)) -> "Visto por último ontem às $hm"
                else -> "Visto em ${SimpleDateFormat("dd/MM", locale).format(seenDate)} às $hm"
            }
        }
    }
}

// --- Moderation Appeals (Suspension / Ban Contestation) ---

@Keep
@IgnoreExtraProperties
data class ModerationAppeal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userHandle: String = "",
    val userAvatarKey: String = "",
    val actionType: String = "SUSPENSION", // SUSPENSION | BAN
    val originalReason: String = "",
    val appealMessage: String = "",
    val status: String = "PENDING", // PENDING | APPROVED | REJECTED
    val adminResponse: String = "",
    val reviewedByUid: String = "",
    val reviewedByName: String = "",
    val reviewedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun appealStatusLabel(status: String): String = when (status) {
    "PENDING" -> "Em análise"
    "APPROVED" -> "Aprovada"
    "REJECTED" -> "Recusada"
    else -> status
}

fun appealActionTypeLabel(actionType: String): String = when (actionType) {
    "BAN" -> "Banimento"
    else -> "Suspensão"
}


