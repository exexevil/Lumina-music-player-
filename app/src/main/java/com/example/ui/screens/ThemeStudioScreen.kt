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
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.theme.AccentPaletteOptions
import com.example.theme.BackgroundPaletteOptions
import com.example.theme.ThemeConfig
import com.example.theme.ThemePreset
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconButton
import com.example.ui.theme.LocalLuminaTheme

@Composable
fun ThemeStudioScreen(
    themeConfig: ThemeConfig,
    onSelectPreset: (ThemePreset) -> Unit,
    onUpdateConfig: (ThemeConfig) -> Unit,
    onBack: () -> Unit
) {
    val tokens = LocalLuminaTheme.current
    val context = LocalContext.current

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
            onUpdateConfig(themeConfig.copy(customWallpaperUri = uri.toString()))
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlassIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Theme Studio", style = MaterialTheme.typography.headlineMedium)
                        Text("Instant live glassmorphism designer", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                    }
                }
                GlassIconButton(
                    icon = Icons.Rounded.RestartAlt,
                    contentDescription = "Reset theme",
                    onClick = { onUpdateConfig(ThemeConfig()) }
                )
            }
        }

        // Live Theme Preview Card
        item(key = "ts_live_preview") {
            GlassCard(
                cornerRadius = themeConfig.cornerRadiusDp.dp,
                highlightAccent = true,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.testTag("theme_live_preview")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("LIVE THEME PREVIEW", style = MaterialTheme.typography.labelSmall, color = tokens.accent)
                            Text(themeConfig.preset.displayName, style = MaterialTheme.typography.titleLarge)
                            Text(themeConfig.preset.tagline, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                        }
                        Surface(
                            shape = CircleShape,
                            color = tokens.accent,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = if (tokens.isDark) Color(0xFF0E081A) else Color.White
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(tokens.glassBorderColor.copy(alpha = 0.25f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.64f)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(Brush.horizontalGradient(listOf(tokens.accent, tokens.secondaryAccent)))
                        )
                    }
                }
            }
        }

        // 10 Built-in Themes
        item(key = "ts_presets") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Built-In Themes (10)", style = MaterialTheme.typography.titleMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(ThemePreset.entries, key = { it.name }) { preset ->
                        val selected = themeConfig.preset == preset && !themeConfig.useCustomAccent && !themeConfig.useCustomBackground
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.Transparent,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) tokens.accent else tokens.glassBorderColor
                            ),
                            modifier = Modifier
                                .width(142.dp)
                                .testTag("theme_preset_${preset.name.lowercase()}")
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onSelectPreset(preset) }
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
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(preset.accentArgb))
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(preset.secondaryAccentArgb))
                                            )
                                        }
                                        if (selected) {
                                            Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = Color(preset.accentArgb), modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Text(
                                        text = preset.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color(preset.onBackgroundArgb)
                                    )
                                    Text(
                                        text = preset.tagline,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(preset.onSurfaceMutedArgb),
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }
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
                            checked = themeConfig.useCustomAccent,
                            onCheckedChange = { onUpdateConfig(themeConfig.copy(useCustomAccent = it)) }
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(AccentPaletteOptions) { argb ->
                            val active = themeConfig.useCustomAccent && themeConfig.customAccentArgb == argb
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                                    .border(
                                        width = if (active) 3.dp else 1.dp,
                                        color = if (active) Color.White else Color.White.copy(alpha = 0.35f),
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        onUpdateConfig(themeConfig.copy(useCustomAccent = true, customAccentArgb = argb))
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
                            checked = themeConfig.useCustomBackground,
                            onCheckedChange = { onUpdateConfig(themeConfig.copy(useCustomBackground = it)) }
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(BackgroundPaletteOptions) { argb ->
                            val active = themeConfig.useCustomBackground && themeConfig.customBackgroundArgb == argb
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                                    .border(
                                        width = if (active) 3.dp else 1.dp,
                                        color = if (active) tokens.accent else tokens.glassBorderColor,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        onUpdateConfig(themeConfig.copy(useCustomBackground = true, customBackgroundArgb = argb))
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
                        label = "Card Transparency",
                        valueText = "${(themeConfig.cardTransparency * 100).toInt()}%",
                        value = themeConfig.cardTransparency,
                        range = 0.08f..0.65f,
                        onValueChange = { onUpdateConfig(themeConfig.copy(cardTransparency = it)) }
                    )
                    StudioSlider(
                        label = "Glass Blur Intensity",
                        valueText = "${(themeConfig.glassBlurIntensity * 100).toInt()}%",
                        value = themeConfig.glassBlurIntensity,
                        range = 0f..1f,
                        onValueChange = { onUpdateConfig(themeConfig.copy(glassBlurIntensity = it)) }
                    )
                    StudioSlider(
                        label = "Glow Intensity",
                        valueText = "${(themeConfig.glowIntensity * 100).toInt()}%",
                        value = themeConfig.glowIntensity,
                        range = 0f..1f,
                        onValueChange = { onUpdateConfig(themeConfig.copy(glowIntensity = it)) }
                    )
                    StudioSlider(
                        label = "Corner Radius",
                        valueText = "${themeConfig.cornerRadiusDp.toInt()} dp",
                        value = themeConfig.cornerRadiusDp,
                        range = 8f..32f,
                        onValueChange = { onUpdateConfig(themeConfig.copy(cornerRadiusDp = it)) }
                    )
                    StudioSlider(
                        label = "Animation Intensity",
                        valueText = "${(themeConfig.animationIntensity * 100).toInt()}%",
                        value = themeConfig.animationIntensity,
                        range = 0f..1f,
                        onValueChange = { onUpdateConfig(themeConfig.copy(animationIntensity = it)) }
                    )
                }
            }
        }

        // Mode & Wallpaper Controls
        item(key = "ts_modes") {
            GlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToggleRow("Dark Mode", "Switch between Dark & Light surfaces", themeConfig.isDarkMode) {
                        onUpdateConfig(themeConfig.copy(isDarkMode = it))
                    }
                    ToggleRow("Dynamic Artwork Backdrop", "Blend blurred album art into UI backdrop", themeConfig.dynamicArtworkBackground) {
                        onUpdateConfig(themeConfig.copy(dynamicArtworkBackground = it))
                    }
                    ToggleRow("Reduced Animation Mode", "Minimize ambient motion for battery & speed", themeConfig.reducedAnimations) {
                        onUpdateConfig(themeConfig.copy(reducedAnimations = it))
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
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.accent),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Custom Wallpaper")
                        }
                        if (!themeConfig.customWallpaperUri.isNullOrBlank()) {
                            TextButton(onClick = { onUpdateConfig(themeConfig.copy(customWallpaperUri = null)) }) {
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
private fun StudioSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val tokens = LocalLuminaTheme.current
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.titleSmall)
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
