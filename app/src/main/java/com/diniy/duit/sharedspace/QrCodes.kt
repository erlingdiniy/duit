package com.diniy.duit.sharedspace

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.File

/** QR in and out, on the phone only. */
object QrCodes {
    fun encode(text: String, sizePx: Int): Bitmap {
        val m = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, sizePx, sizePx, mapOf(EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M, EncodeHintType.MARGIN to 2))
        val px = IntArray(m.width * m.height) { i -> if (m[i % m.width, i / m.width]) Color.BLACK else Color.WHITE }
        return Bitmap.createBitmap(px, m.width, m.height, Bitmap.Config.ARGB_8888)
    }

    /** Reads a QR from a photo (downsampled to keep memory low). null when none is found. */
    fun decode(photo: File): String? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(photo.path, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1600) sample *= 2
        val bmp = BitmapFactory.decodeFile(photo.path, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
        return try {
            val px = IntArray(bmp.width * bmp.height).also { bmp.getPixels(it, 0, bmp.width, 0, 0, bmp.width, bmp.height) }
            val source = RGBLuminanceSource(bmp.width, bmp.height, px)
            // Camera photos suit the hybrid binarizer; flat screenshots and low-contrast shots sometimes need the others.
            val attempts = listOf<Pair<(RGBLuminanceSource) -> BinaryBitmap, Map<DecodeHintType, Any>>>(
                { s: RGBLuminanceSource -> BinaryBitmap(HybridBinarizer(s)) } to mapOf(DecodeHintType.TRY_HARDER to true),
                { s: RGBLuminanceSource -> BinaryBitmap(com.google.zxing.common.GlobalHistogramBinarizer(s)) } to mapOf(DecodeHintType.TRY_HARDER to true),
                { s: RGBLuminanceSource -> BinaryBitmap(HybridBinarizer(s)) } to mapOf(DecodeHintType.PURE_BARCODE to true)
            )
            attempts.firstNotNullOfOrNull { (bin, hints) -> runCatching { QRCodeReader().decode(bin(source), hints).text }.getOrNull() }
        } finally { bmp.recycle() }
    }
}
