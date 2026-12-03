package com.soulbrowser.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.mozilla.geckoview.WebExtension

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun ExtensionsManagerSheet(
    extensions: List<WebExtension>,
    isInstalling: Boolean,
    onInstallUblock: () -> Unit,
    onBrowseAddons: () -> Unit = {},
    onInstallCustomUrl: (String) -> Unit = {},
    onToggle: (WebExtension, Boolean) -> Unit,
    onUninstall: (WebExtension) -> Unit,
    onDismiss: () -> Unit
) {
    val ublockInstalled = extensions.any { it.id == WebExtensionManager.UBLOCK_EXTENSION_ID }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SoulColors.Panel,
        contentColor = SoulColors.Text,
        dragHandle = {
            Box(Modifier.padding(vertical = 10.dp).width(38.dp).height(4.dp).clip(CircleShape).background(SoulColors.Border))
        }
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 22.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Extension, null, tint = SoulColors.Lavender, modifier = Modifier.size(27.dp))
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text("Extensions", color = SoulColors.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    Text("Add tools to customize your browsing", color = SoulColors.Muted, fontSize = 12.sp)
                }
                TextButton(onClick = onDismiss) { Text("Done", color = SoulColors.Lavender) }
            }

            Spacer(Modifier.height(18.dp))
            Surface(
                color = SoulColors.Panel2,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, SoulColors.Lavender.copy(alpha = 0.45f))
            ) {
                Column(Modifier.fillMaxWidth().padding(15.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(SoulColors.Lavender.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Security, null, tint = SoulColors.Lavender, modifier = Modifier.size(26.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("uBlock Origin", color = SoulColors.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Text("Open-source ad and tracker blocker", color = SoulColors.Muted, fontSize = 11.sp)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    if (ublockInstalled) {
                        Text("uBlock Origin is installed. Manage it below.", color = SoulColors.Mint, fontSize = 12.sp)
                    } else {
                        Button(
                            onClick = onInstallUblock,
                            enabled = !isInstalling,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = SoulColors.Lavender, contentColor = Color.White),
                            shape = RoundedCornerShape(13.dp)
                        ) {
                            if (isInstalling) {
                                CircularProgressIndicator(Modifier.size(17.dp), color = Color.White, strokeWidth = 2.dp)
                                Spacer(Modifier.width(9.dp))
                                Text("Installing…")
                            } else {
                                Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(7.dp))
                                Text("Install uBlock Origin")
                            }
                        }
                    }
                    Text(
                        "The add-on is downloaded as a Mozilla-signed Firefox extension. Review its requested permissions before installing.",
                        color = SoulColors.Muted,
                        fontSize = 10.sp,
                        lineHeight = 14.sp
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Button(
                onClick = {
                    onDismiss()
                    onBrowseAddons()
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = SoulColors.Mint, contentColor = Color.Black),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Extension, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Browse Firefox Add-ons Store", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onInstallCustomUrl("https://addons.mozilla.org/firefox/downloads/latest/darkreader/latest.xpi") },
                    enabled = !isInstalling,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("+ Dark Reader", color = SoulColors.Text, fontSize = 11.5.sp)
                }
                OutlinedButton(
                    onClick = { onInstallCustomUrl("https://addons.mozilla.org/firefox/downloads/latest/privacy-badger17/latest.xpi") },
                    enabled = !isInstalling,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("+ Privacy Badger", color = SoulColors.Text, fontSize = 11.5.sp)
                }
            }

            Spacer(Modifier.height(12.dp))
            var customAddonUrl by remember { mutableStateOf("") }
            var customUrlError by remember { mutableStateOf<String?>(null) }
            Surface(
                color = SoulColors.Panel2,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, SoulColors.Border)
            ) {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    Text("OR INSTALL DIRECT .XPI URL", color = SoulColors.Lavender, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = customAddonUrl,
                        onValueChange = {
                            customAddonUrl = it
                            customUrlError = null
                        },
                        placeholder = { Text("https://addons.mozilla.org/.../addon.xpi", color = SoulColors.Muted, fontSize = 11.sp) },
                        isError = customUrlError != null,
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = SoulColors.Text,
                            unfocusedTextColor = SoulColors.Text,
                            errorTextColor = SoulColors.Text,
                            cursorColor = SoulColors.Lavender,
                            focusedBorderColor = SoulColors.Lavender,
                            unfocusedBorderColor = SoulColors.Border,
                            errorBorderColor = SoulColors.Rose
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (customUrlError != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = customUrlError.orEmpty(),
                            color = SoulColors.Rose,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val trimmed = customAddonUrl.trim()
                            if (trimmed.isNotBlank() && isHttpUrl(trimmed)) {
                                customUrlError = null
                                onInstallCustomUrl(trimmed)
                                customAddonUrl = ""
                            } else {
                                customUrlError = "Enter a valid http(s) URL to an .xpi add-on."
                            }
                        },
                        enabled = !isInstalling && customAddonUrl.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = SoulColors.Lavender, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Install from URL", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Text("INSTALLED EXTENSIONS", color = SoulColors.Lavender, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))

            if (extensions.isEmpty()) {
                Text("Loading installed extensions…", color = SoulColors.Muted, fontSize = 13.sp, modifier = Modifier.padding(vertical = 12.dp))
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    items(extensions, key = { it.id }) { extension ->
                        val enabled = extension.metaData.disabledFlags == 0
                        Surface(
                            color = SoulColors.Panel2,
                            shape = RoundedCornerShape(15.dp),
                            border = BorderStroke(1.dp, SoulColors.Border)
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Extension, null, tint = SoulColors.Lavender, modifier = Modifier.size(23.dp))
                                Spacer(Modifier.width(11.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(extension.metaData.name ?: extension.id, color = SoulColors.Text, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        if (extension.isBuiltIn) "Built-in browser component" else if (enabled) "Enabled" else "Disabled",
                                        color = SoulColors.Muted,
                                        fontSize = 10.sp
                                    )
                                }
                                if (extension.isBuiltIn) {
                                    Text("BUILT-IN", color = SoulColors.Lavender, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                } else {
                                    Switch(checked = enabled, onCheckedChange = { onToggle(extension, it) })
                                    Spacer(Modifier.width(2.dp))
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "Uninstall ${extension.metaData.name ?: extension.id}",
                                        tint = SoulColors.Muted,
                                        modifier = Modifier.size(20.dp).clickable { onUninstall(extension) }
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
