package com.example.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.example.MainActivity
import com.example.R
import com.example.data.db.LuminaDatabase
import com.example.theme.ThemePreferencesRepository
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PlaybackService : MediaSessionService() {

    companion object {
        private const val TAG = "PlaybackService"
        const val CHANNEL_ID = "lumina_playback_channel"
        const val NOTIFICATION_ID = 1001
        const val CMD_SET_AUDIO_FX = "com.example.lumina.CMD_SET_AUDIO_FX"
        const val CMD_SET_SLEEP_TIMER = "com.example.lumina.CMD_SET_SLEEP_TIMER"
        const val CMD_TOGGLE_SHUFFLE = "com.example.lumina.CMD_TOGGLE_SHUFFLE"
        const val CMD_CYCLE_REPEAT = "com.example.lumina.CMD_CYCLE_REPEAT"
        const val EXTRA_BASS_STRENGTH = "bass_strength"
        const val EXTRA_EQ_PRESET = "eq_preset"
        const val EXTRA_SLEEP_MINUTES = "sleep_minutes"
        const val EXTRA_PAUSE_ON_DISCONNECT = "pause_on_disconnect"
    }

    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null

    private lateinit var themeRepository: ThemePreferencesRepository
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var sleepTimerJob: Job? = null
    private var sleepEndTimeMs: Long = 0L

    private var currentBassStrength: Int = 0
    private var currentEqPreset: Int = 0

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        themeRepository = ThemePreferencesRepository(this)

        setListener(object : Listener {
            override fun onForegroundServiceStartNotAllowedException() {
                Log.w(TAG, "Foreground service start not allowed while app is in background")
            }
        })

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val exoPlayer = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
            .apply {
                pauseAtEndOfMediaItems = false
            }

        exoPlayer.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                attachAudioEffects(audioSessionId)
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                refreshSessionCustomLayout(exoPlayer)
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                refreshSessionCustomLayout(exoPlayer)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (!isPlaying) {
                    persistCurrentPosition(exoPlayer)
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                persistCurrentPosition(exoPlayer)
            }
        })

        player = exoPlayer

        serviceScope.launch {
            runCatching {
                val settings = themeRepository.audioSettingsFlow.first()
                currentBassStrength = settings.bassBoostStrength.coerceIn(0, 1000)
                currentEqPreset = settings.eqPresetIndex
                exoPlayer.setHandleAudioBecomingNoisy(settings.pauseOnHeadphoneDisconnect)
                exoPlayer.setPlaybackSpeed(settings.playbackSpeed.coerceIn(0.5f, 2.0f))
                applyAudioEffects()
            }
        }

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            100,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val callback = object : MediaSession.Callback {
            override fun onConnect(
                session: MediaSession,
                controller: MediaSession.ControllerInfo
            ): MediaSession.ConnectionResult {
                val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                    .buildUpon()
                    .add(SessionCommand(CMD_SET_AUDIO_FX, Bundle.EMPTY))
                    .add(SessionCommand(CMD_SET_SLEEP_TIMER, Bundle.EMPTY))
                    .add(SessionCommand(CMD_TOGGLE_SHUFFLE, Bundle.EMPTY))
                    .add(SessionCommand(CMD_CYCLE_REPEAT, Bundle.EMPTY))
                    .build()

                val playerCommands = MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS
                    .buildUpon()
                    .build()

                return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                    .setAvailableSessionCommands(sessionCommands)
                    .setAvailablePlayerCommands(playerCommands)
                    .build()
            }

            override fun onCustomCommand(
                session: MediaSession,
                controller: MediaSession.ControllerInfo,
                customCommand: SessionCommand,
                args: Bundle
            ): ListenableFuture<SessionResult> {
                when (customCommand.customAction) {
                    CMD_SET_AUDIO_FX -> {
                        currentBassStrength = args.getInt(EXTRA_BASS_STRENGTH, 0).coerceIn(0, 1000)
                        currentEqPreset = args.getInt(EXTRA_EQ_PRESET, 0)
                        if (args.containsKey(EXTRA_PAUSE_ON_DISCONNECT)) {
                            exoPlayer.setHandleAudioBecomingNoisy(args.getBoolean(EXTRA_PAUSE_ON_DISCONNECT, true))
                        }
                        applyAudioEffects()
                    }
                    CMD_SET_SLEEP_TIMER -> {
                        val minutes = args.getInt(EXTRA_SLEEP_MINUTES, 0)
                        configureSleepTimer(minutes)
                    }
                    CMD_TOGGLE_SHUFFLE -> {
                        exoPlayer.shuffleModeEnabled = !exoPlayer.shuffleModeEnabled
                        refreshSessionCustomLayout(exoPlayer)
                    }
                    CMD_CYCLE_REPEAT -> {
                        exoPlayer.repeatMode = when (exoPlayer.repeatMode) {
                            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                            else -> Player.REPEAT_MODE_OFF
                        }
                        refreshSessionCustomLayout(exoPlayer)
                    }
                }
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }

            @OptIn(UnstableApi::class)
            override fun onPlaybackResumption(
                mediaSession: MediaSession,
                controller: MediaSession.ControllerInfo
            ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
                val future = SettableFuture.create<MediaSession.MediaItemsWithStartPosition>()
                serviceScope.launch(Dispatchers.IO) {
                    runCatching {
                        val db = LuminaDatabase.getInstance(this@PlaybackService)
                        val cachedTracks = db.indexedTrackDao().getAllOnce()
                        if (cachedTracks.isEmpty()) {
                            future.setException(IllegalStateException("No indexed tracks available for resumption"))
                            return@launch
                        }
                        val (lastSongId, lastPosMs) = themeRepository.lastPlaybackStateFlow.first()
                        val mediaItems = cachedTracks.map { MediaItemMapper.fromIndexedTrack(it) }
                        val idx = cachedTracks.indexOfFirst { it.id == lastSongId }.coerceAtLeast(0)
                        val startPos = if (cachedTracks[idx].id == lastSongId) {
                            lastPosMs.coerceAtLeast(0L)
                        } else {
                            0L
                        }
                        future.set(MediaSession.MediaItemsWithStartPosition(mediaItems, idx, startPos))
                    }.onFailure { err ->
                        future.setException(err)
                    }
                }
                return future
            }
        }

        mediaSession = MediaSession.Builder(this, exoPlayer)
            .setSessionActivity(sessionActivityPendingIntent)
            .setCallback(callback)
            .setCustomLayout(buildCustomLayout(exoPlayer.shuffleModeEnabled, exoPlayer.repeatMode))
            .build()

        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelId(CHANNEL_ID)
            .setChannelName(R.string.playback_channel_name)
            .setNotificationId(NOTIFICATION_ID)
            .build()
            .apply {
                setSmallIcon(R.drawable.ic_notification_music)
            }
        setMediaNotificationProvider(notificationProvider)
    }

    @OptIn(UnstableApi::class)
    private fun refreshSessionCustomLayout(exoPlayer: ExoPlayer) {
        mediaSession?.setCustomLayout(
            buildCustomLayout(exoPlayer.shuffleModeEnabled, exoPlayer.repeatMode)
        )
    }

    @OptIn(UnstableApi::class)
    private fun buildCustomLayout(shuffleEnabled: Boolean, repeatMode: Int): List<CommandButton> {
        val shuffleIcon = if (shuffleEnabled) {
            CommandButton.ICON_SHUFFLE_ON
        } else {
            CommandButton.ICON_SHUFFLE_OFF
        }
        val shuffleBtn = CommandButton.Builder(shuffleIcon)
            .setDisplayName(getString(if (shuffleEnabled) R.string.notif_shuffle_on else R.string.notif_shuffle_off))
            .setCustomIconResId(R.drawable.ic_notif_shuffle)
            .setSessionCommand(SessionCommand(CMD_TOGGLE_SHUFFLE, Bundle.EMPTY))
            .build()

        val (repeatIcon, repeatDrawable, repeatLabel) = when (repeatMode) {
            Player.REPEAT_MODE_ONE -> Triple(
                CommandButton.ICON_REPEAT_ONE,
                R.drawable.ic_notif_repeat_one,
                getString(R.string.notif_repeat_one)
            )
            Player.REPEAT_MODE_ALL -> Triple(
                CommandButton.ICON_REPEAT_ALL,
                R.drawable.ic_notif_repeat,
                getString(R.string.notif_repeat_all)
            )
            else -> Triple(
                CommandButton.ICON_REPEAT_OFF,
                R.drawable.ic_notif_repeat,
                getString(R.string.notif_repeat_off)
            )
        }
        val repeatBtn = CommandButton.Builder(repeatIcon)
            .setDisplayName(repeatLabel)
            .setCustomIconResId(repeatDrawable)
            .setSessionCommand(SessionCommand(CMD_CYCLE_REPEAT, Bundle.EMPTY))
            .build()

        return listOf(shuffleBtn, repeatBtn)
    }

    private fun persistCurrentPosition(exoPlayer: ExoPlayer) {
        val songId = exoPlayer.currentMediaItem?.mediaId?.toLongOrNull() ?: return
        val posMs = exoPlayer.currentPosition.coerceAtLeast(0L)
        serviceScope.launch(Dispatchers.IO) {
            runCatching { themeRepository.saveLastPlayback(songId, posMs) }
        }
    }

    @OptIn(UnstableApi::class)
    private fun attachAudioEffects(sessionId: Int) {
        if (sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId <= 0) return
        releaseAudioEffects()
        runCatching {
            equalizer = Equalizer(0, sessionId).apply { enabled = currentEqPreset > 0 }
            bassBoost = BassBoost(0, sessionId).apply { enabled = currentBassStrength > 0 }
            applyAudioEffects()
        }
    }

    private fun applyAudioEffects() {
        runCatching {
            bassBoost?.let { bb ->
                bb.enabled = currentBassStrength > 0
                if (bb.strengthSupported) {
                    bb.setStrength(currentBassStrength.coerceIn(0, 1000).toShort())
                }
            }
            equalizer?.let { eq ->
                val count = eq.numberOfPresets.toInt()
                eq.enabled = currentEqPreset > 0 && count > 0
                if (count > 0) {
                    val presetIdx = currentEqPreset.coerceIn(0, count - 1)
                    eq.usePreset(presetIdx.toShort())
                }
            }
        }
    }

    private fun configureSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            sleepEndTimeMs = 0L
            return
        }
        sleepEndTimeMs = System.currentTimeMillis() + minutes * 60_000L
        sleepTimerJob = serviceScope.launch {
            while (System.currentTimeMillis() < sleepEndTimeMs) {
                delay(1000L)
            }
            player?.pause()
            sleepEndTimeMs = 0L
        }
    }

    private fun releaseAudioEffects() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        equalizer = null
        bassBoost = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.playback_channel_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = getString(R.string.playback_channel_desc)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    setShowBadge(false)
                    enableVibration(false)
                    setSound(null, null)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    @OptIn(UnstableApi::class)
    override fun onTaskRemoved(rootIntent: Intent?) {
        player?.let { persistCurrentPosition(it) }
        if (!isPlaybackOngoing) {
            pauseAllPlayersAndStopSelf()
        }
    }

    @OptIn(UnstableApi::class)
    override fun onDestroy() {
        player?.let { persistCurrentPosition(it) }
        sleepTimerJob?.cancel()
        serviceScope.cancel()
        clearListener()
        releaseAudioEffects()
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        player = null
        super.onDestroy()
    }
}
