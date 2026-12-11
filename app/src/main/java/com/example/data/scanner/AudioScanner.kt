package com.example.data.scanner

import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import com.example.data.db.IndexedTrackDao
import com.example.data.db.IndexedTrackEntity
import com.example.data.storage.StorageManager
import com.example.model.Album
import com.example.model.Artist
import com.example.model.FolderNode
import com.example.model.Genre
import com.example.model.LibrarySettings
import com.example.model.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Collections

data class LibrarySnapshot(
    val songs: List<Song> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val genres: List<Genre> = emptyList(),
    val folders: List<FolderNode> = emptyList(),
    val isScanning: Boolean = false,
    val lastScanTimeMs: Long = 0L
)

class AudioScanner(
    private val context: Context,
    private val storageManager: StorageManager,
    private val metadataExtractor: MetadataExtractor,
    private val indexedTrackDao: IndexedTrackDao,
    private val scope: CoroutineScope
) {
    private val _library = MutableStateFlow(LibrarySnapshot())
    val library: StateFlow<LibrarySnapshot> = _library.asStateFlow()

    private val scanMutex = Mutex()
    private var lastSettings = LibrarySettings()
    private var debounceJob: Job? = null
    private var observerRegistered = false

    private val pendingChangedIds = Collections.synchronizedSet(HashSet<Long>())
    @Volatile
    private var pendingFullDeltaSync = false

    private val mediaObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            onChange(selfChange, null)
        }

        override fun onChange(selfChange: Boolean, uri: Uri?) {
            val itemId = uri?.let { runCatching { ContentUris.parseId(it) }.getOrNull() }
            if (itemId != null && itemId > 0L) {
                pendingChangedIds.add(itemId)
            } else {
                pendingFullDeltaSync = true
            }
            scheduleIncrementalRefresh()
        }
    }

    fun startObserving() {
        if (observerRegistered) return
        runCatching {
            context.contentResolver.registerContentObserver(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                true,
                mediaObserver
            )
            observerRegistered = true
        }
    }

    fun stopObserving() {
        debounceJob?.cancel()
        if (!observerRegistered) return
        runCatching {
            context.contentResolver.unregisterContentObserver(mediaObserver)
            observerRegistered = false
        }
    }

    suspend fun loadCachedIndex() {
        val perms = storageManager.getPermissionState()
        if (!perms.hasAudioRead && !perms.hasAllFilesAccess) return

        val cachedSongs = withContext(Dispatchers.IO) {
            indexedTrackDao.getAllOnce()
                .map { it.toSong() }
                .filter { song ->
                    isTrackAccessible(song.path.takeIf { it.isNotBlank() }?.let { File(it) }, song.contentUri)
                }
        }
        if (cachedSongs.isNotEmpty() && _library.value.songs.isEmpty()) {
            publishSnapshot(deduplicateSongs(cachedSongs), isScanning = false)
        }
    }

    private fun scheduleIncrementalRefresh() {
        debounceJob?.cancel()
        debounceJob = scope.launch {
            delay(450L)
            val fullNeeded = pendingFullDeltaSync
            val ids = synchronized(pendingChangedIds) {
                val copy = pendingChangedIds.toSet()
                pendingChangedIds.clear()
                copy
            }
            pendingFullDeltaSync = false

            if (fullNeeded || ids.isEmpty()) {
                scanLibrary(lastSettings)
            } else {
                applyIncrementalMediaStoreIds(ids)
            }
        }
    }

    /**
     * Incrementally updates only the changed/added/deleted MediaStore item IDs
     * reported by ContentObserver without rescanning the entire device.
     */
    suspend fun applyIncrementalMediaStoreIds(changedIds: Set<Long>) {
        if (changedIds.isEmpty()) return
        val perms = storageManager.getPermissionState()
        if (!perms.hasAudioRead && !perms.hasAllFilesAccess) return

        scanMutex.withLock {
            val minDurationMs = if (lastSettings.excludeShortRecordings) {
                lastSettings.minDurationSec * 1000L
            } else 1000L

            val updatedMap = withContext(Dispatchers.IO) {
                val genreMap = queryGenreMap()
                val queried = queryMediaStoreByIds(changedIds, minDurationMs, genreMap)
                val queriedById = queried.associateBy { it.id }

                val currentById = _library.value.songs.associateBy { it.id }.toMutableMap()
                for (id in changedIds) {
                    val fresh = queriedById[id]
                    if (fresh != null) {
                        currentById[id] = fresh
                        indexedTrackDao.upsert(fresh.toEntity())
                    } else {
                        currentById.remove(id)
                        indexedTrackDao.deleteById(id)
                    }
                }
                deduplicateSongs(currentById.values.toList())
                    .sortedBy { it.title.lowercase() }
            }
            publishSnapshot(updatedMap, isScanning = false)
        }
    }

    suspend fun scanLibrary(settings: LibrarySettings = lastSettings) {
        lastSettings = settings
        val perms = storageManager.getPermissionState()
        if (!perms.hasAudioRead && !perms.hasAllFilesAccess) {
            _library.value = LibrarySnapshot(isScanning = false, lastScanTimeMs = System.currentTimeMillis())
            return
        }

        scanMutex.withLock {
            _library.value = _library.value.copy(isScanning = true)

            val scannedSongs = withContext(Dispatchers.IO) {
                val minDurationMs = if (settings.excludeShortRecordings) {
                    settings.minDurationSec * 1000L
                } else 1000L

                val cachedByCanonical = indexedTrackDao.getAllOnce()
                    .associateBy { it.canonicalPath }

                val genreByAudioId = queryGenreMap()
                val mediaStoreSongs = queryMediaStoreSongs(
                    minDurationMs = minDurationMs,
                    genreMap = genreByAudioId,
                    cachedByCanonical = cachedByCanonical
                )

                val seenCanonicals = mediaStoreSongs.mapTo(HashSet()) {
                    canonicalPathOf(it.path)
                }

                // Incremental fallback scan for unindexed files when All Files Access is granted
                val extraFiles = if (perms.hasAllFilesAccess) {
                    scanUnindexedAudioFiles(seenCanonicals, minDurationMs, cachedByCanonical)
                } else emptyList()

                val combined = deduplicateSongs(mediaStoreSongs + extraFiles)
                    .sortedBy { it.title.lowercase() }

                indexedTrackDao.syncSnapshot(combined.map { it.toEntity() })
                combined
            }

            publishSnapshot(scannedSongs, isScanning = false)
        }
    }

    private fun publishSnapshot(songs: List<Song>, isScanning: Boolean) {
        val albums = buildAlbums(songs)
        val artists = buildArtists(songs, albums)
        val genres = buildGenres(songs)
        val folders = buildFolders(songs)

        _library.value = LibrarySnapshot(
            songs = songs,
            albums = albums,
            artists = artists,
            genres = genres,
            folders = folders,
            isScanning = isScanning,
            lastScanTimeMs = System.currentTimeMillis()
        )
    }

    private fun queryMediaStoreSongs(
        minDurationMs: Long,
        genreMap: Map<Long, String>,
        cachedByCanonical: Map<String, IndexedTrackEntity>
    ): List<Song> {
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= ?"
        val selectionArgs = arrayOf(minDurationMs.toString())
        return executeMediaStoreQuery(selection, selectionArgs, genreMap, cachedByCanonical)
    }

    private fun queryMediaStoreByIds(
        ids: Set<Long>,
        minDurationMs: Long,
        genreMap: Map<Long, String>
    ): List<Song> {
        if (ids.isEmpty()) return emptyList()
        val combined = mutableListOf<Song>()
        ids.chunked(500).forEach { batch ->
            val placeholders = batch.joinToString(",") { "?" }
            val selection = "${MediaStore.Audio.Media._ID} IN ($placeholders) AND ${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= ?"
            val selectionArgs = (batch.map { it.toString() } + minDurationMs.toString()).toTypedArray()
            combined.addAll(executeMediaStoreQuery(selection, selectionArgs, genreMap, emptyMap()))
        }
        return combined
    }

    private fun executeMediaStoreQuery(
        selection: String,
        selectionArgs: Array<String>,
        genreMap: Map<Long, String>,
        cachedByCanonical: Map<String, IndexedTrackEntity>
    ): List<Song> {
        val result = mutableListOf<Song>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.TRACK)
            add(MediaStore.Audio.Media.YEAR)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.DATE_MODIFIED)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.DATA)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(MediaStore.Audio.Media.GENRE)
            }
        }.toTypedArray()

        context.contentResolver.query(
            collection,
            projection,
            selection,
            selectionArgs,
            "${MediaStore.Audio.Media.TITLE} ASC"
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val displayCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val trackCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            val yearCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val addedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val modCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
            val genreCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                cursor.getColumnIndex(MediaStore.Audio.Media.GENRE)
            } else -1

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val rawPath = if (dataCol >= 0) cursor.getString(dataCol) else null
                val displayName = if (displayCol >= 0) cursor.getString(displayCol) else null
                val contentUri = ContentUris.withAppendedId(collection, id).toString()

                val file = rawPath?.let { File(it) }
                if (!isTrackAccessible(file, contentUri)) continue

                val canonical = rawPath?.let { canonicalPathOf(it) } ?: contentUri
                val dateModSec = cursor.getLong(modCol)
                val sizeBytes = cursor.getLong(sizeCol)
                val albumId = cursor.getLong(albumIdCol)

                val cached = cachedByCanonical[canonical]
                val unchanged = cached != null &&
                    cached.id == id &&
                    cached.dateModifiedSec == dateModSec &&
                    cached.sizeBytes == sizeBytes

                if (unchanged) {
                    result.add(cached.toSong())
                    continue
                }

                val fallbackTitle = displayName?.substringBeforeLast('.') ?: file?.nameWithoutExtension ?: "Track $id"
                val rawArtist = cursor.getString(artistCol)?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Unknown Artist"
                val rawAlbum = cursor.getString(albumCol)?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: (file?.parentFile?.name ?: "Unknown Album")
                val rawGenre = if (genreCol >= 0) cursor.getString(genreCol) else null
                val genre = rawGenre?.takeIf { it.isNotBlank() } ?: genreMap[id] ?: "Music"

                val resolvedArtUri = metadataExtractor.resolveArtworkUri(
                    path = rawPath ?: "",
                    contentUri = contentUri,
                    albumId = albumId,
                    dateModifiedSec = dateModSec
                )

                result.add(
                    Song(
                        id = id,
                        title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: fallbackTitle,
                        artist = rawArtist,
                        album = rawAlbum,
                        albumId = albumId,
                        genre = genre,
                        durationMs = cursor.getLong(durationCol),
                        trackNumber = cursor.getInt(trackCol) % 1000,
                        year = cursor.getInt(yearCol),
                        sizeBytes = sizeBytes,
                        dateAddedSec = cursor.getLong(addedCol),
                        dateModifiedSec = dateModSec,
                        mimeType = cursor.getString(mimeCol) ?: "audio/*",
                        path = rawPath ?: contentUri,
                        contentUri = contentUri,
                        artworkUri = resolvedArtUri,
                        folderPath = file?.parentFile?.absolutePath ?: "",
                        folderName = file?.parentFile?.name ?: "Root"
                    )
                )
            }
        }
        return result
    }

    private fun isTrackAccessible(file: File?, contentUri: String): Boolean {
        if (file == null || file.exists()) return true
        if (contentUri.isBlank()) return false
        return runCatching {
            context.contentResolver.openFileDescriptor(Uri.parse(contentUri), "r")?.use { true } ?: false
        }.getOrDefault(false)
    }

    private fun queryGenreMap(): Map<Long, String> {
        val map = HashMap<Long, String>()
        runCatching {
            val genreUri = MediaStore.Audio.Genres.EXTERNAL_CONTENT_URI
            context.contentResolver.query(
                genreUri,
                arrayOf(MediaStore.Audio.Genres._ID, MediaStore.Audio.Genres.NAME),
                null,
                null,
                null
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Genres._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Genres.NAME)
                while (cursor.moveToNext()) {
                    val gId = cursor.getLong(idCol)
                    val gName = cursor.getString(nameCol)?.takeIf { it.isNotBlank() } ?: continue
                    val membersUri = MediaStore.Audio.Genres.Members.getContentUri("external", gId)
                    context.contentResolver.query(
                        membersUri,
                        arrayOf(MediaStore.Audio.Genres.Members.AUDIO_ID),
                        null,
                        null,
                        null
                    )?.use { mCursor ->
                        val audioIdCol = mCursor.getColumnIndexOrThrow(MediaStore.Audio.Genres.Members.AUDIO_ID)
                        while (mCursor.moveToNext()) {
                            map.putIfAbsent(mCursor.getLong(audioIdCol), gName)
                        }
                    }
                }
            }
        }
        return map
    }

    private suspend fun scanUnindexedAudioFiles(
        seenCanonicals: MutableSet<String>,
        minDurationMs: Long,
        cachedByCanonical: Map<String, IndexedTrackEntity>
    ): List<Song> {
        val extra = mutableListOf<Song>()
        val roots = storageManager.getStorageRoots()

        for (root in roots) {
            val stack = ArrayDeque<File>()
            stack.add(File(root.path))
            while (stack.isNotEmpty()) {
                val dir = stack.removeFirst()
                val files = dir.listFiles() ?: continue
                for (file in files) {
                    if (file.name.startsWith(".")) continue
                    if (file.isDirectory) {
                        if (file.name != "Android") stack.addLast(file)
                    } else if (file.extension.lowercase() in StorageManager.AUDIO_EXTENSIONS) {
                        val canonical = canonicalPathOf(file.absolutePath)
                        if (seenCanonicals.add(canonical)) {
                            val mtimeSec = file.lastModified() / 1000L
                            val cached = cachedByCanonical[canonical]
                            if (cached != null && cached.dateModifiedSec == mtimeSec && cached.sizeBytes == file.length()) {
                                if (cached.durationMs >= minDurationMs) extra.add(cached.toSong())
                            } else {
                                val extracted = metadataExtractor.extractSongFromFile(file)
                                if (extracted != null && extracted.durationMs >= minDurationMs) {
                                    extra.add(extracted)
                                }
                            }
                        }
                    }
                }
            }
        }
        return extra
    }

    private fun buildAlbums(songs: List<Song>): List<Album> =
        songs.groupBy { it.albumId to it.album }
            .map { (key, list) ->
                val first = list.first()
                Album(
                    id = key.first,
                    name = key.second,
                    artist = first.artist,
                    artworkUri = list.firstNotNullOfOrNull { it.artworkUri },
                    year = list.maxOfOrNull { it.year } ?: 0,
                    songCount = list.size,
                    totalDurationMs = list.sumOf { it.durationMs }
                )
            }
            .sortedBy { it.name.lowercase() }

    private fun buildArtists(songs: List<Song>, albums: List<Album>): List<Artist> =
        songs.groupBy { it.artist }
            .map { (name, list) ->
                val albumIds = list.map { it.albumId }.toSet()
                Artist(
                    name = name,
                    albumCount = albums.count { it.id in albumIds }.coerceAtLeast(albumIds.size),
                    songCount = list.size,
                    artworkUri = list.firstNotNullOfOrNull { it.artworkUri }
                )
            }
            .sortedBy { it.name.lowercase() }

    private fun buildGenres(songs: List<Song>): List<Genre> =
        songs.groupBy { it.genre }
            .map { (name, list) ->
                Genre(
                    name = name,
                    songCount = list.size,
                    artworkUri = list.firstNotNullOfOrNull { it.artworkUri }
                )
            }
            .sortedByDescending { it.songCount }

    private fun buildFolders(songs: List<Song>): List<FolderNode> =
        songs.groupBy { it.folderPath }
            .map { (path, list) ->
                FolderNode(
                    path = path,
                    name = list.first().folderName,
                    songCount = list.size,
                    artworkUri = list.firstNotNullOfOrNull { it.artworkUri }
                )
            }
            .sortedBy { it.name.lowercase() }

    companion object {
        fun canonicalPathOf(path: String): String {
            if (path.isBlank()) return ""
            return runCatching { File(path).canonicalPath.lowercase() }
                .getOrElse { path.lowercase() }
        }

        /**
         * Eliminates duplicate tracks across symlinks, MediaStore + direct file scans,
         * and identical audio duplicates, preferring MediaStore entries and resolved artwork.
         */
        fun deduplicateSongs(songs: List<Song>): List<Song> {
            val ranked = songs.sortedWith(
                compareByDescending<Song> { it.id > 0L }
                    .thenByDescending { !it.artworkUri.isNullOrBlank() }
                    .thenByDescending { it.dateModifiedSec }
            )
            val seenPaths = HashSet<String>(ranked.size)
            val seenMediaIds = HashSet<Long>(ranked.size)
            val seenSignatures = HashSet<String>(ranked.size)
            val deduped = ArrayList<Song>(ranked.size)

            for (song in ranked) {
                val canonical = canonicalPathOf(song.path)
                if (canonical.isNotEmpty() && !seenPaths.add(canonical)) continue
                if (song.id > 0L && !seenMediaIds.add(song.id)) continue
                val sig = "${song.title.trim().lowercase()}|${song.artist.trim().lowercase()}|${song.album.trim().lowercase()}|${song.durationMs}|${song.sizeBytes}"
                if (song.sizeBytes > 0L && !seenSignatures.add(sig)) continue
                deduped.add(song)
            }
            return deduped
        }
    }
}

