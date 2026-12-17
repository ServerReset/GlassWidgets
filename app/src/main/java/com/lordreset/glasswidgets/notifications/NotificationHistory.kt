package com.lordreset.glasswidgets.notifications

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import androidx.core.content.edit
import com.lordreset.glasswidgets.data.dedupeBy

/**
 * The last notifications the listener saw, kept on-device so they can be
 * reviewed (and spoken again) inside GlassWidgets without opening the
 * companion app.
 */
object NotificationHistory {
    private const val PREFS = "glasswidgets_notifications"
    private const val KEY_HISTORY = "history"
    private const val MAX_ENTRIES = 50

    data class Entry(
        val app: String,
        val title: String,
        val text: String,
        val time: Long,
    ) {
        /** One-line summary used in the list. */
        val summary: String get() = listOf(title, text).filter { it.isNotBlank() }.joinToString(" · ")
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun entries(context: Context): List<Entry> {
        val raw = prefs(context).getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).map { i ->
                val o = array.getJSONObject(i)
                Entry(
                    app = o.optString("app"),
                    title = o.optString("title"),
                    text = o.optString("text"),
                    time = o.optLong("time"),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun add(context: Context, entry: Entry) {
        val next = dedupeBy(listOf(entry) + entries(context)) { "${it.app}|${it.title}|${it.text}" }
            .take(MAX_ENTRIES)
        val array = JSONArray()
        next.forEach { e ->
            array.put(
                JSONObject()
                    .put("app", e.app)
                    .put("title", e.title)
                    .put("text", e.text)
                    .put("time", e.time),
            )
        }
        prefs(context).edit { putString(KEY_HISTORY, array.toString()) }
    }

    fun clear(context: Context) {
        prefs(context).edit { remove(KEY_HISTORY) }
    }
}
