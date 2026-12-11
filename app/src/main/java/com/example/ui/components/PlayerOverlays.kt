package com.example.ui.components

import android.os.Build
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import com.example.model.PlayerSnapshot
import com.example.model.Song
import com.example.theme.NavActiveIconStyle
import com.example.theme.NavBarBackgroundStyle
import com.example.theme.NavBarPosition
import com.example.theme.NavBarStyle
import com.example.theme.NavigationConfig
import com.example.theme.MiniPlayerSettings
import com.example.theme.ThemePreset
import com.example.ui.theme.LocalLuminaTheme
import com.example.viewmodel.PlaylistWithSongs
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class TopTab(
    val label: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
    val tag: String
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    LIBRARY("Library", Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic, "nav_library"),
    FILES("Files", Icons.Rounded.Folder, Icons.Outlined.Folder, "nav_files"),
    SETTINGS("Settings", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
}

@Composable
fun FloatingGlassBottomBar(
    selectedTab: TopTab,
    onSelectTab: (TopTab) -> Unit,
    modifier: Modifier = Modifier,
    navConfig: NavigationConfig = NavigationConfig(),
    respectSystemInsets: Boolean = true
) {
    val tokens = LocalLuminaTheme.current
    val reduced = tokens.config.reducedAnimations || tokens.config.animationIntensity < 0.05f
    val isFloating = navConfig.style == NavBarStyle.FLOATING
    val radiusDp = navConfig.cornerRadiusDp.coerceIn(0f, 36f)
    val barShape = if (isFloating) {
        RoundedCornerShape(radiusDp.dp)
    } else if (navConfig.position == NavBarPosition.BOTTOM) {
        RoundedCornerShape(
            topStart = radiusDp.coerceAtMost(28f).dp,
            topEnd = radiusDp.coerceAtMost(28f).dp
        )
    } else {
        RoundedCornerShape(
            bottomStart = radiusDp.coerceAtMost(28f).dp,
            bottomEnd = radiusDp.coerceAtMost(28f).dp
        )
    }

    val barAlpha = navConfig.transparency.coerceIn(0.12f, 0.95f)
    val reflection = navConfig.reflectionIntensity.coerceIn(0f, 1f)
    val isWhiteGlass = tokens.config.preset == ThemePreset.WHITE_LIQUID_GLASS ||
        navConfig.backgroundStyle == NavBarBackgroundStyle.PURE_WHITE_GLASS

    val containerColor = when (navConfig.backgroundStyle) {
        NavBarBackgroundStyle.PURE_WHITE_GLASS -> Color.White.copy(alpha = (barAlpha + 0.10f).coerceAtMost(0.95f))
        NavBarBackgroundStyle.SMOKED_DARK -> Color(0xFF0E1018).copy(alpha = barAlpha)
        NavBarBackgroundStyle.ACCENT_TINT -> lerp(
            if (tokens.isDark) Color(0xFF141126) else Color.White,
            tokens.accent,
            0.22f
        ).copy(alpha = barAlpha)
        NavBarBackgroundStyle.CRYSTAL_CLEAR -> (if (tokens.isDark) Color(0xFF161628) else Color.White)
            .copy(alpha = (barAlpha * 0.44f).coerceAtLeast(0.14f))
        NavBarBackgroundStyle.ADAPTIVE_FROST -> if (tokens.isDark) {
            tokens.bgMid.copy(alpha = barAlpha)
        } else {
            Color.White.copy(alpha = (barAlpha + 0.08f).coerceAtMost(0.94f))
        }
    }

    val isBarVisuallyDark = when (navConfig.backgroundStyle) {
        NavBarBackgroundStyle.PURE_WHITE_GLASS -> false
        NavBarBackgroundStyle.SMOKED_DARK -> true
        else -> tokens.isDark
    }

    val borderBrush = Brush.linearGradient(
        listOf(
            Color.White.copy(alpha = (if (isBarVisuallyDark) 0.25f else 0.72f) + reflection * 0.25f),
            tokens.accent.copy(alpha = 0.28f + reflection * 0.35f),
            tokens.secondaryAccent.copy(alpha = 0.20f + reflection * 0.28f),
            Color.White.copy(alpha = if (isBarVisuallyDark) 0.14f else 0.55f)
        )
    )

    val insetMod = if (!respectSystemInsets) {
        Modifier
    } else if (navConfig.position == NavBarPosition.TOP) {
        Modifier.statusBarsPadding()
    } else {
        Modifier.navigationBarsPadding()
    }

    val outerPaddingMod = if (isFloating) {
        Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    } else {
        Modifier
    }

    val barHeight = navConfig.heightDp.coerceIn(54f, 86f).dp
    val showLabels = navConfig.activeIconStyle != NavActiveIconStyle.ICON_ONLY

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(insetMod)
            .then(outerPaddingMod),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = when {
                        !isFloating -> 10.dp
                        isWhiteGlass -> 14.dp
                        tokens.isDark -> 18.dp
                        else -> 12.dp
                    },
                    shape = barShape,
                    ambientColor = if (isWhiteGlass && !tokens.isDark) {
                        Color(0xFF64748B).copy(alpha = 0.26f)
                    } else {
                        tokens.glowColor.copy(alpha = 0.32f)
                    },
                    spotColor = if (isWhiteGlass && !tokens.isDark) {
                        Color(0xFF475569).copy(alpha = 0.28f)
                    } else {
                        tokens.glowColor.copy(alpha = 0.42f)
                    }
                ),
            shape = barShape,
            color = containerColor,
            border = BorderStroke((0.85f + reflection * 0.5f).dp, borderBrush)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                // Native Blur / Frosted Refraction Backdrop Layer (behind foreground icons so labels stay sharp)
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .then(
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && navConfig.blurIntensity > 0.05f) {
                                Modifier.blur((navConfig.blurIntensity * 16f).dp)
                            } else Modifier
                        )
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = (if (isBarVisuallyDark) 0.08f else 0.48f) * (0.4f + reflection * 0.6f)),
                                    tokens.accent.copy(alpha = 0.05f + navConfig.blurIntensity * 0.06f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                // Specular top edge reflection hairline
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .drawBehind {
                            if (reflection > 0.03f) {
                                drawLine(
                                    brush = Brush.horizontalGradient(
                                        listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = (if (isBarVisuallyDark) 0.42f else 0.95f) * reflection),
                                            Color.Transparent
                                        )
                                    ),
                                    start = Offset(size.width * 0.10f, 1.dp.toPx()),
                                    end = Offset(size.width * 0.90f, 1.dp.toPx()),
                                    strokeWidth = (1.1f * reflection).coerceAtLeast(0.6f).dp.toPx()
                                )
                            }
                        }
                )

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 5.dp)
                ) {
                    val tabCount = TopTab.entries.size
                    val slotWidth = maxWidth / tabCount
                    val density = LocalDensity.current
                    val slotWidthPx = with(density) { slotWidth.toPx() }
                    val scope = rememberCoroutineScope()

                    val currentSelectedTab = rememberUpdatedState(selectedTab)
                    val currentOnSelectTab = rememberUpdatedState(onSelectTab)
                    val currentSpeed = rememberUpdatedState(navConfig.animationSpeed.coerceIn(0.4f, 2.0f))

                    val slotFloat = remember { Animatable(selectedTab.ordinal.toFloat()) }
                    var isDragging by remember { mutableStateOf(false) }
                    var dragVelocitySlots by remember { mutableFloatStateOf(0f) }

                    LaunchedEffect(selectedTab, isDragging, navConfig.animationSpeed, reduced) {
                        if (!isDragging) {
                            val target = selectedTab.ordinal.toFloat()
                            if (reduced) {
                                slotFloat.snapTo(target)
                            } else {
                                slotFloat.animateTo(
                                    targetValue = target,
                                    animationSpec = spring(
                                        dampingRatio = 0.68f,
                                        stiffness = 340f * currentSpeed.value
                                    )
                                )
                            }
                        }
                    }

                    val rawVel = if (isDragging) dragVelocitySlots else slotFloat.velocity
                    val targetStretch = if (reduced) 0f else (abs(rawVel) * 0.045f).coerceIn(0f, 0.40f)
                    val stretch by animateFloatAsState(
                        targetValue = targetStretch,
                        animationSpec = if (reduced) snap() else spring(dampingRatio = 0.72f, stiffness = 460f),
                        label = "liquid_droplet_stretch"
                    )

                    val edgeCompress = when {
                        slotFloat.value < 0f -> (-slotFloat.value * 0.65f)
                        slotFloat.value > tabCount - 1 -> ((slotFloat.value - (tabCount - 1)) * 0.65f)
                        else -> 0f
                    }.coerceIn(0f, 0.18f)

                    val liftScale by animateFloatAsState(
                        targetValue = if (isDragging && !reduced) 1.045f else 1f,
                        animationSpec = if (reduced) snap() else spring(dampingRatio = 0.65f, stiffness = 420f),
                        label = "liquid_droplet_lift"
                    )

                    val indScale = navConfig.indicatorScale.coerceIn(0.72f, 1.18f)
                    val basePillWidth = slotWidth * (0.94f * indScale).coerceIn(0.66f, 1.14f)
                    val pillWidth = (basePillWidth * (1f + stretch - edgeCompress)).coerceAtLeast(36.dp)
                    val innerTrackHeight = barHeight - 10.dp
                    val pillHeight = (innerTrackHeight * indScale.coerceIn(0.78f, 1.06f) *
                        (1f - stretch * 0.15f + edgeCompress * 0.10f) * liftScale)
                        .coerceIn(38.dp, innerTrackHeight + 4.dp)

                    val centerOffset = slotWidth * (slotFloat.value + 0.5f)
                    val pillOffsetX = (centerOffset - pillWidth / 2f).coerceIn(
                        minimumValue = -(slotWidth * 0.08f),
                        maximumValue = (maxWidth - pillWidth + slotWidth * 0.08f).coerceAtLeast(0.dp)
                    )
                    val dropletCorner = (pillHeight / 2f).coerceAtMost((radiusDp * 0.85f).coerceAtLeast(14f).dp)
                    val dropletShape = RoundedCornerShape(dropletCorner)

                    // Unified Finger-Following Gesture & Tap Layer
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(innerTrackHeight)
                            .pointerInput(slotWidthPx, tabCount) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val velocityTracker = VelocityTracker()
                                    velocityTracker.addPosition(down.uptimeMillis, down.position)
                                    val startPos = down.position
                                    var dragging = false
                                    val touchSlop = viewConfiguration.touchSlop * 0.4f

                                    fun slotAtFinger(x: Float): Float {
                                        if (slotWidthPx <= 1f) return 0f
                                        val raw = (x / slotWidthPx) - 0.5f
                                        return when {
                                            raw < 0f -> raw * 0.36f
                                            raw > tabCount - 1 -> (tabCount - 1) + (raw - (tabCount - 1)) * 0.36f
                                            else -> raw
                                        }.coerceIn(-0.18f, (tabCount - 1) + 0.18f)
                                    }

                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == down.id }
                                                ?: event.changes.firstOrNull()
                                                ?: break

                                            if (!change.pressed) {
                                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                                if (dragging) {
                                                    val vxPx = velocityTracker.calculateVelocity().x
                                                    val vxSlots = if (slotWidthPx > 1f) (vxPx / slotWidthPx).coerceIn(-14f, 14f) else 0f
                                                    val projected = (slotFloat.value + vxSlots * 0.085f)
                                                        .coerceIn(0f, (tabCount - 1).toFloat())
                                                    val targetIndex = projected.roundToInt().coerceIn(0, tabCount - 1)
                                                    val targetTab = TopTab.entries[targetIndex]

                                                    isDragging = false
                                                    dragVelocitySlots = 0f

                                                    scope.launch {
                                                        slotFloat.animateTo(
                                                            targetValue = targetIndex.toFloat(),
                                                            animationSpec = if (reduced) snap() else spring(
                                                                dampingRatio = 0.65f,
                                                                stiffness = 360f * currentSpeed.value
                                                            ),
                                                            initialVelocity = vxSlots
                                                        )
                                                    }
                                                    if (targetTab != currentSelectedTab.value) {
                                                        currentOnSelectTab.value(targetTab)
                                                    }
                                                } else if (slotWidthPx > 1f) {
                                                    val tappedIdx = (change.position.x / slotWidthPx)
                                                        .toInt()
                                                        .coerceIn(0, tabCount - 1)
                                                    val targetTab = TopTab.entries[tappedIdx]
                                                    currentOnSelectTab.value(targetTab)
                                                }
                                                break
                                            }

                                            val dx = change.position.x - startPos.x
                                            val dy = change.position.y - startPos.y
                                            if (!dragging && abs(dx) > touchSlop && abs(dx) >= abs(dy) * 0.65f) {
                                                dragging = true
                                                isDragging = true
                                            }

                                            if (dragging) {
                                                change.consume()
                                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                                val targetSlot = slotAtFinger(change.position.x)
                                                val vxPx = velocityTracker.calculateVelocity().x
                                                dragVelocitySlots = if (slotWidthPx > 1f) (vxPx / slotWidthPx).coerceIn(-16f, 16f) else 0f

                                                val diff = targetSlot - slotFloat.value
                                                val nextSlot = if (abs(diff) > 0.25f) {
                                                    slotFloat.value + diff * 0.45f
                                                } else {
                                                    targetSlot
                                                }
                                                scope.launch {
                                                    slotFloat.snapTo(nextSlot)
                                                }
                                            }
                                        }
                                    } finally {
                                        isDragging = false
                                        dragVelocitySlots = 0f
                                    }
                                }
                            },
                        contentAlignment = Alignment.CenterStart
                    ) {
                        // Physical Finger-Following Liquid Glass Droplet Indicator
                        val dropletFillBrush = when {
                            navConfig.activeIconStyle == NavActiveIconStyle.SOLID_BADGE -> Brush.linearGradient(
                                listOf(tokens.accent, lerp(tokens.accent, tokens.secondaryAccent, 0.35f))
                            )
                            isWhiteGlass && !isBarVisuallyDark -> Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.96f),
                                    Color(0xFFF1F5F9).copy(alpha = 0.88f)
                                )
                            )
                            isBarVisuallyDark -> Brush.linearGradient(
                                listOf(
                                    tokens.accent.copy(alpha = 0.34f),
                                    tokens.secondaryAccent.copy(alpha = 0.22f)
                                )
                            )
                            else -> Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.88f),
                                    tokens.accent.copy(alpha = 0.18f)
                                )
                            )
                        }

                        val dropletBorderBrush = Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = (if (isBarVisuallyDark) 0.45f else 0.98f) * (0.4f + reflection * 0.6f)),
                                if (navConfig.activeIconStyle == NavActiveIconStyle.NEON_RING) {
                                    tokens.accent
                                } else {
                                    tokens.accent.copy(alpha = if (isWhiteGlass && !isBarVisuallyDark) 0.24f else 0.72f)
                                },
                                tokens.secondaryAccent.copy(alpha = 0.42f * reflection)
                            )
                        )

                        Box(
                            modifier = Modifier
                                .offset(x = pillOffsetX)
                                .width(pillWidth)
                                .height(pillHeight)
                                .then(
                                    if (reflection > 0.10f || tokens.config.glowIntensity > 0.10f) {
                                        Modifier.shadow(
                                            elevation = if (isWhiteGlass && !isBarVisuallyDark) {
                                                (8 * (0.4f + reflection * 0.6f)).dp
                                            } else {
                                                (10 * tokens.config.glowIntensity.coerceAtLeast(reflection)).dp
                                            },
                                            shape = dropletShape,
                                            ambientColor = if (isWhiteGlass && !isBarVisuallyDark) {
                                                Color(0xFF64748B).copy(alpha = 0.28f)
                                            } else {
                                                tokens.glowColor
                                            },
                                            spotColor = if (isWhiteGlass && !isBarVisuallyDark) {
                                                Color(0xFF475569).copy(alpha = 0.30f)
                                            } else {
                                                tokens.glowColor
                                            }
                                        )
                                    } else Modifier
                                )
                                .clip(dropletShape)
                                .background(dropletFillBrush)
                                .border(
                                    width = if (navConfig.activeIconStyle == NavActiveIconStyle.NEON_RING) 1.6.dp else 1.dp,
                                    brush = dropletBorderBrush,
                                    shape = dropletShape
                                )
                                .drawBehind {
                                    if (reflection > 0.04f) {
                                        // Top specular crescent inside the liquid droplet
                                        drawLine(
                                            brush = Brush.horizontalGradient(
                                                listOf(
                                                    Color.Transparent,
                                                    Color.White.copy(alpha = (if (isBarVisuallyDark) 0.55f else 0.98f) * reflection),
                                                    Color.Transparent
                                                )
                                            ),
                                            start = Offset(size.width * 0.16f, 2.dp.toPx()),
                                            end = Offset(size.width * 0.84f, 2.dp.toPx()),
                                            strokeWidth = (1.3f * reflection).coerceAtLeast(0.7f).dp.toPx()
                                        )
                                    }
                                }
                        )

                        // Navigation Slots Row with Continuous Proximity Lens Magnification
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TopTab.entries.forEachIndexed { index, tab ->
                                val selected = tab == selectedTab
                                val proximity = (1f - abs(slotFloat.value - index)).coerceIn(0f, 1f)
                                val activeContentColor = when {
                                    navConfig.activeIconStyle == NavActiveIconStyle.SOLID_BADGE -> tokens.onAccent
                                    isWhiteGlass && !isBarVisuallyDark -> Color(0xFF0F172A)
                                    isBarVisuallyDark -> Color.White
                                    else -> tokens.accent
                                }
                                val inactiveContentColor = if (isBarVisuallyDark) {
                                    Color(0xFFB8C0D8)
                                } else {
                                    Color(0xFF64748B)
                                }
                                val blendedColor = lerp(inactiveContentColor, activeContentColor, proximity)
                                val lensScale = if (reduced) 1f else (0.95f + proximity * 0.17f)
                                val isActiveIcon = proximity > 0.52f

                                Column(
                                    modifier = Modifier
                                        .width(slotWidth)
                                        .fillMaxHeight()
                                        .testTag(tab.tag)
                                        .semantics {
                                            role = Role.Tab
                                            this.selected = selected
                                            onClick(label = tab.label) {
                                                onSelectTab(tab)
                                                true
                                            }
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .graphicsLayer {
                                                scaleX = lensScale
                                                scaleY = lensScale
                                            }
                                            .then(
                                                if (proximity > 0.15f &&
                                                    (navConfig.activeIconStyle == NavActiveIconStyle.FILLED_GLOW ||
                                                        navConfig.activeIconStyle == NavActiveIconStyle.NEON_RING) &&
                                                    reflection > 0.08f
                                                ) {
                                                    Modifier.drawBehind {
                                                        drawCircle(
                                                            brush = Brush.radialGradient(
                                                                listOf(
                                                                    (if (isWhiteGlass && !isBarVisuallyDark) {
                                                                        Color(0xFF94A3B8)
                                                                    } else {
                                                                        tokens.accent
                                                                    }).copy(alpha = 0.28f * proximity * reflection),
                                                                    Color.Transparent
                                                                )
                                                            ),
                                                            radius = size.maxDimension * 0.95f
                                                        )
                                                    }
                                                } else Modifier
                                            )
                                    ) {
                                        Crossfade(
                                            targetState = isActiveIcon,
                                            animationSpec = tween(140),
                                            label = "nav_icon_morph"
                                        ) { active ->
                                            Icon(
                                                imageVector = if (active) tab.activeIcon else tab.inactiveIcon,
                                                contentDescription = tab.label,
                                                tint = blendedColor,
                                                modifier = Modifier.size(navConfig.iconSizeDp.coerceIn(18f, 30f).dp)
                                            )
                                        }
                                    }
                                    if (showLabels) {
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.5.sp,
                                                fontWeight = if (isActiveIcon) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = blendedColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LuminaNavigationRail(
    selectedTab: TopTab,
    onSelectTab: (TopTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLuminaTheme.current
    NavigationRail(
        modifier = modifier.drawBehind {
            drawLine(
                color = tokens.glassBorderColor.copy(alpha = 0.55f),
                start = Offset(size.width - 1.dp.toPx(), 0f),
                end = Offset(size.width - 1.dp.toPx(), size.height),
                strokeWidth = 1.dp.toPx()
            )
        },
        containerColor = if (tokens.isDark) tokens.bgMid.copy(alpha = 0.84f) else Color.White.copy(alpha = 0.92f),
        contentColor = tokens.textPrimary
    ) {
        Spacer(Modifier.height(16.dp))
        TopTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Crossfade(targetState = selected, animationSpec = tween(160), label = "rail_icon") { active ->
                        Icon(
                            imageVector = if (active) tab.activeIcon else tab.inactiveIcon,
                            contentDescription = tab.label
                        )
                    }
                },
                label = {
                    Text(
                        text = tab.label,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = tokens.accent,
                    selectedTextColor = tokens.accent,
                    indicatorColor = tokens.accent.copy(alpha = 0.22f),
                    unselectedIconColor = tokens.textSecondary,
                    unselectedTextColor = tokens.textSecondary
                ),
                modifier = Modifier.testTag(tab.tag)
            )
        }
    }
}

@Composable
fun MiniPlayerBar(
    snapshot: PlayerSnapshot,
    isFavorite: Boolean,
    onOpenNowPlaying: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDismiss: () -> Unit = {},
    settings: MiniPlayerSettings = MiniPlayerSettings(),
    modifier: Modifier = Modifier,
    onPullUpDrag: ((dragY: Float, velocityY: Float, finished: Boolean, cancelled: Boolean) -> Unit)? = null
) {
    val song = snapshot.currentSong ?: return
    val tokens = LocalLuminaTheme.current
    val pullUpDragCallback = rememberUpdatedState(onPullUpDrag)
    var gestureOffsetX by remember { mutableFloatStateOf(0f) }
    var gestureOffsetY by remember { mutableFloatStateOf(0f) }
    val progress = if (snapshot.durationMs > 0L) {
        (snapshot.positionMs.toFloat() / snapshot.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val playInteraction = remember { MutableInteractionSource() }
    val playScale = rememberLiquidPressScale(playInteraction, pressedScale = 0.90f)
    val artistTextColor = if (tokens.isDark) Color(0xFFE2E8F0) else Color(0xFF334155)
    val miniSurfaceColor = when (settings.background) {
        "TRANSPARENT", "DYNAMIC_ART" -> Color.Transparent
        "SOLID" -> Color(settings.customBackgroundArgb).copy(alpha = settings.backgroundOpacity)
        else -> null
    }
    val miniSurfaceBrush = when (settings.background) {
        "GRADIENT" -> Brush.linearGradient(
            listOf(Color(settings.customBackgroundArgb).copy(alpha = settings.backgroundOpacity), tokens.accent.copy(alpha = settings.backgroundOpacity * 0.72f))
        )
        "TRANSPARENT", "DYNAMIC_ART" -> Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
        else -> null
    }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (settings.layout == "FLOATING") 22.dp else 16.dp)
            .height(when (settings.layout) { "COMPACT" -> minOf(settings.heightDp, 68f).dp; "EXPANDED" -> maxOf(settings.heightDp, 92f).dp; else -> settings.heightDp.dp })
            .testTag("mini_player_bar"),
        cornerRadius = settings.cornerRadiusDp.dp,
        highlightAccent = settings.background == "GLASS" || settings.background == "DYNAMIC_ART",
        surfaceColorOverride = miniSurfaceColor,
        surfaceBrushOverride = miniSurfaceBrush,
        onClick = onOpenNowPlaying
    ) {
        if (settings.background == "DYNAMIC_ART" && !song.artworkUri.isNullOrBlank()) {
            AsyncImage(
                model = song.artworkUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().blur(22.dp).graphicsLayer { alpha = 0.34f }
            )
            Box(
                modifier = Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        listOf(
                            (if (tokens.isDark) Color(0xFF080B12) else Color(0xFFF8FAFC)).copy(alpha = 0.42f),
                            Color.Transparent,
                            (if (tokens.isDark) Color(0xFF080B12) else Color(0xFFF8FAFC)).copy(alpha = 0.54f)
                        )
                    )
                )
            )
        }
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = settings.horizontalPaddingDp.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .pointerInput(song.id, settings) {
                            var dragX = 0f
                            var dragY = 0f
                            var pullUpGestureStarted = false
                            val threshold = 56.dp.toPx()
                            val velocityTracker = VelocityTracker()
                            detectDragGestures(
                                onDragStart = {
                                    dragX = 0f
                                    dragY = 0f
                                    pullUpGestureStarted = false
                                    gestureOffsetX = 0f
                                    gestureOffsetY = 0f
                                    velocityTracker.resetTracking()
                                },
                                onDragEnd = {
                                    val velocityY = velocityTracker.calculateVelocity().y
                                    if (pullUpGestureStarted && settings.swipeUpEnabled && pullUpDragCallback.value != null) {
                                        pullUpDragCallback.value?.invoke(dragY, velocityY, true, false)
                                    } else {
                                        when {
                                            abs(dragY) >= threshold && abs(dragY) > abs(dragX) * 1.2f -> {
                                                if (dragY < 0f && settings.swipeUpEnabled) onOpenNowPlaying()
                                                else if (dragY > 0f && settings.swipeDownEnabled) onDismiss()
                                            }
                                            abs(dragX) >= threshold && abs(dragX) > abs(dragY) * 1.2f -> {
                                                if (dragX < 0f && settings.swipeLeftEnabled) onNext()
                                                else if (dragX > 0f && settings.swipeRightEnabled) onPrevious()
                                            }
                                        }
                                    }
                                    gestureOffsetX = 0f
                                    gestureOffsetY = 0f
                                },
                                onDragCancel = {
                                    if (pullUpGestureStarted && settings.swipeUpEnabled && pullUpDragCallback.value != null) {
                                        pullUpDragCallback.value?.invoke(dragY, 0f, true, true)
                                    }
                                    dragX = 0f
                                    dragY = 0f
                                    gestureOffsetX = 0f
                                    gestureOffsetY = 0f
                                }
                            ) { change, amount ->
                                dragX += amount.x
                                dragY += amount.y
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                if (settings.swipeUpEnabled && pullUpDragCallback.value != null &&
                                    (pullUpGestureStarted || (dragY < -12.dp.toPx() && abs(dragY) > abs(dragX) * 1.2f))) {
                                    pullUpGestureStarted = true
                                    pullUpDragCallback.value?.invoke(dragY, 0f, false, false)
                                }
                                gestureOffsetX = dragX
                                gestureOffsetY = dragY
                                change.consume()
                            }
                        }
                        .graphicsLayer {
                            translationX = gestureOffsetX * 0.12f
                            translationY = gestureOffsetY * 0.10f
                            val progress = (abs(gestureOffsetX) / size.width.coerceAtLeast(1f)).coerceIn(0f, 1f)
                            scaleX = 1f - progress * 0.025f
                            scaleY = 1f - (gestureOffsetY.coerceAtLeast(0f) / size.height.coerceAtLeast(1f)).coerceIn(0f, 1f) * 0.035f
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ArtworkImage(
                        artworkUri = song.artworkUri,
                        contentDescription = song.title,
                        modifier = Modifier.size(settings.artworkSizeDp.dp),
                        cornerRadius = if (settings.artworkRounded) 14.dp else 3.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            // Keep artist text readable over glass, transparent, gradient, and custom surfaces.
                            .background(
                                (if (tokens.isDark) Color(0xFF10141D) else Color(0xFFF8FAFC))
                                    .copy(alpha = 0.94f)
                            )
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (settings.showTitle) {
                            Text(
                                text = song.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = settings.titleSizeSp.sp),
                                color = if (tokens.isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A),
                                maxLines = if (settings.layout == "EXPANDED") 2 else 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (settings.showArtist) {
                            Text(
                                text = song.artist,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = settings.artistSizeSp.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = artistTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (settings.layout == "EXPANDED") {
                            Text(
                                text = song.album,
                                style = MaterialTheme.typography.labelSmall,
                                color = artistTextColor.copy(alpha = 0.86f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (settings.showPrevious) IconButton(onClick = onPrevious, modifier = Modifier.testTag("mini_player_previous")) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Previous track", tint = tokens.textPrimary, modifier = Modifier.graphicsLayer { scaleX = -1f })
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("mini_player_fav")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFavorite) tokens.secondaryAccent else tokens.textSecondary
                    )
                }
                if (settings.showPlayPause) Surface(
                    shape = CircleShape,
                    color = tokens.accent,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .size(42.dp)
                        .graphicsLayer {
                            scaleX = playScale
                            scaleY = playScale
                        }
                        .testTag("mini_player_play_pause")
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = playInteraction,
                            indication = ripple(bounded = true, color = Color.White),
                            onClick = onTogglePlayPause
                        )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (snapshot.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (snapshot.isPlaying) "Pause" else "Play",
                            tint = tokens.onAccent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                if (settings.showNext) IconButton(
                    onClick = onNext,
                    modifier = Modifier.testTag("mini_player_next")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next track",
                        tint = tokens.textPrimary
                    )
                }
            }
            if (settings.showProgress) LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = tokens.accent,
                trackColor = tokens.glassBorderColor.copy(alpha = 0.25f)
            )
        }
    }
}

@Composable
fun SongRowCard(
    song: Song,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLuminaTheme.current
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        highlightAccent = isPlaying,
        onClick = onPlay
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArtworkImage(
                artworkUri = song.artworkUri,
                contentDescription = song.title,
                modifier = Modifier.size(52.dp),
                cornerRadius = 14.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isPlaying) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isPlaying) tokens.accent else tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${song.artist} • ${song.album}",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            if (isPlaying) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = "Playing",
                    tint = tokens.accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = formatDurationMs(song.durationMs),
                style = MaterialTheme.typography.labelMedium,
                color = tokens.textSecondary
            )
            if (isFavorite) {
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = "Favorited",
                    tint = tokens.secondaryAccent,
                    modifier = Modifier.size(16.dp)
                )
            }
            IconButton(onClick = onMoreClick) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Track options",
                    tint = tokens.textSecondary
                )
            }
        }
    }
}

