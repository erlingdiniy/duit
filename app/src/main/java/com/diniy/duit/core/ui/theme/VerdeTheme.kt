package com.diniy.duit.core.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Verde. design system (v11.1.0). Locked tokens from the approved "duit. — Verde." mockup.
 * Presentation only: every screen keeps the shared business logic and state.
 */
object VerdePalette {
    val Lime = Color(0xFFCCFF00)
    val DeepOlive = Color(0xFF1B2414)
    val DarkOlive = Color(0xFF414D2D)
    val MutedOlive = Color(0xFFC5CFAB)
    val Moss = Color(0xFF405B2E)
    val Sage = Color(0xFFB9CBA1)

    val LightBackground = Color(0xFFEBEEDD)
    val LightCard = Color(0xFFF7F8F0)
    val LightSubtle = Color(0xFFE3E8D2)
    val LightInkMuted = Color(0xFF5E6A4C)
    val LightInkDisabled = Color(0xFF9AA38A)

    val DarkBackground = Color(0xFF151A0F)
    val DarkCard = Color(0xFF30392A)
    val DarkCardRaised = Color(0xFF374131)
    val DarkSubtle = Color(0xFF252C1F)
    val DarkInk = Color(0xFFF8F9F5)
    val DarkInkMuted = Color(0xFFB5BDA9)
    val DarkInkDisabled = Color(0xFF6F7866)

    // Financial status colours stay meaningful (green = in, warm red = out, amber = due).
    val LightIncome = Color(0xFF3D6B0F)
    val LightExpense = Color(0xFFB4472C)
    val LightWarning = Color(0xFF8A6100)
    val LightError = Color(0xFFB3261E)
    val DarkExpense = Color(0xFFFF9B85)
    val DarkWarning = Color(0xFFF2C94C)
    val DarkError = Color(0xFFFFB4AB)
}

val VerdeLightSpatialColors = SpatialColorTokens(
    isDark = false,
    // Charts pair "aqua" (income) with "coral" (lime, spending): keep them clearly different.
    aqua = VerdePalette.Moss,
    lavender = VerdePalette.MutedOlive,
    skyBlue = Color(0xFF8FB36A),
    peach = VerdePalette.MutedOlive,
    slate = VerdePalette.Moss,
    appBackground = VerdePalette.LightBackground,
    baseSurface = VerdePalette.LightSubtle,
    elevatedSurface = VerdePalette.LightCard,
    glassSurface = VerdePalette.LightCard,
    glassSurfaceElevated = VerdePalette.LightCard,
    glassSurfaceSubtle = Color(0xFFF0F2E4),
    glassBorder = VerdePalette.DeepOlive.copy(alpha = 0.06f),
    glassHighlight = Color.Transparent,
    glassInnerGlow = Color.Transparent,
    glassShadowAmbient = VerdePalette.DeepOlive.copy(alpha = 0.05f),
    glassShadowSpot = VerdePalette.DeepOlive.copy(alpha = 0.07f),
    floatingNavSurface = VerdePalette.LightCard,
    floatingNavActivePill = VerdePalette.DeepOlive,
    bottomSheetSurface = VerdePalette.LightCard,
    scrim = VerdePalette.DeepOlive.copy(alpha = 0.40f),
    primaryText = VerdePalette.DeepOlive,
    secondaryText = VerdePalette.LightInkMuted,
    disabledText = VerdePalette.LightInkDisabled,
    primaryAction = VerdePalette.DeepOlive,
    onPrimaryAction = VerdePalette.LightCard,
    income = VerdePalette.LightIncome,
    incomeContainer = Color(0xFFE6F4BC),
    onIncomeContainer = Color(0xFF2B4A0A),
    expense = VerdePalette.LightExpense,
    expenseContainer = Color(0xFFF6DDD4),
    onExpenseContainer = Color(0xFF7A2A16),
    savings = VerdePalette.Moss,
    savingsContainer = Color(0xFFDDE5C9),
    onSavingsContainer = Color(0xFF2C3D1F),
    warning = VerdePalette.LightWarning,
    warningContainer = Color(0xFFF6E7B8),
    onWarningContainer = Color(0xFF5C4100),
    error = VerdePalette.LightError,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF8C1D18),
    success = VerdePalette.LightIncome,
    successContainer = Color(0xFFE6F4BC),
    onSuccessContainer = Color(0xFF2B4A0A),
    divider = VerdePalette.DeepOlive.copy(alpha = 0.08f),
    pressedStateOverlay = VerdePalette.DeepOlive.copy(alpha = 0.06f),
    selectedStateOverlay = VerdePalette.Lime.copy(alpha = 0.32f),
    sticker = VerdePalette.DeepOlive,
    sunny = VerdePalette.Lime,
    onSunny = VerdePalette.DeepOlive,
    coral = VerdePalette.Lime,
    onCoral = VerdePalette.DeepOlive
)

