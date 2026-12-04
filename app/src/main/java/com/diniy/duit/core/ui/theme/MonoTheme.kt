package com.diniy.duit.core.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Accent roles shared by the matte themes (Verde. and Mono.). Matte components read these instead of a fixed
 * palette, so Verde. keeps lime and Mono. stays black and white.
 */
data class MatteTokens(
    /** Highlight fill (selected chips, badges, accent tiles). */
    val accent: Color,
    val onAccent: Color,
    /** Strong ink fill used for dark pills and tiles in light mode. */
    val inkFill: Color,
    val onInkFill: Color,
    /** Chart track in light mode. */
    val track: Color,
    /** Secondary chart bar: light mode / dark mode. */
    val softBarLight: Color,
    val softBarDark: Color
)

val VerdeMatteTokens = MatteTokens(
    accent = VerdePalette.Lime,
    onAccent = VerdePalette.DeepOlive,
    inkFill = VerdePalette.DeepOlive,
    onInkFill = VerdePalette.LightCard,
    track = VerdePalette.MutedOlive,
    softBarLight = VerdePalette.Lime,
    softBarDark = VerdePalette.Sage
)

val LocalMatteTokens = staticCompositionLocalOf { VerdeMatteTokens }

/**
 * Archived monochrome internal preset (retained for safe migration and non-destructive archival in v12.0.0).
 * User-facing UI routes exclusively through the 3 active themes (Candy Bubble, Pure, Verde.).
 */
@Suppress("DEPRECATION")
object MonoPalette {
    val Ink = Color(0xFF0A0A0A)
    val Paper = Color(0xFFFFFFFF)
    val LightBackground = Color(0xFFF4F4F4)
    val LightSubtle = Color(0xFFE8E8E8)
    val LightMuted = Color(0xFF555555)
    val LightDisabled = Color(0xFF9A9A9A)
    val DarkBackground = Color(0xFF000000)
    val DarkCard = Color(0xFF151515)
    val DarkCardRaised = Color(0xFF1E1E1E)
    val DarkSubtle = Color(0xFF0E0E0E)
    val DarkInk = Color(0xFFF7F7F7)
    val DarkMuted = Color(0xFFA8A8A8)
    val DarkDisabled = Color(0xFF666666)
    // Money status keeps meaning, in deep, desaturated tones.
    val LightIncome = Color(0xFF1E6B3A)
    val LightExpense = Color(0xFFB0261C)
    val LightWarning = Color(0xFF7A5A00)
    val DarkIncome = Color(0xFF8FD6A6)
    val DarkExpense = Color(0xFFFF9C92)
    val DarkWarning = Color(0xFFE8C766)
}

val MonoLightMatteTokens = MatteTokens(
    accent = MonoPalette.Ink, onAccent = MonoPalette.Paper,
    inkFill = MonoPalette.Ink, onInkFill = MonoPalette.Paper,
    track = Color(0xFFDADADA), softBarLight = Color(0xFFB5B5B5), softBarDark = Color(0xFF6E6E6E)
)
val MonoDarkMatteTokens = MatteTokens(
    accent = MonoPalette.DarkInk, onAccent = MonoPalette.Ink,
    inkFill = MonoPalette.DarkInk, onInkFill = MonoPalette.Ink,
    track = Color(0xFF2A2A2A), softBarLight = Color(0xFFB5B5B5), softBarDark = Color(0xFF6E6E6E)
)

