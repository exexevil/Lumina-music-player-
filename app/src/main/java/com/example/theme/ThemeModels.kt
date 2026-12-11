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
    ANIME_PURPLE(
        displayName = "Anime Purple",
        tagline = "Dreamy violet & neon sakura aura",
        isDarkDefault = true,
        backgroundTopArgb = 0xFF28124D,
        backgroundMidArgb = 0xFF1A0E36,
        backgroundBottomArgb = 0xFF0C071A,
        surfaceArgb = 0xFF2A184A,
        accentArgb = 0xFFB66DFF,
        secondaryAccentArgb = 0xFFFF6EC7,
        glowArgb = 0xFF9D4EDD,
        onBackgroundArgb = 0xFFF7F2FF,
        onSurfaceMutedArgb = 0xFFC2B2E0
    ),
    NEON_CYBERPUNK(
        displayName = "Neon Cyberpunk",
        tagline = "Dark obsidian with cyan & hot pink",
        isDarkDefault = true,
        backgroundTopArgb = 0xFF0D0E26,
        backgroundMidArgb = 0xFF140B29,
        backgroundBottomArgb = 0xFF060711,
        surfaceArgb = 0xFF151836,
        accentArgb = 0xFF00E5FF,
        secondaryAccentArgb = 0xFFFF2E93,
        glowArgb = 0xFF00E5FF,
        onBackgroundArgb = 0xFFF2FBFF,
        onSurfaceMutedArgb = 0xFF9AB8D9
    ),
    AURORA_GLASS(
        displayName = "Aurora Glass",
        tagline = "Emerald, sapphire & violet borealis",
        isDarkDefault = true,
        backgroundTopArgb = 0xFF0E303D,
        backgroundMidArgb = 0xFF17204A,
        backgroundBottomArgb = 0xFF0B1024,
        surfaceArgb = 0xFF172D45,
        accentArgb = 0xFF3EF2B6,
        secondaryAccentArgb = 0xFF7A6CFF,
        glowArgb = 0xFF2ED9C3,
        onBackgroundArgb = 0xFFF0FFF9,
        onSurfaceMutedArgb = 0xFFA6CAD6
    ),
    MIDNIGHT_BLACK(
        displayName = "Midnight Black",
        tagline = "Deep charcoal luxury minimalism",
        isDarkDefault = true,
        backgroundTopArgb = 0xFF181822,
        backgroundMidArgb = 0xFF0F1016,
        backgroundBottomArgb = 0xFF07070A,
        surfaceArgb = 0xFF1B1C24,
        accentArgb = 0xFF8C7BFF,
        secondaryAccentArgb = 0xFF4CC9F0,
        glowArgb = 0xFF7B61FF,
        onBackgroundArgb = 0xFFF4F5FA,
        onSurfaceMutedArgb = 0xFFA1A4B8
    ),
    OCEAN_BLUE(
        displayName = "Ocean Blue",
        tagline = "Translucent sapphire liquid depth",
        isDarkDefault = true,
        backgroundTopArgb = 0xFF0A2E5C,
        backgroundMidArgb = 0xFF0C2042,
        backgroundBottomArgb = 0xFF040D1E,
        surfaceArgb = 0xFF11315E,
        accentArgb = 0xFF38BDF8,
        secondaryAccentArgb = 0xFF60A5FA,
        glowArgb = 0xFF0EA5E9,
        onBackgroundArgb = 0xFFF0F9FF,
        onSurfaceMutedArgb = 0xFFA3C7E8
    ),
    ROSE_PINK(
        displayName = "Rose Pink",
        tagline = "Velvet rose & lavender gradients",
        isDarkDefault = true,
        backgroundTopArgb = 0xFF4A153B,
        backgroundMidArgb = 0xFF2D123B,
        backgroundBottomArgb = 0xFF14081D,
        surfaceArgb = 0xFF3F1A42,
        accentArgb = 0xFFFF6B9E,
        secondaryAccentArgb = 0xFFC084FC,
        glowArgb = 0xFFF43F5E,
        onBackgroundArgb = 0xFFFFF1F6,
        onSurfaceMutedArgb = 0xFFE3B2CB
    ),
    LIQUID_GLASS(
        displayName = "Liquid Glass",
        tagline = "Refractive frosted floating prisms",
        isDarkDefault = true,
        backgroundTopArgb = 0xFF2E3B6E,
        backgroundMidArgb = 0xFF1F2752,
        backgroundBottomArgb = 0xFF11152E,
        surfaceArgb = 0xFF39487A,
        accentArgb = 0xFF93C5FD,
        secondaryAccentArgb = 0xFFE0B3FF,
        glowArgb = 0xFFA5B4FC,
        onBackgroundArgb = 0xFFFFFFFF,
        onSurfaceMutedArgb = 0xFFC8D3F5
    ),
    AMOLED_DARK(
        displayName = "AMOLED Dark",
        tagline = "True #000000 OLED with crisp accent",
        isDarkDefault = true,
        backgroundTopArgb = 0xFF000000,
        backgroundMidArgb = 0xFF000000,
        backgroundBottomArgb = 0xFF000000,
        surfaceArgb = 0xFF101014,
        accentArgb = 0xFFA855F7,
        secondaryAccentArgb = 0xFF22D3EE,
        glowArgb = 0xFF9333EA,
        onBackgroundArgb = 0xFFFFFFFF,
        onSurfaceMutedArgb = 0xFF9E9EB0
    ),
    MINIMAL_WHITE(
        displayName = "Minimal White",
        tagline = "Airy frosted pearl daylight studio",
        isDarkDefault = false,
        backgroundTopArgb = 0xFFF2EEFF,
        backgroundMidArgb = 0xFFEBEFF9,
        backgroundBottomArgb = 0xFFE2E6F3,
        surfaceArgb = 0xFFFFFFFF,
        accentArgb = 0xFF6D28D9,
        secondaryAccentArgb = 0xFFEC4899,
        glowArgb = 0xFF8B5CF6,
        onBackgroundArgb = 0xFF151324,
        onSurfaceMutedArgb = 0xFF5D5975
    ),
    SUNSET_GLOW(
        displayName = "Sunset Glow",
        tagline = "Amber dusk, coral pink & twilight",
        isDarkDefault = true,
        backgroundTopArgb = 0xFF4F1D3A,
        backgroundMidArgb = 0xFF38163A,
        backgroundBottomArgb = 0xFF170B22,
        surfaceArgb = 0xFF471E3E,
        accentArgb = 0xFFFF8A5B,
        secondaryAccentArgb = 0xFFFF4D8D,
        glowArgb = 0xFFFB7185,
        onBackgroundArgb = 0xFFFFF5F0,
        onSurfaceMutedArgb = 0xFFE5B5B5
    )
}

