package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

enum class NoorThemePack(
    val id: String,
    val arabicName: String,
    val subtitle: String,
    val swatchPrimary: Color,
    val swatchContainer: Color
) {
    OLED_GOLD(
        id = "oled_gold",
        arabicName = "OLED ذهبي",
        subtitle = "أسود نقي مع لمسة ذهبية هادئة",
        swatchPrimary = GoldPrimary,
        swatchContainer = GoldPrimaryContainer
    ),
    NIGHT_EMERALD(
        id = "night_emerald",
        arabicName = "زمردي ليلي",
        subtitle = "سكينة خضراء متوازنة للعين",
        swatchPrimary = EmeraldPrimary,
        swatchContainer = EmeraldPrimaryContainer
    ),
    HIGH_CONTRAST_MONO(
        id = "high_contrast_mono",
        arabicName = "أحادي عالي التباين",
        subtitle = "أقصى وضوح وأقل استهلاك للطاقة",
        swatchPrimary = MonoPrimary,
        swatchContainer = MonoPrimaryContainer
    ),
    MIDNIGHT_SAPPHIRE(
        id = "midnight_sapphire",
        arabicName = "ياقوتي ليلي",
        subtitle = "أزرق سماوي هادئ مع توهج زجاجي",
        swatchPrimary = SapphirePrimary,
        swatchContainer = SapphirePrimaryContainer
    ),
    WARM_AMBER(
        id = "warm_amber",
        arabicName = "عنبري دافئ",
        subtitle = "دفء مسائي مريح للعين على OLED",
        swatchPrimary = AmberPrimary,
        swatchContainer = AmberPrimaryContainer
    );

    companion object {
        fun fromId(id: String?): NoorThemePack =
            entries.firstOrNull { it.id == id } ?: OLED_GOLD
    }
}

/**
 * Runtime visual intensity configuration driven by the active PerformanceProfile
 * and Soft Glass Glow feature toggles.
 */
data class NoorVisualConfig(
    val softGlassEnabled: Boolean = true,
    val glowIntensity: Float = 1.0f,       // 0.0f..1.0f
    val animationsEnabled: Boolean = true,
    val nightDimOverlay: Boolean = false
)

val LocalNoorVisualConfig = staticCompositionLocalOf { NoorVisualConfig() }

private val OledGoldColorScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = GoldOnPrimary,
    primaryContainer = GoldPrimaryContainer,
    onPrimaryContainer = GoldOnPrimaryContainer,
    secondary = GoldSecondary,
    onSecondary = OledBlack,
    secondaryContainer = GoldSurfaceHigh,
    onSecondaryContainer = GoldOnSurface,
    tertiary = GoldTertiary,
    onTertiary = OledBlack,
    background = GoldBackground,
    onBackground = GoldOnSurface,
    surface = GoldSurface,
    onSurface = GoldOnSurface,
    surfaceVariant = GoldSurfaceMid,
    onSurfaceVariant = GoldOnSurfaceVariant,
    surfaceContainerLowest = OledBlack,
    surfaceContainerLow = GoldSurfaceLow,
    surfaceContainer = GoldSurfaceMid,
    surfaceContainerHigh = GoldSurfaceHigh,
    surfaceContainerHighest = Color(0xFF232833),
    outline = GoldOutline,
    outlineVariant = GoldOutlineVariant,
    error = GoldError,
    onError = OledBlack
)

private val NightEmeraldColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = EmeraldOnPrimaryContainer,
    secondary = EmeraldSecondary,
    onSecondary = OledBlack,
    secondaryContainer = EmeraldSurfaceHigh,
    onSecondaryContainer = EmeraldOnSurface,
    tertiary = EmeraldTertiary,
    onTertiary = OledBlack,
    background = EmeraldBackground,
    onBackground = EmeraldOnSurface,
    surface = EmeraldSurface,
    onSurface = EmeraldOnSurface,
    surfaceVariant = EmeraldSurfaceMid,
    onSurfaceVariant = EmeraldOnSurfaceVariant,
    surfaceContainerLowest = OledBlack,
    surfaceContainerLow = EmeraldSurfaceLow,
    surfaceContainer = EmeraldSurfaceMid,
    surfaceContainerHigh = EmeraldSurfaceHigh,
    surfaceContainerHighest = Color(0xFF1F3129),
    outline = EmeraldOutline,
    outlineVariant = EmeraldOutlineVariant,
    error = EmeraldError,
    onError = OledBlack
)

