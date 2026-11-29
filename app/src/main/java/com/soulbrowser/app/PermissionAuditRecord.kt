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
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
            ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                PermissionAuditRecord(
                    host = obj.getString("host"),
                    permissionName = obj.getString("perm"),
                    allowed = obj.getBoolean("allowed")
                )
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
