package com.soulbrowser.app

import android.app.Activity
import android.app.AlertDialog
import org.json.JSONObject
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.WebExtension
import org.mozilla.geckoview.WebExtensionController
import java.lang.ref.WeakReference
import java.util.Collections
import java.util.WeakHashMap

object WebExtensionManager {
    const val UBLOCK_EXTENSION_ID = "uBlock0@raymondhill.net"
    const val UBLOCK_XPI_URL =
        "https://addons.mozilla.org/firefox/downloads/latest/ublock-origin/latest.xpi"

    private const val EXT_ID = "soul-pro@soulbrowser.app"
    private const val EXT_URI = "resource://android/assets/extensions/soul_pro/"
    private const val PORT = "soulNative"

    @Volatile
    private var installed: WebExtension? = null

    @Volatile
    private var delegateAttachedExtension: WebExtension? = null

    @Volatile
    private var promptActivity = WeakReference<Activity>(null)

    @Volatile
    private var backgroundPort: WebExtension.Port? = null

    @Volatile
    private var darkModeEnabled: Boolean = false

    @Volatile
    private var backgroundPlayEnabled: Boolean = true

    @Volatile
    private var textZoomPercent: Int = 100

    @Volatile
    private var activeSessionRef = WeakReference<GeckoSession>(null)

    private val attachedSessions = Collections.newSetFromMap(WeakHashMap<GeckoSession, Boolean>())
    private val pendingSessions = Collections.newSetFromMap(WeakHashMap<GeckoSession, Boolean>())
    private val sessionPorts = WeakHashMap<GeckoSession, WebExtension.Port>()
    private val sessionDarkOverrides = WeakHashMap<GeckoSession, Boolean>()
    private val sessionBgPlayOverrides = WeakHashMap<GeckoSession, Boolean>()
    private val sessionZoomOverrides = WeakHashMap<GeckoSession, Int>()

    fun ensureInstalled(runtime: GeckoRuntime, onReady: ((WebExtension) -> Unit)? = null) {
        installed?.let { ext ->
            attachExtensionDelegate(ext)
            flushPendingSessions(ext)
            onReady?.invoke(ext)
            return
        }
        runCatching {
            runtime.webExtensionController.ensureBuiltIn(EXT_URI, EXT_ID).accept(
                { extension ->
                    if (extension != null) {
                        installed = extension
                        attachExtensionDelegate(extension)
                        flushPendingSessions(extension)
                        onReady?.invoke(extension)
                    }
                },
                { }
            )
        }
    }

    fun isDarkModeEnabled(): Boolean = darkModeEnabled

    fun isBackgroundPlayEnabled(): Boolean = backgroundPlayEnabled

    fun getTextZoomPercent(): Int = textZoomPercent

    fun setActiveSession(session: GeckoSession?) {
        activeSessionRef = WeakReference(session)
    }

    fun setGlobalDarkMode(enabled: Boolean) {
        darkModeEnabled = enabled
        synchronized(this) {
            sessionDarkOverrides.clear()
            broadcastGlobalConfig()
        }
    }

    fun setBackgroundPlay(enabled: Boolean) {
        backgroundPlayEnabled = enabled
        synchronized(this) {
            sessionBgPlayOverrides.clear()
            broadcastGlobalConfig()
        }
    }

    fun setGlobalTextZoom(percent: Int) {
        val clamped = percent.coerceIn(75, 175)
        textZoomPercent = clamped
        synchronized(this) {
            sessionZoomOverrides.clear()
            broadcastGlobalConfig()
        }
    }

    fun setDarkMode(session: GeckoSession?, enabled: Boolean) {
        if (session == null) {
            setGlobalDarkMode(enabled)
            return
        }
        synchronized(this) {
            sessionDarkOverrides[session] = enabled
        }
        sendSessionCommand(
            session = session,
            action = "set_dark_mode",
            payload = JSONObject().put("enabled", enabled)
        )
    }

    fun setTextZoom(session: GeckoSession?, percent: Int) {
        val clamped = percent.coerceIn(75, 175)
        if (session == null) {
            setGlobalTextZoom(clamped)
            return
        }
        synchronized(this) {
            sessionZoomOverrides[session] = clamped
        }
        sendSessionCommand(
            session = session,
            action = "set_text_zoom",
            payload = JSONObject().put("percent", clamped)
        )
    }

