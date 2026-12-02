package com.soulbrowser.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.net.URI

private val DOMAIN_RULE_REGEX = Regex("[a-z0-9.-]+")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyDashboardSheet(
    trackersBlocked: Int,
    httpsUpgrades: Int,
    paramsStripped: Int,
    currentHost: String = "",
    isSiteShieldEnabled: Boolean = true,
    permissionCount: Int = 0,
    httpsOnlyEnabled: Boolean = false,
    onToggleSiteShield: ((Boolean) -> Unit)? = null,
    onClearSiteData: (() -> Unit)? = null,
    onOpenPermissions: (() -> Unit)? = null,
    onNukeAllData: () -> Unit,
    onDismiss: () -> Unit
) {
    var ruleCount by remember { mutableStateOf(AdblockFilterEngine.ruleCount()) }
    var domainInput by remember { mutableStateOf("") }
    var ruleFeedback by remember { mutableStateOf<String?>(null) }
    var feedbackIsError by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SoulColors.Panel,
        contentColor = SoulColors.Text
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Shield,
                    contentDescription = null,
                    tint = SoulColors.Mint,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Ether Privacy Shield",
                    color = SoulColors.Text,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (httpsOnlyEnabled) {
                    Surface(
                        color = SoulColors.Mint.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            "HTTPS-Only",
                            color = SoulColors.Mint,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // 2x2 Privacy & Filter Stats Grid (includes paramsStripped & live ruleCount)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Trackers Blocked", "$trackersBlocked", SoulColors.Lavender, Modifier.weight(1f))
                StatCard("Params Stripped", "$paramsStripped", SoulColors.NeonPurple, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("HTTPS Tabs", "$httpsUpgrades", SoulColors.Mint, Modifier.weight(1f))
                StatCard("Blocked Rules", "$ruleCount", SoulColors.Amber, Modifier.weight(1f))
            }

            if (currentHost.isNotBlank() && onToggleSiteShield != null) {
                Spacer(Modifier.height(14.dp))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SoulColors.Panel2)
                        .border(1.dp, SoulColors.Border, RoundedCornerShape(14.dp))
                        .padding(14.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                currentHost,
                                color = SoulColors.Text,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                if (isSiteShieldEnabled) "Shields are UP on this site" else "Shields PAUSED on this site",
                                color = if (isSiteShieldEnabled) SoulColors.Mint else SoulColors.Amber,
                                fontSize = 11.sp
                            )
                        }
                        Switch(
                            checked = isSiteShieldEnabled,
                            onCheckedChange = onToggleSiteShield
                        )
                    }
                    if (onClearSiteData != null) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { onClearSiteData(); onDismiss() },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Clear Cookies & Storage for $currentHost", color = SoulColors.Text, fontSize = 12.sp)
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Compact Custom Domain Block / Allowlist Rule Input
            val normalizedCandidate = remember(domainInput) { extractDomainCandidate(domainInput) }
            val isAllowlistedCandidate = normalizedCandidate.isNotBlank() &&
                AdblockFilterEngine.isSiteAllowlisted(normalizedCandidate)

            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SoulColors.Panel2)
                    .border(1.dp, SoulColors.Border, RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Custom Domain Rules",
                        color = SoulColors.Text,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        color = SoulColors.Amber.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            "$ruleCount rules",
                            color = SoulColors.Amber,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = domainInput,
                    onValueChange = {
                        domainInput = it
                        ruleFeedback = null
                    },
                    label = { Text("Domain or URL", color = SoulColors.Muted) },
                    placeholder = { Text("e.g. ads.example.com", color = SoulColors.Muted, fontSize = 12.sp) },
                    trailingIcon = if (domainInput.isNotBlank()) {
                        {
                            IconButton(onClick = { domainInput = ""; ruleFeedback = null }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Clear, "Clear", tint = SoulColors.Muted, modifier = Modifier.size(16.dp))
                            }
                        }
                    } else null,
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = SoulColors.Text,
                        unfocusedTextColor = SoulColors.Text,
                        cursorColor = SoulColors.Lavender,
                        focusedBorderColor = SoulColors.Lavender,
                        unfocusedBorderColor = SoulColors.Border,
                        focusedLabelColor = SoulColors.Lavender,
                        unfocusedLabelColor = SoulColors.Muted,
                        focusedPlaceholderColor = SoulColors.Muted,
                        unfocusedPlaceholderColor = SoulColors.Muted
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val target = extractDomainCandidate(domainInput)
                            if (target.contains('.') && DOMAIN_RULE_REGEX.matches(target)) {
                                AdblockFilterEngine.addCustomRule(target)
                                ruleCount = AdblockFilterEngine.ruleCount()
                                domainInput = ""
                                feedbackIsError = false
                                ruleFeedback = "Added block rule for $target ($ruleCount rules total)"
                            } else {
                                feedbackIsError = true
                                ruleFeedback = "Enter a valid domain like tracker.example.com"
                            }
                        },
                        enabled = domainInput.isNotBlank(),
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SoulColors.Rose,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Block Domain", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedButton(
                        onClick = {
                            val target = extractDomainCandidate(domainInput)
                            if (target.contains('.') && DOMAIN_RULE_REGEX.matches(target)) {
                                val nextAllowed = !AdblockFilterEngine.isSiteAllowlisted(target)
                                AdblockFilterEngine.setSiteAllowlisted(target, nextAllowed)
                                domainInput = ""
                                feedbackIsError = false
                                ruleFeedback = if (nextAllowed) {
                                    "Allowlisted $target (shields paused)"
                                } else {
                                    "Removed $target from allowlist"
                                }
                            } else {
                                feedbackIsError = true
                                ruleFeedback = "Enter a valid domain like example.com"
                            }
                        },
                        enabled = domainInput.isNotBlank(),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, SoulColors.Mint.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = if (isAllowlistedCandidate) "Remove Allow" else "Allowlist",
                            color = SoulColors.Mint,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                if (!ruleFeedback.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = ruleFeedback.orEmpty(),
                        color = if (feedbackIsError) SoulColors.Rose else SoulColors.Mint,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            if (onOpenPermissions != null) {
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { onDismiss(); onOpenPermissions() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        if (permissionCount > 0) "Manage Site Permissions ($permissionCount)" else "Manage Site Permissions",
                        color = SoulColors.Text,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Button(
                onClick = { onNukeAllData(); onDismiss() },
                colors = ButtonDefaults.buttonColors(containerColor = SoulColors.Rose, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Clear All Cookies, Cache & Sessions", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun extractDomainCandidate(raw: String): String {
    val trimmed = raw.trim().lowercase()
    if (trimmed.isBlank()) return ""
    val host = if (trimmed.contains("://")) {
        runCatching { URI(trimmed).host.orEmpty() }.getOrDefault("")
    } else {
        trimmed.substringBefore('/').substringBefore('?').substringBefore('#').substringBefore(':')
    }
    return host.removePrefix("www.").trim('.')
}

@Composable
private fun StatCard(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(SoulColors.Panel2)
            .border(1.dp, SoulColors.Border, RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Text(value, color = accent, fontSize = 22.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(2.dp))
        Text(label, color = SoulColors.Muted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}
