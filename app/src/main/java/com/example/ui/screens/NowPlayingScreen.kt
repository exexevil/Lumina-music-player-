package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.VisualizerFrame
import com.example.model.AudioSettings
import com.example.model.LyricsData
import com.example.model.PlayerSnapshot
import com.example.model.RepeatModeState
import com.example.model.VisualizerSettings
import com.example.model.VisualizerStyle
import com.example.ui.components.ArtworkImage
import com.example.ui.components.AudioVisualizerCanvas
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassPillChip
import com.example.ui.components.formatDurationMs
import com.example.ui.components.rememberLiquidPressScale
import com.example.ui.theme.LocalLuminaTheme
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin

private enum class CenterStageMode(val label: String) {
    ARTWORK("Cover"),
    VISUALIZER("Visualizer"),
    LYRICS("Lyrics")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    snapshot: PlayerSnapshot,
    isFavorite: Boolean,
    lyrics: LyricsData?,
    visualizerFrame: VisualizerFrame,
    visualizerSettings: VisualizerSettings,
    hasVisualizerPermission: Boolean,
    audioSettings: AudioSettings,
    onBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetSleepTimer: (Int) -> Unit,
    onUpdateAudioSettings: (AudioSettings) -> Unit,
    onSelectVisualizerStyle: (VisualizerStyle) -> Unit,
    onRequestVisualizerPermission: () -> Unit,
    onAttachLrcUri: (Uri) -> Unit,
    onJumpToQueueIndex: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onVisualizerVisibilityChanged: (Boolean) -> Unit,
    playerTranslationY: State<Float>? = null,
    onPullDownDrag: ((dragY: Float, velocityY: Float, finished: Boolean, cancelled: Boolean) -> Unit)? = null
) {
    val tokens = LocalLuminaTheme.current
    val pullDownDragCallback = rememberUpdatedState(onPullDownDrag)
    val song = snapshot.currentSong
    var stageMode by remember { mutableStateOf(CenterStageMode.ARTWORK) }
    var stageDragX by remember { mutableFloatStateOf(0f) }
    var stageDragY by remember { mutableFloatStateOf(0f) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }
    var showSleepSheet by remember { mutableStateOf(false) }
    var showEqSheet by remember { mutableStateOf(false) }

    val lrcPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onAttachLrcUri(uri)
    }

    DisposableEffect(stageMode) {
        val active = stageMode == CenterStageMode.VISUALIZER ||
            (stageMode == CenterStageMode.ARTWORK && visualizerSettings.showOnNowPlaying)
        onVisualizerVisibilityChanged(active)
        onDispose {
            if (active) onVisualizerVisibilityChanged(false)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { translationY = playerTranslationY?.value ?: 0f }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Keep the scrollable content clear of the fixed drag handle.
            Spacer(Modifier.height(22.dp))

            // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            GlassIconButton(
                icon = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Minimize player",
                onClick = onBack,
                modifier = Modifier.testTag("now_playing_back")
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f).padding(horizontal = 8.dp)) {
                Text("NOW PLAYING", style = MaterialTheme.typography.labelSmall, color = tokens.accent)
                Text(
                    text = song?.album ?: "Offline Library",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            GlassIconButton(
                icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = "Toggle favorite",
                onClick = onToggleFavorite,
                tint = if (isFavorite) tokens.secondaryAccent else tokens.textPrimary,
                highlighted = isFavorite,
                modifier = Modifier.testTag("now_playing_fav")
            )
        }

        Spacer(Modifier.height(14.dp))

        // Stage Mode Switcher (Cover / Visualizer / Lyrics)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CenterStageMode.entries.forEach { mode ->
                GlassPillChip(
                    label = mode.label,
                    selected = stageMode == mode,
                    onClick = { stageMode = mode }
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        // Center Stage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .aspectRatio(1f)
                .then(
                    if (stageMode == CenterStageMode.LYRICS) Modifier
                    else Modifier.pointerInput(snapshot.currentSong?.id, stageMode) {
                        var dragX = 0f
                        var dragY = 0f
                        val threshold = 72.dp.toPx()
                        detectDragGestures(
                            onDragStart = { dragX = 0f; dragY = 0f; stageDragX = 0f; stageDragY = 0f },
                            onDragEnd = {
                                if (abs(dragX) >= threshold && abs(dragX) > abs(dragY) * 1.2f) {
                                    if (dragX < 0f) onNext() else onPrevious()
                                }
                                stageDragX = 0f
                                stageDragY = 0f
                            },
                            onDragCancel = { stageDragX = 0f; stageDragY = 0f }
                        ) { change, amount ->
                            dragX += amount.x
                            dragY += amount.y
                            stageDragX = dragX
                            stageDragY = dragY
                            change.consume()
                        }
                    }
                )
                .graphicsLayer {
                    translationX = stageDragX * 0.16f
                    translationY = stageDragY * 0.18f
                    val horizontalProgress = (abs(stageDragX) / size.width.coerceAtLeast(1f)).coerceIn(0f, 1f)
                    scaleX = 1f - horizontalProgress * 0.035f
                    scaleY = 1f - (stageDragY.coerceAtLeast(0f) / size.height.coerceAtLeast(1f)).coerceIn(0f, 1f) * 0.08f
                },
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = stageMode,
                transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(240)) },
                label = "player_stage"
            ) { mode ->
                when (mode) {
                    CenterStageMode.ARTWORK -> {
                        val pulseScale by animateFloatAsState(
                            targetValue = if (snapshot.isPlaying && !tokens.config.reducedAnimations) {
                                1f + (visualizerFrame.bassEnergy * 0.045f)
                            } else 1f,
                            label = "art_pulse"
                        )
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            // Subtle anime glow ring behind artwork
                            Box(
                                modifier = Modifier
                                    .fillMaxSize(0.88f)
                                    .scale(pulseScale)
                                    .shadow(
                                        elevation = (20 * tokens.config.glowIntensity).dp,
                                        shape = RoundedCornerShape(30.dp),
                                        ambientColor = tokens.glowColor,
                                        spotColor = tokens.glowColor
                                    )
                                    .border(
                                        width = 1.5.dp,
                                        brush = Brush.linearGradient(
                                            listOf(tokens.accent.copy(alpha = 0.7f), tokens.secondaryAccent.copy(alpha = 0.6f))
                                        ),
                                        shape = RoundedCornerShape(30.dp)
                                    )
                            ) {
                                ArtworkImage(
                                    artworkUri = song?.artworkUri,
                                    contentDescription = song?.title ?: "Album Art",
                                    modifier = Modifier.fillMaxSize(),
                                    cornerRadius = 30.dp
                                )
                            }
                        }
                    }

                    CenterStageMode.VISUALIZER -> {
                        GlassCard(
                            modifier = Modifier.fillMaxSize(),
                            cornerRadius = 28.dp,
                            highlightAccent = true,
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                if (!hasVisualizerPermission) {
                                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(16.dp)) {
                                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(44.dp))
                                            Spacer(Modifier.height(8.dp))
                                            Text("Microphone / Audio Session Permission", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                "Android's Visualizer API requires RECORD_AUDIO permission to sample live ExoPlayer output.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = tokens.textSecondary,
                                                textAlign = TextAlign.Center
                                            )
                                            Spacer(Modifier.height(12.dp))
                                            Button(onClick = onRequestVisualizerPermission) {
                                                Text("Enable Visualizer")
                                            }
                                        }
                                    }
                                } else {
                                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                        AudioVisualizerCanvas(
                                            frame = visualizerFrame,
                                            style = visualizerSettings.style
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(VisualizerStyle.entries) { style ->
                                        GlassPillChip(
                                            label = style.label,
                                            selected = visualizerSettings.style == style,
                                            onClick = { onSelectVisualizerStyle(style) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    CenterStageMode.LYRICS -> {
                        LyricsPanelCard(
                            lyrics = lyrics,
                            positionMs = snapshot.positionMs,
                            onSeekTo = onSeekTo,
                            onPickLrcFile = { lrcPicker.launch(arrayOf("*/*")) }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // Song Info & Live Mini Waveform Strip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = song?.title ?: "Select a Track",
                style = MaterialTheme.typography.headlineMedium,
                color = tokens.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = song?.artist ?: "Offline Library",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textSecondary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (snapshot.sleepTimerRemainingMs > 0L) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Sleep Timer: ${formatDurationMs(snapshot.sleepTimerRemainingMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.secondaryAccent
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Interactive Waveform + Scrubber
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
        ) {
            val duration = snapshot.durationMs.coerceAtLeast(1L)
            var isDragging by remember { mutableStateOf(false) }
            var dragFraction by remember { mutableFloatStateOf(0f) }
            val currentFraction = if (isDragging) dragFraction else (snapshot.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)

            WaveformProgressVisual(
                progress = currentFraction,
                seed = song?.id ?: 1L,
                liveFrame = visualizerFrame,
                isPlaying = snapshot.isPlaying,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
            )

            Slider(
                value = currentFraction,
                onValueChange = { frac ->
                    isDragging = true
                    dragFraction = frac
                },
                onValueChangeFinished = {
                    isDragging = false
                    onSeekTo((dragFraction * duration).toLong())
                },
                colors = SliderDefaults.colors(
                    thumbColor = tokens.accent,
                    activeTrackColor = tokens.accent,
                    inactiveTrackColor = tokens.glassBorderColor.copy(alpha = 0.35f)
                ),
                modifier = Modifier.testTag("now_playing_seekbar")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatDurationMs(if (isDragging) (dragFraction * duration).toLong() else snapshot.positionMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.textSecondary
                )
                Text(
                    text = formatDurationMs(snapshot.durationMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.textSecondary
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Primary Transport Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggleShuffle,
                modifier = Modifier.testTag("player_shuffle")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = "Shuffle",
                    tint = if (snapshot.shuffleEnabled) tokens.accent else tokens.textSecondary
                )
            }
            GlassIconButton(
                icon = Icons.Rounded.SkipPrevious,
                contentDescription = "Previous",
                onClick = onPrevious,
                size = 54.dp,
                modifier = Modifier.testTag("player_previous")
            )
            val playInteraction = remember { MutableInteractionSource() }
            val playPressScale = rememberLiquidPressScale(playInteraction, pressedScale = 0.90f)
            Surface(
                shape = CircleShape,
                color = tokens.accent,
                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.52f)),
                shadowElevation = (14 * tokens.config.glowIntensity).dp,
                modifier = Modifier
                    .size(72.dp)
                    .graphicsLayer {
                        scaleX = playPressScale
                        scaleY = playPressScale
                    }
                    .testTag("player_play_pause")
                    .clip(CircleShape)
                    .clickable(interactionSource = playInteraction, indication = null, onClick = onTogglePlayPause)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (snapshot.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (snapshot.isPlaying) "Pause" else "Play",
                        tint = tokens.onAccent,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
            GlassIconButton(
                icon = Icons.Rounded.SkipNext,
                contentDescription = "Next",
                onClick = onNext,
                size = 54.dp,
                modifier = Modifier.testTag("player_next")
            )
            IconButton(
                onClick = onCycleRepeat,
                modifier = Modifier.testTag("player_repeat")
            ) {
                Icon(
                    imageVector = if (snapshot.repeatMode == RepeatModeState.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = "Repeat mode",
                    tint = if (snapshot.repeatMode != RepeatModeState.OFF) tokens.accent else tokens.textSecondary
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        // Glass Utility Bar (Speed, Timer, EQ, Queue, Lyrics)
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            cornerRadius = 22.dp,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { showSpeedSheet = true }) {
                    Icon(Icons.Rounded.Speed, contentDescription = "Playback speed", tint = tokens.textPrimary)
                }
                IconButton(onClick = { showSleepSheet = true }) {
                    Icon(
                        Icons.Rounded.Timer,
                        contentDescription = "Sleep timer",
                        tint = if (snapshot.sleepTimerRemainingMs > 0L) tokens.accent else tokens.textPrimary
                    )
                }
                IconButton(onClick = { showEqSheet = true }) {
                    Icon(Icons.Rounded.Equalizer, contentDescription = "Equalizer", tint = tokens.textPrimary)
                }
                IconButton(onClick = {
                    stageMode = if (stageMode == CenterStageMode.LYRICS) CenterStageMode.ARTWORK else CenterStageMode.LYRICS
                }) {
                    Icon(
                        Icons.Rounded.Lyrics,
                        contentDescription = "Lyrics",
                        tint = if (stageMode == CenterStageMode.LYRICS) tokens.accent else tokens.textPrimary
                    )
                }
                IconButton(
                    onClick = { showQueueSheet = true },
                    modifier = Modifier.testTag("player_queue_btn")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = "Playback queue", tint = tokens.textPrimary)
                }
            }
        }
        }

        // Fixed top handle remains available even when lyrics/content is scrolled.
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .height(22.dp)
                .pointerInput(Unit) {
                    var dragY = 0f
                    val velocityTracker = VelocityTracker()
                    detectDragGestures(
                        onDragStart = {
                            dragY = 0f
                            velocityTracker.resetTracking()
                        },
                        onDragEnd = {
                            pullDownDragCallback.value?.invoke(dragY, velocityTracker.calculateVelocity().y, true, false)
                        },
                        onDragCancel = {
                            pullDownDragCallback.value?.invoke(dragY, 0f, true, true)
                        }
                    ) { change, amount ->
                        dragY += amount.y
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        pullDownDragCallback.value?.invoke(dragY, 0f, false, false)
                        change.consume()
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(38.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(tokens.textSecondary.copy(alpha = 0.34f))
            )
        }
    }

    if (showQueueSheet) {
        ModalBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            containerColor = if (tokens.isDark) tokens.bgMid.copy(alpha = 0.95f) else Color(0xFAFFFFFF),
            contentColor = tokens.textPrimary,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Text("Up Next (${snapshot.queue.size})", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                LazyColumn(
                    modifier = Modifier.height(380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(snapshot.queue.size, key = { "${snapshot.queue[it].id}_$it" }) { idx ->
                        val item = snapshot.queue[idx]
                        val active = idx == snapshot.currentIndex
                        GlassCard(
                            cornerRadius = 14.dp,
                            highlightAccent = active,
                            onClick = { onJumpToQueueIndex(idx) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                ArtworkImage(item.artworkUri, item.title, modifier = Modifier.size(42.dp), cornerRadius = 10.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (active) tokens.accent else tokens.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(item.artist, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary, maxLines = 1)
                                }
                                IconButton(enabled = idx > 0, onClick = { onMoveQueueItem(idx, idx - 1) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(16.dp))
                                }
                                IconButton(enabled = idx < snapshot.queue.lastIndex, onClick = { onMoveQueueItem(idx, idx + 1) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = { onRemoveQueueItem(idx) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    if (showSpeedSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSpeedSheet = false },
            containerColor = if (tokens.isDark) tokens.bgMid.copy(alpha = 0.95f) else Color(0xFAFFFFFF),
            contentColor = tokens.textPrimary,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Playback Speed (${String.format(Locale.US, "%.2fx", snapshot.playbackSpeed)})", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                        GlassPillChip(
                            label = "${spd}x",
                            selected = abs(snapshot.playbackSpeed - spd) < 0.05f,
                            onClick = { onSetSpeed(spd) }
                        )
                    }
                }
                Slider(
                    value = snapshot.playbackSpeed,
                    onValueChange = onSetSpeed,
                    valueRange = 0.5f..2.0f
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showSleepSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSleepSheet = false },
            containerColor = if (tokens.isDark) tokens.bgMid.copy(alpha = 0.95f) else Color(0xFAFFFFFF),
            contentColor = tokens.textPrimary,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Sleep Timer", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Off", 15 to "15m", 30 to "30m", 45 to "45m", 60 to "60m").forEach { (mins, label) ->
                        GlassPillChip(
                            label = label,
                            selected = (mins == 0 && snapshot.sleepTimerRemainingMs == 0L),
                            onClick = {
                                onSetSleepTimer(mins)
                                showSleepSheet = false
                            }
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showEqSheet) {
        val eqPresets = listOf("Normal", "Bass", "Dance", "Jazz", "Pop", "Rock")
        ModalBottomSheet(
            onDismissRequest = { showEqSheet = false },
            containerColor = if (tokens.isDark) tokens.bgMid.copy(alpha = 0.95f) else Color(0xFAFFFFFF),
            contentColor = tokens.textPrimary,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Equalizer & Bass Boost", style = MaterialTheme.typography.titleLarge)
                Text("Bass Boost (${audioSettings.bassBoostStrength / 10}%)", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = audioSettings.bassBoostStrength.toFloat(),
                    onValueChange = { v -> onUpdateAudioSettings(audioSettings.copy(bassBoostStrength = v.toInt())) },
                    valueRange = 0f..1000f
                )
                Text("EQ Preset", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(eqPresets.size) { idx ->
                        GlassPillChip(
                            label = eqPresets[idx],
                            selected = audioSettings.eqPresetIndex == idx,
                            onClick = { onUpdateAudioSettings(audioSettings.copy(eqPresetIndex = idx)) }
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun WaveformProgressVisual(
    progress: Float,
    seed: Long,
    liveFrame: VisualizerFrame,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLuminaTheme.current
    val barCount = 46
    val staticHeights = remember(seed) {
        List(barCount) { idx ->
            val phase = (idx * 0.45f) + ((seed % 17).toFloat() * 0.3f)
            (0.28f + 0.62f * abs(sin(phase))).coerceIn(0.2f, 0.95f)
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val slot = w / barCount
        val barW = (slot * 0.52f).coerceAtLeast(2.dp.toPx())
        val gap = (slot - barW) / 2f
        val activeCutoff = (progress * barCount).toInt()

        for (i in 0 until barCount) {
            val liveMod = if (isPlaying && liveFrame.isLiveAudio) {
                (liveFrame.bands[i % liveFrame.bands.size] * 0.45f)
            } else 0f
            val frac = (staticHeights[i] + liveMod).coerceIn(0.18f, 1f)
            val barH = h * frac
            val top = (h - barH) / 2f
            val isActive = i <= activeCutoff
            drawRoundRect(
                color = if (isActive) tokens.accent else tokens.textSecondary.copy(alpha = 0.28f),
                topLeft = Offset(i * slot + gap, top),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

@Composable
private fun LyricsPanelCard(
    lyrics: LyricsData?,
    positionMs: Long,
    onSeekTo: (Long) -> Unit,
    onPickLrcFile: () -> Unit
) {
    val tokens = LocalLuminaTheme.current
    val listState = rememberLazyListState()

    val activeIndex = remember(lyrics, positionMs) {
        if (lyrics == null || !lyrics.isSynced) -1
        else lyrics.lines.indexOfLast { it.timestampMs <= positionMs + 150L }
    }

    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0) {
            listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
        }
    }

    GlassCard(
        modifier = Modifier.fillMaxSize(),
        cornerRadius = 28.dp,
        highlightAccent = true,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = lyrics?.sourceLabel ?: "Lyrics",
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.accent
                )
                TextButton(onClick = onPickLrcFile) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Load .LRC")
                }
            }

            if (lyrics == null || lyrics.lines.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(16.dp)) {
                        Icon(Icons.Rounded.Lyrics, contentDescription = null, tint = tokens.textSecondary, modifier = Modifier.size(40.dp))
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "No Lyrics Found",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Place a matching .lrc file next to this song, embed USLT/LYRICS tags, or tap Load .LRC above.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 24.dp)
                ) {
                    items(lyrics.lines.size) { idx ->
                        val line = lyrics.lines[idx]
                        val isCurrent = lyrics.isSynced && idx == activeIndex
                        Text(
                            text = line.text,
                            style = if (isCurrent) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                            color = when {
                                isCurrent -> tokens.textPrimary
                                lyrics.isSynced && idx < activeIndex -> tokens.textSecondary.copy(alpha = 0.55f)
                                else -> tokens.textSecondary.copy(alpha = 0.8f)
                            },
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = lyrics.isSynced && line.timestampMs >= 0L) {
                                    onSeekTo(line.timestampMs)
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
