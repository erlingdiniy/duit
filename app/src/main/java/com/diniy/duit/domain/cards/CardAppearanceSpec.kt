package com.diniy.duit.domain.cards

import androidx.compose.runtime.Immutable
import org.json.JSONObject
import kotlin.math.pow

enum class CardAppearanceStyle(val label: String) {
    BANK_INSPIRED("Bank"),
    DEFAULT_THEME("Theme"),
    SOLID("Minimal"),
    GRADIENT("Gradient"),
    CUSTOM_IMAGE("Custom Image")
}

enum class CardTextTone(val label: String) {
    AUTO("Auto"),
    LIGHT("Light"),
    DARK("Dark")
}

/**
 * Pure non-sensitive visual appearance specification for a tracked bank/e-wallet card.
 * Stored as JSON in `cards.appearanceJson`. Never stores PINs, PANs, CVVs, or credentials.
 */
@Immutable
data class CardAppearanceSpec(
    val style: CardAppearanceStyle = CardAppearanceStyle.BANK_INSPIRED,
    val primaryArgb: Long? = null,
    val secondaryArgb: Long? = null,
    val gradientAngleDeg: Float = 135f,
    val imageFileName: String? = null,
    val cropOffsetX: Float = 0f,
    val cropOffsetY: Float = 0f,
    val zoomScale: Float = 1f,
    val overlayStrength: Float = 0.36f,
    val blurDp: Float = 0f,
    val textTone: CardTextTone = CardTextTone.AUTO,
    val computedLuminance: Float? = null
) {
    fun normalized(): CardAppearanceSpec = copy(
        gradientAngleDeg = gradientAngleDeg.coerceIn(0f, 360f),
        cropOffsetX = cropOffsetX.coerceIn(-1f, 1f),
        cropOffsetY = cropOffsetY.coerceIn(-1f, 1f),
        zoomScale = zoomScale.coerceIn(1f, 3f),
        overlayStrength = overlayStrength.coerceIn(0f, 0.85f),
        blurDp = blurDp.coerceIn(0f, 14f),
        computedLuminance = computedLuminance?.coerceIn(0f, 1f)
    )

    fun toJsonString(): String {
        val clean = normalized()
        return JSONObject().apply {
            put("style", clean.style.name)
            clean.primaryArgb?.let { put("primaryArgb", it) }
            clean.secondaryArgb?.let { put("secondaryArgb", it) }
            put("gradientAngleDeg", clean.gradientAngleDeg.toDouble())
            clean.imageFileName?.takeIf { it.isNotBlank() }?.let { put("imageFileName", it) }
            put("cropOffsetX", clean.cropOffsetX.toDouble())
            put("cropOffsetY", clean.cropOffsetY.toDouble())
            put("zoomScale", clean.zoomScale.toDouble())
            put("overlayStrength", clean.overlayStrength.toDouble())
            put("blurDp", clean.blurDp.toDouble())
            put("textTone", clean.textTone.name)
            clean.computedLuminance?.let { put("computedLuminance", it.toDouble()) }
        }.toString()
    }

    companion object {
        fun fromJsonOrNull(raw: String?): CardAppearanceSpec? {
            if (raw.isNullOrBlank()) return null
            return runCatching {
                val obj = JSONObject(raw)
                val style = CardAppearanceStyle.entries.firstOrNull { it.name == obj.optString("style") }
                    ?: CardAppearanceStyle.BANK_INSPIRED
                val tone = CardTextTone.entries.firstOrNull { it.name == obj.optString("textTone") }
                    ?: CardTextTone.AUTO
                CardAppearanceSpec(
                    style = style,
                    primaryArgb = if (obj.has("primaryArgb") && !obj.isNull("primaryArgb")) obj.getLong("primaryArgb") else null,
                    secondaryArgb = if (obj.has("secondaryArgb") && !obj.isNull("secondaryArgb")) obj.getLong("secondaryArgb") else null,
                    gradientAngleDeg = obj.optDouble("gradientAngleDeg", 135.0).toFloat(),
                    imageFileName = obj.optString("imageFileName", "").takeIf { it.isNotBlank() },
                    cropOffsetX = obj.optDouble("cropOffsetX", 0.0).toFloat(),
                    cropOffsetY = obj.optDouble("cropOffsetY", 0.0).toFloat(),
                    zoomScale = obj.optDouble("zoomScale", 1.0).toFloat(),
                    overlayStrength = obj.optDouble("overlayStrength", 0.36).toFloat(),
                    blurDp = obj.optDouble("blurDp", 0.0).toFloat(),
                    textTone = tone,
                    computedLuminance = if (obj.has("computedLuminance") && !obj.isNull("computedLuminance")) {
                        obj.getDouble("computedLuminance").toFloat()
                    } else null
                ).normalized()
            }.getOrNull()
        }

        /** Computes WCAG 2.x relative luminance (0 = black, 1 = white) from packed ARGB integers. */
        fun estimateRelativeLuminance(argbSamples: IntArray): Float {
            if (argbSamples.isEmpty()) return 0.35f
            var total = 0.0
            for (c in argbSamples) {
                total += argbRelativeLuminance(c)
            }
            return (total / argbSamples.size.toDouble()).toFloat().coerceIn(0f, 1f)
        }

        fun argbRelativeLuminance(argb: Int): Double {
            fun linearize(channel255: Int): Double {
                val s = channel255 / 255.0
                return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
            }
            val r = linearize((argb ushr 16) and 0xFF)
            val g = linearize((argb ushr 8) and 0xFF)
            val b = linearize(argb and 0xFF)
            return 0.2126 * r + 0.7152 * g + 0.0722 * b
        }

        /**
         * Determines whether foreground text on a card surface should be light (white) vs dark ink.
         * Factors in custom overlay darkening scrim strength when [textTone] is [CardTextTone.AUTO].
         */
        fun shouldUseLightForeground(
            surfaceLuminance: Float,
            textTone: CardTextTone,
            overlayStrength: Float = 0f,
            hasCustomImage: Boolean = false
        ): Boolean = when (textTone) {
            CardTextTone.LIGHT -> true
            CardTextTone.DARK -> false
            CardTextTone.AUTO -> {
                if (hasCustomImage) {
                    // For custom photos paired with a dark gradient scrim, push contrast toward readable white
                    // unless the background is very bright with minimal scrim.
                    val effectiveLum = surfaceLuminance * (1f - overlayStrength.coerceIn(0f, 0.85f) * 0.72f)
                    effectiveLum < 0.56f
                } else {
                    surfaceLuminance < 0.44f
                }
            }
        }
    }
}
