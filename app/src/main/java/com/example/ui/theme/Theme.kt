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
    val swatchContainer: Color,
    val accentHex: String,
    val overlayKeywords: List<String>
) {
    OLED_GOLD("oled_gold", "OLED ذهبي", "أسود نقي بلمسة ذهبية", GoldPrimary, GoldPrimaryContainer, "d4af6a", listOf("gold", "amber", "black", "oled")),
    NIGHT_EMERALD("night_emerald", "زمردي ليلي", "سكينة خضراء متوازنة", EmeraldPrimary, EmeraldPrimaryContainer, "34d399", listOf("emerald", "green", "teal", "oled")),
    HIGH_CONTRAST_MONO("high_contrast_mono", "أحادي التباين", "أقصى وضوح وأقل طاقة", MonoPrimary, MonoPrimaryContainer, "e5e7eb", listOf("mono", "gray", "black", "oled")),
    MIDNIGHT_SAPPHIRE("midnight_sapphire", "ياقوتي ليلي", "أزرق سماوي هادئ", SapphirePrimary, SapphirePrimaryContainer, "60a5fa", listOf("blue", "sapphire", "navy", "oled")),
    WARM_AMBER("warm_amber", "عنبري دافئ", "دفء مسائي مريح", AmberPrimary, AmberPrimaryContainer, "f59e0b", listOf("amber", "orange", "warm", "oled")),
    CRIMSON_OBSIDIAN("crimson_obsidian", "قرمزي سبجي", "أحمر ياقوتي حاد", Color(0xFFF87171), Color(0xFF451212), "f87171", listOf("red", "crimson", "dark", "oled")),
    ROYAL_AMETHYST("royal_amethyst", "جمشت ملكي", "بنفسجي زجاجي أنيق", Color(0xFFA78BFA), Color(0xFF2E1F5E), "a78bfa", listOf("purple", "violet", "dark", "oled")),
    ARCTIC_CYAN("arctic_cyan", "سماوي قطبي", "إشراقة ثلجية نظيفة", Color(0xFF22D3EE), Color(0xFF0A3A44), "22d3ee", listOf("cyan", "ice", "blue", "oled")),
    SAKURA_NIGHT("sakura_night", "ساكورا الليل", "وردي ليلي ناعم", Color(0xFFF472B6), Color(0xFF4C1432), "f472b6", listOf("pink", "rose", "dark", "oled")),
    DESERT_COPPER("desert_copper", "نحاسي صحراوي", "توهج غروب نحاسي", Color(0xFFFB923C), Color(0xFF4B230B), "fb923c", listOf("copper", "orange", "warm", "oled")),
    CYBER_LIME("cyber_lime", "ليموني رقمي", "أخضر تيرمينال حاد", Color(0xFFA3E635), Color(0xFF284208), "a3e635", listOf("lime", "green", "dark", "oled")),
    DEEP_TEAL("deep_teal", "فيروزي عميق", "هدوء بحري متوازن", Color(0xFF2DD4BF), Color(0xFF0B3C36), "2dd4bf", listOf("teal", "cyan", "green", "oled")),
    COBALT_XMB("cobalt_xmb", "كوبالت XMB", "طابع PlayStation كلاسيكي", Color(0xFF38BDF8), Color(0xFF0C3450), "38bdf8", listOf("cobalt", "blue", "xmb", "oled")),
    CHAMPAGNE_SILK("champagne_silk", "شامبانيا حريرية", "رملي دافئ راقٍ", Color(0xFFFDE68A), Color(0xFF423714), "fde68a", listOf("sand", "gold", "cream", "oled")),
    PLUM_VELVET("plum_velvet", "برقوقي مخملي", "أرجواني عميق فاخر", Color(0xFFE879F9), Color(0xFF491257), "e879f9", listOf("plum", "magenta", "purple", "oled")),
    SLATE_STEEL("slate_steel", "فولاذي أردوازي", "رمادي معدني محترف", Color(0xFF94A3B8), Color(0xFF243041), "94a3b8", listOf("slate", "steel", "gray", "oled")),
    FOREST_MOSS("forest_moss", "طحلب الغابة", "أخضر نباتي عميق", Color(0xFF4ADE80), Color(0xFF0E3D20), "4ade80", listOf("forest", "moss", "green", "oled")),
    INDIGO_NEBULA("indigo_nebula", "نيلي سديمي", "أزرق كوني مريح", Color(0xFF818CF8), Color(0xFF212966), "818cf8", listOf("indigo", "blue", "purple", "oled")),
    CORAL_HORIZON("coral_horizon", "مرجاني الأفق", "مرجاني دافئ مشرق", Color(0xFFFF785A), Color(0xFF4F1D10), "ff785a", listOf("coral", "orange", "red", "oled")),
    MINT_FROSTED("mint_frosted", "نعناعي صقيعي", "نعناعي بارد ومشرق", Color(0xFF6EE7B7), Color(0xFF113F2E), "6ee7b7", listOf("mint", "green", "teal", "oled"));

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
    val glowIntensity: Float = 1.0f,
    val animationsEnabled: Boolean = true,
    val nightDimOverlay: Boolean = false
)

