package com.soulbrowser.app

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Workspaces
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.roundToInt

private enum class SettingsSection(val title: String) {
    ROOT("Settings"),
    HOME_STARTUP("Home & Startup"),
    SEARCH_BANGS("Search & Bangs"),
    APPEARANCE("Appearance & Theme"),
    TOOLBAR_GESTURES("Toolbar & Gestures"),
    TABS_WORKSPACES("Tabs & Workspaces"),
    PRIVACY_ADBLOCK_DOH("Privacy, Adblock & DoH"),
    DOWNLOADS_MEDIA("Downloads & Media"),
    PERMISSIONS_DATA("Site Permissions & Data"),
    ABOUT("About Ether Browser")
}

private data class SearchableSetting(
    val section: SettingsSection,
    val title: String,
    val keywords: String,
    val summary: (BrowserSettings) -> String
)

private val SETTINGS_SEARCH_INDEX = listOf(
    SearchableSetting(
        SettingsSection.HOME_STARTUP,
        "Startup mode",
        "launch resume tabs home screen start",
        { if (it.startupMode == "home") "Open Home on launch" else "Resume last tabs" }
    ),
    SearchableSetting(
        SettingsSection.HOME_STARTUP,
        "Home screen wallpaper",
        "cover photo background image reset",
        { if (it.homeCoverUri != null) "Custom wallpaper" else "Default wallpaper" }
    ),
    SearchableSetting(
        SettingsSection.HOME_STARTUP,
        "Default browser",
        "android default app browser",
        { "Open Android default apps settings" }
    ),
    SearchableSetting(
        SettingsSection.SEARCH_BANGS,
        "Default search engine",
        "duckduckgo google brave startpage ecosia",
        { it.searchEngine.label }
    ),
    SearchableSetting(
        SettingsSection.SEARCH_BANGS,
        "Search suggestions",
        "omnibox autocomplete query suggestions",
        { if (it.searchSuggestionsEnabled) "Enabled" else "Disabled" }
    ),
    SearchableSetting(
        SettingsSection.SEARCH_BANGS,
        "Omnibox calculator",
        "math evaluate expression address bar",
        { if (it.omniboxCalculatorEnabled) "Enabled" else "Disabled" }
    ),
    SearchableSetting(
        SettingsSection.SEARCH_BANGS,
        "Custom search bangs",
        "!g !ddg !yt !gh custom bang shortcut",
        { "Add or remove !<keyword> bangs" }
    ),
    SearchableSetting(
        SettingsSection.APPEARANCE,
        "App theme (Dark / Light)",
        "dark cosmic purple light zen palette",
        { if (it.isDarkMode) "Dark Cosmic Purple" else "Light Zen" }
    ),
    SearchableSetting(
        SettingsSection.APPEARANCE,
        "Force dark web content",
        "dark mode pages invert websites",
        { if (it.forceDarkWebContent) "Enabled" else "Disabled" }
    ),
    SearchableSetting(
        SettingsSection.APPEARANCE,
        "Page text zoom",
        "font size scale percentage slider",
        { "${it.textSizePercent}%" }
    ),
    SearchableSetting(
        SettingsSection.APPEARANCE,
        "Reader mode defaults",
        "reader font size theme sepia light dark",
        { "${it.readerThemeName.lowercase(Locale.US)} · ${it.readerFontSp}sp" }
    ),
    SearchableSetting(
        SettingsSection.TOOLBAR_GESTURES,
        "Address bar position",
        "top bottom toolbar firefox thumb",
        { if (it.bottomToolbar) "Bottom address bar" else "Top address bar" }
    ),
    SearchableSetting(
        SettingsSection.TOOLBAR_GESTURES,
        "Zen compact mode",
        "slimmer toolbar height compact",
        { if (it.compactMode) "Enabled" else "Disabled" }
    ),
    SearchableSetting(
        SettingsSection.TOOLBAR_GESTURES,
        "Swipe toolbar to switch tabs",
        "drag gesture omnibox tab switch",
        { if (it.swipeToolbarToSwitchTabs) "Enabled" else "Disabled" }
    ),
    SearchableSetting(
        SettingsSection.TOOLBAR_GESTURES,
        "Edge swipe navigation",
        "back forward gesture screen edge",
        { if (it.edgeGesturesEnabled) "Enabled" else "Disabled" }
    ),
    SearchableSetting(
        SettingsSection.TOOLBAR_GESTURES,
        "One-handed reachability",
        "pull down reachability thumb",
        { if (it.reachabilityEnabled) "Enabled" else "Disabled" }
    ),
    SearchableSetting(
        SettingsSection.TOOLBAR_GESTURES,
        "Volume keys scroll page",
        "hardware volume button scroll",
        { if (it.volumeKeyScroll) "Enabled" else "Disabled" }
    ),
    SearchableSetting(
        SettingsSection.TOOLBAR_GESTURES,
        "Haptic feedback",
        "vibration tactile feedback",
        { if (it.hapticFeedbackEnabled) "Enabled" else "Disabled" }
    ),
    SearchableSetting(
        SettingsSection.TABS_WORKSPACES,
        "Desktop mode by default",
        "desktop site viewport user agent",
        { if (it.desktopModeDefault) "Enabled" else "Disabled" }
    ),
    SearchableSetting(
        SettingsSection.TABS_WORKSPACES,
        "User-Agent profile",
        "spoof identity chrome firefox safari",
        { it.userAgentProfile.label }
    ),
    SearchableSetting(
        SettingsSection.TABS_WORKSPACES,
        "Auto-archive inactive tabs",
        "hibernate sleep stale tabs hours",
        { formatArchiveHours(it.autoArchiveTabsHours) }
    ),
    SearchableSetting(
        SettingsSection.TABS_WORKSPACES,
        "Workspaces & Containers",
        "spaces profiles isolated cookies",
        { "Manage workspaces and containers" }
    ),
    SearchableSetting(
        SettingsSection.PRIVACY_ADBLOCK_DOH,
        "Tracking & ad protection",
        "adblock trackers cryptominers shield",
        { if (it.trackingProtection) "Enabled" else "Disabled" }
    ),
    SearchableSetting(
        SettingsSection.PRIVACY_ADBLOCK_DOH,
        "HTTPS-Only Mode",
        "upgrade http links ssl security",
        { if (it.httpsOnlyMode) "Enabled" else "Disabled" }
    ),
    SearchableSetting(
        SettingsSection.PRIVACY_ADBLOCK_DOH,
        "Phishing & URL guard",
        "punycode warning suspicious links",
        { if (it.phishingGuardEnabled) "Enabled" else "Disabled" }
    ),
    SearchableSetting(
        SettingsSection.PRIVACY_ADBLOCK_DOH,
        "Referrer sanitization",
        "strip referrer cross-site privacy",
        { if (it.referrerSanitizationEnabled) "Enabled" else "Disabled" }
    ),
    SearchableSetting(
        SettingsSection.PRIVACY_ADBLOCK_DOH,
        "Auto-clear private clipboard",
        "clipboard wipe 60s private tab",
        { if (it.autoClearPrivateClipboard) "Enabled" else "Disabled" }
    ),
    SearchableSetting(
        SettingsSection.PRIVACY_ADBLOCK_DOH,
        "Auto-wipe private tabs on screen off",
        "private screen off lock wipe",
        { if (it.autoWipePrivateOnExit) "Enabled" else "Disabled" }
    ),
    SearchableSetting(
        SettingsSection.PRIVACY_ADBLOCK_DOH,
        "Private Space App PIN",
        "pin lock password private space container biometric",
        { "Set, change, or clear 4–8 digit app PIN" }
    ),
    SearchableSetting(
        SettingsSection.PRIVACY_ADBLOCK_DOH,
        "Adblock custom rules & hosts import",
        "block domain hosts file list filter",
        { "${AdblockFilterEngine.ruleCount()} active rules" }
    ),
    SearchableSetting(
        SettingsSection.PRIVACY_ADBLOCK_DOH,
        "DNS over HTTPS (DoH)",
        "secure dns cloudflare quad9 adguard mullvad",
        { it.dohProvider.label }
    ),
    SearchableSetting(
        SettingsSection.DOWNLOADS_MEDIA,
        "Background media play",
        "youtube audio video screen off background",
        { if (it.backgroundPlayEnabled) "Enabled" else "Disabled" }
    ),
    SearchableSetting(
        SettingsSection.DOWNLOADS_MEDIA,
        "Block audible autoplay",
        "mute stop autoplay audio",
        { if (it.blockAudibleAutoplay) "Blocked" else "Allowed" }
    ),
    SearchableSetting(
        SettingsSection.DOWNLOADS_MEDIA,
        "Ask before downloading",
        "confirm save location file download",
        { if (it.askBeforeDownload) "Ask every time" else "Download directly" }
    ),
    SearchableSetting(
        SettingsSection.DOWNLOADS_MEDIA,
        "Downloads & offline pages",
        "saved files archive snapshots",
        { "Open downloads or offline pages" }
    ),
    SearchableSetting(
        SettingsSection.PERMISSIONS_DATA,
        "Site permissions",
        "camera microphone location notifications revoke",
        { "Manage site permissions" }
    ),
    SearchableSetting(
        SettingsSection.PERMISSIONS_DATA,
        "History retention",
        "auto delete cleanup purge history days",
        { formatRetentionDays(it.historyRetentionDays) }
    ),
    SearchableSetting(
        SettingsSection.PERMISSIONS_DATA,
        "Bookmarks HTML import / export",
        "netscape html backup clipboard bookmarks",
        { "Import or export Netscape HTML" }
    ),
    SearchableSetting(
        SettingsSection.PERMISSIONS_DATA,
        "Clear browsing data",
        "delete history cache cookies tabs",
        { "Clear history, cache, cookies & tabs" }
    ),
    SearchableSetting(
        SettingsSection.ABOUT,
        "About Ether Browser & diagnostics",
        "version geckoview soul_pro extensions copy diagnostics",
        { "Version, engine & diagnostic summary" }
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserSettingsSheet(
    settings: BrowserSettings,
    onUpdate: (BrowserSettings) -> Unit,
    onDismiss: () -> Unit,
    customSearchEngines: List<CustomSearchEngine> = emptyList(),
    onSaveCustomSearchEngines: ((List<CustomSearchEngine>) -> Unit)? = null,
    onOpenCustomSearch: () -> Unit = {},
    onChangeHomeCover: () -> Unit = {},
    onResetHomeCover: () -> Unit = { onUpdate(settings.copy(homeCoverUri = null)) },
    onOpenPermissions: () -> Unit = {},
    onOpenClearData: () -> Unit = {},
    onOpenDownloads: () -> Unit = {},
    onOpenOfflinePages: () -> Unit = {},
    onOpenWorkspaces: () -> Unit = {},
    onOpenContainers: () -> Unit = {},
    onOpenExtensions: () -> Unit = {},
    onImportBookmarksHtml: (() -> Unit)? = null,
    onExportBookmarksHtml: (() -> Unit)? = null,
    onPurgeHistoryNow: ((Int) -> Unit)? = null,
    permissionCount: Int = 0,
    downloadCount: Int = 0,
    offlineCount: Int = 0,
    bookmarkCount: Int = 0,
    extensionCount: Int = 0,
    workspacesCount: Int = 1,
    containersCount: Int = 1,
    activeWorkspaceName: String = "",
    activeContainerName: String = ""
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeSection by remember { mutableStateOf(SettingsSection.ROOT) }
    var searchQuery by remember { mutableStateOf("") }

    var fallbackEngines by remember { mutableStateOf(CustomSearchEngineStore.load(context)) }
    val activeEngines = if (onSaveCustomSearchEngines != null) customSearchEngines else fallbackEngines
    val saveEngines: (List<CustomSearchEngine>) -> Unit = { updated ->
        if (onSaveCustomSearchEngines != null) {
            onSaveCustomSearchEngines(updated)
        } else {
            fallbackEngines = updated
            CustomSearchEngineStore.save(context, updated)
        }
    }

    var adblockRules by remember { mutableStateOf<List<String>>(emptyList()) }
    var hasAppLockPin by remember { mutableStateOf(AppLockPinStore.hasPin(context)) }
    var showAppLockPinDialog by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        AdblockFilterEngine.init(context)
        adblockRules = AdblockFilterEngine.getCustomRules()
    }

    if (activeSection != SettingsSection.ROOT) {
        BackHandler { activeSection = SettingsSection.ROOT }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SoulColors.Panel,
        contentColor = SoulColors.Text,
        dragHandle = {
            Box(
                Modifier
                    .padding(vertical = 10.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(SoulColors.Border)
            )
        }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp)
        ) {
            // Sheet Top Bar
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (activeSection != SettingsSection.ROOT) {
                    IconButton(
                        onClick = { activeSection = SettingsSection.ROOT },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = SoulColors.Text
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                } else {
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(SoulColors.Lavender.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = null,
                            tint = SoulColors.Lavender,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        activeSection.title,
                        color = SoulColors.Text,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (activeSection == SettingsSection.ROOT) {
                        Text(
                            "Ether Browser · All preferences",
                            color = SoulColors.Muted,
                            fontSize = 11.5.sp
                        )
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Done", color = SoulColors.Lavender, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(12.dp))

            if (activeSection == SettingsSection.ROOT) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search settings (e.g. DoH, zoom, adblock, swipe)...") },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, tint = SoulColors.Muted)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear search", tint = SoulColors.Muted)
                            }
                        }
                    },
                    singleLine = true,
                    colors = soulTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
            }

            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (activeSection) {
                    SettingsSection.ROOT -> {
                        if (searchQuery.isNotBlank()) {
                            val q = searchQuery.trim().lowercase(Locale.US)
                            val matches = SETTINGS_SEARCH_INDEX.filter { item ->
                                item.title.lowercase(Locale.US).contains(q) ||
                                    item.keywords.lowercase(Locale.US).contains(q) ||
                                    item.section.title.lowercase(Locale.US).contains(q)
                            }
                            if (matches.isEmpty()) {
                                Surface(
                                    color = SoulColors.Panel2,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, SoulColors.Border),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "No settings match \"$searchQuery\".",
                                        color = SoulColors.Muted,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(18.dp)
                                    )
                                }
                            } else {
                                Text(
                                    "${matches.size} MATCHING SETTING(S)",
                                    color = SoulColors.Lavender,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                matches.forEach { item ->
                                    Surface(
                                        onClick = { activeSection = item.section },
                                        color = SoulColors.Panel2,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, SoulColors.Border)
                                    ) {
                                        Row(
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    item.title,
                                                    color = SoulColors.Text,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    "${item.section.title} · ${item.summary(settings)}",
                                                    color = SoulColors.Muted,
                                                    fontSize = 11.5.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Icon(
                                                Icons.AutoMirrored.Filled.ArrowForward,
                                                contentDescription = null,
                                                tint = SoulColors.Muted,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            SettingsCategoryCard(
                                icon = Icons.Default.Home,
                                accent = SoulColors.Lavender,
                                title = "Home & Startup",
                                subtitle = "${if (settings.startupMode == "home") "Open Home on launch" else "Resume last tabs"} · ${if (settings.homeCoverUri != null) "Custom wallpaper" else "Default wallpaper"}"
                            ) { activeSection = SettingsSection.HOME_STARTUP }

                            SettingsCategoryCard(
                                icon = Icons.Default.Search,
                                accent = SoulColors.Mint,
                                title = "Search & Bangs",
                                subtitle = "${settings.searchEngine.label} · ${activeEngines.size} custom bang(s)"
                            ) { activeSection = SettingsSection.SEARCH_BANGS }

                            SettingsCategoryCard(
                                icon = if (settings.isDarkMode) Icons.Default.DarkMode else Icons.Default.LightMode,
                                accent = SoulColors.NeonPurple,
                                title = "Appearance & Theme",
                                subtitle = "${if (settings.isDarkMode) "Dark Cosmic Purple" else "Light Zen"} · Zoom ${settings.textSizePercent}%${if (settings.forceDarkWebContent) " · Force dark" else ""}"
                            ) { activeSection = SettingsSection.APPEARANCE }

                            SettingsCategoryCard(
                                icon = Icons.Default.Tune,
                                accent = SoulColors.Amber,
                                title = "Toolbar & Gestures",
                                subtitle = "${if (settings.bottomToolbar) "Bottom bar" else "Top bar"}${if (settings.compactMode) " · Compact" else ""} · ${if (settings.edgeGesturesEnabled) "Edge swipe ON" else "Standard gestures"}"
                            ) { activeSection = SettingsSection.TOOLBAR_GESTURES }

                            SettingsCategoryCard(
                                icon = Icons.Default.Workspaces,
                                accent = SoulColors.Lavender,
                                title = "Tabs & Workspaces",
                                subtitle = "${settings.userAgentProfile.label} · Auto-archive: ${formatArchiveHours(settings.autoArchiveTabsHours)}"
                            ) { activeSection = SettingsSection.TABS_WORKSPACES }

                            SettingsCategoryCard(
                                icon = Icons.Default.Shield,
                                accent = SoulColors.Mint,
                                title = "Privacy, Adblock & DoH",
                                subtitle = "${if (settings.trackingProtection) "Shields ON" else "Shields OFF"} · ${settings.dohProvider.label}${if (settings.httpsOnlyMode) " · HTTPS-Only" else ""}"
                            ) { activeSection = SettingsSection.PRIVACY_ADBLOCK_DOH }

                            SettingsCategoryCard(
                                icon = Icons.Default.Download,
                                accent = SoulColors.Lavender,
                                title = "Downloads & Background Media",
                                subtitle = "Bg play ${if (settings.backgroundPlayEnabled) "ON" else "OFF"} · Autoplay ${if (settings.blockAudibleAutoplay) "blocked" else "allowed"}"
                            ) { activeSection = SettingsSection.DOWNLOADS_MEDIA }

                            SettingsCategoryCard(
                                icon = Icons.Default.Security,
                                accent = SoulColors.Rose,
                                title = "Site Permissions & Data",
                                subtitle = "$permissionCount permission(s) · Retention: ${formatRetentionDays(settings.historyRetentionDays)}"
                            ) { activeSection = SettingsSection.PERMISSIONS_DATA }

                            SettingsCategoryCard(
                                icon = Icons.Default.Public,
                                accent = SoulColors.Muted,
                                title = "About Ether Browser",
                                subtitle = "GeckoView 150 · $extensionCount add-on(s) · Diagnostics"
                            ) { activeSection = SettingsSection.ABOUT }
                        }
                    }

                    SettingsSection.HOME_STARTUP -> {
                        SettingsSectionLabel("STARTUP BEHAVIOR")
                        SettingsGroupCard {
                            SettingsRadioRow(
                                title = "Resume last tabs",
                                subtitle = "Reopen your previous tabs and active workspace on launch",
                                selected = settings.startupMode != "home"
                            ) { onUpdate(settings.copy(startupMode = "resume")) }
                            GroupDivider()
                            SettingsRadioRow(
                                title = "Open Zen Home screen",
                                subtitle = "Start on the Home panel with search and speed dials",
                                selected = settings.startupMode == "home"
                            ) { onUpdate(settings.copy(startupMode = "home")) }
                        }

                        SettingsSectionLabel("HOME WALLPAPER")
                        SettingsGroupCard {
                            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                Text(
                                    if (settings.homeCoverUri != null) "Custom cover photo active" else "Using default scenic wallpaper",
                                    color = SoulColors.Text,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Customize the backdrop on your Zen Home panel.",
                                    color = SoulColors.Muted,
                                    fontSize = 11.5.sp
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { onDismiss(); onChangeHomeCover() },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SoulColors.Lavender,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(11.dp)
                                    ) {
                                        Text("Choose Photo", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onResetHomeCover()
                                            Toast.makeText(context, "Wallpaper reset to default", Toast.LENGTH_SHORT).show()
                                        },
                                        enabled = settings.homeCoverUri != null,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(11.dp)
                                    ) {
                                        Text("Reset Default", color = SoulColors.Text, fontSize = 12.5.sp)
                                    }
                                }
                            }
                        }

                        SettingsSectionLabel("SYSTEM")
                        SettingsGroupCard {
                            SettingsActionRow(
                                icon = Icons.Default.Public,
                                accent = SoulColors.Lavender,
                                title = "Set Ether as default browser",
                                subtitle = "Open Android default apps settings"
                            ) {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                }.onFailure {
                                    Toast.makeText(context, "Open system Settings > Apps > Default apps", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }

                    SettingsSection.SEARCH_BANGS -> {
                        SettingsSectionLabel("DEFAULT SEARCH ENGINE")
                        SettingsGroupCard {
                            SearchEngine.entries.forEachIndexed { idx, engine ->
                                if (idx > 0) GroupDivider()
                                SettingsRadioRow(
                                    title = engine.label,
                                    subtitle = engine.queryPrefix.substringBefore("?"),
                                    selected = settings.searchEngine == engine
                                ) { onUpdate(settings.copy(searchEngine = engine)) }
                            }
                        }

                        SettingsSectionLabel("OMNIBOX INTELLIGENCE")
                        SettingsGroupCard {
                            SettingsSwitchRow(
                                title = "Search suggestions",
                                subtitle = "Show live query completions as you type in the address bar",
                                checked = settings.searchSuggestionsEnabled
                            ) { onUpdate(settings.copy(searchSuggestionsEnabled = it)) }
                            GroupDivider()
                            SettingsSwitchRow(
                                title = "Omnibox calculator",
                                subtitle = "Evaluate math expressions inline (e.g. 125 * 8)",
                                checked = settings.omniboxCalculatorEnabled
                            ) { onUpdate(settings.copy(omniboxCalculatorEnabled = it)) }
                        }

                        SettingsSectionLabel("CUSTOM SEARCH BANGS")
                        var bangName by remember { mutableStateOf("") }
                        var bangKeyword by remember { mutableStateOf("") }
                        var bangTemplate by remember { mutableStateOf("https://search.brave.com/search?q=%s") }
                        var bangError by remember { mutableStateOf<String?>(null) }

                        SettingsGroupCard {
                            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                Text(
                                    "Type !<keyword> <query> in the address bar.",
                                    color = SoulColors.Muted,
                                    fontSize = 11.5.sp
                                )
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = bangName,
                                    onValueChange = { bangName = it; bangError = null },
                                    label = { Text("Engine name") },
                                    placeholder = { Text("e.g. Brave Search") },
                                    singleLine = true,
                                    colors = soulTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = bangKeyword,
                                    onValueChange = { bangKeyword = it; bangError = null },
                                    label = { Text("Bang keyword (without !)") },
                                    placeholder = { Text("e.g. b") },
                                    singleLine = true,
                                    colors = soulTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = bangTemplate,
                                    onValueChange = { bangTemplate = it; bangError = null },
                                    label = { Text("URL template (%s)") },
                                    singleLine = true,
                                    colors = soulTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (bangError != null) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(bangError!!, color = SoulColors.Rose, fontSize = 11.sp)
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            val cleanName = bangName.trim()
                                            val kw = bangKeyword.trim().removePrefix("!").lowercase(Locale.US)
                                            val tpl = bangTemplate.trim()
                                            when {
                                                cleanName.isBlank() -> bangError = "Enter an engine name."
                                                kw.isBlank() || kw.any(Char::isWhitespace) -> bangError = "Enter a valid single-word keyword."
                                                "%s" !in tpl || !isHttpUrl(tpl.replace("%s", "test")) ->
                                                    bangError = "Template must be a valid http(s) URL containing %s."
                                                else -> {
                                                    saveEngines(
                                                        activeEngines.filterNot { it.keyword.equals(kw, ignoreCase = true) } +
                                                            CustomSearchEngine(cleanName, kw, tpl)
                                                    )
                                                    bangName = ""
                                                    bangKeyword = ""
                                                    bangError = null
                                                    Toast.makeText(context, "Saved !$kw bang", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SoulColors.Lavender,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(11.dp)
                                    ) {
                                        Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Add Bang", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    OutlinedButton(
                                        onClick = { onDismiss(); onOpenCustomSearch() },
                                        shape = RoundedCornerShape(11.dp)
                                    ) {
                                        Text("Full Sheet", color = SoulColors.Text, fontSize = 12.sp)
                                    }
                                }

                                if (activeEngines.isNotEmpty()) {
                                    Spacer(Modifier.height(10.dp))
                                    GroupDivider()
                                    Spacer(Modifier.height(6.dp))
                                    activeEngines.forEach { engine ->
                                        Row(
                                            Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "!${engine.keyword}",
                                                color = SoulColors.Lavender,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Column(Modifier.weight(1f)) {
                                                Text(engine.name, color = SoulColors.Text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                                Text(
                                                    engine.urlTemplate,
                                                    color = SoulColors.Muted,
                                                    fontSize = 10.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            IconButton(
                                                onClick = { saveEngines(activeEngines.filterNot { it.keyword == engine.keyword }) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(Icons.Default.Close, "Remove", tint = SoulColors.Rose, modifier = Modifier.size(15.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        SettingsSectionLabel("BUILT-IN BANGS REFERENCE")
                        SettingsGroupCard {
                            Text(
                                "!g Google · !ddg DuckDuckGo · !yt YouTube · !w Wikipedia · !gh GitHub · !r Reddit · !so StackOverflow · !maps Maps · !tr Translate · !npm · !pypi · !arch",
                                color = SoulColors.Muted,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }

                    SettingsSection.APPEARANCE -> {
                        SettingsSectionLabel("THEME PALETTE")
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ThemePreviewCard(
                                title = "Dark Cosmic Purple",
                                subtitle = "Deep twilight ink",
                                bgPreview = SoulColors.DarkInk,
                                panelPreview = SoulColors.DarkPanel2,
                                accentPreview = Color(0xFFA855F7),
                                textPreview = SoulColors.DarkText,
                                selected = settings.isDarkMode,
                                modifier = Modifier.weight(1f)
                            ) { onUpdate(settings.copy(isDarkMode = true)) }

                            ThemePreviewCard(
                                title = "Light Zen",
                                subtitle = "Crisp daylight paper",
                                bgPreview = SoulColors.LightInk,
                                panelPreview = SoulColors.LightPanel2,
                                accentPreview = Color(0xFF6D28D9),
                                textPreview = SoulColors.LightText,
                                selected = !settings.isDarkMode,
                                modifier = Modifier.weight(1f)
                            ) { onUpdate(settings.copy(isDarkMode = false)) }
                        }

                        SettingsSectionLabel("WEB CONTENT")
                        SettingsGroupCard {
                            SettingsSwitchRow(
                                title = "Force dark web content",
                                subtitle = "Apply dark contrast styling to bright websites",
                                checked = settings.forceDarkWebContent
                            ) { onUpdate(settings.copy(forceDarkWebContent = it)) }
                        }

                        SettingsSectionLabel("PAGE TEXT ZOOM (75%–175%)")
                        SettingsGroupCard {
                            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Default text scale",
                                        color = SoulColors.Text,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        color = SoulColors.Lavender.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            "${settings.textSizePercent}%",
                                            color = SoulColors.Lavender,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    if (settings.textSizePercent != 100) {
                                        Spacer(Modifier.width(6.dp))
                                        TextButton(
                                            onClick = { onUpdate(settings.copy(textSizePercent = 100)) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                            modifier = Modifier.height(28.dp)
                                        ) {
                                            Text("Reset", color = SoulColors.Mint, fontSize = 11.5.sp)
                                        }
                                    }
                                }
                                Slider(
                                    value = settings.textSizePercent.toFloat(),
                                    onValueChange = { raw ->
                                        val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(75, 175)
                                        if (snapped != settings.textSizePercent) {
                                            onUpdate(settings.copy(textSizePercent = snapped))
                                        }
                                    },
                                    valueRange = 75f..175f,
                                    steps = 19,
                                    colors = SliderDefaults.colors(
                                        thumbColor = SoulColors.Lavender,
                                        activeTrackColor = SoulColors.Lavender,
                                        inactiveTrackColor = SoulColors.Border
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Surface(
                                    color = SoulColors.Panel,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, SoulColors.Border),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "Sample web paragraph preview at ${settings.textSizePercent}% scale.",
                                        color = SoulColors.TextSub,
                                        fontSize = (13.5f * settings.textSizePercent / 100f).sp,
                                        lineHeight = (19f * settings.textSizePercent / 100f).sp,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }

                        SettingsSectionLabel("READER MODE DEFAULTS")
                        SettingsGroupCard {
                            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                Text("Default reader theme", color = SoulColors.Text, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                                Spacer(Modifier.height(8.dp))
                                val themes = listOf(
                                    "MATCH_APP" to "Match App",
                                    "LIGHT" to "Light",
                                    "SEPIA" to "Sepia",
                                    "DARK" to "Dark"
                                )
                                Row(
                                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    themes.forEach { (key, label) ->
                                        OptionChip(
                                            label = label,
                                            selected = settings.readerThemeName == key
                                        ) { onUpdate(settings.copy(readerThemeName = key)) }
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                Row(
                                    Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text("Default reader font size", color = SoulColors.Text, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                                        Text("Applies when opening Reader mode", color = SoulColors.Muted, fontSize = 11.sp)
                                    }
                                    Row(
                                        Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(SoulColors.Panel)
                                            .border(1.dp, SoulColors.Border, RoundedCornerShape(10.dp)),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(
                                            onClick = {
                                                onUpdate(settings.copy(readerFontSp = (settings.readerFontSp - 1).coerceIn(13, 26)))
                                            },
                                            enabled = settings.readerFontSp > 13,
                                            modifier = Modifier.height(34.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp)
                                        ) {
                                            Text("A-", color = SoulColors.Text, fontWeight = FontWeight.Bold)
                                        }
                                        Text(
                                            "${settings.readerFontSp}sp",
                                            color = SoulColors.Lavender,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp)
                                        )
                                        TextButton(
                                            onClick = {
                                                onUpdate(settings.copy(readerFontSp = (settings.readerFontSp + 1).coerceIn(13, 26)))
                                            },
                                            enabled = settings.readerFontSp < 26,
                                            modifier = Modifier.height(34.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp)
                                        ) {
                                            Text("A+", color = SoulColors.Text, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SettingsSection.TOOLBAR_GESTURES -> {
                        SettingsSectionLabel("TOOLBAR POSITION")
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ToolbarPositionCard(
                                title = "Top Address Bar",
                                subtitle = "Classic top omnibox",
                                isBottomBar = false,
                                selected = !settings.bottomToolbar,
                                modifier = Modifier.weight(1f)
                            ) { onUpdate(settings.copy(bottomToolbar = false)) }

                            ToolbarPositionCard(
                                title = "Bottom Address Bar",
                                subtitle = "Thumb-friendly reach",
                                isBottomBar = true,
                                selected = settings.bottomToolbar,
                                modifier = Modifier.weight(1f)
                            ) { onUpdate(settings.copy(bottomToolbar = true)) }
                        }

                        SettingsSectionLabel("LAYOUT & GESTURES")
                        SettingsGroupCard {
                            SettingsSwitchRow(
                                title = "Zen compact mode",
                                subtitle = "Slimmer top and bottom browser toolbars",
                                checked = settings.compactMode
                            ) { onUpdate(settings.copy(compactMode = it)) }
                            GroupDivider()
                            SettingsSwitchRow(
                                title = "Swipe toolbar to switch tabs",
                                subtitle = "Drag horizontally on the address bar to change tabs",
                                checked = settings.swipeToolbarToSwitchTabs
                            ) { onUpdate(settings.copy(swipeToolbarToSwitchTabs = it)) }
                            GroupDivider()
                            SettingsSwitchRow(
                                title = "Edge swipe navigation",
                                subtitle = "Swipe inward from screen edges to go back or forward",
                                checked = settings.edgeGesturesEnabled
                            ) { onUpdate(settings.copy(edgeGesturesEnabled = it)) }
                            GroupDivider()
                            SettingsSwitchRow(
                                title = "One-handed reachability mode",
                                subtitle = "Pulls web content lower for easier top-area tapping",
                                checked = settings.reachabilityEnabled
                            ) { onUpdate(settings.copy(reachabilityEnabled = it)) }
                            GroupDivider()
                            SettingsSwitchRow(
                                title = "Volume keys scroll page",
                                subtitle = "Use hardware volume up/down to scroll articles",
                                checked = settings.volumeKeyScroll
                            ) { onUpdate(settings.copy(volumeKeyScroll = it)) }
                            GroupDivider()
                            SettingsSwitchRow(
                                title = "Haptic feedback",
                                subtitle = "Tactile pulse on tab gestures and actions",
                                checked = settings.hapticFeedbackEnabled
                            ) { onUpdate(settings.copy(hapticFeedbackEnabled = it)) }
                        }
                    }

                    SettingsSection.TABS_WORKSPACES -> {
                        SettingsSectionLabel("PAGE IDENTITY & LAYOUT")
                        SettingsGroupCard {
                            SettingsSwitchRow(
                                title = "Desktop mode by default",
                                subtitle = "Open new tabs requesting desktop websites",
                                checked = settings.desktopModeDefault
                            ) { onUpdate(settings.copy(desktopModeDefault = it)) }
                        }

                        SettingsSectionLabel("DEFAULT USER-AGENT PROFILE")
                        SettingsGroupCard {
                            UserAgentProfile.entries.forEachIndexed { idx, profile ->
                                if (idx > 0) GroupDivider()
                                SettingsRadioRow(
                                    title = profile.label,
                                    subtitle = profile.overrideString ?: "Native GeckoView mobile user-agent",
                                    selected = settings.userAgentProfile == profile
                                ) { onUpdate(settings.copy(userAgentProfile = profile)) }
                            }
                        }

                        SettingsSectionLabel("AUTO-ARCHIVE INACTIVE TABS")
                        SettingsGroupCard {
                            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                Text(
                                    "Hibernate non-pinned tabs after inactivity to save memory.",
                                    color = SoulColors.Muted,
                                    fontSize = 11.5.sp
                                )
                                Spacer(Modifier.height(8.dp))
                                val archiveOptions = listOf(
                                    0 to "Off",
                                    12 to "12h",
                                    24 to "24h",
                                    72 to "72h",
                                    168 to "7 days"
                                )
                                Row(
                                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    archiveOptions.forEach { (hours, label) ->
                                        OptionChip(
                                            label = label,
                                            selected = settings.autoArchiveTabsHours == hours
                                        ) { onUpdate(settings.copy(autoArchiveTabsHours = hours)) }
                                    }
                                }
                            }
                        }

                        SettingsSectionLabel("SPACES & CONTAINERS")
                        SettingsGroupCard {
                            SettingsActionRow(
                                icon = Icons.Default.Workspaces,
                                accent = SoulColors.Lavender,
                                title = "Workspaces",
                                subtitle = if (activeWorkspaceName.isNotBlank()) {
                                    "Active: $activeWorkspaceName ($workspacesCount total)"
                                } else {
                                    "$workspacesCount workspace(s)"
                                }
                            ) { onDismiss(); onOpenWorkspaces() }
                            GroupDivider()
                            SettingsActionRow(
                                icon = Icons.Default.Layers,
                                accent = SoulColors.Mint,
                                title = "Containers",
                                subtitle = if (activeContainerName.isNotBlank()) {
                                    "Active: $activeContainerName ($containersCount total)"
                                } else {
                                    "$containersCount container(s)"
                                }
                            ) { onDismiss(); onOpenContainers() }
                            GroupDivider()
                            PrivateSpacePinRow(hasPin = hasAppLockPin) { showAppLockPinDialog = true }
                        }
                    }

                    SettingsSection.PRIVACY_ADBLOCK_DOH -> {
                        SettingsSectionLabel("TRACKING & CONNECTION SHIELDS")
                        SettingsGroupCard {
                            SettingsSwitchRow(
                                title = "Tracking & ad protection",
                                subtitle = "Block trackers, cryptominers, and ad networks",
                                checked = settings.trackingProtection
                            ) { onUpdate(settings.copy(trackingProtection = it)) }
                            GroupDivider()
                            SettingsSwitchRow(
                                title = "HTTPS-Only Mode",
                                subtitle = "Automatically upgrade HTTP requests and links to HTTPS",
                                checked = settings.httpsOnlyMode
                            ) { onUpdate(settings.copy(httpsOnlyMode = it)) }
                            GroupDivider()
                            SettingsSwitchRow(
                                title = "Phishing & suspicious URL guard",
                                subtitle = "Warn before opening punycode or credentialed links",
                                checked = settings.phishingGuardEnabled
                            ) { onUpdate(settings.copy(phishingGuardEnabled = it)) }
                            GroupDivider()
                            SettingsSwitchRow(
                                title = "Sanitize cross-site referrers",
                                subtitle = "Strip full paths from Referer headers across domains",
                                checked = settings.referrerSanitizationEnabled
                            ) { onUpdate(settings.copy(referrerSanitizationEnabled = it)) }
                        }

                        SettingsSectionLabel("PRIVATE BROWSING PROTECTIONS")
                        SettingsGroupCard {
                            SettingsSwitchRow(
                                title = "Auto-clear private clipboard",
                                subtitle = "Clear URLs copied from private tabs after 60 seconds",
                                checked = settings.autoClearPrivateClipboard
                            ) { onUpdate(settings.copy(autoClearPrivateClipboard = it)) }
                            GroupDivider()
                            SettingsSwitchRow(
                                title = "Auto-wipe private tabs on screen off",
                                subtitle = "Close all private tabs automatically when screen locks",
                                checked = settings.autoWipePrivateOnExit
                            ) { onUpdate(settings.copy(autoWipePrivateOnExit = it)) }
                            GroupDivider()
                            PrivateSpacePinRow(hasPin = hasAppLockPin) { showAppLockPinDialog = true }
                        }

                        SettingsSectionLabel("ADBLOCK CUSTOM RULES & HOSTS IMPORT")
                        var newRuleDomain by remember { mutableStateOf("") }
                        var hostsImportText by remember { mutableStateOf("") }
                        var showHostsImporter by remember { mutableStateOf(false) }

                        SettingsGroupCard {
                            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MiniStatBadge("Blocked", "${AdblockFilterEngine.totalBlocked()}", SoulColors.Mint, Modifier.weight(1f))
                                    MiniStatBadge("Rules", "${AdblockFilterEngine.ruleCount()}", SoulColors.Lavender, Modifier.weight(1f))
                                    MiniStatBadge("Custom", "${adblockRules.size}", SoulColors.Amber, Modifier.weight(1f))
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = newRuleDomain,
                                        onValueChange = { newRuleDomain = it },
                                        label = { Text("Block domain or ||rule^") },
                                        placeholder = { Text("ads.example.com") },
                                        singleLine = true,
                                        colors = soulTextFieldColors(),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = {
                                            val before = AdblockFilterEngine.getCustomRules().size
                                            val normalized = newRuleDomain.trim().lowercase(Locale.US)
                                                .removePrefix("||").substringBefore('^').substringBefore('/')
                                            AdblockFilterEngine.addCustomRule(newRuleDomain)
                                            adblockRules = AdblockFilterEngine.getCustomRules()
                                            if (adblockRules.size > before || normalized in adblockRules) {
                                                newRuleDomain = ""
                                                Toast.makeText(context, "Custom block rule added", Toast.LENGTH_SHORT).show()
                                            } else {
                                                Toast.makeText(context, "Enter a valid domain (e.g. ads.site.com)", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SoulColors.Lavender,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(11.dp)
                                    ) {
                                        Text("Add", fontWeight = FontWeight.SemiBold)
                                    }
                                }

                                if (adblockRules.isNotEmpty()) {
                                    Spacer(Modifier.height(10.dp))
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "CUSTOM BLOCKED DOMAINS (${adblockRules.size})",
                                            color = SoulColors.Muted,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        TextButton(
                                            onClick = {
                                                AdblockFilterEngine.clearCustomRules()
                                                adblockRules = AdblockFilterEngine.getCustomRules()
                                            },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                            modifier = Modifier.height(26.dp)
                                        ) {
                                            Text("Clear all", color = SoulColors.Rose, fontSize = 11.sp)
                                        }
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        adblockRules.forEach { domain ->
                                            Row(
                                                Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(SoulColors.Panel)
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    domain,
                                                    color = SoulColors.Text,
                                                    fontSize = 12.5.sp,
                                                    modifier = Modifier.weight(1f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                IconButton(
                                                    onClick = {
                                                        AdblockFilterEngine.removeCustomRule(domain)
                                                        adblockRules = AdblockFilterEngine.getCustomRules()
                                                    },
                                                    modifier = Modifier.size(24.dp)
                                                ) {
                                                    Icon(Icons.Default.Close, "Remove rule", tint = SoulColors.Rose, modifier = Modifier.size(15.dp))
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = { showHostsImporter = !showHostsImporter },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(11.dp)
                                ) {
                                    Text(
                                        if (showHostsImporter) "Hide Hosts Importer" else "Import Hosts / Domain List",
                                        color = SoulColors.Text,
                                        fontSize = 12.sp
                                    )
                                }

                                if (showHostsImporter) {
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = hostsImportText,
                                        onValueChange = { hostsImportText = it },
                                        label = { Text("Paste hosts entries") },
                                        placeholder = { Text("0.0.0.0 ads.example.com\n0.0.0.0 tracker.example.org") },
                                        minLines = 3,
                                        maxLines = 5,
                                        colors = soulTextFieldColors(),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Button(
                                        onClick = {
                                            val added = AdblockFilterEngine.importHostsList(hostsImportText)
                                            adblockRules = AdblockFilterEngine.getCustomRules()
                                            if (added > 0) {
                                                hostsImportText = ""
                                                Toast.makeText(context, "Imported $added host rule(s)", Toast.LENGTH_SHORT).show()
                                            } else {
                                                Toast.makeText(context, "No valid new domains found", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        enabled = hostsImportText.isNotBlank(),
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SoulColors.Mint,
                                            contentColor = Color.Black
                                        ),
                                        shape = RoundedCornerShape(11.dp)
                                    ) {
                                        Text("Import Hosts Rules", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        SettingsSectionLabel("DNS OVER HTTPS (DOH)")
                        SettingsGroupCard {
                            Text(
                                "Saves your preferred DoH resolver profile. For system-level encrypted DNS today, enable Private DNS in Android Network Settings.",
                                color = SoulColors.Muted,
                                fontSize = 11.5.sp,
                                lineHeight = 15.5.sp,
                                modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 4.dp)
                            )
                            DohProvider.entries.forEachIndexed { idx, provider ->
                                if (idx > 0) GroupDivider()
                                SettingsRadioRow(
                                    title = provider.label,
                                    subtitle = if (provider.endpoint.isNotBlank()) {
                                        "${provider.summary}\n${provider.endpoint}"
                                    } else {
                                        provider.summary
                                    },
                                    selected = settings.dohProvider == provider
                                ) { onUpdate(settings.copy(dohProvider = provider)) }
                            }
                        }
                    }

                    SettingsSection.DOWNLOADS_MEDIA -> {
                        SettingsSectionLabel("MEDIA PLAYBACK")
                        SettingsGroupCard {
                            SettingsSwitchRow(
                                title = "Background media play",
                                subtitle = "Keep YouTube, audio & videos playing when backgrounded or screen off",
                                checked = settings.backgroundPlayEnabled
                            ) { onUpdate(settings.copy(backgroundPlayEnabled = it)) }
                            GroupDivider()
                            SettingsSwitchRow(
                                title = "Block audible autoplay",
                                subtitle = "Prevent sites from automatically playing audio",
                                checked = settings.blockAudibleAutoplay
                            ) { onUpdate(settings.copy(blockAudibleAutoplay = it)) }
                        }

                        SettingsSectionLabel("DOWNLOAD BEHAVIOR")
                        SettingsGroupCard {
                            SettingsSwitchRow(
                                title = "Ask before downloading",
                                subtitle = "Prompt for save location or confirmation before downloading files",
                                checked = settings.askBeforeDownload
                            ) { onUpdate(settings.copy(askBeforeDownload = it)) }
                        }

                        SettingsSectionLabel("FILES & ARCHIVES")
                        SettingsGroupCard {
                            SettingsActionRow(
                                icon = Icons.Default.Download,
                                accent = SoulColors.Lavender,
                                title = "Downloads Manager",
                                subtitle = "$downloadCount downloaded file(s)"
                            ) { onDismiss(); onOpenDownloads() }
                            GroupDivider()
                            SettingsActionRow(
                                icon = Icons.Default.FolderOpen,
                                accent = SoulColors.Mint,
                                title = "Offline Saved Pages",
                                subtitle = "$offlineCount archived page(s)"
                            ) { onDismiss(); onOpenOfflinePages() }
                        }
                    }

                    SettingsSection.PERMISSIONS_DATA -> {
                        SettingsSectionLabel("SITE PERMISSIONS")
                        SettingsGroupCard {
                            SettingsActionRow(
                                icon = Icons.Default.Security,
                                accent = SoulColors.Lavender,
                                title = "Manage Site Permissions",
                                subtitle = "$permissionCount saved site permission rule(s)"
                            ) { onDismiss(); onOpenPermissions() }
                        }

                        SettingsSectionLabel("HISTORY RETENTION")
                        SettingsGroupCard {
                            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                Text(
                                    "Automatically prune browsing history older than:",
                                    color = SoulColors.Muted,
                                    fontSize = 11.5.sp
                                )
                                Spacer(Modifier.height(8.dp))
                                val retentionOptions = listOf(
                                    0 to "Forever",
                                    7 to "7 days",
                                    30 to "30 days",
                                    90 to "90 days"
                                )
                                Row(
                                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    retentionOptions.forEach { (days, label) ->
                                        OptionChip(
                                            label = label,
                                            selected = settings.historyRetentionDays == days
                                        ) { onUpdate(settings.copy(historyRetentionDays = days)) }
                                    }
                                }
                                if (settings.historyRetentionDays > 0) {
                                    Spacer(Modifier.height(10.dp))
                                    OutlinedButton(
                                        onClick = {
                                            if (onPurgeHistoryNow != null) {
                                                onPurgeHistoryNow(settings.historyRetentionDays)
                                            } else {
                                                HistoryCleanupPolicy.purgeOlderThanDays(context, settings.historyRetentionDays)
                                            }
                                            Toast.makeText(
                                                context,
                                                "Purged history older than ${settings.historyRetentionDays} days",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.History, null, tint = SoulColors.Amber, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            "Purge entries older than ${settings.historyRetentionDays} days now",
                                            color = SoulColors.Text,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }

                        SettingsSectionLabel("BOOKMARKS HTML PORTABILITY")
                        SettingsGroupCard {
                            SettingsActionRow(
                                icon = Icons.Default.Bookmark,
                                accent = SoulColors.Lavender,
                                title = "Import Bookmarks (Netscape HTML)",
                                subtitle = "Reads Netscape bookmark HTML from clipboard"
                            ) {
                                if (onImportBookmarksHtml != null) {
                                    onImportBookmarksHtml()
                                } else {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clipText = clipboard.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString().orEmpty()
                                    val imported = BookmarkHtmlPort.importNetscapeHtml(clipText)
                                    if (imported.isNotEmpty()) {
                                        val existing = SoulStore.loadBookmarks(context)
                                        val existingUrls = existing.map { it.url }.toSet()
                                        val fresh = imported.filterNot { it.url in existingUrls }
                                        SoulStore.saveBookmarks(context, existing + fresh)
                                        Toast.makeText(context, "Imported ${fresh.size} bookmark(s)", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "Copy Netscape bookmark HTML first", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                            GroupDivider()
                            SettingsActionRow(
                                icon = Icons.Default.Bookmark,
                                accent = SoulColors.Mint,
                                title = "Export Bookmarks (Netscape HTML)",
                                subtitle = "$bookmarkCount bookmark(s) · Copies HTML to clipboard"
                            ) {
                                if (onExportBookmarksHtml != null) {
                                    onExportBookmarksHtml()
                                } else {
                                    val all = SoulStore.loadBookmarks(context)
                                    if (all.isEmpty()) {
                                        Toast.makeText(context, "No bookmarks to export", Toast.LENGTH_SHORT).show()
                                    } else {
                                        val html = BookmarkHtmlPort.exportNetscapeHtml(all)
                                        BrowserActions.copyToClipboard(context, html, "Soul Bookmarks HTML")
                                    }
                                }
                            }
                        }

                        SettingsSectionLabel("DATA CLEANUP")
                        SettingsGroupCard {
                            SettingsActionRow(
                                icon = Icons.Default.DeleteSweep,
                                accent = SoulColors.Rose,
                                title = "Clear Browsing Data",
                                subtitle = "Selectively clear history, cache, cookies & open tabs"
                            ) { onDismiss(); onOpenClearData() }
                        }
                    }

                    SettingsSection.ABOUT -> {
                        val appVersionText = remember(context) {
                            runCatching {
                                val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
                                val verName = pInfo.versionName ?: "0.7.0"
                                val verCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                    pInfo.longVersionCode
                                } else {
                                    @Suppress("DEPRECATION")
                                    pInfo.versionCode.toLong()
                                }
                                "$verName ($verCode)"
                            }.getOrDefault("0.7.0 (7)")
                        }
                        val abiLabel = remember { Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a" }

                        SettingsGroupCard {
                            Row(
                                Modifier.fillMaxWidth().padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_ethar_logo),
                                    contentDescription = "Ether Browser",
                                    tint = Color.Unspecified,
                                    modifier = Modifier.size(46.dp)
                                )
                                Spacer(Modifier.width(14.dp))
                                Column {
                                    Text("Ether Browser", color = SoulColors.Text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                    Text("Browse better. Live calmer.", color = SoulColors.Muted, fontSize = 12.sp)
                                    Spacer(Modifier.height(2.dp))
                                    Text("Version $appVersionText", color = SoulColors.Lavender, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        SettingsSectionLabel("DIAGNOSTIC SUMMARY")
                        SettingsGroupCard {
                            Column(
                                Modifier.fillMaxWidth().padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DiagnosticLine("Engine", "Mozilla GeckoView 150 ($abiLabel)")
                                DiagnosticLine("Android SDK", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                                DiagnosticLine("Built-in Add-on", "soul-pro@soulbrowser.app")
                                DiagnosticLine("Theme", if (settings.isDarkMode) "Dark Cosmic Purple" else "Light Zen")
                                DiagnosticLine("Text Zoom", "${settings.textSizePercent}%")
                                DiagnosticLine("Tracking Shield", if (settings.trackingProtection) "ON (${AdblockFilterEngine.ruleCount()} rules)" else "OFF")
                                DiagnosticLine("HTTPS-Only", if (settings.httpsOnlyMode) "ON" else "OFF")
                                DiagnosticLine("Secure DNS", settings.dohProvider.label)
                                DiagnosticLine("User-Agent", settings.userAgentProfile.label)
                            }
                        }

                        SettingsGroupCard {
                            SettingsActionRow(
                                icon = Icons.Default.Extension,
                                accent = SoulColors.NeonPurple,
                                title = "Extensions & Add-ons",
                                subtitle = "$extensionCount external extension(s) installed"
                            ) { onDismiss(); onOpenExtensions() }
                            GroupDivider()
                            SettingsActionRow(
                                icon = Icons.Default.Check,
                                accent = SoulColors.Mint,
                                title = "Copy Diagnostic Summary",
                                subtitle = "Copy version, engine, and security configuration"
                            ) {
                                val summary = buildString {
                                    appendLine("Ether Browser $appVersionText")
                                    appendLine("Engine: Mozilla GeckoView 150 ($abiLabel)")
                                    appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                                    appendLine("Theme: ${if (settings.isDarkMode) "Dark Cosmic Purple" else "Light Zen"} | Zoom: ${settings.textSizePercent}%")
                                    appendLine("Tracking Shield: ${if (settings.trackingProtection) "ON" else "OFF"} (${AdblockFilterEngine.ruleCount()} rules, ${AdblockFilterEngine.totalBlocked()} blocked)")
                                    appendLine("HTTPS-Only: ${if (settings.httpsOnlyMode) "ON" else "OFF"} | DoH: ${settings.dohProvider.label}")
                                    appendLine("User-Agent: ${settings.userAgentProfile.label}")
                                }
                                BrowserActions.copyToClipboard(context, summary, "Ether Diagnostics")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAppLockPinDialog) {
        AppLockPinSetupDialog(
            hasExistingPin = hasAppLockPin,
            onSavePin = { pin ->
                AppLockPinStore.setPin(context, pin)
                hasAppLockPin = AppLockPinStore.hasPin(context)
                Toast.makeText(context, "Private Space App PIN saved", Toast.LENGTH_SHORT).show()
            },
            onClearPin = {
                AppLockPinStore.clearPin(context)
                hasAppLockPin = AppLockPinStore.hasPin(context)
                Toast.makeText(context, "Private Space App PIN cleared", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showAppLockPinDialog = false }
        )
    }
}

@Composable
private fun soulTextFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = SoulColors.Text,
    unfocusedTextColor = SoulColors.Text,
    cursorColor = SoulColors.Lavender,
    focusedBorderColor = SoulColors.Lavender,
    unfocusedBorderColor = SoulColors.Border,
    focusedLabelColor = SoulColors.Lavender,
    unfocusedLabelColor = SoulColors.Muted,
    focusedPlaceholderColor = SoulColors.Muted,
    unfocusedPlaceholderColor = SoulColors.Muted
)

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text,
        color = SoulColors.Lavender,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
    )
}

@Composable
private fun SettingsGroupCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        color = SoulColors.Panel2,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, SoulColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
private fun GroupDivider() {
    HorizontalDivider(thickness = 1.dp, color = SoulColors.Border.copy(alpha = 0.65f))
}

@Composable
private fun SettingsCategoryCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = SoulColors.Panel2,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, SoulColors.Border)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(21.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    color = SoulColors.Text,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    color = SoulColors.Muted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(6.dp))
            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = SoulColors.Muted,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, color = SoulColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, color = SoulColors.Muted, fontSize = 11.5.sp, lineHeight = 15.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsRadioRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Spacer(Modifier.width(6.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = SoulColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            if (subtitle.isNotBlank()) {
                Text(subtitle, color = SoulColors.Muted, fontSize = 11.sp, lineHeight = 14.sp)
            }
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = SoulColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = SoulColors.Muted, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(
            Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = SoulColors.Muted,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun PrivateSpacePinRow(
    hasPin: Boolean,
    onClick: () -> Unit
) {
    SettingsActionRow(
        icon = Icons.Default.Lock,
        accent = SoulColors.Rose,
        title = "Private Space App PIN",
        subtitle = if (hasPin) "PIN set · Change or clear" else "Not set · Set 4–8 digit PIN",
        onClick = onClick
    )
}

@Composable
private fun OptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (selected) SoulColors.Lavender.copy(alpha = 0.2f) else SoulColors.Panel,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (selected) SoulColors.Lavender else SoulColors.Border)
    ) {
        Text(
            label,
            color = if (selected) SoulColors.Text else SoulColors.Muted,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun ThemePreviewCard(
    title: String,
    subtitle: String,
    bgPreview: Color,
    panelPreview: Color,
    accentPreview: Color,
    textPreview: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = SoulColors.Panel2,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) SoulColors.Lavender else SoulColors.Border),
        modifier = modifier
    ) {
        Column(Modifier.padding(12.dp)) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bgPreview)
                    .border(1.dp, SoulColors.Border.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    .padding(8.dp)
            ) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(panelPreview)
                    ) {
                        Box(
                            Modifier
                                .width(28.dp)
                                .height(6.dp)
                                .align(Alignment.CenterStart)
                                .padding(start = 6.dp)
                                .clip(CircleShape)
                                .background(accentPreview)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            Modifier.weight(1f).height(24.dp).clip(RoundedCornerShape(6.dp)).background(panelPreview),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Aa", color = textPreview, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(Modifier.weight(1f).height(24.dp).clip(RoundedCornerShape(6.dp)).background(accentPreview.copy(alpha = 0.28f)))
                    }
                }
                if (selected) {
                    Box(
                        Modifier
                            .size(20.dp)
                            .align(Alignment.TopEnd)
                            .clip(CircleShape)
                            .background(SoulColors.Lavender),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(13.dp))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(title, color = SoulColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = SoulColors.Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ToolbarPositionCard(
    title: String,
    subtitle: String,
    isBottomBar: Boolean,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = SoulColors.Panel2,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) SoulColors.Lavender else SoulColors.Border),
        modifier = modifier
    ) {
        Column(Modifier.padding(12.dp)) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(SoulColors.Ink)
                    .border(1.dp, SoulColors.Border, RoundedCornerShape(10.dp))
                    .padding(8.dp)
            ) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                    if (!isBottomBar) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(16.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(SoulColors.Lavender.copy(alpha = 0.35f))
                                .border(1.dp, SoulColors.Lavender, RoundedCornerShape(8.dp))
                        )
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(SoulColors.Panel)
                        )
                    } else {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(SoulColors.Panel)
                        )
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(16.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(SoulColors.Lavender.copy(alpha = 0.35f))
                                .border(1.dp, SoulColors.Lavender, RoundedCornerShape(8.dp))
                        )
                    }
                }
                if (selected) {
                    Box(
                        Modifier
                            .size(20.dp)
                            .align(Alignment.TopEnd)
                            .clip(CircleShape)
                            .background(SoulColors.Lavender),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(13.dp))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(title, color = SoulColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = SoulColors.Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun MiniStatBadge(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(SoulColors.Panel)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(value, color = accent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text(label, color = SoulColors.Muted, fontSize = 10.5.sp)
    }
}

@Composable
private fun DiagnosticLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = SoulColors.Muted, fontSize = 12.sp, modifier = Modifier.width(105.dp))
        Text(
            value,
            color = SoulColors.Text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

private fun formatArchiveHours(hours: Int): String = when (hours) {
    12 -> "After 12 hours"
    24 -> "After 24 hours"
    72 -> "After 3 days"
    168 -> "After 7 days"
    else -> "Off"
}

private fun formatRetentionDays(days: Int): String = when (days) {
    7 -> "7 days"
    30 -> "30 days"
    90 -> "90 days"
    else -> "Forever"
}
