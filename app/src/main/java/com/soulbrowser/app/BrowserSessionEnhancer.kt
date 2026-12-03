package com.soulbrowser.app

import android.app.Activity
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.BasicSelectionActionDelegate
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.WebRequestError
import org.mozilla.geckoview.WebResponse
import java.net.URI
import java.util.WeakHashMap

class SessionEnhancementHooks(
    var trackingProtection: Boolean = true,
    var onFullScreen: (Boolean) -> Unit = {},
    var onContextMenu: (GeckoSession.ContentDelegate.ContextElement) -> Unit = {},
    var onSecurityChange: (tabId: String, isSecure: Boolean) -> Unit = { _, _ -> },
    var onCloseRequest: (tabId: String) -> Unit = {},
    var onCrashRecover: (tabId: String, session: GeckoSession) -> Unit = { _, _ -> },
    var onExternalScheme: (String) -> Boolean = { false },
    var onHistoryRecord: (tabId: String, url: String, title: String?) -> Unit = { _, _, _ -> },
    var onHistoryTitleUpdate: (tabId: String, url: String, title: String?) -> Unit = { _, _, _ -> },
    var onExtensionInstallRequest: (xpiUrl: String) -> Unit = {},
    var httpsOnlyMode: Boolean = false,
    var referrerSanitizationEnabled: Boolean = true,
    var forceDarkWebContent: Boolean = false,
    var onSanitizedReferrer: (tabId: String, targetUrl: String, safeReferrer: String?) -> Unit = { _, _, _ -> },
    var onSitePolicyApplied: (tabId: String, host: String, policy: SiteShieldPolicy) -> Unit = { _, _, _ -> }
)

internal object SessionNavigationGuard {
    const val HTTPS_LOOP_WINDOW_MS = 8_000L
    private const val MAX_TRACKED_ENTRIES = 32

    fun resolveHttpsUpgrade(
        requestUri: String,
        httpsOnlyMode: Boolean,
        recentUpgrades: MutableMap<String, Long>,
        pendingUpgradeUrl: String? = null,
        hostCooldowns: MutableMap<String, Long> = mutableMapOf(),
        nowMs: Long = System.currentTimeMillis()
    ): String? {
        if (!httpsOnlyMode || !requestUri.startsWith("http://", ignoreCase = true)) {
            return null
        }
        val parsedHost = runCatching { URI(requestUri).host.orEmpty() }.getOrDefault("")
        if (parsedHost.isBlank() || parsedHost.startsWith("[")) {
            return null
        }
        val upgraded = upgradeToHttpsIfEnabled(requestUri, httpsOnly = true)
        if (upgraded == requestUri) {
            return null
        }

        pruneExpired(recentUpgrades, nowMs)
        pruneExpired(hostCooldowns, nowMs)

        val normalizedHost = parsedHost.lowercase().removePrefix("www.")
        val pendingHost = pendingUpgradeUrl
            ?.let { runCatching { URI(it).host.orEmpty().lowercase().removePrefix("www.") }.getOrDefault("") }
            .orEmpty()
        if (pendingHost.isNotEmpty() && pendingHost == normalizedHost) {
            recordTimestamp(hostCooldowns, normalizedHost, nowMs)
            return null
        }

        val lastHostCooldown = hostCooldowns[normalizedHost]
        if (lastHostCooldown != null && (nowMs - lastHostCooldown) < HTTPS_LOOP_WINDOW_MS) {
            return null
        }

        val lastAttempt = recentUpgrades[upgraded]
        if (lastAttempt != null && (nowMs - lastAttempt) < HTTPS_LOOP_WINDOW_MS) {
            return null
        }

        recordTimestamp(recentUpgrades, upgraded, nowMs)
        return upgraded
    }

    fun computeReferrer(
        fromUrl: String?,
        toUrl: String,
        sanitizationEnabled: Boolean
    ): String? {
        if (fromUrl.isNullOrBlank()) return null
        return if (sanitizationEnabled) {
            ReferrerSanitizer.computeSafeReferrer(fromUrl, toUrl)
        } else {
            fromUrl
        }
    }

