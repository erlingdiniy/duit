package com.diniy.duit.core.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.diniy.duit.core.ui.theme.MonoDarkMatteTokens
import com.diniy.duit.core.ui.theme.MonoDarkSpatialColors
import com.diniy.duit.core.ui.theme.MonoLightMatteTokens
import com.diniy.duit.core.ui.theme.MonoLightSpatialColors
import com.diniy.duit.domain.model.VisualTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MonoThemeTest {
    private fun contrast(a: Color, b: Color): Double {
        val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (hi + 0.05) / (lo + 0.05)
    }

    @Test fun monoIsCleanMatteAndNeverGlass() {
        assertTrue(VisualTheme.MONO.isClean)
        assertTrue(VisualTheme.MONO.isMatte)
        assertTrue(VisualTheme.VERDE.isMatte)
        assertFalse(VisualTheme.LIQUID_GLASS.isMatte)
        assertFalse(VisualTheme.CANDY_BUBBLE.isMatte)
    }

    @Test fun monoTextMeetsAaContrast() {
        listOf(MonoLightSpatialColors, MonoDarkSpatialColors).forEach { c ->
            assertTrue(contrast(c.primaryText, c.elevatedSurface) >= 4.5)
            assertTrue(contrast(c.secondaryText, c.elevatedSurface) >= 4.5)
            assertTrue(contrast(c.income, c.elevatedSurface) >= 4.5)
            assertTrue(contrast(c.expense, c.elevatedSurface) >= 4.5)
            assertTrue(contrast(c.onPrimaryAction, c.primaryAction) >= 4.5)
            assertTrue(contrast(c.secondaryText, c.appBackground) >= 4.5)
        }
        listOf(MonoLightMatteTokens, MonoDarkMatteTokens).forEach { m ->
            assertTrue(contrast(m.onAccent, m.accent) >= 4.5)
            assertTrue(contrast(m.onInkFill, m.inkFill) >= 4.5)
        }
    }
}
