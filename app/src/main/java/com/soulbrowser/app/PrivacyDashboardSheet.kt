package com.soulbrowser.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = SoulColors.Panel) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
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
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Trackers Blocked", "$trackersBlocked", SoulColors.Lavender, Modifier.weight(1f))
                StatCard("HTTPS Tabs", "$httpsUpgrades", SoulColors.Mint, Modifier.weight(1f))
                StatCard("Filter Rules", "${AdblockFilterEngine.ruleCount()}", SoulColors.Amber, Modifier.weight(1f))
            }

            if (currentHost.isNotBlank() && onToggleSiteShield != null) {
                Spacer(Modifier.height(16.dp))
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
                                fontWeight = FontWeight.Bold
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

@Composable
private fun StatCard(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(SoulColors.Panel2).padding(12.dp)) {
        Text(value, color = accent, fontSize = 22.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(2.dp))
        Text(label, color = SoulColors.Muted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}
