package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.theme.AccentPaletteOptions
import com.example.theme.BackgroundPaletteOptions
import com.example.theme.NavBarPosition
import com.example.theme.NavigationConfig
import com.example.theme.ThemeConfig
import com.example.theme.ThemePreset
import com.example.ui.components.AmbientDynamicBackground
import com.example.ui.components.FloatingGlassBottomBar
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconButton
import com.example.ui.components.TopTab
import com.example.ui.theme.LocalLuminaTheme
import com.example.ui.theme.LuminaTheme

@Composable
fun ThemeStudioScreen(
    themeConfig: ThemeConfig,
    navigationConfig: NavigationConfig,
    onUpdateConfig: (ThemeConfig) -> Unit,
    onBack: () -> Unit
) {
    val tokens = LocalLuminaTheme.current
    val context = LocalContext.current

    var draftConfig by remember { mutableStateOf(themeConfig) }
    var lastAppliedConfig by remember { mutableStateOf(themeConfig) }
    LaunchedEffect(themeConfig) {
        if (themeConfig != lastAppliedConfig) {
            draftConfig = themeConfig
            lastAppliedConfig = themeConfig
        }
    }

    val hasPendingChanges = draftConfig != themeConfig
    var previewTab by remember { mutableStateOf(TopTab.HOME) }

    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            draftConfig = draftConfig.copy(customWallpaperUri = uri.toString())
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "ts_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    GlassIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Theme Store", style = MaterialTheme.typography.headlineMedium, color = tokens.textPrimary)
                        Text(
                            text = "Preview 8 Liquid Glass themes & swipe bar",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                    }
                }
                GlassIconButton(
                    icon = Icons.Rounded.RestartAlt,
                    contentDescription = "Restore original theme",
                    onClick = {
                        val defaultTheme = ThemeConfig()
                        draftConfig = defaultTheme
                        onUpdateConfig(defaultTheme)
                    }
                )
            }
        }

        // Live Interactive Theme & Finger-Swipe Navigation Preview
        item(key = "ts_live_preview") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LiquidGlassLivePreviewStage(
                    previewThemeConfig = draftConfig,
                    previewNavConfig = navigationConfig,
                    selectedTab = previewTab,
                    onSelectTab = { previewTab = it },
                    statusBadge = if (hasPendingChanges) "PREVIEWING (UNSAVED)" else "ACTIVE THEME",
                    modifier = Modifier.testTag("theme_live_preview")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onUpdateConfig(draftConfig) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.accent,
                            contentColor = tokens.onAccent
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("apply_theme_button")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (hasPendingChanges) "Apply Theme" else "Theme Saved")
                    }

                    OutlinedButton(
                        onClick = {
                            if (hasPendingChanges) {
                                draftConfig = themeConfig
                            } else {
                                val original = ThemeConfig()
                                draftConfig = original
                                onUpdateConfig(original)
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(if (hasPendingChanges) "Revert" else "Restore Original")
                    }
                }
            }
        }

        // 8 Built-In Liquid Glass Themes (2-Column Showcase)
        item(key = "ts_presets_title") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Liquid Glass Collection (8)", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                Text(
                    "Tap any theme to preview live above before applying",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
        }

        val presetRows = ThemePreset.entries.chunked(2)
        items(presetRows, key = { row -> row.joinToString("_") { it.name } }) { rowPresets ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowPresets.forEach { preset ->
                    val selected = draftConfig.preset == preset &&
                        !draftConfig.useCustomAccent &&
                        !draftConfig.useCustomBackground
                    val isApplied = themeConfig.preset == preset &&
                        !themeConfig.useCustomAccent &&
                        !themeConfig.useCustomBackground
                    ThemePresetTile(
                        preset = preset,
                        selected = selected,
                        isApplied = isApplied,
                        onClick = {
                            draftConfig = draftConfig.copy(
                                preset = preset,
                                isDarkMode = preset.isDarkDefault,
                                useCustomAccent = false,
                                useCustomBackground = false
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowPresets.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        // Custom Accent & Background Colors
        item(key = "ts_colors") {
            GlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Custom Accent Color", style = MaterialTheme.typography.titleMedium)
                        Switch(
                            checked = draftConfig.useCustomAccent,
                            onCheckedChange = { draftConfig = draftConfig.copy(useCustomAccent = it) }
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(AccentPaletteOptions) { argb ->
                            val active = draftConfig.useCustomAccent && draftConfig.customAccentArgb == argb
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                                    .border(
                                        width = if (active) 3.dp else 1.dp,
                                        color = if (active) tokens.textPrimary else tokens.glassBorderColor,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        draftConfig = draftConfig.copy(useCustomAccent = true, customAccentArgb = argb)
                                    }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Custom Background Color", style = MaterialTheme.typography.titleMedium)
                        Switch(
                            checked = draftConfig.useCustomBackground,
                            onCheckedChange = { draftConfig = draftConfig.copy(useCustomBackground = it) }
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(BackgroundPaletteOptions) { argb ->
                            val active = draftConfig.useCustomBackground && draftConfig.customBackgroundArgb == argb
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                                    .border(
                                        width = if (active) 3.dp else 1.dp,
                                        color = if (active) tokens.accent else tokens.glassBorderColor,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        draftConfig = draftConfig.copy(useCustomBackground = true, customBackgroundArgb = argb)
                                    }
                            )
                        }
                    }
                }
            }
        }

        // Glass & Motion Sliders
        item(key = "ts_sliders") {
            GlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StudioSlider(
                        label = "Glass Transparency",
                        valueText = "${(draftConfig.cardTransparency * 100).toInt()}%",
                        value = draftConfig.cardTransparency,
                        range = 0.08f..0.65f,
                        onValueChange = { draftConfig = draftConfig.copy(cardTransparency = it) }
                    )
                    StudioSlider(
                        label = "Glass Blur Intensity",
                        valueText = "${(draftConfig.glassBlurIntensity * 100).toInt()}%",
                        value = draftConfig.glassBlurIntensity,
                        range = 0f..1f,
                        onValueChange = { draftConfig = draftConfig.copy(glassBlurIntensity = it) }
                    )
                    StudioSlider(
                        label = "Glow & Reflection",
                        valueText = "${(draftConfig.glowIntensity * 100).toInt()}%",
                        value = draftConfig.glowIntensity,
                        range = 0f..1f,
                        onValueChange = { draftConfig = draftConfig.copy(glowIntensity = it) }
                    )
                    StudioSlider(
                        label = "Corner Radius",
                        valueText = "${draftConfig.cornerRadiusDp.toInt()} dp",
                        value = draftConfig.cornerRadiusDp,
                        range = 8f..32f,
                        onValueChange = { draftConfig = draftConfig.copy(cornerRadiusDp = it) }
                    )
                    StudioSlider(
                        label = "Animation Intensity",
                        valueText = "${(draftConfig.animationIntensity * 100).toInt()}%",
                        value = draftConfig.animationIntensity,
                        range = 0f..1f,
                        onValueChange = { draftConfig = draftConfig.copy(animationIntensity = it) }
                    )
                }
            }
        }

        // Appearance Mode & Wallpaper Controls
        item(key = "ts_modes") {
            GlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToggleRow(
                        title = "Dark Appearance",
                        subtitle = "Switch between Light and Dark glass surfaces",
                        checked = draftConfig.isDarkMode
                    ) {
                        draftConfig = draftConfig.copy(isDarkMode = it)
                    }
                    ToggleRow(
                        title = "Dynamic Artwork Backdrop",
                        subtitle = "Blend blurred album art into UI backdrop",
                        checked = draftConfig.dynamicArtworkBackground
                    ) {
                        draftConfig = draftConfig.copy(dynamicArtworkBackground = it)
                    }
                    ToggleRow(
                        title = "Reduced Animation Mode",
                        subtitle = "Minimize ambient motion for battery & speed",
                        checked = draftConfig.reducedAnimations
                    ) {
                        draftConfig = draftConfig.copy(reducedAnimations = it)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                wallpaperPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tokens.accent,
                                contentColor = tokens.onAccent
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Custom Wallpaper")
                        }
                        if (!draftConfig.customWallpaperUri.isNullOrBlank()) {
                            TextButton(onClick = { draftConfig = draftConfig.copy(customWallpaperUri = null) }) {
                                Text("Clear")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LiquidGlassLivePreviewStage(
    previewThemeConfig: ThemeConfig,
    previewNavConfig: NavigationConfig,
    selectedTab: TopTab,
    onSelectTab: (TopTab) -> Unit,
    statusBadge: String,
    modifier: Modifier = Modifier
) {
    LuminaTheme(themeConfig = previewThemeConfig) {
        val previewTokens = LocalLuminaTheme.current
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(previewThemeConfig.cornerRadiusDp.coerceIn(14f, 30f).dp),
            border = BorderStroke(
                width = 1.25.dp,
                color = previewTokens.glassBorderColor
            ),
            color = Color.Transparent
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(262.dp)
                    .clip(RoundedCornerShape(previewThemeConfig.cornerRadiusDp.coerceIn(14f, 30f).dp))
            ) {
                AmbientDynamicBackground(artworkUri = null) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (previewNavConfig.position == NavBarPosition.TOP && previewNavConfig.isVisible) {
                            FloatingGlassBottomBar(
                                selectedTab = selectedTab,
                                onSelectTab = onSelectTab,
                                navConfig = previewNavConfig,
                                respectSystemInsets = false
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = previewTokens.glassCardColor,
                                    border = BorderStroke(0.75.dp, previewTokens.glassBorderColor)
                                ) {
                                    Text(
                                        text = statusBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = previewTokens.accent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Swipe,
                                        contentDescription = null,
                                        tint = previewTokens.textSecondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Swipe nav bar below",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = previewTokens.textSecondary
                                    )
                                }
                            }
                        }

                        // Sample Frosted Glass Card showing reflections & selected tab
                        GlassCard(
                            cornerRadius = previewThemeConfig.cornerRadiusDp.coerceIn(10f, 26f).dp,
                            highlightAccent = true,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${previewThemeConfig.preset.displayName} • ${selectedTab.label}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = previewTokens.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = previewThemeConfig.preset.tagline,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = previewTokens.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Surface(
                                        shape = CircleShape,
                                        color = previewTokens.accent,
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Rounded.PlayArrow,
                                                contentDescription = null,
                                                tint = previewTokens.onAccent,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(CircleShape)
                                        .background(previewTokens.glassBorderColor.copy(alpha = 0.30f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.62f)
                                            .height(5.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(previewTokens.accent, previewTokens.secondaryAccent)
                                                )
                                            )
                                    )
                                }
                            }
                        }

                        if (previewNavConfig.position == NavBarPosition.BOTTOM && previewNavConfig.isVisible) {
                            FloatingGlassBottomBar(
                                selectedTab = selectedTab,
                                onSelectTab = onSelectTab,
                                navConfig = previewNavConfig,
                                respectSystemInsets = false
                            )
                        } else if (!previewNavConfig.isVisible) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Navigation bar hidden (re-enable below)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = previewTokens.textSecondary
                                )
                            }
                        } else {
                            Spacer(Modifier.height(4.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemePresetTile(
    preset: ThemePreset,
    selected: Boolean,
    isApplied: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLuminaTheme.current
    val shape = RoundedCornerShape(20.dp)
    Surface(
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) tokens.accent else tokens.glassBorderColor
        ),
        modifier = modifier
            .testTag("theme_preset_${preset.name.lowercase()}")
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(preset.backgroundTopArgb),
                            Color(preset.backgroundBottomArgb)
                        )
                    )
                )
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(15.dp)
                                .clip(CircleShape)
                                .background(Color(preset.accentArgb))
                                .border(0.75.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                        )
                        Box(
                            modifier = Modifier
                                .size(15.dp)
                                .clip(CircleShape)
                                .background(Color(preset.secondaryAccentArgb))
                                .border(0.75.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                        )
                        Icon(
                            imageVector = if (preset.isDarkDefault) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            contentDescription = null,
                            tint = Color(preset.onSurfaceMutedArgb),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    if (selected) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = Color(preset.accentArgb),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = preset.displayName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color(preset.onBackgroundArgb),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isApplied && !selected) "Currently active • ${preset.tagline}" else preset.tagline,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(preset.onSurfaceMutedArgb),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun StudioSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val tokens = LocalLuminaTheme.current
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = tokens.accent)
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = range)
    }
}

@Composable
fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = LocalLuminaTheme.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