    private fun pruneExpired(entries: MutableMap<String, Long>, nowMs: Long) {
        val iterator = entries.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (nowMs - entry.value >= HTTPS_LOOP_WINDOW_MS) {
                iterator.remove()
            }
        }
    }

    private fun recordTimestamp(entries: MutableMap<String, Long>, key: String, nowMs: Long) {
        if (entries.size >= MAX_TRACKED_ENTRIES) {
            val oldestKey = entries.minByOrNull { it.value }?.key
            if (oldestKey != null) entries.remove(oldestKey)
        }
        entries[key] = nowMs
    }
}

/**
 * Installs delegate wrappers once per GeckoSession and forwards callbacks to
 * the delegates already installed by BrowserViewModel.
 */
object BrowserSessionEnhancer {
    private val wrappedSessions = WeakHashMap<GeckoSession, Boolean>()
    private val hooksBySession = WeakHashMap<GeckoSession, SessionEnhancementHooks>()
    private val currentUrlBySession = WeakHashMap<GeckoSession, String>()
    private val permissionDelegateBySession = WeakHashMap<GeckoSession, GeckoSession.PermissionDelegate>()
    private val desktopDefaultBySession = WeakHashMap<GeckoSession, Boolean>()
    private val lastDesktopHostBySession = WeakHashMap<GeckoSession, String>()
    private val darkAppliedBySession = WeakHashMap<GeckoSession, Boolean>()
    private val sessionForceDarkOverrideBySession = WeakHashMap<GeckoSession, Boolean>()
    private val lastReferrerBySession = WeakHashMap<GeckoSession, String?>()
    private val pendingHttpsUpgradeBySession = WeakHashMap<GeckoSession, String>()
    private val recentUpgradesBySession = WeakHashMap<GeckoSession, MutableMap<String, Long>>()
    private val hostCooldownsBySession = WeakHashMap<GeckoSession, MutableMap<String, Long>>()

    fun lastReferrerFor(session: GeckoSession?): String? =
        session?.let { lastReferrerBySession[it] }

    @Synchronized
    fun setSessionForceDarkOverride(session: GeckoSession?, enabled: Boolean?) {
        if (session == null) return
        if (enabled == null) {
            sessionForceDarkOverrideBySession.remove(session)
        } else {
            sessionForceDarkOverrideBySession[session] = enabled
            darkAppliedBySession[session] = enabled
            WebExtensionManager.setDarkMode(session, enabled)
        }
    }

    @Synchronized
    fun clearForceDarkOverrides() {
        sessionForceDarkOverrideBySession.clear()
        darkAppliedBySession.clear()
    }

