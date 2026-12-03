package com.soulbrowser.app

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ViewSidebar
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Workspaces
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ZenHomePanel(
    modifier: Modifier = Modifier,
    activeWorkspace: BrowserWorkspace,
    workspaces: List<BrowserWorkspace>,
    activeContainer: BrowserContainer,
    containers: List<BrowserContainer>,
    speedDials: List<SpeedDialItem>,
    tabCount: Int,
    coverImageUri: String?,
    onChangeCover: () -> Unit,
    onResetCover: () -> Unit = {},
    onSearch: (String) -> Unit,
    onOpenSpeedDial: (SpeedDialItem) -> Unit,
    onEditSpeedDial: (SpeedDialItem) -> Unit,
    onAddSpeedDial: () -> Unit,
    onSwitchWorkspace: (BrowserWorkspace) -> Unit,
    onSelectContainer: (BrowserContainer) -> Unit,
    onOpenWorkspaces: () -> Unit,
    onOpenContainers: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenSidebar: () -> Unit = {},
    onOpenPrivacyShield: () -> Unit = {},
    trackersBlocked: Int = 0,
    isPrivateMode: Boolean = false
) {
    var query by remember { mutableStateOf("") }
    val activeWsIdx = workspaces.indexOfFirst { it.id == activeWorkspace.id }.coerceAtLeast(0)
    val wsPreset = WorkspaceColorPalette.forWorkspaceIndex(activeWsIdx)
    val greeting = remember {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good Morning!"
            hour < 17 -> "Good Afternoon!"
            else -> "Good Evening!"
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AsyncImage(
            model = coverImageUri?.takeIf { it.isNotBlank() } ?: DEFAULT_HOME_COVER_URL,
            contentDescription = "Home screen cover photo",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color(0x180A1020),
                    0.42f to Color(0x300A1020),
                    1f to Color(0xB80A1020)
                )
            )
        )
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onOpenSidebar, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.ViewSidebar, "Zen Sidebar", tint = Color.White)
                }
                Spacer(Modifier.width(4.dp))
                Icon(painter = painterResource(R.drawable.ic_ethar_logo), contentDescription = "Ether Browser", tint = Color.Unspecified, modifier = Modifier.size(32.dp))
                Spacer(Modifier.width(8.dp))
                Text("Ether Browser", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                if (trackersBlocked > 0) {
                    Surface(
                        onClick = onOpenPrivacyShield,
                        color = Color(0x4410B981),
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x662DD4BF))
                    ) {
                        Row(Modifier.padding(horizontal = 8.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Shield, null, tint = Color(0xFF5EEAD4), modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("$trackersBlocked", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                }
                Surface(
                    onClick = onOpenTabs,
                    color = Color.White.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                ) {
                    Text(tabCount.toString(), color = Color.White, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp))
                }
                IconButton(onClick = onOpenMenu) {
                    Icon(Icons.Default.MoreVert, "Menu", tint = Color.White)
                }
            }

            Spacer(Modifier.height(44.dp))
            if (isPrivateMode) {
                Surface(
                    color = Color(0xCC3B1228),
                    shape = RoundedCornerShape(999.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SoulColors.Rose.copy(alpha = 0.65f)),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Row(
                        Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.VisibilityOff,
                            contentDescription = "Private Space",
                            tint = Color(0xFFFDA4AF),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Private Space · Protected Tab",
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            Text(
                greeting,
                color = Color.White,
                fontSize = 23.sp,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.5.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Ether Browser",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                "A safe space with everything you need.",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 13.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(Modifier.height(7.dp))
            Box(
                Modifier
                    .width(100.dp)
                    .height(2.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.6f))
                    .align(Alignment.CenterHorizontally)
            )
            Spacer(Modifier.height(24.dp))

            val isDarkHome = SoulColors.isDark
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .background(if (isDarkHome) Color(0xD9363A58) else Color(0xF2FFFFFF))
                    .border(
                        1.dp,
                        if (isDarkHome) Color.White.copy(alpha = 0.25f) else SoulColors.Border,
                        RoundedCornerShape(30.dp)
                    )
                    .padding(horizontal = 13.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Search,
                    null,
                    tint = if (isDarkHome) Color(0xFF8AB4F8) else SoulColors.Lavender,
                    modifier = Modifier.size(27.dp)
                )
                Spacer(Modifier.width(10.dp))
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.weight(1f).padding(vertical = 13.dp),
                    singleLine = true,
                    textStyle = TextStyle(
                        color = if (isDarkHome) Color.White else SoulColors.Text,
                        fontSize = 14.sp
                    ),
                    cursorBrush = SolidColor(if (isDarkHome) Color.White else SoulColors.Lavender),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch(query); query = "" }),
                    decorationBox = { inner ->
                        if (query.isEmpty()) {
                            Text(
                                "Search or enter address...",
                                color = if (isDarkHome) Color.White.copy(alpha = 0.72f) else SoulColors.Muted,
                                fontSize = 14.sp
                            )
                        }
                        inner()
                    }
                )
                IconButton(onClick = { onSearch(query); query = "" }) {
                    Icon(
                        Icons.Default.ArrowForward,
                        "Search",
                        tint = if (isDarkHome) Color.White else SoulColors.Lavender
                    )
                }
            }

            Spacer(Modifier.height(22.dp))
            val shownDials = speedDials.take(8)
            val totalTiles = shownDials.size + 1
            val maxGridHeight = when {
                totalTiles > 8 -> 285.dp
                totalTiles > 4 -> 190.dp
                else -> 100.dp
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.fillMaxWidth().heightIn(max = maxGridHeight),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                userScrollEnabled = false
            ) {
                itemsIndexed(shownDials, key = { index, item -> "${index}_${item.url}" }) { _, item ->
                    Column(
                        Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(18.dp))
                            .combinedClickable(onClick = { onOpenSpeedDial(item) }, onLongClick = { onEditSpeedDial(item) })
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.13f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(item.title.take(1).uppercase(), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(item.title, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                item {
                    Column(
                        Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.10f))
                            .clickable(onClick = onAddSpeedDial)
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Add, "Add shortcut", tint = Color.White)
                        }
                        Spacer(Modifier.height(5.dp))
                        Text("Add", color = Color.White, fontSize = 11.sp)
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
        Row(
            modifier = Modifier.align(Alignment.BottomEnd).padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (coverImageUri != null) {
                Surface(
                    onClick = onResetCover,
                    color = Color(0xB8202030),
                    shape = CircleShape,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.42f)),
                    shadowElevation = 6.dp
                ) {
                    Text(
                        "Reset",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
            Surface(
                onClick = onChangeCover,
                color = Color(0xB8202030),
                shape = CircleShape,
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.42f)),
                shadowElevation = 6.dp
            ) {
                Icon(
                    Icons.Default.Settings,
                    contentDescription = "Change cover photo",
                    tint = Color.White,
                    modifier = Modifier.padding(11.dp).size(19.dp)
                )
            }
        }
    }
}

private const val DEFAULT_HOME_COVER_URL =
    "https://images.pexels.com/photos/6315862/pexels-photo-6315862.jpeg?auto=compress&cs=tinysrgb&w=1800"
