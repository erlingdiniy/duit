package com.diniy.duit.core.ui

import com.diniy.duit.R
import com.diniy.duit.core.ui.components.weekdayIndex
import com.diniy.duit.core.ui.components.weeklyExpenseSen
import com.diniy.duit.core.ui.theme.VerdeDarkSpatialColors
import com.diniy.duit.core.ui.theme.VerdeLightSpatialColors
import com.diniy.duit.domain.model.FinanceTransaction
import com.diniy.duit.domain.model.ThemeMode
import com.diniy.duit.domain.model.TransactionType
import com.diniy.duit.domain.model.VisualTheme
import com.diniy.duit.widgets.ResolvedWidgetTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VerdeThemeTest {

    private val zone = ZoneOffset.UTC

    private fun tx(id: Long, type: TransactionType, sen: Long, day: LocalDate) = FinanceTransaction(
        id, 1L, null, type, sen, "Food", "t$id", "", null,
        day.atStartOfDay(zone).toInstant().toEpochMilli() + 3_600_000L, 0L
    )

    @Test
    fun weeklyExpenseSumsOnlyExpensesOfTheCurrentWeek() {
        val today = LocalDate.of(2026, 11, 30) // Monday
        val list = listOf(
            tx(1, TransactionType.EXPENSE, 1_200L, today),
            tx(2, TransactionType.EXPENSE, 801L, today),
            tx(3, TransactionType.INCOME, 300_000L, today),
            tx(4, TransactionType.TRANSFER, 50_000L, today),
            tx(5, TransactionType.EXPENSE, 999L, today.minusDays(1)), // previous week
            tx(6, TransactionType.EXPENSE, 4_500L, today.plusDays(6)) // Sunday
        )
        val week = weeklyExpenseSen(list, today, zone)
        assertEquals(listOf(2_001L, 0L, 0L, 0L, 0L, 0L, 4_500L), week)
        assertEquals(0, weekdayIndex(today))
        assertEquals(6, weekdayIndex(today.plusDays(6)))
    }

    @Test
    fun verdeIsCleanAndKeepsOtherThemesDistinct() {
        assertTrue(VisualTheme.VERDE.isClean)
        assertTrue(VisualTheme.LIQUID_GLASS.isClean)
        assertFalse(VisualTheme.CANDY_BUBBLE.isClean)
    }

    @Test
    fun verdeTextMeetsAaContrastOnCards() {
        fun contrast(a: Color, b: Color): Double {
            val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
            return (hi + 0.05) / (lo + 0.05)
        }
        listOf(VerdeLightSpatialColors, VerdeDarkSpatialColors).forEach { c ->
            assertTrue(contrast(c.primaryText, c.elevatedSurface) >= 4.5)
            assertTrue(contrast(c.secondaryText, c.elevatedSurface) >= 4.5)
            assertTrue(contrast(c.income, c.elevatedSurface) >= 4.5)
            assertTrue(contrast(c.expense, c.elevatedSurface) >= 4.5)
            assertTrue(contrast(c.onPrimaryAction, c.primaryAction) >= 4.5)
        }
    }

    @Test
    fun widgetStudioOverridesFollowOrReplaceAppTheme() {
        val app = com.diniy.duit.domain.model.AppSettingsSnapshot(themeMode = ThemeMode.DARK, visualTheme = VisualTheme.LIQUID_GLASS)
        assertEquals(ThemeMode.DARK, app.effectiveWidgetThemeMode)
        assertEquals(VisualTheme.LIQUID_GLASS, app.effectiveWidgetVisualTheme)
        val custom = app.copy(
            widgetStyle = com.diniy.duit.domain.model.WidgetStyle.VERDE,
            widgetAppearance = com.diniy.duit.domain.model.WidgetAppearance.LIGHT
        )
        assertEquals(ThemeMode.LIGHT, custom.effectiveWidgetThemeMode)
        assertEquals(VisualTheme.VERDE, custom.effectiveWidgetVisualTheme)
    }

    @Test
    fun monoWidgetSkinHasItsOwnMatteSurfaces() {
        val app = com.diniy.duit.domain.model.AppSettingsSnapshot(widgetStyle = com.diniy.duit.domain.model.WidgetStyle.MONO)
        assertEquals(VisualTheme.MONO, app.effectiveWidgetVisualTheme)
        assertEquals(R.drawable.bg_widget_surface_mono_light, ResolvedWidgetTheme.forThemeMode(ThemeMode.LIGHT, VisualTheme.MONO).surfaceBgRes)
        assertEquals(R.drawable.bg_widget_tile_mono_auto, ResolvedWidgetTheme.forThemeMode(ThemeMode.SYSTEM, VisualTheme.MONO).tileBgRes)
        // Following the app in Mono. no longer falls back to the Candy skin.
        assertEquals(R.drawable.bg_widget_surface_mono_dark,
            ResolvedWidgetTheme.forThemeMode(ThemeMode.DARK, com.diniy.duit.domain.model.AppSettingsSnapshot(visualTheme = VisualTheme.MONO).effectiveWidgetVisualTheme).surfaceBgRes)
    }

    @Test
    fun themeMotionHasThreeCharactersAndReduceMotionSnaps() {
        val candy = com.diniy.duit.core.ui.theme.ThemeMotion.Candy
        val pure = com.diniy.duit.core.ui.theme.ThemeMotion.Pure
        val verde = com.diniy.duit.core.ui.theme.ThemeMotion.Verde
        // Candy squashes on press; Pure and Verde. never do.
        assertTrue(candy.resolveSquash(1f, reduceMotion = false).first > 1f)
        assertEquals(1f to 1f, pure.resolveSquash(1f, reduceMotion = false))
        assertEquals(1f to 1f, verde.resolveSquash(1f, reduceMotion = false))
        // Verde. is critically damped (no overshoot) and the quickest.
        assertTrue(verde.pressDampingRatio >= 1f)
        assertTrue(verde.durationStandardMs < candy.durationStandardMs && candy.durationStandardMs < pure.durationStandardMs)
        // Reduce Motion turns every duration into a snap.
        listOf(candy, pure, verde).forEach { assertEquals(0, it.resolveDurationMs(it.durationStandardMs, reduceMotion = true)) }
    }

    @Test
    fun widgetsUseVerdeSkinOnlyForVerde() {
        assertEquals(R.drawable.bg_widget_surface_verde_dark, ResolvedWidgetTheme.forThemeMode(ThemeMode.DARK, VisualTheme.VERDE).surfaceBgRes)
        assertEquals(R.drawable.bg_widget_surface_light, ResolvedWidgetTheme.forThemeMode(ThemeMode.LIGHT, VisualTheme.LIQUID_GLASS).surfaceBgRes)
        assertEquals(R.drawable.bg_widget_surface_auto, ResolvedWidgetTheme.forThemeMode(ThemeMode.SYSTEM).surfaceBgRes)
    }
}

class NotificationFilterTest {
    @org.junit.Test
    fun everyCategoryLandsInAllAndExactlyOneTopic() {
        com.diniy.duit.notifications.NotificationCategory.entries.forEach { c ->
            org.junit.Assert.assertTrue(com.diniy.duit.notifications.NotificationFilter.ALL.matches(c))
            val topics = listOf(
                com.diniy.duit.notifications.NotificationFilter.REMINDERS,
                com.diniy.duit.notifications.NotificationFilter.COMMITMENTS,
                com.diniy.duit.notifications.NotificationFilter.SAVINGS
            ).count { it.matches(c) }
            org.junit.Assert.assertEquals("category $c", 1, topics)
        }
    }
}
