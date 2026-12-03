package com.soulbrowser.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val DEFAULT_BOTTOM_BAR_ORDER = listOf(
    "sidebar",
    "back",
    "forward",
    "containers",
    "workspaces",
    "new_tab"
)

private fun normalizeBottomBarOrder(rawOrder: List<String>): List<String> {
    val validKeys = DEFAULT_BOTTOM_BAR_ORDER.toSet()
    val cleaned = rawOrder
        .asSequence()
        .map { it.trim() }
        .filter { it in validKeys && it != "tabs" }
        .distinct()
        .toMutableList()
    for (fallback in DEFAULT_BOTTOM_BAR_ORDER) {
        if (fallback !in cleaned) {
            cleaned.add(fallback)
        }
    }
    return cleaned
}

private fun bottomBarItemLabel(itemId: String): String = when (itemId) {
    "sidebar" -> "Sidebar"
    "back" -> "Back"
    "forward" -> "Forward"
    "containers" -> "Containers"
    "workspaces" -> "Workspaces"
    "new_tab" -> "New Tab"
    else -> itemId
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ZenBottomNavigationPill(
    compactMode: Boolean,
    isDarkMode: Boolean,
    canStepBack: Boolean,
    canGoForward: Boolean,
    activeContainer: BrowserContainer,
    activeWorkspace: BrowserWorkspace,
    workspaceAccent: Color,
    @Suppress("UNUSED_PARAMETER") workspaceTabCount: Int = 0,
    onOpenSidebar: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onOpenContainers: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onHome: () -> Unit = {},
    onOpenWorkspaces: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onOpenTabs: () -> Unit = {},
    onNewTab: () -> Unit,
    buttonOrder: List<String> = DEFAULT_BOTTOM_BAR_ORDER,
    onUpdateOrder: (List<String>) -> Unit = {}
) {
    val navBtnSize = if (compactMode) 40.dp else 46.dp
    val haptics = LocalHapticFeedback.current
    val normalizedOrder = remember(buttonOrder) { normalizeBottomBarOrder(buttonOrder) }
    var localOrder by remember(normalizedOrder) { mutableStateOf(normalizedOrder) }
    var editingItemId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(localOrder) {
        if (editingItemId != null && editingItemId !in localOrder) {
            editingItemId = null
        }
    }

    Column(Modifier.fillMaxWidth()) {
        AnimatedVisibility(
            visible = editingItemId != null,
            enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
            exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom)
        ) {
            val currentId = editingItemId
            val currentIdx = if (currentId != null) localOrder.indexOf(currentId) else -1
            val canMoveLeft = currentIdx > 0
            val canMoveRight = currentIdx in 0 until localOrder.lastIndex

            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = if (isDarkMode) Color(0xCC1F1538) else Color(0xE6FFFFFF),
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isDarkMode) workspaceAccent.copy(alpha = 0.45f) else SoulColors.Lavender.copy(alpha = 0.3f)
                    ),
                    shadowElevation = 6.dp
                ) {
                    Row(
                        Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable(enabled = canMoveLeft) {
                                    if (currentId != null && currentIdx > 0) {
                                        val updated = localOrder.toMutableList().apply {
                                            val prev = this[currentIdx - 1]
                                            this[currentIdx - 1] = this[currentIdx]
                                            this[currentIdx] = prev
                                        }
                                        localOrder = updated
                                        editingItemId = currentId
                                        onUpdateOrder(updated)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                "Shift Left",
                                tint = if (canMoveLeft) SoulColors.Text else SoulColors.Muted.copy(alpha = 0.35f),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Text(
                            text = currentId?.let { bottomBarItemLabel(it) } ?: "",
                            color = SoulColors.Text,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )

                        Box(
                            Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable(enabled = canMoveRight) {
                                    if (currentId != null && currentIdx in 0 until localOrder.lastIndex) {
                                        val updated = localOrder.toMutableList().apply {
                                            val next = this[currentIdx + 1]
                                            this[currentIdx + 1] = this[currentIdx]
                                            this[currentIdx] = next
                                        }
                                        localOrder = updated
                                        editingItemId = currentId
                                        onUpdateOrder(updated)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                "Shift Right",
                                tint = if (canMoveRight) SoulColors.Text else SoulColors.Muted.copy(alpha = 0.35f),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Box(
                            Modifier
                                .width(1.dp)
                                .height(16.dp)
                                .background(SoulColors.Border.copy(alpha = 0.7f))
                        )

                        Box(
                            Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    localOrder = DEFAULT_BOTTOM_BAR_ORDER
                                    onUpdateOrder(DEFAULT_BOTTOM_BAR_ORDER)
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Reset",
                                color = SoulColors.Muted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Row(
                            Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isDarkMode) workspaceAccent.copy(alpha = 0.22f)
                                    else SoulColors.Lavender.copy(alpha = 0.14f)
                                )
                                .clickable { editingItemId = null }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                Icons.Default.Check,
                                "Done",
                                tint = if (isDarkMode) workspaceAccent else SoulColors.Lavender,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Done",
                                color = if (isDarkMode) workspaceAccent else SoulColors.Lavender,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = if (compactMode) 2.dp else 4.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(if (isDarkMode) Color(0x38140D26) else Color(0x45FFFFFF))
                .border(
                    1.dp,
                    if (isDarkMode) workspaceAccent.copy(alpha = 0.25f) else Color(0x3094A3B8),
                    RoundedCornerShape(26.dp)
                )
                .padding(horizontal = 6.dp, vertical = if (compactMode) 4.dp else 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val iconTint = if (isDarkMode) workspaceAccent else SoulColors.Lavender
            localOrder.forEach { itemId ->
                key(itemId) {
                    val isEditing = editingItemId == itemId
                    val onItemClick: () -> Unit = when (itemId) {
                        "sidebar" -> onOpenSidebar
                        "back" -> {
                            if (canStepBack) onBack()
                        }
                        "forward" -> {
                            if (canGoForward) onForward()
                        }
                        "containers" -> onOpenContainers
                        "workspaces" -> onOpenWorkspaces
                        "new_tab" -> onNewTab
                        else -> {}
                    }

                    Box(
                        modifier = Modifier
                            .size(navBtnSize)
                            .clip(CircleShape)
                            .then(
                                if (isEditing) {
                                    Modifier
                                        .background(iconTint.copy(alpha = 0.18f))
                                        .border(1.2.dp, iconTint.copy(alpha = 0.65f), CircleShape)
                                } else {
                                    Modifier
                                }
                            )
                            .combinedClickable(
                                onClick = onItemClick,
                                onLongClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    editingItemId = itemId
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        when (itemId) {
                            "sidebar" -> Icon(
                                Icons.Default.ViewSidebar,
                                "Zen Sidebar",
                                tint = iconTint,
                                modifier = Modifier.size(23.dp)
                            )
                            "back" -> Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                "Back",
                                tint = if (canStepBack) SoulColors.Text else SoulColors.Muted.copy(alpha = 0.4f),
                                modifier = Modifier.size(23.dp)
                            )
                            "forward" -> Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                "Forward",
                                tint = if (canGoForward) SoulColors.Text else SoulColors.Muted.copy(alpha = 0.4f),
                                modifier = Modifier.size(23.dp)
                            )
                            "containers" -> Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Layers,
                                    "Containers",
                                    tint = Color(activeContainer.color),
                                    modifier = Modifier.size(23.dp)
                                )
                                Box(
                                    Modifier
                                        .size(7.dp)
                                        .align(Alignment.BottomEnd)
                                        .clip(CircleShape)
                                        .background(Color(activeContainer.color))
                                )
                            }
                            "workspaces" -> Icon(
                                Icons.Default.Workspaces,
                                "Workspaces (${activeWorkspace.name})",
                                tint = iconTint,
                                modifier = Modifier.size(23.dp)
                            )
                            "new_tab" -> Icon(
                                Icons.Default.Add,
                                "New Tab",
                                tint = SoulColors.Lavender,
                                modifier = Modifier.size(25.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun BrowserOmniboxSection(
    activeTab: SoulTab?,
    address: String,
    isAddressFocused: Boolean,
    isBottomMode: Boolean,
    compactMode: Boolean,
    trackingProtection: Boolean,
    isSecure: Boolean,
    isPrivatePage: Boolean,
    isBookmarked: Boolean,
    blockedCount: Int,
    workspaceTabCount: Int,
    customSearchEngines: List<CustomSearchEngine>,
    searchSuggestions: List<String>,
    onAddressChange: (String) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    onSubmitAddress: () -> Unit,
    onApplySuggestion: (String) -> Unit,
    onSwipeTabDelta: (Int) -> Unit,
    onOpenSidebar: () -> Unit,
    onOpenPrivacyShield: (UrlThreatReport?) -> Unit,
    onToggleBookmark: () -> Unit,
    onReloadOrStop: () -> Unit,
    onLaunchQr: () -> Unit,
    onLaunchVoice: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenMenu: () -> Unit,
    omniboxCalculatorEnabled: Boolean = true,
    swipeToolbarToSwitchTabs: Boolean = true,
    phishingGuardEnabled: Boolean = true
) {
    val calcResult = remember(address, isAddressFocused, omniboxCalculatorEnabled) {
        if (omniboxCalculatorEnabled && isAddressFocused && address.isNotBlank()) {
            OmniboxCalculator.evaluate(address)
        } else {
            null
        }
    }
    val threatReport = remember(activeTab?.url, phishingGuardEnabled) {
        if (phishingGuardEnabled) {
            activeTab?.url?.takeIf { isHttpUrl(it) }?.let { PhishingUrlGuard.inspect(it) }
        } else {
            null
        }
    }

    val helpersBlock: @Composable () -> Unit = {
        if (calcResult != null) {
            Surface(
                onClick = { onApplySuggestion(calcResult) },
                color = SoulColors.Panel,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SoulColors.Mint.copy(alpha = 0.7f)),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Calculate, null, tint = SoulColors.Mint, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("= $calcResult", color = SoulColors.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(6.dp))
                    Text("· Tap to calculate", color = SoulColors.Muted, fontSize = 11.sp)
                }
            }
        } else if (isAddressFocused && address.startsWith("!")) {
            Surface(
                color = SoulColors.Panel,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SoulColors.Border),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .fillMaxWidth()
            ) {
                val customHints = customSearchEngines.take(4).joinToString(" · ") { "!${it.keyword} (${it.name})" }
                val hintText = buildString {
                    append("Bang engines: !g (Google) · !yt (YouTube) · !gh (GitHub) · !w (Wiki) · !ddg · !so · !r")
                    if (customHints.isNotBlank()) append(" · $customHints")
                }
                Text(
                    hintText,
                    color = SoulColors.Lavender,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        } else if (isAddressFocused && searchSuggestions.isNotEmpty()) {
            LazyColumn(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp)
                    .padding(horizontal = 16.dp, vertical = 2.dp)
                    .shadow(4.dp, RoundedCornerShape(14.dp))
                    .clip(RoundedCornerShape(14.dp))
                    .background(SoulColors.Panel)
                    .border(1.dp, SoulColors.Border, RoundedCornerShape(14.dp))
                    .padding(vertical = 4.dp)
            ) {
                items(searchSuggestions) { suggestion ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onApplySuggestion(suggestion) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Search, null, tint = SoulColors.Muted, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(suggestion, color = SoulColors.Text, fontSize = 13.sp)
                    }
                }
            }
        }
    }

    val progressBar: @Composable () -> Unit = {
        if (activeTab?.isLoading == true && activeTab.url != "about:blank") {
            LinearProgressIndicator(
                progress = { activeTab.progress.coerceIn(0, 100) / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 2.dp)
                    .height(2.dp)
                    .clip(RoundedCornerShape(1.dp)),
                color = SoulColors.Lavender,
                trackColor = SoulColors.Panel2
            )
        }
    }

    Column(Modifier.fillMaxWidth()) {
        if (isBottomMode) {
            helpersBlock()
            progressBar()
        }

        var dragAccum by remember { mutableFloatStateOf(0f) }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = if (compactMode) 3.dp else 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onOpenSidebar, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.ViewSidebar, "Zen Sidebar", tint = SoulColors.TextSub, modifier = Modifier.size(20.dp))
            }

            // Address / Search Pill (swipe horizontally to switch tabs - Firefox Mobile)
            Row(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
                    .shadow(2.dp, RoundedCornerShape(20.dp))
                    .clip(RoundedCornerShape(20.dp))
                    .background(SoulColors.Panel)
                    .border(
                        1.dp,
                        if (isPrivatePage) SoulColors.Rose.copy(alpha = 0.55f) else SoulColors.Border,
                        RoundedCornerShape(20.dp)
                    )
                    .pointerInput(isAddressFocused, swipeToolbarToSwitchTabs) {
                        if (!isAddressFocused && swipeToolbarToSwitchTabs) {
                            detectHorizontalDragGestures(
                                onDragStart = { dragAccum = 0f },
                                onDragEnd = {
                                    when {
                                        dragAccum > 70f -> onSwipeTabDelta(-1)
                                        dragAccum < -70f -> onSwipeTabDelta(1)
                                    }
                                    dragAccum = 0f
                                },
                                onDragCancel = { dragAccum = 0f },
                                onHorizontalDrag = { _, delta -> dragAccum += delta }
                            )
                        }
                    }
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { onOpenPrivacyShield(threatReport) }, modifier = Modifier.size(28.dp)) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        when {
                            threatReport?.isSuspicious == true -> Icon(
                                Icons.Default.Warning, "Suspicious link", tint = SoulColors.Amber, modifier = Modifier.size(15.dp)
                            )
                            activeTab?.let { isHttpsUrl(it.url) } == true -> Icon(
                                Icons.Default.Lock,
                                "HTTPS",
                                tint = if (isSecure) SoulColors.Mint else SoulColors.Lavender,
                                modifier = Modifier.size(15.dp)
                            )
                            else -> Icon(
                                Icons.Default.Shield,
                                "Privacy Shield",
                                tint = if (trackingProtection) SoulColors.Lavender else SoulColors.Muted,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        if (blockedCount > 0) {
                            Box(Modifier.size(7.dp).clip(CircleShape).background(SoulColors.Rose))
                        }
                    }
                }

                BasicTextField(
                    value = address,
                    onValueChange = onAddressChange,
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 8.dp)
                        .onFocusChanged { onFocusChange(it.isFocused) },
                    singleLine = true,
                    cursorBrush = SolidColor(SoulColors.Lavender),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmitAddress() }),
                    textStyle = TextStyle(color = SoulColors.Text, fontSize = 13.5.sp),
                    decorationBox = { inner ->
                        if (address.isEmpty()) {
                            Text("Search or URL", color = SoulColors.Muted, fontSize = 13.5.sp)
                        }
                        inner()
                    }
                )

                if (isAddressFocused && address.isNotEmpty()) {
                    IconButton(onClick = { onAddressChange("") }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Clear, "Clear", tint = SoulColors.Muted, modifier = Modifier.size(15.dp))
                    }
                    IconButton(onClick = onSubmitAddress, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, "Go", tint = SoulColors.Lavender, modifier = Modifier.size(16.dp))
                    }
                } else if (activeTab != null && activeTab.url != "about:blank" && isHttpUrl(activeTab.url)) {
                    IconButton(enabled = !isPrivatePage, onClick = onToggleBookmark, modifier = Modifier.size(28.dp)) {
                        Icon(
                            Icons.Default.Star,
                            "Bookmark",
                            tint = when {
                                isPrivatePage -> SoulColors.Muted.copy(alpha = 0.35f)
                                isBookmarked -> SoulColors.Amber
                                else -> SoulColors.Muted
                            },
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(onClick = onReloadOrStop, modifier = Modifier.size(28.dp)) {
                        Icon(
                            if (activeTab.isLoading) Icons.Default.Close else Icons.Default.Refresh,
                            if (activeTab.isLoading) "Stop" else "Reload",
                            tint = SoulColors.Text,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else {
                    IconButton(onClick = onLaunchQr, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.QrCodeScanner, "Scan QR", tint = SoulColors.Muted, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onLaunchVoice, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Mic, "Voice search", tint = SoulColors.Muted, modifier = Modifier.size(16.dp))
                    }
                }
            }

            IconButton(onClick = onOpenTabs, modifier = Modifier.size(36.dp)) {
                Box(
                    Modifier
                        .size(22.dp)
                        .border(1.5.dp, SoulColors.Text, RoundedCornerShape(5.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (workspaceTabCount > 99) "99+" else "$workspaceTabCount",
                        color = SoulColors.Text,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            IconButton(onClick = onOpenMenu, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.MoreVert, "Menu", tint = SoulColors.Text, modifier = Modifier.size(20.dp))
            }
        }

        if (!isBottomMode) {
            helpersBlock()
            progressBar()
        }
    }
}