val VerdeDarkSpatialColors = SpatialColorTokens(
    isDark = true,
    aqua = VerdePalette.Sage,
    lavender = VerdePalette.Sage,
    skyBlue = Color(0xFFA9C97E),
    peach = Color(0xFF6B7A55),
    slate = VerdePalette.Sage,
    appBackground = VerdePalette.DarkBackground,
    baseSurface = VerdePalette.DarkSubtle,
    elevatedSurface = VerdePalette.DarkCard,
    glassSurface = VerdePalette.DarkCard,
    glassSurfaceElevated = VerdePalette.DarkCardRaised,
    glassSurfaceSubtle = Color(0xFF262E20),
    glassBorder = Color.White.copy(alpha = 0.06f),
    glassHighlight = Color.Transparent,
    glassInnerGlow = Color.Transparent,
    glassShadowAmbient = Color.Black.copy(alpha = 0.28f),
    glassShadowSpot = Color.Black.copy(alpha = 0.24f),
    floatingNavSurface = VerdePalette.DarkCard,
    floatingNavActivePill = VerdePalette.Lime,
    bottomSheetSurface = VerdePalette.DarkCard,
    scrim = Color.Black.copy(alpha = 0.60f),
    primaryText = VerdePalette.DarkInk,
    secondaryText = VerdePalette.DarkInkMuted,
    disabledText = VerdePalette.DarkInkDisabled,
    primaryAction = VerdePalette.Lime,
    onPrimaryAction = VerdePalette.DeepOlive,
    income = VerdePalette.Lime,
    incomeContainer = Color(0xFF3A4A1A),
    onIncomeContainer = Color(0xFFE2FF8A),
    expense = VerdePalette.DarkExpense,
    expenseContainer = Color(0xFF4A2A22),
    onExpenseContainer = Color(0xFFFFCFC4),
    savings = VerdePalette.Sage,
    savingsContainer = Color(0xFF3A4630),
    onSavingsContainer = Color(0xFFDCE8C8),
    warning = VerdePalette.DarkWarning,
    warningContainer = Color(0xFF4A3D14),
    onWarningContainer = Color(0xFFFCE29A),
    error = VerdePalette.DarkError,
    errorContainer = Color(0xFF5C1F1A),
    onErrorContainer = Color(0xFFFFDAD6),
    success = VerdePalette.Lime,
    successContainer = Color(0xFF3A4A1A),
    onSuccessContainer = Color(0xFFE2FF8A),
    divider = Color.White.copy(alpha = 0.08f),
    pressedStateOverlay = Color.White.copy(alpha = 0.08f),
    selectedStateOverlay = VerdePalette.Lime.copy(alpha = 0.20f),
    sticker = Color.White.copy(alpha = 0.16f),
    sunny = VerdePalette.Lime,
    onSunny = VerdePalette.DeepOlive,
    coral = VerdePalette.Lime,
    onCoral = VerdePalette.DeepOlive
)

