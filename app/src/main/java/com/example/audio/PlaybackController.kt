package com.example.audio

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.example.model.AudioSettings
import com.example.model.PlayerSnapshot
import com.example.model.RepeatModeState
import com.example.model.Song
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class PlaybackController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onTrackStarted: (Song) -> Unit,
    private val onStateChangedForWidgets: (PlayerSnapshot) -> Unit
) {
    private val connectMutex = Mutex()
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var positionTickerJob: Job? = null
    private var sleepCountdownJob: Job? = null

    private var queueSongs: List<Song> = emptyList()
    private var lastReportedTrackId: Long = -1L
    private var lastWidgetProgressUpdateMs: Long = 0L

    private val _snapshot = MutableStateFlow(PlayerSnapshot())
    val snapshot: StateFlow<PlayerSnapshot> = _snapshot.asStateFlow()

    suspend fun connectIfNeeded(): MediaController? = connectMutex.withLock {
        controller?.let { if (it.isConnected) return@withLock it }
        return@withLock runCatching {
            val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
            val future = MediaController.Builder(context, token).buildAsync()
            controllerFuture = future
            val mc = future.await()
            controller = mc
            attachListener(mc)
            syncFromPlayer(mc)
            mc
        }.getOrNull()
    }

    private fun attachListener(mc: MediaController) {
        mc.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                syncFromPlayer(mc)
                if (isPlaying) startPositionTicker() else stopPositionTicker()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                syncFromPlayer(mc)
                val current = _snapshot.value.currentSong
                if (current != null && current.id != lastReportedTrackId) {
                    lastReportedTrackId = current.id
                    onTrackStarted(current)
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                syncFromPlayer(mc)
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                syncFromPlayer(mc)
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                syncFromPlayer(mc)
            }

            @OptIn(UnstableApi::class)
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                _snapshot.value = _snapshot.value.copy(audioSessionId = audioSessionId)
            }
        })
    }

    fun playSongs(songs: List<Song>, startIndex: Int = 0) {
        if (songs.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, songs.lastIndex)
        scope.launch {
            val mc = connectIfNeeded() ?: return@launch
            queueSongs = songs.toList()
            val mediaItems = songs.map { it.toMediaItem() }
            mc.setMediaItems(mediaItems, safeIndex, 0L)
            mc.prepare()
            mc.play()
            syncFromPlayer(mc)
            songs.getOrNull(safeIndex)?.let { song ->
                if (song.id != lastReportedTrackId) {
                    lastReportedTrackId = song.id
                    onTrackStarted(song)
                }
            }
            startPositionTicker()
        }
    }

    fun playNextInQueue(song: Song) {
        scope.launch {
            val mc = connectIfNeeded() ?: return@launch
            if (queueSongs.isEmpty()) {
                playSongs(listOf(song), 0)
                return@launch
            }
            val insertIdx = (mc.currentMediaItemIndex + 1).coerceIn(0, queueSongs.size)
            val mutable = queueSongs.toMutableList()
            mutable.add(insertIdx, song)
            queueSongs = mutable
            mc.addMediaItem(insertIdx, song.toMediaItem())
            syncFromPlayer(mc)
        }
    }

    fun addToQueue(song: Song) {
        scope.launch {
            val mc = connectIfNeeded() ?: return@launch
            if (queueSongs.isEmpty()) {
                playSongs(listOf(song), 0)
                return@launch
            }
            queueSongs = queueSongs + song
            mc.addMediaItem(song.toMediaItem())
            syncFromPlayer(mc)
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        scope.launch {
            val mc = connectIfNeeded() ?: return@launch
            if (fromIndex !in queueSongs.indices || toIndex !in queueSongs.indices || fromIndex == toIndex) return@launch
            val mutable = queueSongs.toMutableList()
            val item = mutable.removeAt(fromIndex)
            mutable.add(toIndex, item)
            queueSongs = mutable
            mc.moveMediaItem(fromIndex, toIndex)
            syncFromPlayer(mc)
        }
    }

    fun removeQueueItem(index: Int) {
        scope.launch {
            val mc = connectIfNeeded() ?: return@launch
            if (index !in queueSongs.indices) return@launch
            val mutable = queueSongs.toMutableList()
            mutable.removeAt(index)
            queueSongs = mutable
            mc.removeMediaItem(index)
            syncFromPlayer(mc)
        }
    }

    fun jumpToQueueIndex(index: Int) {
        scope.launch {
            val mc = connectIfNeeded() ?: return@launch
            if (index !in queueSongs.indices) return@launch
            mc.seekTo(index, 0L)
            mc.play()
            syncFromPlayer(mc)
        }
    }

    fun togglePlayPause() {
        scope.launch {
            val mc = connectIfNeeded() ?: return@launch
            if (mc.isPlaying) mc.pause() else {
                if (mc.playbackState == Player.STATE_IDLE && mc.mediaItemCount > 0) mc.prepare()
                mc.play()
            }
            syncFromPlayer(mc)
        }
    }

    fun seekTo(positionMs: Long) {
        scope.launch {
            val mc = connectIfNeeded() ?: return@launch
            mc.seekTo(positionMs.coerceAtLeast(0L))
            syncFromPlayer(mc)
        }
    }

    fun skipNext() {
        scope.launch {
            val mc = connectIfNeeded() ?: return@launch
            if (mc.hasNextMediaItem()) {
                mc.seekToNextMediaItem()
                mc.play()
            } else if (mc.mediaItemCount > 0) {
                mc.seekTo(0, 0L)
                mc.play()
            }
            syncFromPlayer(mc)
        }
    }

    fun skipPrevious() {
        scope.launch {
            val mc = connectIfNeeded() ?: return@launch
            if (mc.currentPosition > 3500L) {
                mc.seekTo(0L)
            } else if (mc.hasPreviousMediaItem()) {
                mc.seekToPreviousMediaItem()
            } else if (mc.mediaItemCount > 0) {
                mc.seekTo(mc.mediaItemCount - 1, 0L)
            }
            mc.play()
            syncFromPlayer(mc)
        }
    }

    fun toggleShuffle() {
        scope.launch {
            val mc = connectIfNeeded() ?: return@launch
            mc.shuffleModeEnabled = !mc.shuffleModeEnabled
            syncFromPlayer(mc)
        }
    }

    fun cycleRepeatMode() {
        scope.launch {
            val mc = connectIfNeeded() ?: return@launch
            mc.repeatMode = when (mc.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
            syncFromPlayer(mc)
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        scope.launch {
            val mc = connectIfNeeded() ?: return@launch
            val clamped = speed.coerceIn(0.5f, 2.0f)
            mc.setPlaybackSpeed(clamped)
            _snapshot.value = _snapshot.value.copy(playbackSpeed = clamped)
        }
    }

    fun applyAudioSettings(settings: AudioSettings) {
        scope.launch {
            val mc = connectIfNeeded() ?: return@launch
            mc.setPlaybackSpeed(settings.playbackSpeed.coerceIn(0.5f, 2.0f))
            val args = Bundle().apply {
                putInt(PlaybackService.EXTRA_BASS_STRENGTH, settings.bassBoostStrength)
                putInt(PlaybackService.EXTRA_EQ_PRESET, settings.eqPresetIndex)
                putBoolean(PlaybackService.EXTRA_PAUSE_ON_DISCONNECT, settings.pauseOnHeadphoneDisconnect)
            }
            mc.sendCustomCommand(SessionCommand(PlaybackService.CMD_SET_AUDIO_FX, Bundle.EMPTY), args)
            _snapshot.value = _snapshot.value.copy(
                playbackSpeed = settings.playbackSpeed,
                bassBoostStrength = settings.bassBoostStrength,
                eqPresetIndex = settings.eqPresetIndex
            )
        }
    }

    fun setSleepTimer(minutes: Int) {
        scope.launch {
            val mc = connectIfNeeded() ?: return@launch
            val args = Bundle().apply { putInt(PlaybackService.EXTRA_SLEEP_MINUTES, minutes) }
            mc.sendCustomCommand(SessionCommand(PlaybackService.CMD_SET_SLEEP_TIMER, Bundle.EMPTY), args)
            sleepCountdownJob?.cancel()
            if (minutes <= 0) {
                _snapshot.value = _snapshot.value.copy(sleepTimerRemainingMs = 0L)
            } else {
                var remaining = minutes * 60_000L
                _snapshot.value = _snapshot.value.copy(sleepTimerRemainingMs = remaining)
                sleepCountdownJob = scope.launch {
                    while (remaining > 0L) {
                        delay(1000L)
                        remaining = (remaining - 1000L).coerceAtLeast(0L)
                        _snapshot.value = _snapshot.value.copy(sleepTimerRemainingMs = remaining)
                    }
                }
            }
        }
    }

    fun updateQueueSongReference(updatedSongs: List<Song>) {
        if (queueSongs.isEmpty()) return
        val byId = updatedSongs.associateBy { it.id }
        queueSongs = queueSongs.map { byId[it.id] ?: it }
        controller?.let { syncFromPlayer(it) }
    }

    private fun startPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = scope.launch(Dispatchers.Main.immediate) {
            while (true) {
                val mc = controller ?: break
                val dur = mc.duration.takeIf { it != C.TIME_UNSET && it > 0L }
                    ?: _snapshot.value.currentSong?.durationMs ?: 0L
                val updated = _snapshot.value.copy(
                    positionMs = mc.currentPosition.coerceAtLeast(0L),
                    durationMs = dur,
                    isPlaying = mc.isPlaying
                )
                _snapshot.value = updated
                val now = System.currentTimeMillis()
                if (now - lastWidgetProgressUpdateMs >= 15_000L) {
                    lastWidgetProgressUpdateMs = now
                    onStateChangedForWidgets(updated)
                }
                delay(250L)
            }
        }
    }

    private fun stopPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = null
    }

    private fun syncFromPlayer(mc: MediaController) {
        if (queueSongs.isEmpty() && mc.mediaItemCount > 0) {
            queueSongs = (0 until mc.mediaItemCount).map { i ->
                songFromMediaItem(mc.getMediaItemAt(i), mc.duration)
            }
        }
        val idx = mc.currentMediaItemIndex
        val currentSong = queueSongs.getOrNull(idx) ?: mc.currentMediaItem?.let { item ->
            val mediaId = item.mediaId.toLongOrNull()
            queueSongs.firstOrNull { it.id == mediaId } ?: songFromMediaItem(item, mc.duration)
        }

        val repeatState = when (mc.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatModeState.ALL
            Player.REPEAT_MODE_ONE -> RepeatModeState.ONE
            else -> RepeatModeState.OFF
        }

        val dur = mc.duration.takeIf { it != C.TIME_UNSET && it > 0L }
            ?: currentSong?.durationMs ?: 0L

        val nextSnapshot = _snapshot.value.copy(
            currentSong = currentSong,
            queue = queueSongs,
            currentIndex = idx,
            isPlaying = mc.isPlaying,
            positionMs = mc.currentPosition.coerceAtLeast(0L),
            durationMs = dur,
            shuffleEnabled = mc.shuffleModeEnabled,
            repeatMode = repeatState,
            playbackSpeed = mc.playbackParameters.speed
        )
        _snapshot.value = nextSnapshot
        onStateChangedForWidgets(nextSnapshot)
    }

    private fun songFromMediaItem(item: MediaItem, playerDurationMs: Long): Song {
        val mediaId = item.mediaId.toLongOrNull()
        val uri = item.localConfiguration?.uri
        return Song(
            id = mediaId ?: -(item.mediaId.hashCode().toLong() and 0x7FFFFFFFL).coerceAtLeast(1L),
            title = item.mediaMetadata.title?.toString() ?: "Unknown Track",
            artist = item.mediaMetadata.artist?.toString() ?: "Unknown Artist",
            album = item.mediaMetadata.albumTitle?.toString() ?: "Unknown Album",
            albumId = 0L,
            genre = item.mediaMetadata.genre?.toString() ?: "Music",
            durationMs = playerDurationMs.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L,
            trackNumber = item.mediaMetadata.trackNumber ?: 0,
            year = item.mediaMetadata.releaseYear ?: 0,
            sizeBytes = 0L,
            dateAddedSec = 0L,
            dateModifiedSec = 0L,
            mimeType = "audio/*",
            path = uri?.path ?: "",
            contentUri = uri?.toString() ?: "",
            artworkUri = item.mediaMetadata.artworkUri?.toString(),
            folderPath = "",
            folderName = ""
        )
    }

    private fun Song.toMediaItem(): MediaItem = MediaItemMapper.toMediaItem(this)

    fun release() {
        stopPositionTicker()
        sleepCountdownJob?.cancel()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controller = null
    }
}
