package com.diniy.duit.core

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.diniy.duit.core.locale.ModelText
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ModelTextTest {
    private fun ctx(tag: String): Context {
        val base = ApplicationProvider.getApplicationContext<Context>()
        return base.createConfigurationContext(Configuration(base.resources.configuration).apply { setLocale(Locale.forLanguageTag(tag)) })
    }

    @Test
    fun translatesModelTextAndLeavesUnknownTextAlone() {
        assertEquals("Selamat datang ke duit.", ModelText.get(ctx("ms"), "Welcome to duit."))
        assertEquals("Welcome to duit.", ModelText.get(ctx("en"), "Welcome to duit."))
        assertEquals("My own wallet", ModelText.get(ctx("ms"), "My own wallet"))
    }
}
