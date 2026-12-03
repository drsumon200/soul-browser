package com.soulbrowser.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarkLibraryDialog(
    bookmarks: List<BrowserBookmark>,
    pinnedUrls: Set<String> = emptySet(),
    onOpen: (BrowserBookmark) -> Unit,
    onEdit: (BrowserBookmark) -> Unit,
    onPinToSpeedDial: (BrowserBookmark) -> Unit,
    onDelete: (BrowserBookmark) -> Unit,
    onImportBookmarks: (List<BrowserBookmark>) -> Unit,
    onExportBookmarks: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val filtered = remember(bookmarks, query) {
        if (query.isBlank()) {
            bookmarks
        } else {
            bookmarks.filter {
                it.title.contains(query, ignoreCase = true) ||
                    it.url.contains(query, ignoreCase = true)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SoulColors.Panel,
        contentColor = SoulColors.Text,
        dragHandle = {
            Box(
                Modifier
                    .padding(vertical = 10.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(SoulColors.Border)
            )
        }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp)
        ) {
            // Header
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SoulColors.Amber.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = null,
                        tint = SoulColors.Amber,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Bookmarks",
                        color = SoulColors.Text,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${bookmarks.size} saved",
                        color = SoulColors.Muted,
                        fontSize = 12.sp
                    )
                }
                TextButton(onClick = onDismiss) {
                    Text("Done", color = SoulColors.Lavender, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(12.dp))

            // Netscape HTML Import / Export Bar
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clipText = clipboard.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString().orEmpty()
                        val imported = BookmarkHtmlPort.importNetscapeHtml(clipText)
                        if (imported.isEmpty()) {
                            Toast.makeText(context, "Copy Netscape bookmark HTML first", Toast.LENGTH_SHORT).show()
                        } else {
                            val existingUrls = bookmarks.map { it.url }.toSet()
                            val fresh = imported.filterNot { it.url in existingUrls }
                            if (fresh.isEmpty()) {
                                Toast.makeText(
                                    context,
                                    "All ${imported.size} bookmark(s) already saved",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                onImportBookmarks(fresh)
                                Toast.makeText(
                                    context,
                                    "Imported ${fresh.size} bookmark(s)",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SoulColors.Lavender.copy(alpha = 0.45f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.FolderOpen, null, tint = SoulColors.Lavender, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import HTML", color = SoulColors.Lavender, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = {
                        if (onExportBookmarks != null) {
                            onExportBookmarks()
                        } else {
                            val html = BookmarkHtmlPort.exportNetscapeHtml(bookmarks)
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Bookmarks HTML", html))
                            Toast.makeText(
                                context,
                                "Bookmarks exported as HTML to clipboard",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    enabled = bookmarks.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (bookmarks.isNotEmpty()) SoulColors.Mint.copy(alpha = 0.45f) else SoulColors.Border
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(
                        Icons.Default.Share,
                        null,
                        tint = if (bookmarks.isNotEmpty()) SoulColors.Mint else SoulColors.Muted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Export HTML",
                        color = if (bookmarks.isNotEmpty()) SoulColors.Mint else SoulColors.Muted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (bookmarks.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search bookmarks", color = SoulColors.Muted) },
                    placeholder = { Text("Filter by title or URL", color = SoulColors.Muted, fontSize = 12.sp) },
                    leadingIcon = {
                        Icon(Icons.Default.Search, null, tint = SoulColors.Muted, modifier = Modifier.size(18.dp))
                    },
                    trailingIcon = if (query.isNotBlank()) {
                        {
                            IconButton(onClick = { query = "" }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Clear, "Clear search", tint = SoulColors.Muted, modifier = Modifier.size(16.dp))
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
            }

            Spacer(Modifier.height(12.dp))

            if (filtered.isEmpty()) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(SoulColors.Panel2)
                        .border(1.dp, SoulColors.Border, RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp, vertical = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.StarBorder,
                            contentDescription = null,
                            tint = SoulColors.Muted,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (bookmarks.isEmpty()) {
                                "No bookmarks yet. Tap the star in the menu or address bar to save a page."
                            } else {
                                "No bookmarks matching \"$query\"."
                            },
                            color = SoulColors.Muted,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(filtered, key = { index, item -> "${index}_${item.url}" }) { _, item ->
                        val isPinned = item.url in pinnedUrls
                        val hostLabel = extractDisplayHost(item.url).ifBlank { item.url }
                        Surface(
                            onClick = { onOpen(item); onDismiss() },
                            color = SoulColors.Panel2,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, SoulColors.Border)
                        ) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(SoulColors.Lavender.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Bookmark,
                                        contentDescription = null,
                                        tint = SoulColors.Lavender,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = item.title.ifBlank { hostLabel },
                                        color = SoulColors.Text,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = hostLabel,
                                        color = SoulColors.Muted,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { onEdit(item) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = "Edit bookmark",
                                        tint = SoulColors.Lavender,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onPinToSpeedDial(item) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Default.PushPin,
                                        contentDescription = "Pin to Home Speed Dial",
                                        tint = if (isPinned) SoulColors.Mint else SoulColors.TextSub,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDelete(item) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "Delete bookmark",
                                        tint = SoulColors.Rose,
                                        modifier = Modifier.size(17.dp)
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
