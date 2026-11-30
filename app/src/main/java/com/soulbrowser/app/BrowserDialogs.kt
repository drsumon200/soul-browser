package com.soulbrowser.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val DialogPanel get() = SoulColors.Panel
private val DialogPanel2 get() = SoulColors.Panel2
private val DialogBorder get() = SoulColors.Border
private val DialogAccent get() = SoulColors.Lavender
private val DialogMuted get() = SoulColors.Muted
private val DialogText get() = SoulColors.Text

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserMoreMenuDialog(
    isDarkMode: Boolean = true,
    onToggleDarkMode: () -> Unit = {},
    isDesktopMode: Boolean,
    isCompactMode: Boolean,
    hasActivePage: Boolean,
    isBookmarked: Boolean = false,
    canGoForward: Boolean = false,
    isLoading: Boolean = false,
    isSplitScreen: Boolean = false,
    currentUrl: String = "",
    activeWorkspaceName: String = "",
    activeContainerName: String = "",
    activeContainerColor: Long = 0xFFA855F7,
    userAgentLabel: String = "Soul Mobile",
    tabCount: Int = 1,
    bookmarkCount: Int = 0,
    downloadCount: Int = 0,
    unreadReadingCount: Int = 0,
    trackersBlockedCount: Int = 0,
    offlineCount: Int = 0,
    extensionCount: Int = 0,
    onOpenZenSidebar: () -> Unit = {},
    onNewTab: () -> Unit = {},
    onNewPrivateTab: () -> Unit = {},
    onOpenTabs: () -> Unit = {},
    onGoForward: () -> Unit = {},
    onToggleBookmark: () -> Unit = {},
    onReloadOrStop: () -> Unit = {},
    onSaveToReadingList: () -> Unit = {},
    onTranslatePage: () -> Unit = {},
    onTakeScreenshot: () -> Unit = {},
    onReadAloud: () -> Unit = {},
    onOpenOfflinePages: () -> Unit = {},
    onOpenUserAgent: () -> Unit = {},
    onOpenCustomSearch: () -> Unit = {},
    onOpenClearData: () -> Unit = {},
    onToggleDesktopMode: () -> Unit,
    onToggleCompactMode: () -> Unit,
    onFindInPage: () -> Unit,
    onShare: () -> Unit,
    onCopyUrl: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenBookmarks: () -> Unit = {},
    onOpenWorkspaces: () -> Unit = {},
    onOpenContainers: () -> Unit = {},
    onOpenExtensions: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenReadingList: () -> Unit,
    onOpenPrivacyShield: () -> Unit,
    onOpenShareCard: () -> Unit,
    onViewSource: () -> Unit,
    onSaveOffline: () -> Unit,
    onReaderMode: () -> Unit,
    onTranslate: () -> Unit = {},
    onScreenshot: () -> Unit = {},
    onSplitScreen: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = DialogPanel,
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(DialogBorder)
            )
        }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 22.dp)
        ) {
            // Top 5 Quick-Action Icon Strip (Chrome / Brave standard)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(DialogPanel2)
                    .border(1.dp, DialogBorder, RoundedCornerShape(16.dp))
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuickMenuAction(
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    label = "Forward",
                    enabled = canGoForward,
                    tint = if (canGoForward) DialogText else DialogMuted.copy(alpha = 0.35f)
                ) { onGoForward(); onDismiss() }

                QuickMenuAction(
                    icon = if (isBookmarked) Icons.Default.Star else Icons.Default.StarBorder,
                    label = if (isBookmarked) "Saved" else "Bookmark",
                    enabled = hasActivePage,
                    tint = if (isBookmarked) SoulColors.Amber else if (hasActivePage) DialogText else DialogMuted.copy(alpha = 0.35f)
                ) { onToggleBookmark(); onDismiss() }

                QuickMenuAction(
                    icon = Icons.Default.SaveAlt,
                    label = "Save Page",
                    enabled = hasActivePage,
                    tint = if (hasActivePage) DialogText else DialogMuted.copy(alpha = 0.35f)
                ) { onSaveOffline(); onDismiss() }

                QuickMenuAction(
                    icon = Icons.Default.Share,
                    label = "Share",
                    enabled = hasActivePage,
                    tint = if (hasActivePage) DialogText else DialogMuted.copy(alpha = 0.35f)
                ) { onShare(); onDismiss() }

                QuickMenuAction(
                    icon = if (isLoading) Icons.Default.Close else Icons.Default.Refresh,
                    label = if (isLoading) "Stop" else "Reload",
                    enabled = hasActivePage,
                    tint = if (hasActivePage) DialogAccent else DialogMuted.copy(alpha = 0.35f)
                ) { onReloadOrStop(); onDismiss() }
            }

            if (hasActivePage) {
                val host = extractDisplayHost(currentUrl).ifBlank { currentUrl }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 2.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(DialogPanel2)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (isHttpsUrl(currentUrl)) Icons.Default.Lock else Icons.Default.Public,
                        contentDescription = null,
                        tint = if (isHttpsUrl(currentUrl)) SoulColors.Mint else SoulColors.Amber,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        host,
                        color = DialogText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { onCopyUrl(); onDismiss() },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.height(26.dp)
                    ) {
                        Text("Copy URL", color = DialogAccent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            LazyColumn(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
            ) {
                // SECTION 1: TABS & QUICK START
                item {
                    MenuSectionLabel("Tabs & Reading")
                    MenuRow(Icons.Default.Add, "New tab", true) { onNewTab(); onDismiss() }
                    MenuRow(Icons.Default.VisibilityOff, "New private tab", true, accentOverride = SoulColors.Rose) {
                        onNewPrivateTab(); onDismiss()
                    }
                    MenuRow(
                        Icons.Default.GridView,
                        "All open tabs",
                        true,
                        badge = "$tabCount"
                    ) { onOpenTabs(); onDismiss() }
                    MenuRow(
                        Icons.Default.ViewSidebar,
                        "Zen Command Sidebar",
                        true,
                        accentOverride = SoulColors.NeonPurple
                    ) { onOpenZenSidebar(); onDismiss() }
                    MenuRow(
                        Icons.Default.Bookmark,
                        "Add to reading list",
                        hasActivePage,
                        badge = if (hasActivePage) "+1" else null
                    ) { onSaveToReadingList(); onDismiss() }
                }

                // SECTION 2: LIBRARY & SPACES
                item {
                    MenuDivider()
                    MenuSectionLabel("Library & Spaces")
                    MenuRow(
                        Icons.Default.Star,
                        "Bookmarks",
                        true,
                        badge = if (bookmarkCount > 0) "$bookmarkCount" else null
                    ) { onOpenBookmarks(); onDismiss() }
                    MenuRow(Icons.Default.History, "History", true) { onOpenHistory(); onDismiss() }
                    MenuRow(
                        Icons.Default.Download,
                        "Downloads",
                        true,
                        badge = if (downloadCount > 0) "$downloadCount" else null
                    ) { onOpenDownloads(); onDismiss() }
                    MenuRow(
                        Icons.Default.MenuBook,
                        "Reading list",
                        true,
                        badge = if (unreadReadingCount > 0) "$unreadReadingCount unread" else null
                    ) { onOpenReadingList(); onDismiss() }
                    MenuRow(
                        Icons.Default.FolderOpen,
                        "Offline saved pages",
                        true,
                        badge = if (offlineCount > 0) "$offlineCount" else null
                    ) { onOpenOfflinePages(); onDismiss() }
                    MenuRow(
                        Icons.Default.Workspaces,
                        "Workspaces",
                        true,
                        badge = activeWorkspaceName.takeIf { it.isNotBlank() }
                    ) { onOpenWorkspaces(); onDismiss() }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onOpenContainers(); onDismiss() }
                            .padding(horizontal = 6.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Layers, "Containers", tint = DialogAccent, modifier = Modifier.size(21.dp))
                        Spacer(Modifier.width(14.dp))
                        Text("Containers", color = DialogText, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        if (activeContainerName.isNotBlank()) {
                            Row(
                                Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(DialogPanel2)
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(Color(activeContainerColor))
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(activeContainerName, color = DialogMuted, fontSize = 11.sp)
                            }
                        }
                    }
                }

                // SECTION 3: PAGE TOOLS & MEDIA
                item {
                    MenuDivider()
                    MenuSectionLabel("Page Tools & Media")
                    MenuRow(Icons.Default.Search, "Find in page", hasActivePage) { onFindInPage(); onDismiss() }
                    MenuRow(Icons.Default.AutoStories, "Reader mode", hasActivePage) { onReaderMode(); onDismiss() }
                    MenuRow(Icons.Default.VolumeUp, "Read page aloud (TTS)", hasActivePage) { onReadAloud(); onDismiss() }
                    MenuRow(Icons.Default.Translate, "Translate page", hasActivePage) { onTranslatePage(); onDismiss() }
                    MenuRow(Icons.Default.PhotoCamera, "Capture page screenshot", hasActivePage) { onTakeScreenshot(); onDismiss() }
                    MenuSwitchRow(
                        icon = Icons.Default.DesktopWindows,
                        label = "Desktop site",
                        checked = isDesktopMode,
                        enabled = hasActivePage,
                        onToggle = { onToggleDesktopMode(); onDismiss() }
                    )
                    MenuRow(
                        Icons.Default.Public,
                        "User-Agent profile",
                        true,
                        badge = userAgentLabel
                    ) { onOpenUserAgent(); onDismiss() }
                    MenuRow(
                        Icons.Default.VerticalSplit,
                        if (isSplitScreen) "Close split screen" else "Split screen view",
                        isSplitScreen || tabCount >= 2
                    ) { onSplitScreen(); onDismiss() }
                    MenuRow(Icons.Default.QrCode, "Share visual QR card", hasActivePage) { onOpenShareCard(); onDismiss() }
                    MenuRow(Icons.Default.Code, "View page source", hasActivePage) { onViewSource(); onDismiss() }
                }

                // SECTION 4: PRIVACY, APPEARANCE & SETTINGS
                item {
                    MenuDivider()
                    MenuSectionLabel("Privacy, Appearance & Settings")
                    MenuRow(
                        Icons.Default.Extension,
                        "Extensions & Add-ons",
                        true,
                        badge = extensionCount.takeIf { it > 0 }?.let { "$it active" },
                        accentOverride = SoulColors.NeonPurple
                    ) { onOpenExtensions(); onDismiss() }
                    MenuRow(
                        Icons.Default.Shield,
                        "Privacy shield & adblock",
                        true,
                        badge = "$trackersBlockedCount blocked",
                        accentOverride = SoulColors.Mint
                    ) { onOpenPrivacyShield(); onDismiss() }
                    MenuRow(
                        Icons.Default.DeleteOutline,
                        "Clear browsing data",
                        true,
                        accentOverride = SoulColors.Rose
                    ) { onOpenClearData(); onDismiss() }
                    MenuSwitchRow(
                        icon = if (isDarkMode) Icons.Default.DarkMode else Icons.Default.LightMode,
                        label = if (isDarkMode) "Dark Purple theme" else "Light Zen theme",
                        checked = isDarkMode,
                        enabled = true,
                        onToggle = { onToggleDarkMode() }
                    )
                    MenuSwitchRow(
                        icon = Icons.Default.Fullscreen,
                        label = "Compact toolbars",
                        checked = isCompactMode,
                        enabled = true,
                        onToggle = { onToggleCompactMode() }
                    )
                    MenuRow(Icons.Default.Tune, "Custom search bangs", true) { onOpenCustomSearch(); onDismiss() }
                    MenuRow(Icons.Default.Settings, "All settings", true) { onOpenSettings(); onDismiss() }
                }
            }
        }
    }
}

