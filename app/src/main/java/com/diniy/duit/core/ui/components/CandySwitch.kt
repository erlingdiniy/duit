package com.diniy.duit.core.ui.components

import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.diniy.duit.BuildConfig
import com.diniy.duit.core.ui.theme.SpatialTheme

/**
 * Soft Candy switch (public edition): no outline in either state, coral track when on, soft peach
 * track when off, white thumb. Focus and pressed states keep Material's own indication. The personal
 * edition keeps whatever colours the call site used before ([personal]).
 */
@Composable
fun candySwitchColors(personal: SwitchColors = SwitchDefaults.colors()): SwitchColors {
    val colors = SpatialTheme.colors
    val isLiquidGlass = com.diniy.duit.core.ui.theme.LocalVisualTheme.current.isClean
    if (isLiquidGlass) {
        // Matte themes (Verde., Mono.) can have a light primary action in dark mode, so the thumb uses its "on" colour.
        val matte = com.diniy.duit.core.ui.theme.LocalVisualTheme.current.isMatte
        return SwitchDefaults.colors(
            checkedThumbColor = if (matte) colors.onPrimaryAction else Color.White,
            checkedTrackColor = colors.primaryAction,
            checkedBorderColor = Color.Transparent,
            checkedIconColor = colors.primaryAction,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = if (matte) colors.secondaryText.copy(alpha = 0.35f) else if (colors.isDark) Color(0xFF2C3140) else Color(0xFFD0D5DD),
            uncheckedBorderColor = Color.Transparent,
            uncheckedIconColor = colors.secondaryText
        )
    }
    if (!BuildConfig.PUBLIC_EDITION) return personal
    return SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = colors.coral,
        checkedBorderColor = Color.Transparent,
        checkedIconColor = colors.coral,
        uncheckedThumbColor = Color.White,
        uncheckedTrackColor = colors.peach.copy(alpha = if (colors.isDark) 0.45f else 0.55f),
        uncheckedBorderColor = Color.Transparent,
        uncheckedIconColor = colors.secondaryText
    )
}
