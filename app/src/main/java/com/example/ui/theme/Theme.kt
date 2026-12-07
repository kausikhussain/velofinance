package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

enum class ThemeMode(val storageValue: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromStorage(raw: String?): ThemeMode {
            return entries.firstOrNull { it.storageValue.equals(raw, ignoreCase = true) } ?: SYSTEM
        }
    }
}

val LocalVeloColors = staticCompositionLocalOf { DarkVeloColors }

object VeloTheme {
    val colors: VeloColorTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalVeloColors.current
}

private val VeloShapes = Shapes(
    small = RoundedCornerShape(VeloRadius.sm),
    medium = RoundedCornerShape(VeloRadius.md),
    large = RoundedCornerShape(VeloRadius.lg),
    extraLarge = RoundedCornerShape(VeloRadius.xl)
)

private fun VeloColorTokens.toMaterialDarkScheme() = darkColorScheme(
    primary = accent,
    onPrimary = textOnAccent,
    primaryContainer = accentContainer,
    onPrimaryContainer = accentBright,
    secondary = info,
    onSecondary = textOnAccent,
    secondaryContainer = infoSoft,
    onSecondaryContainer = info,
    tertiary = warning,
    onTertiary = textOnAccent,
    tertiaryContainer = warningSoft,
    onTertiaryContainer = warning,
    background = background,
    onBackground = primaryText,
    surface = surface,
    onSurface = primaryText,
    surfaceVariant = elevatedSurface,
    onSurfaceVariant = secondaryText,
    outline = borderStrong,
    outlineVariant = border,
    error = expense,
    onError = ColorWhite,
    errorContainer = expenseSoft,
    onErrorContainer = expense
)

private fun VeloColorTokens.toMaterialLightScheme() = lightColorScheme(
    primary = accent,
    onPrimary = textOnAccent,
    primaryContainer = accentContainer,
    onPrimaryContainer = accentBright,
    secondary = info,
    onSecondary = textOnAccent,
    secondaryContainer = infoSoft,
    onSecondaryContainer = info,
    tertiary = warning,
    onTertiary = textOnAccent,
    tertiaryContainer = warningSoft,
    onTertiaryContainer = warning,
    background = background,
    onBackground = primaryText,
    surface = surface,
    onSurface = primaryText,
    surfaceVariant = elevatedSurface,
    onSurfaceVariant = secondaryText,
    outline = borderStrong,
    outlineVariant = border,
    error = expense,
    onError = ColorWhite,
    errorContainer = expenseSoft,
    onErrorContainer = expense
)

private val ColorWhite = androidx.compose.ui.graphics.Color.White

@Composable
fun resolveIsDark(themeMode: ThemeMode): Boolean {
    val systemDark = isSystemInDarkTheme()
    return when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
}

@Composable
fun VeloFinanceTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable (isDark: Boolean) -> Unit
) {
    val isDark = resolveIsDark(themeMode)
    val tokens = if (isDark) DarkVeloColors else LightVeloColors
    val materialScheme = if (isDark) {
        tokens.toMaterialDarkScheme()
    } else {
        tokens.toMaterialLightScheme()
    }

    CompositionLocalProvider(LocalVeloColors provides tokens) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = VeloTypography,
            shapes = VeloShapes
        ) {
            content(isDark)
        }
    }
}
