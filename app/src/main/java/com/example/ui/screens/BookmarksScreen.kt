package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import com.example.data.local.BookmarkEntity
import com.example.ui.components.PastelTone
import com.example.ui.components.SolarIconType
import com.example.ui.components.SolarOutlineIcon
import com.example.ui.components.SolarPastelIconBox
import com.example.ui.theme.LiquidGlassSurface
import com.example.ui.theme.LocalLiquidGlassPalette

private val PRESET_FOLDERS = listOf("Favorites", "Work", "Crypto", "Reading", "Media", "General")
private val ACCENT_SWATCHES = listOf("#2563EB", "#F59E0B", "#EA580C", "#7C3AED", "#059669", "#E11D48")

/**
 * Full Liquid Glass Bookmarks Manager with Folders, live Search filter,
 * Edit/Create sheet, and one-tap Pin to Home Speed Dial.
 */
@Composable
fun BookmarksScreen(
    bookmarks: List<BookmarkEntity>,
    onOpenUrl: (String) -> Unit,
    onAddBookmark: (title: String, url: String, folder: String, isSpeedDial: Boolean, accentHex: String) -> Unit,
    onUpdateBookmark: (BookmarkEntity) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLiquidGlassPalette.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedFolder by remember { mutableStateOf("All") }
    var editingBookmark by remember { mutableStateOf<BookmarkEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val availableFolders = remember(bookmarks) {
        val dynamic = bookmarks.map { it.folder.ifBlank { "General" } }.distinct()
        (listOf("All", "Speed Dial") + (PRESET_FOLDERS + dynamic).distinct())
    }

    val filtered = remember(bookmarks, selectedFolder, searchQuery) {
        val q = searchQuery.trim().lowercase()
        bookmarks.filter { bm ->
            val folderMatch = when (selectedFolder) {
                "All" -> true
                "Speed Dial" -> bm.isSpeedDial
                else -> bm.folder.equals(selectedFolder, ignoreCase = true)
            }
            val queryMatch = q.isBlank() ||
                bm.title.lowercase().contains(q) ||
                bm.url.lowercase().contains(q) ||
                bm.folder.lowercase().contains(q)
            folderMatch && queryMatch
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.72f))
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(12.dp))

            // Header
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        SolarPastelIconBox(
                            type = SolarIconType.BOOKMARK,
                            tone = PastelTone.WARM_AMBER,
                            boxSize = 44.dp,
                            iconSize = 22.dp,
                            cornerRadius = 14.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Bookmarks",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${bookmarks.size} saved • ${bookmarks.count { it.isSpeedDial }} on Speed Dial",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { showCreateDialog = true },
                            modifier = Modifier.testTag("bookmarks_add_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add bookmark")
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_bookmarks_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close bookmarks")
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Search Filter Pill
            LiquidGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(24.dp),
                elevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SolarOutlineIcon(
                        type = SolarIconType.SEARCH,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        strokeWidth = 1.5.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Filter bookmarks or folders...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bookmarks_search_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Folder Filter Bar
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(availableFolders) { folder ->
                    val selected = selectedFolder == folder
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (selected) palette.activeCapsuleFill
                                else palette.cardInnerSurface
                            )
                            .clickable { selectedFolder = folder }
                            .padding(horizontal = 13.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SolarOutlineIcon(
                            type = if (folder == "Speed Dial") SolarIconType.STAR else SolarIconType.FOLDER,
                            tint = if (selected) palette.activeCapsuleContent
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            strokeWidth = 1.5.dp,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = folder,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) palette.activeCapsuleContent
                            else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Bookmarks List
            if (filtered.isEmpty()) {
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        SolarPastelIconBox(
                            type = SolarIconType.BOOKMARK,
                            tone = PastelTone.SOFT_BLUE,
                            boxSize = 52.dp,
                            iconSize = 26.dp,
                            cornerRadius = 16.dp
                        )
                        Spacer(Modifier.height(10.dp))
                        Text("No Bookmarks in $selectedFolder", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Tap the star in the address bar or + above to save websites here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { bm ->
                        val badgeColor = remember(bm.accentHex) {
                            runCatching { Color(bm.accentHex.toColorInt()) }.getOrDefault(Color(0xFF2563EB))
                        }
                        LiquidGlassSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenUrl(bm.url) },
                            shape = RoundedCornerShape(22.dp),
                            elevation = 8.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(badgeColor.copy(alpha = 0.20f))
                                        .border(0.8.dp, badgeColor.copy(alpha = 0.45f), RoundedCornerShape(13.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = bm.title.take(1).uppercase(),
                                        color = badgeColor,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = bm.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = bm.url.removePrefix("https://").removePrefix("http://"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = if (bm.isSpeedDial) "${bm.folder} • Pinned to Speed Dial" else bm.folder,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (bm.isSpeedDial) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                // Quick Pin to Speed Dial Toggle
                                IconButton(
                                    onClick = { onUpdateBookmark(bm.copy(isSpeedDial = !bm.isSpeedDial)) },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PushPin,
                                        contentDescription = "Pin to Speed Dial",
                                        tint = if (bm.isSpeedDial) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                // Edit Bookmark
                                IconButton(
                                    onClick = { editingBookmark = bm },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    SolarOutlineIcon(
                                        type = SolarIconType.EDIT,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        strokeWidth = 1.5.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                // Delete Bookmark
                                IconButton(
                                    onClick = { onDeleteBookmark(bm.id) },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Delete bookmark",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        BookmarkEditorDialog(
            dialogTitle = "New Bookmark",
            initialTitle = "",
            initialUrl = "",
            initialFolder = if (selectedFolder in listOf("All", "Speed Dial")) "Favorites" else selectedFolder,
            initialSpeedDial = selectedFolder == "Speed Dial",
            initialAccentHex = ACCENT_SWATCHES.first(),
            onSave = { title, url, folder, speedDial, accent ->
                onAddBookmark(title, url, folder, speedDial, accent)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false }
        )
    }

    editingBookmark?.let { target ->
        BookmarkEditorDialog(
            dialogTitle = "Edit Bookmark",
            initialTitle = target.title,
            initialUrl = target.url,
            initialFolder = target.folder,
            initialSpeedDial = target.isSpeedDial,
            initialAccentHex = target.accentHex,
            onSave = { title, url, folder, speedDial, accent ->
                onUpdateBookmark(
                    target.copy(
                        title = title,
                        url = url,
                        folder = folder,
                        isSpeedDial = speedDial,
                        accentHex = accent
                    )
                )
                editingBookmark = null
            },
            onDismiss = { editingBookmark = null }
        )
    }
}

@Composable
private fun BookmarkEditorDialog(
    dialogTitle: String,
    initialTitle: String,
    initialUrl: String,
    initialFolder: String,
    initialSpeedDial: Boolean,
    initialAccentHex: String,
    onSave: (title: String, url: String, folder: String, speedDial: Boolean, accentHex: String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initialTitle) }
    var url by remember { mutableStateOf(initialUrl) }
    var folder by remember { mutableStateOf(initialFolder) }
    var isSpeedDial by remember { mutableStateOf(initialSpeedDial) }
    var accentHex by remember { mutableStateOf(initialAccentHex) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(dialogTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = folder,
                    onValueChange = { folder = it },
                    label = { Text("Folder (e.g. Favorites, Work, Crypto)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PRESET_FOLDERS) { preset ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (folder.equals(preset, true)) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable { folder = preset }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = preset,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (folder.equals(preset, true)) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ACCENT_SWATCHES.forEach { hex ->
                        val c = Color(hex.toColorInt())
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(
                                    width = if (accentHex == hex) 2.5.dp else 0.dp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    shape = CircleShape
                                )
                                .clickable { accentHex = hex }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Pin to Home Speed Dial", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isSpeedDial, onCheckedChange = { isSpeedDial = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (url.isNotBlank()) {
                        onSave(title, url, folder.ifBlank { "General" }, isSpeedDial, accentHex)
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