internal val VerdeLightColorScheme = lightColorScheme(
    primary = VerdePalette.DeepOlive,
    onPrimary = VerdePalette.LightCard,
    primaryContainer = VerdePalette.Lime,
    onPrimaryContainer = VerdePalette.DeepOlive,
    secondary = VerdePalette.Moss,
    onSecondary = Color.White,
    secondaryContainer = VerdePalette.MutedOlive,
    onSecondaryContainer = VerdePalette.DeepOlive,
    tertiary = VerdePalette.DarkOlive,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDDE5C9),
    onTertiaryContainer = Color(0xFF2C3D1F),
    background = VerdePalette.LightBackground,
    onBackground = VerdePalette.DeepOlive,
    surface = VerdePalette.LightCard,
    onSurface = VerdePalette.DeepOlive,
    surfaceVariant = VerdePalette.LightSubtle,
    onSurfaceVariant = VerdePalette.LightInkMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = VerdePalette.LightCard,
    surfaceContainer = VerdePalette.LightCard,
    surfaceContainerHigh = Color(0xFFF0F2E4),
    surfaceContainerHighest = VerdePalette.LightSubtle,
    outline = VerdePalette.DeepOlive.copy(alpha = 0.24f),
    outlineVariant = VerdePalette.DeepOlive.copy(alpha = 0.10f),
    error = VerdePalette.LightError,
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF8C1D18)
)

internal val VerdeDarkColorScheme = darkColorScheme(
    primary = VerdePalette.Lime,
    onPrimary = VerdePalette.DeepOlive,
    primaryContainer = Color(0xFF3A4A1A),
    onPrimaryContainer = Color(0xFFE2FF8A),
    secondary = VerdePalette.Sage,
    onSecondary = VerdePalette.DeepOlive,
    secondaryContainer = VerdePalette.DarkCardRaised,
    onSecondaryContainer = VerdePalette.DarkInk,
    tertiary = VerdePalette.Sage,
    onTertiary = VerdePalette.DeepOlive,
    tertiaryContainer = Color(0xFF3A4630),
    onTertiaryContainer = Color(0xFFDCE8C8),
    background = VerdePalette.DarkBackground,
    onBackground = VerdePalette.DarkInk,
    surface = VerdePalette.DarkCard,
    onSurface = VerdePalette.DarkInk,
    surfaceVariant = VerdePalette.DarkSubtle,
    onSurfaceVariant = VerdePalette.DarkInkMuted,
    surfaceContainerLowest = VerdePalette.DarkBackground,
    surfaceContainerLow = VerdePalette.DarkSubtle,
    surfaceContainer = VerdePalette.DarkCard,
    surfaceContainerHigh = VerdePalette.DarkCardRaised,
    surfaceContainerHighest = Color(0xFF414B39),
    outline = Color.White.copy(alpha = 0.24f),
    outlineVariant = Color.White.copy(alpha = 0.10f),
    error = VerdePalette.DarkError,
    onError = Color(0xFF3B080E),
    errorContainer = Color(0xFF5C1F1A),
    onErrorContainer = Color(0xFFFFDAD6)
)

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun jakarta(weight: Int) = androidx.compose.ui.text.font.Font(
    resId = com.diniy.duit.R.font.plus_jakarta_sans,
    weight = FontWeight(weight),
    variationSettings = androidx.compose.ui.text.font.FontVariation.Settings(androidx.compose.ui.text.font.FontVariation.weight(weight))
)

/** Plus Jakarta Sans (OFL 1.1, variable 200-800). Amounts still request "tnum" for aligned figures. */
val VerdeFamily: FontFamily = FontFamily(
    jakarta(400),
    jakarta(500),
    jakarta(600),
    jakarta(700),
    jakarta(800)
)

private fun TextStyle.verde(weight: FontWeight? = null): TextStyle =
    copy(fontFamily = VerdeFamily, fontWeight = weight ?: fontWeight, letterSpacing = letterSpacing)

