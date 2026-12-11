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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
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
    val rawBgMid = if (config.useCustomBackground) {
        lerp(Color(config.customBackgroundArgb), if (isDark) Color.Black else Color.White, 0.14f)
    } else {
        Color(preset.backgroundMidArgb)
    }
    val rawBgBottom = if (config.useCustomBackground) {
        lerp(Color(config.customBackgroundArgb), Color.Black, if (isDark) 0.48f else 0.09f)
    } else {
        Color(preset.backgroundBottomArgb)
    }

    val bgTop = when {
        !isDark && preset.isDarkDefault && !config.useCustomBackground ->
            lerp(rawBgTop, Color(0xFFF6F8FC), 0.88f)
        isDark && !preset.isDarkDefault && !config.useCustomBackground ->
            if (preset == ThemePreset.WHITE_LIQUID_GLASS) Color(0xFF141821) else Color(0xFF14161B)
        else -> rawBgTop
    }
    val bgMid = when {
        !isDark && preset.isDarkDefault && !config.useCustomBackground ->
            lerp(rawBgMid, Color(0xFFEDF2FA), 0.90f)
        isDark && !preset.isDarkDefault && !config.useCustomBackground ->
            if (preset == ThemePreset.WHITE_LIQUID_GLASS) Color(0xFF0E1118) else Color(0xFF0E1014)
        else -> rawBgMid
    }
    val bgBottom = when {
        !isDark && preset.isDarkDefault && !config.useCustomBackground ->
            lerp(rawBgBottom, Color(0xFFE3EAF4), 0.90f)
        isDark && !preset.isDarkDefault && !config.useCustomBackground ->
            Color(0xFF07080C)
        else -> rawBgBottom
    }

    val rawAccent = if (config.useCustomAccent) Color(config.customAccentArgb) else Color(preset.accentArgb)
    val accent = when {
        // Ensure bright neon/silver accents stay legible on light mode, and dark ink accents stay crisp on dark mode
        !isDark && ColorUtils.calculateLuminance(rawAccent.toArgb()) > 0.62 ->
            lerp(rawAccent, Color(0xFF0F172A), 0.45f)
        isDark && ColorUtils.calculateLuminance(rawAccent.toArgb()) < 0.08 ->
            Color(0xFFE2E8F0)
        else -> rawAccent
    }
    val onAccent = if (ColorUtils.calculateLuminance(accent.toArgb()) > 0.42) {
        Color(0xFF0F172A)
    } else {
        Color.White
    }

    val rawSecondary = if (config.useCustomAccent) {
        lerp(accent, Color(0xFF38BDF8), 0.35f)
    } else {
        Color(preset.secondaryAccentArgb)
    }
    val secondaryAccent = when {
        !isDark && ColorUtils.calculateLuminance(rawSecondary.toArgb()) > 0.68 ->
            lerp(rawSecondary, Color(0xFF334155), 0.45f)
        isDark && ColorUtils.calculateLuminance(rawSecondary.toArgb()) < 0.08 ->
            Color(0xFF94A3B8)
        else -> rawSecondary
    }
    val glowColor = if (config.useCustomAccent) accent else Color(preset.glowArgb)

    val textPrimary = if (isDark) Color(0xFFF6F7FB) else Color(0xFF0F172A)
    val textSecondary = if (isDark) Color(0xFFB4BCD0) else Color(0xFF475569)

    val baseSurface = if (isDark) {
        if (preset == ThemePreset.MIDNIGHT_BLACK_GLASS) Color(0xFF14151B)
        else if (!preset.isDarkDefault) Color(0xFF1A1E29)
        else Color(preset.surfaceArgb)
    } else {
        Color.White
    }

    val cardAlpha = config.cardTransparency.coerceIn(0.08f, 0.78f)
    val lightAlpha = when (preset) {
        ThemePreset.WHITE_LIQUID_GLASS -> (cardAlpha + 0.52f).coerceAtMost(0.90f)
        ThemePreset.MINIMAL_FROST -> (cardAlpha + 0.46f).coerceAtMost(0.88f)
        else -> (cardAlpha + 0.38f).coerceAtMost(0.88f)
    }
    val glassCardColor = baseSurface.copy(alpha = if (isDark) cardAlpha else lightAlpha)

    val glassBorderColor = if (isDark) {
        Color.White.copy(alpha = (0.14f + config.glowIntensity * 0.14f).coerceAtMost(0.34f))
    } else {
        if (preset == ThemePreset.WHITE_LIQUID_GLASS) {
            Color.White.copy(alpha = 0.92f)
        } else {
            Color.White.copy(alpha = 0.80f)
        }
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
        onAccent = onAccent,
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
                onPrimary = tokens.onAccent,
                primaryContainer = tokens.accent.copy(alpha = 0.24f),
                onPrimaryContainer = tokens.textPrimary,
                secondary = tokens.secondaryAccent,
                onSecondary = tokens.onAccent,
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
                onPrimary = tokens.onAccent,
                primaryContainer = tokens.accent.copy(alpha = 0.14f),
                onPrimaryContainer = tokens.textPrimary,
                secondary = tokens.secondaryAccent,
                onSecondary = Color.White,
                secondaryContainer = tokens.secondaryAccent.copy(alpha = 0.14f),
                onSecondaryContainer = tokens.textPrimary,
                tertiary = tokens.glowColor,
                background = tokens.bgBottom,
                onBackground = tokens.textPrimary,
                surface = Color.White.copy(alpha = 0.88f),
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
