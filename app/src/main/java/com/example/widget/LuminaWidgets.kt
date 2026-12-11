package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.LuminaApp
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private val KEY_CMD = ActionParameters.Key<String>("cmd")

class WidgetPlaybackActionCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val app = context.applicationContext as? LuminaApp ?: return
        val controller = app.playbackController
        when (parameters[KEY_CMD]) {
            "play_pause" -> controller.togglePlayPause()
            "next" -> controller.skipNext()
            "prev" -> controller.skipPrevious()
            "shuffle" -> controller.toggleShuffle()
            "repeat" -> controller.cycleRepeatMode()
            "refresh" -> {
                val snap = controller.snapshot.value
                val oldState = getAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId)
                val theme = app.themeRepository.themeConfigFlow.first()
                val widgetSettings = app.themeRepository.widgetSettingsFlow.first()
                WidgetStateStore.pushPlaybackSnapshot(
                    context = app,
                    snapshot = snap,
                    theme = theme,
                    widgetSettings = widgetSettings,
                    isFavorite = oldState[WidgetStateStore.KEY_IS_FAV] ?: false
                )
            }
            "fav" -> {
                val snap = controller.snapshot.value
                val song = snap.currentSong ?: return
                val added = app.dbRepository.toggleFavorite(song)
                val theme = app.themeRepository.themeConfigFlow.first()
                val widgetSettings = app.themeRepository.widgetSettingsFlow.first()
                WidgetStateStore.pushPlaybackSnapshot(
                    context = app,
                    snapshot = snap,
                    theme = theme,
                    widgetSettings = widgetSettings,
                    isFavorite = added
                )
            }
        }
    }
}

private data class WidgetUiModel(
    val title: String,
    val artist: String,
    val album: String,
    val isPlaying: Boolean,
    val isFav: Boolean,
    val progress: Float,
    val durationText: String,
    val bgColor: Color,
    val accentColor: Color,
    val textColor: Color,
    val showArt: Boolean,
    val showProgress: Boolean,
    val rounded: Boolean,
    val showArtist: Boolean,
    val showPlaybackModes: Boolean,
    val backgroundOpacity: Float,
    val cornerRadiusDp: Float,
    val shuffleEnabled: Boolean,
    val repeatMode: Int
)

@Composable
private fun readWidgetUiModel(): WidgetUiModel {
    val prefs = currentState<Preferences>()
    return WidgetUiModel(
        title = prefs[WidgetStateStore.KEY_TITLE] ?: "Lumina Player",
        artist = prefs[WidgetStateStore.KEY_ARTIST] ?: "Tap to open offline music",
        album = prefs[WidgetStateStore.KEY_ALBUM] ?: "Offline Library",
        isPlaying = prefs[WidgetStateStore.KEY_IS_PLAYING] ?: false,
        isFav = prefs[WidgetStateStore.KEY_IS_FAV] ?: false,
        progress = ((prefs[WidgetStateStore.KEY_PROGRESS_PCT] ?: 0) / 100f).coerceIn(0f, 1f),
        durationText = prefs[WidgetStateStore.KEY_DURATION_TEXT] ?: "0:00 / 0:00",
        bgColor = Color(prefs[WidgetStateStore.KEY_BG_ARGB] ?: 0xFF1A1033),
        accentColor = Color(prefs[WidgetStateStore.KEY_ACCENT_ARGB] ?: 0xFFB66DFF),
        textColor = Color(prefs[WidgetStateStore.KEY_TEXT_ARGB] ?: 0xFFF7F2FF),
        showArt = prefs[WidgetStateStore.KEY_SHOW_ART] ?: true,
        showProgress = prefs[WidgetStateStore.KEY_SHOW_PROGRESS] ?: true,
        rounded = prefs[WidgetStateStore.KEY_ROUNDED] ?: true,
        showArtist = prefs[WidgetStateStore.KEY_SHOW_ARTIST] ?: true,
        showPlaybackModes = prefs[WidgetStateStore.KEY_SHOW_PLAYBACK_MODES] ?: true,
        backgroundOpacity = (prefs[WidgetStateStore.KEY_BG_OPACITY] ?: 0.84f).coerceIn(0f, 1f),
        cornerRadiusDp = (prefs[WidgetStateStore.KEY_CORNER_RADIUS] ?: 24f).coerceIn(0f, 36f),
        shuffleEnabled = prefs[WidgetStateStore.KEY_SHUFFLE] ?: false,
        repeatMode = prefs[WidgetStateStore.KEY_REPEAT_MODE] ?: 0
    )
}

