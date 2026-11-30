package com.soulbrowser.app

import android.content.Context

enum class SearchEngine(val label: String, val queryPrefix: String) {
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q="),
    GOOGLE("Google", "https://www.google.com/search?q="),
    BRAVE("Brave Search", "https://search.brave.com/search?q="),
    STARTPAGE("Startpage", "https://www.startpage.com/do/search?q="),
    ECOSIA("Ecosia", "https://www.ecosia.org/search?q=");

    companion object {
        fun fromName(raw: String?): SearchEngine =
            entries.firstOrNull { it.name == raw } ?: DUCKDUCKGO
    }
}

data class BrowserSettings(
    val searchEngine: SearchEngine = SearchEngine.DUCKDUCKGO,
    val compactMode: Boolean = false,
    val desktopModeDefault: Boolean = false,
    val blockAudibleAutoplay: Boolean = true,
    val trackingProtection: Boolean = true,
    val reachabilityEnabled: Boolean = false,
    val edgeGesturesEnabled: Boolean = false,
    val dohProvider: DohProvider = DohProvider.SYSTEM,
    val isDarkMode: Boolean = true,
    val homeCoverUri: String? = null,
    val volumeKeyScroll: Boolean = false,
    val userAgentProfile: UserAgentProfile = UserAgentProfile.DEFAULT_MOBILE,
    val textSizePercent: Int = 100,
    val bottomToolbar: Boolean = false,
    val httpsOnlyMode: Boolean = false,
    val backgroundPlayEnabled: Boolean = true
)

object BrowserSettingsStore {
    private const val PREFS = "soul_browser_settings"
    private const val KEY_ENGINE = "search_engine"
    private const val KEY_COMPACT = "compact_mode"
    private const val KEY_DESKTOP = "desktop_mode_default"
    private const val KEY_AUTOPLAY = "block_audible_autoplay"
    private const val KEY_TRACKING = "tracking_protection"
    private const val KEY_REACHABILITY = "reachability_enabled"
    private const val KEY_EDGE_GESTURES = "edge_gestures_enabled"
    private const val KEY_DOH = "doh_provider"
    private const val KEY_DARK_MODE = "is_dark_mode"
    private const val KEY_HOME_COVER_URI = "home_cover_uri"
    private const val KEY_VOL_SCROLL = "volume_key_scroll"
    private const val KEY_UA_PROFILE = "ua_profile"
    private const val KEY_TEXT_ZOOM = "text_size_percent"
    private const val KEY_BOTTOM_TOOLBAR = "bottom_toolbar"
    private const val KEY_HTTPS_ONLY = "https_only_mode"
    private const val KEY_BG_PLAY = "background_play_enabled"

    fun load(context: Context): BrowserSettings {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val uaName = prefs.getString(KEY_UA_PROFILE, null)
        val uaProfile = UserAgentProfile.entries.firstOrNull { it.name == uaName }
            ?: UserAgentProfile.DEFAULT_MOBILE
        return BrowserSettings(
            searchEngine = SearchEngine.fromName(prefs.getString(KEY_ENGINE, null)),
            compactMode = prefs.getBoolean(KEY_COMPACT, false),
            desktopModeDefault = prefs.getBoolean(KEY_DESKTOP, false),
            blockAudibleAutoplay = prefs.getBoolean(KEY_AUTOPLAY, true),
            trackingProtection = prefs.getBoolean(KEY_TRACKING, true),
            reachabilityEnabled = prefs.getBoolean(KEY_REACHABILITY, false),
            edgeGesturesEnabled = prefs.getBoolean(KEY_EDGE_GESTURES, false),
            dohProvider = DohProvider.fromName(prefs.getString(KEY_DOH, null)),
            isDarkMode = prefs.getBoolean(KEY_DARK_MODE, true),
            homeCoverUri = prefs.getString(KEY_HOME_COVER_URI, null),
            volumeKeyScroll = prefs.getBoolean(KEY_VOL_SCROLL, false),
            userAgentProfile = uaProfile,
            textSizePercent = prefs.getInt(KEY_TEXT_ZOOM, 100).coerceIn(75, 175),
            bottomToolbar = prefs.getBoolean(KEY_BOTTOM_TOOLBAR, false),
            httpsOnlyMode = prefs.getBoolean(KEY_HTTPS_ONLY, false),
            backgroundPlayEnabled = prefs.getBoolean(KEY_BG_PLAY, true)
        )
    }

    fun save(context: Context, settings: BrowserSettings) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_ENGINE, settings.searchEngine.name)
            .putBoolean(KEY_COMPACT, settings.compactMode)
            .putBoolean(KEY_DESKTOP, settings.desktopModeDefault)
            .putBoolean(KEY_AUTOPLAY, settings.blockAudibleAutoplay)
            .putBoolean(KEY_TRACKING, settings.trackingProtection)
            .putBoolean(KEY_REACHABILITY, settings.reachabilityEnabled)
            .putBoolean(KEY_EDGE_GESTURES, settings.edgeGesturesEnabled)
            .putString(KEY_DOH, settings.dohProvider.name)
            .putBoolean(KEY_DARK_MODE, settings.isDarkMode)
            .putString(KEY_HOME_COVER_URI, settings.homeCoverUri)
            .putBoolean(KEY_VOL_SCROLL, settings.volumeKeyScroll)
            .putString(KEY_UA_PROFILE, settings.userAgentProfile.name)
            .putInt(KEY_TEXT_ZOOM, settings.textSizePercent.coerceIn(75, 175))
            .putBoolean(KEY_BOTTOM_TOOLBAR, settings.bottomToolbar)
            .putBoolean(KEY_HTTPS_ONLY, settings.httpsOnlyMode)
            .putBoolean(KEY_BG_PLAY, settings.backgroundPlayEnabled)
            .apply()
    }
}
