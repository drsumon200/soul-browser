package com.soulbrowser.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView

@Composable
fun SplitViewHost(
    primarySession: GeckoSession,
    secondarySession: GeckoSession,
    splitRatio: Float,
    focusedPane: Int,
    onFocusPane: (Int) -> Unit,
    onDragRatioDelta: (Float) -> Unit,
    onSwapPanes: () -> Unit = {},
    onCloseSplit: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val ratio = splitRatio.coerceIn(0.25f, 0.75f)
    val coverColor = if (SoulColors.isDark) 0xFF140D26.toInt() else 0xFFF8FAFC.toInt()
    Column(modifier.fillMaxSize()) {
        Box(
            Modifier
                .weight(ratio)
                .fillMaxWidth()
                .border(
                    width = if (focusedPane == 0) 2.dp else 0.dp,
                    color = if (focusedPane == 0) SoulColors.Lavender else androidx.compose.ui.graphics.Color.Transparent
                )
                .clickable { onFocusPane(0) }
        ) {
            AndroidView(
                factory = { context ->
                    GeckoView(context).apply {
                        coverUntilFirstPaint(coverColor)
                        setSession(primarySession)
                    }
                },
                update = { geckoView ->
                    if (geckoView.session !== primarySession) {
                        geckoView.releaseSession()
                        geckoView.coverUntilFirstPaint(coverColor)
                        geckoView.setSession(primarySession)
                    }
                },
                onRelease = { geckoView -> geckoView.releaseSession() },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Interactive Split Divider Bar with Drag Handle, Swap & Close Controls
        Row(
            Modifier
                .fillMaxWidth()
                .height(34.dp)
                .background(SoulColors.Panel)
                .border(1.dp, SoulColors.Border)
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        onDragRatioDelta(drag.y / 1400f)
                    }
                }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onSwapPanes, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.SwapVert, "Swap panes", tint = SoulColors.Lavender, modifier = Modifier.size(18.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (focusedPane == 1) SoulColors.Mint else SoulColors.Lavender)
                )
                Spacer(Modifier.width(8.dp))
                Text("Split View", color = SoulColors.Muted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }
            IconButton(onClick = onCloseSplit, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Close, "Exit split view", tint = SoulColors.Rose, modifier = Modifier.size(18.dp))
            }
        }

        Box(
            Modifier
                .weight(1f - ratio)
                .fillMaxWidth()
                .border(
                    width = if (focusedPane == 1) 2.dp else 0.dp,
                    color = if (focusedPane == 1) SoulColors.Mint else androidx.compose.ui.graphics.Color.Transparent
                )
                .clickable { onFocusPane(1) }
        ) {
            AndroidView(
                factory = { context ->
                    GeckoView(context).apply {
                        coverUntilFirstPaint(coverColor)
                        setSession(secondarySession)
                    }
                },
                update = { geckoView ->
                    if (geckoView.session !== secondarySession) {
                        geckoView.releaseSession()
                        geckoView.coverUntilFirstPaint(coverColor)
                        geckoView.setSession(secondarySession)
                    }
                },
                onRelease = { geckoView -> geckoView.releaseSession() },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
