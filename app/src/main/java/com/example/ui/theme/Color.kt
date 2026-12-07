package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Semantic color system for VeloFinance supporting two complete visual systems:
 * - Dark Theme: Deep midnight navy, charcoal/graphite cards, luminous emerald/mint accents.
 * - Light Theme: Warm ivory canvas, crisp elevated white surfaces, refined charcoal ink, emerald accents.
 */
@Immutable
data class VeloColorTokens(
    val isDark: Boolean,
    val background: Color,
    val backgroundElevated: Color,
    val surface: Color,
    val elevatedSurface: Color,
    val surfaceGlass: Color,
    val surfaceGlassHigh: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val tertiaryText: Color,
    val textOnAccent: Color,
    val border: Color,
    val borderStrong: Color,
    val borderAccent: Color,
    val accent: Color,
    val accentBright: Color,
    val accentDeep: Color,
    val accentContainer: Color,
    val income: Color,
    val incomeSoft: Color,
    val expense: Color,
    val expenseSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val info: Color,
    val infoSoft: Color,
    val chartGrid: Color,
    val tabBarBackground: Color,
    val shimmerBase: Color,
    val scrim: Color,
    val shadowColor: Color,
    val chartPalette: List<Color>
)

val DarkVeloColors = VeloColorTokens(
    isDark = true,
    background = Color(0xFF070B14),
    backgroundElevated = Color(0xFF0C1222),
    surface = Color(0xFF11192C),
    elevatedSurface = Color(0xFF172138),
    surfaceGlass = Color(0xD9131C31),
    surfaceGlassHigh = Color(0xEB192540),
    primaryText = Color(0xFFF8FAFC),
    secondaryText = Color(0xFF94A3B8),
    tertiaryText = Color(0xFF64748B),
    textOnAccent = Color(0xFF03140E),
    border = Color(0x1CFFFFFF),
    borderStrong = Color(0x33FFFFFF),
    borderAccent = Color(0x4D10B981),
    accent = Color(0xFF10B981),
    accentBright = Color(0xFF34D399),
    accentDeep = Color(0xFF059669),
    accentContainer = Color(0x2610B981),
    income = Color(0xFF10B981),
    incomeSoft = Color(0x2210B981),
    expense = Color(0xFFF43F5E),
    expenseSoft = Color(0x24F43F5E),
    warning = Color(0xFFF59E0B),
    warningSoft = Color(0x26F59E0B),
    info = Color(0xFF38BDF8),
    infoSoft = Color(0x2238BDF8),
    chartGrid = Color(0x1E94A3B8),
    tabBarBackground = Color(0xF50C1222),
    shimmerBase = Color(0xFF172138),
    scrim = Color(0xB8070B14),
    shadowColor = Color(0x55000000),
    chartPalette = listOf(
        Color(0xFF10B981), // Emerald
        Color(0xFF38BDF8), // Sky
        Color(0xFFA78BFA), // Soft Violet
        Color(0xFFF59E0B), // Amber
        Color(0xFFF43F5E), // Coral Rose
        Color(0xFF2DD4BF), // Teal
        Color(0xFFFB923C), // Warm Orange
        Color(0xFF818CF8)  // Indigo
    )
)

val LightVeloColors = VeloColorTokens(
    isDark = false,
    background = Color(0xFFF6F7F5),          // Refined warm alabaster / soft ivory
    backgroundElevated = Color(0xFFFFFFFF),  // Pure crisp top layer
    surface = Color(0xFFFFFFFF),             // Clean elevated card white
    elevatedSurface = Color(0xFFEDF1EF),     // Subtle sage-tinted neutral control surface
    surfaceGlass = Color(0xF5FFFFFF),
    surfaceGlassHigh = Color(0xFFFFFFFF),
    primaryText = Color(0xFF0F172A),         // Deep refined charcoal ink
    secondaryText = Color(0xFF475569),       // Slate secondary text (AA+ contrast)
    tertiaryText = Color(0xFF64748B),        // Muted caption slate
    textOnAccent = Color(0xFFFFFFFF),        // Crisp white on deep emerald
    border = Color(0x140F172A),              // Delicate 8% charcoal hairline
    borderStrong = Color(0x260F172A),        // 15% border for interactive outlines
    borderAccent = Color(0x47059669),        // Subtle emerald border
    accent = Color(0xFF059669),              // Sophisticated deep emerald
    accentBright = Color(0xFF047857),        // Rich forest emerald for text/icons on light cards
    accentDeep = Color(0xFF065F46),          // Deep anchor emerald
    accentContainer = Color(0x1A059669),     // Soft emerald tint
    income = Color(0xFF059669),
    incomeSoft = Color(0x17059669),
    expense = Color(0xFFE11D48),             // Refined crimson rose
    expenseSoft = Color(0x17E11D48),
    warning = Color(0xFFD97706),             // Deep warm amber
    warningSoft = Color(0x1AD97706),
    info = Color(0xFF0284C7),                // Crisp ocean sky
    infoSoft = Color(0x170284C7),
    chartGrid = Color(0x170F172A),
    tabBarBackground = Color(0xFAFFFFFF),
    shimmerBase = Color(0xFFE2E8F0),
    scrim = Color(0x730F172A),
    shadowColor = Color(0x1A0F172A),
    chartPalette = listOf(
        Color(0xFF059669), // Deep Emerald
        Color(0xFF0284C7), // Ocean Blue
        Color(0xFF7C3AED), // Royal Violet
        Color(0xFFD97706), // Warm Amber
        Color(0xFFE11D48), // Crimson Rose
        Color(0xFF0D9488), // Deep Teal
        Color(0xFFEA580C), // Terracotta Orange
        Color(0xFF4F46E5)  // Indigo
    )
)