// 1. Small Player Widget
class SmallPlayerWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val artBmp = WidgetStateStore.decodeWidgetBitmap(context, null)
        provideContent {
            val prefs = currentState<Preferences>()
            val artPath = prefs[WidgetStateStore.KEY_ART_CACHE_PATH]
            val rev = prefs[WidgetStateStore.KEY_REVISION] ?: 0L
            val decoded = remember(artPath, rev) {
                if (artPath != null) WidgetStateStore.decodeWidgetBitmap(context, artPath) else artBmp
            }
            SmallWidgetContent(readWidgetUiModel(), decoded)
        }
    }
}

@Composable
private fun SmallWidgetContent(model: WidgetUiModel, art: Bitmap?) {
    val corner = if (model.rounded) model.cornerRadiusDp.dp else 4.dp
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(corner)
            .background(model.bgColor.copy(alpha = model.backgroundOpacity))
            .clickable(actionStartActivity<MainActivity>())
            .padding(10.dp)
    ) {
        Row(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (model.showArt && art != null) {
                Image(
                    provider = ImageProvider(art),
                    contentDescription = model.title,
                    contentScale = ContentScale.Crop,
                    modifier = GlanceModifier.size(44.dp).cornerRadius(12.dp)
                )
                Spacer(GlanceModifier.width(10.dp))
            }
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = model.title,
                    style = TextStyle(color = ColorProvider(model.textColor), fontSize = 14.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
                if (model.showArtist) Text(
                    text = model.artist,
                    style = TextStyle(color = ColorProvider(model.textColor.copy(alpha = 0.7f)), fontSize = 11.sp),
                    maxLines = 1
                )
            }
            WidgetControlIcon(R.drawable.ic_widget_prev, "Previous", model.textColor, "prev")
            WidgetPlayButton(model.isPlaying, model.accentColor)
            WidgetControlIcon(R.drawable.ic_widget_next, "Next", model.textColor, "next")
        }
    }
}

// 2. Medium Glass Widget
class MediumGlassWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val fallback = WidgetStateStore.decodeWidgetBitmap(context, null)
        provideContent {
            val prefs = currentState<Preferences>()
            val artPath = prefs[WidgetStateStore.KEY_ART_CACHE_PATH]
            val rev = prefs[WidgetStateStore.KEY_REVISION] ?: 0L
            val decoded = remember(artPath, rev) {
                if (artPath != null) WidgetStateStore.decodeWidgetBitmap(context, artPath) else fallback
            }
            MediumWidgetContent(readWidgetUiModel(), decoded)
        }
    }
}

@Composable
private fun MediumWidgetContent(model: WidgetUiModel, art: Bitmap?) {
    val corner = if (model.rounded) model.cornerRadiusDp.dp else 4.dp
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(corner)
            .background(model.bgColor.copy(alpha = model.backgroundOpacity))
            .clickable(actionStartActivity<MainActivity>())
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (model.showArt && art != null) {
                Image(
                    provider = ImageProvider(art),
                    contentDescription = model.title,
                    contentScale = ContentScale.Crop,
                    modifier = GlanceModifier.size(64.dp).cornerRadius(16.dp)
                )
                Spacer(GlanceModifier.width(12.dp))
            }
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = model.title,
                    style = TextStyle(color = ColorProvider(model.textColor), fontSize = 16.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
                if (model.showArtist) Text(
                    text = model.artist,
                    style = TextStyle(color = ColorProvider(model.textColor.copy(alpha = 0.78f)), fontSize = 12.sp),
                    maxLines = 1
                )
                Spacer(GlanceModifier.height(4.dp))
                Text(
                    text = model.durationText,
                    style = TextStyle(color = ColorProvider(model.accentColor), fontSize = 11.sp),
                    maxLines = 1
                )
            }
            WidgetControlIcon(
                resId = R.drawable.ic_widget_fav,
                desc = "Favorite",
                tint = if (model.isFav) model.accentColor else model.textColor.copy(alpha = 0.5f),
                cmd = "fav"
            )
        }
        if (model.showProgress) {
            Spacer(GlanceModifier.height(8.dp))
            LinearProgressIndicator(
                progress = model.progress,
                modifier = GlanceModifier.fillMaxWidth().height(4.dp).cornerRadius(2.dp),
                color = ColorProvider(model.accentColor),
                backgroundColor = ColorProvider(model.textColor.copy(alpha = 0.2f))
            )
        }
        Spacer(GlanceModifier.height(8.dp))
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically
        ) {
            WidgetControlIcon(R.drawable.ic_widget_prev, "Previous", model.textColor, "prev")
            Spacer(GlanceModifier.width(18.dp))
            WidgetPlayButton(model.isPlaying, model.accentColor)
            Spacer(GlanceModifier.width(18.dp))
            WidgetControlIcon(R.drawable.ic_widget_next, "Next", model.textColor, "next")
            if (model.showPlaybackModes) {
                Spacer(GlanceModifier.width(8.dp))
                WidgetControlIcon(R.drawable.ic_notif_shuffle, "Shuffle", if (model.shuffleEnabled) model.accentColor else model.textColor, "shuffle")
                WidgetControlIcon(if (model.repeatMode == 2) R.drawable.ic_notif_repeat_one else R.drawable.ic_notif_repeat, "Repeat", if (model.repeatMode > 0) model.accentColor else model.textColor, "repeat")
            }
            WidgetRefreshButton(model.textColor)
        }
    }
}