val LocalNoorVisualConfig = staticCompositionLocalOf { NoorVisualConfig() }

private val OledGoldColorScheme = darkColorScheme(
    primary = GoldPrimary, onPrimary = GoldOnPrimary, primaryContainer = GoldPrimaryContainer,
    onPrimaryContainer = GoldOnPrimaryContainer, secondary = GoldSecondary, onSecondary = OledBlack,
    secondaryContainer = GoldSurfaceHigh, onSecondaryContainer = GoldOnSurface, tertiary = GoldTertiary,
    onTertiary = OledBlack, background = GoldBackground, onBackground = GoldOnSurface,
    surface = GoldSurface, onSurface = GoldOnSurface, surfaceVariant = GoldSurfaceMid,
    onSurfaceVariant = GoldOnSurfaceVariant, surfaceContainerLowest = OledBlack,
    surfaceContainerLow = GoldSurfaceLow, surfaceContainer = GoldSurfaceMid,
    surfaceContainerHigh = GoldSurfaceHigh, surfaceContainerHighest = Color(0xFF232833),
    outline = GoldOutline, outlineVariant = GoldOutlineVariant, error = GoldError, onError = OledBlack
)

private val NightEmeraldColorScheme = darkColorScheme(
    primary = EmeraldPrimary, onPrimary = EmeraldOnPrimary, primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = EmeraldOnPrimaryContainer, secondary = EmeraldSecondary, onSecondary = OledBlack,
    secondaryContainer = EmeraldSurfaceHigh, onSecondaryContainer = EmeraldOnSurface, tertiary = EmeraldTertiary,
    onTertiary = OledBlack, background = EmeraldBackground, onBackground = EmeraldOnSurface,
    surface = EmeraldSurface, onSurface = EmeraldOnSurface, surfaceVariant = EmeraldSurfaceMid,
    onSurfaceVariant = EmeraldOnSurfaceVariant, surfaceContainerLowest = OledBlack,
    surfaceContainerLow = EmeraldSurfaceLow, surfaceContainer = EmeraldSurfaceMid,
    surfaceContainerHigh = EmeraldSurfaceHigh, surfaceContainerHighest = Color(0xFF1F3129),
    outline = EmeraldOutline, outlineVariant = EmeraldOutlineVariant, error = EmeraldError, onError = OledBlack
)

