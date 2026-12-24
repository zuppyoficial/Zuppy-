package com.example.data

import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class AdminPeriod(val label: String) {
    DAILY("Diário"),
    WEEKLY("Semanal"),
    MONTHLY("Mensal")
}

data class GrowthBucket(
    val label: String,
    val usersCount: Int,
    val contentCount: Int
)

data class ActiveUserRank(
    val user: UserProfile,
    val postsCount: Int,
    val reelsCount: Int,
    val engagementReceived: Long,
    val score: Long
)

data class AdminDashboardSummary(
    val totalUsers: Int,
    val activeUsers: Int,
    val newUsers7d: Int,
    val newUsers30d: Int,
    val verifiedUsers: Int,
    val suspendedUsers: Int,
    val bannedUsers: Int,
    val totalPosts: Int,
    val hiddenPosts: Int,
    val totalVideos: Int,
    val totalReels: Int,
    val totalStories: Int,
    val totalComments: Long,
    val totalLikes: Long,
    val totalShares: Long,
    val pendingReports: Int,
    val inReviewReports: Int,
    val resolvedReports: Int,
    val highPriorityReports: Int,
    val avgEngagementPerPost: Double,
    val resolutionRatePercent: Int
)

object AdminAnalytics {
    private const val DAY_MS = 86_400_000L

    fun suggestReportPriority(reason: String): String {
        val lower = reason.lowercase(Locale.ROOT)
        return when {
            listOf("ilegal", "abuso", "golpe", "fraude", "ameaça", "violência", "ódio", "assédio", "criança", "nudez", "falso")
                .any { it in lower } -> "HIGH"
            listOf("spam", "propaganda", "repetido", "plágio", "direito", "autoral")
                .any { it in lower } -> "MEDIUM"
            else -> "LOW"
        }
    }

    fun reportStatusLabel(status: String): String = when (status.uppercase(Locale.ROOT)) {
        "OPEN" -> "Pendente"
        "IN_REVIEW" -> "Em análise"
        "REVIEWED" -> "Revisada"
        "APPROVED" -> "Aprovada"
        "REMOVED" -> "Conteúdo removido"
        "REJECTED" -> "Rejeitada"
        "DISMISSED" -> "Dispensada"
        "RESOLVED" -> "Resolvida"
        else -> status
    }

    fun isReportPending(status: String): Boolean =
        status.uppercase(Locale.ROOT) in setOf("OPEN", "IN_REVIEW")

    fun reportPriorityLabel(priority: String): String = when (priority.uppercase(Locale.ROOT)) {
        "HIGH" -> "Alta"
        "LOW" -> "Baixa"
        else -> "Média"
    }

    fun summarize(
        users: List<UserProfile>,
        posts: List<Post>,
        reels: List<Reel>,
        stories: List<Story>,
        reports: List<SafetyReport>,
        nowMs: Long = System.currentTimeMillis()
    ): AdminDashboardSummary {
        val cutoff7d = nowMs - 7L * DAY_MS
        val cutoff30d = nowMs - 30L * DAY_MS

        val activeUsers = users.count {
            val lastActivity = maxOf(it.lastSeenAt?.toDate()?.time ?: 0L, it.updatedAt?.toDate()?.time ?: 0L)
            !it.suspended && !it.banned && (it.isCurrentlyOnline(nowMs) || lastActivity >= cutoff7d)
        }
        val newUsers7d = users.count { (it.createdAt?.toDate()?.time ?: 0L) >= cutoff7d }
        val newUsers30d = users.count { (it.createdAt?.toDate()?.time ?: 0L) >= cutoff30d }
        val verifiedUsers = users.count { it.activeBadgeType() != null }
        val suspendedUsers = users.count { it.suspended && !it.banned }
        val bannedUsers = users.count { it.banned }

        val hiddenPosts = posts.count { it.hidden }
        val videoPosts = posts.count { it.mediaType == "VIDEO" }
        val totalVideos = reels.size + videoPosts
        val totalComments = posts.sumOf { it.commentsCount.coerceAtLeast(0L) } + reels.sumOf { it.commentsCount.coerceAtLeast(0L) }
        val totalLikes = posts.sumOf { it.likesCount.coerceAtLeast(0L) } + reels.sumOf { it.likesCount.coerceAtLeast(0L) }
        val totalShares = posts.sumOf { it.sharesCount.coerceAtLeast(0L) } + reels.sumOf { it.sharesCount.coerceAtLeast(0L) }

        val pendingReports = reports.count { it.status == "OPEN" }
        val inReviewReports = reports.count { it.status == "IN_REVIEW" }
        val resolvedReports = reports.count { !isReportPending(it.status) }
        val highPriorityReports = reports.count {
            isReportPending(it.status) && (it.priority.equals("HIGH", ignoreCase = true) || suggestReportPriority(it.reason) == "HIGH")
        }

        val totalContentForAvg = (posts.size + reels.size).coerceAtLeast(1)
        val avgEngagement = (totalLikes + totalComments + totalShares).toDouble() / totalContentForAvg.toDouble()
        val resolutionRate = if (reports.isEmpty()) 100 else ((resolvedReports * 100f) / reports.size.toFloat()).toInt().coerceIn(0, 100)

        return AdminDashboardSummary(
            totalUsers = users.size,
            activeUsers = activeUsers,
            newUsers7d = newUsers7d,
            newUsers30d = newUsers30d,
            verifiedUsers = verifiedUsers,
            suspendedUsers = suspendedUsers,
            bannedUsers = bannedUsers,
            totalPosts = posts.size,
            hiddenPosts = hiddenPosts,
            totalVideos = totalVideos,
            totalReels = reels.size,
            totalStories = stories.size,
            totalComments = totalComments,
            totalLikes = totalLikes,
            totalShares = totalShares,
            pendingReports = pendingReports,
            inReviewReports = inReviewReports,
            resolvedReports = resolvedReports,
            highPriorityReports = highPriorityReports,
            avgEngagementPerPost = avgEngagement,
            resolutionRatePercent = resolutionRate
        )
    }