@Composable
private fun QuickMenuAction(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    tint: Color,
    onClick: () -> Unit
) {
    Column(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(Modifier.height(3.dp))
        Text(
            label,
            color = if (enabled) DialogMuted else DialogMuted.copy(alpha = 0.35f),
            fontSize = 10.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun MenuSectionLabel(title: String) {
    Text(
        title.uppercase(),
        color = DialogAccent,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 6.dp, top = 8.dp, bottom = 4.dp)
    )
}

@Composable
private fun MenuDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 6.dp),
        thickness = 1.dp,
        color = DialogBorder
    )
}

@Composable
private fun MenuRow(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    badge: String? = null,
    accentOverride: Color? = null,
    onClick: () -> Unit
) {
    val iconTint = when {
        !enabled -> DialogMuted.copy(alpha = 0.35f)
        accentOverride != null -> accentOverride
        else -> DialogAccent
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = iconTint, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(14.dp))
        Text(
            label,
            color = if (enabled) DialogText else DialogMuted.copy(alpha = 0.4f),
            fontSize = 14.sp,
            modifier = Modifier.weight(1f)
        )
        if (!badge.isNullOrBlank()) {
            Text(
                badge,
                color = DialogMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(DialogPanel2)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun MenuSwitchRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onToggle)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (enabled) DialogAccent else DialogMuted.copy(alpha = 0.35f),
            modifier = Modifier.size(21.dp)
        )
        Spacer(Modifier.width(14.dp))
        Text(
            label,
            color = if (enabled) DialogText else DialogMuted.copy(alpha = 0.4f),
            fontSize = 14.sp,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = { onToggle() }
        )
    }
}

