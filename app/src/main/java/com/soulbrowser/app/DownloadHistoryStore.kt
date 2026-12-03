package com.soulbrowser.app
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
data class DownloadRecord(
    val id: String, val fileName: String, val contentUri: String, val mimeType: String,
    val sizeBytes: Long, val completedAt: Long = System.currentTimeMillis()
)
object DownloadHistoryStore {
    private const val PREFS = "soul_downloads_history"
    private const val KEY = "records"
    fun load(context: Context): List<DownloadRecord> {
        return runCatching {
            val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
                ?: return@runCatching emptyList()
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                runCatching {
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    val id = o.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val name = o.optString("name").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val uri = o.optString("uri").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    DownloadRecord(id, name, uri, o.optString("mime", "*/*"), o.optLong("size", 0L), o.optLong("at", 0L))
                }.getOrNull()
            }
        }.getOrDefault(emptyList())
    }
    fun add(context: Context, record: DownloadRecord): List<DownloadRecord> {
        val updated = (listOf(record) + load(context)).take(200)
        save(context, updated); return updated
    }
    fun remove(context: Context, id: String): List<DownloadRecord> {
        val updated = load(context).filterNot { it.id == id }
        save(context, updated); return updated
    }
    fun clear(context: Context): List<DownloadRecord> {
        save(context, emptyList()); return emptyList()
    }
    private fun save(context: Context, items: List<DownloadRecord>) {
        val arr = JSONArray()
        items.forEach { arr.put(JSONObject().put("id", it.id).put("name", it.fileName).put("uri", it.contentUri)
            .put("mime", it.mimeType).put("size", it.sizeBytes).put("at", it.completedAt)) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply()
    }
}
