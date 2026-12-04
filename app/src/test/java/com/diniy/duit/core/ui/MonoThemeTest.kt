package com.diniy.duit.core.ui

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.test.core.app.ApplicationProvider
import com.diniy.duit.core.ui.theme.MonoDarkMatteTokens
import com.diniy.duit.core.ui.theme.MonoDarkSpatialColors
import com.diniy.duit.core.ui.theme.MonoLightMatteTokens
import com.diniy.duit.core.ui.theme.MonoLightSpatialColors
import com.diniy.duit.data.preferences.UserPreferencesDataStore
import com.diniy.duit.domain.model.VisualTheme
import com.diniy.duit.domain.model.WidgetStyle
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@Suppress("DEPRECATION")
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MonoThemeTest {
    private fun contrast(a: Color, b: Color): Double {
        val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (hi + 0.05) / (lo + 0.05)
    }

    @Test
    fun monoIsExcludedFromActivePickersAndMigratesSafely() {
        assertFalse(VisualTheme.MONO in VisualTheme.activeEntries)
        assertEquals(listOf(VisualTheme.VERDE, VisualTheme.LIQUID_GLASS, VisualTheme.CANDY_BUBBLE), VisualTheme.activeEntries)
        assertFalse(WidgetStyle.MONO in WidgetStyle.activeEntries)
        assertEquals(listOf(WidgetStyle.FOLLOW_APP, WidgetStyle.CANDY_BUBBLE, WidgetStyle.VERDE), WidgetStyle.activeEntries)

        // Legacy MONO restores to previous valid theme when recorded, otherwise default Candy Bubble.
        assertEquals(VisualTheme.VERDE, VisualTheme.resolveActive("MONO", "VERDE"))
        assertEquals(VisualTheme.LIQUID_GLASS, VisualTheme.resolveActive("MONO", "LIQUID_GLASS"))
        assertEquals(VisualTheme.CANDY_BUBBLE, VisualTheme.resolveActive("MONO", null))
        assertEquals(VisualTheme.CANDY_BUBBLE, VisualTheme.resolveActive("MONO", "MONO"))
        assertEquals(WidgetStyle.FOLLOW_APP, WidgetStyle.resolveActive("MONO"))
    }

    @Test
    fun archivedMonoTokensStillPreserveAaContrast() {
        assertTrue(VisualTheme.MONO.isClean)
        assertTrue(VisualTheme.MONO.isMatte)
        assertTrue(VisualTheme.VERDE.isMatte)
        assertFalse(VisualTheme.LIQUID_GLASS.isMatte)
        assertFalse(VisualTheme.CANDY_BUBBLE.isMatte)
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

    @Test
    fun storedLegacyMonoPreferencesMigrateToPreviousValidThemeWithoutDataLoss() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = UserPreferencesDataStore(context)
        store.restoreDefaultPreferences()
        // User previously picked Verde., then portable settings or legacy build left MONO.
        store.setVisualTheme(VisualTheme.VERDE)
        store.applyPortableSettings(
            com.diniy.duit.domain.model.AppSettingsSnapshot(
                visualTheme = VisualTheme.MONO,
                widgetStyle = WidgetStyle.MONO
            )
        )
        store.migrateLegacyThemePreferencesIfNeeded()
        val migrated = store.appSettings.first()
        assertEquals(VisualTheme.VERDE, migrated.visualTheme)
        assertEquals(WidgetStyle.FOLLOW_APP, migrated.widgetStyle)
    }
}
