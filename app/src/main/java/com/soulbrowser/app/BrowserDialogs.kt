package com.soulbrowser.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
private val DialogTextSub get() = SoulColors.TextSub

private val PAGE_ZOOM_STEPS = listOf(75, 85, 90, 100, 110, 125, 150, 175)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserMoreMenuDialog(
    isDarkMode: Boolean = false,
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
    textSizePercent: Int = 100,
    onTextSizeChange: (Int) -> Unit = {},
    forceDarkWeb: Boolean = false,
    onToggleForceDarkWeb: () -> Unit = {},
    isPrivatePage: Boolean = false,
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
    onSplitScreen: () -> Unit,
    onDismiss: () -> Unit
) {
    var zoomPercent by remember(textSizePercent) { mutableStateOf(textSizePercent.coerceIn(75, 175)) }
    var moreToolsExpanded by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = DialogPanel,
        contentColor = DialogText,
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
                .padding(bottom = 18.dp)
        ) {
            // 1. Header Context Strip (always visible, 1-tap Settings & Privacy Shield)
            Surface(
                color = DialogPanel2,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, DialogBorder)
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (hasActivePage) {
                        val threatReport = remember(currentUrl) { PhishingUrlGuard.inspect(currentUrl) }
                        val isHttps = remember(currentUrl) { isHttpsUrl(currentUrl) }
                        val host = remember(currentUrl) { extractDisplayHost(currentUrl).ifBlank { currentUrl } }

                        Icon(
                            imageVector = when {
                                threatReport.isSuspicious -> Icons.Default.Warning
                                isHttps -> Icons.Default.Lock
                                else -> Icons.Default.Shield
                            },
                            contentDescription = null,
                            tint = when {
                                threatReport.isSuspicious -> SoulColors.Amber
                                isHttps -> SoulColors.Mint
                                else -> SoulColors.Amber
                            },
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = host,
                            color = DialogText,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            onClick = { onCopyUrl(); onDismiss() },
                            color = DialogPanel,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, DialogBorder)
                        ) {
                            Row(
                                Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.ContentCopy,
                                    contentDescription = "Copy URL",
                                    tint = DialogAccent,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Copy", color = DialogAccent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    } else {
                        Row(
                            Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = { onOpenWorkspaces(); onDismiss() },
                                color = DialogPanel,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, DialogBorder),
                                modifier = Modifier.weight(1f, fill = false)
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Workspaces,
                                        contentDescription = "Workspace",
                                        tint = DialogAccent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        activeWorkspaceName.ifBlank { "Home" },
                                        color = DialogText,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (activeContainerName.isNotBlank()) {
                                Surface(
                                    onClick = { onOpenContainers(); onDismiss() },
                                    color = DialogPanel,
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, DialogBorder),
                                    modifier = Modifier.weight(1f, fill = false)
                                ) {
                                    Row(
                                        Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(Color(activeContainerColor))
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            activeContainerName,
                                            color = DialogMuted,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        onClick = { onOpenPrivacyShield(); onDismiss() },
                        color = SoulColors.Mint.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, SoulColors.Mint.copy(alpha = 0.35f))
                    ) {
                        Row(
                            Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Shield,
                                contentDescription = "Privacy Shield",
                                tint = SoulColors.Mint,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "$trackersBlockedCount",
                                color = SoulColors.Mint,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    IconButton(
                        onClick = { onOpenSettings(); onDismiss() },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = DialogText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // 2. Adaptive 5-Icon Top Quick-Action Strip (zero dead grey buttons on Home)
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
                if (hasActivePage) {
                    QuickMenuAction(
                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                        label = "Forward",
                        enabled = canGoForward,
                        tint = if (canGoForward) DialogText else DialogMuted.copy(alpha = 0.35f),
                        modifier = Modifier.weight(1f)
                    ) { onGoForward(); onDismiss() }

                    QuickMenuAction(
                        icon = if (isBookmarked) Icons.Default.Star else Icons.Default.StarBorder,
                        label = if (isPrivatePage) "Private" else if (isBookmarked) "Saved" else "Bookmark",
                        enabled = !isPrivatePage,
                        tint = when {
                            isPrivatePage -> DialogMuted.copy(alpha = 0.35f)
                            isBookmarked -> SoulColors.Amber
                            else -> DialogText
                        },
                        modifier = Modifier.weight(1f)
                    ) { onToggleBookmark(); onDismiss() }

                    QuickMenuAction(
                        icon = Icons.Default.SaveAlt,
                        label = "Save Page",
                        enabled = true,
                        tint = DialogText,
                        modifier = Modifier.weight(1f)
                    ) { onSaveOffline(); onDismiss() }

                    QuickMenuAction(
                        icon = Icons.Default.Share,
                        label = "Share",
                        enabled = true,
                        tint = DialogText,
                        modifier = Modifier.weight(1f)
                    ) { onShare(); onDismiss() }

                    QuickMenuAction(
                        icon = if (isLoading) Icons.Default.Close else Icons.Default.Refresh,
                        label = if (isLoading) "Stop" else "Reload",
                        enabled = true,
                        tint = DialogAccent,
                        modifier = Modifier.weight(1f)
                    ) { onReloadOrStop(); onDismiss() }
                } else {
                    QuickMenuAction(
                        icon = Icons.Default.Add,
                        label = "New Tab",
                        enabled = true,
                        tint = DialogAccent,
                        modifier = Modifier.weight(1f)
                    ) { onNewTab(); onDismiss() }

                    QuickMenuAction(
                        icon = Icons.Default.VisibilityOff,
                        label = "Private",
                        enabled = true,
                        tint = SoulColors.Rose,
                        modifier = Modifier.weight(1f)
                    ) { onNewPrivateTab(); onDismiss() }

                    QuickMenuAction(
                        icon = Icons.Default.Star,
                        label = "Bookmarks",
                        enabled = true,
                        tint = SoulColors.Amber,
                        modifier = Modifier.weight(1f)
                    ) { onOpenBookmarks(); onDismiss() }

                    QuickMenuAction(
                        icon = Icons.Default.History,
                        label = "History",
                        enabled = true,
                        tint = DialogText,
                        modifier = Modifier.weight(1f)
                    ) { onOpenHistory(); onDismiss() }

                    QuickMenuAction(
                        icon = Icons.Default.Download,
                        label = "Downloads",
                        enabled = true,
                        tint = SoulColors.Mint,
                        modifier = Modifier.weight(1f)
                    ) { onOpenDownloads(); onDismiss() }
                }
            }

            Spacer(Modifier.height(10.dp))

            // 3. Scrollable Categorized Body
            LazyColumn(
                Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(max = 430.dp)
            ) {
                // Inline Page Zoom Stepper (active web page only)
                if (hasActivePage) {
                    item(key = "page_zoom") {
                        val prevZoom = PAGE_ZOOM_STEPS.lastOrNull { it < zoomPercent }
                        val nextZoom = PAGE_ZOOM_STEPS.firstOrNull { it > zoomPercent }
                        Surface(
                            color = DialogPanel2,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, DialogBorder)
                        ) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.FormatSize,
                                    contentDescription = "Page zoom",
                                    tint = DialogAccent,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    "Page zoom",
                                    color = DialogText,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(
                                    Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(DialogPanel)
                                        .border(1.dp, DialogBorder, RoundedCornerShape(999.dp)),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        Modifier
                                            .clip(CircleShape)
                                            .clickable(enabled = prevZoom != null) {
                                                prevZoom?.let {
                                                    zoomPercent = it
                                                    onTextSizeChange(it)
                                                }
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Remove,
                                            contentDescription = "Zoom out",
                                            tint = if (prevZoom != null) DialogText else DialogMuted.copy(alpha = 0.35f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Box(
                                        Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable {
                                                if (zoomPercent != 100) {
                                                    zoomPercent = 100
                                                    onTextSizeChange(100)
                                                }
                                            }
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${zoomPercent}%",
                                            color = if (zoomPercent == 100) DialogText else DialogAccent,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Box(
                                        Modifier
                                            .clip(CircleShape)
                                            .clickable(enabled = nextZoom != null) {
                                                nextZoom?.let {
                                                    zoomPercent = it
                                                    onTextSizeChange(it)
                                                }
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Add,
                                            contentDescription = "Zoom in",
                                            tint = if (nextZoom != null) DialogText else DialogMuted.copy(alpha = 0.35f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                }

                // Single-row 4-tile Library Quick-Jump Hub
                item(key = "library_hub") {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LibraryHubTile(
                            icon = Icons.Default.Star,
                            label = "Bookmarks",
                            count = bookmarkCount.takeIf { it > 0 }?.toString(),
                            accent = SoulColors.Amber,
                            modifier = Modifier.weight(1f)
                        ) { onOpenBookmarks(); onDismiss() }

                        LibraryHubTile(
                            icon = Icons.Default.History,
                            label = "History",
                            count = null,
                            accent = DialogAccent,
                            modifier = Modifier.weight(1f)
                        ) { onOpenHistory(); onDismiss() }

                        LibraryHubTile(
                            icon = Icons.Default.Download,
                            label = "Downloads",
                            count = downloadCount.takeIf { it > 0 }?.toString(),
                            accent = SoulColors.Mint,
                            modifier = Modifier.weight(1f)
                        ) { onOpenDownloads(); onDismiss() }

                        LibraryHubTile(
                            icon = Icons.Default.MenuBook,
                            label = "Reading",
                            count = unreadReadingCount.takeIf { it > 0 }?.toString(),
                            accent = SoulColors.NeonPurple,
                            modifier = Modifier.weight(1f)
                        ) { onOpenReadingList(); onDismiss() }
                    }
                }

                // Tabs & Spaces
                item(key = "tabs_spaces") {
                    MenuSectionLabel("Tabs & Spaces")
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = { onNewTab(); onDismiss() },
                            modifier = Modifier.weight(1f),
                            color = DialogPanel2,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, DialogBorder)
                        ) {
                            Row(
                                Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Add, null, tint = DialogAccent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "New Tab",
                                    color = DialogText,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                        Surface(
                            onClick = { onNewPrivateTab(); onDismiss() },
                            modifier = Modifier.weight(1f),
                            color = SoulColors.Rose.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SoulColors.Rose.copy(alpha = 0.35f))
                        ) {
                            Row(
                                Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.VisibilityOff, null, tint = SoulColors.Rose, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "New Private Tab",
                                    color = SoulColors.Rose,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Workspaces & Containers row
                    Surface(
                        color = DialogPanel2,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, DialogBorder)
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                Modifier
                                    .weight(1f)
                                    .clickable { onOpenWorkspaces(); onDismiss() }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Workspaces, "Workspaces", tint = DialogAccent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Workspaces", color = DialogText, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                    if (activeWorkspaceName.isNotBlank()) {
                                        Text(
                                            activeWorkspaceName,
                                            color = DialogMuted,
                                            fontSize = 10.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            Box(
                                Modifier
                                    .width(1.dp)
                                    .height(26.dp)
                                    .background(DialogBorder)
                            )
                            Row(
                                Modifier
                                    .weight(1f)
                                    .clickable { onOpenContainers(); onDismiss() }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Layers, "Containers", tint = DialogAccent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Containers", color = DialogText, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                    if (activeContainerName.isNotBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(activeContainerColor))
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                activeContainerName,
                                                color = DialogMuted,
                                                fontSize = 10.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    // Zen Sidebar row with quick Tab Tray pill
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onOpenZenSidebar(); onDismiss() }
                            .padding(horizontal = 6.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.ViewSidebar,
                            contentDescription = "Zen Sidebar",
                            tint = SoulColors.NeonPurple,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(Modifier.width(14.dp))
                        Text("Zen Command Sidebar", color = DialogText, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        Surface(
                            onClick = { onOpenTabs(); onDismiss() },
                            color = DialogPanel2,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, DialogBorder)
                        ) {
                            Row(
                                Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Tab, null, tint = DialogAccent, modifier = Modifier.size(12.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "$tabCount tabs",
                                    color = DialogTextSub,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // Contextual Page Tools (only when hasActivePage)
                if (hasActivePage) {
                    item(key = "page_tools") {
                        MenuDivider()
                        MenuSectionLabel("Page Tools")
                        MenuRow(Icons.Default.Search, "Find in page", true) { onFindInPage(); onDismiss() }

                        // Reader mode row with inline TTS Read Aloud button
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onReaderMode(); onDismiss() }
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.AutoStories,
                                contentDescription = "Reader mode",
                                tint = DialogAccent,
                                modifier = Modifier.size(21.dp)
                            )
                            Spacer(Modifier.width(14.dp))
                            Text("Reader mode", color = DialogText, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            Surface(
                                onClick = { onReadAloud(); onDismiss() },
                                color = DialogPanel2,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, DialogBorder)
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.VolumeUp,
                                        contentDescription = "Read Aloud",
                                        tint = SoulColors.Mint,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        "Read aloud",
                                        color = DialogText,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        MenuSwitchRow(
                            icon = Icons.Default.DesktopWindows,
                            label = "Desktop site",
                            checked = isDesktopMode,
                            enabled = true,
                            onToggle = { onToggleDesktopMode(); onDismiss() }
                        )

                        MenuSwitchRow(
                            icon = Icons.Default.DarkMode,
                            label = "Force dark web",
                            checked = forceDarkWeb,
                            enabled = true,
                            onToggle = { onToggleForceDarkWeb() }
                        )

                        if (isSplitScreen || tabCount >= 2) {
                            MenuRow(
                                icon = Icons.Default.VerticalSplit,
                                label = if (isSplitScreen) "Close split screen" else "Split screen view",
                                enabled = true
                            ) { onSplitScreen(); onDismiss() }
                        }

                        // Collapsible More page tools accordion
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { moreToolsExpanded = !moreToolsExpanded }
                                .padding(horizontal = 6.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Tune,
                                contentDescription = null,
                                tint = DialogMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(14.dp))
                            Text(
                                "More page tools",
                                color = DialogTextSub,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                if (moreToolsExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = if (moreToolsExpanded) "Collapse" else "Expand",
                                tint = DialogMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        AnimatedVisibility(visible = moreToolsExpanded) {
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(DialogPanel2)
                                    .border(1.dp, DialogBorder, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                MenuRow(Icons.Default.Translate, "Translate page", true) {
                                    onTranslatePage(); onDismiss()
                                }
                                MenuRow(Icons.Default.Bookmark, "Add to reading list", true, badge = "+1") {
                                    onSaveToReadingList(); onDismiss()
                                }
                                MenuRow(Icons.Default.PhotoCamera, "Capture screenshot", true) {
                                    onTakeScreenshot(); onDismiss()
                                }
                                MenuRow(
                                    Icons.Default.FolderOpen,
                                    "Offline saved pages",
                                    true,
                                    badge = offlineCount.takeIf { it > 0 }?.toString()
                                ) { onOpenOfflinePages(); onDismiss() }
                                MenuRow(Icons.Default.QrCode, "Share visual QR card", true) {
                                    onOpenShareCard(); onDismiss()
                                }
                                MenuRow(
                                    Icons.Default.Public,
                                    "User-Agent profile",
                                    true,
                                    badge = userAgentLabel
                                ) { onOpenUserAgent(); onDismiss() }
                                MenuRow(Icons.Default.Code, "View page source", true) {
                                    onViewSource(); onDismiss()
                                }
                            }
                        }
                    }
                }

                // Footer Controls (Extensions, Privacy & Clear Data, Theme, Compact)
                item(key = "footer_prefs") {
                    MenuDivider()
                    MenuRow(
                        Icons.Default.Extension,
                        "Extensions & Add-ons",
                        true,
                        badge = extensionCount.takeIf { it > 0 }?.let { "$it active" },
                        accentOverride = SoulColors.NeonPurple
                    ) { onOpenExtensions(); onDismiss() }

                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onOpenPrivacyShield(); onDismiss() }
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Shield,
                            contentDescription = "Privacy Shield",
                            tint = SoulColors.Mint,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(Modifier.width(14.dp))
                        Text(
                            "Privacy Shield",
                            color = DialogText,
                            fontSize = 14.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "$trackersBlockedCount blocked",
                            color = SoulColors.Mint,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(SoulColors.Mint.copy(alpha = 0.14f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            onClick = { onOpenClearData(); onDismiss() },
                            color = SoulColors.Rose.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, SoulColors.Rose.copy(alpha = 0.35f))
                        ) {
                            Row(
                                Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription = "Clear Data",
                                    tint = SoulColors.Rose,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "Clear Data",
                                    color = SoulColors.Rose,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    MenuSwitchRow(
                        icon = if (isDarkMode) Icons.Default.DarkMode else Icons.Default.LightMode,
                        label = if (isDarkMode) "Dark Purple theme" else "Light Zen theme",
                        checked = isDarkMode,
                        enabled = true,
                        onToggle = { onToggleDarkMode() }
                    )

                    MenuSwitchRow(
                        icon = Icons.Default.Fullscreen,
                        label = "Compact mode",
                        checked = isCompactMode,
                        enabled = true,
                        onToggle = { onToggleCompactMode() }
                    )
                }
            }

            // 4. Pinned Bottom Bar: All Settings & Search Bangs
            MenuDivider()
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { onOpenSettings(); onDismiss() },
                    modifier = Modifier.weight(1f),
                    color = DialogPanel2,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, DialogBorder)
                ) {
                    Row(
                        Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = "All Settings",
                            tint = DialogAccent,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                "All Settings",
                                color = DialogText,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "Search, Privacy, Toolbar & DoH",
                                color = DialogMuted,
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Surface(
                    onClick = { onOpenCustomSearch(); onDismiss() },
                    color = DialogPanel2,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, DialogBorder)
                ) {
                    Text(
                        "! Bangs",
                        color = DialogAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
                    )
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
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(Modifier.height(3.dp))
        Text(
            label,
            color = if (enabled) DialogMuted else DialogMuted.copy(alpha = 0.35f),
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LibraryHubTile(
    icon: ImageVector,
    label: String,
    count: String?,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        color = DialogPanel2,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, DialogBorder)
    ) {
        Column(
            Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
                }
                if (!count.isNullOrBlank()) {
                    Box(
                        Modifier
                            .offset(x = 6.dp, y = (-4).dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(accent)
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(count, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                label,
                color = DialogText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MenuSectionLabel(title: String) {
    Text(
        title.uppercase(),
        color = DialogAccent,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 6.dp, top = 10.dp, bottom = 5.dp)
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
            .padding(horizontal = 6.dp, vertical = 9.dp),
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
                    .background(DialogPanel)
                    .border(1.dp, DialogBorder, RoundedCornerShape(999.dp))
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
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.History, null, tint = DialogAccent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("History", color = DialogText, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                if (entries.isNotEmpty()) {
                    Text("${entries.size}", color = DialogMuted, fontSize = 12.sp)
                }
            }
        },
        text = {
            Column(Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = filter,
                    onValueChange = { filter = it },
                    label = { Text("Search history", color = DialogMuted) },
                    placeholder = { Text("Filter by title or domain", color = DialogMuted, fontSize = 12.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, null, tint = DialogMuted, modifier = Modifier.size(18.dp)) },
                    trailingIcon = if (filter.isNotBlank()) {
                        {
                            IconButton(onClick = { filter = "" }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Clear, "Clear search", tint = DialogMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    } else null,
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = DialogText,
                        unfocusedTextColor = DialogText,
                        cursorColor = DialogAccent,
                        focusedBorderColor = DialogAccent,
                        unfocusedBorderColor = DialogBorder,
                        focusedLabelColor = DialogAccent,
                        unfocusedLabelColor = DialogMuted,
                        focusedPlaceholderColor = DialogMuted,
                        unfocusedPlaceholderColor = DialogMuted
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                if (filtered.isEmpty()) {
                    Text(
                        text = if (entries.isEmpty()) "No history entries yet." else "No history matching \"$filter\".",
                        color = DialogMuted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        Modifier.heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        grouped.forEach { (period, itemsInPeriod) ->
                            item(key = "hdr_$period") {
                                Text(
                                    period,
                                    color = DialogAccent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                                )
                            }
                            items(itemsInPeriod, key = { it.url }) { entry ->
                                Surface(
                                    onClick = { onOpenUrl(entry.url); onDismiss() },
                                    color = DialogPanel2,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, DialogBorder)
                                ) {
                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                entry.title.ifBlank { extractDisplayHost(entry.url) },
                                                color = DialogText,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                entry.url,
                                                color = DialogMuted,
                                                fontSize = 10.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteEntry(entry.url) },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(Icons.Default.Close, "Remove", tint = DialogMuted, modifier = Modifier.size(16.dp))
                                        }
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
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Workspaces, null, tint = DialogAccent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Edit workspace", color = DialogText, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Workspace name", color = DialogMuted) },
                    placeholder = { Text("e.g. Research, Work, Shopping", color = DialogMuted, fontSize = 12.sp) },
                    trailingIcon = if (name.isNotBlank()) {
                        {
                            IconButton(onClick = { name = "" }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Clear, "Clear", tint = DialogMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    } else null,
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = DialogText,
                        unfocusedTextColor = DialogText,
                        cursorColor = DialogAccent,
                        focusedBorderColor = DialogAccent,
                        unfocusedBorderColor = DialogBorder,
                        focusedLabelColor = DialogAccent,
                        unfocusedLabelColor = DialogMuted,
                        focusedPlaceholderColor = DialogMuted,
                        unfocusedPlaceholderColor = DialogMuted
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (canDelete) {
                    TextButton(onClick = { onDelete(); onDismiss() }) {
                        Text("Delete", color = SoulColors.Rose, fontWeight = FontWeight.SemiBold)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = DialogMuted)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isNotBlank()) {
                        onRename(trimmed)
                        onDismiss()
                    }
                }
            ) {
                Text(
                    "Save",
                    color = if (name.isNotBlank()) DialogAccent else DialogMuted.copy(alpha = 0.45f),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}
