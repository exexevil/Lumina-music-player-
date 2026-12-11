package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.scanner.LibrarySnapshot
import com.example.data.storage.StoragePermissionState
import com.example.model.Album
import com.example.model.Artist
import com.example.model.HomeSectionConfig
import com.example.model.FrontUiCustomization
import com.example.model.HomeSectionType
import com.example.model.Song
import com.example.ui.components.ArtworkImage
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassPillChip
import com.example.ui.components.LiquidLoadingIndicator
import com.example.ui.components.SongRowCard
import com.example.ui.components.StoragePermissionCard
import com.example.ui.theme.LocalLuminaTheme
import com.example.viewmodel.PlaylistWithSongs
import java.util.Calendar

@Composable
fun HomeScreen(
    profileName: String,
    profileAvatarUri: String?,
    library: LibrarySnapshot,
    permissions: StoragePermissionState,
    homeSections: List<HomeSectionConfig>,
    frontUiCustomization: FrontUiCustomization = FrontUiCustomization.default(),
    recentlyPlayed: List<Song>,
    recentlyAdded: List<Song>,
    mostPlayed: List<Song>,
    favorites: List<Song>,
    playlists: List<PlaylistWithSongs>,
    currentPlayingId: Long?,
    favoriteIds: Set<Long>,
    onRequestAudioPermission: () -> Unit,
    onRescanLibrary: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenVisualizer: () -> Unit,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onOpenAlbum: (Long) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onOpenGenre: (String) -> Unit,
    onSongMore: (Song) -> Unit,
    onUpdateHomeSections: (List<HomeSectionConfig>) -> Unit,
    onUpdateProfile: (String, String?) -> Unit,
    bottomContentPadding: androidx.compose.ui.unit.Dp
) {
    val tokens = LocalLuminaTheme.current
    var showCustomizeHome by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var selectedQuickFilter by remember { mutableStateOf("All") }

    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            in 17..21 -> "Good Evening"
            else -> "Late Night Vibes"
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(frontUiCustomization.sectionSpacingDp.dp)
    ) {
        // Header with Profile Avatar, Greeting, Search, Visualizer & Customize
        item(key = "home_header") {
            Column(modifier = Modifier.padding(horizontal = frontUiCustomization.contentPaddingDp.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (frontUiCustomization.showProfileHeader) Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(28.dp))
                            .clickable { showProfileDialog = true }
                            .padding(end = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, tokens.accent, CircleShape)
                        ) {
                            if (!profileAvatarUri.isNullOrBlank()) {
                                AsyncImage(
                                    model = ImageRequest.Builder(LocalContext.current)
                                        .data(Uri.parse(profileAvatarUri))
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = "Profile avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.img_profile_avatar_1796991408407),
                                    contentDescription = "Profile avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "$greeting ${frontUiCustomization.headingEmoji}",
                                style = MaterialTheme.typography.labelLarge,
                                color = tokens.textSecondary
                            )
                            Text(
                                text = profileName,
                                style = MaterialTheme.typography.headlineMedium,
                                color = tokens.textPrimary
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassIconButton(
                            icon = Icons.Rounded.Search,
                            contentDescription = "Search music",
                            onClick = onOpenSearch,
                            modifier = Modifier.testTag("home_search_button")
                        )
                        GlassIconButton(
                            icon = Icons.Rounded.Equalizer,
                            contentDescription = "Audio Visualizer",
                            onClick = onOpenVisualizer,
                            modifier = Modifier.testTag("home_visualizer_button")
                        )
                        GlassIconButton(
                            icon = Icons.Rounded.Tune,
                            contentDescription = "Customize Home",
                            onClick = { showCustomizeHome = true },
                            modifier = Modifier.testTag("home_customize_button")
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Quick Mood/Category Pills (matching reference screenshots)
                if (frontUiCustomization.showQuickFilters) {
                    val quickFilters = listOf("All", "Recent", "Favorites", "Top Played", "Albums")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(quickFilters) { label ->
                            GlassPillChip(
                                label = label,
                                selected = selectedQuickFilter == label,
                                onClick = { selectedQuickFilter = label }
                            )
                        }
                    }
                }
            }
        }

        if (frontUiCustomization.showDecorations && frontUiCustomization.stickers.isNotEmpty()) {
            item(key = "home_front_stickers") {
                LazyRow(
                    modifier = Modifier.padding(horizontal = frontUiCustomization.contentPaddingDp.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(frontUiCustomization.stickers, key = { it.id }) { sticker ->
                        Text(
                            text = sticker.emoji,
                            fontSize = (20f * sticker.scale).sp,
                            modifier = Modifier.graphicsLayer { alpha = sticker.opacity; rotationZ = sticker.rotation }
                        )
                    }
                }
            }
        }

        if (library.isScanning) {
            item(key = "home_scanning_indicator") {
                LiquidLoadingIndicator(
                    label = "Scanning your music library...",
                    modifier = Modifier.padding(horizontal = frontUiCustomization.contentPaddingDp.dp)
                )
            }
        }

        // Permission or Empty Library Prompt
        if (!permissions.hasAudioRead && !permissions.hasAllFilesAccess) {
            item(key = "home_perm_card") {
                StoragePermissionCard(
                    title = "Grant Music Access",
                    description = "Lumina needs audio storage permission to scan your offline music files, album artwork, and LRC lyrics.",
                    buttonLabel = "Allow Audio Access",
                    onRequestClick = onRequestAudioPermission,
                    modifier = Modifier.padding(horizontal = frontUiCustomization.contentPaddingDp.dp)
                )
            }
        } else if (library.songs.isEmpty() && !library.isScanning) {
            item(key = "home_empty_card") {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = frontUiCustomization.contentPaddingDp.dp),
                    contentPadding = PaddingValues(20.dp)
                ) {
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = "No Offline Audio Found Yet",
                            style = MaterialTheme.typography.titleLarge,
                            color = tokens.textPrimary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Add MP3, FLAC, WAV, or M4A tracks to your device storage, or run a fresh scan.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = onRescanLibrary,
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.accent)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Scan Device Audio")
                        }
                    }
                }
            }
        }

        // Render Home Sections in User-Configured Order & Visibility
        val visibleSections = homeSections.filter { sec ->
            sec.visible && when (selectedQuickFilter) {
                "Recent" -> sec.type == HomeSectionType.RECENTLY_PLAYED || sec.type == HomeSectionType.RECENTLY_ADDED
                "Favorites" -> sec.type == HomeSectionType.FAVORITES
                "Top Played" -> sec.type == HomeSectionType.MOST_PLAYED
                "Albums" -> sec.type == HomeSectionType.ALBUMS
                else -> true
            }
        }

        visibleSections.forEach { section ->
            when (section.type) {
                HomeSectionType.FEATURED_PICK -> {
                    item(key = "sec_featured") {
                        val featuredList = remember(favorites, recentlyPlayed, library.songs) {
                            favorites.ifEmpty { recentlyPlayed }.ifEmpty { library.songs }
                        }
                        FeaturedHeroCard(
                            songCount = library.songs.size,
                            featuredSong = featuredList.firstOrNull(),
                            onStartListening = {
                                if (featuredList.isNotEmpty()) {
                                    onPlaySongs(featuredList.shuffled(), 0)
                                } else {
                                    onRescanLibrary()
                                }
                            },
                            modifier = Modifier.padding(horizontal = frontUiCustomization.contentPaddingDp.dp)
                        )
                    }
                }

                HomeSectionType.QUICK_CATEGORIES -> {
                    if (library.genres.isNotEmpty()) {
                        item(key = "sec_genres") {
                            SectionHeader("Genres & Moods", modifier = Modifier.padding(horizontal = frontUiCustomization.contentPaddingDp.dp))
                            Spacer(Modifier.height(10.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = frontUiCustomization.contentPaddingDp.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(library.genres.take(12), key = { it.name }) { genre ->
                                    GlassCard(
                                        cornerRadius = frontUiCustomization.cornerRadiusDp.dp,
                                        onClick = { onOpenGenre(genre.name) },
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                                    ) {
                                        Column {
                                            Text(
                                                text = genre.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = tokens.textPrimary
                                            )
                                            Text(
                                                text = "${genre.songCount} tracks",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tokens.textSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HomeSectionType.RECENTLY_PLAYED -> {
                    if (recentlyPlayed.isNotEmpty()) {
                        item(key = "sec_rec_played") {
                            HorizontalSongCarousel(
                                title = "Recently Played",
                                songs = recentlyPlayed.take(15),
                                onPlaySong = { idx -> onPlaySongs(recentlyPlayed, idx) },
                                onSongMore = onSongMore
                            )
                        }
                    }
                }

                HomeSectionType.RECENTLY_ADDED -> {
                    if (recentlyAdded.isNotEmpty()) {
                        item(key = "sec_rec_added") {
                            HorizontalSongCarousel(
                                title = "Recently Added",
                                songs = recentlyAdded.take(15),
                                onPlaySong = { idx -> onPlaySongs(recentlyAdded, idx) },
                                onSongMore = onSongMore
                            )
                        }
                    }
                }

                HomeSectionType.MOST_PLAYED -> {
                    if (mostPlayed.isNotEmpty()) {
                        item(key = "sec_most_played") {
                            HorizontalSongCarousel(
                                title = "Most Played",
                                songs = mostPlayed.take(15),
                                onPlaySong = { idx -> onPlaySongs(mostPlayed, idx) },
                                onSongMore = onSongMore
                            )
                        }
                    }
                }

                HomeSectionType.FAVORITES -> {
                    if (favorites.isNotEmpty()) {
                        item(key = "sec_favorites") {
                            SectionHeader("My Favorites", modifier = Modifier.padding(horizontal = frontUiCustomization.contentPaddingDp.dp))
                            Spacer(Modifier.height(10.dp))
                            Column(
                                modifier = Modifier.padding(horizontal = frontUiCustomization.contentPaddingDp.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                favorites.take(5).forEachIndexed { idx, song ->
                                    SongRowCard(
                                        song = song,
                                        isPlaying = song.id == currentPlayingId,
                                        isFavorite = song.id in favoriteIds,
                                        onPlay = { onPlaySongs(favorites, idx) },
                                        onMoreClick = { onSongMore(song) }
                                    )
                                }
                            }
                        }
                    }
                }

                HomeSectionType.ALBUMS -> {
                    if (library.albums.isNotEmpty()) {
                        item(key = "sec_albums") {
                            HorizontalAlbumCarousel(
                                albums = library.albums.take(16),
                                onOpenAlbum = onOpenAlbum
                            )
                        }
                    }
                }

                HomeSectionType.ARTISTS -> {
                    if (library.artists.isNotEmpty()) {
                        item(key = "sec_artists") {
                            HorizontalArtistCarousel(
                                artists = library.artists.take(16),
                                onOpenArtist = onOpenArtist
                            )
                        }
                    }
                }

                HomeSectionType.PLAYLISTS -> {
                    if (playlists.isNotEmpty()) {
                        item(key = "sec_playlists") {
                            HorizontalPlaylistCarousel(
                                playlists = playlists,
                                onOpenPlaylist = onOpenPlaylist
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCustomizeHome) {
        HomeCustomizeSheet(
            sections = homeSections,
            onDismiss = { showCustomizeHome = false },
            onSave = { updated ->
                onUpdateHomeSections(updated)
                showCustomizeHome = false
            }
        )
    }

    if (showProfileDialog) {
        ProfileEditDialog(
            currentName = profileName,
            currentAvatarUri = profileAvatarUri,
            onDismiss = { showProfileDialog = false },
            onSave = { name, uri ->
                onUpdateProfile(name, uri)
                showProfileDialog = false
            }
        )
    }
}

@Composable
private fun FeaturedHeroCard(
    songCount: Int,
    featuredSong: Song?,
    onStartListening: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLuminaTheme.current
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .height(186.dp),
        cornerRadius = (tokens.cardRadiusDp + 4f).coerceAtMost(32f).dp,
        highlightAccent = true,
        onClick = onStartListening
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_featured_backdrop_1796991408140),
                contentDescription = "Featured Mix Backdrop",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xD9100920),
                                Color(0x99180D30),
                                Color(0x44000000)
                            )
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "TODAY'S MIX",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = featuredSong?.album ?: "Offline Hi-Fi Mix",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (songCount > 0) "$songCount local tracks ready" else "Tap to scan library",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = tokens.accent,
                        modifier = Modifier.testTag("hero_start_listening")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = tokens.onAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Start Listening",
                                style = MaterialTheme.typography.labelLarge,
                                color = tokens.onAccent
                            )
                        }
                    }
                }
                if (featuredSong != null) {
                    Spacer(Modifier.width(12.dp))
                    ArtworkImage(
                        artworkUri = featuredSong.artworkUri,
                        contentDescription = featuredSong.title,
                        modifier = Modifier
                            .size(104.dp)
                            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(20.dp)),
                        cornerRadius = 20.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    val tokens = LocalLuminaTheme.current
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = tokens.textPrimary,
        modifier = modifier
    )
}

@Composable
private fun HorizontalSongCarousel(
    title: String,
    songs: List<Song>,
    onPlaySong: (Int) -> Unit,
    onSongMore: (Song) -> Unit
) {
    val tokens = LocalLuminaTheme.current
    Column {
        SectionHeader(title, modifier = Modifier.padding(horizontal = frontUiCustomization.contentPaddingDp.dp))
        Spacer(Modifier.height(12.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = frontUiCustomization.contentPaddingDp.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(songs.size, key = { idx -> "${title}_${songs[idx].id}" }) { idx ->
                val song = songs[idx]
                GlassCard(
                    modifier = Modifier.width(152.dp),
                    cornerRadius = 20.dp,
                    onClick = { onPlaySong(idx) },
                    contentPadding = PaddingValues(10.dp)
                ) {
                    Column {
                        Box {
                            ArtworkImage(
                                artworkUri = song.artworkUri,
                                contentDescription = song.title,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(132.dp),
                                cornerRadius = 14.dp
                            )
                            Surface(
                                shape = CircleShape,
                                color = Color(0xAA100B20),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                                    .size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Play",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = song.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = tokens.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = song.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onSongMore(song) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Favorite,
                                    contentDescription = "Options",
                                    tint = tokens.textSecondary.copy(alpha = 0.65f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HorizontalAlbumCarousel(
    albums: List<Album>,
    onOpenAlbum: (Long) -> Unit
) {
    val tokens = LocalLuminaTheme.current
    Column {
        SectionHeader("Albums", modifier = Modifier.padding(horizontal = frontUiCustomization.contentPaddingDp.dp))
        Spacer(Modifier.height(12.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = frontUiCustomization.contentPaddingDp.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(albums, key = { it.id }) { album ->
                GlassCard(
                    modifier = Modifier.width(156.dp),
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
                                .height(136.dp),
                            cornerRadius = 14.dp
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = album.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${album.artist} • ${album.songCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HorizontalArtistCarousel(
    artists: List<Artist>,
    onOpenArtist: (String) -> Unit
) {
    val tokens = LocalLuminaTheme.current
    Column {
        SectionHeader("Artists", modifier = Modifier.padding(horizontal = frontUiCustomization.contentPaddingDp.dp))
        Spacer(Modifier.height(12.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = frontUiCustomization.contentPaddingDp.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(artists, key = { it.name }) { artist ->
                GlassCard(
                    modifier = Modifier.width(126.dp),
                    cornerRadius = 20.dp,
                    onClick = { onOpenArtist(artist.name) },
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        ArtworkImage(
                            artworkUri = artist.artworkUri,
                            contentDescription = artist.name,
                            modifier = Modifier.size(86.dp),
                            isCircular = true
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = artist.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${artist.songCount} songs",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HorizontalPlaylistCarousel(
    playlists: List<PlaylistWithSongs>,
    onOpenPlaylist: (Long) -> Unit
) {
    val tokens = LocalLuminaTheme.current
    Column {
        SectionHeader("Your Playlists", modifier = Modifier.padding(horizontal = frontUiCustomization.contentPaddingDp.dp))
        Spacer(Modifier.height(12.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = frontUiCustomization.contentPaddingDp.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(playlists, key = { it.playlist.id }) { pl ->
                GlassCard(
                    modifier = Modifier.width(164.dp),
                    cornerRadius = 20.dp,
                    onClick = { onOpenPlaylist(pl.playlist.id) },
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(98.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(tokens.accent.copy(alpha = 0.65f), tokens.secondaryAccent.copy(alpha = 0.55f))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            val art = pl.songs.firstNotNullOfOrNull { it.artworkUri }
                            if (art != null) {
                                ArtworkImage(
                                    artworkUri = art,
                                    contentDescription = pl.playlist.name,
                                    modifier = Modifier.fillMaxSize(),
                                    cornerRadius = 14.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(42.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = pl.playlist.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${pl.songs.size} tracks",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeCustomizeSheet(
    sections: List<HomeSectionConfig>,
    onDismiss: () -> Unit,
    onSave: (List<HomeSectionConfig>) -> Unit
) {
    val tokens = LocalLuminaTheme.current
    var editable by remember(sections) { mutableStateOf(sections) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (tokens.isDark) Color(0xEE16102A) else Color(0xF6F6F4FF),
        contentColor = tokens.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Customize Home Screen", style = MaterialTheme.typography.titleLarge)
                Button(
                    onClick = { onSave(editable) },
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.accent)
                ) { Text("Save") }
            }
            Spacer(Modifier.height(10.dp))
            LazyColumn(
                modifier = Modifier.height(360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(editable.size, key = { editable[it].type.name }) { idx ->
                    val item = editable[idx]
                    GlassCard(
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.type.title,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                enabled = idx > 0,
                                onClick = {
                                    val m = editable.toMutableList()
                                    val moved = m.removeAt(idx)
                                    m.add(idx - 1, moved)
                                    editable = m
                                }
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up")
                            }
                            IconButton(
                                enabled = idx < editable.lastIndex,
                                onClick = {
                                    val m = editable.toMutableList()
                                    val moved = m.removeAt(idx)
                                    m.add(idx + 1, moved)
                                    editable = m
                                }
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down")
                            }
                            Switch(
                                checked = item.visible,
                                onCheckedChange = { checked ->
                                    editable = editable.toMutableList().also {
                                        it[idx] = item.copy(visible = checked)
                                    }
                                }
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun ProfileEditDialog(
    currentName: String,
    currentAvatarUri: String?,
    onDismiss: () -> Unit,
    onSave: (String, String?) -> Unit
) {
    var name by remember { mutableStateOf(currentName) }
    var avatarUri by remember { mutableStateOf(currentAvatarUri) }
    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) avatarUri = uri.toString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Customize Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Display Name") },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    ) { Text("Pick Avatar") }
                    if (avatarUri != null) {
                        TextButton(onClick = { avatarUri = null }) { Text("Reset") }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, avatarUri) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