@Composable
fun StoragePermissionCard(
    title: String,
    description: String,
    buttonLabel: String,
    onRequestClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLuminaTheme.current
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        highlightAccent = true,
        contentPadding = PaddingValues(18.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Storage,
                    contentDescription = null,
                    tint = tokens.accent,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.textPrimary
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onRequestClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.accent,
                    contentColor = tokens.onAccent
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(buttonLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongActionSheet(
    song: Song,
    isFavorite: Boolean,
    playlists: List<PlaylistWithSongs>,
    onDismiss: () -> Unit,
    onPlayNow: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: (Long) -> Unit,
    onCreatePlaylistWithSong: (String) -> Unit,
    onShowDetails: () -> Unit
) {
    val tokens = LocalLuminaTheme.current
    var showPlaylistPicker by remember { mutableStateOf(false) }
    var showNewPlaylistDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (tokens.isDark) tokens.bgMid.copy(alpha = 0.95f) else Color(0xFAFFFFFF),
        contentColor = tokens.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ArtworkImage(
                    artworkUri = song.artworkUri,
                    contentDescription = song.title,
                    modifier = Modifier.size(56.dp),
                    cornerRadius = 14.dp
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${song.artist} • ${song.album}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            if (!showPlaylistPicker) {
                SheetActionRow(Icons.Rounded.PlayArrow, "Play Now") { onPlayNow(); onDismiss() }
                SheetActionRow(Icons.AutoMirrored.Rounded.QueueMusic, "Play Next") { onPlayNext(); onDismiss() }
                SheetActionRow(Icons.Rounded.Add, "Add to Queue") { onAddToQueue(); onDismiss() }
                SheetActionRow(
                    if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    if (isFavorite) "Remove from Favorites" else "Add to Favorites"
                ) { onToggleFavorite(); onDismiss() }
                SheetActionRow(Icons.AutoMirrored.Rounded.PlaylistAdd, "Add to Playlist") {
                    showPlaylistPicker = true
                }
                SheetActionRow(Icons.Rounded.Info, "File & Audio Info") { onShowDetails(); onDismiss() }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Select Playlist", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { showNewPlaylistDialog = true }) {
                        Text("+ New Playlist", color = tokens.accent)
                    }
                }
                LazyColumn(modifier = Modifier.height(220.dp)) {
                    items(playlists, key = { it.playlist.id }) { pl ->
                        SheetActionRow(Icons.AutoMirrored.Rounded.PlaylistAdd, "${pl.playlist.name} (${pl.songs.size})") {
                            onAddToPlaylist(pl.playlist.id)
                            onDismiss()
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showNewPlaylistDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewPlaylistDialog = false },
            containerColor = if (tokens.isDark) tokens.bgMid else Color.White,
            title = { Text("Create Playlist") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        onCreatePlaylistWithSong(name)
                        showNewPlaylistDialog = false
                        onDismiss()
                    }
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewPlaylistDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val tokens = LocalLuminaTheme.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressScale = rememberLiquidPressScale(interactionSource, pressedScale = 0.98f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = tokens.accent),
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = tokens.textPrimary)
    }
}

@Composable
fun SongDetailsDialog(
    song: Song,
    bitrateKbps: Int,
    sampleRateHz: Int,
    onDismiss: () -> Unit
) {
    val tokens = LocalLuminaTheme.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (tokens.isDark) tokens.bgMid else Color.White,
        title = { Text("Track Metadata") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DetailLine("Title", song.title)
                DetailLine("Artist", song.artist)
                DetailLine("Album", song.album)
                DetailLine("Genre", song.genre)
                DetailLine("Duration", formatDurationMs(song.durationMs))
                DetailLine("Format", song.mimeType)
                DetailLine("Size", formatFileSize(song.sizeBytes))
                if (bitrateKbps > 0) DetailLine("Bitrate", "$bitrateKbps kbps")
                if (sampleRateHz > 0) DetailLine("Sample Rate", "$sampleRateHz Hz")
                DetailLine("Path", song.path)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun DetailLine(label: String, value: String) {
    val tokens = LocalLuminaTheme.current
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = tokens.accent)
        Text(value, style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary)
    }
}

fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0) {
        String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%d:%02d", m, s)
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format(Locale.US, "%.2f MB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.US, "%.2f GB", gb)
}
