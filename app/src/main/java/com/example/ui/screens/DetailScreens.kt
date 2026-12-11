package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.scanner.LibrarySnapshot
import com.example.model.Song
import com.example.ui.components.ArtworkImage
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconButton
import com.example.ui.components.SongRowCard
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.LocalLuminaTheme
import com.example.viewmodel.PlaylistWithSongs

@Composable
fun SongCollectionDetailScreen(
    title: String,
    subtitle: String,
    artworkUri: String?,
    songs: List<Song>,
    currentPlayingId: Long?,
    favoriteIds: Set<Long>,
    onBack: () -> Unit,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onSongMore: (Song) -> Unit,
    bottomContentPadding: Dp
) {
    val tokens = LocalLuminaTheme.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                onClick = onBack
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = bottomContentPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "collection_hero") {
                GlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ArtworkImage(
                            artworkUri = artworkUri ?: songs.firstNotNullOfOrNull { it.artworkUri },
                            contentDescription = title,
                            modifier = Modifier.size(96.dp),
                            cornerRadius = 18.dp
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.headlineSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { if (songs.isNotEmpty()) onPlaySongs(songs, 0) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = tokens.accent,
                                        contentColor = if (tokens.isDark) Color(0xFF0E081A) else Color.White
                                    )
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Play")
                                }
                                GlassIconButton(
                                    icon = Icons.Rounded.Shuffle,
                                    contentDescription = "Shuffle",
                                    onClick = { if (songs.isNotEmpty()) onPlaySongs(songs.shuffled(), 0) }
                                )
                            }
                        }
                    }
                }
            }

            items(songs.size, key = { songs[it].id }) { idx ->
                val song = songs[idx]
                SongRowCard(
                    song = song,
                    isPlaying = song.id == currentPlayingId,
                    isFavorite = song.id in favoriteIds,
                    onPlay = { onPlaySongs(songs, idx) },
                    onMoreClick = { onSongMore(song) }
                )
            }
        }
    }
}

