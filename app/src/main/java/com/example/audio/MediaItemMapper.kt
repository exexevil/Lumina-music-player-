package com.example.audio

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.example.data.db.IndexedTrackEntity
import com.example.model.Song

object MediaItemMapper {

    fun toMediaItem(song: Song): MediaItem {
        val uri = Uri.parse(song.contentUri.ifBlank { Uri.fromFile(java.io.File(song.path)).toString() })
        val metadata = MediaMetadata.Builder()
            .setTitle(song.title)
            .setDisplayTitle(song.title)
            .setSubtitle(song.artist)
            .setArtist(song.artist)
            .setAlbumTitle(song.album)
            .setAlbumArtist(song.artist)
            .setGenre(song.genre)
            .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
            .setIsPlayable(true)
            .setIsBrowsable(false)
            .apply {
                if (song.trackNumber > 0) setTrackNumber(song.trackNumber)
                if (song.year > 0) setReleaseYear(song.year)
                if (!song.artworkUri.isNullOrBlank()) {
                    setArtworkUri(Uri.parse(song.artworkUri))
                }
            }
            .build()

        return MediaItem.Builder()
            .setMediaId(song.id.toString())
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()
    }

    fun fromIndexedTrack(entity: IndexedTrackEntity): MediaItem =
        toMediaItem(
            Song(
                id = entity.id,
                title = entity.title,
                artist = entity.artist,
                album = entity.album,
                albumId = entity.albumId,
                genre = entity.genre,
                durationMs = entity.durationMs,
                trackNumber = entity.trackNumber,
                year = entity.year,
                sizeBytes = entity.sizeBytes,
                dateAddedSec = entity.dateAddedSec,
                dateModifiedSec = entity.dateModifiedSec,
                mimeType = entity.mimeType,
                path = entity.path,
                contentUri = entity.contentUri,
                artworkUri = entity.artworkUri,
                folderPath = entity.folderPath,
                folderName = entity.folderName,
                bitrateKbps = entity.bitrateKbps,
                sampleRateHz = entity.sampleRateHz
            )
        )
}