    fun attachSession(session: GeckoSession?) {
        val currentSession = session ?: return
        val extension = installed
        if (extension == null) {
            synchronized(this) {
                pendingSessions.add(currentSession)
            }
            return
        }
        attachSessionInternal(extension, currentSession)
    }

    /**
     * Installs the permission confirmation UI required by GeckoView before an add-on
     * can be installed. The Activity is held weakly because the GeckoRuntime outlives it.
     */
    fun configureInstallPrompt(activity: Activity, runtime: GeckoRuntime) {
        promptActivity = WeakReference(activity)
        val controller = runtime.webExtensionController
        if (controller.getPromptDelegate() != null) return

        controller.setPromptDelegate(object : WebExtensionController.PromptDelegate {
            override fun onInstallPromptRequest(
                extension: WebExtension,
                permissions: Array<String>,
                origins: Array<String>,
                dataCollectionPermissions: Array<String>
            ): GeckoResult<WebExtension.PermissionPromptResponse> {
                val host = promptActivity.get()
                if (host == null || host.isFinishing || host.isDestroyed) {
                    return GeckoResult.fromValue(
                        WebExtension.PermissionPromptResponse(false, false, false)
                    )
                }

                val requested = buildList {
                    if (permissions.isNotEmpty()) add("Permissions: " + permissions.joinToString())
                    if (origins.isNotEmpty()) add("Website access: " + origins.joinToString())
                    if (dataCollectionPermissions.isNotEmpty()) {
                        add("Data collection: " + dataCollectionPermissions.joinToString())
                    }
                }.joinToString("\n\n").ifBlank { "No additional permissions were listed." }

                val result = GeckoResult<WebExtension.PermissionPromptResponse>()
                AlertDialog.Builder(host)
                    .setTitle("Install ${extension.metaData.name ?: "extension"}?")
                    .setMessage(
                        (extension.metaData.description?.takeIf { it.isNotBlank() }?.plus("\n\n") ?: "") +
                            "Review the access requested by this extension:\n\n" + requested
                    )
                    .setPositiveButton("Install") { _, _ ->
                        result.complete(WebExtension.PermissionPromptResponse(true, false, false))
                    }
                    .setNegativeButton("Cancel") { _, _ ->
                        result.complete(WebExtension.PermissionPromptResponse(false, false, false))
                    }
                    .setOnCancelListener {
                        result.complete(WebExtension.PermissionPromptResponse(false, false, false))
                    }
                    .show()
                return result
            }
        })
    }

    fun sendSessionCommand(
        session: GeckoSession?,
        action: String,
        payload: JSONObject = JSONObject(),
        onReply: ((JSONObject?) -> Unit)? = null
    ) {
        val currentSession = session ?: return
        val message = JSONObject(payload.toString()).put("action", action)
        synchronized(this) {
            when (action) {
                "set_dark_mode" -> {
                    sessionDarkOverrides[currentSession] = payload.optBoolean("enabled", darkModeEnabled)
                }
                "set_background_play" -> {
                    sessionBgPlayOverrides[currentSession] = payload.optBoolean("enabled", backgroundPlayEnabled)
                }
                "set_text_zoom" -> {
                    sessionZoomOverrides[currentSession] =
                        payload.optInt("percent", textZoomPercent).coerceIn(75, 175)
                }
            }
        }

        val extension = installed
        if (extension == null) {
            synchronized(this) {
                pendingSessions.add(currentSession)
            }
            return
        }

        attachSessionInternal(extension, currentSession)

        val sessionPort = synchronized(this) { sessionPorts[currentSession] }
        if (sessionPort != null) {
            if (runCatching { sessionPort.postMessage(message) }.isSuccess) {
                onReply?.invoke(JSONObject().put("ok", true))
                return
            } else {
                synchronized(this) { sessionPorts.remove(currentSession) }
            }
        }

        val isTargetActive = activeSessionRef.get()?.let { it === currentSession } ?: true
        if (isTargetActive) {
            val bgPort = backgroundPort
            if (bgPort != null) {
                if (runCatching { bgPort.postMessage(message) }.isSuccess) {
                    onReply?.invoke(JSONObject().put("ok", true))
                } else {
                    backgroundPort = null
                }
            }
        }
    }