    fun buildGrowthBuckets(
        period: AdminPeriod,
        users: List<UserProfile>,
        posts: List<Post>,
        reels: List<Reel>,
        stories: List<Story>,
        nowMs: Long = System.currentTimeMillis()
    ): List<GrowthBucket> {
        val locale = Locale("pt", "BR")
        val contentTimestamps: List<Long> = buildList {
            posts.forEach { it.createdAt?.toDate()?.time?.let(::add) }
            reels.forEach { it.createdAt?.toDate()?.time?.let(::add) }
            stories.forEach { it.createdAt?.toDate()?.time?.let(::add) }
        }
        val userTimestamps: List<Long> = users.mapNotNull { it.createdAt?.toDate()?.time }

        return when (period) {
            AdminPeriod.DAILY -> {
                val fmt = SimpleDateFormat("dd/MM", locale)
                (6 downTo 0).map { daysAgo ->
                    val calStart = Calendar.getInstance().apply {
                        timeInMillis = nowMs
                        add(Calendar.DAY_OF_YEAR, -daysAgo)
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    val startMs = calStart.timeInMillis
                    val endMs = startMs + DAY_MS
                    GrowthBucket(
                        label = fmt.format(Date(startMs)),
                        usersCount = userTimestamps.count { it in startMs until endMs },
                        contentCount = contentTimestamps.count { it in startMs until endMs }
                    )
                }
            }
            AdminPeriod.WEEKLY -> {
                (7 downTo 0).map { weeksAgo ->
                    val calStart = Calendar.getInstance().apply {
                        timeInMillis = nowMs
                        add(Calendar.WEEK_OF_YEAR, -weeksAgo)
                        set(Calendar.DAY_OF_WEEK, firstDayOfWeek)
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    val startMs = calStart.timeInMillis
                    val endMs = startMs + 7L * DAY_MS
                    GrowthBucket(
                        label = "S-${if (weeksAgo == 0) "At." else weeksAgo}",
                        usersCount = userTimestamps.count { it in startMs until endMs },
                        contentCount = contentTimestamps.count { it in startMs until endMs }
                    )
                }
            }
            AdminPeriod.MONTHLY -> {
                val fmt = SimpleDateFormat("MMM", locale)
                (5 downTo 0).map { monthsAgo ->
                    val calStart = Calendar.getInstance().apply {
                        timeInMillis = nowMs
                        set(Calendar.DAY_OF_MONTH, 1)
                        add(Calendar.MONTH, -monthsAgo)
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    val startMs = calStart.timeInMillis
                    val calEnd = (calStart.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
                    val endMs = calEnd.timeInMillis
                    GrowthBucket(
                        label = fmt.format(Date(startMs)).replace(".", "").replaceFirstChar { it.titlecase(locale) },
                        usersCount = userTimestamps.count { it in startMs until endMs },
                        contentCount = contentTimestamps.count { it in startMs until endMs }
                    )
                }
            }
        }
    }

    fun rankMostActiveUsers(
        users: List<UserProfile>,
        posts: List<Post>,
        reels: List<Reel>,
        limit: Int = 8
    ): List<ActiveUserRank> {
        val postsByAuthor = posts.groupBy { it.authorId }
        val reelsByAuthor = reels.groupBy { it.authorId }
        return users.map { user ->
            val uid = user.uid.ifBlank { user.id }
            val userPosts = postsByAuthor[uid].orEmpty()
            val userReels = reelsByAuthor[uid].orEmpty()
            val engagement = userPosts.sumOf { it.likesCount + it.commentsCount + it.sharesCount } +
                userReels.sumOf { it.likesCount + it.commentsCount + it.sharesCount }
            val score = userPosts.size * 5L + userReels.size * 8L + engagement + user.followersCount
            ActiveUserRank(
                user = user,
                postsCount = userPosts.size,
                reelsCount = userReels.size,
                engagementReceived = engagement,
                score = score
            )
        }
            .sortedByDescending { it.score }
            .take(limit)
    }

    fun effectivePriority(report: SafetyReport): String =
        report.priority.takeIf { it in setOf("HIGH", "MEDIUM", "LOW") } ?: suggestReportPriority(report.reason)

    fun effectiveCreatedMs(ts: Timestamp?): Long = ts?.toDate()?.time ?: 0L
}