// 3. Large Album Artwork Widget
class LargeArtworkWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val fallback = WidgetStateStore.decodeWidgetBitmap(context, null)
        provideContent {
            val prefs = currentState<Preferences>()
            val artPath = prefs[WidgetStateStore.KEY_ART_CACHE_PATH]
            val rev = prefs[WidgetStateStore.KEY_REVISION] ?: 0L
            val decoded = remember(artPath, rev) {
                if (artPath != null) WidgetStateStore.decodeWidgetBitmap(context, artPath) else fallback
            }
            LargeWidgetContent(readWidgetUiModel(), decoded)
        }
    }
}

@Composable
private fun LargeWidgetContent(model: WidgetUiModel, art: Bitmap?) {
    val corner = if (model.rounded) model.cornerRadiusDp.dp else 4.dp
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(corner)
            .background(model.bgColor.copy(alpha = model.backgroundOpacity))
            .clickable(actionStartActivity<MainActivity>())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (model.showArt && art != null) {
            Image(
                provider = ImageProvider(art),
                contentDescription = model.title,
                contentScale = ContentScale.Crop,
                modifier = GlanceModifier.fillMaxWidth().defaultWeight().cornerRadius(20.dp)
            )
            Spacer(GlanceModifier.height(12.dp))
        }
        Text(
            text = model.title,
            style = TextStyle(color = ColorProvider(model.textColor), fontSize = 17.sp, fontWeight = FontWeight.Bold),
            maxLines = 1
        )
        Text(
            text = if (model.showArtist) "${model.artist} • ${model.album}" else model.album,
            style = TextStyle(color = ColorProvider(model.textColor.copy(alpha = 0.72f)), fontSize = 12.sp),
            maxLines = 1
        )
        if (model.showProgress) {
            Spacer(GlanceModifier.height(10.dp))
            LinearProgressIndicator(
                progress = model.progress,
                modifier = GlanceModifier.fillMaxWidth().height(5.dp).cornerRadius(3.dp),
                color = ColorProvider(model.accentColor),
                backgroundColor = ColorProvider(model.textColor.copy(alpha = 0.2f))
            )
        }
        Spacer(GlanceModifier.height(10.dp))
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically
        ) {
            WidgetControlIcon(R.drawable.ic_widget_prev, "Previous", model.textColor, "prev")
            Spacer(GlanceModifier.width(22.dp))
            WidgetPlayButton(model.isPlaying, model.accentColor)
            Spacer(GlanceModifier.width(22.dp))
            WidgetControlIcon(R.drawable.ic_widget_next, "Next", model.textColor, "next")
            Spacer(GlanceModifier.width(14.dp))
            WidgetControlIcon(
                R.drawable.ic_widget_fav,
                "Favorite",
                if (model.isFav) model.accentColor else model.textColor.copy(alpha = 0.5f),
                "fav"
            )
            if (model.showPlaybackModes) {
                WidgetControlIcon(R.drawable.ic_notif_shuffle, "Shuffle", if (model.shuffleEnabled) model.accentColor else model.textColor, "shuffle")
                WidgetControlIcon(if (model.repeatMode == 2) R.drawable.ic_notif_repeat_one else R.drawable.ic_notif_repeat, "Repeat", if (model.repeatMode > 0) model.accentColor else model.textColor, "repeat")
            }
            WidgetRefreshButton(model.textColor)
        }
    }
}

// 4. Premium Anime-Style Widget
class AnimeStyleWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val fallback = WidgetStateStore.decodeWidgetBitmap(context, null)
        provideContent {
            val prefs = currentState<Preferences>()
            val artPath = prefs[WidgetStateStore.KEY_ART_CACHE_PATH]
            val rev = prefs[WidgetStateStore.KEY_REVISION] ?: 0L
            val decoded = remember(artPath, rev) {
                if (artPath != null) WidgetStateStore.decodeWidgetBitmap(context, artPath) else fallback
            }
            AnimeWidgetContent(readWidgetUiModel(), decoded)
        }
    }
}