    private fun attachExtensionDelegate(extension: WebExtension) {
        if (delegateAttachedExtension === extension) return
        delegateAttachedExtension = extension
        runCatching {
            extension.setMessageDelegate(
                object : WebExtension.MessageDelegate {
                    override fun onConnect(port: WebExtension.Port) {
                        backgroundPort = port
                        runCatching { port.postMessage(buildConfigMessage(null)) }
                    }

                    override fun onMessage(
                        nativeApp: String,
                        msg: Any,
                        sender: WebExtension.MessageSender
                    ): GeckoResult<Any>? {
                        val req = msg as? JSONObject ?: return null
                        return when (req.optString("action")) {
                            "get_config" -> GeckoResult.fromValue(buildConfigMessage(null))
                            else -> null
                        }
                    }
                },
                PORT
            )
        }
    }

    private fun flushPendingSessions(extension: WebExtension) {
        val sessionsToAttach = synchronized(this) {
            pendingSessions.toList().also { pendingSessions.clear() }
        }
        sessionsToAttach.forEach { attachSessionInternal(extension, it) }
    }

    private fun attachSessionInternal(extension: WebExtension, session: GeckoSession) {
        synchronized(this) {
            if (attachedSessions.contains(session)) return
            attachedSessions.add(session)
        }
        runCatching {
            session.webExtensionController.setMessageDelegate(
                extension,
                object : WebExtension.MessageDelegate {
                    override fun onConnect(port: WebExtension.Port) {
                        synchronized(this@WebExtensionManager) {
                            sessionPorts[session] = port
                        }
                        runCatching { port.postMessage(buildConfigMessage(session)) }
                    }

                    override fun onMessage(
                        nativeApp: String,
                        msg: Any,
                        sender: WebExtension.MessageSender
                    ): GeckoResult<Any>? {
                        val req = msg as? JSONObject ?: return null
                        return when (req.optString("action")) {
                            "get_config" -> GeckoResult.fromValue(buildConfigMessage(session))
                            else -> null
                        }
                    }
                },
                PORT
            )
        }
    }

    private fun buildConfigMessage(session: GeckoSession?): JSONObject {
        val snapshot = synchronized(this) {
            val dOverride = if (session != null) sessionDarkOverrides[session] else null
            val bOverride = if (session != null) sessionBgPlayOverrides[session] else null
            val zOverride = if (session != null) sessionZoomOverrides[session] else null
            ConfigSnapshot(
                dark = dOverride ?: darkModeEnabled,
                darkOverride = dOverride != null,
                bgPlay = bOverride ?: backgroundPlayEnabled,
                bgOverride = bOverride != null,
                textZoom = zOverride ?: textZoomPercent,
                zoomOverride = zOverride != null
            )
        }
        return JSONObject()
            .put("action", "config_update")
            .put("darkMode", snapshot.dark)
            .put("backgroundPlay", snapshot.bgPlay)
            .put("textZoomPercent", snapshot.textZoom)
            .put("darkSessionOverride", snapshot.darkOverride)
            .put("bgPlaySessionOverride", snapshot.bgOverride)
            .put("textZoomSessionOverride", snapshot.zoomOverride)
    }

    private fun broadcastGlobalConfig() {
        val msg = JSONObject()
            .put("action", "config_update")
            .put("darkMode", darkModeEnabled)
            .put("backgroundPlay", backgroundPlayEnabled)
            .put("textZoomPercent", textZoomPercent)
        backgroundPort?.let { port ->
            if (runCatching { port.postMessage(msg) }.isFailure) {
                backgroundPort = null
            }
        }
        val iterator = sessionPorts.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (runCatching { entry.value.postMessage(msg) }.isFailure) {
                iterator.remove()
            }
        }
    }

    private data class ConfigSnapshot(
        val dark: Boolean,
        val darkOverride: Boolean,
        val bgPlay: Boolean,
        val bgOverride: Boolean,
        val textZoom: Int,
        val zoomOverride: Boolean
    )
}