private val HighContrastMonoColorScheme = darkColorScheme(
    primary = MonoPrimary,
    onPrimary = MonoOnPrimary,
    primaryContainer = MonoPrimaryContainer,
    onPrimaryContainer = MonoOnPrimaryContainer,
    secondary = MonoSecondary,
    onSecondary = OledBlack,
    secondaryContainer = MonoSurfaceHigh,
    onSecondaryContainer = MonoOnSurface,
    tertiary = MonoTertiary,
    onTertiary = OledBlack,
    background = MonoBackground,
    onBackground = MonoOnSurface,
    surface = MonoSurface,
    onSurface = MonoOnSurface,
    surfaceVariant = MonoSurfaceMid,
    onSurfaceVariant = MonoOnSurfaceVariant,
    surfaceContainerLowest = OledBlack,
    surfaceContainerLow = MonoSurfaceLow,
    surfaceContainer = MonoSurfaceMid,
    surfaceContainerHigh = MonoSurfaceHigh,
    surfaceContainerHighest = Color(0xFF323232),
    outline = MonoOutline,
    outlineVariant = MonoOutlineVariant,
    error = MonoError,
    onError = OledBlack
)

private val MidnightSapphireColorScheme = darkColorScheme(
    primary = SapphirePrimary,
    onPrimary = SapphireOnPrimary,
    primaryContainer = SapphirePrimaryContainer,
    onPrimaryContainer = SapphireOnPrimaryContainer,
    secondary = SapphireSecondary,
    onSecondary = OledBlack,
    secondaryContainer = SapphireSurfaceHigh,
    onSecondaryContainer = SapphireOnSurface,
    tertiary = SapphireTertiary,
    onTertiary = OledBlack,
    background = SapphireBackground,
    onBackground = SapphireOnSurface,
    surface = SapphireSurface,
    onSurface = SapphireOnSurface,
    surfaceVariant = SapphireSurfaceMid,
    onSurfaceVariant = SapphireOnSurfaceVariant,
    surfaceContainerLowest = OledBlack,
    surfaceContainerLow = SapphireSurfaceLow,
    surfaceContainer = SapphireSurfaceMid,
    surfaceContainerHigh = SapphireSurfaceHigh,
    surfaceContainerHighest = Color(0xFF1E304A),
    outline = SapphireOutline,
    outlineVariant = SapphireOutlineVariant,
    error = SapphireError,
    onError = OledBlack
)

private val WarmAmberColorScheme = darkColorScheme(
    primary = AmberPrimary,
    onPrimary = AmberOnPrimary,
    primaryContainer = AmberPrimaryContainer,
    onPrimaryContainer = AmberOnPrimaryContainer,
    secondary = AmberSecondary,
    onSecondary = OledBlack,
    secondaryContainer = AmberSurfaceHigh,
    onSecondaryContainer = AmberOnSurface,
    tertiary = AmberTertiary,
    onTertiary = OledBlack,
    background = AmberBackground,
    onBackground = AmberOnSurface,
    surface = AmberSurface,
    onSurface = AmberOnSurface,
    surfaceVariant = AmberSurfaceMid,
    onSurfaceVariant = AmberOnSurfaceVariant,
    surfaceContainerLowest = OledBlack,
    surfaceContainerLow = AmberSurfaceLow,
    surfaceContainer = AmberSurfaceMid,
    surfaceContainerHigh = AmberSurfaceHigh,
    surfaceContainerHighest = Color(0xFF362411),
    outline = AmberOutline,
    outlineVariant = AmberOutlineVariant,
    error = AmberError,
    onError = OledBlack
)

val NoorShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

fun colorSchemeFor(pack: NoorThemePack): ColorScheme = when (pack) {
    NoorThemePack.OLED_GOLD -> OledGoldColorScheme
    NoorThemePack.NIGHT_EMERALD -> NightEmeraldColorScheme
    NoorThemePack.HIGH_CONTRAST_MONO -> HighContrastMonoColorScheme
    NoorThemePack.MIDNIGHT_SAPPHIRE -> MidnightSapphireColorScheme
    NoorThemePack.WARM_AMBER -> WarmAmberColorScheme
}

@Composable
fun MyApplicationTheme(
    themePack: NoorThemePack = NoorThemePack.OLED_GOLD,
    visualConfig: NoorVisualConfig = NoorVisualConfig(),
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalNoorVisualConfig provides visualConfig
    ) {
        MaterialTheme(
            colorScheme = colorSchemeFor(themePack),
            typography = NoorTypography,
            shapes = NoorShapes,
            content = content
        )
    }
}
