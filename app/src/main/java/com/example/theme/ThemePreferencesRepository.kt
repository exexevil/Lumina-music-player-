package com.example.theme

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AudioSettings
import com.example.model.HomeSectionConfig
import com.example.model.HomeSectionType
import com.example.model.LibrarySettings
import com.example.model.VisualizerSettings
import com.example.model.VisualizerStyle
import com.example.model.WidgetSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

val Context.luminaDataStore: DataStore<Preferences> by preferencesDataStore(name = "lumina_preferences")

@Serializable
data class LuminaBackupPayload(
    val themeConfig: ThemeConfig,
    val homeSections: List<HomeSectionConfig>,
    val profileName: String,
    val visualizerStyle: String,
    val playbackSpeed: Float,
    val bassBoostStrength: Int,
    val eqPresetIndex: Int,
    val favoritePaths: List<String> = emptyList(),
    val playlists: List<BackupPlaylist> = emptyList()
)

@Serializable
data class BackupPlaylist(
    val name: String,
    val songPaths: List<String>
)

class ThemePreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val USE_CUSTOM_ACCENT = booleanPreferencesKey("use_custom_accent")
        val CUSTOM_ACCENT_ARGB = longPreferencesKey("custom_accent_argb")
        val USE_CUSTOM_BG = booleanPreferencesKey("use_custom_bg")
        val CUSTOM_BG_ARGB = longPreferencesKey("custom_bg_argb")
        val CARD_TRANSPARENCY = floatPreferencesKey("card_transparency")
        val GLASS_BLUR = floatPreferencesKey("glass_blur")
        val GLOW_INTENSITY = floatPreferencesKey("glow_intensity")
        val CORNER_RADIUS = floatPreferencesKey("corner_radius")
        val ANIMATION_INTENSITY = floatPreferencesKey("animation_intensity")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val DYNAMIC_ART_BG = booleanPreferencesKey("dynamic_art_bg")
        val CUSTOM_WALLPAPER_URI = stringPreferencesKey("custom_wallpaper_uri")
        val REDUCED_ANIMATIONS = booleanPreferencesKey("reduced_animations")

        val PROFILE_NAME = stringPreferencesKey("profile_name")
        val PROFILE_AVATAR_URI = stringPreferencesKey("profile_avatar_uri")
        val HOME_SECTIONS_JSON = stringPreferencesKey("home_sections_json")

        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val GAPLESS = booleanPreferencesKey("gapless_playback")
        val PAUSE_ON_DISCONNECT = booleanPreferencesKey("pause_on_disconnect")
        val BASS_BOOST = intPreferencesKey("bass_boost")
        val EQ_PRESET = intPreferencesKey("eq_preset")

        val VISUALIZER_STYLE = stringPreferencesKey("visualizer_style")
        val VISUALIZER_SENSITIVITY = floatPreferencesKey("visualizer_sensitivity")
        val VISUALIZER_EFFICIENCY = booleanPreferencesKey("visualizer_efficiency")
        val VISUALIZER_ON_PLAYER = booleanPreferencesKey("visualizer_on_player")

        val AUTO_SCAN = booleanPreferencesKey("auto_scan")
        val MIN_DURATION_SEC = intPreferencesKey("min_duration_sec")
        val EXCLUDE_SHORT = booleanPreferencesKey("exclude_short")

        val WIDGET_SHOW_ART = booleanPreferencesKey("widget_show_art")
        val WIDGET_SHOW_PROGRESS = booleanPreferencesKey("widget_show_progress")
        val WIDGET_MATCH_THEME = booleanPreferencesKey("widget_match_theme")
        val WIDGET_ROUNDED = booleanPreferencesKey("widget_rounded")

        val LAST_SONG_ID = longPreferencesKey("last_song_id")
        val LAST_POSITION_MS = longPreferencesKey("last_position_ms")
    }

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val themeConfigFlow: Flow<ThemeConfig> = context.luminaDataStore.data.map { prefs ->
        val presetName = prefs[Keys.THEME_PRESET]
        val preset = ThemePreset.entries.firstOrNull { it.name == presetName } ?: ThemePreset.ANIME_PURPLE
        ThemeConfig(
            preset = preset,
            useCustomAccent = prefs[Keys.USE_CUSTOM_ACCENT] ?: false,
            customAccentArgb = prefs[Keys.CUSTOM_ACCENT_ARGB] ?: preset.accentArgb,
            useCustomBackground = prefs[Keys.USE_CUSTOM_BG] ?: false,
            customBackgroundArgb = prefs[Keys.CUSTOM_BG_ARGB] ?: preset.backgroundTopArgb,
            cardTransparency = prefs[Keys.CARD_TRANSPARENCY] ?: 0.24f,
            glassBlurIntensity = prefs[Keys.GLASS_BLUR] ?: 0.72f,
            glowIntensity = prefs[Keys.GLOW_INTENSITY] ?: 0.65f,
            cornerRadiusDp = prefs[Keys.CORNER_RADIUS] ?: 24f,
            animationIntensity = prefs[Keys.ANIMATION_INTENSITY] ?: 0.85f,
            isDarkMode = prefs[Keys.DARK_MODE] ?: preset.isDarkDefault,
            dynamicArtworkBackground = prefs[Keys.DYNAMIC_ART_BG] ?: true,
            customWallpaperUri = prefs[Keys.CUSTOM_WALLPAPER_URI],
            reducedAnimations = prefs[Keys.REDUCED_ANIMATIONS] ?: false
        )
    }

    val profileNameFlow: Flow<String> = context.luminaDataStore.data.map { prefs ->
        prefs[Keys.PROFILE_NAME] ?: "Listener"
    }

    val profileAvatarUriFlow: Flow<String?> = context.luminaDataStore.data.map { prefs ->
        prefs[Keys.PROFILE_AVATAR_URI]
    }

    val homeSectionsFlow: Flow<List<HomeSectionConfig>> = context.luminaDataStore.data.map { prefs ->
        val raw = prefs[Keys.HOME_SECTIONS_JSON]
        if (raw.isNullOrBlank()) {
            defaultHomeSections()
        } else {
            runCatching { json.decodeFromString<List<HomeSectionConfig>>(raw) }
                .getOrElse { defaultHomeSections() }
                .let { saved ->
                    val missing = HomeSectionType.entries.filter { type -> saved.none { it.type == type } }
                        .map { HomeSectionConfig(it, true) }
                    saved + missing
                }
        }
    }

    val audioSettingsFlow: Flow<AudioSettings> = context.luminaDataStore.data.map { prefs ->
        AudioSettings(
            playbackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f,
            gaplessPlayback = prefs[Keys.GAPLESS] ?: true,
            pauseOnHeadphoneDisconnect = prefs[Keys.PAUSE_ON_DISCONNECT] ?: true,
            bassBoostStrength = prefs[Keys.BASS_BOOST] ?: 0,
            eqPresetIndex = prefs[Keys.EQ_PRESET] ?: 0
        )
    }

    val visualizerSettingsFlow: Flow<VisualizerSettings> = context.luminaDataStore.data.map { prefs ->
        val styleName = prefs[Keys.VISUALIZER_STYLE]
        val style = VisualizerStyle.entries.firstOrNull { it.name == styleName } ?: VisualizerStyle.SPECTRUM_BARS
        VisualizerSettings(
            style = style,
            sensitivity = prefs[Keys.VISUALIZER_SENSITIVITY] ?: 1.0f,
            highEfficiencyMode = prefs[Keys.VISUALIZER_EFFICIENCY] ?: false,
            showOnNowPlaying = prefs[Keys.VISUALIZER_ON_PLAYER] ?: true
        )
    }

    val librarySettingsFlow: Flow<LibrarySettings> = context.luminaDataStore.data.map { prefs ->
        LibrarySettings(
            autoScanOnLaunch = prefs[Keys.AUTO_SCAN] ?: true,
            minDurationSec = prefs[Keys.MIN_DURATION_SEC] ?: 10,
            excludeShortRecordings = prefs[Keys.EXCLUDE_SHORT] ?: true
        )
    }

    val widgetSettingsFlow: Flow<WidgetSettings> = context.luminaDataStore.data.map { prefs ->
        WidgetSettings(
            showArtwork = prefs[Keys.WIDGET_SHOW_ART] ?: true,
            showProgress = prefs[Keys.WIDGET_SHOW_PROGRESS] ?: true,
            matchAppTheme = prefs[Keys.WIDGET_MATCH_THEME] ?: true,
            roundedCorners = prefs[Keys.WIDGET_ROUNDED] ?: true
        )
    }

    suspend fun updateThemeConfig(config: ThemeConfig) {
        context.luminaDataStore.edit { prefs ->
            prefs[Keys.THEME_PRESET] = config.preset.name
            prefs[Keys.USE_CUSTOM_ACCENT] = config.useCustomAccent
            prefs[Keys.CUSTOM_ACCENT_ARGB] = config.customAccentArgb
            prefs[Keys.USE_CUSTOM_BG] = config.useCustomBackground
            prefs[Keys.CUSTOM_BG_ARGB] = config.customBackgroundArgb
            prefs[Keys.CARD_TRANSPARENCY] = config.cardTransparency
            prefs[Keys.GLASS_BLUR] = config.glassBlurIntensity
            prefs[Keys.GLOW_INTENSITY] = config.glowIntensity
            prefs[Keys.CORNER_RADIUS] = config.cornerRadiusDp
            prefs[Keys.ANIMATION_INTENSITY] = config.animationIntensity
            prefs[Keys.DARK_MODE] = config.isDarkMode
            prefs[Keys.DYNAMIC_ART_BG] = config.dynamicArtworkBackground
            if (config.customWallpaperUri != null) {
                prefs[Keys.CUSTOM_WALLPAPER_URI] = config.customWallpaperUri
            } else {
                prefs.remove(Keys.CUSTOM_WALLPAPER_URI)
            }
            prefs[Keys.REDUCED_ANIMATIONS] = config.reducedAnimations
        }
    }

    suspend fun selectThemePreset(preset: ThemePreset) {
        context.luminaDataStore.edit { prefs ->
            prefs[Keys.THEME_PRESET] = preset.name
            prefs[Keys.DARK_MODE] = preset.isDarkDefault
            prefs[Keys.USE_CUSTOM_ACCENT] = false
            prefs[Keys.USE_CUSTOM_BG] = false
        }
    }

    suspend fun updateProfile(name: String, avatarUri: String?) {
        context.luminaDataStore.edit { prefs ->
            prefs[Keys.PROFILE_NAME] = name.ifBlank { "Listener" }
            if (avatarUri != null) prefs[Keys.PROFILE_AVATAR_URI] = avatarUri else prefs.remove(Keys.PROFILE_AVATAR_URI)
        }
    }

    suspend fun updateHomeSections(sections: List<HomeSectionConfig>) {
        context.luminaDataStore.edit { prefs ->
            prefs[Keys.HOME_SECTIONS_JSON] = json.encodeToString(sections)
        }
    }

    suspend fun updateAudioSettings(settings: AudioSettings) {
        context.luminaDataStore.edit { prefs ->
            prefs[Keys.PLAYBACK_SPEED] = settings.playbackSpeed
            prefs[Keys.GAPLESS] = settings.gaplessPlayback
            prefs[Keys.PAUSE_ON_DISCONNECT] = settings.pauseOnHeadphoneDisconnect
            prefs[Keys.BASS_BOOST] = settings.bassBoostStrength
            prefs[Keys.EQ_PRESET] = settings.eqPresetIndex
        }
    }

    suspend fun updateVisualizerSettings(settings: VisualizerSettings) {
        context.luminaDataStore.edit { prefs ->
            prefs[Keys.VISUALIZER_STYLE] = settings.style.name
            prefs[Keys.VISUALIZER_SENSITIVITY] = settings.sensitivity
            prefs[Keys.VISUALIZER_EFFICIENCY] = settings.highEfficiencyMode
            prefs[Keys.VISUALIZER_ON_PLAYER] = settings.showOnNowPlaying
        }
    }

    suspend fun updateLibrarySettings(settings: LibrarySettings) {
        context.luminaDataStore.edit { prefs ->
            prefs[Keys.AUTO_SCAN] = settings.autoScanOnLaunch
            prefs[Keys.MIN_DURATION_SEC] = settings.minDurationSec
            prefs[Keys.EXCLUDE_SHORT] = settings.excludeShortRecordings
        }
    }

    suspend fun updateWidgetSettings(settings: WidgetSettings) {
        context.luminaDataStore.edit { prefs ->
            prefs[Keys.WIDGET_SHOW_ART] = settings.showArtwork
            prefs[Keys.WIDGET_SHOW_PROGRESS] = settings.showProgress
            prefs[Keys.WIDGET_MATCH_THEME] = settings.matchAppTheme
            prefs[Keys.WIDGET_ROUNDED] = settings.roundedCorners
        }
    }

    val lastPlaybackStateFlow: Flow<Pair<Long, Long>> = context.luminaDataStore.data.map { prefs ->
        val songId = prefs[Keys.LAST_SONG_ID] ?: -1L
        val posMs = prefs[Keys.LAST_POSITION_MS] ?: 0L
        songId to posMs
    }

    suspend fun saveLastPlayback(songId: Long, positionMs: Long) {
        context.luminaDataStore.edit { prefs ->
            prefs[Keys.LAST_SONG_ID] = songId
            prefs[Keys.LAST_POSITION_MS] = positionMs
        }
    }

    fun defaultHomeSections(): List<HomeSectionConfig> =
        HomeSectionType.entries.map { HomeSectionConfig(it, visible = true) }
}
