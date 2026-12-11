package com.example.data.scanner

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.Size
import com.example.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class MetadataExtractor(private val context: Context) {

    private val artworkCacheDir: File by lazy {
        File(context.cacheDir, "embedded_art").apply { mkdirs() }
    }

    suspend fun extractSongFromFile(file: File): Song? = withContext(Dispatchers.IO) {
        if (!file.exists() || !file.canRead()) return@withContext null
        val canonical = runCatching { file.canonicalPath }.getOrElse { file.absolutePath }
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(canonical)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() } ?: file.nameWithoutExtension
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.takeIf { it.isNotBlank() } ?: "Unknown Artist"
            val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?.takeIf { it.isNotBlank() } ?: (file.parentFile?.name ?: "Unknown Album")
            val genre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
                ?.takeIf { it.isNotBlank() } ?: "Music"
            val year = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)
                ?.take(4)?.toIntOrNull() ?: 0
            val trackNum = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)
                ?.substringBefore("/")?.toIntOrNull() ?: 0
            val bitrate = (retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                ?.toIntOrNull() ?: 0) / 1000
            val sampleRate = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull() ?: 0
            } else 0
            val mimeType = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
                ?: "audio/${file.extension.lowercase()}"

            val mtimeSec = file.lastModified() / 1000L
            val artUri = cacheEmbeddedArtworkBytes(canonical, mtimeSec, retriever.embeddedPicture)
            val syntheticId = -(canonical.hashCode().toLong() and 0x7FFFFFFFL).coerceAtLeast(1L)
            val syntheticAlbumId = (album.lowercase().hashCode().toLong() and 0x7FFFFFFFL).coerceAtLeast(1L)

            Song(
                id = syntheticId,
                title = title,
                artist = artist,
                album = album,
                albumId = syntheticAlbumId,
                genre = genre,
                durationMs = durationMs,
                trackNumber = trackNum,
                year = year,
                sizeBytes = file.length(),
                dateAddedSec = mtimeSec,
                dateModifiedSec = mtimeSec,
                mimeType = mimeType,
                path = canonical,
                contentUri = Uri.fromFile(File(canonical)).toString(),
                artworkUri = artUri,
                folderPath = file.parentFile?.absolutePath ?: "",
                folderName = file.parentFile?.name ?: "Root",
                bitrateKbps = bitrate,
                sampleRateHz = sampleRate
            )
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun extractSongFromContentUri(uri: Uri): Song? = withContext(Dispatchers.IO) {
        val uriStr = uri.toString()
        if (uri.scheme.equals("file", ignoreCase = true) && !uri.path.isNullOrBlank()) {
            return@withContext extractSongFromFile(File(uri.path!!))
        }
        var displayName: String? = null
        var sizeBytes = 0L
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(android.provider.OpenableColumns.DISPLAY_NAME, android.provider.OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(android.provider.OpenableColumns.SIZE)
                    if (nameIdx >= 0) displayName = cursor.getString(nameIdx)
                    if (sizeIdx >= 0) sizeBytes = cursor.getLong(sizeIdx)
                }
            }
        }

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val fallbackName = displayName?.substringBeforeLast('.')?.takeIf { it.isNotBlank() } ?: "External Audio"
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() } ?: fallbackName
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.takeIf { it.isNotBlank() } ?: "Unknown Artist"
            val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?.takeIf { it.isNotBlank() } ?: "External"
            val genre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
                ?.takeIf { it.isNotBlank() } ?: "Music"
            val year = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)
                ?.take(4)?.toIntOrNull() ?: 0
            val trackNum = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)
                ?.substringBefore("/")?.toIntOrNull() ?: 0
            val bitrate = (retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                ?.toIntOrNull() ?: 0) / 1000
            val sampleRate = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull() ?: 0
            } else 0
            val mimeType = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
                ?: context.contentResolver.getType(uri)
                ?: "audio/*"

            val artUri = cacheEmbeddedArtworkBytes(uriStr, sizeBytes, retriever.embeddedPicture)
            val syntheticId = -(uriStr.hashCode().toLong() and 0x7FFFFFFFL).coerceAtLeast(1L)
            val syntheticAlbumId = (album.lowercase().hashCode().toLong() and 0x7FFFFFFFL).coerceAtLeast(1L)

            Song(
                id = syntheticId,
                title = title,
                artist = artist,
                album = album,
                albumId = syntheticAlbumId,
                genre = genre,
                durationMs = durationMs,
                trackNumber = trackNum,
                year = year,
                sizeBytes = sizeBytes,
                dateAddedSec = System.currentTimeMillis() / 1000L,
                dateModifiedSec = 0L,
                mimeType = mimeType,
                path = uri.path ?: uriStr,
                contentUri = uriStr,
                artworkUri = artUri,
                folderPath = "",
                folderName = "External",
                bitrateKbps = bitrate,
                sampleRateHz = sampleRate
            )
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    /**
     * Resolves the best available album artwork URI for a MediaStore track:
     * 1. Cached extracted embedded picture (invalidated when dateModifiedSec changes)
     * 2. Direct MediaMetadataRetriever embeddedPicture from file path or contentUri
     * 3. Android 10+ ContentResolver.loadThumbnail(contentUri)
     * 4. Legacy MediaStore albumart URI if readable
     */
    fun resolveArtworkUri(
        path: String,
        contentUri: String,
        albumId: Long,
        dateModifiedSec: Long
    ): String? {
        val canonical = runCatching { File(path).canonicalPath }.getOrElse { path }
        val cacheFile = cacheFileFor(canonical, dateModifiedSec)
        if (cacheFile.exists() && cacheFile.length() > 0L) {
            return Uri.fromFile(cacheFile).toString()
        }

        // Try direct embedded artwork extraction via MediaMetadataRetriever
        val retriever = MediaMetadataRetriever()
        val embeddedUri = try {
            val file = File(canonical)
            if (file.exists() && file.canRead()) {
                retriever.setDataSource(canonical)
            } else {
                retriever.setDataSource(context, Uri.parse(contentUri))
            }
            cacheEmbeddedArtworkBytes(canonical, dateModifiedSec, retriever.embeddedPicture)
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
        if (embeddedUri != null) return embeddedUri

        // Try Android 10+ MediaStore thumbnail loader
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val thumbUri = runCatching {
                val bitmap = context.contentResolver.loadThumbnail(
                    Uri.parse(contentUri),
                    Size(512, 512),
                    null
                )
                FileOutputStream(cacheFile).use { fos ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos)
                }
                bitmap.recycle()
                Uri.fromFile(cacheFile).toString()
            }.getOrNull()
            if (thumbUri != null) return thumbUri
        }

        // Verify legacy MediaStore album art URI actually exists before returning it
        if (albumId > 0L) {
            val albumArtUri = ContentUris.withAppendedId(
                Uri.parse("content://media/external/audio/albumart"),
                albumId
            )
            val exists = runCatching {
                context.contentResolver.openFileDescriptor(albumArtUri, "r")?.use { true } ?: false
            }.getOrDefault(false)
            if (exists) return albumArtUri.toString()
        }

        return null
    }

    suspend fun enrichTechnicalDetails(song: Song): Pair<Int, Int> = withContext(Dispatchers.IO) {
        if (song.bitrateKbps > 0 && song.sampleRateHz > 0) {
            return@withContext song.bitrateKbps to song.sampleRateHz
        }
        val retriever = MediaMetadataRetriever()
        try {
            val f = File(song.path)
            if (f.exists() && f.canRead()) {
                retriever.setDataSource(song.path)
            } else {
                retriever.setDataSource(context, Uri.parse(song.contentUri))
            }
            val bitrate = (retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                ?.toIntOrNull() ?: 0) / 1000
            val sampleRate = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull() ?: 0
            } else 0
            bitrate to sampleRate
        } catch (_: Exception) {
            0 to 0
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun cacheFileFor(canonicalPath: String, dateModifiedSec: Long): File {
        val key = "${canonicalPath.lowercase()}_$dateModifiedSec".hashCode().toUInt().toString(16)
        return File(artworkCacheDir, "$key.jpg")
    }

    private fun cacheEmbeddedArtworkBytes(
        canonicalPath: String,
        dateModifiedSec: Long,
        bytes: ByteArray?
    ): String? {
        if (bytes == null || bytes.isEmpty()) return null
        val cachedFile = cacheFileFor(canonicalPath, dateModifiedSec)
        if (cachedFile.exists() && cachedFile.length() > 0L) {
            return Uri.fromFile(cachedFile).toString()
        }
        return runCatching {
            FileOutputStream(cachedFile).use { it.write(bytes) }
            Uri.fromFile(cachedFile).toString()
        }.getOrNull()
    }
}
