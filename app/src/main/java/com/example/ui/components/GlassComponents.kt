package com.example.ui.components

import android.net.Uri
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.theme.ThemePreset
import com.example.ui.theme.LocalLuminaTheme
import kotlin.math.roundToInt

@Composable
fun rememberLiquidPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.975f
): Float {
    val tokens = LocalLuminaTheme.current
    val isPressed by interactionSource.collectIsPressedAsState()
    val reduced = tokens.config.reducedAnimations || tokens.config.animationIntensity < 0.05f
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reduced) pressedScale else 1f,
        animationSpec = if (reduced) {
            snap()
        } else {
            spring(
                dampingRatio = 0.68f,
                stiffness = Spring.StiffnessMedium
            )
        },
        label = "liquid_press_scale"
    )
    return scale
}

@Composable
fun AmbientDynamicBackground(
    artworkUri: String?,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalLuminaTheme.current
    val config = tokens.config
    val animate = !config.reducedAnimations && config.animationIntensity > 0.05f

    val drift = if (animate) {
        val transition = rememberInfiniteTransition(label = "ambient_orb_drift")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = (14000 / config.animationIntensity.coerceAtLeast(0.2f)).toInt(),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "orb_phase"
        )
        value
    } else 0.35f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(tokens.bgTop, tokens.bgMid, tokens.bgBottom)
                )
            )
    ) {
        // Optional Custom Wallpaper
        if (!config.customWallpaperUri.isNullOrBlank()) {
            val blurDp = (config.glassBlurIntensity * 28f).dp
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(Uri.parse(config.customWallpaperUri))
                    .crossfade(350)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurDp > 1.dp) {
                            Modifier.blur(blurDp)
                        } else Modifier
                    )
                    .alpha(if (tokens.isDark) 0.55f else 0.38f)
            )
        } else if (config.dynamicArtworkBackground && !artworkUri.isNullOrBlank()) {
            // Dynamic blurred album artwork backdrop
            val blurDp = (18f + config.glassBlurIntensity * 32f).dp
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(artworkUri)
                    .crossfade(500)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Modifier.blur(blurDp)
                        } else Modifier
                    )
                    .alpha(if (tokens.isDark) 0.34f else 0.22f)
            )
        }

        // Liquid Aurora Orbs + Specular Light Sweep
        if (config.glowIntensity > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val presetFactor = when (config.preset) {
                            ThemePreset.MIDNIGHT_BLACK_GLASS -> 0.42f
                            ThemePreset.MINIMAL_FROST -> 0.30f
                            ThemePreset.WHITE_LIQUID_GLASS -> 0.36f
                            else -> 1f
                        }
                        val glowAlpha = ((0.16f + config.glowIntensity * 0.24f) * presetFactor)
                            .let { if (tokens.isDark) it else it * 0.72f }
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    tokens.accent.copy(alpha = glowAlpha),
                                    Color.Transparent
                                ),
                                center = Offset(
                                    x = size.width * (0.14f + drift * 0.36f),
                                    y = size.height * 0.14f
                                ),
                                radius = size.width * 0.76f
                            )
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    tokens.secondaryAccent.copy(alpha = glowAlpha * 0.85f),
                                    Color.Transparent
                                ),
                                center = Offset(
                                    x = size.width * (0.88f - drift * 0.32f),
                                    y = size.height * 0.50f
                                ),
                                radius = size.width * 0.68f
                            )
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    tokens.glowColor.copy(alpha = glowAlpha * 0.45f),
                                    Color.Transparent
                                ),
                                center = Offset(
                                    x = size.width * (0.35f + drift * 0.25f),
                                    y = size.height * 0.88f
                                ),
                                radius = size.width * 0.60f
                            )
                        )
                    }
            )
        }

        // Scrim to keep foreground typography crisp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            tokens.bgTop.copy(alpha = if (tokens.isDark) 0.32f else 0.24f),
                            tokens.bgMid.copy(alpha = if (tokens.isDark) 0.42f else 0.28f),
                            tokens.bgBottom.copy(alpha = if (tokens.isDark) 0.76f else 0.46f)
                        )
                    )
                )
        )

        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp? = null,
    onClick: (() -> Unit)? = null,
    highlightAccent: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    surfaceColorOverride: Color? = null,
    surfaceBrushOverride: Brush? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalLuminaTheme.current
    val radius = cornerRadius ?: tokens.cardRadiusDp.dp
    val shape: Shape = RoundedCornerShape(radius)
    val interactionSource = remember { MutableInteractionSource() }
    val pressScale = if (onClick != null) rememberLiquidPressScale(interactionSource, pressedScale = 0.98f) else 1f

    // Specular prism border: crisp top-left glass catchlight fading into refractive accent rim
    val borderBrush = if (highlightAccent) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (tokens.isDark) 0.55f else 0.95f),
                tokens.accent.copy(alpha = 0.78f),
                tokens.secondaryAccent.copy(alpha = 0.58f),
                tokens.glassBorderColor.copy(alpha = 0.65f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (tokens.isDark) 0.34f else 0.92f),
                tokens.glassBorderColor.copy(alpha = 0.50f),
                tokens.accent.copy(alpha = 0.14f + tokens.config.glowIntensity * 0.18f),
                Color.White.copy(alpha = if (tokens.isDark) 0.10f else 0.55f)
            )
        )
    }

    val surfaceColor = if (highlightAccent) {
        if (tokens.isDark) {
            tokens.glassCardColor.copy(alpha = (tokens.glassCardColor.alpha + 0.08f).coerceAtMost(0.84f))
        } else {
            tokens.glassCardColor.copy(alpha = (tokens.glassCardColor.alpha + 0.06f).coerceAtMost(0.92f))
        }
    } else {
        tokens.glassCardColor
    }

    val glowElevation = when {
        highlightAccent && tokens.config.glowIntensity > 0.12f -> (12 * tokens.config.glowIntensity).dp
        !tokens.isDark && tokens.config.preset == ThemePreset.WHITE_LIQUID_GLASS -> 6.dp
        !tokens.isDark && tokens.config.preset == ThemePreset.MINIMAL_FROST -> 1.5.dp
        tokens.config.glowIntensity > 0.35f -> (4 * tokens.config.glowIntensity).dp
        else -> 0.dp
    }

    val surfaceModifier = modifier
        .graphicsLayer {
            scaleX = pressScale
            scaleY = pressScale
        }
        .then(
            if (glowElevation > 0.dp) {
                val shadowTint = when {
                    highlightAccent && tokens.isDark -> tokens.glowColor
                    !tokens.isDark -> Color(0xFF64748B).copy(alpha = 0.28f)
                    else -> Color.Black.copy(alpha = 0.25f)
                }
                Modifier.shadow(
                    elevation = glowElevation,
                    shape = shape,
                    ambientColor = shadowTint,
                    spotColor = shadowTint
                )
            } else Modifier
        )
        .clip(shape)
        .then(
            if (onClick != null) {
                Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = ripple(color = tokens.accent),
                    role = Role.Button,
                    onClick = onClick
                )
            } else Modifier
        )

    Surface(
        modifier = surfaceModifier,
        shape = shape,
        color = surfaceColorOverride ?: if (surfaceBrushOverride != null) Color.Transparent else surfaceColor,
        border = BorderStroke(if (highlightAccent) 1.25.dp else 1.dp, borderBrush),
        tonalElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .background(
                    surfaceBrushOverride ?: Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (tokens.isDark) 0.10f else 0.42f),
                            Color.White.copy(alpha = if (tokens.isDark) 0.03f else 0.14f),
                            if (highlightAccent) tokens.accent.copy(alpha = 0.07f) else Color.Transparent
                        )
                    )
                )
                .drawBehind {
                    // Top liquid specular reflection line
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = if (tokens.isDark) 0.26f else 0.72f),
                                Color.Transparent
                            )
                        ),
                        start = Offset(size.width * 0.10f, 1.dp.toPx()),
                        end = Offset(size.width * 0.90f, 1.dp.toPx()),
                        strokeWidth = 1.dp.toPx()
                    )
                }
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    tint: Color? = null,
    highlighted: Boolean = false
) {
    val tokens = LocalLuminaTheme.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressScale = rememberLiquidPressScale(interactionSource, pressedScale = 0.91f)

    val containerColor by animateColorAsState(
        targetValue = if (highlighted) tokens.accent.copy(alpha = 0.28f) else tokens.glassCardColor,
        animationSpec = tween(200),
        label = "glass_icon_bg"
    )

    val borderBrush = if (highlighted) {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.65f),
                tokens.accent.copy(alpha = 0.85f),
                tokens.secondaryAccent.copy(alpha = 0.6f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = if (tokens.isDark) 0.36f else 0.9f),
                tokens.glassBorderColor.copy(alpha = 0.55f)
            )
        )
    }

    Surface(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .then(
                if (highlighted && tokens.config.glowIntensity > 0.1f) {
                    Modifier.shadow(
                        elevation = (8 * tokens.config.glowIntensity).dp,
                        shape = CircleShape,
                        ambientColor = tokens.glowColor,
                        spotColor = tokens.glowColor
                    )
                } else Modifier
            )
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = tokens.accent),
                role = Role.Button,
                onClick = onClick
            ),
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, borderBrush)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (tokens.isDark) 0.11f else 0.45f),
                            Color.Transparent
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint ?: if (highlighted) tokens.accent else tokens.textPrimary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun GlassPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLuminaTheme.current
    val shape = RoundedCornerShape(50)
    val interactionSource = remember { MutableInteractionSource() }
    val pressScale = rememberLiquidPressScale(interactionSource, pressedScale = 0.95f)

    val containerColor by animateColorAsState(
        targetValue = if (selected) tokens.accent else tokens.glassCardColor,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "chip_bg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) tokens.onAccent else tokens.textPrimary,
        animationSpec = tween(180),
        label = "chip_text"
    )

    val borderBrush = if (selected) {
        Brush.horizontalGradient(
            listOf(Color.White.copy(alpha = 0.6f), tokens.accent, tokens.secondaryAccent.copy(alpha = 0.8f))
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = if (tokens.isDark) 0.30f else 0.85f),
                tokens.glassBorderColor.copy(alpha = 0.55f)
            )
        )
    }

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .then(
                if (selected && tokens.config.glowIntensity > 0.15f) {
                    Modifier.shadow(
                        elevation = (6 * tokens.config.glowIntensity).dp,
                        shape = shape,
                        ambientColor = tokens.glowColor,
                        spotColor = tokens.glowColor
                    )
                } else Modifier
            )
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = tokens.accent),
                onClick = onClick
            ),
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderBrush)
    ) {
        Box(
            modifier = Modifier.background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (selected) 0.20f else if (tokens.isDark) 0.07f else 0.32f),
                        Color.Transparent
                    )
                )
            )
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = textColor,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
            )
        }
    }
}

