package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.VisualizerFrame
import com.example.model.PlayerSnapshot
import com.example.model.VisualizerSettings
import com.example.model.VisualizerStyle
import com.example.ui.components.ArtworkImage
import com.example.ui.components.AudioVisualizerCanvas
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassPillChip
import com.example.ui.theme.LocalLuminaTheme
import java.util.Locale

@Composable
fun VisualizerScreen(
    snapshot: PlayerSnapshot,
    frame: VisualizerFrame,
    settings: VisualizerSettings,
    hasPermission: Boolean,
    onBack: () -> Unit,
    onRequestPermission: () -> Unit,
    onUpdateSettings: (VisualizerSettings) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onVisibilityChanged: (Boolean) -> Unit
) {
    val tokens = LocalLuminaTheme.current

    DisposableEffect(Unit) {
        onVisibilityChanged(true)
        onDispose { onVisibilityChanged(false) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            GlassIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("AUDIO VISUALIZER", style = MaterialTheme.typography.labelSmall, color = tokens.accent)
                Text(settings.style.label, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.size(48.dp))
        }

        Spacer(Modifier.height(14.dp))

        // Style Picker
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(VisualizerStyle.entries) { style ->
                GlassPillChip(
                    label = style.label,
                    selected = settings.style == style,
                    onClick = { onUpdateSettings(settings.copy(style = style)) }
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Live Visualizer Canvas Card
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            cornerRadius = 28.dp,
            highlightAccent = true,
            contentPadding = PaddingValues(16.dp)
        ) {
            if (!hasPermission) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(20.dp)) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(56.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("Audio Visualizer Permission Needed", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Grant RECORD_AUDIO so Lumina can read real-time audio frequencies directly from ExoPlayer's audio session.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = onRequestPermission,
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.accent)
                        ) { Text("Grant Permission") }
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    AudioVisualizerCanvas(frame = frame, style = settings.style)
                    if (!snapshot.isPlaying) {
                        Surface(
                            color = tokens.glassCardColor,
                            shape = CircleShape,
                            modifier = Modifier.align(Alignment.Center)
                        ) {
                            Text(
                                text = "Play a song to drive live audio spectrum",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Sensitivity & Battery Saver Controls
        GlassCard(cornerRadius = 20.dp, contentPadding = PaddingValues(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Sensitivity (${String.format(Locale.US, "%.1fx", settings.sensitivity)})", style = MaterialTheme.typography.labelLarge)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Battery Saver", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = settings.highEfficiencyMode,
                            onCheckedChange = { onUpdateSettings(settings.copy(highEfficiencyMode = it)) }
                        )
                    }
                }
                Slider(
                    value = settings.sensitivity,
                    onValueChange = { onUpdateSettings(settings.copy(sensitivity = it)) },
                    valueRange = 0.4f..2.2f
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Compact Playback Bar
        GlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                ArtworkImage(snapshot.currentSong?.artworkUri, snapshot.currentSong?.title, modifier = Modifier.size(44.dp), cornerRadius = 12.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(snapshot.currentSong?.title ?: "No Track Playing", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(snapshot.currentSong?.artist ?: "Select a song", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary, maxLines = 1)
                }
                GlassIconButton(Icons.Rounded.SkipPrevious, "Previous", onPrevious, size = 40.dp)
                Spacer(Modifier.width(6.dp))
                Surface(shape = CircleShape, color = tokens.accent, modifier = Modifier.size(44.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        androidx.compose.material3.IconButton(onClick = onTogglePlayPause) {
                            Icon(
                                if (snapshot.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "Play/Pause",
                                tint = if (tokens.isDark) Color(0xFF0E081A) else Color.White
                            )
                        }
                    }
                }
                Spacer(Modifier.width(6.dp))
                GlassIconButton(Icons.Rounded.SkipNext, "Next", onNext, size = 40.dp)
            }
        }
    }
}