@Composable
private fun AnimeWidgetContent(model: WidgetUiModel, art: Bitmap?) {
    val corner = if (model.rounded) model.cornerRadiusDp.dp else 4.dp
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(corner)
            .background(model.bgColor.copy(alpha = model.backgroundOpacity))
            .clickable(actionStartActivity<MainActivity>())
            .padding(14.dp)
    ) {
        Row(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (model.showArt && art != null) {
                Box(
                    modifier = GlanceModifier
                        .size(78.dp)
                        .cornerRadius(39.dp)
                        .background(model.accentColor.copy(alpha = 0.5f))
                        .padding(3.dp)
                ) {
                    Image(
                        provider = ImageProvider(art),
                        contentDescription = model.title,
                        contentScale = ContentScale.Crop,
                        modifier = GlanceModifier.fillMaxSize().cornerRadius(36.dp)
                    )
                }
                Spacer(GlanceModifier.width(14.dp))
            }
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "LUMINA • NOW PLAYING",
                    style = TextStyle(color = ColorProvider(model.accentColor), fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
                Spacer(GlanceModifier.height(2.dp))
                Text(
                    text = model.title,
                    style = TextStyle(color = ColorProvider(Color.White), fontSize = 15.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
                if (model.showArtist) Text(
                    text = model.artist,
                    style = TextStyle(color = ColorProvider(model.textColor.copy(alpha = 0.76f)), fontSize = 12.sp),
                    maxLines = 1
                )
                if (model.showProgress) {
                    Spacer(GlanceModifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = model.progress,
                        modifier = GlanceModifier.fillMaxWidth().height(4.dp).cornerRadius(2.dp),
                        color = ColorProvider(model.accentColor),
                        backgroundColor = ColorProvider(Color.White.copy(alpha = 0.2f))
                    )
                }
                Spacer(GlanceModifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    WidgetControlIcon(R.drawable.ic_widget_prev, "Previous", Color.White, "prev")
                    Spacer(GlanceModifier.width(12.dp))
                    WidgetPlayButton(model.isPlaying, model.accentColor)
                    Spacer(GlanceModifier.width(12.dp))
                    WidgetControlIcon(R.drawable.ic_widget_next, "Next", Color.White, "next")
                    if (model.showPlaybackModes) {
                        WidgetControlIcon(R.drawable.ic_notif_shuffle, "Shuffle", if (model.shuffleEnabled) model.accentColor else Color.White, "shuffle")
                        WidgetControlIcon(if (model.repeatMode == 2) R.drawable.ic_notif_repeat_one else R.drawable.ic_notif_repeat, "Repeat", if (model.repeatMode > 0) model.accentColor else Color.White, "repeat")
                    }
                    WidgetRefreshButton(Color.White)
                }
            }
        }
    }
}

@Composable
private fun WidgetRefreshButton(tint: Color) {
    Text(
        text = "↻",
        style = TextStyle(color = ColorProvider(tint), fontSize = 20.sp, fontWeight = FontWeight.Bold),
        modifier = GlanceModifier.clickable(
            actionRunCallback<WidgetPlaybackActionCallback>(actionParametersOf(KEY_CMD to "refresh"))
        ).padding(horizontal = 4.dp)
    )
}

@Composable
private fun WidgetControlIcon(resId: Int, desc: String, tint: Color, cmd: String) {
    Image(
        provider = ImageProvider(resId),
        contentDescription = desc,
        colorFilter = ColorFilter.tint(ColorProvider(tint)),
        modifier = GlanceModifier
            .size(34.dp)
            .cornerRadius(17.dp)
            .clickable(actionRunCallback<WidgetPlaybackActionCallback>(actionParametersOf(KEY_CMD to cmd)))
            .padding(6.dp)
    )
}

@Composable
private fun WidgetPlayButton(isPlaying: Boolean, accentColor: Color) {
    Box(
        modifier = GlanceModifier
            .size(40.dp)
            .cornerRadius(20.dp)
            .background(accentColor)
            .clickable(actionRunCallback<WidgetPlaybackActionCallback>(actionParametersOf(KEY_CMD to "play_pause"))),
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play),
            contentDescription = if (isPlaying) "Pause" else "Play",
            colorFilter = ColorFilter.tint(ColorProvider(Color(0xFF0E081A))),
            modifier = GlanceModifier.size(22.dp)
        )
    }
}

class SmallPlayerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SmallPlayerWidget()
}

class MediumGlassWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MediumGlassWidget()
}

class LargeArtworkWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LargeArtworkWidget()
}

class AnimeStyleWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AnimeStyleWidget()
}
