package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import com.example.R
import com.example.model.PlayerSnapshot
import com.example.model.WidgetSettings
import com.example.theme.ThemeConfig
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

object WidgetStateStore {
    @Volatile
    private var lastCachedArtworkUri: String? = null
    val KEY_TITLE = stringPreferencesKey("widget_title")
    val KEY_ARTIST = stringPreferencesKey("widget_artist")
    val KEY_ALBUM = stringPreferencesKey("widget_album")
    val KEY_IS_PLAYING = booleanPreferencesKey("widget_is_playing")
    val KEY_IS_FAV = booleanPreferencesKey("widget_is_fav")
    val KEY_PROGRESS_PCT = intPreferencesKey("widget_progress_pct")
    val KEY_DURATION_TEXT = stringPreferencesKey("widget_duration_text")
    val KEY_ART_CACHE_PATH = stringPreferencesKey("widget_art_cache_path")
    val KEY_BG_ARGB = longPreferencesKey("widget_bg_argb")
    val KEY_ACCENT_ARGB = longPreferencesKey("widget_accent_argb")
    val KEY_TEXT_ARGB = longPreferencesKey("widget_text_argb")
    val KEY_SHOW_ART = booleanPreferencesKey("widget_show_art")
    val KEY_SHOW_PROGRESS = booleanPreferencesKey("widget_show_progress")
    val KEY_ROUNDED = booleanPreferencesKey("widget_rounded")
    val KEY_SHOW_ARTIST = booleanPreferencesKey("widget_show_artist")
    val KEY_SHOW_PLAYBACK_MODES = booleanPreferencesKey("widget_show_playback_modes")
    val KEY_BG_OPACITY = floatPreferencesKey("widget_bg_opacity")
    val KEY_CORNER_RADIUS = floatPreferencesKey("widget_corner_radius")
    val KEY_SHUFFLE = booleanPreferencesKey("widget_shuffle")
    val KEY_REPEAT_MODE = intPreferencesKey("widget_repeat_mode")
    val KEY_REVISION = longPreferencesKey("widget_revision")

    suspend fun pushPlaybackSnapshot(
        context: Context,
        snapshot: PlayerSnapshot,
        theme: ThemeConfig,
        widgetSettings: WidgetSettings,
        isFavorite: Boolean
    ) {
        val song = snapshot.currentSong
        val artPath = cacheDownsampledArtForWidget(context, song?.artworkUri)
        val duration = snapshot.durationMs.coerceAtLeast(1L)
        val pct = ((snapshot.positionMs * 100L) / duration).toInt().coerceIn(0, 100)
        val bgArgb = if (widgetSettings.matchAppTheme) theme.preset.backgroundTopArgb else 0xFF1A1033
        val accentArgb = if (widgetSettings.matchAppTheme) {
            if (theme.useCustomAccent) theme.customAccentArgb else theme.preset.accentArgb
        } else 0xFFB66DFF
        val textArgb = if (widgetSettings.matchAppTheme && !theme.isDarkMode) 0xFF141124 else 0xFFF7F2FF
        val finalBg = if (widgetSettings.matchAppTheme && !theme.isDarkMode) 0xFFF4F1FF else bgArgb

        val manager = GlanceAppWidgetManager(context)
        val widgetPairs: List<Pair<Class<out GlanceAppWidget>, GlanceAppWidget>> = listOf(
            SmallPlayerWidget::class.java to SmallPlayerWidget(),
            MediumGlassWidget::class.java to MediumGlassWidget(),
            LargeArtworkWidget::class.java to LargeArtworkWidget(),
            AnimeStyleWidget::class.java to AnimeStyleWidget()
        )

        val rev = System.currentTimeMillis()
        for ((clazz, instance) in widgetPairs) {
            val ids: List<GlanceId> = runCatching { manager.getGlanceIds(clazz) }.getOrDefault(emptyList())
            for (glanceId in ids) {
                runCatching {
                    updateAppWidgetState(context, glanceId) { prefs ->
                        prefs[KEY_TITLE] = song?.title ?: "Lumina Player"
                        prefs[KEY_ARTIST] = song?.artist ?: "Tap to browse offline music"
                        prefs[KEY_ALBUM] = song?.album ?: "Offline Library"
                        prefs[KEY_IS_PLAYING] = snapshot.isPlaying
                        prefs[KEY_IS_FAV] = isFavorite
                        prefs[KEY_PROGRESS_PCT] = pct
                        prefs[KEY_DURATION_TEXT] = "${formatTime(snapshot.positionMs)} / ${formatTime(snapshot.durationMs)}"
                        if (artPath != null) prefs[KEY_ART_CACHE_PATH] = artPath else prefs.remove(KEY_ART_CACHE_PATH)
                        prefs[KEY_BG_ARGB] = finalBg
                        prefs[KEY_ACCENT_ARGB] = accentArgb
                        prefs[KEY_TEXT_ARGB] = textArgb
                        prefs[KEY_SHOW_ART] = widgetSettings.showArtwork
                        prefs[KEY_SHOW_PROGRESS] = widgetSettings.showProgress
                        prefs[KEY_ROUNDED] = widgetSettings.roundedCorners
                        prefs[KEY_SHOW_ARTIST] = widgetSettings.showArtist
                        prefs[KEY_SHOW_PLAYBACK_MODES] = widgetSettings.showPlaybackModes
                        prefs[KEY_BG_OPACITY] = widgetSettings.backgroundOpacity.coerceIn(0f, 1f)
                        prefs[KEY_CORNER_RADIUS] = widgetSettings.cornerRadiusDp.coerceIn(0f, 36f)
                        prefs[KEY_SHUFFLE] = snapshot.shuffleEnabled
                        prefs[KEY_REPEAT_MODE] = when (snapshot.repeatMode) {
                            com.example.model.RepeatModeState.ALL -> 1
                            com.example.model.RepeatModeState.ONE -> 2
                            else -> 0
                        }
                        prefs[KEY_REVISION] = rev
                    }
                    instance.update(context, glanceId)
                }
            }
        }
    }

    private fun cacheDownsampledArtForWidget(context: Context, artworkUri: String?): String? {
        val outFile = File(context.cacheDir, "widget_current_art.jpg")
        if (artworkUri.isNullOrBlank()) {
            lastCachedArtworkUri = null
            return null
        }
        if (artworkUri == lastCachedArtworkUri && outFile.exists() && outFile.length() > 0L) {
            return outFile.absolutePath
        }
        return runCatching {
            val uri = Uri.parse(artworkUri)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            var sample = 1
            while (maxDim / sample > 240) sample *= 2
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val bmp = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 85, fos)
            }
            bmp.recycle()
            lastCachedArtworkUri = artworkUri
            outFile.absolutePath
        }.getOrNull()
    }

    fun decodeWidgetBitmap(context: Context, path: String?): Bitmap? {
        val target = if (!path.isNullOrBlank() && File(path).exists()) {
            BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.RGB_565
            }.let { BitmapFactory.decodeFile(path, it) }
        } else null

        if (target != null) return target

        // Fallback to bundled vinyl drawable downsampled to RGB_565
        return runCatching {
            val opts = BitmapFactory.Options().apply {
                inSampleSize = 4
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            BitmapFactory.decodeResource(context.resources, R.drawable.img_vinyl_placeholder_1796991407833, opts)
        }.getOrNull()
    }

    private fun formatTime(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val m = totalSec / 60L
        val s = totalSec % 60L
        return String.format(Locale.US, "%d:%02d", m, s)
    }
}
