package com.diniy.duit.core.locale

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.diniy.duit.R
import java.util.Locale

/**
 * Translates fixed English text that lives in models and enums (onboarding pages, tax categories,
 * sticker names...) without changing their types. Each such text has an `m_` string resource whose
 * English value is the model text; anything without one is shown as is.
 * shortcut: lookup by English value, upgrade to resource ids in the models during the IA overhaul.
 */
object ModelText {
    @Volatile private var byEnglish: Map<String, Int>? = null

    fun get(context: Context, text: String): String {
        val map = byEnglish ?: build(context).also { byEnglish = it }
        return map[text]?.let(context::getString) ?: text
    }

    private fun build(context: Context): Map<String, Int> {
        val config = Configuration(context.resources.configuration).apply { setLocale(Locale.ENGLISH) }
        val english = context.createConfigurationContext(config)
        return R.string::class.java.fields.filter { it.name.startsWith("m_") }
            .associate { f -> f.getInt(null).let { id -> english.getString(id) to id } }
    }
}

@Composable
fun tr(text: String): String = ModelText.get(LocalContext.current, text)
