package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.FrontSticker
import com.example.model.FrontUiCustomization
import com.example.ui.theme.LocalLuminaTheme
import kotlin.math.roundToInt

private val stickerCollections = linkedMapOf(
    "Cute & Kawaii" to listOf("⭐", "💗", "☁️", "✨", "🌸", "🦋", "🎀", "🐻", "🐱", "🐰", "🍓", "🧸"),
    "Music" to listOf("🎧", "🎵", "🎶", "💿", "🎼", "🔊", "🎹", "🎸", "🎤", "🪩", "🎷", "🎺"),
    "Minimal" to listOf("✦", "✧", "⋆", "·", "○", "◇", "♡", "＋", "☾", "✿", "❋", "◌")
)

private val frontPresets = listOf(
    "Cute Pastel", "Kawaii Music", "Soft Pink", "Lavender Dream",
    "Minimal Aesthetic", "Neon Music", "Clean & Simple", "Glass Aesthetic"
)

@Composable
fun FrontUiEditorScreen(
    savedSettings: FrontUiCustomization,
    onApply: (FrontUiCustomization) -> Unit,
    onCancel: () -> Unit
) {
    val tokens = LocalLuminaTheme.current
    var draft by remember(savedSettings) { mutableStateOf(savedSettings) }
    val undoStack = remember { mutableStateListOf<FrontUiCustomization>() }
    val redoStack = remember { mutableStateListOf<FrontUiCustomization>() }
    var selectedStickerId by remember { mutableStateOf<String?>(null) }
    var selectedCategory by remember { mutableStateOf("Cute & Kawaii") }

    fun commit(next: FrontUiCustomization) {
        if (next == draft) return
        undoStack.add(draft)
        if (undoStack.size > 30) undoStack.removeAt(0)
        redoStack.clear()
        draft = next
    }

    fun addSticker(emoji: String) {
        if (draft.stickers.size >= 24) return
        val sticker = FrontSticker(
            id = "${System.nanoTime()}",
            emoji = emoji,
            category = selectedCategory,
            x = 0.78f,
            y = 0.28f
        )
        commit(draft.copy(showDecorations = true, stickers = draft.stickers + sticker))
        selectedStickerId = sticker.id
    }

    val selectedSticker = draft.stickers.firstOrNull { it.id == selectedStickerId }
    val moveSticker: (String, Float, Float) -> Unit = { id, dx, dy ->
        val next = draft.stickers.map { sticker ->
            if (sticker.id == id) sticker.copy(
                x = (sticker.x + dx).coerceIn(0.04f, 0.96f),
                y = (sticker.y + dy).coerceIn(0.04f, 0.96f)
            ) else sticker
        }
        draft = draft.copy(stickers = next)
    }
    val moveStickerState = rememberUpdatedState(moveSticker)

    Column(
        modifier = Modifier.fillMaxSize().background(tokens.bgMid).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onCancel) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Cancel editor", tint = tokens.textPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Customize Front UI", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
                Text("Preview changes before applying", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
            }
            IconButton(onClick = {
                if (undoStack.isNotEmpty()) {
                    redoStack.add(draft)
                    draft = undoStack.removeAt(undoStack.lastIndex)
                }
            }, enabled = undoStack.isNotEmpty()) {
                Icon(Icons.Rounded.Undo, contentDescription = "Undo", tint = tokens.textPrimary)
            }
            IconButton(onClick = {
                if (redoStack.isNotEmpty()) {
                    undoStack.add(draft)
                    draft = redoStack.removeAt(redoStack.lastIndex)
                }
            }, enabled = redoStack.isNotEmpty()) {
                Icon(Icons.Rounded.Redo, contentDescription = "Redo", tint = tokens.textPrimary)
            }
        }

        Text("LIVE PREVIEW", style = MaterialTheme.typography.labelLarge, color = tokens.textSecondary)
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth().height(220.dp)
                .clip(RoundedCornerShape(draft.cornerRadiusDp.dp))
                .background(tokens.glassCardColor.copy(alpha = draft.backgroundOpacity))
                .border(1.dp, tokens.glassBorderColor.copy(alpha = 0.35f), RoundedCornerShape(draft.cornerRadiusDp.dp))
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(draft.contentPaddingDp.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (draft.showProfileHeader) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(34.dp).clip(CircleShape).background(tokens.accent.copy(alpha = 0.2f)))
                        Spacer(Modifier.width(9.dp))
                        Column {
                            Text("Good Evening", color = tokens.textSecondary, fontSize = 10.sp)
                            Text("Your Music Space ${draft.headingEmoji}", color = tokens.textPrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                } else {
                    Text("Your Music Space ${draft.headingEmoji}", color = tokens.textPrimary, fontWeight = FontWeight.SemiBold)
                }
                if (draft.showQuickFilters) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("All", "Recent", "Favorites").forEach {
                            Box(Modifier.clip(CircleShape).background(tokens.accent.copy(alpha = 0.15f)).padding(horizontal = 10.dp, vertical = 5.dp)) {
                                Text(it, color = tokens.textPrimary, fontSize = 9.sp)
                            }
                        }
                    }
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(draft.cornerRadiusDp.dp),
                    colors = CardDefaults.cardColors(containerColor = tokens.glassCardColor.copy(alpha = 0.72f))
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(tokens.accent.copy(alpha = 0.24f)))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Recently Played", color = tokens.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text("Your favorite tracks appear here", color = tokens.textSecondary, fontSize = 9.sp)
                        }
                    }
                }
            }
            if (draft.showDecorations) {
                draft.stickers.forEach { sticker ->
                    Text(
                        text = sticker.emoji,
                        fontSize = (18f * sticker.scale).sp,
                        modifier = Modifier
                            .graphicsLayer { alpha = sticker.opacity; rotationZ = sticker.rotation }
                            .offset {
                                IntOffset(
                                    (maxWidth.toPx() * sticker.x - 16.dp.toPx()).roundToInt(),
                                    (maxHeight.toPx() * sticker.y - 16.dp.toPx()).roundToInt()
                                )
                            }
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selectedStickerId == sticker.id) tokens.accent.copy(alpha = 0.16f) else Color.Transparent)
                            .clickable { selectedStickerId = sticker.id }
                            .pointerInput(sticker.id, maxWidth, maxHeight) {
                                detectDragGestures { change, drag ->
                                    moveStickerState.value(
                                        sticker.id,
                                        drag.x / size.width.coerceAtLeast(1),
                                        drag.y / size.height.coerceAtLeast(1)
                                    )
                                    change.consume()
                                }
                            }
                            .padding(3.dp)
                    )
                }
            }
        }
        Text("PRESETS", style = MaterialTheme.typography.labelLarge, color = tokens.textSecondary)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(frontPresets) { preset ->
                val active = draft.presetName == preset
                OutlinedButton(
                    onClick = {
                        val next = when (preset) {
                            "Cute Pastel" -> draft.copy(presetName = preset, cornerRadiusDp = 28f, sectionSpacingDp = 22f, backgroundOpacity = 0.88f, headingEmoji = "🌸")
                            "Kawaii Music" -> draft.copy(presetName = preset, cornerRadiusDp = 30f, sectionSpacingDp = 24f, backgroundOpacity = 0.9f, headingEmoji = "🎧")
                            "Soft Pink" -> draft.copy(presetName = preset, cornerRadiusDp = 26f, backgroundOpacity = 0.86f, headingEmoji = "💗")
                            "Lavender Dream" -> draft.copy(presetName = preset, cornerRadiusDp = 28f, backgroundOpacity = 0.84f, headingEmoji = "☁️")
                            "Minimal Aesthetic" -> draft.copy(presetName = preset, cornerRadiusDp = 14f, sectionSpacingDp = 14f, backgroundOpacity = 0.96f, headingEmoji = "")
                            "Neon Music" -> draft.copy(presetName = preset, cornerRadiusDp = 18f, sectionSpacingDp = 18f, backgroundOpacity = 0.78f, headingEmoji = "✦")
                            "Clean & Simple" -> draft.copy(presetName = preset, cornerRadiusDp = 16f, sectionSpacingDp = 16f, backgroundOpacity = 1f, headingEmoji = "", showDecorations = false)
                            else -> draft.copy(presetName = preset, cornerRadiusDp = 24f, sectionSpacingDp = 20f, backgroundOpacity = 0.82f, headingEmoji = "✨")
                        }
                        commit(next)
                    },
                    border = androidx.compose.foundation.BorderStroke(1.dp, if (active) tokens.accent else tokens.glassBorderColor),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) { Text(preset, color = if (active) tokens.accent else tokens.textPrimary) }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("HOME LAYOUT", style = MaterialTheme.typography.labelLarge, color = tokens.textSecondary)
            EditorToggle("Profile header", draft.showProfileHeader) { commit(draft.copy(showProfileHeader = it)) }
            EditorToggle("Quick filters", draft.showQuickFilters) { commit(draft.copy(showQuickFilters = it)) }
            EditorToggle("Decorations", draft.showDecorations) { commit(draft.copy(showDecorations = it)) }
            EditorSlider("Section spacing", draft.sectionSpacingDp, 8f..32f, "${draft.sectionSpacingDp.toInt()} dp") {
                draft = draft.copy(sectionSpacingDp = it)
            }
            EditorSlider("Content padding", draft.contentPaddingDp, 8f..32f, "${draft.contentPaddingDp.toInt()} dp") {
                draft = draft.copy(contentPaddingDp = it)
            }
            EditorSlider("Corner radius", draft.cornerRadiusDp, 8f..36f, "${draft.cornerRadiusDp.toInt()} dp") {
                draft = draft.copy(cornerRadiusDp = it)
            }
            EditorSlider("Background opacity", draft.backgroundOpacity, 0.35f..1f, "${(draft.backgroundOpacity * 100).toInt()}%") {
                draft = draft.copy(backgroundOpacity = it)
            }
        }

        Text("EMOJI & STICKERS", style = MaterialTheme.typography.labelLarge, color = tokens.textSecondary)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(stickerCollections.keys.toList()) { category ->
                OutlinedButton(onClick = { selectedCategory = category }) {
                    Text(if (selectedCategory == category) "• $category" else category, color = tokens.textPrimary)
                }
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(stickerCollections[selectedCategory].orEmpty()) { emoji ->
                Text(
                    emoji,
                    fontSize = 25.sp,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp))
                        .clickable { addSticker(emoji) }
                        .padding(7.dp)
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Heading emoji", color = tokens.textPrimary, modifier = Modifier.weight(1f))
            TextButton(onClick = { commit(draft.copy(headingEmoji = "")) }) { Text("Clear") }
            TextButton(onClick = { commit(draft.copy(headingEmoji = "✨")) }) { Text("✨") }
            TextButton(onClick = { commit(draft.copy(headingEmoji = "💗")) }) { Text("💗") }
            TextButton(onClick = { commit(draft.copy(headingEmoji = "🎧")) }) { Text("🎧") }
        }
        if (selectedSticker != null) {
            Text("Selected sticker: ${selectedSticker.emoji}", color = tokens.textPrimary)
            EditorSlider("Sticker size", selectedSticker.scale, 0.6f..2f, "${(selectedSticker.scale * 100).toInt()}%") {
                commit(draft.copy(stickers = draft.stickers.map { if (it.id == selectedSticker.id) it.copy(scale = it) else it }))
            }
            EditorSlider("Sticker opacity", selectedSticker.opacity, 0.2f..1f, "${(selectedSticker.opacity * 100).toInt()}%") {
                commit(draft.copy(stickers = draft.stickers.map { if (it.id == selectedSticker.id) it.copy(opacity = it) else it }))
            }
            EditorSlider("Sticker rotation", selectedSticker.rotation, -45f..45f, "${selectedSticker.rotation.toInt()}°") {
                commit(draft.copy(stickers = draft.stickers.map { if (it.id == selectedSticker.id) it.copy(rotation = it) else it }))
            }
            Row {
                TextButton(onClick = {
                    val copy = selectedSticker.copy(id = "${System.nanoTime()}", x = (selectedSticker.x + 0.06f).coerceAtMost(0.94f))
                    commit(draft.copy(stickers = draft.stickers + copy))
                    selectedStickerId = copy.id
                }) { Icon(Icons.Rounded.ContentCopy, contentDescription = null); Text("Duplicate") }
                TextButton(onClick = {
                    val list = draft.stickers.toMutableList()
                    val index = list.indexOfFirst { it.id == selectedSticker.id }
                    if (index >= 0 && index < list.lastIndex) {
                        val item = list.removeAt(index)
                        list.add(item)
                        commit(draft.copy(stickers = list))
                    }
                }) { Text("Bring forward") }
                TextButton(onClick = {
                    commit(draft.copy(stickers = draft.stickers.filterNot { it.id == selectedSticker.id }))
                    selectedStickerId = null
                }) { Icon(Icons.Rounded.Delete, contentDescription = null); Text("Remove") }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    commit(FrontUiCustomization.default())
                    selectedStickerId = null
                },
                modifier = Modifier.weight(1f)
            ) { Icon(Icons.Rounded.RestartAlt, contentDescription = null); Text("Reset") }
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) { Text("Cancel") }
            Button(
                onClick = { onApply(draft) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = tokens.accent, contentColor = tokens.onAccent)
            ) { Text("Apply") }
        }
    }
}

@Composable
private fun EditorToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }, verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f), color = LocalLuminaTheme.current.textPrimary)
        androidx.compose.material3.Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun EditorSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, valueLabel: String, onChange: (Float) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = LocalLuminaTheme.current.textPrimary, modifier = Modifier.weight(1f))
            Text(valueLabel, color = LocalLuminaTheme.current.textSecondary, style = MaterialTheme.typography.labelSmall)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}
