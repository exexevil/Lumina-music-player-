package com.example.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_songs",
    primaryKeys = ["playlistId", "songId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("playlistId"), Index("songId")]
)
data class PlaylistSongCrossRef(
    val playlistId: Long,
    val songId: Long,
    val songPath: String,
    val sortOrder: Int
)

@Entity(tableName = "favorites")
data class FavoriteSongEntity(
    @PrimaryKey val songId: Long,
    val songPath: String,
    val addedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "playback_stats")
data class PlaybackStatsEntity(
    @PrimaryKey val songId: Long,
    val songPath: String,
    val playCount: Int = 0,
    val lastPlayedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "lyrics_overrides")
data class LyricsOverrideEntity(
    @PrimaryKey val songId: Long,
    val lrcUriOrPath: String
)

@Entity(
    tableName = "indexed_tracks",
    indices = [Index(value = ["canonicalPath"], unique = true)]
)
data class IndexedTrackEntity(
    @PrimaryKey val id: Long,
    val canonicalPath: String,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val genre: String,
    val durationMs: Long,
    val trackNumber: Int,
    val year: Int,
    val sizeBytes: Long,
    val dateAddedSec: Long,
    val dateModifiedSec: Long,
    val mimeType: String,
    val path: String,
    val contentUri: String,
    val artworkUri: String?,
    val folderPath: String,
    val folderName: String,
    val bitrateKbps: Int,
    val sampleRateHz: Int
)
