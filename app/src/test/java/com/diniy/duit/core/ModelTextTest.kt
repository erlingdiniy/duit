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

        val ms = ctx("ms")
        assertEquals("Perbelanjaan", ModelText.get(ms, "Expense"))
        assertEquals("Akan Datang", ModelText.get(ms, "Upcoming"))
        assertEquals("Bulanan", ModelText.get(ms, "Monthly"))
        assertEquals("Saya Berhutang", ModelText.get(ms, "I Owe"))
        assertEquals("Senarai hajat", ModelText.get(ms, "Wishlist"))
        assertEquals("Invois & Dokumen", ModelText.get(ms, "Invoices & Docs"))
        assertEquals("Gambar Tersuai", ModelText.get(ms, "Custom Image"))
        assertEquals("7 hari lepas", ModelText.get(ms, "Last 7 days"))
        assertEquals("Perubatan", ModelText.get(ms, "Medical"))
        assertEquals("Diperuntukkan ke Matlamat", ModelText.get(ms, "Allocated to Goal"))
    }
}
