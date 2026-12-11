package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY createdAtMs DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists ORDER BY createdAtMs DESC")
    suspend fun getAllPlaylistsOnce(): List<PlaylistEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :newName WHERE id = :playlistId")
    suspend fun renamePlaylist(playlistId: Long, newName: String)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Query("SELECT * FROM playlist_songs WHERE playlistId = :playlistId ORDER BY sortOrder ASC")
    fun observePlaylistSongs(playlistId: Long): Flow<List<PlaylistSongCrossRef>>

    @Query("SELECT * FROM playlist_songs ORDER BY playlistId ASC, sortOrder ASC")
    fun observeAllPlaylistSongs(): Flow<List<PlaylistSongCrossRef>>

    @Query("SELECT * FROM playlist_songs WHERE playlistId = :playlistId ORDER BY sortOrder ASC")
    suspend fun getPlaylistSongsOnce(playlistId: Long): List<PlaylistSongCrossRef>

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM playlist_songs WHERE playlistId = :playlistId")
    suspend fun getMaxSortOrder(playlistId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistSong(ref: PlaylistSongCrossRef)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistSongs(refs: List<PlaylistSongCrossRef>)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId")
    suspend fun clearPlaylistSongs(playlistId: Long)

    @Transaction
    suspend fun replacePlaylistOrder(playlistId: Long, refs: List<PlaylistSongCrossRef>) {
        clearPlaylistSongs(playlistId)
        insertPlaylistSongs(refs)
    }
}

@Dao
interface StatsDao {
    @Query("SELECT * FROM favorites ORDER BY addedAtMs DESC")
    fun observeFavorites(): Flow<List<FavoriteSongEntity>>

    @Query("SELECT * FROM favorites")
    suspend fun getFavoritesOnce(): List<FavoriteSongEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(entity: FavoriteSongEntity)

    @Query("DELETE FROM favorites WHERE songId = :songId")
    suspend fun removeFavorite(songId: Long)

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE songId = :songId)")
    suspend fun isFavorite(songId: Long): Boolean

    @Query("SELECT * FROM playback_stats ORDER BY lastPlayedAtMs DESC LIMIT 50")
    fun observeRecentlyPlayed(): Flow<List<PlaybackStatsEntity>>

    @Query("SELECT * FROM playback_stats ORDER BY playCount DESC, lastPlayedAtMs DESC LIMIT 50")
    fun observeMostPlayed(): Flow<List<PlaybackStatsEntity>>

    @Query("SELECT * FROM playback_stats WHERE songId = :songId")
    suspend fun getStatsForSong(songId: Long): PlaybackStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStats(entity: PlaybackStatsEntity)
}

@Dao
interface LyricsDao {
    @Query("SELECT lrcUriOrPath FROM lyrics_overrides WHERE songId = :songId")
    suspend fun getOverride(songId: Long): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setOverride(entity: LyricsOverrideEntity)

    @Query("DELETE FROM lyrics_overrides WHERE songId = :songId")
    suspend fun clearOverride(songId: Long)
}

@Dao
interface IndexedTrackDao {
    @Query("SELECT * FROM indexed_tracks ORDER BY title COLLATE NOCASE ASC")
    suspend fun getAllOnce(): List<IndexedTrackEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tracks: List<IndexedTrackEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(track: IndexedTrackEntity)

    @Query("DELETE FROM indexed_tracks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM indexed_tracks WHERE id NOT IN (:activeIds)")
    suspend fun deleteNotInIds(activeIds: List<Long>)

    @Query("DELETE FROM indexed_tracks")
    suspend fun clearAll()

    @Transaction
    suspend fun syncSnapshot(tracks: List<IndexedTrackEntity>) {
        if (tracks.isEmpty()) {
            clearAll()
        } else {
            upsertAll(tracks)
            deleteNotInIds(tracks.map { it.id })
        }
    }
}
