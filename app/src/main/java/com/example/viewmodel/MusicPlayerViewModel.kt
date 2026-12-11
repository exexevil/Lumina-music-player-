package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.LuminaApp
import com.example.audio.VisualizerFrame
import com.example.data.db.PlaylistEntity
import com.example.data.scanner.LibrarySnapshot
import com.example.data.scanner.LyricsParser
import com.example.data.storage.StoragePermissionState
import com.example.data.storage.StorageRoot
import com.example.model.AudioSettings
import com.example.model.FileEntry
import com.example.model.FileSortOrder
import com.example.model.HomeSectionConfig
import com.example.model.FrontUiCustomization
import com.example.model.LibrarySettings
import com.example.model.LyricsData
import com.example.model.PlayerSnapshot
import com.example.model.Song
import com.example.model.SongSortOrder
import com.example.model.VisualizerSettings
import com.example.model.VisualizerStyle
import com.example.model.WidgetSettings
import com.example.theme.BackupPlaylist
import com.example.theme.LuminaBackupPayload
import com.example.theme.NavigationConfig
import com.example.theme.MiniPlayerSettings
import com.example.theme.ThemeConfig
import com.example.theme.ThemePreset
import com.example.widget.WidgetStateStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

data class FileManagerUiState(
    val currentPath: String = "",
    val roots: List<StorageRoot> = emptyList(),
    val entries: List<FileEntry> = emptyList(),
    val sortOrder: FileSortOrder = FileSortOrder.NAME,
    val ascending: Boolean = true,
    val audioOnly: Boolean = false,
    val searchQuery: String = "",
    val selectedPaths: Set<String> = emptySet(),
    val clipboardPaths: List<String> = emptyList(),
    val clipboardIsMove: Boolean = false,
    val isLoading: Boolean = false,
    val statusMessage: String? = null
)

data class PlaylistWithSongs(
    val playlist: PlaylistEntity,
    val songs: List<Song>
)

class MusicPlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as LuminaApp
    val themeRepository = app.themeRepository
    val storageManager = app.storageManager
    val audioScanner = app.audioScanner
    val dbRepository = app.dbRepository
    val playbackController = app.playbackController
    val visualizerEngine = app.visualizerEngine
    val metadataExtractor = app.metadataExtractor

    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true; encodeDefaults = true }

    private val _themeConfig = MutableStateFlow(ThemeConfig())
    val themeConfig: StateFlow<ThemeConfig> = _themeConfig.asStateFlow()

    private val _navigationConfig = MutableStateFlow(NavigationConfig())
    val navigationConfig: StateFlow<NavigationConfig> = _navigationConfig.asStateFlow()

    val profileName: StateFlow<String> = themeRepository.profileNameFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, "Listener")

    val profileAvatarUri: StateFlow<String?> = themeRepository.profileAvatarUriFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val homeSections: StateFlow<List<HomeSectionConfig>> = themeRepository.homeSectionsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, themeRepository.defaultHomeSections())

    val frontUiCustomization: StateFlow<FrontUiCustomization> = themeRepository.frontUiCustomizationFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, FrontUiCustomization.default())

    fun updateFrontUiCustomization(settings: FrontUiCustomization) {
        viewModelScope.launch {
            themeRepository.updateFrontUiCustomization(settings)
        }
    }

    private val _audioSettings = MutableStateFlow(AudioSettings())
    val audioSettings: StateFlow<AudioSettings> = _audioSettings.asStateFlow()

    private val _visualizerSettings = MutableStateFlow(VisualizerSettings())
    val visualizerSettings: StateFlow<VisualizerSettings> = _visualizerSettings.asStateFlow()

    val librarySettings: StateFlow<LibrarySettings> = themeRepository.librarySettingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, LibrarySettings())

    val widgetSettings: StateFlow<WidgetSettings> = themeRepository.widgetSettingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, WidgetSettings())

    val miniPlayerSettings: StateFlow<MiniPlayerSettings> = themeRepository.miniPlayerSettingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, MiniPlayerSettings())

    private var themePersistJob: Job? = null
    private var navPersistJob: Job? = null
    private var audioPersistJob: Job? = null
    private var visualizerPersistJob: Job? = null

    val libraryState: StateFlow<LibrarySnapshot> = audioScanner.library
    val playerSnapshot: StateFlow<PlayerSnapshot> = playbackController.snapshot
    val visualizerFrame: StateFlow<VisualizerFrame> = visualizerEngine.frame

    val favoriteIds: StateFlow<Set<Long>> = dbRepository.favoriteIdsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val favoriteSongs: StateFlow<List<Song>> = combine(libraryState, favoriteIds) { lib, favs ->
        lib.songs.filter { it.id in favs }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyPlayedSongs: StateFlow<List<Song>> = combine(
        libraryState,
        dbRepository.recentlyPlayedIdsFlow
    ) { lib, ids ->
        val byId = lib.songs.associateBy { it.id }
        ids.mapNotNull { byId[it] }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mostPlayedSongs: StateFlow<List<Song>> = combine(
        libraryState,
        dbRepository.mostPlayedStatsFlow
    ) { lib, stats ->
        val byId = lib.songs.associateBy { it.id }
        stats.mapNotNull { byId[it.songId] }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyAddedSongs: StateFlow<List<Song>> = combine(libraryState) { (lib) ->
        lib.songs.sortedByDescending { it.dateAddedSec }.take(30)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlistsWithSongs: StateFlow<List<PlaylistWithSongs>> = combine(
        dbRepository.playlistsFlow,
        dbRepository.allPlaylistRefsFlow,
        libraryState
    ) { playlists, refs, lib ->
        val byId = lib.songs.associateBy { it.id }
        val refsByPlaylist = refs.groupBy { it.playlistId }
        playlists.map { pl ->
            val songs = refsByPlaylist[pl.id].orEmpty()
                .sortedBy { it.sortOrder }
                .mapNotNull { byId[it.songId] }
            PlaylistWithSongs(pl, songs)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _permissions = MutableStateFlow(storageManager.getPermissionState())
    val permissions: StateFlow<StoragePermissionState> = _permissions.asStateFlow()

    private val _songSortOrder = MutableStateFlow(SongSortOrder.TITLE)
    val songSortOrder: StateFlow<SongSortOrder> = _songSortOrder.asStateFlow()

    private val _songSortAscending = MutableStateFlow(true)
    val songSortAscending: StateFlow<Boolean> = _songSortAscending.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _currentLyrics = MutableStateFlow<LyricsData?>(null)
    val currentLyrics: StateFlow<LyricsData?> = _currentLyrics.asStateFlow()

    private val _fileManagerState = MutableStateFlow(FileManagerUiState())
    val fileManagerState: StateFlow<FileManagerUiState> = _fileManagerState.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private var visualizerConsumers = 0

    init {
        viewModelScope.launch {
            themeRepository.themeConfigFlow.collect { stored ->
                if (themePersistJob?.isActive != true) _themeConfig.value = stored
            }
        }
        viewModelScope.launch {
            themeRepository.navigationConfigFlow.collect { stored ->
                if (navPersistJob?.isActive != true) _navigationConfig.value = stored
            }
        }
        viewModelScope.launch {
            themeRepository.audioSettingsFlow.collect { stored ->
                if (audioPersistJob?.isActive != true) _audioSettings.value = stored
            }
        }
        viewModelScope.launch {
            themeRepository.visualizerSettingsFlow.collect { stored ->
                if (visualizerPersistJob?.isActive != true) _visualizerSettings.value = stored
            }
        }

        viewModelScope.launch {
            playbackController.connectIfNeeded()
            audioScanner.loadCachedIndex()
            refreshPermissionsAndScanIfAllowed()
            audioScanner.startObserving()
        }

        viewModelScope.launch {
            combine(playerSnapshot, visualizerSettings) { snap, vSettings ->
                Triple(snap.isPlaying, snap.audioSessionId, vSettings)
            }.collect { (playing, sessionId, vSettings) ->
                visualizerEngine.configure(vSettings.sensitivity, vSettings.highEfficiencyMode)
                if (playing && sessionId > 0 && visualizerConsumers > 0 && visualizerEngine.hasAudioPermission()) {
                    visualizerEngine.start(sessionId)
                } else if (!playing || visualizerConsumers <= 0) {
                    visualizerEngine.stop()
                }
            }
        }

        viewModelScope.launch {
            var lastSongId = -1L
            playerSnapshot.collect { snap ->
                val song = snap.currentSong
                if (song != null && song.id != lastSongId) {
                    lastSongId = song.id
                    loadLyricsForCurrentSong(song)
                } else if (song == null) {
                    lastSongId = -1L
                    _currentLyrics.value = null
                }
            }
        }

        viewModelScope.launch {
            libraryState.collect { snapshot ->
                if (snapshot.songs.isNotEmpty()) {
                    playbackController.updateQueueSongReference(snapshot.songs)
                }
            }
        }
    }

    fun refreshPermissionsAndScanIfAllowed() {
        val state = storageManager.getPermissionState()
        _permissions.value = state
        val roots = storageManager.getStorageRoots()
        val curPath = _fileManagerState.value.currentPath.ifBlank {
            roots.firstOrNull()?.path ?: ""
        }
        _fileManagerState.value = _fileManagerState.value.copy(roots = roots, currentPath = curPath)

        viewModelScope.launch {
            val libSettings = librarySettings.first()
            if (state.hasAudioRead || state.hasAllFilesAccess) {
                if (libSettings.autoScanOnLaunch || libraryState.value.songs.isEmpty()) {
                    audioScanner.scanLibrary(libSettings)
                }
                if (curPath.isNotBlank()) {
                    loadDirectory(curPath)
                }
            }
        }
    }

    fun triggerManualRescan() {
        viewModelScope.launch {
            _permissions.value = storageManager.getPermissionState()
            audioScanner.scanLibrary(librarySettings.value)
            _toastMessage.value = "Library scan complete"
        }
    }

    fun setVisualizerScreenVisible(visible: Boolean) {
        visualizerConsumers = if (visible) (visualizerConsumers + 1).coerceAtLeast(1) else (visualizerConsumers - 1).coerceAtLeast(0)
        val snap = playerSnapshot.value
        if (visualizerConsumers > 0 && snap.isPlaying && snap.audioSessionId > 0 && visualizerEngine.hasAudioPermission()) {
            visualizerEngine.start(snap.audioSessionId)
        } else if (visualizerConsumers == 0) {
            visualizerEngine.stop()
        }
    }

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun setSongSort(order: SongSortOrder) {
        if (_songSortOrder.value == order) {
            _songSortAscending.value = !_songSortAscending.value
        } else {
            _songSortOrder.value = order
            _songSortAscending.value = order != SongSortOrder.DATE_ADDED
        }
    }

    fun getSortedSongs(source: List<Song>): List<Song> {
        val order = _songSortOrder.value
        val asc = _songSortAscending.value
        val base = when (order) {
            SongSortOrder.TITLE -> source.sortedBy { it.title.lowercase() }
            SongSortOrder.ARTIST -> source.sortedBy { it.artist.lowercase() }
            SongSortOrder.ALBUM -> source.sortedBy { it.album.lowercase() }
            SongSortOrder.DATE_ADDED -> source.sortedBy { it.dateAddedSec }
            SongSortOrder.DURATION -> source.sortedBy { it.durationMs }
            SongSortOrder.SIZE -> source.sortedBy { it.sizeBytes }
        }
        return if (asc) base else base.reversed()
    }

    // Playback Actions
    fun playSongs(songs: List<Song>, startIndex: Int = 0) {
        playbackController.playSongs(songs, startIndex)
    }

    fun playSong(song: Song, contextList: List<Song> = libraryState.value.songs) {
        val list = if (contextList.isNotEmpty()) contextList else listOf(song)
        val idx = list.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
        playbackController.playSongs(list, idx)
    }

    fun playFilePath(path: String) {
        viewModelScope.launch {
            val existing = libraryState.value.songs.firstOrNull { it.path.equals(path, ignoreCase = true) }
            if (existing != null) {
                playSong(existing)
                return@launch
            }
            val extracted = metadataExtractor.extractSongFromFile(java.io.File(path))
            if (extracted != null) {
                playbackController.playSongs(listOf(extracted), 0)
            } else {
                _toastMessage.value = "Unable to decode audio file"
            }
        }
    }

    fun playContentUri(uri: Uri) {
        if (uri.scheme.equals("file", ignoreCase = true) && !uri.path.isNullOrBlank()) {
            playFilePath(uri.path!!)
            return
        }
        viewModelScope.launch {
            val uriStr = uri.toString()
            val existing = libraryState.value.songs.firstOrNull { it.contentUri == uriStr }
            if (existing != null) {
                playSong(existing)
                return@launch
            }
            val extracted = metadataExtractor.extractSongFromContentUri(uri)
            if (extracted != null) {
                playbackController.playSongs(listOf(extracted), 0)
            } else {
                _toastMessage.value = "Unable to open audio URI"
            }
        }
    }

    fun toggleFavorite(song: Song) {
        viewModelScope.launch {
            val added = dbRepository.toggleFavorite(song)
            val snap = playerSnapshot.value
            if (snap.currentSong?.id == song.id) {
                WidgetStateStore.pushPlaybackSnapshot(
                    context = app,
                    snapshot = snap,
                    theme = themeConfig.value,
                    widgetSettings = widgetSettings.value,
                    isFavorite = added
                )
            }
        }
    }

    // Playlists
    fun createPlaylist(name: String, initialSong: Song? = null) {
        viewModelScope.launch {
            val id = dbRepository.createPlaylist(name)
            if (initialSong != null) {
                dbRepository.addSongToPlaylist(id, initialSong)
            }
            _toastMessage.value = "Playlist created"
        }
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        viewModelScope.launch {
            dbRepository.renamePlaylist(playlistId, newName)
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            dbRepository.deletePlaylist(playlistId)
        }
    }

    fun addSongToPlaylist(playlistId: Long, song: Song) {
        viewModelScope.launch {
            dbRepository.addSongToPlaylist(playlistId, song)
            _toastMessage.value = "Added to playlist"
        }
    }

    fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch {
            dbRepository.removeSongFromPlaylist(playlistId, songId)
        }
    }

    fun movePlaylistSong(playlistId: Long, songs: List<Song>, fromIndex: Int, toIndex: Int) {
        if (fromIndex !in songs.indices || toIndex !in songs.indices) return
        val mutable = songs.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        viewModelScope.launch {
            dbRepository.reorderPlaylistSongs(playlistId, mutable)
        }
    }

    // Lyrics
    private fun loadLyricsForCurrentSong(song: Song) {
        viewModelScope.launch {
            val override = dbRepository.getLyricsOverride(song.id)
            _currentLyrics.value = LyricsParser.loadLyricsForSong(app, song.path, override, song.contentUri)
        }
    }

    fun attachLrcUriToCurrentSong(uri: Uri) {
        val current = playerSnapshot.value.currentSong ?: return
        viewModelScope.launch {
            runCatching {
                app.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            dbRepository.setLyricsOverride(current.id, uri.toString())
            loadLyricsForCurrentSong(current)
            _toastMessage.value = "Lyrics file attached"
        }
    }

    fun clearLyricsOverrideForCurrentSong() {
        val current = playerSnapshot.value.currentSong ?: return
        viewModelScope.launch {
            dbRepository.clearLyricsOverride(current.id)
            loadLyricsForCurrentSong(current)
        }
    }

    // Theme & Settings
    fun selectThemePreset(preset: ThemePreset) {
        themePersistJob?.cancel()
        val next = _themeConfig.value.copy(
            preset = preset,
            useCustomAccent = false,
            useCustomBackground = false,
            isDarkMode = preset.isDarkDefault
        )
        _themeConfig.value = next
        themePersistJob = viewModelScope.launch {
            themeRepository.selectThemePreset(preset)
            syncWidgetsWithTheme()
        }
    }

    fun updateThemeConfig(config: ThemeConfig) {
        _themeConfig.value = config
        themePersistJob?.cancel()
        themePersistJob = viewModelScope.launch {
            delay(150L)
            themeRepository.updateThemeConfig(config)
            syncWidgetsWithTheme()
        }
    }

    fun updateNavigationConfig(config: NavigationConfig) {
        _navigationConfig.value = config
        navPersistJob?.cancel()
        navPersistJob = viewModelScope.launch {
            delay(120L)
            themeRepository.updateNavigationConfig(config)
        }
    }

    fun resetNavigationConfig() {
        val defaults = NavigationConfig()
        _navigationConfig.value = defaults
        navPersistJob?.cancel()
        navPersistJob = viewModelScope.launch {
            themeRepository.updateNavigationConfig(defaults)
        }
        _toastMessage.value = "Navigation reset to defaults"
    }

    fun updateProfile(name: String, avatarUri: String?) {
        viewModelScope.launch {
            themeRepository.updateProfile(name, avatarUri)
        }
    }

    fun updateHomeSections(sections: List<HomeSectionConfig>) {
        viewModelScope.launch {
            themeRepository.updateHomeSections(sections)
        }
    }

    fun updateAudioSettings(settings: AudioSettings) {
        val clamped = settings.copy(
            playbackSpeed = settings.playbackSpeed.coerceIn(0.5f, 2.0f),
            bassBoostStrength = settings.bassBoostStrength.coerceIn(0, 1000)
        )
        _audioSettings.value = clamped
        playbackController.applyAudioSettings(clamped)
        audioPersistJob?.cancel()
        audioPersistJob = viewModelScope.launch {
            delay(150L)
            themeRepository.updateAudioSettings(clamped)
        }
    }

    fun updateVisualizerSettings(settings: VisualizerSettings) {
        _visualizerSettings.value = settings
        visualizerEngine.configure(settings.sensitivity, settings.highEfficiencyMode)
        visualizerPersistJob?.cancel()
        visualizerPersistJob = viewModelScope.launch {
            delay(150L)
            themeRepository.updateVisualizerSettings(settings)
        }
    }

    fun updateLibrarySettings(settings: LibrarySettings) {
        viewModelScope.launch {
            themeRepository.updateLibrarySettings(settings)
        }
    }

    fun updateMiniPlayerSettings(settings: MiniPlayerSettings) {
        viewModelScope.launch {
            themeRepository.updateMiniPlayerSettings(settings)
        }
    }

    fun resetMiniPlayerSettings() {
        updateMiniPlayerSettings(MiniPlayerSettings())
        _toastMessage.value = "Mini Player settings reset"
    }

    fun updateWidgetSettings(settings: WidgetSettings) {
        viewModelScope.launch {
            themeRepository.updateWidgetSettings(settings)
            syncWidgetsWithTheme()
        }
    }

    private suspend fun syncWidgetsWithTheme() {
        val snap = playerSnapshot.value
        WidgetStateStore.pushPlaybackSnapshot(
            context = app,
            snapshot = snap,
            theme = themeConfig.value,
            widgetSettings = widgetSettings.value,
            isFavorite = snap.currentSong?.id in favoriteIds.value
        )
    }

    // File Manager
    fun loadDirectory(path: String) {
        val state = _fileManagerState.value
        viewModelScope.launch {
            _fileManagerState.value = state.copy(currentPath = path, isLoading = true, selectedPaths = emptySet())
            val res = storageManager.listDirectory(
                directoryPath = path,
                sortOrder = state.sortOrder,
                ascending = state.ascending,
                audioOnly = state.audioOnly
            )
            _fileManagerState.value = _fileManagerState.value.copy(
                entries = res.getOrDefault(emptyList()),
                isLoading = false,
                statusMessage = res.exceptionOrNull()?.message
            )
        }
    }

    fun navigateUpDirectory() {
        val cur = _fileManagerState.value.currentPath
        val roots = _fileManagerState.value.roots.map { it.path }.toSet()
        if (cur in roots) return
        val parent = java.io.File(cur).parentFile?.absolutePath ?: return
        loadDirectory(parent)
    }

    fun updateFileSort(sortOrder: FileSortOrder) {
        val state = _fileManagerState.value
        val asc = if (state.sortOrder == sortOrder) !state.ascending else true
        _fileManagerState.value = state.copy(sortOrder = sortOrder, ascending = asc)
        if (state.searchQuery.isBlank()) loadDirectory(state.currentPath)
    }

    fun toggleFileAudioOnly() {
        val state = _fileManagerState.value
        _fileManagerState.value = state.copy(audioOnly = !state.audioOnly)
        loadDirectory(state.currentPath)
    }

    fun searchFilesInCurrentRoot(query: String) {
        val state = _fileManagerState.value
        _fileManagerState.value = state.copy(searchQuery = query)
        if (query.isBlank()) {
            loadDirectory(state.currentPath)
            return
        }
        viewModelScope.launch {
            _fileManagerState.value = _fileManagerState.value.copy(isLoading = true)
            val hits = storageManager.searchFiles(state.currentPath, query, audioOnly = state.audioOnly)
            _fileManagerState.value = _fileManagerState.value.copy(entries = hits, isLoading = false)
        }
    }

    fun toggleFileSelection(path: String) {
        val current = _fileManagerState.value.selectedPaths
        val next = if (path in current) current - path else current + path
        _fileManagerState.value = _fileManagerState.value.copy(selectedPaths = next)
    }

    fun clearFileSelection() {
        _fileManagerState.value = _fileManagerState.value.copy(selectedPaths = emptySet())
    }

    fun createNewFolder(name: String) {
        val cur = _fileManagerState.value.currentPath
        viewModelScope.launch {
            val res = storageManager.createFolder(cur, name)
            res.onSuccess {
                _toastMessage.value = "Folder created"
                loadDirectory(cur)
            }.onFailure {
                _toastMessage.value = it.message ?: "Failed to create folder"
            }
        }
    }

    fun renameFileEntry(path: String, newName: String) {
        val cur = _fileManagerState.value.currentPath
        viewModelScope.launch {
            val res = storageManager.renameFile(path, newName)
            res.onSuccess {
                _toastMessage.value = "Renamed successfully"
                loadDirectory(cur)
                audioScanner.scanLibrary(librarySettings.value)
            }.onFailure {
                _toastMessage.value = it.message ?: "Rename failed"
            }
        }
    }

    fun deleteSelectedFiles(paths: List<String>) {
        val cur = _fileManagerState.value.currentPath
        viewModelScope.launch {
            val res = storageManager.deleteFiles(paths)
            res.onSuccess { count ->
                _toastMessage.value = "Deleted $count item(s)"
                loadDirectory(cur)
                audioScanner.scanLibrary(librarySettings.value)
            }.onFailure {
                _toastMessage.value = it.message ?: "Delete failed"
            }
        }
    }

    fun stageClipboard(paths: List<String>, move: Boolean) {
        _fileManagerState.value = _fileManagerState.value.copy(
            clipboardPaths = paths,
            clipboardIsMove = move,
            selectedPaths = emptySet()
        )
        _toastMessage.value = if (move) "Ready to move ${paths.size} item(s)" else "Copied ${paths.size} item(s)"
    }

    fun pasteClipboardHere() {
        val state = _fileManagerState.value
        if (state.clipboardPaths.isEmpty()) return
        viewModelScope.launch {
            val res = if (state.clipboardIsMove) {
                storageManager.moveFiles(state.clipboardPaths, state.currentPath)
            } else {
                storageManager.copyFiles(state.clipboardPaths, state.currentPath)
            }
            res.onSuccess { count ->
                _toastMessage.value = if (state.clipboardIsMove) "Moved $count item(s)" else "Copied $count item(s)"
                _fileManagerState.value = _fileManagerState.value.copy(clipboardPaths = emptyList())
                loadDirectory(state.currentPath)
                audioScanner.scanLibrary(librarySettings.value)
            }.onFailure {
                _toastMessage.value = it.message ?: "Operation failed"
            }
        }
    }

    // Backup & Restore
    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                runCatching {
                    val songsById = libraryState.value.songs.associateBy { it.id }
                    val favPaths = dbRepository.getFavoritesOnce().mapNotNull { songsById[it.songId]?.path ?: it.songPath }
                    val playlists = dbRepository.getPlaylistsOnce().map { pl ->
                        val paths = dbRepository.getPlaylistSongsOnce(pl.id).mapNotNull {
                            songsById[it.songId]?.path ?: it.songPath
                        }
                        BackupPlaylist(pl.name, paths)
                    }
                    val payload = LuminaBackupPayload(
                        themeConfig = themeConfig.value,
                        navigationConfig = navigationConfig.value,
                        homeSections = homeSections.value,
                        profileName = profileName.value,
                        visualizerStyle = visualizerSettings.value.style.name,
                        playbackSpeed = audioSettings.value.playbackSpeed,
                        bassBoostStrength = audioSettings.value.bassBoostStrength,
                        eqPresetIndex = audioSettings.value.eqPresetIndex,
                        favoritePaths = favPaths,
                        playlists = playlists
                    )
                    val encoded = json.encodeToString(payload)
                    val out = app.contentResolver.openOutputStream(uri)
                        ?: error("Unable to open backup destination")
                    out.bufferedWriter().use { it.write(encoded) }
                }.onSuccess {
                    _toastMessage.value = "Backup exported"
                }.onFailure {
                    _toastMessage.value = "Export failed: ${it.message}"
                }
            }
        }
    }

    fun importBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                runCatching {
                    val raw = app.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("Empty backup file")
                    val payload = json.decodeFromString<LuminaBackupPayload>(raw)
                    themePersistJob?.cancel()
                    navPersistJob?.cancel()
                    audioPersistJob?.cancel()
                    visualizerPersistJob?.cancel()

                    _themeConfig.value = payload.themeConfig
                    themeRepository.updateThemeConfig(payload.themeConfig)
                    _navigationConfig.value = payload.navigationConfig
                    themeRepository.updateNavigationConfig(payload.navigationConfig)
                    themeRepository.updateHomeSections(payload.homeSections)
                    themeRepository.updateProfile(payload.profileName, profileAvatarUri.value)

                    val vStyle = VisualizerStyle.entries.firstOrNull { it.name == payload.visualizerStyle }
                        ?: VisualizerStyle.SPECTRUM_BARS
                    val nextVis = visualizerSettings.value.copy(style = vStyle)
                    _visualizerSettings.value = nextVis
                    themeRepository.updateVisualizerSettings(nextVis)
                    visualizerEngine.configure(nextVis.sensitivity, nextVis.highEfficiencyMode)

                    val nextAudio = audioSettings.value.copy(
                        playbackSpeed = payload.playbackSpeed.coerceIn(0.5f, 2.0f),
                        bassBoostStrength = payload.bassBoostStrength.coerceIn(0, 1000),
                        eqPresetIndex = payload.eqPresetIndex.coerceAtLeast(0)
                    )
                    _audioSettings.value = nextAudio
                    themeRepository.updateAudioSettings(nextAudio)
                    playbackController.applyAudioSettings(nextAudio)

                    val songsByPath = libraryState.value.songs.associateBy { it.path.lowercase() }
                    payload.favoritePaths.forEach { p ->
                        songsByPath[p.lowercase()]?.let { dbRepository.restoreFavoriteByPath(it) }
                    }
                    payload.playlists.forEach { bp ->
                        val plId = dbRepository.findOrCreatePlaylistByName(bp.name)
                        bp.songPaths.forEach { p ->
                            songsByPath[p.lowercase()]?.let { dbRepository.addSongToPlaylist(plId, it) }
                        }
                    }
                    syncWidgetsWithTheme()
                }.onSuccess {
                    _toastMessage.value = "Backup restored"
                }.onFailure {
                    _toastMessage.value = "Restore failed: ${it.message}"
                }
            }
        }
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    override fun onCleared() {
        audioScanner.stopObserving()
        visualizerEngine.stop()
        super.onCleared()
    }
}
