package com.example.theme

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable

@Serializable
enum class ThemePreset(
    val displayName: String,
    val tagline: String,
    val isDarkDefault: Boolean,
    val backgroundTopArgb: Long,
    val backgroundMidArgb: Long,
    val backgroundBottomArgb: Long,
    val surfaceArgb: Long,
    val accentArgb: Long,
    val secondaryAccentArgb: Long,
    val glowArgb: Long,
    val onBackgroundArgb: Long,
    val onSurfaceMutedArgb: Long
) {
    WHITE_LIQUID_GLASS(
        displayName = "White Liquid Glass",
        tagline = "Pure frosted white glass with soft reflections",
        isDarkDefault = false,
        backgroundTopArgb = 0xFFF9FBFF,
        backgroundMidArgb = 0xFFF1F5FB,
        backgroundBottomArgb = 0xFFE5ECF7,
        surfaceArgb = 0xFFFFFFFF,
        accentArgb = 0xFF1E293B,
        secondaryAccentArgb = 0xFF64748B,
        glowArgb = 0xFFFFFFFF,
        onBackgroundArgb = 0xFF0F172A,
        onSurfaceMutedArgb = 0xFF475569
    ),
    CYBERPUNK(
        displayName = "Cyberpunk",
        tagline = "Dark obsidian with neon cyan & electric purple",
        isDarkDefault = true,
        backgroundTopArgb = 0xFF0C0A24,
        backgroundMidArgb = 0xFF130B2E,
        backgroundBottomArgb = 0xFF05050E,
        surfaceArgb = 0xFF161534,
        accentArgb = 0xFF00F0FF,
        secondaryAccentArgb = 0xFFC026D3,
        glowArgb = 0xFF00F0FF,
        onBackgroundArgb = 0xFFF2FBFF,
        onSurfaceMutedArgb = 0xFF9AB8D9
    ),
    MIDNIGHT_BLACK_GLASS(
        displayName = "Midnight Black Glass",
        tagline = "Deep black smoky glass & silver highlights",
        isDarkDefault = true,
        backgroundTopArgb = 0xFF0B0C10,
        backgroundMidArgb = 0xFF050507,
        backgroundBottomArgb = 0xFF000000,
        surfaceArgb = 0xFF15161C,
        accentArgb = 0xFFE2E8F0,
        secondaryAccentArgb = 0xFF94A3B8,
        glowArgb = 0xFFCBD5E1,
        onBackgroundArgb = 0xFFF8FAFC,
        onSurfaceMutedArgb = 0xFF9CA3AF
    ),
    OCEAN_GLASS(
        displayName = "Ocean Glass",
        tagline = "Deep abyssal blue & luminous cyan waves",
        isDarkDefault = true,
        backgroundTopArgb = 0xFF092A54,
        backgroundMidArgb = 0xFF071C3B,
        backgroundBottomArgb = 0xFF030D1E,
        surfaceArgb = 0xFF0F2E57,
        accentArgb = 0xFF22D3EE,
        secondaryAccentArgb = 0xFF38BDF8,
        glowArgb = 0xFF0EA5E9,
        onBackgroundArgb = 0xFFF0F9FF,
        onSurfaceMutedArgb = 0xFFA3C7E8
    ),
    AURORA_GLASS(
        displayName = "Aurora Glass",
        tagline = "Purple, blue & teal northern lights glow",
        isDarkDefault = true,
        backgroundTopArgb = 0xFF1D1548,
        backgroundMidArgb = 0xFF10284A,
        backgroundBottomArgb = 0xFF081B29,
        surfaceArgb = 0xFF182C4A,
        accentArgb = 0xFF2DD4BF,
        secondaryAccentArgb = 0xFFA78BFA,
        glowArgb = 0xFF38BDF8,
        onBackgroundArgb = 0xFFF0FFF9,
        onSurfaceMutedArgb = 0xFFA6CAD6
    ),
    EMERALD_GLASS(
        displayName = "Emerald Glass",
        tagline = "Deep emerald depths with soft jade reflections",
        isDarkDefault = true,
        backgroundTopArgb = 0xFF062E23,
        backgroundMidArgb = 0xFF051E17,
        backgroundBottomArgb = 0xFF020D0A,
        surfaceArgb = 0xFF0B2F25,
        accentArgb = 0xFF34D399,
        secondaryAccentArgb = 0xFF6EE7B7,
        glowArgb = 0xFF10B981,
        onBackgroundArgb = 0xFFECFDF5,
        onSurfaceMutedArgb = 0xFFA7F3D0
    ),
    ROSE_GOLD_GLASS(
        displayName = "Rose Gold Glass",
        tagline = "Warm rose-gold shimmer & metallic blush",
        isDarkDefault = true,
        backgroundTopArgb = 0xFF2F1922,
        backgroundMidArgb = 0xFF201017,
        backgroundBottomArgb = 0xFF11070C,
        surfaceArgb = 0xFF361D26,
        accentArgb = 0xFFF4A29E,
        secondaryAccentArgb = 0xFFFDE2D6,
        glowArgb = 0xFFE88D89,
        onBackgroundArgb = 0xFFFFF5F5,
        onSurfaceMutedArgb = 0xFFE5B8BE
    ),
    MINIMAL_FROST(
        displayName = "Minimal Frost",
        tagline = "Clean neutral frost, calm & distraction-free",
        isDarkDefault = false,
        backgroundTopArgb = 0xFFF4F5F7,
        backgroundMidArgb = 0xFFECEEF2,
        backgroundBottomArgb = 0xFFE4E7ED,
        surfaceArgb = 0xFFFAFAFC,
        accentArgb = 0xFF334155,
        secondaryAccentArgb = 0xFF64748B,
        glowArgb = 0xFFCBD5E1,
        onBackgroundArgb = 0xFF111827,
        onSurfaceMutedArgb = 0xFF6B7280
    )
}

