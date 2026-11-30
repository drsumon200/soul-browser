package com.soulbrowser.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

@Composable
fun UserAgentPickerDialog(
    selected: UserAgentProfile,
    onSelect: (UserAgentProfile) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SoulColors.Panel,
        title = { Text("User-Agent Profile", color = SoulColors.Text, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    "Choose how websites identify Soul Browser for the active tab and new sessions.",
                    color = SoulColors.Muted,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(10.dp))
                UserAgentProfile.entries.forEach { profile ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(profile); onDismiss() }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selected == profile, onClick = { onSelect(profile); onDismiss() })
                        Spacer(Modifier.width(8.dp))
                        Text(profile.label, color = SoulColors.Text, fontSize = 14.sp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = SoulColors.Lavender) }
        }
    )
}

@Composable
fun ClearBrowsingDataDialog(
    onClearHistory: () -> Unit,
    onClearCaches: () -> Unit,
    onClearAllData: () -> Unit,
    onDismiss: () -> Unit
) {
    var clearHistory by remember { mutableStateOf(true) }
    var clearCaches by remember { mutableStateOf(true) }
    var clearCookiesAndTabs by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SoulColors.Panel,
        title = { Text("Clear Browsing Data", color = SoulColors.Text, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.fillMaxWidth()) {
                CheckOptionRow("Browsing history", "Saved page titles and visited URLs", clearHistory) { clearHistory = it }
                CheckOptionRow("Cached images & files", "Temporary web files and scripts", clearCaches) { clearCaches = it }
                CheckOptionRow("Cookies, site data & open tabs", "Logs you out of sites and resets tabs", clearCookiesAndTabs) { clearCookiesAndTabs = it }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = SoulColors.Muted) }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (clearCookiesAndTabs) {
                        onClearAllData()
                    } else {
                        if (clearHistory) onClearHistory()
                        if (clearCaches) onClearCaches()
                    }
                    onDismiss()
                }
            ) {
                Text("Clear selected", color = SoulColors.Rose, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun CheckOptionRow(title: String, subtitle: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onChecked(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onChecked)
        Spacer(Modifier.width(6.dp))
        Column {
            Text(title, color = SoulColors.Text, fontSize = 14.sp)
            Text(subtitle, color = SoulColors.Muted, fontSize = 11.sp)
        }
    }
}

@Composable
fun OfflinePagesDialog(
    snapshots: List<File>,
    onOpenSnapshot: (File) -> Unit,
    onDeleteSnapshot: (File) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SoulColors.Panel,
        title = { Text("Offline Saved Pages", color = SoulColors.Text, fontWeight = FontWeight.Bold) },
        text = {
            if (snapshots.isEmpty()) {
                Text(
                    "No offline snapshots yet. Use \"Save Page\" in the menu to archive articles for offline viewing.",
                    color = SoulColors.Muted,
                    fontSize = 13.sp
                )
            } else {
                LazyColumn(Modifier.heightIn(max = 320.dp)) {
                    items(snapshots, key = { it.absolutePath }) { file ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onOpenSnapshot(file); onDismiss() }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    file.nameWithoutExtension,
                                    color = SoulColors.Text,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${(file.length() / 1024).coerceAtLeast(1)} KB",
                                    color = SoulColors.Muted,
                                    fontSize = 11.sp
                                )
                            }
                            IconButton(onClick = { onDeleteSnapshot(file) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Default.DeleteOutline, "Delete", tint = SoulColors.Muted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = SoulColors.Lavender) }
        }
    )
}

@Composable
fun CustomSearchEnginesDialog(
    engines: List<CustomSearchEngine>,
    onSaveList: (List<CustomSearchEngine>) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var keyword by remember { mutableStateOf("") }
    var template by remember { mutableStateOf("https://search.brave.com/search?q=%s") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SoulColors.Panel,
        title = { Text("Custom Search Bangs", color = SoulColors.Text, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    "Type !<keyword> <query> in the address bar (e.g. !b cats).",
                    color = SoulColors.Muted,
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(8.dp))
                val tfColors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = SoulColors.Text,
                    unfocusedTextColor = SoulColors.Text,
                    cursorColor = SoulColors.Lavender,
                    focusedBorderColor = SoulColors.Lavender,
                    unfocusedBorderColor = SoulColors.Border,
                    focusedLabelColor = SoulColors.Lavender,
                    unfocusedLabelColor = SoulColors.Muted
                )
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Engine name") }, singleLine = true, colors = tfColors, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = keyword, onValueChange = { keyword = it }, label = { Text("Bang keyword (without !)") }, singleLine = true, colors = tfColors, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = template, onValueChange = { template = it }, label = { Text("URL template (%s)") }, singleLine = true, colors = tfColors, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = {
                        val kw = keyword.trim().removePrefix("!")
                        val tpl = template.trim()
                        if (name.isNotBlank() && kw.isNotBlank() && "%s" in tpl && isHttpUrl(tpl.replace("%s", "test"))) {
                            onSaveList(engines.filterNot { it.keyword.equals(kw, true) } + CustomSearchEngine(name.trim(), kw, tpl))
                            name = ""
                            keyword = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Add Search Bang")
                }
                if (engines.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(Modifier.heightIn(max = 160.dp)) {
                        items(engines, key = { it.keyword }) { item ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("!${item.keyword} · ${item.name}", color = SoulColors.Text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    Text(item.urlTemplate, color = SoulColors.Muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = { onSaveList(engines.filterNot { it.keyword == item.keyword }) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Default.Close, "Remove", tint = SoulColors.Rose, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done", color = SoulColors.Lavender) }
        }
    )
}
