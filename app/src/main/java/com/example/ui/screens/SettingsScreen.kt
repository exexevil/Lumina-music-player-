package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.storage.StoragePermissionState
import com.example.model.AudioSettings
import com.example.model.LibrarySettings
import com.example.model.VisualizerSettings
import com.example.model.VisualizerStyle
import com.example.model.WidgetSettings
import com.example.theme.ThemeConfig
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPillChip
import com.example.ui.theme.LocalLuminaTheme
import java.util.Locale

@Composable
fun SettingsScreen(
    themeConfig: ThemeConfig,
    audioSettings: AudioSettings,
    visualizerSettings: VisualizerSettings,
    librarySettings: LibrarySettings,
    widgetSettings: WidgetSettings,
    permissions: StoragePermissionState,
    songCount: Int,
    onOpenThemeStudio: () -> Unit,
    onOpenVisualizer: () -> Unit,
    onOpenFiles: () -> Unit,
    onUpdateThemeConfig: (ThemeConfig) -> Unit,
    onUpdateAudioSettings: (AudioSettings) -> Unit,
    onUpdateVisualizerSettings: (VisualizerSettings) -> Unit,
    onUpdateLibrarySettings: (LibrarySettings) -> Unit,
    onUpdateWidgetSettings: (WidgetSettings) -> Unit,
    onRequestAudioPermission: () -> Unit,
    onRequestAllFilesAccess: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRequestVisualizerPermission: () -> Unit,
    onRescanLibrary: () -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    bottomContentPadding: Dp
) {
    val tokens = LocalLuminaTheme.current

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) onExportBackup(uri) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onImportBackup(uri) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "settings_title") {
            Column {
                Text("Settings", style = MaterialTheme.typography.headlineLarge, color = tokens.textPrimary)
                Text("Personalize sound, glass themes, storage, and widgets", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
            }
        }

        // Theme Studio Banner Card
        item(key = "settings_theme_studio") {
            GlassCard(
                cornerRadius = 24.dp,
                highlightAccent = true,
                onClick = onOpenThemeStudio,
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier.testTag("open_theme_studio_card")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(34.dp))
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Theme Studio", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Active: ${themeConfig.preset.displayName} • 10 presets & custom glass",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                    }
                    Icon(Icons.Rounded.ColorLens, contentDescription = null, tint = tokens.secondaryAccent)
                }
            }
        }

        // Storage & Permissions
        item(key = "settings_permissions") {
            SettingsGroupCard(icon = Icons.Rounded.Storage, title = "Storage & Permissions") {
                PermissionRow("Audio Library Read", permissions.hasAudioRead, onRequestAudioPermission)
                PermissionRow("All Files Access (File Manager)", permissions.hasAllFilesAccess, onRequestAllFilesAccess)
                PermissionRow("Media Notification Controls", permissions.hasNotifications, onRequestNotificationPermission)
                PermissionRow("Live Audio Visualizer", permissions.hasVisualizerAudio, onRequestVisualizerPermission)
                OutlinedButton(onClick = onOpenFiles, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Open File Manager")
                }
            }
        }

        // Audio & Playback Settings
        item(key = "settings_audio") {
            SettingsGroupCard(icon = Icons.Rounded.Equalizer, title = "Audio & Playback Engine") {
                ToggleRow(
                    "Pause on Headphone Disconnect",
                    "Automatically pause when wired/BT audio disconnects",
                    audioSettings.pauseOnHeadphoneDisconnect
                ) { onUpdateAudioSettings(audioSettings.copy(pauseOnHeadphoneDisconnect = it)) }

                ToggleRow(
                    "Gapless Playback",
                    "Seamless Media3 ExoPlayer track transitions",
                    audioSettings.gaplessPlayback
                ) { onUpdateAudioSettings(audioSettings.copy(gaplessPlayback = it)) }

                Text("Playback Speed (${String.format(Locale.US, "%.2fx", audioSettings.playbackSpeed)})", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = audioSettings.playbackSpeed,
                    onValueChange = { onUpdateAudioSettings(audioSettings.copy(playbackSpeed = it)) },
                    valueRange = 0.5f..2.0f
                )

                Text("Bass Boost (${audioSettings.bassBoostStrength / 10}%)", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = audioSettings.bassBoostStrength.toFloat(),
                    onValueChange = { onUpdateAudioSettings(audioSettings.copy(bassBoostStrength = it.toInt())) },
                    valueRange = 0f..1000f
                )
            }
        }

        // Visualizer Settings
        item(key = "settings_visualizer") {
            SettingsGroupCard(icon = Icons.Rounded.Speed, title = "Visualizer & Animations") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(VisualizerStyle.entries) { style ->
                        GlassPillChip(
                            label = style.label,
                            selected = visualizerSettings.style == style,
                            onClick = { onUpdateVisualizerSettings(visualizerSettings.copy(style = style)) }
                        )
                    }
                }
                ToggleRow(
                    "High-Efficiency Visualizer",
                    "Lower FFT refresh rate to conserve battery",
                    visualizerSettings.highEfficiencyMode
                ) { onUpdateVisualizerSettings(visualizerSettings.copy(highEfficiencyMode = it)) }

                ToggleRow(
                    "Reduced Animation Mode",
                    "Disable ambient orb drift & pulsing effects",
                    themeConfig.reducedAnimations
                ) { onUpdateThemeConfig(themeConfig.copy(reducedAnimations = it)) }

                OutlinedButton(onClick = onOpenVisualizer, modifier = Modifier.fillMaxWidth()) {
                    Text("Launch Full-Screen Visualizer")
                }
            }
        }

        // Library Scanning Settings
        item(key = "settings_library") {
            SettingsGroupCard(icon = Icons.Rounded.LibraryMusic, title = "Library & Scanning ($songCount tracks)") {
                ToggleRow(
                    "Auto-Scan on Launch",
                    "Keep library synced incrementally via ContentObserver",
                    librarySettings.autoScanOnLaunch
                ) { onUpdateLibrarySettings(librarySettings.copy(autoScanOnLaunch = it)) }

                ToggleRow(
                    "Exclude Short Audio Clips",
                    "Ignore audio shorter than ${librarySettings.minDurationSec}s",
                    librarySettings.excludeShortRecordings
                ) { onUpdateLibrarySettings(librarySettings.copy(excludeShortRecordings = it)) }

                Button(
                    onClick = onRescanLibrary,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.accent,
                        contentColor = if (tokens.isDark) Color(0xFF0E081A) else Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Rescan Local Music Now")
                }
            }
        }

        // Widget Customization
        item(key = "settings_widgets") {
            SettingsGroupCard(icon = Icons.Rounded.Widgets, title = "Home Screen Widgets") {
                ToggleRow(
                    "Show Album Artwork",
                    "Display downsampled cover art inside widgets",
                    widgetSettings.showArtwork
                ) { onUpdateWidgetSettings(widgetSettings.copy(showArtwork = it)) }
                ToggleRow(
                    "Show Playback Progress",
                    "Include live progress bar and timestamps",
                    widgetSettings.showProgress
                ) { onUpdateWidgetSettings(widgetSettings.copy(showProgress = it)) }
                ToggleRow(
                    "Match Selected Theme",
                    "Style widgets with active Theme Studio colors",
                    widgetSettings.matchAppTheme
                ) { onUpdateWidgetSettings(widgetSettings.copy(matchAppTheme = it)) }
                Text(
                    "4 widgets ready in your launcher widget picker: Small Player, Medium Glass, Large Artwork, and Anime Neon.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
        }

        // Backup & Restore
        item(key = "settings_backup") {
            SettingsGroupCard(icon = Icons.Rounded.Backup, title = "Backup & Restore") {
                Text(
                    "Export or restore your Theme Studio settings, Home layout, favorites, and custom playlists.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { exportLauncher.launch("lumina_backup.json") },
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.accent),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export")
                    }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Restore")
                    }
                }
            }
        }

        // About
        item(key = "settings_about") {
            SettingsGroupCard(icon = Icons.Rounded.Info, title = "About Lumina") {
                Text("Lumina Offline Music Player • v1.0", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Powered by AndroidX Media3 ExoPlayer, MediaSessionService, Room Database, DataStore, Jetpack Glance Widgets, and Android Audio Visualizer.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
        }
    }
}

@Composable
private fun SettingsGroupCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    val tokens = LocalLuminaTheme.current
    GlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            content()
        }
    }
}

@Composable
private fun PermissionRow(
    label: String,
    granted: Boolean,
    onAction: () -> Unit
) {
    val statusColor = if (granted) Color(0xFF3EF2B6) else Color(0xFFFF7597)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Surface(
                shape = RoundedCornerShape(50),
                color = statusColor.copy(alpha = 0.14f)
            ) {
                Text(
                    text = if (granted) "Granted" else "Not Granted",
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
        if (!granted) {
            OutlinedButton(onClick = onAction) { Text("Allow") }
        }
    }
}
