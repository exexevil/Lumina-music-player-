package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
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
import com.example.data.scanner.LibrarySnapshot
import com.example.model.Song
import com.example.model.SongSortOrder
import com.example.ui.components.ArtworkImage
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassPillChip
import com.example.ui.components.LiquidLoadingIndicator
import com.example.ui.components.SongRowCard
import com.example.ui.theme.LocalLuminaTheme
import com.example.viewmodel.PlaylistWithSongs

private enum class LibraryTab(val label: String) {
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    GENRES("Genres"),
    FOLDERS("Folders"),
    PLAYLISTS("Playlists")
}

@Composable
fun LibraryScreen(
    library: LibrarySnapshot,
    playlists: List<PlaylistWithSongs>,
    favoriteIds: Set<Long>,
    currentPlayingId: Long?,
    sortOrder: SongSortOrder,
    sortAscending: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSelectSortOrder: (SongSortOrder) -> Unit,
    onRescan: () -> Unit,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onSongMore: (Song) -> Unit,
    onOpenAlbum: (Long) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenGenre: (String) -> Unit,
    onOpenFolder: (String, String) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onRenamePlaylist: (Long, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    getSortedSongs: (List<Song>) -> List<Song>,
    bottomContentPadding: Dp
) {
    val tokens = LocalLuminaTheme.current
    var selectedTab by remember { mutableStateOf(LibraryTab.SONGS) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<PlaylistWithSongs?>(null) }

    val filteredSongs = remember(library.songs, searchQuery, sortOrder, sortAscending) {
        val base = if (searchQuery.isBlank()) library.songs else {
            val q = searchQuery.trim().lowercase()
            library.songs.filter {
                it.title.lowercase().contains(q) ||
                    it.artist.lowercase().contains(q) ||
                    it.album.lowercase().contains(q) ||
                    it.genre.lowercase().contains(q)
            }
        }
        getSortedSongs(base)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 12.dp)
    ) {
        // Title & Actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("My Music", style = MaterialTheme.typography.headlineLarge, color = tokens.textPrimary)
                Text(
                    text = if (library.isScanning) "Scanning audio library..." else "${library.songs.size} tracks • ${library.albums.size} albums",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.Sort,
                        contentDescription = "Sort tracks",
                        onClick = { showSortMenu = true }
                    )
                    DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                        SongSortOrder.entries.forEach { order ->
                            DropdownMenuItem(
                                text = {
                                    val arrow = if (order == sortOrder) (if (sortAscending) " ↑" else " ↓") else ""
                                    Text("${order.label}$arrow")
                                },
                                onClick = {
                                    onSelectSortOrder(order)
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }
                GlassIconButton(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = "Rescan library",
                    onClick = onRescan,
                    modifier = Modifier.testTag("library_rescan_btn")
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Search Field
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Filter songs, artists, albums...") },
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
                .testTag("library_search_input")
        )

        Spacer(Modifier.height(12.dp))

        // Category Tabs
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(LibraryTab.entries) { tab ->
                GlassPillChip(
                    label = tab.label,
                    selected = tab == selectedTab,
                    onClick = { selectedTab = tab }
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        if (library.isScanning) {
            LiquidLoadingIndicator(
                label = "Indexing local audio files...",
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(Modifier.height(10.dp))
        }

        // Tab Body with fluid transition
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
            label = "library_tab_transition",
            modifier = Modifier.fillMaxSize()
        ) { activeTab ->
        when (activeTab) {
            LibraryTab.SONGS -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = bottomContentPadding),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (filteredSongs.isNotEmpty()) {
                        item(key = "shuffle_all_bar") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${filteredSongs.size} songs",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = tokens.textSecondary
                                )
                                Button(
                                    onClick = { onPlaySongs(filteredSongs.shuffled(), 0) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = tokens.accent,
                                        contentColor = if (tokens.isDark) Color(0xFF0E081A) else Color.White
                                    ),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Shuffle All")
                                }
                            }
                        }
                    }
                    items(filteredSongs.size, key = { filteredSongs[it].id }) { idx ->
                        val song = filteredSongs[idx]
                        SongRowCard(
                            song = song,
                            isPlaying = song.id == currentPlayingId,
                            isFavorite = song.id in favoriteIds,
                            onPlay = { onPlaySongs(filteredSongs, idx) },
                            onMoreClick = { onSongMore(song) }
                        )
                    }
                }
            }

            LibraryTab.ALBUMS -> {
                val filteredAlbums = library.albums.filter {
                    searchQuery.isBlank() || it.name.contains(searchQuery, true) || it.artist.contains(searchQuery, true)
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 152.dp),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = bottomContentPadding),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredAlbums, key = { it.id }) { album ->
                        GlassCard(
                            cornerRadius = 20.dp,
                            onClick = { onOpenAlbum(album.id) },
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Column {
                                ArtworkImage(
                                    artworkUri = album.artworkUri,
                                    contentDescription = album.name,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp),
                                    cornerRadius = 14.dp
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(album.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${album.artist} • ${album.songCount}", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            LibraryTab.ARTISTS -> {
                val filteredArtists = library.artists.filter {
                    searchQuery.isBlank() || it.name.contains(searchQuery, true)
                }
                LazyColumn(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = bottomContentPadding),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredArtists, key = { it.name }) { artist ->
                        GlassCard(
                            cornerRadius = 18.dp,
                            onClick = { onOpenArtist(artist.name) },
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                ArtworkImage(
                                    artworkUri = artist.artworkUri,
                                    contentDescription = artist.name,
                                    modifier = Modifier.size(54.dp),
                                    isCircular = true
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(artist.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${artist.albumCount} albums • ${artist.songCount} songs", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                                }
                                Icon(Icons.Rounded.Person, contentDescription = null, tint = tokens.accent)
                            }
                        }
                    }
                }
            }

            LibraryTab.GENRES -> {
                LazyColumn(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = bottomContentPadding),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(library.genres, key = { it.name }) { genre ->
                        GlassCard(
                            cornerRadius = 18.dp,
                            onClick = { onOpenGenre(genre.name) },
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(28.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(genre.name, style = MaterialTheme.typography.titleMedium)
                                    Text("${genre.songCount} tracks", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                                }
                            }
                        }
                    }
                }
            }

            LibraryTab.FOLDERS -> {
                LazyColumn(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = bottomContentPadding),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(library.folders, key = { it.path }) { folder ->
                        GlassCard(
                            cornerRadius = 18.dp,
                            onClick = { onOpenFolder(folder.path, folder.name) },
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Rounded.Folder, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(30.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(folder.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${folder.songCount} tracks • ${folder.path}", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            LibraryTab.PLAYLISTS -> {
                LazyColumn(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = bottomContentPadding),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "create_pl_btn") {
                        GlassCard(
                            cornerRadius = 18.dp,
                            highlightAccent = true,
                            onClick = { showCreatePlaylist = true },
                            contentPadding = PaddingValues(16.dp),
                            modifier = Modifier.testTag("create_playlist_card")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(28.dp))
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("Create New Playlist", style = MaterialTheme.typography.titleMedium)
                                    Text("Build and reorder your custom collection", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                                }
                            }
                        }
                    }
                    items(playlists, key = { it.playlist.id }) { pl ->
                        var menuOpen by remember { mutableStateOf(false) }
                        GlassCard(
                            cornerRadius = 18.dp,
                            onClick = { onOpenPlaylist(pl.playlist.id) },
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                val art = pl.songs.firstNotNullOfOrNull { it.artworkUri }
                                if (art != null) {
                                    ArtworkImage(art, pl.playlist.name, modifier = Modifier.size(54.dp), cornerRadius = 12.dp)
                                } else {
                                    GlassCard(modifier = Modifier.size(54.dp), cornerRadius = 12.dp) {
                                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, contentDescription = null, tint = tokens.accent)
                                        }
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pl.playlist.name, style = MaterialTheme.typography.titleMedium)
                                    Text("${pl.songs.size} songs", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                                }
                                Box {
                                    IconButton(onClick = { menuOpen = true }) {
                                        Icon(Icons.Rounded.MoreVert, contentDescription = "Playlist options")
                                    }
                                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                        DropdownMenuItem(
                                            text = { Text("Rename") },
                                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                            onClick = {
                                                menuOpen = false
                                                renameTarget = pl
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Delete") },
                                            leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
                                            onClick = {
                                                menuOpen = false
                                                onDeletePlaylist(pl.playlist.id)
                                            }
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
    }

    if (showCreatePlaylist) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePlaylist = false },
            title = { Text("Create Playlist") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        onCreatePlaylist(name)
                        showCreatePlaylist = false
                    }
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylist = false }) { Text("Cancel") }
            }
        )
    }

    renameTarget?.let { pl ->
        var newName by remember(pl) { mutableStateOf(pl.playlist.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Playlist") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Playlist Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newName.isNotBlank()) {
                        onRenamePlaylist(pl.playlist.id, newName)
                        renameTarget = null
                    }
                }) { Text("Rename") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }
}
