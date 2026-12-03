package com.diniy.duit.feature.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.diniy.duit.R
import com.diniy.duit.core.locale.AppLanguage
import com.diniy.duit.core.locale.tr
import com.diniy.duit.core.ui.components.SpatialGlassPill
import com.diniy.duit.core.ui.components.candyPressable
import com.diniy.duit.core.ui.components.rememberDuitHaptic
import com.diniy.duit.core.ui.theme.DuitTheme
import com.diniy.duit.core.ui.theme.SpatialTheme
import com.diniy.duit.domain.model.ThemeMode
import com.diniy.duit.domain.model.VisualTheme

/**
 * Onboarding step 2, "Make it yours". Each card is drawn by its own theme, so what you pick is
 * what you get. Choices are saved at once and the whole app (this onboarding included) switches.
 */
@Composable
fun OnboardingThemePage(
    selectedTheme: VisualTheme,
    selectedMode: ThemeMode,
    onSelectTheme: (VisualTheme) -> Unit,
    onSelectMode: (ThemeMode) -> Unit
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val haptic = rememberDuitHaptic()
    val activity = LocalContext.current as? android.app.Activity
    val currentLanguage = remember(activity) {
        activity?.let { AppLanguage.current(it) } ?: AppLanguage.SYSTEM
    }
    val previewDark = when (selectedMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp)
    ) {
        Text(stringResource(R.string.t_make_it_yours), style = typography.screenHeading, color = colors.primaryText)
        Text(
            stringResource(R.string.t_onboard_pick_look),
            style = typography.supportingInfo,
            color = colors.secondaryText
        )
        Spacer(Modifier.height(14.dp))
        Text(stringResource(R.string.settings_language), style = typography.cardTitle, color = colors.primaryText)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            AppLanguage.entries.forEach { language ->
                val label = when (language) {
                    AppLanguage.SYSTEM -> stringResource(R.string.language_system)
                    AppLanguage.ENGLISH -> "English"
                    AppLanguage.MALAY -> "Bahasa Melayu"
                }
                SpatialGlassPill(
                    label = label,
                    selected = language == currentLanguage,
                    onClick = {
                        if (activity != null && language != currentLanguage) {
                            AppLanguage.apply(activity, language)
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(stringResource(R.string.st_appearance), style = typography.cardTitle, color = colors.primaryText)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(
                ThemeMode.SYSTEM to stringResource(R.string.theme_mode_system),
                ThemeMode.LIGHT to stringResource(R.string.theme_mode_light),
                ThemeMode.DARK to stringResource(R.string.theme_mode_dark)
            ).forEach { (mode, label) ->
                SpatialGlassPill(
                    label = label,
                    selected = mode == selectedMode,
                    onClick = { onSelectMode(mode) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        ThemeChoiceCards(selectedTheme, previewDark) { theme ->
            haptic(HapticFeedbackType.TextHandleMove)
            onSelectTheme(theme)
        }
    }
}

/** The theme cards, each drawn by its own theme. Shared by onboarding and Settings › Appearance. */
@Composable
fun ThemeChoiceCards(selectedTheme: VisualTheme, previewDark: Boolean, onSelect: (VisualTheme) -> Unit) {
    val colors = SpatialTheme.colors
    listOf(VisualTheme.VERDE, VisualTheme.MONO, VisualTheme.LIQUID_GLASS, VisualTheme.CANDY_BUBBLE).forEach { theme ->
        val selected = theme == selectedTheme
        val localizedLabel = tr(theme.label)
        val localizedSummary = tr(theme.summary)
        val useLabel = stringResource(R.string.t_onboard_use_theme, localizedLabel)
        val a11yDesc = stringResource(R.string.t_onboard_theme_desc, localizedLabel, localizedSummary)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .clip(RoundedCornerShape(24.dp))
                .border(
                    BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.primaryAction else colors.divider),
                    RoundedCornerShape(24.dp)
                )
                .semantics(mergeDescendants = true) {
                    this.selected = selected
                    contentDescription = a11yDesc
                }
                .candyPressable(
                    onClick = { onSelect(theme) },
                    onClickLabel = useLabel,
                    role = Role.RadioButton
                )
        ) {
            ThemePreview(theme, previewDark)
            if (selected) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = colors.primaryAction,
                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp).size(24.dp)
                )
            }
        }
    }
}

/** A small, data-free sample of the theme: wordmark, a card with bars and its two action pills. */
@Composable
private fun ThemePreview(theme: VisualTheme, dark: Boolean) {
    DuitTheme(themeMode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT, visualTheme = theme) {
        val c = SpatialTheme.colors
        val t = SpatialTheme.typography
        Column(
            Modifier
                .fillMaxWidth()
                .background(c.appBackground)
                .padding(16.dp)
        ) {
            Text(com.diniy.duit.core.locale.tr(theme.label), style = t.cardTitle, color = c.primaryText)
            Text(com.diniy.duit.core.locale.tr(theme.summary), style = t.caption, color = c.secondaryText, maxLines = 2)
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(SpatialTheme.geometry.radiusMd))
                    .background(c.elevatedSurface)
                    .padding(12.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                listOf(0.4f, 0.7f, 0.5f, 0.9f, 0.6f).forEach { h ->
                    Box(
                        Modifier
                            .width(8.dp)
                            .height((36 * h).dp)
                            .clip(CircleShape)
                            .background(if (h == 0.9f) c.primaryAction else c.coral)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        Modifier
                            .heightIn(min = 26.dp)
                            .clip(RoundedCornerShape(50))
                            .background(c.primaryAction)
                            .padding(horizontal = 14.dp, vertical = 5.dp)
                    ) { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_income), style = t.caption, color = c.onPrimaryAction) }
                    Box(
                        Modifier
                            .heightIn(min = 26.dp)
                            .clip(RoundedCornerShape(50))
                            .background(c.coral)
                            .padding(horizontal = 14.dp, vertical = 5.dp)
                    ) { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_expense), style = t.caption, color = c.onCoral) }
                }
            }
        }
    }
}
