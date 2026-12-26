package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Pure-OLED ColorScheme builder for the 15 additional themes in NoorOS 0.1.4
 * (total 20 distinct themes including the 5 original palettes in Color.kt).
 */
internal fun buildOledScheme(
    primary: Long,
    onPrimary: Long,
    primaryContainer: Long,
    onPrimaryContainer: Long,
    secondary: Long,
    tertiary: Long,
    surfaceTintBase: Long,
    onSurface: Long,
    onSurfaceVariant: Long,
    outline: Long,
    outlineVariant: Long,
    error: Long = 0xFFF28B82
): ColorScheme {
    val s0 = Color(surfaceTintBase)
    val sLow = Color(surfaceTintBase + 0x00050607L)
    val sMid = Color(surfaceTintBase + 0x000B0D0FL)
    val sHigh = Color(surfaceTintBase + 0x0013161AL)
    val sHighest = Color(surfaceTintBase + 0x001D2127L)
    return darkColorScheme(
        primary = Color(primary),
        onPrimary = Color(onPrimary),
        primaryContainer = Color(primaryContainer),
        onPrimaryContainer = Color(onPrimaryContainer),
        secondary = Color(secondary),
        onSecondary = OledBlack,
        secondaryContainer = sHigh,
        onSecondaryContainer = Color(onSurface),
        tertiary = Color(tertiary),
        onTertiary = OledBlack,
        background = OledBlack,
        onBackground = Color(onSurface),
        surface = s0,
        onSurface = Color(onSurface),
        surfaceVariant = sMid,
        onSurfaceVariant = Color(onSurfaceVariant),
        surfaceContainerLowest = OledBlack,
        surfaceContainerLow = sLow,
        surfaceContainer = sMid,
        surfaceContainerHigh = sHigh,
        surfaceContainerHighest = sHighest,
        outline = Color(outline),
        outlineVariant = Color(outlineVariant),
        error = Color(error),
        onError = OledBlack
    )
}

internal val CrimsonObsidianScheme = buildOledScheme(
    primary = 0xFFF87171, onPrimary = 0xFF2B0707, primaryContainer = 0xFF451212, onPrimaryContainer = 0xFFFECACA,
    secondary = 0xFFD9A3A3, tertiary = 0xFFFB923C, surfaceTintBase = 0xFF0A0506,
    onSurface = 0xFFFDF2F2, onSurfaceVariant = 0xFFD4B4B4, outline = 0xFF52282A, outlineVariant = 0xFF2E1618
)

internal val RoyalAmethystScheme = buildOledScheme(
    primary = 0xFFA78BFA, onPrimary = 0xFF1A0F3B, primaryContainer = 0xFF2E1F5E, onPrimaryContainer = 0xFFDDD6FE,
    secondary = 0xFFB8A9DC, tertiary = 0xFFF472B6, surfaceTintBase = 0xFF07050C,
    onSurface = 0xFFF5F3FF, onSurfaceVariant = 0xFFC5BBE0, outline = 0xFF3E3060, outlineVariant = 0xFF241B38
)

internal val ArcticCyanScheme = buildOledScheme(
    primary = 0xFF22D3EE, onPrimary = 0xFF022026, primaryContainer = 0xFF0A3A44, onPrimaryContainer = 0xFFA5F3FC,
    secondary = 0xFF8EC5CF, tertiary = 0xFF60A5FA, surfaceTintBase = 0xFF03090B,
    onSurface = 0xFFECFEFF, onSurfaceVariant = 0xFFA9CFD6, outline = 0xFF1D4852, outlineVariant = 0xFF122C32
)

internal val SakuraNightScheme = buildOledScheme(
    primary = 0xFFF472B6, onPrimary = 0xFF2E081C, primaryContainer = 0xFF4C1432, onPrimaryContainer = 0xFFFBCFE8,
    secondary = 0xFFD7A3BE, tertiary = 0xFFA78BFA, surfaceTintBase = 0xFF0B0509,
    onSurface = 0xFFFDF2F8, onSurfaceVariant = 0xFFD6B5C6, outline = 0xFF52283E, outlineVariant = 0xFF2E1622
)

internal val DesertCopperScheme = buildOledScheme(
    primary = 0xFFFB923C, onPrimary = 0xFF2B1202, primaryContainer = 0xFF4B230B, onPrimaryContainer = 0xFFFED7AA,
    secondary = 0xFFD4AC8D, tertiary = 0xFFFACC15, surfaceTintBase = 0xFF0A0603,
    onSurface = 0xFFFFF7ED, onSurfaceVariant = 0xFFD4BCA6, outline = 0xFF52331D, outlineVariant = 0xFF2E1C10
)

internal val CyberLimeScheme = buildOledScheme(
    primary = 0xFFA3E635, onPrimary = 0xFF162400, primaryContainer = 0xFF284208, onPrimaryContainer = 0xFFD9F99D,
    secondary = 0xFFB2CA8D, tertiary = 0xFF2DD4BF, surfaceTintBase = 0xFF060903,
    onSurface = 0xFFF7FEE7, onSurfaceVariant = 0xFFBED0A0, outline = 0xFF39501B, outlineVariant = 0xFF212E10
)

