package com.example

import android.app.Application
import com.example.audio.AudioVisualizerEngine
import com.example.audio.PlaybackController
import com.example.data.db.LibraryDatabaseRepository
import com.example.data.db.LuminaDatabase
import com.example.data.scanner.AudioScanner
import com.example.data.scanner.MetadataExtractor
import com.example.data.storage.StorageManager
import com.example.theme.ThemePreferencesRepository
import com.example.widget.WidgetStateStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class LuminaApp : Application() {

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    lateinit var themeRepository: ThemePreferencesRepository
        private set
    lateinit var storageManager: StorageManager
        private set
    lateinit var metadataExtractor: MetadataExtractor
        private set
    lateinit var audioScanner: AudioScanner
        private set
    lateinit var dbRepository: LibraryDatabaseRepository
        private set
    lateinit var visualizerEngine: AudioVisualizerEngine
        private set
    lateinit var playbackController: PlaybackController
        private set

    override fun onCreate() {
        super.onCreate()
        val database = LuminaDatabase.getInstance(this)
        themeRepository = ThemePreferencesRepository(this)
        storageManager = StorageManager(this)
        metadataExtractor = MetadataExtractor(this)
        audioScanner = AudioScanner(this, storageManager, metadataExtractor, database.indexedTrackDao(), appScope)
        dbRepository = LibraryDatabaseRepository(database)
        visualizerEngine = AudioVisualizerEngine(this)

        playbackController = PlaybackController(
            context = this,
            scope = appScope,
            onTrackStarted = { song ->
                appScope.launch(Dispatchers.IO) {
                    dbRepository.recordTrackPlay(song)
                    themeRepository.saveLastPlayback(song.id, 0L)
                }
            },
            onStateChangedForWidgets = { snapshot ->
                appScope.launch(Dispatchers.IO) {
                    val theme = themeRepository.themeConfigFlow.first()
                    val widgetPrefs = themeRepository.widgetSettingsFlow.first()
                    val favIds = dbRepository.favoriteIdsFlow.first()
                    WidgetStateStore.pushPlaybackSnapshot(
                        context = this@LuminaApp,
                        snapshot = snapshot,
                        theme = theme,
                        widgetSettings = widgetPrefs,
                        isFavorite = snapshot.currentSong?.id in favIds
                    )
                }
            }
        )
    }
}
