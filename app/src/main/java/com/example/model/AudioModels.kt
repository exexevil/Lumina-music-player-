package com.example.model

import kotlinx.serialization.Serializable

data class Song(
    val id: Long,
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
    val bitrateKbps: Int = 0,
    val sampleRateHz: Int = 0
)

data class Album(
    val id: Long,
    val name: String,
    val artist: String,
    val artworkUri: String?,
    val year: Int,
    val songCount: Int,
    val totalDurationMs: Long
)

data class Artist(
    val name: String,
    val albumCount: Int,
    val songCount: Int,
    val artworkUri: String?
)

data class Genre(
    val name: String,
    val songCount: Int,
    val artworkUri: String?
)

data class FolderNode(
    val path: String,
    val name: String,
    val songCount: Int,
    val artworkUri: String?
)

data class FileEntry(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val extension: String,
    val isAudio: Boolean,
    val childCount: Int = 0
)

enum class SongSortOrder(val label: String) {
    TITLE("Title"),
    ARTIST("Artist"),
    ALBUM("Album"),
    DATE_ADDED("Recently Added"),
    DURATION("Duration"),
    SIZE("File Size")
}

enum class FileSortOrder(val label: String) {
    NAME("Name"),
    DATE("Date"),
    SIZE("Size"),
    FORMAT("Format")
}

enum class RepeatModeState {
    OFF,
    ALL,
    ONE
}

enum class VisualizerStyle(val label: String, val subtitle: String) {
    WAVEFORM("Waveform", "Fluid real-time audio wave"),
    SPECTRUM_BARS("Spectrum Bars", "Multi-band frequency bars"),
    CIRCULAR("Circular", "Radial anime energy ring"),
    NEON_EQUALIZER("Neon Equalizer", "Segmented glowing EQ blocks"),
    PARTICLE("Particles", "Beat-reactive starlight field"),
    MINIMAL_WAVE("Minimal Wave", "Low-CPU crisp hairline curve")
}

data class LyricsLine(
    val timestampMs: Long,
    val text: String
)

data class LyricsData(
    val isSynced: Boolean,
    val lines: List<LyricsLine>,
    val sourceLabel: String
)

@Serializable
enum class HomeSectionType(val title: String) {
    FEATURED_PICK("Today's Pick"),
    QUICK_CATEGORIES("Moods & Genres"),
    RECENTLY_PLAYED("Recently Played"),
    RECENTLY_ADDED("Recently Added"),
    MOST_PLAYED("Most Played"),
    FAVORITES("Favorites"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    PLAYLISTS("Playlists")
}

@Serializable
data class HomeSectionConfig(
    val type: HomeSectionType,
    val visible: Boolean = true
)

data class PlayerSnapshot(
    val currentSong: Song? = null,
    val queue: List<Song> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeState = RepeatModeState.OFF,
    val playbackSpeed: Float = 1.0f,
    val sleepTimerRemainingMs: Long = 0L,
    val audioSessionId: Int = 0,
    val bassBoostStrength: Int = 0,
    val eqPresetIndex: Int = 0
)

data class AudioSettings(
    val playbackSpeed: Float = 1.0f,
    val gaplessPlayback: Boolean = true,
    val pauseOnHeadphoneDisconnect: Boolean = true,
    val bassBoostStrength: Int = 0,
    val eqPresetIndex: Int = 0
)

data class VisualizerSettings(
    val style: VisualizerStyle = VisualizerStyle.SPECTRUM_BARS,
    val sensitivity: Float = 1.0f,
    val highEfficiencyMode: Boolean = false,
    val showOnNowPlaying: Boolean = true
)

data class LibrarySettings(
    val autoScanOnLaunch: Boolean = true,
    val minDurationSec: Int = 10,
    val excludeShortRecordings: Boolean = true
)

data class WidgetSettings(
    val showArtwork: Boolean = true,
    val showProgress: Boolean = true,
    val matchAppTheme: Boolean = true,
    val roundedCorners: Boolean = true,
    val showArtist: Boolean = true,
    val showPlaybackModes: Boolean = true,
    val backgroundOpacity: Float = 0.84f,
    val cornerRadiusDp: Float = 24f
)


@Serializable
data class FrontSticker(
    val id: String,
    val emoji: String,
    val category: String = "Cute",
    val x: Float = 0.82f,
    val y: Float = 0.18f,
    val scale: Float = 1f,
    val rotation: Float = 0f,
    val opacity: Float = 1f
)

@Serializable
data class FrontUiCustomization(
    val presetName: String = "Original",
    val showProfileHeader: Boolean = true,
    val showQuickFilters: Boolean = true,
    val showDecorations: Boolean = true,
    val headingEmoji: String = "",
    val sectionSpacingDp: Float = 20f,
    val contentPaddingDp: Float = 20f,
    val cornerRadiusDp: Float = 22f,
    val backgroundOpacity: Float = 1f,
    val stickers: List<FrontSticker> = emptyList()
) {
    companion object {
        fun default() = FrontUiCustomization()
    }
}