private fun Song.toEntity(): IndexedTrackEntity = IndexedTrackEntity(
    id = id,
    canonicalPath = AudioScanner.canonicalPathOf(path).ifEmpty { contentUri },
    title = title,
    artist = artist,
    album = album,
    albumId = albumId,
    genre = genre,
    durationMs = durationMs,
    trackNumber = trackNumber,
    year = year,
    sizeBytes = sizeBytes,
    dateAddedSec = dateAddedSec,
    dateModifiedSec = dateModifiedSec,
    mimeType = mimeType,
    path = path,
    contentUri = contentUri,
    artworkUri = artworkUri,
    folderPath = folderPath,
    folderName = folderName,
    bitrateKbps = bitrateKbps,
    sampleRateHz = sampleRateHz
)

private fun IndexedTrackEntity.toSong(): Song = Song(
    id = id,
    title = title,
    artist = artist,
    album = album,
    albumId = albumId,
    genre = genre,
    durationMs = durationMs,
    trackNumber = trackNumber,
    year = year,
    sizeBytes = sizeBytes,
    dateAddedSec = dateAddedSec,
    dateModifiedSec = dateModifiedSec,
    mimeType = mimeType,
    path = path,
    contentUri = contentUri,
    artworkUri = artworkUri,
    folderPath = folderPath,
    folderName = folderName,
    bitrateKbps = bitrateKbps,
    sampleRateHz = sampleRateHz
)
