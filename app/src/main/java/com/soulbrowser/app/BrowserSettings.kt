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
    val isDarkMode: Boolean = false,
    val homeCoverUri: String? = null,
    val volumeKeyScroll: Boolean = false,
    val userAgentProfile: UserAgentProfile = UserAgentProfile.DEFAULT_MOBILE,
    val textSizePercent: Int = 100,
    val bottomToolbar: Boolean = false,
    val httpsOnlyMode: Boolean = false,
    val backgroundPlayEnabled: Boolean = true,
    val forceDarkWebContent: Boolean = false,
    val searchSuggestionsEnabled: Boolean = true,
    val omniboxCalculatorEnabled: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val swipeToolbarToSwitchTabs: Boolean = true,
    val referrerSanitizationEnabled: Boolean = true,
    val phishingGuardEnabled: Boolean = true,
    val autoClearPrivateClipboard: Boolean = true,
    val autoWipePrivateOnExit: Boolean = true,
    val askBeforeDownload: Boolean = false,
    val autoArchiveTabsHours: Int = 0,
    val historyRetentionDays: Int = 0,
    val startupMode: String = "resume",
    val readerFontSp: Int = 18,
    val readerThemeName: String = "MATCH_APP",
    val bottomBarOrder: String = "sidebar,back,forward,containers,workspaces,new_tab"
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
    private const val KEY_FORCE_DARK_WEB = "force_dark_web_content"
    private const val KEY_SEARCH_SUGGESTIONS = "search_suggestions_enabled"
    private const val KEY_OMNIBOX_CALC = "omnibox_calculator_enabled"
    private const val KEY_HAPTICS = "haptic_feedback_enabled"
    private const val KEY_SWIPE_TAB_SWITCH = "swipe_toolbar_to_switch_tabs"
    private const val KEY_REFERRER_SANITIZE = "referrer_sanitization_enabled"
    private const val KEY_PHISHING_GUARD = "phishing_guard_enabled"
    private const val KEY_AUTO_CLEAR_CLIPBOARD = "auto_clear_private_clipboard"
    private const val KEY_AUTO_WIPE_PRIVATE = "auto_wipe_private_on_exit"
    private const val KEY_ASK_BEFORE_DOWNLOAD = "ask_before_download"
    private const val KEY_AUTO_ARCHIVE_HOURS = "auto_archive_tabs_hours"
    private const val KEY_HISTORY_RETENTION_DAYS = "history_retention_days"
    private const val KEY_STARTUP_MODE = "startup_mode"
    private const val KEY_READER_FONT_SP = "reader_font_sp"
    private const val KEY_READER_THEME_NAME = "reader_theme_name"
    private const val KEY_BOTTOM_BAR_ORDER = "bottom_bar_order"
    private const val DEFAULT_BOTTOM_BAR_ORDER = "sidebar,back,forward,containers,workspaces,new_tab"

    private val validArchiveHours = setOf(0, 12, 24, 72, 168)
    private val validRetentionDays = setOf(0, 7, 30, 90)
    private val validStartupModes = setOf("resume", "home")
    private val validReaderThemes = setOf("MATCH_APP", "LIGHT", "SEPIA", "DARK")

    private fun normalizeArchiveHours(hours: Int): Int =
        if (hours in validArchiveHours) hours else 0

    private fun normalizeRetentionDays(days: Int): Int =
        if (days in validRetentionDays) days else 0

    private fun normalizeStartupMode(mode: String?): String =
        if (mode in validStartupModes) mode!! else "resume"

    private fun normalizeReaderTheme(theme: String?): String =
        if (theme in validReaderThemes) theme!! else "MATCH_APP"

    private fun normalizeBottomBarOrder(order: String?): String =
        order?.trim()?.takeIf { it.isNotBlank() } ?: DEFAULT_BOTTOM_BAR_ORDER

    fun load(context: Context): BrowserSettings {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val uaName = prefs.getString(KEY_UA_PROFILE, null)
        val uaProfile = UserAgentProfile.entries.firstOrNull { it.name == uaName }
            ?: UserAgentProfile.DEFAULT_MOBILE
        val dohName = prefs.getString(KEY_DOH, null)
        val dohProvider = if (dohName != null) {
            DohProvider.fromName(dohName)
        } else {
            DohStore.load(context)
        }
        return BrowserSettings(
            searchEngine = SearchEngine.fromName(prefs.getString(KEY_ENGINE, null)),
            compactMode = prefs.getBoolean(KEY_COMPACT, false),
            desktopModeDefault = prefs.getBoolean(KEY_DESKTOP, false),
            blockAudibleAutoplay = prefs.getBoolean(KEY_AUTOPLAY, true),
            trackingProtection = prefs.getBoolean(KEY_TRACKING, true),
            reachabilityEnabled = prefs.getBoolean(KEY_REACHABILITY, false),
            edgeGesturesEnabled = prefs.getBoolean(KEY_EDGE_GESTURES, false),
            dohProvider = dohProvider,
            isDarkMode = prefs.getBoolean(KEY_DARK_MODE, false),
            homeCoverUri = prefs.getString(KEY_HOME_COVER_URI, null),
            volumeKeyScroll = prefs.getBoolean(KEY_VOL_SCROLL, false),
            userAgentProfile = uaProfile,
            textSizePercent = prefs.getInt(KEY_TEXT_ZOOM, 100).coerceIn(75, 175),
            bottomToolbar = prefs.getBoolean(KEY_BOTTOM_TOOLBAR, false),
            httpsOnlyMode = prefs.getBoolean(KEY_HTTPS_ONLY, false),
            backgroundPlayEnabled = prefs.getBoolean(KEY_BG_PLAY, true),
            forceDarkWebContent = prefs.getBoolean(KEY_FORCE_DARK_WEB, false),
            searchSuggestionsEnabled = prefs.getBoolean(KEY_SEARCH_SUGGESTIONS, true),
            omniboxCalculatorEnabled = prefs.getBoolean(KEY_OMNIBOX_CALC, true),
            hapticFeedbackEnabled = prefs.getBoolean(KEY_HAPTICS, true),
            swipeToolbarToSwitchTabs = prefs.getBoolean(KEY_SWIPE_TAB_SWITCH, true),
            referrerSanitizationEnabled = prefs.getBoolean(KEY_REFERRER_SANITIZE, true),
            phishingGuardEnabled = prefs.getBoolean(KEY_PHISHING_GUARD, true),
            autoClearPrivateClipboard = prefs.getBoolean(KEY_AUTO_CLEAR_CLIPBOARD, true),
            autoWipePrivateOnExit = prefs.getBoolean(KEY_AUTO_WIPE_PRIVATE, true),
            askBeforeDownload = prefs.getBoolean(KEY_ASK_BEFORE_DOWNLOAD, false),
            autoArchiveTabsHours = normalizeArchiveHours(prefs.getInt(KEY_AUTO_ARCHIVE_HOURS, 0)),
            historyRetentionDays = normalizeRetentionDays(prefs.getInt(KEY_HISTORY_RETENTION_DAYS, 0)),
            startupMode = normalizeStartupMode(prefs.getString(KEY_STARTUP_MODE, "resume")),
            readerFontSp = prefs.getInt(KEY_READER_FONT_SP, 18).coerceIn(13, 26),
            readerThemeName = normalizeReaderTheme(prefs.getString(KEY_READER_THEME_NAME, "MATCH_APP")),
            bottomBarOrder = normalizeBottomBarOrder(prefs.getString(KEY_BOTTOM_BAR_ORDER, DEFAULT_BOTTOM_BAR_ORDER))
        )
    }

    fun save(context: Context, settings: BrowserSettings) {
        DohStore.save(context, settings.dohProvider)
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
            .putBoolean(KEY_FORCE_DARK_WEB, settings.forceDarkWebContent)
            .putBoolean(KEY_SEARCH_SUGGESTIONS, settings.searchSuggestionsEnabled)
            .putBoolean(KEY_OMNIBOX_CALC, settings.omniboxCalculatorEnabled)
            .putBoolean(KEY_HAPTICS, settings.hapticFeedbackEnabled)
            .putBoolean(KEY_SWIPE_TAB_SWITCH, settings.swipeToolbarToSwitchTabs)
            .putBoolean(KEY_REFERRER_SANITIZE, settings.referrerSanitizationEnabled)
            .putBoolean(KEY_PHISHING_GUARD, settings.phishingGuardEnabled)
            .putBoolean(KEY_AUTO_CLEAR_CLIPBOARD, settings.autoClearPrivateClipboard)
            .putBoolean(KEY_AUTO_WIPE_PRIVATE, settings.autoWipePrivateOnExit)
            .putBoolean(KEY_ASK_BEFORE_DOWNLOAD, settings.askBeforeDownload)
            .putInt(KEY_AUTO_ARCHIVE_HOURS, normalizeArchiveHours(settings.autoArchiveTabsHours))
            .putInt(KEY_HISTORY_RETENTION_DAYS, normalizeRetentionDays(settings.historyRetentionDays))
            .putString(KEY_STARTUP_MODE, normalizeStartupMode(settings.startupMode))
            .putInt(KEY_READER_FONT_SP, settings.readerFontSp.coerceIn(13, 26))
            .putString(KEY_READER_THEME_NAME, normalizeReaderTheme(settings.readerThemeName))
            .putString(KEY_BOTTOM_BAR_ORDER, normalizeBottomBarOrder(settings.bottomBarOrder))
            .apply()
    }
}