@Composable
fun PlaylistDetailScreen(
    playlist: PlaylistWithSongs?,
    currentPlayingId: Long?,
    favoriteIds: Set<Long>,
    onBack: () -> Unit,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onMoveSong: (Long, List<Song>, Int, Int) -> Unit,
    onRemoveSong: (Long, Long) -> Unit,
    onSongMore: (Song) -> Unit,
    bottomContentPadding: Dp
) {
    val tokens = LocalLuminaTheme.current
    if (playlist == null) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().padding(20.dp)) {
            GlassIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack)
            Spacer(Modifier.height(16.dp))
            Text("Playlist not found", style = MaterialTheme.typography.titleLarge)
        }
        return
    }

    val songs = playlist.songs
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(playlist.playlist.name, style = MaterialTheme.typography.titleLarge)
                Text("${songs.size} tracks • Use arrows to reorder", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
            }
            if (songs.isNotEmpty()) {
                Button(
                    onClick = { onPlaySongs(songs, 0) },
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.accent)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Play")
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = bottomContentPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(songs.size, key = { "${playlist.playlist.id}_${songs[it].id}_$it" }) { idx ->
                val song = songs[idx]
                val isPlaying = song.id == currentPlayingId
                GlassCard(
                    cornerRadius = 18.dp,
                    highlightAccent = isPlaying,
                    onClick = { onPlaySongs(songs, idx) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArtworkImage(
                            artworkUri = song.artworkUri,
                            contentDescription = song.title,
                            modifier = Modifier.size(50.dp),
                            cornerRadius = 12.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = song.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isPlaying) tokens.accent else tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${song.artist} • ${formatDurationMs(song.durationMs)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (song.id in favoriteIds) {
                            Icon(
                                Icons.Rounded.Favorite,
                                contentDescription = "Favorite",
                                tint = tokens.secondaryAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Column {
                            IconButton(
                                enabled = idx > 0,
                                onClick = { onMoveSong(playlist.playlist.id, songs, idx, idx - 1) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                enabled = idx < songs.lastIndex,
                                onClick = { onMoveSong(playlist.playlist.id, songs, idx, idx + 1) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                            }
                        }
                        IconButton(
                            onClick = { onRemoveSong(playlist.playlist.id, song.id) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Remove from playlist", tint = tokens.textSecondary, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = { onSongMore(song) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "Song options", tint = tokens.textSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SearchScreen(
    library: LibrarySnapshot,
    currentPlayingId: Long?,
    favoriteIds: Set<Long>,
    onBack: () -> Unit,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onOpenAlbum: (Long) -> Unit,
    onOpenArtist: (String) -> Unit,
    onSongMore: (Song) -> Unit,
    bottomContentPadding: Dp
) {
    val tokens = LocalLuminaTheme.current
    var query by remember { mutableStateOf("") }

    val matchingSongs = remember(query, library.songs) {
        if (query.isBlank()) library.songs.take(25)
        else {
            val q = query.trim().lowercase()
            library.songs.filter {
                it.title.lowercase().contains(q) ||
                    it.artist.lowercase().contains(q) ||
                    it.album.lowercase().contains(q)
            }
        }
    }
    val matchingAlbums = remember(query, library.albums) {
        if (query.isBlank()) emptyList()
        else library.albums.filter { it.name.contains(query, true) || it.artist.contains(query, true) }.take(8)
    }
    val matchingArtists = remember(query, library.artists) {
        if (query.isBlank()) emptyList()
        else library.artists.filter { it.name.contains(query, true) }.take(8)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack)
            Spacer(Modifier.width(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search songs, albums, artists...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = tokens.glassCardColor,
                    unfocusedContainerColor = tokens.glassCardColor,
                    focusedBorderColor = tokens.accent,
                    unfocusedBorderColor = tokens.glassBorderColor
                ),
                modifier = Modifier.weight(1f)
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = bottomContentPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (matchingAlbums.isNotEmpty()) {
                item(key = "hdr_albums") {
                    Text("Albums", style = MaterialTheme.typography.titleMedium, color = tokens.accent)
                }
                items(matchingAlbums.size, key = { "alb_${matchingAlbums[it].id}" }) { idx ->
                    val alb = matchingAlbums[idx]
                    GlassCard(cornerRadius = 16.dp, onClick = { onOpenAlbum(alb.id) }, contentPadding = PaddingValues(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ArtworkImage(alb.artworkUri, alb.name, modifier = Modifier.size(44.dp), cornerRadius = 10.dp)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(alb.name, style = MaterialTheme.typography.titleSmall)
                                Text(alb.artist, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                            }
                        }
                    }
                }
            }

            if (matchingArtists.isNotEmpty()) {
                item(key = "hdr_artists") {
                    Text("Artists", style = MaterialTheme.typography.titleMedium, color = tokens.accent)
                }
                items(matchingArtists.size, key = { "art_${matchingArtists[it].name}" }) { idx ->
                    val art = matchingArtists[idx]
                    GlassCard(cornerRadius = 16.dp, onClick = { onOpenArtist(art.name) }, contentPadding = PaddingValues(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ArtworkImage(art.artworkUri, art.name, modifier = Modifier.size(44.dp), isCircular = true)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(art.name, style = MaterialTheme.typography.titleSmall)
                                Text("${art.songCount} tracks", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                            }
                        }
                    }
                }
            }

            item(key = "hdr_songs") {
                Text(
                    if (query.isBlank()) "Quick Picks" else "Songs (${matchingSongs.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.accent
                )
            }
            items(matchingSongs.size, key = { "sng_${matchingSongs[it].id}" }) { idx ->
                val song = matchingSongs[idx]
                SongRowCard(
                    song = song,
                    isPlaying = song.id == currentPlayingId,
                    isFavorite = song.id in favoriteIds,
                    onPlay = { onPlaySongs(matchingSongs, idx) },
                    onMoreClick = { onSongMore(song) }
                )
            }
        }
    }
}
