package com.soulbrowser.app

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.mozilla.geckoview.StorageController
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ClearDataTimeRange(val label: String, val maxAgeMs: Long?) {
    LAST_HOUR("Last hour", 3_600_000L),
    LAST_24_HOURS("24 hours", 86_400_000L),
    LAST_7_DAYS("7 days", 7L * 86_400_000L),
    ALL_TIME("All time", null)
}

@Composable
private fun SheetDragHandle() {
    Box(
        Modifier
            .padding(vertical = 10.dp)
            .width(38.dp)
            .height(4.dp)
            .clip(CircleShape)
            .background(SoulColors.Border)
    )
}

@Composable
private fun SheetHeader(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    actionLabel: String = "Done",
    onAction: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = SoulColors.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = SoulColors.Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        TextButton(onClick = onAction) {
            Text(actionLabel, color = SoulColors.Lavender, fontWeight = FontWeight.SemiBold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserAgentPickerDialog(
    selected: UserAgentProfile,
    onSelect: (UserAgentProfile) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SoulColors.Panel,
        contentColor = SoulColors.Text,
        dragHandle = { SheetDragHandle() }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp)
        ) {
            SheetHeader(
                icon = Icons.Default.Public,
                tint = SoulColors.Lavender,
                title = "User-Agent Identity",
                subtitle = "Applied to active tab and new sessions",
                actionLabel = "Close",
                onAction = onDismiss
            )
            Spacer(Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                UserAgentProfile.entries.forEach { profile ->
                    val isSelected = selected == profile
                    val isDesktop = profile == UserAgentProfile.DESKTOP_LINUX || profile == UserAgentProfile.DESKTOP_CHROME
                    Surface(
                        onClick = { onSelect(profile); onDismiss() },
                        color = if (isSelected) SoulColors.Lavender.copy(alpha = 0.14f) else SoulColors.Panel2,
                        shape = RoundedCornerShape(15.dp),
                        border = BorderStroke(1.dp, if (isSelected) SoulColors.Lavender else SoulColors.Border)
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { onSelect(profile); onDismiss() }
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        profile.label,
                                        color = SoulColors.Text,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (isDesktop) {
                                        Spacer(Modifier.width(8.dp))
                                        Surface(
                                            color = SoulColors.Mint.copy(alpha = 0.15f),
                                            shape = RoundedCornerShape(999.dp)
                                        ) {
                                            Row(
                                                Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    Icons.Default.DesktopWindows,
                                                    contentDescription = null,
                                                    tint = SoulColors.Mint,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                                Spacer(Modifier.width(3.dp))
                                                Text(
                                                    "Desktop",
                                                    color = SoulColors.Mint,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    profile.overrideString ?: "Native GeckoView mobile user-agent",
                                    color = SoulColors.Muted,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isSelected) {
                                Box(
                                    Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(SoulColors.Lavender),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClearBrowsingDataDialog(
    onClearHistory: () -> Unit,
    onClearCaches: () -> Unit,
    onClearAllData: () -> Unit,
    onDismiss: () -> Unit,
    onClearCookiesAndSiteData: (() -> Unit)? = null,
    onCloseAllTabs: (() -> Unit)? = null,
    onClearHistoryRange: ((ClearDataTimeRange) -> Unit)? = null
) {
    val context = LocalContext.current
    var selectedRange by remember { mutableStateOf(ClearDataTimeRange.ALL_TIME) }
    var clearHistory by remember { mutableStateOf(true) }
    var clearCaches by remember { mutableStateOf(true) }
    var clearCookies by remember { mutableStateOf(false) }
    var closeOpenTabs by remember { mutableStateOf(false) }

    val anythingSelected = clearHistory || clearCaches || clearCookies || closeOpenTabs

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SoulColors.Panel,
        contentColor = SoulColors.Text,
        dragHandle = { SheetDragHandle() }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp)
        ) {
            SheetHeader(
                icon = Icons.Default.DeleteSweep,
                tint = SoulColors.Rose,
                title = "Clear Browsing Data",
                subtitle = "Choose time range and data categories",
                actionLabel = "Cancel",
                onAction = onDismiss
            )

            Spacer(Modifier.height(14.dp))
            Text(
                "TIME RANGE",
                color = SoulColors.Lavender,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ClearDataTimeRange.entries.forEach { range ->
                    val selected = selectedRange == range
                    Surface(
                        onClick = { selectedRange = range },
                        color = if (selected) SoulColors.Lavender.copy(alpha = 0.18f) else SoulColors.Panel2,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (selected) SoulColors.Lavender else SoulColors.Border)
                    ) {
                        Text(
                            range.label,
                            color = if (selected) SoulColors.Text else SoulColors.Muted,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Surface(
                color = SoulColors.Panel2,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, SoulColors.Border)
            ) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)) {
                    CheckOptionRow(
                        title = "Browsing history",
                        subtitle = if (selectedRange == ClearDataTimeRange.ALL_TIME) {
                            "Saved page titles and visited URLs"
                        } else {
                            "Remove entries from ${selectedRange.label.lowercase(Locale.US)}"
                        },
                        checked = clearHistory
                    ) { clearHistory = it }
                    CheckOptionRow(
                        title = "Cached images & files",
                        subtitle = "Temporary web assets and scripts",
                        checked = clearCaches
                    ) { clearCaches = it }
                    CheckOptionRow(
                        title = "Cookies & site data",
                        subtitle = "Signs you out of sites without closing tabs",
                        checked = clearCookies
                    ) { clearCookies = it }
                    CheckOptionRow(
                        title = "Close all open tabs",
                        subtitle = "Closes open workspace tabs and starts fresh",
                        checked = closeOpenTabs
                    ) { closeOpenTabs = it }
                }
            }

            if (clearCookies || closeOpenTabs) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = SoulColors.Rose.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SoulColors.Rose.copy(alpha = 0.35f))
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Warning, null, tint = SoulColors.Rose, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            when {
                                clearCookies && closeOpenTabs -> "You will be signed out of sites and all open tabs will close."
                                clearCookies -> "You will be signed out of active website sessions. Open tabs remain."
                                else -> "All open tabs will close immediately."
                            },
                            color = SoulColors.TextSub,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Cancel", color = SoulColors.Text)
                }
                Button(
                    onClick = {
                        val legacyNukeFallback = closeOpenTabs && onCloseAllTabs == null
                        if (legacyNukeFallback) {
                            onClearAllData()
                        } else {
                            if (clearHistory) {
                                if (onClearHistoryRange != null) {
                                    onClearHistoryRange(selectedRange)
                                } else {
                                    onClearHistory()
                                }
                            }
                            if (clearCaches) {
                                onClearCaches()
                            }
                            if (clearCookies) {
                                if (onClearCookiesAndSiteData != null) {
                                    onClearCookiesAndSiteData()
                                } else {
                                    val runtime = (context.applicationContext as? SoulApplication)?.geckoRuntime
                                    if (runtime != null) {
                                        val flags = StorageController.ClearFlags.COOKIES or
                                            StorageController.ClearFlags.DOM_STORAGES
                                        runtime.storageController.clearData(flags).accept(
                                            {
                                                Toast.makeText(
                                                    context,
                                                    "Cookies & site data cleared",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            },
                                            {}
                                        )
                                    }
                                }
                            }
                            if (closeOpenTabs) {
                                onCloseAllTabs?.invoke()
                            }
                        }
                        onDismiss()
                    },
                    enabled = anythingSelected,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SoulColors.Rose,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Clear selected", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun CheckOptionRow(title: String, subtitle: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onChecked(!checked) }
            .padding(horizontal = 4.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onChecked)
        Spacer(Modifier.width(6.dp))
        Column {
            Text(title, color = SoulColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = SoulColors.Muted, fontSize = 11.5.sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflinePagesDialog(
    snapshots: List<File>,
    onOpenSnapshot: (File) -> Unit,
    onDeleteSnapshot: (File) -> Unit,
    onDismiss: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SoulColors.Panel,
        contentColor = SoulColors.Text,
        dragHandle = { SheetDragHandle() }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp)
        ) {
            SheetHeader(
                icon = Icons.Default.FolderOpen,
                tint = SoulColors.Mint,
                title = "Offline Saved Pages (${snapshots.size})",
                subtitle = "Archived HTML pages available without internet",
                actionLabel = "Close",
                onAction = onDismiss
            )

            Spacer(Modifier.height(14.dp))
            if (snapshots.isEmpty()) {
                Surface(
                    color = SoulColors.Panel2,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, SoulColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.FolderOpen, null, tint = SoulColors.Muted, modifier = Modifier.size(30.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("No offline snapshots yet", color = SoulColors.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Use \"Save Page\" in the menu while viewing a page to archive it for offline reading.",
                            color = SoulColors.Muted,
                            fontSize = 12.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxWidth().heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(snapshots, key = { it.absolutePath }) { file ->
                        val sizeKb = (file.length() / 1024).coerceAtLeast(1)
                        val savedDate = dateFormat.format(Date(file.lastModified()))
                        Surface(
                            onClick = { onOpenSnapshot(file); onDismiss() },
                            color = SoulColors.Panel2,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, SoulColors.Border)
                        ) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(SoulColors.Mint.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.FolderOpen, null, tint = SoulColors.Mint, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        file.nameWithoutExtension,
                                        color = SoulColors.Text,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "$sizeKb KB · Saved $savedDate",
                                        color = SoulColors.Muted,
                                        fontSize = 11.sp
                                    )
                                }
                                IconButton(onClick = { onDeleteSnapshot(file) }, modifier = Modifier.size(34.dp)) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "Delete",
                                        tint = SoulColors.Rose,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomSearchEnginesDialog(
    engines: List<CustomSearchEngine>,
    onSaveList: (List<CustomSearchEngine>) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var keyword by remember { mutableStateOf("") }
    var template by remember { mutableStateOf("https://search.brave.com/search?q=%s") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val tfColors = OutlinedTextFieldDefaults.colors(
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SoulColors.Panel,
        contentColor = SoulColors.Text,
        dragHandle = { SheetDragHandle() }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp)
        ) {
            SheetHeader(
                icon = Icons.Default.Search,
                tint = SoulColors.Mint,
                title = "Custom Search Bangs",
                subtitle = "Type !<keyword> <query> in the address bar (e.g. !b cats)",
                actionLabel = "Done",
                onAction = onDismiss
            )

            Spacer(Modifier.height(14.dp))
            Surface(
                color = SoulColors.Panel2,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, SoulColors.Border)
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Text(
                        "ADD SEARCH BANG",
                        color = SoulColors.Lavender,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; validationError = null },
                        label = { Text("Engine name") },
                        placeholder = { Text("e.g. Brave Search") },
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = keyword,
                        onValueChange = { keyword = it; validationError = null },
                        label = { Text("Bang keyword (without !)") },
                        placeholder = { Text("e.g. b") },
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = template,
                        onValueChange = { template = it; validationError = null },
                        label = { Text("URL template (%s)") },
                        placeholder = { Text("https://example.com/search?q=%s") },
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (validationError != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(validationError!!, color = SoulColors.Rose, fontSize = 11.5.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            val cleanName = name.trim()
                            val kw = keyword.trim().removePrefix("!").lowercase(Locale.US)
                            val tpl = template.trim()
                            when {
                                cleanName.isBlank() -> validationError = "Enter an engine name."
                                kw.isBlank() || kw.any(Char::isWhitespace) -> validationError = "Enter a single-word keyword."
                                "%s" !in tpl || !isHttpUrl(tpl.replace("%s", "test")) ->
                                    validationError = "Template must be a valid http(s) URL containing %s."
                                else -> {
                                    onSaveList(
                                        engines.filterNot { it.keyword.equals(kw, ignoreCase = true) } +
                                            CustomSearchEngine(cleanName, kw, tpl)
                                    )
                                    name = ""
                                    keyword = ""
                                    validationError = null
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SoulColors.Lavender,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Search Bang", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                "SAVED CUSTOM BANGS (${engines.size})",
                color = SoulColors.Lavender,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            if (engines.isEmpty()) {
                Text(
                    "No custom search bangs added yet.",
                    color = SoulColors.Muted,
                    fontSize = 12.5.sp,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    engines.forEach { item ->
                        Surface(
                            color = SoulColors.Panel2,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, SoulColors.Border)
                        ) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = SoulColors.Lavender.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        "!${item.keyword}",
                                        color = SoulColors.Lavender,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        item.name,
                                        color = SoulColors.Text,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        item.urlTemplate,
                                        color = SoulColors.Muted,
                                        fontSize = 10.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { onSaveList(engines.filterNot { it.keyword == item.keyword }) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Default.Close, "Remove", tint = SoulColors.Rose, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                "BUILT-IN BANGS",
                color = SoulColors.Muted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "!g Google · !ddg DuckDuckGo · !yt YouTube · !w Wikipedia · !gh GitHub · !r Reddit · !so StackOverflow · !maps Maps · !tr Translate · !npm · !pypi · !arch",
                color = SoulColors.Muted,
                fontSize = 11.5.sp,
                lineHeight = 16.sp
            )
        }
    }
}