@Serializable
data class ThemeConfig(
    val preset: ThemePreset = ThemePreset.ANIME_PURPLE,
    val useCustomAccent: Boolean = false,
    val customAccentArgb: Long = 0xFFB66DFF,
    val useCustomBackground: Boolean = false,
    val customBackgroundArgb: Long = 0xFF120B24,
    val cardTransparency: Float = 0.24f,       // 0.08f .. 0.65f
    val glassBlurIntensity: Float = 0.72f,     // 0.0f .. 1.0f
    val glowIntensity: Float = 0.65f,          // 0.0f .. 1.0f
    val cornerRadiusDp: Float = 24f,           // 8f .. 32f
    val animationIntensity: Float = 0.85f,     // 0.0f .. 1.0f
    val isDarkMode: Boolean = true,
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
    val secondaryAccent: Color,
    val glowColor: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val cardRadiusDp: Float
)

val AccentPaletteOptions: List<Long> = listOf(
    0xFFB66DFF, // Neon Violet
    0xFF00E5FF, // Cyber Cyan
    0xFFFF4D8D, // Sakura Pink
    0xFF3EF2B6, // Aurora Mint
    0xFF38BDF8, // Ocean Sky
    0xFFFF8A5B, // Sunset Coral
    0xFFFACC15, // Gold Prism
    0xFF818CF8  // Periwinkle
)

val BackgroundPaletteOptions: List<Long> = listOf(
    0xFF120B24, // Deep Violet
    0xFF000000, // Pure AMOLED
    0xFF0A192F, // Abyssal Blue
    0xFF1D0D21, // Velvet Plum
    0xFF0D2129, // Deep Teal
    0xFF18181B, // Graphite
    0xFFEDE9FE, // Lavender Mist (Light)
    0xFFF8FAFC  // Frost White (Light)
)