@Serializable
enum class NavBarPosition(val label: String) {
    BOTTOM("Bottom"),
    TOP("Top")
}

@Serializable
enum class NavBarStyle(val label: String) {
    FLOATING("Floating"),
    ATTACHED("Attached")
}

@Serializable
enum class NavBarBackgroundStyle(val label: String) {
    ADAPTIVE_FROST("Frosted Glass"),
    PURE_WHITE_GLASS("White Glass"),
    SMOKED_DARK("Smoked Dark"),
    ACCENT_TINT("Accent Tinted"),
    CRYSTAL_CLEAR("Crystal Clear")
}

@Serializable
enum class NavActiveIconStyle(val label: String) {
    FILLED_GLOW("Filled + Glow"),
    SOLID_BADGE("Solid Pill"),
    NEON_RING("Halo Ring"),
    ICON_ONLY("Icon Only")
}

@Serializable
data class NavigationConfig(
    val position: NavBarPosition = NavBarPosition.BOTTOM,
    val style: NavBarStyle = NavBarStyle.FLOATING,
    val transparency: Float = 0.78f,
    val blurIntensity: Float = 0.78f,
    val cornerRadiusDp: Float = 32f,
    val heightDp: Float = 64f,
    val indicatorScale: Float = 1.0f,
    val animationSpeed: Float = 1.0f,
    val reflectionIntensity: Float = 0.75f,
    val iconSizeDp: Float = 22f,
    val backgroundStyle: NavBarBackgroundStyle = NavBarBackgroundStyle.ADAPTIVE_FROST,
    val activeIconStyle: NavActiveIconStyle = NavActiveIconStyle.FILLED_GLOW,
    val isVisible: Boolean = true
)

@Serializable
data class ThemeConfig(
    val preset: ThemePreset = ThemePreset.WHITE_LIQUID_GLASS,
    val useCustomAccent: Boolean = false,
    val customAccentArgb: Long = 0xFF1E293B,
    val useCustomBackground: Boolean = false,
    val customBackgroundArgb: Long = 0xFFF9FBFF,
    val cardTransparency: Float = 0.24f,       // 0.08f .. 0.65f
    val glassBlurIntensity: Float = 0.72f,     // 0.0f .. 1.0f
    val glowIntensity: Float = 0.65f,          // 0.0f .. 1.0f
    val cornerRadiusDp: Float = 24f,           // 8f .. 32f
    val animationIntensity: Float = 0.85f,     // 0.0f .. 1.0f
    val isDarkMode: Boolean = false,
    val dynamicArtworkBackground: Boolean = true,
    val customWallpaperUri: String? = null,
    val reducedAnimations: Boolean = false
)

data class LuminaThemeTokens(
    val config: ThemeConfig,
    val isDark: Boolean,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val glassCardColor: Color,
    val glassBorderColor: Color,
    val accent: Color,
    val onAccent: Color,
    val secondaryAccent: Color,
    val glowColor: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val cardRadiusDp: Float
)

val AccentPaletteOptions: List<Long> = listOf(
    0xFF1E293B, // Obsidian Ink (White Glass)
    0xFF00F0FF, // Cyber Cyan
    0xFFA855F7, // Electric Purple
    0xFFE2E8F0, // Platinum Silver
    0xFF38BDF8, // Ocean Sky
    0xFF2DD4BF, // Aurora Teal
    0xFF34D399, // Emerald Jade
    0xFFF4A29E  // Rose Gold
)

val BackgroundPaletteOptions: List<Long> = listOf(
    0xFFF9FBFF, // Pure White Glass
    0xFFECEEF2, // Minimal Frost Mist
    0xFF0B0C10, // Midnight Black
    0xFF0C0A24, // Cyberpunk Night
    0xFF092A54, // Deep Ocean
    0xFF1D1548, // Aurora Indigo
    0xFF062E23, // Deep Emerald
    0xFF2F1922  // Warm Rose Plum
)


@Serializable
data class MiniPlayerSettings(
    val layout: String = "STANDARD",
    val background: String = "GLASS",
    val heightDp: Float = 76f,
    val cornerRadiusDp: Float = 24f,
    val horizontalPaddingDp: Float = 12f,
    val artworkSizeDp: Float = 48f,
    val artworkRounded: Boolean = true,
    val showTitle: Boolean = true,
    val showArtist: Boolean = true,
    val titleSizeSp: Float = 14f,
    val artistSizeSp: Float = 12f,
    val showPlayPause: Boolean = true,
    val showPrevious: Boolean = false,
    val showNext: Boolean = true,
    val showProgress: Boolean = true,
    val backgroundOpacity: Float = 0.84f,
    val customBackgroundArgb: Long = 0xFF20242E,
    val swipeUpEnabled: Boolean = true,
    val swipeDownEnabled: Boolean = false,
    val swipeLeftEnabled: Boolean = true,
    val swipeRightEnabled: Boolean = true
)
