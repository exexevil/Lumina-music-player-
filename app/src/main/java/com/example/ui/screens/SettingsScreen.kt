package com.example.ui.screens

import android.net.Uri
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.storage.StoragePermissionState
import com.example.model.AudioSettings
import com.example.model.LibrarySettings
import com.example.model.VisualizerSettings
import com.example.model.VisualizerStyle
import com.example.model.WidgetSettings
import com.example.theme.NavActiveIconStyle
import com.example.theme.NavBarBackgroundStyle
import com.example.theme.NavBarPosition
import com.example.theme.NavBarStyle
import com.example.theme.NavigationConfig
import com.example.theme.MiniPlayerSettings
import com.example.theme.ThemeConfig
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPillChip
import com.example.ui.components.TopTab
import com.example.ui.theme.LocalLuminaTheme
import java.util.Locale

@Composable
fun SettingsScreen(
    themeConfig: ThemeConfig,
    navigationConfig: NavigationConfig,
    audioSettings: AudioSettings,
    visualizerSettings: VisualizerSettings,
    librarySettings: LibrarySettings,
    widgetSettings: WidgetSettings,
    miniPlayerSettings: MiniPlayerSettings,
    permissions: StoragePermissionState,
    songCount: Int,
    isPlaybackActive: Boolean,
    onOpenThemeStudio: () -> Unit,
    onOpenVisualizer: () -> Unit,
    onOpenFiles: () -> Unit,
    onUpdateThemeConfig: (ThemeConfig) -> Unit,
    onUpdateNavigationConfig: (NavigationConfig) -> Unit,
    onResetNavigationConfig: () -> Unit,
    onUpdateAudioSettings: (AudioSettings) -> Unit,
    onUpdateVisualizerSettings: (VisualizerSettings) -> Unit,
    onUpdateLibrarySettings: (LibrarySettings) -> Unit,
    onUpdateWidgetSettings: (WidgetSettings) -> Unit,
    onUpdateMiniPlayerSettings: (MiniPlayerSettings) -> Unit,
    onResetMiniPlayerSettings: () -> Unit,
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
    var navExpanded by remember { mutableStateOf(true) }
    var navPreviewTab by remember { mutableStateOf(TopTab.SETTINGS) }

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
                Text("Personalize Liquid Glass themes, navigation, sound, and storage", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
            }
        }

        // Theme Store Banner Card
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
                        Text("Theme Store & Studio", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
                        Text(
                            "Active: ${themeConfig.preset.displayName} • 8 Liquid Glass themes",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                    }
                    Icon(Icons.Rounded.ColorLens, contentDescription = null, tint = tokens.secondaryAccent)
                }
            }
        }

        // Liquid Navigation Customization Section
        item(key = "settings_navigation_customization") {
            GlassCard(
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.testTag("settings_navigation_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Navigation, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Navigation Customization", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                                Text(
                                    "${navigationConfig.position.label} • ${navigationConfig.style.label} • Swipe preview",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                onClick = onResetNavigationConfig,
                                modifier = Modifier.testTag("reset_navigation_button")
                            ) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Reset")
                            }
                            IconButton(onClick = { navExpanded = !navExpanded }) {
                                Icon(
                                    imageVector = if (navExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (navExpanded) "Collapse navigation controls" else "Expand navigation controls",
                                    tint = tokens.textSecondary
                                )
                            }
                        }
                    }

                    // Live Interactive Swipeable Navigation Preview
                    LiquidGlassLivePreviewStage(
                        previewThemeConfig = themeConfig,
                        previewNavConfig = navigationConfig,
                        selectedTab = navPreviewTab,
                        onSelectTab = { navPreviewTab = it },
                        statusBadge = "LIVE NAV PREVIEW",
                        modifier = Modifier.testTag("navigation_live_preview")
                    )

                    AnimatedVisibility(visible = navExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            ToggleRow(
                                title = "Navigation Bar Visibility",
                                subtitle = "Show or hide the Liquid Glass navigation bar (quick switcher pill remains when hidden)",
                                checked = navigationConfig.isVisible
                            ) {
                                onUpdateNavigationConfig(navigationConfig.copy(isVisible = it))
                            }

                            Text("Position", style = MaterialTheme.typography.labelLarge, color = tokens.textPrimary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NavBarPosition.entries.forEach { pos ->
                                    GlassPillChip(
                                        label = pos.label,
                                        selected = navigationConfig.position == pos,
                                        onClick = { onUpdateNavigationConfig(navigationConfig.copy(position = pos)) }
                                    )
                                }
                            }

                            Text("Navigation Style", style = MaterialTheme.typography.labelLarge, color = tokens.textPrimary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NavBarStyle.entries.forEach { style ->
                                    GlassPillChip(
                                        label = style.label,
                                        selected = navigationConfig.style == style,
                                        onClick = { onUpdateNavigationConfig(navigationConfig.copy(style = style)) }
                                    )
                                }
                            }

                            Text("Navigation Bar Background", style = MaterialTheme.typography.labelLarge, color = tokens.textPrimary)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(NavBarBackgroundStyle.entries) { bgStyle ->
                                    GlassPillChip(
                                        label = bgStyle.label,
                                        selected = navigationConfig.backgroundStyle == bgStyle,
                                        onClick = { onUpdateNavigationConfig(navigationConfig.copy(backgroundStyle = bgStyle)) }
                                    )
                                }
                            }

                            Text("Active Icon Appearance", style = MaterialTheme.typography.labelLarge, color = tokens.textPrimary)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(NavActiveIconStyle.entries) { iconStyle ->
                                    GlassPillChip(
                                        label = iconStyle.label,
                                        selected = navigationConfig.activeIconStyle == iconStyle,
                                        onClick = { onUpdateNavigationConfig(navigationConfig.copy(activeIconStyle = iconStyle)) }
                                    )
                                }
                            }

                            StudioSlider(
                                label = "Bar Transparency",
                                valueText = "${(navigationConfig.transparency * 100).toInt()}%",
                                value = navigationConfig.transparency,
                                range = 0.12f..0.95f,
                                onValueChange = { onUpdateNavigationConfig(navigationConfig.copy(transparency = it)) }
                            )
                            StudioSlider(
                                label = "Glass Blur Intensity",
                                valueText = "${(navigationConfig.blurIntensity * 100).toInt()}%",
                                value = navigationConfig.blurIntensity,
                                range = 0f..1f,
                                onValueChange = { onUpdateNavigationConfig(navigationConfig.copy(blurIntensity = it)) }
                            )
                            StudioSlider(
                                label = "Corner Radius",
                                valueText = "${navigationConfig.cornerRadiusDp.toInt()} dp",
                                value = navigationConfig.cornerRadiusDp,
                                range = 0f..36f,
                                onValueChange = { onUpdateNavigationConfig(navigationConfig.copy(cornerRadiusDp = it)) }
                            )
                            StudioSlider(
                                label = "Navigation Bar Height",
                                valueText = "${navigationConfig.heightDp.toInt()} dp",
                                value = navigationConfig.heightDp,
                                range = 54f..86f,
                                onValueChange = { onUpdateNavigationConfig(navigationConfig.copy(heightDp = it)) }
                            )
                            StudioSlider(
                                label = "Indicator Size",
                                valueText = "${(navigationConfig.indicatorScale * 100).toInt()}%",
                                value = navigationConfig.indicatorScale,
                                range = 0.72f..1.18f,
                                onValueChange = { onUpdateNavigationConfig(navigationConfig.copy(indicatorScale = it)) }
                            )
                            StudioSlider(
                                label = "Indicator Animation Speed",
                                valueText = String.format(Locale.US, "%.2fx", navigationConfig.animationSpeed),
                                value = navigationConfig.animationSpeed,
                                range = 0.4f..2.0f,
                                onValueChange = { onUpdateNavigationConfig(navigationConfig.copy(animationSpeed = it)) }
                            )
                            StudioSlider(
                                label = "Glass Reflection Intensity",
                                valueText = "${(navigationConfig.reflectionIntensity * 100).toInt()}%",
                                value = navigationConfig.reflectionIntensity,
                                range = 0f..1f,
                                onValueChange = { onUpdateNavigationConfig(navigationConfig.copy(reflectionIntensity = it)) }
                            )
                            StudioSlider(
                                label = "Icon Size",
                                valueText = "${navigationConfig.iconSizeDp.toInt()} dp",
                                value = navigationConfig.iconSizeDp,
                                range = 18f..30f,
                                onValueChange = { onUpdateNavigationConfig(navigationConfig.copy(iconSizeDp = it)) }
                            )

                            OutlinedButton(
                                onClick = onResetNavigationConfig,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Reset Navigation to Default")
                            }
                        }
                    }
                }
            }
        }

        // Mini Player customization with a live, theme-aware preview.
        item(key = "settings_mini_player") {
            SettingsGroupCard(icon = Icons.Rounded.LibraryMusic, title = "Mini Player Customization") {
                val previewSurface = when (miniPlayerSettings.background) {
                    "TRANSPARENT" -> Color.Transparent
                    "SOLID" -> Color(miniPlayerSettings.customBackgroundArgb).copy(alpha = miniPlayerSettings.backgroundOpacity)
                    else -> if (themeConfig.isDarkMode) Color(0xFF20242E) else Color(0xFFF2F5FA)
                }
                Surface(
                    modifier = Modifier.fillMaxWidth().height(miniPlayerSettings.heightDp.dp),
                    shape = RoundedCornerShape(miniPlayerSettings.cornerRadiusDp.dp),
                    color = previewSurface
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(miniPlayerSettings.horizontalPaddingDp.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(miniPlayerSettings.artworkSizeDp.dp),
                            shape = if (miniPlayerSettings.artworkRounded) RoundedCornerShape(14.dp) else RoundedCornerShape(2.dp),
                            color = tokens.accent.copy(alpha = 0.22f)
                        ) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = tokens.accent) } }
                        Column(modifier = Modifier.weight(1f)) {
                            if (miniPlayerSettings.showTitle) Text("Midnight City", color = if (themeConfig.isDarkMode) Color.White else Color(0xFF0F172A), fontSize = miniPlayerSettings.titleSizeSp.sp, maxLines = 1)
                            if (miniPlayerSettings.showArtist) Text("M83", color = if (themeConfig.isDarkMode) Color(0xFFE2E8F0) else Color(0xFF334155), fontSize = miniPlayerSettings.artistSizeSp.sp, maxLines = 1)
                        }
                        if (miniPlayerSettings.showPlayPause) Text("▶", color = tokens.accent)
                        if (miniPlayerSettings.showNext) Text("»", color = tokens.textPrimary)
                    }
                }
                Text("Layout", style = MaterialTheme.typography.labelLarge, color = tokens.textPrimary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("COMPACT", "STANDARD", "EXPANDED", "FLOATING")) { value ->
                        GlassPillChip(
                            label = value.lowercase().replaceFirstChar { it.uppercase() },
                            selected = miniPlayerSettings.layout == value,
                            onClick = {
                                onUpdateMiniPlayerSettings(miniPlayerSettings.copy(layout = value))
                            }
                        )
                    }
                }
                Text("Background", style = MaterialTheme.typography.labelLarge, color = tokens.textPrimary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("GLASS", "TRANSPARENT", "SOLID", "GRADIENT", "DYNAMIC_ART")) { value ->
                        GlassPillChip(
                            label = value.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() },
                            selected = miniPlayerSettings.background == value,
                            onClick = {
                                onUpdateMiniPlayerSettings(miniPlayerSettings.copy(background = value))
                            }
                        )
                    }
                }
                Text("Custom Background Color", style = MaterialTheme.typography.labelLarge, color = tokens.textPrimary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(0xFF20242EL, 0xFF0F172AL, 0xFF1E3A8AL, 0xFF164E63L, 0xFF3B1D5AL, 0xFFF1F5F9L)) { argb ->
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(2.dp, if (miniPlayerSettings.customBackgroundArgb == argb) tokens.accent else tokens.glassBorderColor, CircleShape)
                                .clickable { onUpdateMiniPlayerSettings(miniPlayerSettings.copy(customBackgroundArgb = argb, background = "SOLID")) }
                        )
                    }
                }
                StudioSlider("Height", "${miniPlayerSettings.heightDp.toInt()} dp", miniPlayerSettings.heightDp, 64f..112f) {
                    onUpdateMiniPlayerSettings(miniPlayerSettings.copy(heightDp = it))
                }
                StudioSlider("Corner Radius", "${miniPlayerSettings.cornerRadiusDp.toInt()} dp", miniPlayerSettings.cornerRadiusDp, 8f..36f) {
                    onUpdateMiniPlayerSettings(miniPlayerSettings.copy(cornerRadiusDp = it))
                }
                StudioSlider("Artwork Size", "${miniPlayerSettings.artworkSizeDp.toInt()} dp", miniPlayerSettings.artworkSizeDp, 28f..64f) {
                    onUpdateMiniPlayerSettings(miniPlayerSettings.copy(artworkSizeDp = it))
                }
                StudioSlider("Internal Padding", "${miniPlayerSettings.horizontalPaddingDp.toInt()} dp", miniPlayerSettings.horizontalPaddingDp, 4f..24f) {
                    onUpdateMiniPlayerSettings(miniPlayerSettings.copy(horizontalPaddingDp = it))
                }
                StudioSlider("Background Opacity", "${(miniPlayerSettings.backgroundOpacity * 100).toInt()}%", miniPlayerSettings.backgroundOpacity, 0.2f..1f) {
                    onUpdateMiniPlayerSettings(miniPlayerSettings.copy(backgroundOpacity = it))
                }
                StudioSlider("Title Size", "${miniPlayerSettings.titleSizeSp.toInt()} sp", miniPlayerSettings.titleSizeSp, 11f..20f) {
                    onUpdateMiniPlayerSettings(miniPlayerSettings.copy(titleSizeSp = it))
                }
                StudioSlider("Artist Size", "${miniPlayerSettings.artistSizeSp.toInt()} sp", miniPlayerSettings.artistSizeSp, 9f..16f) {
                    onUpdateMiniPlayerSettings(miniPlayerSettings.copy(artistSizeSp = it))
                }
                ToggleRow("Rounded Artwork", "Use rounded album artwork corners", miniPlayerSettings.artworkRounded) {
                    onUpdateMiniPlayerSettings(miniPlayerSettings.copy(artworkRounded = it))
                }
                ToggleRow("Song Title", "Show or hide the track title", miniPlayerSettings.showTitle) {
                    onUpdateMiniPlayerSettings(miniPlayerSettings.copy(showTitle = it))
                }
                ToggleRow("Artist Name", "Keep artist text visible with theme-aware contrast", miniPlayerSettings.showArtist) {
                    onUpdateMiniPlayerSettings(miniPlayerSettings.copy(showArtist = it))
                }
                ToggleRow("Play / Pause", "Show playback toggle", miniPlayerSettings.showPlayPause) {
                    onUpdateMiniPlayerSettings(miniPlayerSettings.copy(showPlayPause = it))
                }
                ToggleRow("Previous Track", "Show previous-track control", miniPlayerSettings.showPrevious) {
                    onUpdateMiniPlayerSettings(miniPlayerSettings.copy(showPrevious = it))
                }
                ToggleRow("Next Track", "Show next-track control", miniPlayerSettings.showNext) {
                    onUpdateMiniPlayerSettings(miniPlayerSettings.copy(showNext = it))
                }
                ToggleRow("Progress Bar", "Show playback progress", miniPlayerSettings.showProgress) {
                    onUpdateMiniPlayerSettings(miniPlayerSettings.copy(showProgress = it))
                }
                Text("Gesture Controls", style = MaterialTheme.typography.labelLarge, color = tokens.textPrimary)
                ToggleRow("Swipe Up", "Open the full-screen player", miniPlayerSettings.swipeUpEnabled) {
                    onUpdateMiniPlayerSettings(miniPlayerSettings.copy(swipeUpEnabled = it))
                }
                ToggleRow("Swipe Left", "Play next track", miniPlayerSettings.swipeLeftEnabled) {
                    onUpdateMiniPlayerSettings(miniPlayerSettings.copy(swipeLeftEnabled = it))
                }
                ToggleRow("Swipe Right", "Play previous track", miniPlayerSettings.swipeRightEnabled) {
                    onUpdateMiniPlayerSettings(miniPlayerSettings.copy(swipeRightEnabled = it))
                }
                ToggleRow("Swipe Down", "Hide the Mini Player while playback continues", miniPlayerSettings.swipeDownEnabled) {
                    onUpdateMiniPlayerSettings(miniPlayerSettings.copy(swipeDownEnabled = it))
                }
                OutlinedButton(onClick = onResetMiniPlayerSettings, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Reset Mini Player to Default")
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

        // Battery optimization and background playback controls.
        item(key = "settings_battery_optimization") {
            BatteryOptimizationSettingsCard(isPlaybackActive = isPlaybackActive)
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
                        contentColor = tokens.onAccent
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
                ToggleRow(
                    "Show Artist Name",
                    "Display the current track artist in supported widget layouts",
                    widgetSettings.showArtist
                ) { onUpdateWidgetSettings(widgetSettings.copy(showArtist = it)) }
                ToggleRow(
                    "Shuffle & Repeat Controls",
                    "Show playback mode buttons on medium and large widgets",
                    widgetSettings.showPlaybackModes
                ) { onUpdateWidgetSettings(widgetSettings.copy(showPlaybackModes = it)) }
                Text("Background Opacity • ${(widgetSettings.backgroundOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = tokens.textPrimary)
                Slider(
                    value = widgetSettings.backgroundOpacity,
                    onValueChange = { onUpdateWidgetSettings(widgetSettings.copy(backgroundOpacity = it)) },
                    valueRange = 0f..1f
                )
                Text("Corner Radius • ${widgetSettings.cornerRadiusDp.toInt()} dp", style = MaterialTheme.typography.labelLarge, color = tokens.textPrimary)
                Slider(
                    value = widgetSettings.cornerRadiusDp,
                    onValueChange = { onUpdateWidgetSettings(widgetSettings.copy(cornerRadiusDp = it)) },
                    valueRange = 0f..36f
                )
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
                    "Export or restore your Theme Store, Navigation Customization, Home layout, favorites, and custom playlists.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { exportLauncher.launch("lumina_backup.json") },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.accent,
                            contentColor = tokens.onAccent
                        ),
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
                Text(title, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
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
    val statusColor = if (granted) Color(0xFF10B981) else Color(0xFFF43F5E)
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

@Composable
private fun BatteryOptimizationSettingsCard(isPlaybackActive: Boolean) {
    val context = LocalContext.current
    val tokens = LocalLuminaTheme.current
    val supportsDozeControls = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M

    fun readExemptionStatus(): Boolean {
        if (!supportsDozeControls) return false
        return runCatching {
            context.getSystemService(PowerManager::class.java)
                ?.isIgnoringBatteryOptimizations(context.packageName) == true
        }.getOrDefault(false)
    }

    var isExempt by remember { mutableStateOf(readExemptionStatus()) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        isExempt = readExemptionStatus()
    }

    fun openBatteryOptimizationSettings() {
        val intent = if (supportsDozeControls) {
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        } else {
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${context.packageName}")
            )
        }
        try {
            context.startActivity(intent)
        } catch (_: android.content.ActivityNotFoundException) {
            context.startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:${context.packageName}")
                )
            )
        }
    }

    fun openAppSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}")
        )
        runCatching { context.startActivity(intent) }
    }

    SettingsGroupCard(
        icon = Icons.Rounded.BatteryChargingFull,
        title = "Background Playback & Battery"
    ) {
        Text(
            "Battery Optimization: " + when {
                !supportsDozeControls -> "Not available on this Android version"
                isExempt -> "Disabled for Lumina"
                else -> "Enabled for Lumina"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textPrimary
        )
        Text(
            "Unrestricted Battery Usage: " + when {
                !supportsDozeControls -> "System setting unavailable"
                isExempt -> "Allowed (battery optimization exemption)"
                else -> "Not allowed"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = if (isExempt) tokens.accent else tokens.textSecondary
        )
        Text(
            "Background Playback: " + if (isPlaybackActive) "Active" else "Inactive",
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textPrimary
        )
        Text(
            "Allowing battery optimization exemption can reduce Doze-related interruptions during long listening sessions. Android requires you to approve this in system settings. It does not guarantee that every manufacturer's background restrictions are disabled.",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textSecondary
        )
        Button(
            onClick = ::openBatteryOptimizationSettings,
            enabled = supportsDozeControls,
            colors = ButtonDefaults.buttonColors(
                containerColor = tokens.accent,
                contentColor = tokens.onAccent
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Allow Unrestricted Battery Usage")
        }
        OutlinedButton(
            onClick = ::openAppSettings,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Open App Battery Settings")
        }
        Text(
            "On OPPO, realme, Xiaomi and Samsung devices, check the app's Battery or Background activity options too. Menu names vary by manufacturer and Android version.",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textSecondary
        )
    }
}