val MonoLightSpatialColors = VerdeLightSpatialColors.copy(
    aqua = Color(0xFF3A3A3A), lavender = Color(0xFFBDBDBD), skyBlue = Color(0xFF8A8A8A), peach = Color(0xFFBDBDBD), slate = Color(0xFF3A3A3A),
    appBackground = MonoPalette.LightBackground, baseSurface = MonoPalette.LightSubtle, elevatedSurface = MonoPalette.Paper,
    glassSurface = MonoPalette.Paper, glassSurfaceElevated = MonoPalette.Paper, glassSurfaceSubtle = Color(0xFFF9F9F9),
    glassBorder = MonoPalette.Ink.copy(alpha = 0.10f), glassShadowAmbient = Color.Transparent, glassShadowSpot = Color.Transparent,
    floatingNavSurface = MonoPalette.Paper, floatingNavActivePill = MonoPalette.Ink, bottomSheetSurface = MonoPalette.Paper,
    scrim = MonoPalette.Ink.copy(alpha = 0.45f),
    primaryText = MonoPalette.Ink, secondaryText = MonoPalette.LightMuted, disabledText = MonoPalette.LightDisabled,
    primaryAction = MonoPalette.Ink, onPrimaryAction = MonoPalette.Paper,
    income = MonoPalette.LightIncome, incomeContainer = Color(0xFFE3EFE6), onIncomeContainer = Color(0xFF123F22),
    expense = MonoPalette.LightExpense, expenseContainer = Color(0xFFF5E1DF), onExpenseContainer = Color(0xFF6E140E),
    savings = Color(0xFF3A3A3A), savingsContainer = MonoPalette.LightSubtle, onSavingsContainer = MonoPalette.Ink,
    warning = MonoPalette.LightWarning, warningContainer = Color(0xFFF2EAD2), onWarningContainer = Color(0xFF4A3700),
    success = MonoPalette.LightIncome, successContainer = Color(0xFFE3EFE6), onSuccessContainer = Color(0xFF123F22),
    divider = MonoPalette.Ink.copy(alpha = 0.12f), pressedStateOverlay = MonoPalette.Ink.copy(alpha = 0.06f),
    selectedStateOverlay = MonoPalette.Ink.copy(alpha = 0.10f), sticker = MonoPalette.Ink,
    sunny = MonoPalette.Ink, onSunny = MonoPalette.Paper, coral = MonoPalette.Ink, onCoral = MonoPalette.Paper
)

val MonoDarkSpatialColors = VerdeDarkSpatialColors.copy(
    aqua = Color(0xFFD0D0D0), lavender = Color(0xFF5A5A5A), skyBlue = Color(0xFF9A9A9A), peach = Color(0xFF5A5A5A), slate = Color(0xFFD0D0D0),
    appBackground = MonoPalette.DarkBackground, baseSurface = MonoPalette.DarkSubtle, elevatedSurface = MonoPalette.DarkCard,
    glassSurface = MonoPalette.DarkCard, glassSurfaceElevated = MonoPalette.DarkCardRaised, glassSurfaceSubtle = Color(0xFF101010),
    glassBorder = Color.White.copy(alpha = 0.12f), glassShadowAmbient = Color.Transparent, glassShadowSpot = Color.Transparent,
    floatingNavSurface = MonoPalette.DarkCard, floatingNavActivePill = MonoPalette.DarkInk, bottomSheetSurface = MonoPalette.DarkCard,
    primaryText = MonoPalette.DarkInk, secondaryText = MonoPalette.DarkMuted, disabledText = MonoPalette.DarkDisabled,
    primaryAction = MonoPalette.DarkInk, onPrimaryAction = MonoPalette.Ink,
    income = MonoPalette.DarkIncome, incomeContainer = Color(0xFF14301E), onIncomeContainer = Color(0xFFCDEFD7),
    expense = MonoPalette.DarkExpense, expenseContainer = Color(0xFF3A1714), onExpenseContainer = Color(0xFFFFD6D1),
    savings = Color(0xFFD0D0D0), savingsContainer = MonoPalette.DarkCardRaised, onSavingsContainer = MonoPalette.DarkInk,
    warning = MonoPalette.DarkWarning, warningContainer = Color(0xFF3A3010), onWarningContainer = Color(0xFFF7E3A6),
    success = MonoPalette.DarkIncome, successContainer = Color(0xFF14301E), onSuccessContainer = Color(0xFFCDEFD7),
    divider = Color.White.copy(alpha = 0.12f), selectedStateOverlay = Color.White.copy(alpha = 0.14f),
    sunny = MonoPalette.DarkInk, onSunny = MonoPalette.Ink, coral = MonoPalette.DarkInk, onCoral = MonoPalette.Ink
)

internal val MonoLightColorScheme = lightColorScheme(
    primary = MonoPalette.Ink, onPrimary = MonoPalette.Paper,
    primaryContainer = MonoPalette.LightSubtle, onPrimaryContainer = MonoPalette.Ink,
    secondary = Color(0xFF3A3A3A), onSecondary = MonoPalette.Paper,
    secondaryContainer = MonoPalette.LightSubtle, onSecondaryContainer = MonoPalette.Ink,
    tertiary = Color(0xFF3A3A3A), onTertiary = MonoPalette.Paper,
    background = MonoPalette.LightBackground, onBackground = MonoPalette.Ink,
    surface = MonoPalette.Paper, onSurface = MonoPalette.Ink,
    surfaceVariant = MonoPalette.LightSubtle, onSurfaceVariant = MonoPalette.LightMuted,
    surfaceContainerLowest = MonoPalette.Paper, surfaceContainerLow = MonoPalette.Paper, surfaceContainer = MonoPalette.Paper,
    surfaceContainerHigh = Color(0xFFF9F9F9), surfaceContainerHighest = MonoPalette.LightSubtle,
    outline = MonoPalette.Ink.copy(alpha = 0.30f), outlineVariant = MonoPalette.Ink.copy(alpha = 0.12f),
    error = MonoPalette.LightExpense, onError = MonoPalette.Paper
)

