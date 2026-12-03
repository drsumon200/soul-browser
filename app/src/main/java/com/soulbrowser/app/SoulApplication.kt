package com.soulbrowser.app

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Process
import android.util.Log
import org.mozilla.geckoview.ContentBlocking
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings

object GeckoRuntimeProvider {
    @Volatile
    private var instance: GeckoRuntime? = null

    @Synchronized
    fun get(context: Context): GeckoRuntime {
        return instance ?: run {
            val appContext = context.applicationContext
            val isDebuggable =
                (appContext.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
            val savedSettings = runCatching { BrowserSettingsStore.load(appContext) }.getOrNull()
            val colorScheme = if (savedSettings?.isDarkMode == true) {
                GeckoRuntimeSettings.COLOR_SCHEME_DARK
            } else {
                GeckoRuntimeSettings.COLOR_SCHEME_LIGHT
            }

            val settingsBuilder = GeckoRuntimeSettings.Builder()
                .preferredColorScheme(colorScheme)
                .aboutConfigEnabled(isDebuggable)
                .remoteDebuggingEnabled(isDebuggable)

            runCatching {
                val contentBlocking = ContentBlocking.Settings.Builder()
                    .antiTracking(
                        ContentBlocking.AntiTracking.DEFAULT or
                            ContentBlocking.AntiTracking.CRYPTOMINING or
                            ContentBlocking.AntiTracking.FINGERPRINTING
                    )
                    .cookieBehavior(
                        ContentBlocking.CookieBehavior.ACCEPT_NON_TRACKERS
                    )
                    .cookiePurging(false)
                    .bounceTrackingProtectionMode(
                        ContentBlocking.BounceTrackingProtectionMode
                            .BOUNCE_TRACKING_PROTECTION_MODE_DISABLED
                    )
                    .build()
                settingsBuilder.contentBlocking(contentBlocking)
            }

            GeckoRuntime.create(appContext, settingsBuilder.build()).also { instance = it }
        }
    }
}

class SoulApplication : Application() {
    companion object {
        private const val CRASH_PREFS = "soul_crash_diagnostics"
        private const val KEY_LAST_CRASH_LOG = "last_crash_log"
        private const val MAX_CRASH_LOG_CHARS = 8000

        fun saveCrashLog(context: Context, logText: String, synchronous: Boolean = false) {
            runCatching {
                val clean = logText.trim().take(MAX_CRASH_LOG_CHARS)
                if (clean.isEmpty()) return
                val editor = context.applicationContext
                    .getSharedPreferences(CRASH_PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_LAST_CRASH_LOG, clean)
                if (synchronous) editor.commit() else editor.apply()
            }
        }

        fun loadCrashLog(context: Context): String? = runCatching {
            context.applicationContext
                .getSharedPreferences(CRASH_PREFS, Context.MODE_PRIVATE)
                .getString(KEY_LAST_CRASH_LOG, null)
                ?.takeIf { it.isNotBlank() }
        }.getOrNull()

        fun clearCrashLog(context: Context) {
            runCatching {
                context.applicationContext
                    .getSharedPreferences(CRASH_PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .remove(KEY_LAST_CRASH_LOG)
                    .apply()
            }
        }
    }

    @Volatile
    var geckoRuntime: GeckoRuntime? = null
        private set

    @Volatile
    var runtimeInitError: Throwable? = null
        private set

    fun requireRuntime(): GeckoRuntime =
        geckoRuntime ?: GeckoRuntimeProvider.get(this).also {
            geckoRuntime = it
            runtimeInitError = null
        }

    override fun onCreate() {
        super.onCreate()
        if (!isMainProcess()) {
            return
        }

        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            Log.e("SoulBrowser", "Uncaught exception in thread ${thread.name}", throwable)
            val trace = runCatching { Log.getStackTraceString(throwable) }
                .getOrElse { "${throwable.javaClass.name}: ${throwable.message}" }
            val report = "Thread: ${thread.name}\n$trace"
            saveCrashLog(this, report, synchronous = true)
            defaultHandler?.uncaughtException(thread, throwable)
        }

        runCatching { AdblockFilterEngine.init(this) }
        val savedSettings = runCatching { BrowserSettingsStore.load(this) }.getOrNull()
        if (savedSettings != null) {
            runCatching {
                WebExtensionManager.setGlobalDarkMode(savedSettings.forceDarkWebContent)
                WebExtensionManager.setBackgroundPlay(savedSettings.backgroundPlayEnabled)
                WebExtensionManager.setGlobalTextZoom(savedSettings.textSizePercent)
            }
        }

        try {
            val runtime = GeckoRuntimeProvider.get(this)
            geckoRuntime = runtime
            runtimeInitError = null
            runCatching {
                WebExtensionManager.ensureInstalled(runtime)
            }
        } catch (t: Throwable) {
            runtimeInitError = t
            Log.e("SoulBrowser", "Critical failure initializing GeckoRuntime", t)
            saveCrashLog(
                this,
                "GeckoRuntime init failure:\n${Log.getStackTraceString(t)}",
                synchronous = true
            )
        }
    }

    private fun isMainProcess(): Boolean {
        val pid = Process.myPid()
        val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return true
        val processes = am.runningAppProcesses ?: return true
        for (info in processes) {
            if (info.pid == pid) {
                return info.processName == packageName
            }
        }
        return true
    }
}
