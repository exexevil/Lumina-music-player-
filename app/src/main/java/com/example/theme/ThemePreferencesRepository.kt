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
import com.example.model.FrontUiCustomization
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
    val navigationConfig: NavigationConfig = NavigationConfig(),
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

        val NAV_POSITION = stringPreferencesKey("nav_position")
        val NAV_STYLE = stringPreferencesKey("nav_style")
        val NAV_TRANSPARENCY = floatPreferencesKey("nav_transparency")
        val NAV_BLUR = floatPreferencesKey("nav_blur")
        val NAV_CORNER_RADIUS = floatPreferencesKey("nav_corner_radius")
        val NAV_HEIGHT = floatPreferencesKey("nav_height")
        val NAV_INDICATOR_SCALE = floatPreferencesKey("nav_indicator_scale")
        val NAV_ANIMATION_SPEED = floatPreferencesKey("nav_animation_speed")
        val NAV_REFLECTION = floatPreferencesKey("nav_reflection")
        val NAV_ICON_SIZE = floatPreferencesKey("nav_icon_size")
        val NAV_BG_STYLE = stringPreferencesKey("nav_bg_style")
        val NAV_ACTIVE_ICON_STYLE = stringPreferencesKey("nav_active_icon_style")
        val NAV_VISIBLE = booleanPreferencesKey("nav_visible")

        val PROFILE_NAME = stringPreferencesKey("profile_name")
        val PROFILE_AVATAR_URI = stringPreferencesKey("profile_avatar_uri")
        val HOME_SECTIONS_JSON = stringPreferencesKey("home_sections_json")
        val FRONT_UI_CUSTOMIZATION = stringPreferencesKey("front_ui_customization")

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
        val WIDGET_SHOW_ARTIST = booleanPreferencesKey("widget_show_artist")
        val WIDGET_SHOW_PLAYBACK_MODES = booleanPreferencesKey("widget_show_playback_modes")
        val WIDGET_BG_OPACITY = floatPreferencesKey("widget_bg_opacity")
        val WIDGET_CORNER_RADIUS = floatPreferencesKey("widget_corner_radius")
        val MINI_PLAYER_SETTINGS = stringPreferencesKey("mini_player_settings")

        val LAST_SONG_ID = longPreferencesKey("last_song_id")
        val LAST_POSITION_MS = longPreferencesKey("last_position_ms")
    }

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private fun parseThemePreset(name: String?): ThemePreset {
        if (name == null) return ThemePreset.WHITE_LIQUID_GLASS
        ThemePreset.entries.firstOrNull { it.name == name }?.let { return it }
        return when (name) {
            "MINIMAL_WHITE", "LIQUID_GLASS" -> ThemePreset.WHITE_LIQUID_GLASS
            "NEON_CYBERPUNK" -> ThemePreset.CYBERPUNK
            "MIDNIGHT_BLACK", "AMOLED_DARK" -> ThemePreset.MIDNIGHT_BLACK_GLASS
            "OCEAN_BLUE" -> ThemePreset.OCEAN_GLASS
            "ANIME_PURPLE" -> ThemePreset.AURORA_GLASS
            "ROSE_PINK", "SUNSET_GLOW" -> ThemePreset.ROSE_GOLD_GLASS
            else -> ThemePreset.WHITE_LIQUID_GLASS
        }
    }

    val themeConfigFlow: Flow<ThemeConfig> = context.luminaDataStore.data.map { prefs ->
        val preset = parseThemePreset(prefs[Keys.THEME_PRESET])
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

    val navigationConfigFlow: Flow<NavigationConfig> = context.luminaDataStore.data.map { prefs ->
        val pos = NavBarPosition.entries.firstOrNull { it.name == prefs[Keys.NAV_POSITION] }
            ?: NavBarPosition.BOTTOM
        val style = NavBarStyle.entries.firstOrNull { it.name == prefs[Keys.NAV_STYLE] }
            ?: NavBarStyle.FLOATING
        val bgStyle = NavBarBackgroundStyle.entries.firstOrNull { it.name == prefs[Keys.NAV_BG_STYLE] }
            ?: NavBarBackgroundStyle.ADAPTIVE_FROST
        val iconStyle = NavActiveIconStyle.entries.firstOrNull { it.name == prefs[Keys.NAV_ACTIVE_ICON_STYLE] }
            ?: NavActiveIconStyle.FILLED_GLOW
        NavigationConfig(
            position = pos,
            style = style,
            transparency = (prefs[Keys.NAV_TRANSPARENCY] ?: 0.78f).coerceIn(0.12f, 0.95f),
            blurIntensity = (prefs[Keys.NAV_BLUR] ?: 0.78f).coerceIn(0f, 1f),
            cornerRadiusDp = (prefs[Keys.NAV_CORNER_RADIUS] ?: 32f).coerceIn(0f, 36f),
            heightDp = (prefs[Keys.NAV_HEIGHT] ?: 64f).coerceIn(54f, 86f),
            indicatorScale = (prefs[Keys.NAV_INDICATOR_SCALE] ?: 1.0f).coerceIn(0.72f, 1.18f),
            animationSpeed = (prefs[Keys.NAV_ANIMATION_SPEED] ?: 1.0f).coerceIn(0.4f, 2.0f),
            reflectionIntensity = (prefs[Keys.NAV_REFLECTION] ?: 0.75f).coerceIn(0f, 1f),
            iconSizeDp = (prefs[Keys.NAV_ICON_SIZE] ?: 22f).coerceIn(18f, 30f),
            backgroundStyle = bgStyle,
            activeIconStyle = iconStyle,
            isVisible = prefs[Keys.NAV_VISIBLE] ?: true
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

    val frontUiCustomizationFlow: Flow<FrontUiCustomization> = context.luminaDataStore.data.map { prefs ->
        val raw = prefs[Keys.FRONT_UI_CUSTOMIZATION]
        if (raw.isNullOrBlank()) FrontUiCustomization.default()
        else runCatching { json.decodeFromString<FrontUiCustomization>(raw) }
            .getOrDefault(FrontUiCustomization.default())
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
            roundedCorners = prefs[Keys.WIDGET_ROUNDED] ?: true,
            showArtist = prefs[Keys.WIDGET_SHOW_ARTIST] ?: true,
            showPlaybackModes = prefs[Keys.WIDGET_SHOW_PLAYBACK_MODES] ?: true,
            backgroundOpacity = (prefs[Keys.WIDGET_BG_OPACITY] ?: 0.84f).coerceIn(0f, 1f),
            cornerRadiusDp = (prefs[Keys.WIDGET_CORNER_RADIUS] ?: 24f).coerceIn(0f, 36f)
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

    suspend fun updateNavigationConfig(config: NavigationConfig) {
        context.luminaDataStore.edit { prefs ->
            prefs[Keys.NAV_POSITION] = config.position.name
            prefs[Keys.NAV_STYLE] = config.style.name
            prefs[Keys.NAV_TRANSPARENCY] = config.transparency
            prefs[Keys.NAV_BLUR] = config.blurIntensity
            prefs[Keys.NAV_CORNER_RADIUS] = config.cornerRadiusDp
            prefs[Keys.NAV_HEIGHT] = config.heightDp
            prefs[Keys.NAV_INDICATOR_SCALE] = config.indicatorScale
            prefs[Keys.NAV_ANIMATION_SPEED] = config.animationSpeed
            prefs[Keys.NAV_REFLECTION] = config.reflectionIntensity
            prefs[Keys.NAV_ICON_SIZE] = config.iconSizeDp
            prefs[Keys.NAV_BG_STYLE] = config.backgroundStyle.name
            prefs[Keys.NAV_ACTIVE_ICON_STYLE] = config.activeIconStyle.name
            prefs[Keys.NAV_VISIBLE] = config.isVisible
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

    suspend fun updateFrontUiCustomization(settings: FrontUiCustomization) {
        val safe = settings.copy(
            sectionSpacingDp = settings.sectionSpacingDp.coerceIn(8f, 32f),
            contentPaddingDp = settings.contentPaddingDp.coerceIn(8f, 32f),
            cornerRadiusDp = settings.cornerRadiusDp.coerceIn(8f, 36f),
            backgroundOpacity = settings.backgroundOpacity.coerceIn(0.35f, 1f),
            stickers = settings.stickers.take(24).map { sticker ->
                sticker.copy(
                    x = sticker.x.coerceIn(0.04f, 0.96f),
                    y = sticker.y.coerceIn(0.04f, 0.96f),
                    scale = sticker.scale.coerceIn(0.6f, 2f),
                    rotation = sticker.rotation.coerceIn(-45f, 45f),
                    opacity = sticker.opacity.coerceIn(0.2f, 1f)
                )
            }
        )
        context.luminaDataStore.edit { prefs ->
            prefs[Keys.FRONT_UI_CUSTOMIZATION] = json.encodeToString(safe)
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
            prefs[Keys.WIDGET_SHOW_ARTIST] = settings.showArtist
            prefs[Keys.WIDGET_SHOW_PLAYBACK_MODES] = settings.showPlaybackModes
            prefs[Keys.WIDGET_BG_OPACITY] = settings.backgroundOpacity.coerceIn(0f, 1f)
            prefs[Keys.WIDGET_CORNER_RADIUS] = settings.cornerRadiusDp.coerceIn(0f, 36f)
        }
    }

    val miniPlayerSettingsFlow: Flow<MiniPlayerSettings> = context.luminaDataStore.data.map { prefs ->
        val raw = prefs[Keys.MINI_PLAYER_SETTINGS]
        if (raw.isNullOrBlank()) MiniPlayerSettings()
        else runCatching { json.decodeFromString<MiniPlayerSettings>(raw) }.getOrDefault(MiniPlayerSettings())
    }

    suspend fun updateMiniPlayerSettings(settings: MiniPlayerSettings) {
        val safe = settings.copy(
            heightDp = settings.heightDp.coerceIn(64f, 112f),
            cornerRadiusDp = settings.cornerRadiusDp.coerceIn(8f, 36f),
            horizontalPaddingDp = settings.horizontalPaddingDp.coerceIn(4f, 24f),
            artworkSizeDp = settings.artworkSizeDp.coerceIn(28f, 64f),
            titleSizeSp = settings.titleSizeSp.coerceIn(11f, 20f),
            artistSizeSp = settings.artistSizeSp.coerceIn(9f, 16f),
            backgroundOpacity = settings.backgroundOpacity.coerceIn(0.2f, 1f)
        )
        context.luminaDataStore.edit { prefs ->
            prefs[Keys.MINI_PLAYER_SETTINGS] = json.encodeToString(safe)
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
