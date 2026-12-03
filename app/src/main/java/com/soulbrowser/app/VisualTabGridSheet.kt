package com.soulbrowser.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisualTabGridSheet(
    tabs: List<SoulTab>,
    containers: List<BrowserContainer>,
    activeTabId: String?,
    activeWorkspaceName: String = "Workspace",
    recentlyClosedCount: Int = 0,
    onSelectTab: (SoulTab) -> Unit,
    onCloseTab: (SoulTab) -> Unit,
    onTogglePinTab: (SoulTab) -> Unit = {},
    onSplitWithTab: (SoulTab) -> Unit = {},
    onReopenClosed: () -> Unit = {},
    onCloseAllTabs: (privateOnly: Boolean) -> Unit = {},
    onNewTab: () -> Unit = {},
    onNewPrivateTab: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val privateContainerIds = remember(containers) {
        containers.filter { it.isPrivate }.map { it.id }.toSet()
    }
    val initialPrivate = remember(tabs, activeTabId, privateContainerIds) {
        tabs.firstOrNull { it.id == activeTabId }?.containerId in privateContainerIds
    }
    var showPrivate by remember { mutableStateOf(initialPrivate) }
    var isGridView by remember { mutableStateOf(true) }

    val normalTabs = remember(tabs, privateContainerIds) {
        tabs.filterNot { it.containerId in privateContainerIds }
    }
    val privateTabs = remember(tabs, privateContainerIds) {
        tabs.filter { it.containerId in privateContainerIds }
    }
    val displayedTabs = if (showPrivate) privateTabs else normalTabs
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SoulColors.Ink
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp)
                .padding(bottom = 24.dp)
        ) {
            // Firefox Mobile style Normal / Private segmented switcher + Actions
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(SoulColors.Panel)
                        .border(1.dp, SoulColors.Border, RoundedCornerShape(14.dp))
                        .padding(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TabTrayModeChip(
                        selected = !showPrivate,
                        icon = Icons.Default.Tab,
                        label = "$activeWorkspaceName (${normalTabs.size})",
                        accent = SoulColors.Lavender
                    ) { showPrivate = false }
                    Spacer(Modifier.width(4.dp))
                    TabTrayModeChip(
                        selected = showPrivate,
                        icon = Icons.Default.VisibilityOff,
                        label = "Private (${privateTabs.size})",
                        accent = SoulColors.Rose
                    ) { showPrivate = true }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (recentlyClosedCount > 0) {
                        IconButton(
                            onClick = onReopenClosed,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Default.Restore, "Reopen closed tab", tint = SoulColors.Mint, modifier = Modifier.size(19.dp))
                        }
                    }
                    IconButton(
                        onClick = { isGridView = !isGridView },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            if (isGridView) Icons.Default.ViewAgenda else Icons.Default.GridView,
                            "Toggle tab layout",
                            tint = SoulColors.TextSub,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (displayedTabs.isNotEmpty()) {
                        IconButton(
                            onClick = { onCloseAllTabs(showPrivate) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Default.DeleteSweep, "Close tabs", tint = SoulColors.Rose, modifier = Modifier.size(19.dp))
                        }
                    }
                }
            }

            // Primary New Tab CTA
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (showPrivate) "Private Browsing Tabs" else "Open Tabs (${displayedTabs.size})",
                    color = SoulColors.Text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Button(
                    onClick = {
                        if (showPrivate) onNewPrivateTab() else onNewTab()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (showPrivate) SoulColors.Rose else SoulColors.Lavender
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(
                        if (showPrivate) Icons.Default.VisibilityOff else Icons.Default.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (showPrivate) "New Private Tab" else "New Tab",
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (displayedTabs.isEmpty()) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(SoulColors.Panel)
                        .border(1.dp, SoulColors.Border, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            if (showPrivate) Icons.Default.VisibilityOff else Icons.Default.Tab,
                            null,
                            tint = SoulColors.Muted,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (showPrivate) "No private tabs open" else "No open tabs in this space",
                            color = SoulColors.Muted,
                            fontSize = 13.sp
                        )
                    }
                }
            } else if (isGridView) {
                LazyVerticalGrid(
                    GridCells.Fixed(2),
                    Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(displayedTabs, key = { it.id }) { tab ->
                        val current = tab.id == activeTabId
                        val container = containers.firstOrNull { it.id == tab.containerId }
                        val isPrivateTab = container?.isPrivate == true
                        val containerColor = Color(container?.color ?: 0xFF6366F1)
                        val thumb = remember(tab.id, isPrivateTab) {
                            if (isPrivateTab) null else TabThumbnailCache.get(tab.id)?.asImageBitmap()
                        }

                        Column(
                            Modifier
                                .height(182.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(SoulColors.Panel)
                                .border(
                                    width = if (current) 2.dp else 1.dp,
                                    color = if (current) (if (showPrivate) SoulColors.Rose else SoulColors.Lavender) else SoulColors.Border,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    onSelectTab(tab)
                                    onDismiss()
                                }
                        ) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .background(SoulColors.Panel2)
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(containerColor)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (isPrivateTab) "Private Tab (Locked)" else tab.title.ifBlank { "New Tab" },
                                    color = SoulColors.Text,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onTogglePinTab(tab) },
                                    modifier = Modifier.size(20.dp)
                                ) {
                                    Icon(
                                        Icons.Default.PushPin,
                                        "Pin",
                                        tint = if (tab.isPinned) SoulColors.Lavender else SoulColors.Muted.copy(alpha = 0.55f),
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                if (!current) {
                                    IconButton(
                                        onClick = {
                                            onSplitWithTab(tab)
                                            onDismiss()
                                        },
                                        modifier = Modifier.size(20.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.VerticalSplit,
                                            "Split view",
                                            tint = SoulColors.Mint,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onCloseTab(tab) },
                                    modifier = Modifier.size(20.dp)
                                ) {
                                    Icon(Icons.Default.Close, "Close", tint = SoulColors.Muted, modifier = Modifier.size(13.dp))
                                }
                            }
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                if (isPrivateTab) {
                                    Column(
                                        Modifier.padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            Icons.Default.Lock,
                                            contentDescription = "Locked",
                                            tint = SoulColors.Rose,
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            "Verify to view",
                                            color = SoulColors.Muted,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                } else if (thumb != null) {
                                    Image(thumb, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                } else {
                                    Column(
                                        Modifier.padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(
                                            Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(containerColor.copy(alpha = 0.16f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                (extractDisplayHost(tab.url).ifBlank { tab.title }).take(1).uppercase(),
                                                color = containerColor,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            extractDisplayHost(tab.url).ifBlank { "Ether Browser" },
                                            color = SoulColors.Muted,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (tab.isHibernated) {
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.65f),
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(6.dp)
                                    ) {
                                        Text(
                                            "Sleeping",
                                            color = Color.White,
                                            fontSize = 9.sp,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(displayedTabs, key = { it.id }) { tab ->
                        val current = tab.id == activeTabId
                        val container = containers.firstOrNull { it.id == tab.containerId }
                        val isPrivateTab = container?.isPrivate == true
                        val containerColor = Color(container?.color ?: 0xFF6366F1)
                        Surface(
                            onClick = { onSelectTab(tab); onDismiss() },
                            color = SoulColors.Panel,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                if (current) 1.5.dp else 1.dp,
                                if (current) (if (showPrivate) SoulColors.Rose else SoulColors.Lavender) else SoulColors.Border
                            )
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(Modifier.size(9.dp).clip(CircleShape).background(containerColor))
                                Spacer(Modifier.width(10.dp))
                                if (isPrivateTab) {
                                    Icon(
                                        Icons.Default.Lock,
                                        contentDescription = "Locked",
                                        tint = SoulColors.Rose,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        if (isPrivateTab) "Private Tab (Locked)" else tab.title.ifBlank { "New Tab" },
                                        color = SoulColors.Text,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        if (isPrivateTab) "Locked · Verify to view" else extractDisplayHost(tab.url).ifBlank { "New Tab" },
                                        color = SoulColors.Muted,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onTogglePinTab(tab) }, modifier = Modifier.size(30.dp)) {
                                    Icon(
                                        Icons.Default.PushPin,
                                        "Pin",
                                        tint = if (tab.isPinned) SoulColors.Lavender else SoulColors.Muted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                if (!current) {
                                    IconButton(
                                        onClick = { onSplitWithTab(tab); onDismiss() },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Default.VerticalSplit, "Split view", tint = SoulColors.Mint, modifier = Modifier.size(16.dp))
                                    }
                                }
                                IconButton(onClick = { onCloseTab(tab) }, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.Default.Close, "Close", tint = SoulColors.Muted, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabTrayModeChip(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (selected) accent.copy(alpha = 0.2f) else Color.Transparent,
        shape = RoundedCornerShape(11.dp)
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = if (selected) accent else SoulColors.Muted, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                label,
                color = if (selected) SoulColors.Text else SoulColors.Muted,
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}
