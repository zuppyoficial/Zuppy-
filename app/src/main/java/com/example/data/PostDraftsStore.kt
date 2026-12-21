package com.example.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class PostDraft(
    val id: String = UUID.randomUUID().toString(),
    val caption: String = "",
    val location: String = "",
    val isVideo: Boolean = false,
    val mediaKeys: List<String> = listOf("rooftop"),
    val pollQuestion: String = "",
    val pollOptions: List<String> = emptyList(),
    val savedAtMs: Long = System.currentTimeMillis()
)

object PostDraftsStore {
    private const val PREFS_NAME = "zuppy_post_drafts"
    private const val KEY_DRAFTS = "drafts_json"
    private const val MAX_DRAFTS = 12

    fun load(context: Context, userId: String): List<PostDraft> = runCatching {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString("${KEY_DRAFTS}_$userId", null) ?: return emptyList()
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val mediaArr = obj.optJSONArray("mediaKeys") ?: JSONArray()
                val media = buildList {
                    for (m in 0 until mediaArr.length()) {
                        val v = mediaArr.optString(m)
                        if (v.isNotBlank()) add(v)
                    }
                }.ifEmpty { listOf("rooftop") }
                val optArr = obj.optJSONArray("pollOptions") ?: JSONArray()
                val opts = buildList {
                    for (o in 0 until optArr.length()) {
                        val v = optArr.optString(o)
                        if (v.isNotBlank()) add(v)
                    }
                }
                add(
                    PostDraft(
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        caption = obj.optString("caption"),
                        location = obj.optString("location"),
                        isVideo = obj.optBoolean("isVideo", false),
                        mediaKeys = media,
                        pollQuestion = obj.optString("pollQuestion"),
                        pollOptions = opts,
                        savedAtMs = obj.optLong("savedAtMs", System.currentTimeMillis())
                    )
                )
            }
        }.sortedByDescending { it.savedAtMs }
    }.getOrDefault(emptyList())

    fun save(context: Context, userId: String, draft: PostDraft): List<PostDraft> {
        val current = load(context, userId).filterNot { it.id == draft.id }
        val updated = (listOf(draft.copy(savedAtMs = System.currentTimeMillis())) + current).take(MAX_DRAFTS)
        persist(context, userId, updated)
        return updated
    }

    fun delete(context: Context, userId: String, draftId: String): List<PostDraft> {
        val updated = load(context, userId).filterNot { it.id == draftId }
        persist(context, userId, updated)
        return updated
    }

    private fun persist(context: Context, userId: String, list: List<PostDraft>) {
        val arr = JSONArray()
        list.forEach { d ->
            val obj = JSONObject()
                .put("id", d.id)
                .put("caption", d.caption)
                .put("location", d.location)
                .put("isVideo", d.isVideo)
                .put("mediaKeys", JSONArray(d.mediaKeys))
                .put("pollQuestion", d.pollQuestion)
                .put("pollOptions", JSONArray(d.pollOptions))
                .put("savedAtMs", d.savedAtMs)
            arr.put(obj)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("${KEY_DRAFTS}_$userId", arr.toString())
            .apply()
    }
}
