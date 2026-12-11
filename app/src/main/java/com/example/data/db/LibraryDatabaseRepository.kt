package com.example.data.db

import com.example.model.Song
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class PlaylistSummary(
    val id: Long,
    val name: String,
    val songCount: Int,
    val songIds: List<Long>,
    val createdAtMs: Long
)

class LibraryDatabaseRepository(private val db: LuminaDatabase) {

    private val playlistDao = db.playlistDao()
    private val statsDao = db.statsDao()
    private val lyricsDao = db.lyricsDao()

    val favoriteIdsFlow: Flow<Set<Long>> = statsDao.observeFavorites()
        .map { list -> list.map { it.songId }.toSet() }

    val recentlyPlayedIdsFlow: Flow<List<Long>> = statsDao.observeRecentlyPlayed()
        .map { list -> list.map { it.songId } }

    val mostPlayedStatsFlow: Flow<List<PlaybackStatsEntity>> = statsDao.observeMostPlayed()

    val playlistsFlow: Flow<List<PlaylistEntity>> = playlistDao.observePlaylists()

    val allPlaylistRefsFlow: Flow<List<PlaylistSongCrossRef>> = playlistDao.observeAllPlaylistSongs()

    fun observePlaylistSongRefs(playlistId: Long): Flow<List<PlaylistSongCrossRef>> =
        playlistDao.observePlaylistSongs(playlistId)

    suspend fun toggleFavorite(song: Song): Boolean {
        val currentlyFav = statsDao.isFavorite(song.id)
        if (currentlyFav) {
            statsDao.removeFavorite(song.id)
            return false
        } else {
            statsDao.addFavorite(FavoriteSongEntity(songId = song.id, songPath = song.path))
            return true
        }
    }

    suspend fun recordTrackPlay(song: Song) {
        val existing = statsDao.getStatsForSong(song.id)
        val newCount = (existing?.playCount ?: 0) + 1
        statsDao.upsertStats(
            PlaybackStatsEntity(
                songId = song.id,
                songPath = song.path,
                playCount = newCount,
                lastPlayedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun createPlaylist(name: String): Long {
        val clean = name.trim().ifEmpty { "New Playlist" }
        return playlistDao.insertPlaylist(PlaylistEntity(name = clean))
    }

    suspend fun renamePlaylist(playlistId: Long, newName: String) {
        val clean = newName.trim()
        if (clean.isNotEmpty()) {
            playlistDao.renamePlaylist(playlistId, clean)
        }
    }

    suspend fun deletePlaylist(playlistId: Long) {
        playlistDao.deletePlaylist(playlistId)
    }

    suspend fun addSongToPlaylist(playlistId: Long, song: Song) {
        val existing = playlistDao.getPlaylistSongsOnce(playlistId)
        if (existing.any { it.songId == song.id }) return
        val maxSort = playlistDao.getMaxSortOrder(playlistId)
        playlistDao.insertPlaylistSong(
            PlaylistSongCrossRef(
                playlistId = playlistId,
                songId = song.id,
                songPath = song.path,
                sortOrder = maxSort + 1
            )
        )
    }

    suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
        playlistDao.removeSongFromPlaylist(playlistId, songId)
    }

    suspend fun reorderPlaylistSongs(playlistId: Long, orderedSongs: List<Song>) {
        val refs = orderedSongs.mapIndexed { index, song ->
            PlaylistSongCrossRef(
                playlistId = playlistId,
                songId = song.id,
                songPath = song.path,
                sortOrder = index
            )
        }
        playlistDao.replacePlaylistOrder(playlistId, refs)
    }

    suspend fun getLyricsOverride(songId: Long): String? = lyricsDao.getOverride(songId)

    suspend fun setLyricsOverride(songId: Long, uriOrPath: String) {
        lyricsDao.setOverride(LyricsOverrideEntity(songId, uriOrPath))
    }

    suspend fun clearLyricsOverride(songId: Long) {
        lyricsDao.clearOverride(songId)
    }

    suspend fun getFavoritesOnce(): List<FavoriteSongEntity> = statsDao.getFavoritesOnce()

    suspend fun getPlaylistsOnce(): List<PlaylistEntity> = playlistDao.getAllPlaylistsOnce()

    suspend fun getPlaylistSongsOnce(playlistId: Long): List<PlaylistSongCrossRef> =
        playlistDao.getPlaylistSongsOnce(playlistId)

    suspend fun findOrCreatePlaylistByName(name: String): Long {
        val clean = name.trim().ifEmpty { "Restored Playlist" }
        val existing = playlistDao.getAllPlaylistsOnce().firstOrNull {
            it.name.equals(clean, ignoreCase = true)
        }
        return existing?.id ?: playlistDao.insertPlaylist(PlaylistEntity(name = clean))
    }

    suspend fun restoreFavoriteByPath(song: Song) {
        statsDao.addFavorite(FavoriteSongEntity(songId = song.id, songPath = song.path))
    }
}
