package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.storage.StoragePermissionState
import com.example.model.FileEntry
import com.example.model.FileSortOrder
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassPillChip
import com.example.ui.components.LiquidLoadingIndicator
import com.example.ui.components.StoragePermissionCard
import com.example.ui.components.formatFileSize
import com.example.ui.theme.LocalLuminaTheme
import com.example.viewmodel.FileManagerUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FileManagerScreen(
    state: FileManagerUiState,
    permissions: StoragePermissionState,
    onRequestAllFilesAccess: () -> Unit,
    onSelectRoot: (String) -> Unit,
    onNavigateToDir: (String) -> Unit,
    onNavigateUp: () -> Unit,
    onPlayAudioFile: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectSortOrder: (FileSortOrder) -> Unit,
    onToggleAudioOnly: () -> Unit,
    onToggleSelect: (String) -> Unit,
    onClearSelection: () -> Unit,
    onCreateFolder: (String) -> Unit,
    onRenameEntry: (String, String) -> Unit,
    onDeletePaths: (List<String>) -> Unit,
    onStageClipboard: (List<String>, Boolean) -> Unit,
    onPasteClipboard: () -> Unit,
    bottomContentPadding: Dp
) {
    val tokens = LocalLuminaTheme.current
    var showSortMenu by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<FileEntry?>(null) }
    var infoTarget by remember { mutableStateOf<FileEntry?>(null) }
    var deleteConfirmPaths by remember { mutableStateOf<List<String>?>(null) }

    val canNavigateUp = state.currentPath.isNotBlank() && state.roots.none { it.path == state.currentPath }
    BackHandler(enabled = state.selectedPaths.isNotEmpty() || canNavigateUp) {
        if (state.selectedPaths.isNotEmpty()) {
            onClearSelection()
        } else {
            onNavigateUp()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                if (state.roots.none { it.path == state.currentPath } && state.currentPath.isNotBlank()) {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Parent folder",
                        onClick = onNavigateUp
                    )
                    Spacer(Modifier.width(10.dp))
                }
                Column {
                    Text("File Manager", style = MaterialTheme.typography.headlineMedium, color = tokens.textPrimary)
                    Text(
                        text = state.currentPath.ifBlank { "Storage" },
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassIconButton(
                    icon = Icons.Rounded.CreateNewFolder,
                    contentDescription = "Create folder",
                    onClick = { showCreateFolderDialog = true },
                    modifier = Modifier.testTag("files_create_folder_btn")
                )
                Box {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.Sort,
                        contentDescription = "Sort files",
                        onClick = { showSortMenu = true }
                    )
                    DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                        FileSortOrder.entries.forEach { order ->
                            DropdownMenuItem(
                                text = { Text(order.label) },
                                onClick = {
                                    onSelectSortOrder(order)
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Storage Roots & Audio Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(state.roots, key = { it.path }) { root ->
                val isCurrentRoot = state.currentPath == root.path ||
                    state.currentPath.startsWith(root.path.trimEnd('/') + "/")
                GlassPillChip(
                    label = root.label,
                    selected = isCurrentRoot,
                    onClick = { onSelectRoot(root.path) }
                )
            }
            item(key = "chip_audio_only") {
                GlassPillChip(
                    label = if (state.audioOnly) "Audio Only ✓" else "All Files",
                    selected = state.audioOnly,
                    onClick = onToggleAudioOnly
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Search
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Search files in current folder...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(20.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = tokens.glassCardColor,
                unfocusedContainerColor = tokens.glassCardColor,
                focusedBorderColor = tokens.accent,
                unfocusedBorderColor = tokens.glassBorderColor
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        )

        Spacer(Modifier.height(10.dp))

        // Multi-Select Action Bar or Clipboard Paste Banner
        androidx.compose.animation.AnimatedVisibility(
            visible = state.selectedPaths.isNotEmpty() || state.clipboardPaths.isNotEmpty(),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column {
                if (state.selectedPaths.isNotEmpty()) {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        highlightAccent = true,
                        cornerRadius = 18.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${state.selectedPaths.size} selected", style = MaterialTheme.typography.titleSmall)
                            Row {
                                IconButton(onClick = { onStageClipboard(state.selectedPaths.toList(), false) }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy")
                                }
                                IconButton(onClick = { onStageClipboard(state.selectedPaths.toList(), true) }) {
                                    Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = "Move")
                                }
                                IconButton(onClick = { deleteConfirmPaths = state.selectedPaths.toList() }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = Color(0xFFFF5C8A))
                                }
                                IconButton(onClick = onClearSelection) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear selection")
                                }
                            }
                        }
                    }
                } else if (state.clipboardPaths.isNotEmpty()) {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        highlightAccent = true,
                        cornerRadius = 18.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${if (state.clipboardIsMove) "Move" else "Copy"} ${state.clipboardPaths.size} item(s) here",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Button(
                                onClick = onPasteClipboard,
                                colors = ButtonDefaults.buttonColors(containerColor = tokens.accent)
                            ) {
                                Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Paste")
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }

        if (state.isLoading) {
            LiquidLoadingIndicator(
                label = "Reading directory...",
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
            Spacer(Modifier.height(6.dp))
        }

        // File List
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = bottomContentPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!permissions.hasAllFilesAccess) {
                item(key = "all_files_banner") {
                    StoragePermissionCard(
                        title = "Enable All Files Access",
                        description = "Grant All Files Access in Android Settings to browse every folder, rename, move, copy, or delete audio files.",
                        buttonLabel = "Open Storage Settings",
                        onRequestClick = onRequestAllFilesAccess
                    )
                }
            }

            if (state.entries.isEmpty() && !state.isLoading) {
                item(key = "empty_dir") {
                    GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(20.dp)) {
                        Text(
                            text = state.statusMessage ?: "This folder has no visible items.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary
                        )
                    }
                }
            }

            items(state.entries, key = { it.path }) { entry ->
                val isSelected = entry.path in state.selectedPaths
                var menuOpen by remember { mutableStateOf(false) }

                GlassCard(
                    cornerRadius = 16.dp,
                    highlightAccent = isSelected,
                    onClick = {
                        if (state.selectedPaths.isNotEmpty()) {
                            onToggleSelect(entry.path)
                        } else if (entry.isDirectory) {
                            onNavigateToDir(entry.path)
                        } else if (entry.isAudio) {
                            onPlayAudioFile(entry.path)
                        } else {
                            infoTarget = entry
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onToggleSelect(entry.path) },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = when {
                                    isSelected -> Icons.Rounded.CheckCircle
                                    entry.isDirectory -> Icons.Rounded.Folder
                                    entry.isAudio -> Icons.Rounded.AudioFile
                                    else -> Icons.AutoMirrored.Rounded.InsertDriveFile
                                },
                                contentDescription = entry.name,
                                tint = when {
                                    isSelected -> tokens.accent
                                    entry.isDirectory -> tokens.secondaryAccent
                                    entry.isAudio -> tokens.accent
                                    else -> tokens.textSecondary
                                },
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val meta = if (entry.isDirectory) {
                                "${entry.childCount} items"
                            } else {
                                "${formatFileSize(entry.sizeBytes)} • ${entry.extension.uppercase()}"
                            }
                            Text(meta, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                        }
                        Box {
                            IconButton(onClick = { menuOpen = true }) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "File options", tint = tokens.textSecondary)
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                if (entry.isAudio) {
                                    DropdownMenuItem(
                                        text = { Text("Play") },
                                        onClick = { menuOpen = false; onPlayAudioFile(entry.path) }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Select") },
                                    onClick = { menuOpen = false; onToggleSelect(entry.path) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Rename") },
                                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                    onClick = { menuOpen = false; renameTarget = entry }
                                )
                                DropdownMenuItem(
                                    text = { Text("Copy") },
                                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                                    onClick = { menuOpen = false; onStageClipboard(listOf(entry.path), false) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Move") },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = null) },
                                    onClick = { menuOpen = false; onStageClipboard(listOf(entry.path), true) }
                                )
                                DropdownMenuItem(
                                    text = { Text("File Info") },
                                    leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                                    onClick = { menuOpen = false; infoTarget = entry }
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete") },
                                    leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
                                    onClick = { menuOpen = false; deleteConfirmPaths = listOf(entry.path) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateFolderDialog) {
        var folderName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateFolderDialog = false },
            title = { Text("Create New Folder") },
            text = {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    label = { Text("Folder name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val trimmed = folderName.trim()
                    if (trimmed.isNotEmpty() && trimmed != "." && trimmed != "..") {
                        onCreateFolder(trimmed)
                        showCreateFolderDialog = false
                    }
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFolderDialog = false }) { Text("Cancel") }
            }
        )
    }

    renameTarget?.let { target ->
        var newName by remember(target) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Item") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("New name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val trimmed = newName.trim()
                    if (trimmed.isNotEmpty() && trimmed != "." && trimmed != "..") {
                        onRenameEntry(target.path, trimmed)
                        renameTarget = null
                    }
                }) { Text("Rename") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }

    deleteConfirmPaths?.let { paths ->
        AlertDialog(
            onDismissRequest = { deleteConfirmPaths = null },
            title = { Text("Delete ${paths.size} item(s)?") },
            text = { Text("This permanently deletes the selected file(s) or folder(s) from device storage.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeletePaths(paths)
                    deleteConfirmPaths = null
                }) { Text("Delete", color = Color(0xFFFF5C8A)) }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmPaths = null }) { Text("Cancel") }
            }
        )
    }

    infoTarget?.let { entry ->
        val dateStr = remember(entry.lastModifiedMs) {
            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(entry.lastModifiedMs))
        }
        AlertDialog(
            onDismissRequest = { infoTarget = null },
            title = { Text("File Details") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Name: ${entry.name}", style = MaterialTheme.typography.bodyMedium)
                    Text("Path: ${entry.path}", style = MaterialTheme.typography.bodySmall)
                    Text("Type: ${if (entry.isDirectory) "Directory" else entry.extension.uppercase()}", style = MaterialTheme.typography.bodySmall)
                    if (!entry.isDirectory) Text("Size: ${formatFileSize(entry.sizeBytes)}", style = MaterialTheme.typography.bodySmall)
                    Text("Modified: $dateStr", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { infoTarget = null }) { Text("Close") }
            }
        )
    }
}
