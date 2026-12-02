package com.diniy.duit.core

import com.diniy.duit.core.locale.AppLanguage
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every English string must have a Bahasa Melayu translation and keep its format placeholders. */
class StringsParityTest {

    private fun load(dir: String): Map<String, String> {
        val file = listOf("src/main/res/$dir/strings.xml", "app/src/main/res/$dir/strings.xml")
            .map(::File).first { it.exists() }
        return Regex("""<string name="([^"]+)"[^>]*>(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)
            .findAll(file.readText()).associate { it.groupValues[1] to it.groupValues[2] }
    }

    private val untranslatable = setOf("app_name")

    @Test
    fun malayCoversEveryEnglishKey() {
        val en = load("values")
        val ms = load("values-ms")
        assertEquals(emptySet<String>(), en.keys - untranslatable - ms.keys)
        assertEquals(emptySet<String>(), ms.keys - en.keys)
    }

    @Test
    fun placeholdersMatch() {
        val en = load("values")
        val ms = load("values-ms")
        val ph = Regex("""%(\d+\$)?[sd]""")
        ms.forEach { (k, v) ->
            assertEquals(k, ph.findAll(en.getValue(k)).map { it.value }.sorted().toList(), ph.findAll(v).map { it.value }.sorted().toList())
            assertTrue(k, v.isNotBlank())
        }
    }

    @Test
    fun languageTagsRoundTrip() {
        assertEquals(AppLanguage.MALAY, AppLanguage.fromTag("ms"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("en"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag(null))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag("fr"))
    }
}
