package com.example.ui.components

import android.net.Uri
import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.theme.ThemePreset
import com.example.ui.theme.LocalLuminaTheme

@Composable
fun AmbientDynamicBackground(
    artworkUri: String?,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalLuminaTheme.current
    val config = tokens.config
    val animate = !config.reducedAnimations && config.animationIntensity > 0.05f &&
        config.preset != ThemePreset.AMOLED_DARK

    val drift = if (animate) {
        val transition = rememberInfiniteTransition(label = "ambient_orb_drift")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = (14000 / config.animationIntensity.coerceAtLeast(0.2f)).toInt(), easing = LinearEasing),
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
                    .alpha(if (tokens.isDark) 0.32f else 0.20f)
            )
        }

        // Anime/Neon Ambient Aurora Glow Orbs
        if (config.glowIntensity > 0.02f && config.preset != ThemePreset.AMOLED_DARK) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val glowAlpha = (0.16f + config.glowIntensity * 0.24f)
                            .let { if (tokens.isDark) it else it * 0.65f }
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    tokens.accent.copy(alpha = glowAlpha),
                                    Color.Transparent
                                ),
                                center = Offset(
                                    x = size.width * (0.15f + drift * 0.35f),
                                    y = size.height * 0.16f
                                ),
                                radius = size.width * 0.72f
                            )
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    tokens.secondaryAccent.copy(alpha = glowAlpha * 0.85f),
                                    Color.Transparent
                                ),
                                center = Offset(
                                    x = size.width * (0.88f - drift * 0.3f),
                                    y = size.height * 0.52f
                                ),
                                radius = size.width * 0.65f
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
                            tokens.bgTop.copy(alpha = if (tokens.isDark) 0.35f else 0.28f),
                            tokens.bgMid.copy(alpha = if (tokens.isDark) 0.45f else 0.32f),
                            tokens.bgBottom.copy(alpha = if (tokens.isDark) 0.78f else 0.48f)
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
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalLuminaTheme.current
    val radius = cornerRadius ?: tokens.cardRadiusDp.dp
    val shape: Shape = RoundedCornerShape(radius)

    val borderBrush = if (highlightAccent) {
        Brush.linearGradient(
            colors = listOf(
                tokens.accent.copy(alpha = 0.75f),
                tokens.secondaryAccent.copy(alpha = 0.55f),
                tokens.glassBorderColor
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (tokens.isDark) 0.24f else 0.85f),
                tokens.glassBorderColor.copy(alpha = 0.55f),
                tokens.accent.copy(alpha = 0.12f + tokens.config.glowIntensity * 0.16f)
            )
        )
    }

    val surfaceModifier = modifier
        .then(
            if (tokens.config.glowIntensity > 0.15f && highlightAccent) {
                Modifier.shadow(
                    elevation = (10 * tokens.config.glowIntensity).dp,
                    shape = shape,
                    ambientColor = tokens.glowColor,
                    spotColor = tokens.glowColor
                )
            } else Modifier
        )
        .clip(shape)
        .then(
            if (onClick != null) {
                Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = tokens.accent),
                    role = Role.Button,
                    onClick = onClick
                )
            } else Modifier
        )

    Surface(
        modifier = surfaceModifier,
        shape = shape,
        color = tokens.glassCardColor,
        border = BorderStroke(1.dp, borderBrush),
        tonalElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (tokens.isDark) 0.06f else 0.25f),
                            Color.Transparent
                        )
                    )
                )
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
    Surface(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = tokens.accent),
                role = Role.Button,
                onClick = onClick
            ),
        shape = CircleShape,
        color = if (highlighted) tokens.accent.copy(alpha = 0.28f) else tokens.glassCardColor,
        border = BorderStroke(
            width = 1.dp,
            color = if (highlighted) tokens.accent.copy(alpha = 0.7f) else tokens.glassBorderColor
        )
    ) {
        Box(contentAlignment = Alignment.Center) {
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
    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = tokens.accent),
                onClick = onClick
            ),
        shape = shape,
        color = if (selected) tokens.accent else tokens.glassCardColor,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) tokens.accent else tokens.glassBorderColor
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) {
                if (tokens.isDark) Color(0xFF0E081A) else Color.White
            } else {
                tokens.textPrimary
            },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
        )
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
    val shape: Shape = if (isCircular) CircleShape else RoundedCornerShape(cornerRadius)
    val context = LocalContext.current

    Box(
        modifier = modifier.clip(shape),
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
