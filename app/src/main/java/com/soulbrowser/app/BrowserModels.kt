package com.soulbrowser.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import org.mozilla.geckoview.GeckoSession
import java.util.UUID

data class BrowserContainer(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val color: Long,
    val isPrivate: Boolean = false
)

data class BrowserWorkspace(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val containerId: String
)

data class SoulTab(
    val id: String,
    val title: String,
    val url: String,
    val session: GeckoSession?,
    val workspaceId: String,
    val containerId: String,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val progress: Int = 100,
    val isLoading: Boolean = false,
    val isPinned: Boolean = false,
    val lastAccessedAt: Long = System.currentTimeMillis(),
    val isHibernated: Boolean = false
)

data class SavedTab(
    val id: String,
    val title: String,
    val url: String,
    val workspaceId: String,
    val containerId: String
)

data class BrowserBookmark(
    val url: String,
    val title: String
)

/** A user-defined website shortcut shown on the browser's home screen. */
data class SpeedDialItem(
    val title: String,
    val url: String
)

object SoulStore {
    private const val PREFS = "soul_browser_store"
    private const val CONTAINERS = "containers"
    private const val WORKSPACES = "workspaces"
    private const val TABS = "tabs"
    private const val BOOKMARKS = "bookmarks"
    private const val SPEED_DIALS = "speed_dials"

    fun defaultSpeedDials(): List<SpeedDialItem> = listOf(
        SpeedDialItem("Google", "https://www.google.com"),
        SpeedDialItem("YouTube", "https://m.youtube.com"),
        SpeedDialItem("GitHub", "https://github.com"),
        SpeedDialItem("Wikipedia", "https://wikipedia.org"),
        SpeedDialItem("Reddit", "https://reddit.com"),
        SpeedDialItem("DuckDuckGo", "https://duckduckgo.com")
    )

    private fun defaultContainers(): List<BrowserContainer> =
        listOf(BrowserContainer(id = "personal", name = "Personal", color = 0xFF9BA8FF))

    private fun defaultWorkspaces(defaultContainerId: String): List<BrowserWorkspace> =
        listOf(BrowserWorkspace(id = "general", name = "General", containerId = defaultContainerId))

    fun loadContainers(context: Context): List<BrowserContainer> {
        return runCatching {
            val raw = context.getSharedPreferences(PREFS, 0).getString(CONTAINERS, null)
                ?: return@runCatching defaultContainers()
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { i ->
                runCatching {
                    val o = array.optJSONObject(i) ?: return@mapNotNull null
                    val id = o.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val name = o.optString("name").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    BrowserContainer(
                        id = id,
                        name = name,
                        color = o.optLong("color", 0xFF9BA8FF),
                        isPrivate = o.optBoolean("private", false)
                    )
                }.getOrNull()
            }.ifEmpty { defaultContainers() }
        }.getOrDefault(defaultContainers())
    }

    fun saveContainers(context: Context, items: List<BrowserContainer>) {
        val array = JSONArray()
        items.forEach {
            array.put(
                JSONObject()
                    .put("id", it.id)
                    .put("name", it.name)
                    .put("color", it.color)
                    .put("private", it.isPrivate)
            )
        }
        context.getSharedPreferences(PREFS, 0).edit().putString(CONTAINERS, array.toString()).apply()
    }

    fun loadWorkspaces(context: Context, defaultContainerId: String): List<BrowserWorkspace> {
        return runCatching {
            val raw = context.getSharedPreferences(PREFS, 0).getString(WORKSPACES, null)
                ?: return@runCatching defaultWorkspaces(defaultContainerId)
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { i ->
                runCatching {
                    val o = array.optJSONObject(i) ?: return@mapNotNull null
                    val id = o.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val name = o.optString("name").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val containerId = o.optString("containerId").takeIf { it.isNotBlank() } ?: defaultContainerId
                    BrowserWorkspace(
                        id = id,
                        name = name,
                        containerId = containerId
                    )
                }.getOrNull()
            }.ifEmpty { defaultWorkspaces(defaultContainerId) }
        }.getOrDefault(defaultWorkspaces(defaultContainerId))
    }

    fun saveWorkspaces(context: Context, items: List<BrowserWorkspace>) {
        val array = JSONArray()
        items.forEach {
            array.put(
                JSONObject()
                    .put("id", it.id)
                    .put("name", it.name)
                    .put("containerId", it.containerId)
            )
        }
        context.getSharedPreferences(PREFS, 0).edit().putString(WORKSPACES, array.toString()).apply()
    }

    fun loadTabs(context: Context): List<SavedTab> {
        return runCatching {
            val raw = context.getSharedPreferences(PREFS, 0).getString(TABS, null)
                ?: return@runCatching emptyList()
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { i ->
                runCatching {
                    val o = array.optJSONObject(i) ?: return@mapNotNull null
                    val id = o.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val workspaceId = o.optString("workspaceId").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val containerId = o.optString("containerId").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    SavedTab(
                        id = id,
                        title = o.optString("title", "New Tab"),
                        url = o.optString("url", "about:blank"),
                        workspaceId = workspaceId,
                        containerId = containerId
                    )
                }.getOrNull()
            }
        }.getOrDefault(emptyList())
    }

    fun saveTabs(context: Context, items: List<SavedTab>) {
        val array = JSONArray()
        items.forEach {
            array.put(
                JSONObject()
                    .put("id", it.id)
                    .put("title", it.title)
                    .put("url", it.url)
                    .put("workspaceId", it.workspaceId)
                    .put("containerId", it.containerId)
            )
        }
        context.getSharedPreferences(PREFS, 0).edit().putString(TABS, array.toString()).apply()
    }

    fun loadBookmarks(context: Context): List<BrowserBookmark> {
        return runCatching {
            val raw = context.getSharedPreferences(PREFS, 0).getString(BOOKMARKS, null)
                ?: return@runCatching emptyList()
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { i ->
                runCatching {
                    val o = array.optJSONObject(i) ?: return@mapNotNull null
                    val url = o.optString("url").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    BrowserBookmark(url = url, title = o.optString("title", url))
                }.getOrNull()
            }
        }.getOrDefault(emptyList())
    }

    fun saveBookmarks(context: Context, items: List<BrowserBookmark>) {
        val array = JSONArray()
        items.forEach {
            array.put(
                JSONObject()
                    .put("url", it.url)
                    .put("title", it.title)
            )
        }
        context.getSharedPreferences(PREFS, 0).edit().putString(BOOKMARKS, array.toString()).apply()
    }

    fun loadSpeedDials(context: Context): List<SpeedDialItem> {
        return runCatching {
            val raw = context.getSharedPreferences(PREFS, 0).getString(SPEED_DIALS, null)
                ?: return@runCatching defaultSpeedDials()
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { i ->
                runCatching {
                    val o = array.optJSONObject(i) ?: return@mapNotNull null
                    val title = o.optString("title").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val url = o.optString("url").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    SpeedDialItem(title = title, url = url)
                }.getOrNull()
            }.ifEmpty { defaultSpeedDials() }
        }.getOrDefault(defaultSpeedDials())
    }

    fun saveSpeedDials(context: Context, items: List<SpeedDialItem>) {
        val array = JSONArray()
        items.forEach {
            array.put(
                JSONObject()
                    .put("title", it.title)
                    .put("url", it.url)
            )
        }
        context.getSharedPreferences(PREFS, 0).edit().putString(SPEED_DIALS, array.toString()).apply()
    }
}