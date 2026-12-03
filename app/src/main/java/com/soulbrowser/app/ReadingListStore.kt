package com.soulbrowser.app
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
data class ReadingListItem(val url: String, val title: String, val isRead: Boolean = false, val addedAt: Long = System.currentTimeMillis())
object ReadingListStore {
    private const val PREFS = "soul_reading_list"
    private const val KEY = "items"
    fun load(context: Context): List<ReadingListItem> {
        return runCatching {
            val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
                ?: return@runCatching emptyList()
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                runCatching {
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    val url = o.optString("url").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    ReadingListItem(url, o.optString("title", url), o.optBoolean("read", false), o.optLong("at", 0L))
                }.getOrNull()
            }
        }.getOrDefault(emptyList())
    }
    fun add(context: Context, url: String, title: String): List<ReadingListItem> {
        val updated = listOf(ReadingListItem(url, title.ifBlank { url })) + load(context).filterNot { it.url == url }
        save(context, updated); return updated
    }
    fun markRead(context: Context, url: String, read: Boolean): List<ReadingListItem> {
        val updated = load(context).map { if (it.url == url) it.copy(isRead = read) else it }
        save(context, updated); return updated
    }
    fun remove(context: Context, url: String): List<ReadingListItem> {
        val updated = load(context).filterNot { it.url == url }
        save(context, updated); return updated
    }
    private fun save(context: Context, items: List<ReadingListItem>) {
        val arr = JSONArray()
        items.forEach { arr.put(JSONObject().put("url", it.url).put("title", it.title).put("read", it.isRead).put("at", it.addedAt)) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply()
    }
}
