package com.sullam.sullumpos.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

@Immutable
data class SullamSemanticColors(
    val bg: Color,
    val card: Color,
    val cardBorder: Color,
    val borderStrong: Color,
    val segmentTrack: Color,
    val ink: Color,
    val inkSecondary: Color,
    val greenHero: Color,
    val greenSoft: Color,
    val greenText: Color,
    val debtRed: Color,
    val debtRedSoft: Color,
    val debtBarMuted: Color,
    val gold: Color,
    val goldSoft: Color,
    val goldText: Color,
    val onGold: Color,
    val isDark: Boolean
)

val LightSullamColors = SullamSemanticColors(
    bg = WarmCream,
    card = Color.White,
    cardBorder = WarmBorder,
    borderStrong = WarmBorderStrong,
    segmentTrack = WarmSegmentTrack,
    ink = InkPrimary,
    inkSecondary = InkSecondary,
    greenHero = ForestGreen,
    greenSoft = ForestGreenSoft,
    greenText = ForestGreenText,
    debtRed = DebtRed,
    debtRedSoft = DebtRedSoft,
    debtBarMuted = DebtBarMuted,
    gold = SullamGold,
    goldSoft = SullamGoldSoft,
    goldText = SullamGoldDark,
    onGold = InkPrimary,
    isDark = false
)

val DarkSullamColors = SullamSemanticColors(
    bg = DarkBackground,
    card = DarkSurface,
    cardBorder = DarkBorder,
    borderStrong = DarkBorder,
    segmentTrack = DarkSurfaceElevated,
    ink = DarkTextPrimary,
    inkSecondary = DarkTextSecondary,
    greenHero = ForestGreen,
    greenSoft = DarkGreenSoft,
    greenText = DarkCreditGreen,
    debtRed = DarkDebtRed,
    debtRedSoft = DarkRedSoft,
    debtBarMuted = Color(0xFF7C3A36),
    gold = SullamGold,
    goldSoft = DarkGoldSoft,
    goldText = SullamGold,
    onGold = InkPrimary,
    isDark = true
)

val LocalSullamColors = staticCompositionLocalOf { LightSullamColors }

private val SullamLightScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = Color.White,
    primaryContainer = ForestGreenSoft,
    onPrimaryContainer = ForestGreenDeep,
    secondary = SullamGold,
    onSecondary = InkPrimary,
    secondaryContainer = SullamGoldSoft,
    onSecondaryContainer = SullamGoldDark,
    error = DebtRed,
    onError = Color.White,
    errorContainer = DebtRedSoft,
    onErrorContainer = DebtRed,
    background = WarmCream,
    onBackground = InkPrimary,
    surface = Color.White,
    onSurface = InkPrimary,
    surfaceVariant = WarmSegmentTrack,
    onSurfaceVariant = InkSecondary,
    outline = WarmBorderStrong
)

private val SullamDarkScheme = darkColorScheme(
    primary = Color(0xFF4CAF76),
    onPrimary = Color(0xFF0A2416),
    primaryContainer = DarkGreenSoft,
    onPrimaryContainer = DarkCreditGreen,
    secondary = SullamGold,
    onSecondary = InkPrimary,
    secondaryContainer = DarkGoldSoft,
    onSecondaryContainer = SullamGold,
    error = DarkDebtRed,
    onError = Color(0xFF3E0A07),
    errorContainer = DarkRedSoft,
    onErrorContainer = DarkDebtRed,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder
)

private val SullamShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun SullamTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    fontScale: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SullamDarkScheme else SullamLightScheme
    val semantic = if (darkTheme) DarkSullamColors else LightSullamColors
    val typography = buildSullamTypography(fontScale)

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalSullamColors provides semantic
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = SullamShapes,
            content = content
        )
    }
}

object SullamThemeTokens {
    val colors: SullamSemanticColors
        @Composable get() = LocalSullamColors.current
}
