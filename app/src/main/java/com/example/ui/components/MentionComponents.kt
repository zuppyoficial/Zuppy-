package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.data.UserProfile
import com.example.ui.theme.ZuppyCardBorder
import com.example.ui.theme.ZuppyDarkSurfaceVariant
import com.example.ui.theme.ZuppyNeonBlue
import com.example.ui.theme.ZuppyVioletSoft
import java.util.Locale

private val ACTIVE_MENTION_REGEX = Regex("(?:^|\\s)@([A-Za-z0-9_.]*)$")
private val TOKEN_HIGHLIGHT_REGEX = Regex("(@[A-Za-z0-9_.]+|#[A-Za-z0-9_À-ÿ]+)")
private const val MENTION_TAG = "MENTION"
private const val HASHTAG_TAG = "HASHTAG"

/**
 * Returns the trailing @mention query (without the '@') when the user is currently
 * typing a mention at the end of [text], or null otherwise.
 */
fun extractActiveMentionQuery(text: String): String? {
    val match = ACTIVE_MENTION_REGEX.find(text) ?: return null
    return match.groupValues[1]
}

/**
 * Replaces the trailing @query token in [text] with "@[handle] ".
 */
fun applyMentionSuggestion(text: String, handle: String): String {
    val cleanHandle = handle.trim().trimStart('@').lowercase(Locale.ROOT)
    val match = ACTIVE_MENTION_REGEX.find(text) ?: return "$text@$cleanHandle "
    val tokenStart = text.lastIndexOf('@', startIndex = (text.length - 1).coerceAtLeast(0))
    return if (tokenStart >= match.range.first && tokenStart >= 0) {
        text.substring(0, tokenStart) + "@$cleanHandle "
    } else {
        "$text@$cleanHandle "
    }
}

/**
 * Renders text with highlighted `#hashtags` and interactive `@mentions`.
 * Tapping a `@mention` that resolves to a known user invokes [onOpenProfile] with their uid.
 */