internal val DeepTealScheme = buildOledScheme(
    primary = 0xFF2DD4BF, onPrimary = 0xFF02221E, primaryContainer = 0xFF0B3C36, onPrimaryContainer = 0xFF99F6E4,
    secondary = 0xFF8CC0B9, tertiary = 0xFF38BDF8, surfaceTintBase = 0xFF030A09,
    onSurface = 0xFFF0FDFA, onSurfaceVariant = 0xFFA8CEC8, outline = 0xFF1F4B45, outlineVariant = 0xFF122E2A
)

internal val CobaltXmbScheme = buildOledScheme(
    primary = 0xFF38BDF8, onPrimary = 0xFF021E2E, primaryContainer = 0xFF0C3450, onPrimaryContainer = 0xFFBAE6FD,
    secondary = 0xFF8CBCD4, tertiary = 0xFF818CF8, surfaceTintBase = 0xFF03070D,
    onSurface = 0xFFF0F9FF, onSurfaceVariant = 0xFFAEC8DB, outline = 0xFF1E4460, outlineVariant = 0xFF12293A
)

internal val ChampagneSilkScheme = buildOledScheme(
    primary = 0xFFFDE68A, onPrimary = 0xFF261E02, primaryContainer = 0xFF423714, onPrimaryContainer = 0xFFFEF3C7,
    secondary = 0xFFCFC39E, tertiary = 0xFFD4AF6A, surfaceTintBase = 0xFF090805,
    onSurface = 0xFFFFFBEB, onSurfaceVariant = 0xFFD2CAAE, outline = 0xFF4B4229, outlineVariant = 0xFF2B2618
)

internal val PlumVelvetScheme = buildOledScheme(
    primary = 0xFFE879F9, onPrimary = 0xFF2A0533, primaryContainer = 0xFF491257, onPrimaryContainer = 0xFFF5D0FE,
    secondary = 0xFFCCA4D4, tertiary = 0xFF818CF8, surfaceTintBase = 0xFF09040C,
    onSurface = 0xFFFDF4FF, onSurfaceVariant = 0xFFCEB3D4, outline = 0xFF4F2458, outlineVariant = 0xFF2E1534
)

internal val SlateSteelScheme = buildOledScheme(
    primary = 0xFF94A3B8, onPrimary = 0xFF0F172A, primaryContainer = 0xFF243041, onPrimaryContainer = 0xFFE2E8F0,
    secondary = 0xFFA7B3C2, tertiary = 0xFF60A5FA, surfaceTintBase = 0xFF06080B,
    onSurface = 0xFFF1F5F9, onSurfaceVariant = 0xFFB5C0CE, outline = 0xFF334155, outlineVariant = 0xFF1E2633
)

internal val ForestMossScheme = buildOledScheme(
    primary = 0xFF4ADE80, onPrimary = 0xFF03210E, primaryContainer = 0xFF0E3D20, onPrimaryContainer = 0xFFBBF7D0,
    secondary = 0xFF94C5A3, tertiary = 0xFFA3E635, surfaceTintBase = 0xFF040A05,
    onSurface = 0xFFF0FDF4, onSurfaceVariant = 0xFFADCFB7, outline = 0xFF1F4B2F, outlineVariant = 0xFF122E1C
)

internal val IndigoNebulaScheme = buildOledScheme(
    primary = 0xFF818CF8, onPrimary = 0xFF0E133F, primaryContainer = 0xFF212966, onPrimaryContainer = 0xFFE0E7FF,
    secondary = 0xFFA5ACE0, tertiary = 0xFF38BDF8, surfaceTintBase = 0xFF05060D,
    onSurface = 0xFFEEF2FF, onSurfaceVariant = 0xFFB7BEE3, outline = 0xFF2E3768, outlineVariant = 0xFF1C2140
)

internal val CoralHorizonScheme = buildOledScheme(
    primary = 0xFFFF785A, onPrimary = 0xFF2E0B03, primaryContainer = 0xFF4F1D10, onPrimaryContainer = 0xFFFFD8CE,
    secondary = 0xFFD9A69A, tertiary = 0xFFFBBF24, surfaceTintBase = 0xFF0B0504,
    onSurface = 0xFFFFF5F2, onSurfaceVariant = 0xFFD6B7B0, outline = 0xFF562A20, outlineVariant = 0xFF301712
)

internal val MintFrostedScheme = buildOledScheme(
    primary = 0xFF6EE7B7, onPrimary = 0xFF042217, primaryContainer = 0xFF113F2E, onPrimaryContainer = 0xFFD1FAE5,
    secondary = 0xFF9CCAB8, tertiary = 0xFF22D3EE, surfaceTintBase = 0xFF040A08,
    onSurface = 0xFFECFDF5, onSurfaceVariant = 0xFFB2D2C5, outline = 0xFF214F3D, outlineVariant = 0xFF133025
)
