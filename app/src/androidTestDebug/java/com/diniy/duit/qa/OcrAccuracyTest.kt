package com.diniy.duit.qa

import android.graphics.BitmapFactory
import android.os.Debug
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.diniy.duit.core.ocr.LocalOcr
import com.diniy.duit.domain.importer.ReceiptTextParser
import org.json.JSONArray
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Synthetic receipt photos (generated, no real data) with known merchant / total / date. Logs accuracy and timing. */
@RunWith(AndroidJUnit4::class)
class OcrAccuracyTest {
    @Test fun measureReceiptOcr() {
        val inst = InstrumentationRegistry.getInstrumentation()
        val testCtx = inst.context
        val appCtx = inst.targetContext
        val truth = JSONArray(testCtx.assets.open("ocr/truth.json").bufferedReader().readText())
        var total = 0; var merchant = 0; var date = 0; var millis = 0L; var peakKb = 0L
        for (i in 0 until truth.length()) {
            val t = truth.getJSONObject(i)
            val bmp = testCtx.assets.open("ocr/" + t.getString("file")).use { BitmapFactory.decodeStream(it) }
            val out = LocalOcr.recognize(appCtx, bmp)
            val r = ReceiptTextParser.parse(out.text)
            millis += out.millis
            peakKb = maxOf(peakKb, Debug.getNativeHeapAllocatedSize() / 1024)
            if (r.totalSen == t.getLong("total")) total++
            if (r.merchant.equals(t.getString("merchant"), true)) merchant++
            if (r.date?.toString() == t.getString("date")) date++
            Log.i("DuitOcrQa", "${t.getString("file")} conf=${out.meanConfidence} ms=${out.millis} merchant='${r.merchant}' total=${r.totalSen} date=${r.date}")
        }
        val n = truth.length()
        val summary = "OCR n=$n total=$total/$n merchant=$merchant/$n date=$date/$n avgMs=${millis / n} nativeHeapKb=$peakKb"
        Log.i("DuitOcrQa", summary)
        inst.sendStatus(0, android.os.Bundle().apply { putString("stream", summary + "\n") })
        assertTrue(summary, total + merchant + date > 0)
    }
}