@Composable
fun LiquidLoadingIndicator(
    label: String,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLuminaTheme.current
    val reduced = tokens.config.reducedAnimations || tokens.config.animationIntensity < 0.05f
    val phase = if (!reduced) {
        val transition = rememberInfiniteTransition(label = "liquid_loading")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "liquid_load_phase"
        )
        value
    } else 0.5f

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        highlightAccent = true,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(56.dp)
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(tokens.glassBorderColor.copy(alpha = 0.28f))
            ) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset((phase * 28.dp.toPx()).roundToInt(), 0) }
                        .width(28.dp)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(listOf(tokens.accent, tokens.secondaryAccent))
                        )
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = tokens.textPrimary
            )
        }
    }
}

@Composable
fun ArtworkImage(
    artworkUri: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    isCircular: Boolean = false
) {
    val tokens = LocalLuminaTheme.current
    val shape: Shape = if (isCircular) CircleShape else RoundedCornerShape(cornerRadius)
    val context = LocalContext.current

    Box(
        modifier = modifier
            .clip(shape)
            .border(
                width = 0.75.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (tokens.isDark) 0.28f else 0.7f),
                        Color.Transparent,
                        tokens.accent.copy(alpha = 0.18f)
                    )
                ),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_vinyl_placeholder_1796991407833),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        if (!artworkUri.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(artworkUri)
                    .crossfade(250)
                    .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
