package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.example.theme.LuminaThemeTokens
import com.example.theme.ThemeConfig
import com.example.theme.ThemePreset

val LocalLuminaTheme = staticCompositionLocalOf {
    buildLuminaTokens(ThemeConfig())
}

fun buildLuminaTokens(config: ThemeConfig): LuminaThemeTokens {
    val preset = config.preset
    val isDark = config.isDarkMode

    val rawBgTop = if (config.useCustomBackground) Color(config.customBackgroundArgb) else Color(preset.backgroundTopArgb)
    val rawBgMid = if (config.useCustomBackground) Color(config.customBackgroundArgb) else Color(preset.backgroundMidArgb)
    val rawBgBottom = if (config.useCustomBackground) {
        lerp(Color(config.customBackgroundArgb), Color.Black, if (isDark) 0.45f else 0.08f)
    } else {
        Color(preset.backgroundBottomArgb)
    }

    // Respect user's explicit Dark/Light mode toggle even on dark/light presets
    val bgTop = when {
        !isDark && preset.isDarkDefault && !config.useCustomBackground ->
            lerp(rawBgTop, Color(0xFFF6F3FF), 0.86f)
        isDark && !preset.isDarkDefault && !config.useCustomBackground ->
            Color(0xFF151226)
        else -> rawBgTop
    }
    val bgMid = when {
        !isDark && preset.isDarkDefault && !config.useCustomBackground ->
            lerp(rawBgMid, Color(0xFFEDEAF7), 0.88f)
        isDark && !preset.isDarkDefault && !config.useCustomBackground ->
            Color(0xFF100E1E)
        else -> rawBgMid
    }
    val bgBottom = when {
        !isDark && preset.isDarkDefault && !config.useCustomBackground ->
            Color(0xFFE3E0F2)
        isDark && !preset.isDarkDefault && !config.useCustomBackground ->
            Color(0xFF090812)
        else -> rawBgBottom
    }

    val accent = if (config.useCustomAccent) Color(config.customAccentArgb) else Color(preset.accentArgb)
    val secondaryAccent = if (config.useCustomAccent) {
        lerp(Color(config.customAccentArgb), Color(0xFF00E5FF), 0.35f)
    } else {
        Color(preset.secondaryAccentArgb)
    }
    val glowColor = if (config.useCustomAccent) accent else Color(preset.glowArgb)

    val textPrimary = if (isDark) Color(0xFFF6F4FF) else Color(0xFF141124)
    val textSecondary = if (isDark) Color(0xFFB9B3D6) else Color(0xFF565170)

    val baseSurface = if (isDark) {
        if (preset == ThemePreset.AMOLED_DARK) Color(0xFF121218) else Color(preset.surfaceArgb)
    } else {
        Color.White
    }

    val cardAlpha = config.cardTransparency.coerceIn(0.08f, 0.78f)
    val glassCardColor = baseSurface.copy(alpha = if (isDark) cardAlpha else (cardAlpha + 0.35f).coerceAtMost(0.88f))
    val glassBorderColor = if (isDark) {
        Color.White.copy(alpha = (0.12f + config.glowIntensity * 0.14f).coerceAtMost(0.32f))
    } else {
        Color.White.copy(alpha = 0.72f)
    }

    return LuminaThemeTokens(
        config = config,
        isDark = isDark,
        bgTop = bgTop,
        bgMid = bgMid,
        bgBottom = bgBottom,
        glassCardColor = glassCardColor,
        glassBorderColor = glassBorderColor,
        accent = accent,
        secondaryAccent = secondaryAccent,
        glowColor = glowColor,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        cardRadiusDp = config.cornerRadiusDp.coerceIn(8f, 32f)
    )
}

@Composable
fun LuminaTheme(
    themeConfig: ThemeConfig,
    content: @Composable () -> Unit
) {
    val tokens = remember(themeConfig) { buildLuminaTokens(themeConfig) }

    val colorScheme = remember(tokens) {
        if (tokens.isDark) {
            darkColorScheme(
                primary = tokens.accent,
                onPrimary = Color(0xFF0E081A),
                primaryContainer = tokens.accent.copy(alpha = 0.24f),
                onPrimaryContainer = tokens.textPrimary,
                secondary = tokens.secondaryAccent,
                onSecondary = Color(0xFF0E081A),
                secondaryContainer = tokens.secondaryAccent.copy(alpha = 0.2f),
                onSecondaryContainer = tokens.textPrimary,
                tertiary = tokens.glowColor,
                background = tokens.bgBottom,
                onBackground = tokens.textPrimary,
                surface = tokens.bgMid,
                onSurface = tokens.textPrimary,
                surfaceVariant = tokens.glassCardColor,
                onSurfaceVariant = tokens.textSecondary,
                outline = tokens.glassBorderColor,
                error = Color(0xFFFF5C8A)
            )
        } else {
            lightColorScheme(
                primary = tokens.accent,
                onPrimary = Color.White,
                primaryContainer = tokens.accent.copy(alpha = 0.16f),
                onPrimaryContainer = tokens.textPrimary,
                secondary = tokens.secondaryAccent,
                onSecondary = Color.White,
                secondaryContainer = tokens.secondaryAccent.copy(alpha = 0.16f),
                onSecondaryContainer = tokens.textPrimary,
                tertiary = tokens.glowColor,
                background = tokens.bgBottom,
                onBackground = tokens.textPrimary,
                surface = Color.White.copy(alpha = 0.85f),
                onSurface = tokens.textPrimary,
                surfaceVariant = tokens.glassCardColor,
                onSurfaceVariant = tokens.textSecondary,
                outline = tokens.glassBorderColor,
                error = Color(0xFFE11D48)
            )
        }
    }

    val radius = tokens.cardRadiusDp
    val shapes = remember(radius) {
        Shapes(
            small = RoundedCornerShape((radius * 0.5f).coerceAtLeast(6f).dp),
            medium = RoundedCornerShape(radius.dp),
            large = RoundedCornerShape((radius * 1.2f).coerceAtMost(36f).dp)
        )
    }

    CompositionLocalProvider(LocalLuminaTheme provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LuminaTypography,
            shapes = shapes,
            content = content
        )
    }
}