private val HighContrastMonoColorScheme = darkColorScheme(
    primary = MonoPrimary, onPrimary = MonoOnPrimary, primaryContainer = MonoPrimaryContainer,
    onPrimaryContainer = MonoOnPrimaryContainer, secondary = MonoSecondary, onSecondary = OledBlack,
    secondaryContainer = MonoSurfaceHigh, onSecondaryContainer = MonoOnSurface, tertiary = MonoTertiary,
    onTertiary = OledBlack, background = MonoBackground, onBackground = MonoOnSurface,
    surface = MonoSurface, onSurface = MonoOnSurface, surfaceVariant = MonoSurfaceMid,
    onSurfaceVariant = MonoOnSurfaceVariant, surfaceContainerLowest = OledBlack,
    surfaceContainerLow = MonoSurfaceLow, surfaceContainer = MonoSurfaceMid,
    surfaceContainerHigh = MonoSurfaceHigh, surfaceContainerHighest = Color(0xFF323232),
    outline = MonoOutline, outlineVariant = MonoOutlineVariant, error = MonoError, onError = OledBlack
)

private val MidnightSapphireColorScheme = darkColorScheme(
    primary = SapphirePrimary, onPrimary = SapphireOnPrimary, primaryContainer = SapphirePrimaryContainer,
    onPrimaryContainer = SapphireOnPrimaryContainer, secondary = SapphireSecondary, onSecondary = OledBlack,
    secondaryContainer = SapphireSurfaceHigh, onSecondaryContainer = SapphireOnSurface, tertiary = SapphireTertiary,
    onTertiary = OledBlack, background = SapphireBackground, onBackground = SapphireOnSurface,
    surface = SapphireSurface, onSurface = SapphireOnSurface, surfaceVariant = SapphireSurfaceMid,
    onSurfaceVariant = SapphireOnSurfaceVariant, surfaceContainerLowest = OledBlack,
    surfaceContainerLow = SapphireSurfaceLow, surfaceContainer = SapphireSurfaceMid,
    surfaceContainerHigh = SapphireSurfaceHigh, surfaceContainerHighest = Color(0xFF1E304A),
    outline = SapphireOutline, outlineVariant = SapphireOutlineVariant, error = SapphireError, onError = OledBlack
)

private val WarmAmberColorScheme = darkColorScheme(
    primary = AmberPrimary, onPrimary = AmberOnPrimary, primaryContainer = AmberPrimaryContainer,
    onPrimaryContainer = AmberOnPrimaryContainer, secondary = AmberSecondary, onSecondary = OledBlack,
    secondaryContainer = AmberSurfaceHigh, onSecondaryContainer = AmberOnSurface, tertiary = AmberTertiary,
    onTertiary = OledBlack, background = AmberBackground, onBackground = AmberOnSurface,
    surface = AmberSurface, onSurface = AmberOnSurface, surfaceVariant = AmberSurfaceMid,
    onSurfaceVariant = AmberOnSurfaceVariant, surfaceContainerLowest = OledBlack,
    surfaceContainerLow = AmberSurfaceLow, surfaceContainer = AmberSurfaceMid,
    surfaceContainerHigh = AmberSurfaceHigh, surfaceContainerHighest = Color(0xFF362411),
    outline = AmberOutline, outlineVariant = AmberOutlineVariant, error = AmberError, onError = OledBlack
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
    NoorThemePack.CRIMSON_OBSIDIAN -> CrimsonObsidianScheme
    NoorThemePack.ROYAL_AMETHYST -> RoyalAmethystScheme
    NoorThemePack.ARCTIC_CYAN -> ArcticCyanScheme
    NoorThemePack.SAKURA_NIGHT -> SakuraNightScheme
    NoorThemePack.DESERT_COPPER -> DesertCopperScheme
    NoorThemePack.CYBER_LIME -> CyberLimeScheme
    NoorThemePack.DEEP_TEAL -> DeepTealScheme
    NoorThemePack.COBALT_XMB -> CobaltXmbScheme
    NoorThemePack.CHAMPAGNE_SILK -> ChampagneSilkScheme
    NoorThemePack.PLUM_VELVET -> PlumVelvetScheme
    NoorThemePack.SLATE_STEEL -> SlateSteelScheme
    NoorThemePack.FOREST_MOSS -> ForestMossScheme
    NoorThemePack.INDIGO_NEBULA -> IndigoNebulaScheme
    NoorThemePack.CORAL_HORIZON -> CoralHorizonScheme
    NoorThemePack.MINT_FROSTED -> MintFrostedScheme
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