/** Same scale and hierarchy as Candy/Pure, Verde. family and bolder financial figures. */
/** Editorial hierarchy: large confident figures, bold headings, tabular numbers, calm body text. */
val VerdeSpatialTypography = DefaultSpatialTypography.let { t ->
    t.copy(
        heroBalance = t.heroBalance.verde(FontWeight.Bold).copy(fontSize = 44.sp, lineHeight = 50.sp, letterSpacing = (-1.2).sp, fontFeatureSettings = "tnum"),
        largeBalance = t.largeBalance.verde(FontWeight.Bold).copy(fontSize = 34.sp, lineHeight = 40.sp, letterSpacing = (-0.9).sp, fontFeatureSettings = "tnum"),
        cardBalance = t.cardBalance.verde(FontWeight.Bold).copy(fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.4).sp, fontFeatureSettings = "tnum"),
        screenHeading = t.screenHeading.verde(FontWeight.ExtraBold).copy(fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.8).sp),
        sectionHeading = t.sectionHeading.verde(FontWeight.Bold).copy(fontSize = 20.sp, lineHeight = 26.sp, letterSpacing = (-0.3).sp),
        cardTitle = t.cardTitle.verde(FontWeight.SemiBold),
        transactionDescription = t.transactionDescription.verde(FontWeight.SemiBold),
        transactionAmount = t.transactionAmount.verde(FontWeight.Bold).copy(fontFeatureSettings = "tnum"),
        supportingInfo = t.supportingInfo.verde(FontWeight.Normal).copy(fontFeatureSettings = "tnum"),
        caption = t.caption.verde(FontWeight.Medium).copy(fontFeatureSettings = "tnum"),
        buttonLabel = t.buttonLabel.verde(FontWeight.SemiBold),
        inputLabel = t.inputLabel.verde(FontWeight.Medium)
    )
}

private fun TextStyle.verdeM3(): TextStyle = copy(fontFamily = VerdeFamily)

val VerdeTypography: Typography = DuitPublicTypography.let { t ->
    Typography(
        displayLarge = t.displayLarge.verdeM3(),
        displayMedium = VerdeSpatialTypography.heroBalance,
        displaySmall = t.displaySmall.verdeM3().copy(fontWeight = FontWeight.Bold),
        headlineLarge = t.headlineLarge.verdeM3().copy(fontWeight = FontWeight.Bold),
        headlineMedium = VerdeSpatialTypography.screenHeading,
        headlineSmall = VerdeSpatialTypography.cardBalance,
        titleLarge = VerdeSpatialTypography.sectionHeading,
        titleMedium = VerdeSpatialTypography.cardTitle,
        titleSmall = t.titleSmall.verdeM3().copy(fontWeight = FontWeight.SemiBold),
        bodyLarge = t.bodyLarge.verdeM3().copy(fontWeight = FontWeight.Normal),
        bodyMedium = t.bodyMedium.verdeM3().copy(fontWeight = FontWeight.Normal),
        bodySmall = VerdeSpatialTypography.caption,
        labelLarge = VerdeSpatialTypography.buttonLabel,
        labelMedium = VerdeSpatialTypography.caption,
        labelSmall = t.labelSmall.verdeM3().copy(fontWeight = FontWeight.Medium)
    )
}

/** Verde. cards sit at 24-28dp, pills stay pills, shadows stay minimal. */
val VerdeGeometry = SpatialGeometryTokens(
    radiusXs = 14.dp,
    radiusSm = 18.dp,
    radiusMd = 22.dp,
    radiusLg = 24.dp,
    radiusXl = 28.dp,
    radiusFloatingNav = 999.dp,
    elevationCardLight = 0.dp,
    elevationCardDark = 0.dp,
    elevationElevatedLight = 2.dp,
    elevationElevatedDark = 2.dp,
    elevationFloatingLight = 6.dp,
    elevationFloatingDark = 6.dp
)