internal val MonoDarkColorScheme = darkColorScheme(
    primary = MonoPalette.DarkInk, onPrimary = MonoPalette.Ink,
    primaryContainer = MonoPalette.DarkCardRaised, onPrimaryContainer = MonoPalette.DarkInk,
    secondary = Color(0xFFD0D0D0), onSecondary = MonoPalette.Ink,
    secondaryContainer = MonoPalette.DarkCardRaised, onSecondaryContainer = MonoPalette.DarkInk,
    tertiary = Color(0xFFD0D0D0), onTertiary = MonoPalette.Ink,
    background = MonoPalette.DarkBackground, onBackground = MonoPalette.DarkInk,
    surface = MonoPalette.DarkCard, onSurface = MonoPalette.DarkInk,
    surfaceVariant = MonoPalette.DarkSubtle, onSurfaceVariant = MonoPalette.DarkMuted,
    surfaceContainerLowest = MonoPalette.DarkBackground, surfaceContainerLow = MonoPalette.DarkSubtle, surfaceContainer = MonoPalette.DarkCard,
    surfaceContainerHigh = MonoPalette.DarkCardRaised, surfaceContainerHighest = Color(0xFF2A2A2A),
    outline = Color.White.copy(alpha = 0.30f), outlineVariant = Color.White.copy(alpha = 0.12f),
    error = MonoPalette.DarkExpense, onError = MonoPalette.Ink
)

/** System sans (no extra font file) with a tight, heavy Swiss hierarchy and tabular figures. */
private fun TextStyle.mono(weight: FontWeight, tracking: Float? = null): TextStyle =
    copy(fontFamily = FontFamily.SansSerif, fontWeight = weight, letterSpacing = tracking?.sp ?: letterSpacing)

val MonoSpatialTypography = VerdeSpatialTypography.let { t ->
    t.copy(
        heroBalance = t.heroBalance.mono(FontWeight.Black, -1.6f),
        largeBalance = t.largeBalance.mono(FontWeight.Black, -1.1f),
        cardBalance = t.cardBalance.mono(FontWeight.Bold, -0.5f),
        screenHeading = t.screenHeading.mono(FontWeight.Black, -1.0f),
        sectionHeading = t.sectionHeading.mono(FontWeight.Bold, -0.4f),
        cardTitle = t.cardTitle.mono(FontWeight.Bold),
        transactionDescription = t.transactionDescription.mono(FontWeight.Medium),
        transactionAmount = t.transactionAmount.mono(FontWeight.Bold),
        supportingInfo = t.supportingInfo.mono(FontWeight.Normal),
        caption = t.caption.mono(FontWeight.Medium, 0.2f),
        buttonLabel = t.buttonLabel.mono(FontWeight.Bold, 0.3f),
        inputLabel = t.inputLabel.mono(FontWeight.Medium)
    )
}

private fun TextStyle.monoM3(): TextStyle = copy(fontFamily = FontFamily.SansSerif)

val MonoTypography: Typography = VerdeTypography.let { t ->
    Typography(
        displayLarge = t.displayLarge.monoM3(), displayMedium = MonoSpatialTypography.heroBalance,
        displaySmall = t.displaySmall.monoM3(), headlineLarge = t.headlineLarge.monoM3(),
        headlineMedium = MonoSpatialTypography.screenHeading, headlineSmall = MonoSpatialTypography.cardBalance,
        titleLarge = MonoSpatialTypography.sectionHeading, titleMedium = MonoSpatialTypography.cardTitle,
        titleSmall = t.titleSmall.monoM3(), bodyLarge = t.bodyLarge.monoM3(), bodyMedium = t.bodyMedium.monoM3(),
        bodySmall = MonoSpatialTypography.caption, labelLarge = MonoSpatialTypography.buttonLabel,
        labelMedium = MonoSpatialTypography.caption, labelSmall = t.labelSmall.monoM3()
    )
}

/** Precise, near-square grid geometry. The floating nav keeps its capsule so navigation stays familiar. */
val MonoGeometry = VerdeGeometry.copy(
    radiusXs = 6.dp, radiusSm = 8.dp, radiusMd = 10.dp, radiusLg = 12.dp, radiusXl = 16.dp,
    elevationElevatedLight = 0.dp, elevationElevatedDark = 0.dp, elevationFloatingLight = 2.dp, elevationFloatingDark = 2.dp
)
