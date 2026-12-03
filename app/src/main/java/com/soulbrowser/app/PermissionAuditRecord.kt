package com.soulbrowser.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class PermissionAuditRecord(
    val host: String,
    val permissionName: String,
    val allowed: Boolean
)

object PermissionAuditStore {
    private const val PREFS = "soul_permission_audit"
    private const val KEY = "records"

    fun load(context: Context): List<PermissionAuditRecord> {
        return runCatching {
            val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
                ?: return@runCatching emptyList()
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                runCatching {
                    val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                    val host = obj.optString("host").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val perm = obj.optString("perm").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    PermissionAuditRecord(
                        host = host,
                        permissionName = perm,
                        allowed = obj.optBoolean("allowed", false)
                    )
                }.getOrNull()
            }
        }.getOrDefault(emptyList())
    }

    fun record(context: Context, host: String, permissionName: String, allowed: Boolean): List<PermissionAuditRecord> {
        val cleanHost = host.trim().ifBlank { return load(context) }
        val updated = (listOf(PermissionAuditRecord(cleanHost, permissionName, allowed)) +
            load(context).filterNot { it.host == cleanHost && it.permissionName == permissionName })
            .take(80)
        save(context, updated)
        return updated
    }

    fun revoke(context: Context, item: PermissionAuditRecord): List<PermissionAuditRecord> {
        val updated = load(context).filterNot {
            it.host == item.host && it.permissionName == item.permissionName
        }
        save(context, updated)
        return updated
    }

    private fun save(context: Context, records: List<PermissionAuditRecord>) {
        val arr = JSONArray()
        records.forEach {
            arr.put(
                JSONObject()
                    .put("host", it.host)
                    .put("perm", it.permissionName)
                    .put("allowed", it.allowed)
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply()
    }
}