    @Synchronized
    fun attach(
        activity: Activity,
        runtime: GeckoRuntime,
        tabId: String,
        session: GeckoSession,
        permissionDelegate: GeckoSession.PermissionDelegate,
        desktopModeDefault: Boolean,
        hooks: SessionEnhancementHooks,
        trackingProtection: Boolean = true
    ) {
        val appContext = activity.applicationContext ?: activity
        permissionDelegateBySession[session] = permissionDelegate
        val prevDesktopDefault = desktopDefaultBySession[session]
        desktopDefaultBySession[session] = desktopModeDefault
        hooks.trackingProtection = trackingProtection
        hooksBySession[session] = hooks

        val currentHost = currentUrlBySession[session]
            ?.takeIf(::isHttpUrl)
            ?.let(::extractDisplayHost)
            ?.takeIf { it.isNotBlank() }
        val currentPolicy = currentHost?.let { PerSiteShieldStore.load(appContext, it) }
        val effectiveTracking = trackingProtection &&
            (currentPolicy?.trackingProtection != false) &&
            (currentHost == null || !AdblockFilterEngine.isSiteAllowlisted(currentHost))
        session.settings.useTrackingProtection = effectiveTracking

        WebExtensionManager.attachSession(session)

        if (wrappedSessions[session] == true) {
            if (prevDesktopDefault != null && prevDesktopDefault != desktopModeDefault) {
                val desiredDesktop = desktopModeDefault || (currentPolicy?.desktopMode == true)
                BrowserActions.setDesktopMode(session, desiredDesktop, reload = false)
            }
            return
        }

        fun applyPerSitePolicy(
            targetSession: GeckoSession,
            url: String,
            applyDesktopIfHostChanged: Boolean,
            applyDarkMode: Boolean
        ) {
            if (!isHttpUrl(url)) return
            val host = extractDisplayHost(url)
            if (host.isBlank()) return
            val policy = PerSiteShieldStore.load(appContext, host)
            val sessionHooks = hooksBySession[targetSession]
            val globalTracking = sessionHooks?.trackingProtection ?: trackingProtection
            val trackingAllowed = globalTracking &&
                policy.trackingProtection &&
                !AdblockFilterEngine.isSiteAllowlisted(host)
            targetSession.settings.useTrackingProtection = trackingAllowed

            if (applyDesktopIfHostChanged && lastDesktopHostBySession[targetSession] != host) {
                lastDesktopHostBySession[targetSession] = host
                val desiredDesktop = (desktopDefaultBySession[targetSession] == true) || policy.desktopMode
                if (BrowserActions.isDesktopMode(targetSession) != desiredDesktop) {
                    BrowserActions.setDesktopMode(targetSession, desiredDesktop, reload = false)
                }
            }

            if (applyDarkMode) {
                val explicitOverride = sessionForceDarkOverrideBySession[targetSession]
                val desiredDark = explicitOverride
                    ?: ((sessionHooks?.forceDarkWebContent == true) || policy.forceDarkMode)
                if (desiredDark || darkAppliedBySession[targetSession] == true) {
                    darkAppliedBySession[targetSession] = desiredDark
                    WebExtensionManager.setDarkMode(targetSession, desiredDark)
                }
            }

            sessionHooks?.onSitePolicyApplied?.invoke(tabId, host, policy)
        }

        session.permissionDelegate = object : GeckoSession.PermissionDelegate {
            override fun onAndroidPermissionsRequest(
                s: GeckoSession,
                permissions: Array<out String>?,
                callback: GeckoSession.PermissionDelegate.Callback
            ) {
                (permissionDelegateBySession[s] ?: permissionDelegate)
                    .onAndroidPermissionsRequest(s, permissions, callback)
            }

            override fun onContentPermissionRequest(
                s: GeckoSession,
                perm: GeckoSession.PermissionDelegate.ContentPermission
            ): GeckoResult<Int> {
                if (perm.permission == GeckoSession.PermissionDelegate.PERMISSION_AUTOPLAY_AUDIBLE) {
                    val host = extractDisplayHost(perm.uri).ifBlank {
                        currentUrlBySession[s]?.let(::extractDisplayHost).orEmpty()
                    }
                    if (host.isNotBlank() && PerSiteShieldStore.load(appContext, host).allowAutoplay) {
                        return GeckoResult.fromValue(
                            GeckoSession.PermissionDelegate.ContentPermission.VALUE_ALLOW
                        )
                    }
                }
                return (permissionDelegateBySession[s] ?: permissionDelegate)
                    .onContentPermissionRequest(s, perm)
                    ?: GeckoResult.fromValue(GeckoSession.PermissionDelegate.ContentPermission.VALUE_DENY)
            }

            override fun onMediaPermissionRequest(
                s: GeckoSession,
                uri: String,
                video: Array<out GeckoSession.PermissionDelegate.MediaSource>?,
                audio: Array<out GeckoSession.PermissionDelegate.MediaSource>?,
                callback: GeckoSession.PermissionDelegate.MediaCallback
            ) {
                (permissionDelegateBySession[s] ?: permissionDelegate)
                    .onMediaPermissionRequest(s, uri, video, audio, callback)
            }
        }

        session.selectionActionDelegate = BasicSelectionActionDelegate(activity)
        if (desktopModeDefault) BrowserActions.setDesktopMode(session, true, reload = false)

        var lastTitle: String? = null
        val baseContent = session.contentDelegate
        session.contentDelegate = object : GeckoSession.ContentDelegate {

            override fun onTitleChange(s: GeckoSession, title: String?) {
                lastTitle = title
                val currentUrl = currentUrlBySession[s]
                if (!currentUrl.isNullOrBlank() && isHttpUrl(currentUrl)) {
                    hooksBySession[s]?.onHistoryTitleUpdate?.invoke(tabId, currentUrl, title)
                }
                baseContent?.onTitleChange(s, title)
            }

            override fun onExternalResponse(s: GeckoSession, response: WebResponse) {
                baseContent?.onExternalResponse(s, response)
            }

            override fun onFullScreen(s: GeckoSession, fullScreen: Boolean) {
                hooksBySession[s]?.onFullScreen?.invoke(fullScreen)
                baseContent?.onFullScreen(s, fullScreen)
            }

            override fun onContextMenu(
                s: GeckoSession,
                screenX: Int,
                screenY: Int,
                element: GeckoSession.ContentDelegate.ContextElement
            ) {
                hooksBySession[s]?.onContextMenu?.invoke(element)
                baseContent?.onContextMenu(s, screenX, screenY, element)
            }

            override fun onCloseRequest(s: GeckoSession) {
                hooksBySession[s]?.onCloseRequest?.invoke(tabId)
                baseContent?.onCloseRequest(s)
            }

            override fun onCrash(s: GeckoSession) {
                if (ProcessCrashWatchdog.shouldAutoRecover(tabId)) {
                    hooksBySession[s]?.onCrashRecover?.invoke(tabId, s)
                }
                baseContent?.onCrash(s)
            }
        }

        val baseProgress = session.progressDelegate
        session.progressDelegate = object : GeckoSession.ProgressDelegate {
            override fun onPageStart(s: GeckoSession, url: String) {
                currentUrlBySession[s] = url
                applyPerSitePolicy(s, url, applyDesktopIfHostChanged = true, applyDarkMode = false)
                baseProgress?.onPageStart(s, url)
            }

            override fun onPageStop(s: GeckoSession, success: Boolean) {
                if (success) {
                    ProcessCrashWatchdog.reset(tabId)
                    val currentUrl = currentUrlBySession[s]
                    if (!currentUrl.isNullOrBlank() && isHttpsUrl(currentUrl)) {
                        pendingHttpsUpgradeBySession.remove(s)
                    }
                    if (!currentUrl.isNullOrBlank()) {
                        applyPerSitePolicy(s, currentUrl, applyDesktopIfHostChanged = false, applyDarkMode = true)
                    }
                }
                baseProgress?.onPageStop(s, success)
            }

            override fun onProgressChange(s: GeckoSession, progress: Int) {
                baseProgress?.onProgressChange(s, progress)
            }

            override fun onSecurityChange(
                s: GeckoSession,
                securityInfo: GeckoSession.ProgressDelegate.SecurityInformation
            ) {
                hooksBySession[s]?.onSecurityChange?.invoke(tabId, securityInfo.isSecure)
                baseProgress?.onSecurityChange(s, securityInfo)
            }
        }

        val baseNavigation = session.navigationDelegate
        session.navigationDelegate = object : GeckoSession.NavigationDelegate {
            override fun onCanGoBack(s: GeckoSession, canGoBack: Boolean) {
                baseNavigation?.onCanGoBack(s, canGoBack)
            }

            override fun onCanGoForward(s: GeckoSession, canGoForward: Boolean) {
                baseNavigation?.onCanGoForward(s, canGoForward)
            }

            override fun onLocationChange(
                s: GeckoSession,
                url: String?,
                perms: List<GeckoSession.PermissionDelegate.ContentPermission>,
                hasUserGesture: Boolean
            ) {
                if (!url.isNullOrBlank()) {
                    currentUrlBySession[s] = url
                    applyPerSitePolicy(s, url, applyDesktopIfHostChanged = true, applyDarkMode = true)
                }
                baseNavigation?.onLocationChange(s, url, perms, hasUserGesture)
                if (!url.isNullOrBlank() && isHttpUrl(url)) {
                    hooksBySession[s]?.onHistoryRecord?.invoke(tabId, url, lastTitle)
                }
            }

            override fun onNewSession(s: GeckoSession, uri: String): GeckoResult<GeckoSession>? {
                return baseNavigation?.onNewSession(s, uri)
            }

            override fun onLoadRequest(
                s: GeckoSession,
                request: GeckoSession.NavigationDelegate.LoadRequest
            ): GeckoResult<AllowOrDeny> {
                if (isExternalAppUri(request.uri)) {
                    hooksBySession[s]?.onExternalScheme?.invoke(request.uri)
                    return GeckoResult.deny()
                }
                val cleanPath = request.uri.substringBefore('?').substringBefore('#')
                if (cleanPath.endsWith(".xpi", ignoreCase = true) && isHttpUrl(request.uri)) {
                    hooksBySession[s]?.onExtensionInstallRequest?.invoke(request.uri)
                    return GeckoResult.deny()
                }

                val sessionHooks = hooksBySession[s]
                val pageUrl = currentUrlBySession[s]
                val pageHost = pageUrl?.takeIf(::isHttpUrl)?.let(::extractDisplayHost)?.takeIf { it.isNotBlank() }
                val sitePolicyTracking = pageHost?.let { PerSiteShieldStore.load(appContext, it).trackingProtection } ?: true
                val isTrackingOn = (sessionHooks?.trackingProtection ?: trackingProtection) && sitePolicyTracking

                if (isTrackingOn && AdblockFilterEngine.isBlocked(request.uri, pageHost)) {
                    return GeckoResult.deny()
                }

                val safeReferrer = SessionNavigationGuard.computeReferrer(
                    fromUrl = pageUrl,
                    toUrl = request.uri,
                    sanitizationEnabled = sessionHooks?.referrerSanitizationEnabled != false
                )
                lastReferrerBySession[s] = safeReferrer
                sessionHooks?.onSanitizedReferrer?.invoke(tabId, request.uri, safeReferrer)

                val recentUpgrades = recentUpgradesBySession.getOrPut(s) { mutableMapOf() }
                val hostCooldowns = hostCooldownsBySession.getOrPut(s) { mutableMapOf() }
                val upgradedUri = SessionNavigationGuard.resolveHttpsUpgrade(
                    requestUri = request.uri,
                    httpsOnlyMode = sessionHooks?.httpsOnlyMode == true,
                    recentUpgrades = recentUpgrades,
                    pendingUpgradeUrl = pendingHttpsUpgradeBySession[s],
                    hostCooldowns = hostCooldowns
                )
                if (upgradedUri != null) {
                    if (isTrackingOn && AdblockFilterEngine.isBlocked(upgradedUri, pageHost)) {
                        return GeckoResult.deny()
                    }
                    pendingHttpsUpgradeBySession[s] = upgradedUri
                    s.loadUri(upgradedUri)
                    return GeckoResult.deny()
                }

                if (request.uri.startsWith("http://", ignoreCase = true)) {
                    pendingHttpsUpgradeBySession.remove(s)
                }

                return baseNavigation?.onLoadRequest(s, request) ?: GeckoResult.allow()
            }

            override fun onLoadError(
                s: GeckoSession,
                uri: String?,
                error: WebRequestError
            ): GeckoResult<String>? {
                if (uri != null && uri == pendingHttpsUpgradeBySession[s]) {
                    pendingHttpsUpgradeBySession.remove(s)
                }
                return baseNavigation?.onLoadError(s, uri, error)
            }
        }

        wrappedSessions[session] = true
    }
}