@Composable
fun BrowserHistoryDialog(
    entries: List<HistoryEntry>,
    onOpenUrl: (String) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    var filter by remember { mutableStateOf("") }
    val filtered = remember(entries, filter) {
        if (filter.isBlank()) entries else entries.filter {
            it.title.contains(filter, true) || it.url.contains(filter, true)
        }
    }
    val grouped = remember(filtered) { HistoryGroupedTimeline.groupByPeriod(filtered) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DialogPanel,
        title = { Text("History", color = DialogText, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = filter,
                    onValueChange = { filter = it },
                    label = { Text("Search history") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = DialogText,
                        unfocusedTextColor = DialogText,
                        cursorColor = DialogAccent,
                        focusedBorderColor = DialogAccent,
                        unfocusedBorderColor = DialogBorder,
                        focusedLabelColor = DialogAccent,
                        unfocusedLabelColor = DialogMuted
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                if (filtered.isEmpty()) {
                    Text("No history entries.", color = DialogMuted, fontSize = 13.sp)
                } else {
                    LazyColumn(Modifier.heightIn(max = 320.dp)) {
                        grouped.forEach { (period, itemsInPeriod) ->
                            item(key = "hdr_$period") {
                                Text(
                                    period,
                                    color = DialogAccent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                                )
                            }
                            items(itemsInPeriod, key = { it.url }) { entry ->
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenUrl(entry.url); onDismiss() }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            entry.title,
                                            color = DialogText,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            entry.url,
                                            color = DialogMuted,
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { onDeleteEntry(entry.url) }, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Default.Close, "Remove", tint = DialogMuted, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            if (entries.isNotEmpty()) TextButton(onClick = onClearAll) { Text("Clear all", color = SoulColors.Rose) }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = DialogAccent) } }
    )
}

@Composable
fun BrowserSettingsDialog(
    settings: BrowserSettings,
    onUpdate: (BrowserSettings) -> Unit,
    onOpenCustomSearch: () -> Unit = {},
    onOpenPermissions: () -> Unit = {},
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DialogPanel,
        title = { Text("Settings", color = DialogText, fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                item {
                    Text("Search engine", color = DialogAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                }
                items(SearchEngine.entries) { engine ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onUpdate(settings.copy(searchEngine = engine)) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = settings.searchEngine == engine,
                            onClick = { onUpdate(settings.copy(searchEngine = engine)) }
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(engine.label, color = DialogText, fontSize = 14.sp)
                    }
                }
                item {
                    TextButton(onClick = { onOpenCustomSearch(); onDismiss() }) {
                        Text("+ Manage custom search bangs", color = DialogAccent, fontSize = 12.sp)
                    }
                    Spacer(Modifier.height(6.dp))
                    SettingsToggleRow(
                        "Dark Purple Theme",
                        "Switch between Dark Cosmic Purple and Light Zen",
                        settings.isDarkMode
                    ) {
                        onUpdate(settings.copy(isDarkMode = it))
                    }
                    SettingsToggleRow(
                        "Zen compact mode",
                        "Slimmer top and bottom browser toolbars",
                        settings.compactMode
                    ) {
                        onUpdate(settings.copy(compactMode = it))
                    }
                    SettingsToggleRow(
                        "Bottom address bar (Firefox style)",
                        "Place omnibox within easy thumb reach at the bottom",
                        settings.bottomToolbar
                    ) {
                        onUpdate(settings.copy(bottomToolbar = it))
                    }
                    SettingsToggleRow(
                        "Edge swipe navigation",
                        "Swipe from left/right screen edge to go back or forward",
                        settings.edgeGesturesEnabled
                    ) {
                        onUpdate(settings.copy(edgeGesturesEnabled = it))
                    }
                    SettingsToggleRow(
                        "One-handed reachability mode",
                        "Pulls web content lower for easier top-area tapping",
                        settings.reachabilityEnabled
                    ) {
                        onUpdate(settings.copy(reachabilityEnabled = it))
                    }
                    SettingsToggleRow(
                        "Volume keys scroll page",
                        "Use hardware volume up/down to scroll articles",
                        settings.volumeKeyScroll
                    ) {
                        onUpdate(settings.copy(volumeKeyScroll = it))
                    }
                    SettingsToggleRow(
                        "Block audible autoplay",
                        "Stop websites from auto-playing sound",
                        settings.blockAudibleAutoplay
                    ) {
                        onUpdate(settings.copy(blockAudibleAutoplay = it))
                    }
                    SettingsToggleRow(
                        "Background media play",
                        "Keep YouTube, music & videos playing in background or screen off",
                        settings.backgroundPlayEnabled
                    ) {
                        onUpdate(settings.copy(backgroundPlayEnabled = it))
                    }
                    SettingsToggleRow(
                        "Desktop mode by default",
                        "Open new tabs with desktop user-agent",
                        settings.desktopModeDefault
                    ) {
                        onUpdate(settings.copy(desktopModeDefault = it))
                    }
                    SettingsToggleRow(
                        "Tracking & ad protection",
                        "Block trackers, cryptominers, and ad networks",
                        settings.trackingProtection
                    ) {
                        onUpdate(settings.copy(trackingProtection = it))
                    }
                    SettingsToggleRow(
                        "HTTPS-Only Mode",
                        "Automatically upgrade external HTTP links to HTTPS",
                        settings.httpsOnlyMode
                    ) {
                        onUpdate(settings.copy(httpsOnlyMode = it))
                    }
                    TextButton(onClick = { onOpenPermissions(); onDismiss() }) {
                        Text("Manage site permissions →", color = DialogAccent, fontSize = 12.sp)
                    }
                }
                item {
                    Spacer(Modifier.height(10.dp))
                    Text("User-Agent Identity", color = DialogAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                }
                items(UserAgentProfile.entries) { profile ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onUpdate(settings.copy(userAgentProfile = profile)) }
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = settings.userAgentProfile == profile,
                            onClick = { onUpdate(settings.copy(userAgentProfile = profile)) }
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(profile.label, color = DialogText, fontSize = 13.sp)
                    }
                }
                item {
                    Spacer(Modifier.height(10.dp))
                    Text("Secure DNS preference", color = DialogAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                }
                items(DohProvider.entries) { provider ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onUpdate(settings.copy(dohProvider = provider)) }
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = settings.dohProvider == provider,
                            onClick = { onUpdate(settings.copy(dohProvider = provider)) }
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(provider.label, color = DialogText, fontSize = 13.sp)
                            if (provider.endpoint.isNotBlank()) {
                                Text(provider.endpoint, color = DialogMuted, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done", color = DialogAccent) } }
    )
}

@Composable
private fun SettingsToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = DialogText, fontSize = 14.sp)
            Text(subtitle, color = DialogMuted, fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun RenameWorkspaceDialog(
    workspace: BrowserWorkspace,
    canDelete: Boolean,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(workspace.id) { mutableStateOf(workspace.name) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DialogPanel,
        title = { Text("Edit workspace", color = DialogText, fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Workspace name") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = DialogText,
                    unfocusedTextColor = DialogText,
                    cursorColor = DialogAccent,
                    focusedBorderColor = DialogAccent,
                    unfocusedBorderColor = DialogBorder,
                    focusedLabelColor = DialogAccent,
                    unfocusedLabelColor = DialogMuted
                )
            )
        },
        dismissButton = {
            if (canDelete) TextButton(onClick = { onDelete(); onDismiss() }) { Text("Delete", color = SoulColors.Rose) }
        },
        confirmButton = {
            TextButton(onClick = { if (name.isNotBlank()) onRename(name.trim()); onDismiss() }) { Text("Save", color = DialogAccent) }
        }
    )
}
