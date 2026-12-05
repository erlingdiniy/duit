package com.diniy.duit.core.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import androidx.exifinterface.media.ExifInterface
import com.googlecode.tesseract.android.TessBaseAPI
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.File
import java.io.IOException

/**
 * On-device OCR with Tesseract (tessdata_fast English + Malay, bundled in assets/tessdata).
 * Nothing leaves the phone: no cloud OCR, no telemetry. One engine at a time (Tesseract is not thread-safe).
 */
object LocalOcr {
    data class Output(val text: String, val meanConfidence: Int, val millis: Long, val width: Int, val height: Int)

    private const val LANGS = "eng+msa"
    private val lock = Any()

    /** Copies the bundled models to filesDir/tessdata once (Tesseract needs real files). */
    private fun dataPath(context: Context): String {
        val dir = File(context.filesDir, "ocr/tessdata").apply { mkdirs() }
        listOf("eng", "msa").forEach { lang ->
            val f = File(dir, "$lang.traineddata")
            if (!f.exists() || f.length() == 0L) context.assets.open("tessdata/$lang.traineddata").use { i -> f.outputStream().use { i.copyTo(it) } }
        }
        return dir.parentFile!!.absolutePath
    }

    /** Grayscale + contrast and a sensible size (long side ~2000 px): what Tesseract reads best. */
    fun preprocess(src: Bitmap): Bitmap {
        val longSide = maxOf(src.width, src.height)
        val scale = when { longSide > 2400 -> 2000f / longSide; longSide < 1000 -> 1600f / longSide; else -> 1f }
        val w = (src.width * scale).toInt().coerceAtLeast(1)
        val h = (src.height * scale).toInt().coerceAtLeast(1)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val gray = ColorMatrix().apply { setSaturation(0f) }
        val c = 1.4f; val t = (1f - c) * 128f
        gray.postConcat(ColorMatrix(floatArrayOf(c, 0f, 0f, 0f, t, 0f, c, 0f, 0f, t, 0f, 0f, c, 0f, t, 0f, 0f, 0f, 1f, 0f)))
        Canvas(out).drawBitmap(src, Matrix().apply { setScale(scale, scale) }, Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = ColorMatrixColorFilter(gray) })
        return out
    }

    fun recognize(context: Context, bitmap: Bitmap): Output = synchronized(lock) {
        val start = SystemClock.elapsedRealtime()
        val img = preprocess(bitmap)
        val api = TessBaseAPI()
        try {
            if (!api.init(dataPath(context), LANGS, TessBaseAPI.OEM_LSTM_ONLY)) throw IOException("OCR engine could not start")
            api.pageSegMode = TessBaseAPI.PageSegMode.PSM_AUTO
            api.setImage(img)
            val text = api.utF8Text.orEmpty()
            Output(text, api.meanConfidence(), SystemClock.elapsedRealtime() - start, img.width, img.height)
        } finally {
            api.recycle()
            if (img !== bitmap) img.recycle()
        }
    }

    /** Decodes an image file with EXIF rotation applied and memory-safe downsampling. */
    fun decodeImage(file: File): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        require(bounds.outWidth > 0) { "This file is not an image" }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 3200) sample *= 2
        val bmp = BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample }) ?: throw IOException("Couldn't read the image")
        val orientation = runCatching {
            ExifInterface(file.absolutePath).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        val deg = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f; ExifInterface.ORIENTATION_ROTATE_180 -> 180f; ExifInterface.ORIENTATION_ROTATE_270 -> 270f; else -> 0f
        }
        return if (deg == 0f) bmp else Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(deg) }, true).also { if (it !== bmp) bmp.recycle() }
    }
}

/** Local PDF statement text: embedded text first; only pages without text are rendered and OCR'd. */
object StatementPdf {
    const val MAX_BYTES = 10L * 1024 * 1024
    const val MAX_PAGES = 40

    data class Result(val text: String, val pages: Int, val ocrPages: Int)

    fun extract(context: Context, file: File): Result {
        require(file.length() in 1..MAX_BYTES) { "PDF must be under 10 MB." }
        PDFBoxResourceLoader.init(context.applicationContext)
        val pageTexts = try {
            PDDocument.load(file).use { doc ->
                require(doc.numberOfPages in 1..MAX_PAGES) { "PDF has too many pages (max $MAX_PAGES)." }
                val stripper = PDFTextStripper().apply { sortByPosition = true }
                (1..doc.numberOfPages).map { p -> stripper.startPage = p; stripper.endPage = p; stripper.getText(doc) }
            }
        } catch (e: InvalidPasswordException) {
            throw IOException("This PDF is password-protected. Open it in your bank app or PDF viewer, save an unlocked copy, then import that.")
        } catch (e: IOException) {
            throw IOException("This PDF couldn't be read. It may be damaged.")
        }
        var ocr = 0
        val texts = pageTexts.mapIndexed { i, t ->
            if (t.trim().length >= 40) t else {
                ocr++
                runCatching {
                    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
                        PdfRenderer(fd).use { r ->
                            r.openPage(i).use { page ->
                                val maxDim = maxOf(page.width, page.height)
                                if (page.width <= 0 || page.height <= 0 || maxDim <= 0) {
                                    ""
                                } else {
                                    val scale = 2000f / maxDim
                                    val bmpW = (page.width * scale).toInt().coerceAtLeast(1)
                                    val bmpH = (page.height * scale).toInt().coerceAtLeast(1)
                                    val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                                    try {
                                        bmp.eraseColor(android.graphics.Color.WHITE)
                                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                        LocalOcr.recognize(context, bmp).text
                                    } finally {
                                        bmp.recycle()
                                    }
                                }
                            }
                        }
                    }
                }.getOrDefault("")
            }
        }
        return Result(texts.joinToString("\n"), pageTexts.size, ocr)
    }
}