@Composable
fun MentionableText(
    text: String,
    users: List<UserProfile>,
    onOpenProfile: (String) -> Unit,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = MaterialTheme.colorScheme.onSurface,
    leadingAuthorHandle: String? = null,
    leadingAuthorUid: String? = null,
    onOpenHashtag: ((String) -> Unit)? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip
) {
    val handleToUid = remember(users) {
        buildMap {
            users.forEach { user ->
                val uid = user.uid.ifBlank { user.id }
                val cleanHandle = user.handle.trim().trimStart('@').lowercase(Locale.ROOT)
                if (uid.isNotBlank() && cleanHandle.isNotBlank()) {
                    put(cleanHandle, uid)
                }
            }
        }
    }

    val annotated = remember(text, handleToUid, leadingAuthorHandle, leadingAuthorUid, color) {
        buildAnnotatedString {
            if (!leadingAuthorHandle.isNullOrBlank()) {
                val cleanAuthorHandle = leadingAuthorHandle.trim().trimStart('@')
                val authorStart = length
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = color)) {
                    append("@$cleanAuthorHandle")
                }
                if (!leadingAuthorUid.isNullOrBlank()) {
                    addStringAnnotation(
                        tag = MENTION_TAG,
                        annotation = leadingAuthorUid,
                        start = authorStart,
                        end = length
                    )
                }
                append("  ")
            }

            var cursor = 0
            TOKEN_HIGHLIGHT_REGEX.findAll(text).forEach { match ->
                val start = match.range.first
                val end = match.range.last + 1
                if (start > cursor) {
                    withStyle(SpanStyle(color = color)) {
                        append(text.substring(cursor, start))
                    }
                }
                val rawToken = match.value
                if (rawToken.startsWith("#")) {
                    val cleanTag = rawToken.drop(1).trimEnd('.')
                    val tagStart = length
                    withStyle(
                        SpanStyle(
                            color = ZuppyNeonBlue,
                            fontWeight = if (onOpenHashtag != null) FontWeight.Bold else FontWeight.SemiBold
                        )
                    ) {
                        append(rawToken)
                    }
                    if (onOpenHashtag != null && cleanTag.isNotEmpty()) {
                        addStringAnnotation(
                            tag = HASHTAG_TAG,
                            annotation = cleanTag.lowercase(Locale.ROOT),
                            start = tagStart,
                            end = length
                        )
                    }
                    cursor = end
                } else {
                    val trimmedBody = rawToken.drop(1).trimEnd('.')
                    val trailingDots = rawToken.drop(1).length - trimmedBody.length
                    val normalizedHandle = trimmedBody.lowercase(Locale.ROOT)
                    val targetUid = handleToUid[normalizedHandle]
                    if (trimmedBody.isNotEmpty()) {
                        val spanStart = length
                        withStyle(
                            SpanStyle(
                                color = ZuppyVioletSoft,
                                fontWeight = if (targetUid != null) FontWeight.Bold else FontWeight.SemiBold
                            )
                        ) {
                            append("@$trimmedBody")
                        }
                        if (targetUid != null) {
                            addStringAnnotation(
                                tag = MENTION_TAG,
                                annotation = targetUid,
                                start = spanStart,
                                end = length
                            )
                        }
                        if (trailingDots > 0) {
                            withStyle(SpanStyle(color = color)) {
                                append(".".repeat(trailingDots))
                            }
                        }
                    } else {
                        withStyle(SpanStyle(color = color)) {
                            append(rawToken)
                        }
                    }
                    cursor = end
                }
            }
            if (cursor < text.length) {
                withStyle(SpanStyle(color = color)) {
                    append(text.substring(cursor))
                }
            }
        }
    }

    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    val hasAnnotations = remember(annotated) {
        annotated.getStringAnnotations(MENTION_TAG, 0, annotated.length).isNotEmpty() ||
            annotated.getStringAnnotations(HASHTAG_TAG, 0, annotated.length).isNotEmpty()
    }

    Text(
        text = annotated,
        style = style,
        color = color,
        maxLines = maxLines,
        overflow = overflow,
        onTextLayout = { textLayoutResult = it },
        modifier = if (hasAnnotations) {
            modifier.pointerInput(annotated, onOpenHashtag) {
                detectTapGestures { tapOffset ->
                    val layout = textLayoutResult ?: return@detectTapGestures
                    val charOffset = layout.getOffsetForPosition(tapOffset)
                    val mentionHit = annotated.getStringAnnotations(MENTION_TAG, charOffset, charOffset).firstOrNull()
                    if (mentionHit != null) {
                        onOpenProfile(mentionHit.item)
                        return@detectTapGestures
                    }
                    val hashtagHit = annotated.getStringAnnotations(HASHTAG_TAG, charOffset, charOffset).firstOrNull()
                    if (hashtagHit != null) {
                        onOpenHashtag?.invoke(hashtagHit.item)
                    }
                }
            }
        } else {
            modifier
        }
    )
}

/**
 * Horizontal autocomplete chip row for picking a user to `@mention`.
 */
@Composable
fun MentionSuggestionsRow(
    query: String,
    users: List<UserProfile>,
    currentUserId: String,
    onSelect: (UserProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    val cleanQuery = query.trim().lowercase(Locale.ROOT)
    val matches = remember(cleanQuery, users, currentUserId) {
        users.filter { user ->
            val uid = user.uid.ifBlank { user.id }
            val handle = user.handle.trim().lowercase(Locale.ROOT)
            val name = user.displayName.trim().lowercase(Locale.ROOT)
            uid.isNotBlank() &&
                uid != currentUserId &&
                !user.banned &&
                handle.isNotBlank() &&
                (cleanQuery.isEmpty() || handle.contains(cleanQuery) || name.contains(cleanQuery))
        }
            .sortedByDescending { it.followersCount }
            .take(6)
    }

    if (matches.isEmpty()) return

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("mention_suggestions_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 2.dp)
    ) {
        items(matches, key = { it.uid.ifBlank { it.id } }) { user ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelect(user) }
                    .testTag("mention_suggestion_${user.handle}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ZuppyAvatar(
                        avatarKey = user.avatarKey,
                        displayName = user.displayName,
                        size = 28.dp
                    )
                    Column {
                        Text(
                            text = user.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "@${user.handle}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ZuppyVioletSoft,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
