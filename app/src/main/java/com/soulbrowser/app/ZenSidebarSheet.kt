package com.soulbrowser.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun ZenCommandSidebarOverlay(
    visible: Boolean,
    workspaces: List<BrowserWorkspace>,
    activeWorkspace: BrowserWorkspace,
    containers: List<BrowserContainer>,
    tabs: List<SoulTab>,
    activeTabId: String?,
    speedDials: List<SpeedDialItem>,
    recentlyClosedCount: Int,
    trackersBlockedCount: Int,
    extensionCount: Int,
    onSelectWorkspace: (BrowserWorkspace) -> Unit,
    onOpenWorkspaceManager: () -> Unit,
    onSelectTab: (SoulTab) -> Unit,
    onCloseTab: (SoulTab) -> Unit,
    onTogglePinTab: (SoulTab) -> Unit,
    onSplitWithTab: (SoulTab) -> Unit,
    onReopenClosed: () -> Unit,
    onNewTab: () -> Unit,
    onNewPrivateTab: () -> Unit,
    onOpenSpeedDial: (SpeedDialItem) -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenReadingList: () -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenPrivacyShield: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.52f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )
    }

    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(initialOffsetX = { -it }) + fadeIn(),
        exit = slideOutHorizontally(targetOffsetX = { -it }) + fadeOut()
    ) {
        val activeWsIdx = workspaces.indexOfFirst { it.id == activeWorkspace.id }.coerceAtLeast(0)
        val wsPreset = WorkspaceColorPalette.forWorkspaceIndex(activeWsIdx)
        val workspaceTabs = tabs.filter { it.workspaceId == activeWorkspace.id }
        val pinnedTabs = workspaceTabs.filter { it.isPinned }
        val regularTabs = workspaceTabs.filterNot { it.isPinned }

        Surface(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.84f)
                .widthIn(max = 350.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            color = SoulColors.Ink,
            shape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
            border = BorderStroke(1.dp, SoulColors.Border),
            shadowElevation = 16.dp
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to wsPreset.glow,
                            0.28f to SoulColors.Ink,
                            1f to SoulColors.Ink
                        )
                    )
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                // Arc / Zen Top Header
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(wsPreset.accent)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            activeWorkspace.name,
                            color = SoulColors.Text,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${workspaceTabs.size} tab(s) · Zen Space",
                            color = SoulColors.Muted,
                            fontSize = 11.sp
                        )
                    }
                    IconButton(
                        onClick = { onNewPrivateTab(); onDismiss() },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Default.VisibilityOff, "New Private Tab", tint = SoulColors.Rose, modifier = Modifier.size(19.dp))
                    }
                    IconButton(
                        onClick = { onNewTab(); onDismiss() },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Default.Add, "New Tab", tint = wsPreset.accent, modifier = Modifier.size(21.dp))
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Default.Close, "Close Sidebar", tint = SoulColors.Muted, modifier = Modifier.size(19.dp))
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Workspace Switcher Strip
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    workspaces.forEachIndexed { idx, ws ->
                        val selected = ws.id == activeWorkspace.id
                        val preset = WorkspaceColorPalette.forWorkspaceIndex(idx)
                        Surface(
                            onClick = { onSelectWorkspace(ws) },
                            color = if (selected) preset.accent.copy(alpha = 0.22f) else SoulColors.Panel,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (selected) preset.accent else SoulColors.Border)
                        ) {
                            Row(
                                Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(preset.accent)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    ws.name,
                                    color = if (selected) SoulColors.Text else SoulColors.TextSub,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = { onDismiss(); onOpenWorkspaceManager() },
                        color = SoulColors.Panel,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, SoulColors.Border)
                    ) {
                        Icon(
                            Icons.Default.Tune,
                            "Manage Spaces",
                            tint = SoulColors.Muted,
                            modifier = Modifier.padding(6.dp).size(16.dp)
                        )
                    }
                }

                // Arc-style Pinned Essentials Grid
                if (speedDials.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "ESSENTIALS",
                        color = SoulColors.Muted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        speedDials.take(6).forEach { dial ->
                            Surface(
                                onClick = { onOpenSpeedDial(dial); onDismiss() },
                                color = SoulColors.Panel,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, SoulColors.Border),
                                modifier = Modifier.width(68.dp)
                            ) {
                                Column(
                                    Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(wsPreset.accent.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            dial.title.take(1).uppercase(),
                                            color = wsPreset.accent,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        dial.title,
                                        color = SoulColors.TextSub,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Vertical Tabs List (Arc & Zen Core)
                LazyColumn(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (pinnedTabs.isNotEmpty()) {
                        item(key = "hdr_pinned") {
                            Text(
                                "PINNED TABS",
                                color = wsPreset.accent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                        items(pinnedTabs, key = { "pin_${it.id}" }) { tab ->
                            SidebarTabRow(
                                tab = tab,
                                isActive = tab.id == activeTabId,
                                canSplit = tab.id != activeTabId,
                                accent = wsPreset.accent,
                                container = containers.firstOrNull { it.id == tab.containerId },
                                onSelect = { onSelectTab(tab); onDismiss() },
                                onTogglePin = { onTogglePinTab(tab) },
                                onSplit = { onSplitWithTab(tab); onDismiss() },
                                onClose = { onCloseTab(tab) }
                            )
                        }
                    }

                    item(key = "hdr_tabs") {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "TABS (${regularTabs.size})",
                                color = SoulColors.Muted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                modifier = Modifier.weight(1f)
                            )
                            if (recentlyClosedCount > 0) {
                                Text(
                                    "↺ Reopen ($recentlyClosedCount)",
                                    color = wsPreset.accent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onReopenClosed() }
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    items(regularTabs, key = { "tab_${it.id}" }) { tab ->
                        SidebarTabRow(
                            tab = tab,
                            isActive = tab.id == activeTabId,
                            canSplit = tab.id != activeTabId,
                            accent = wsPreset.accent,
                            container = containers.firstOrNull { it.id == tab.containerId },
                            onSelect = { onSelectTab(tab); onDismiss() },
                            onTogglePin = { onTogglePinTab(tab) },
                            onSplit = { onSplitWithTab(tab); onDismiss() },
                            onClose = { onCloseTab(tab) }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = SoulColors.Border, thickness = 1.dp)
                Spacer(Modifier.height(8.dp))

                // Arc-style Sidebar Utility Footer Dock
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(SoulColors.Panel)
                        .border(1.dp, SoulColors.Border, RoundedCornerShape(16.dp))
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SidebarDockButton(Icons.Default.Star, "Bookmarks") { onDismiss(); onOpenBookmarks() }
                    SidebarDockButton(Icons.Default.History, "History") { onDismiss(); onOpenHistory() }
                    SidebarDockButton(Icons.Default.Download, "Downloads") { onDismiss(); onOpenDownloads() }
                    SidebarDockButton(Icons.Default.MenuBook, "Reading") { onDismiss(); onOpenReadingList() }
                    SidebarDockButton(
                        Icons.Default.Extension,
                        "Add-ons",
                        badge = extensionCount.takeIf { it > 0 }?.toString()
                    ) { onDismiss(); onOpenExtensions() }
                    SidebarDockButton(
                        Icons.Default.Shield,
                        "Shield",
                        tint = SoulColors.Mint,
                        badge = trackersBlockedCount.takeIf { it > 0 }?.let { if (it > 99) "99+" else "$it" }
                    ) { onDismiss(); onOpenPrivacyShield() }
                    SidebarDockButton(Icons.Default.Settings, "Settings") { onDismiss(); onOpenSettings() }
                }
            }
        }
    }
}

@Composable
private fun SidebarTabRow(
    tab: SoulTab,
    isActive: Boolean,
    canSplit: Boolean,
    accent: Color,
    container: BrowserContainer?,
    onSelect: () -> Unit,
    onTogglePin: () -> Unit,
    onSplit: () -> Unit,
    onClose: () -> Unit
) {
    val isPrivate = container?.isPrivate == true
    val host = if (isPrivate) "Locked · Verify to view" else extractDisplayHost(tab.url).ifBlank { if (tab.url == "about:blank") "New Tab" else tab.url }
    val containerColor = Color(container?.color ?: 0xFFA855F7)

    Surface(
        onClick = onSelect,
        color = if (isActive) SoulColors.Panel2 else SoulColors.Panel,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) accent else SoulColors.Border
        )
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(containerColor)
            )
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (isPrivate) "Private Tab (Locked)" else tab.title.ifBlank { "New Tab" },
                    color = SoulColors.Text,
                    fontSize = 13.sp,
                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (container?.isPrivate == true) {
                        Icon(
                            Icons.Default.VisibilityOff,
                            null,
                            tint = SoulColors.Rose,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        host,
                        color = SoulColors.Muted,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onTogglePin, modifier = Modifier.size(26.dp)) {
                Icon(
                    Icons.Default.PushPin,
                    if (tab.isPinned) "Unpin" else "Pin",
                    tint = if (tab.isPinned) accent else SoulColors.Muted.copy(alpha = 0.6f),
                    modifier = Modifier.size(14.dp)
                )
            }
            if (canSplit) {
                IconButton(onClick = onSplit, modifier = Modifier.size(26.dp)) {
                    Icon(
                        Icons.Default.VerticalSplit,
                        "Open in Split View",
                        tint = SoulColors.Mint,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            IconButton(onClick = onClose, modifier = Modifier.size(26.dp)) {
                Icon(
                    Icons.Default.Close,
                    "Close tab",
                    tint = SoulColors.Muted,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun SidebarDockButton(
    icon: ImageVector,
    label: String,
    tint: Color = SoulColors.TextSub,
    badge: String? = null,
    onClick: () -> Unit
) {
    Box(contentAlignment = Alignment.TopEnd) {
        IconButton(onClick = onClick, modifier = Modifier.size(36.dp)) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(19.dp))
        }
        if (!badge.isNullOrBlank()) {
            Box(
                Modifier
                    .padding(top = 2.dp, end = 2.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(SoulColors.Lavender)
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            ) {
                Text(badge, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
