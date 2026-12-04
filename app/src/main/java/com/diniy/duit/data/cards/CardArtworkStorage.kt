package com.diniy.duit.data.cards

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.LruCache
import com.diniy.duit.domain.cards.CardAppearanceSpec
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlin.math.max

/** Validated, EXIF-stripped card artwork ready for preview before saving to disk. */
data class PreparedCardArtwork(
    val jpegBytes: ByteArray,
    val previewBitmap: Bitmap,
    val computedLuminance: Float
)

/**
 * Manages app-private bank card artwork images under `filesDir/card_artwork/`.
 * - Uses Android Photo Picker / scoped URIs with zero broad storage permissions.
 * - Strips all EXIF/camera/location metadata by re-encoding normalized RGB pixels cleanly to JPEG.
 * - Maintains a bounded in-memory LruCache so 120 Hz card scrolling stays lock-free.
 * - Supports crash-safe staged restore aligned with [ReceiptFileStorage].
 */
class CardArtworkStorage(private val rootDir: File) {

    constructor(context: Context) : this(File(context.filesDir, ARTWORK_DIR_NAME))

    private val bitmapCache = object : LruCache<String, Bitmap>(CACHE_MAX_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.allocationByteCount
    }

    private fun ensureDir(): File {
        recoverInterruptedSwap()
        return rootDir.apply { mkdirs() }
    }

    private fun recoverInterruptedSwap() {
        val commitMarker = siblingDir(COMMIT_MARKER_SUFFIX)
        val staging = siblingDir(STAGING_SUFFIX)
        val old = siblingDir(OLD_SUFFIX)
        if (commitMarker.exists()) {
            if (staging.isDirectory) {
                if (rootDir.exists()) {
                    old.deleteRecursively()
                    if (!rootDir.renameTo(old)) return
                }
                if (staging.renameTo(rootDir)) {
                    commitMarker.deleteRecursively()
                    old.deleteRecursively()
                }
            } else {
                commitMarker.deleteRecursively()
                old.deleteRecursively()
            }
            bitmapCache.evictAll()
            return
        }
        if (!rootDir.exists() && old.isDirectory) {
            old.renameTo(rootDir)
        }
    }

    fun sanitizeFileName(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.contains('/') || trimmed.contains('\\') || trimmed.contains("..")) {
            return null
        }
        val clean = File(trimmed).name
        if (clean.isEmpty() || clean == "." || clean == ".." || !SAFE_NAME_REGEX.matches(clean)) {
            return null
        }
        return clean
    }

    fun resolveFile(fileName: String): File? {
        val safe = sanitizeFileName(fileName) ?: return null
        val file = File(ensureDir(), safe)
        return file.takeIf { it.exists() && it.isFile }
    }

    /**
     * Reads, rotates, downsamples, computes average luminance, and strips EXIF metadata from [uri]
     * in memory so cancelling the editor never writes orphan files to disk.
     */
    fun prepareFromUri(context: Context, uri: Uri): PreparedCardArtwork {
        val raw = readCappedBytes(context, uri, MAX_RAW_IMAGE_BYTES)
        return prepareFromRawBytes(raw)
    }

    /** Exposed for unit tests to verify EXIF stripping, luminance estimation, and bounds checks cleanly. */
    internal fun prepareFromRawBytes(raw: ByteArray): PreparedCardArtwork {
        if (raw.isEmpty() || raw.size > MAX_RAW_IMAGE_BYTES) {
            throw IOException("Image file is empty or exceeds size limit.")
        }
        val orientation = runCatching {
            ExifInterface(ByteArrayInputStream(raw)).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IOException("Selected file is not a supported image.")
        }

        val sample = computeInSampleSize(bounds.outWidth, bounds.outHeight, MAX_ARTWORK_DIMENSION_PX)
        val decoded = BitmapFactory.decodeByteArray(
            raw,
            0,
            raw.size,
            BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
        ) ?: throw IOException("Unable to decode selected image.")

        val oriented = applyExifOrientation(decoded, orientation)
        if (oriented !== decoded) decoded.recycle()

        val scaled = scaleDownIfNeeded(oriented, MAX_ARTWORK_DIMENSION_PX)
        if (scaled !== oriented) oriented.recycle()

        val luminance = sampleBitmapLuminance(scaled)
        // Re-encoding bitmap pixels produces a fresh JPEG stream with zero EXIF/GPS metadata.
        val jpegBytes = ByteArrayOutputStream().use { out ->
            check(scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)) { "Image compression failed." }
            out.toByteArray()
        }
        if (jpegBytes.size > MAX_FILE_BYTES) {
            scaled.recycle()
            throw IOException("Processed card artwork exceeds ${MAX_FILE_BYTES / (1024 * 1024)} MB limit.")
        }
        return PreparedCardArtwork(
            jpegBytes = jpegBytes,
            previewBitmap = scaled,
            computedLuminance = luminance
        )
    }

    /** Commits a prepared image to `filesDir/card_artwork/` and primes the LRU cache. */
    fun commitPreparedArtwork(prepared: PreparedCardArtwork): String {
        val fileName = "cardart_${UUID.randomUUID().toString().replace("-", "")}.jpg"
        val target = File(ensureDir(), fileName)
        target.writeBytes(prepared.jpegBytes)
        bitmapCache.put(fileName, prepared.previewBitmap)
        return fileName
    }

    /** Loads downsampled card artwork bitmap via LRU cache + safe disk decode. */
    fun loadBitmap(fileName: String, maxDimensionPx: Int = 960): Bitmap? {
        val safe = sanitizeFileName(fileName) ?: return null
        bitmapCache.get(safe)?.let { cached ->
            if (!cached.isRecycled) return cached
            bitmapCache.remove(safe)
        }
        val file = resolveFile(safe) ?: return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val sample = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDimensionPx)
        val bmp = BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
        ) ?: return null
        bitmapCache.put(safe, bmp)
        return bmp
    }

    fun deleteFile(fileName: String?) {
        val safe = fileName?.let(::sanitizeFileName) ?: return
        bitmapCache.remove(safe)
        val file = File(ensureDir(), safe)
        if (file.exists()) file.delete()
    }

    fun readFileBytes(fileName: String): ByteArray? {
        val file = resolveFile(fileName) ?: return null
        if (file.length() > MAX_FILE_BYTES) return null
        return runCatching { file.readBytes() }.getOrNull()
    }

    fun storedFileSize(fileName: String): Long = resolveFile(fileName)?.length() ?: 0L

    fun removeOrphanFiles(referencedNames: Set<String>) {
        val dir = ensureDir()
        val safeRefs = referencedNames.mapNotNull(::sanitizeFileName).toSet()
        dir.listFiles()?.forEach { f ->
            if (f.isFile && f.name !in safeRefs) {
                bitmapCache.remove(f.name)
                f.delete()
            }
        }
    }

    fun stageRestoredFiles(filesByName: Map<String, ByteArray>): File {
        val staging = siblingDir(STAGING_SUFFIX)
        staging.deleteRecursively()
        if (!staging.mkdirs()) throw IOException("Could not prepare card artwork restore folder.")
        try {
            filesByName.forEach { (name, bytes) ->
                val safe = sanitizeFileName(name)
                if (safe != null && bytes.isNotEmpty() && bytes.size <= MAX_FILE_BYTES) {
                    File(staging, safe).writeBytes(bytes)
                }
            }
        } catch (t: Throwable) {
            staging.deleteRecursively()
            throw t
        }
        return staging
    }

    fun commitStagedRestore(staging: File) {
        recoverInterruptedSwap()
        val old = siblingDir(OLD_SUFFIX)
        val commitMarker = siblingDir(COMMIT_MARKER_SUFFIX)
        old.deleteRecursively()
        commitMarker.deleteRecursively()
        if (!commitMarker.createNewFile()) {
            throw IOException("Could not record card artwork restore marker.")
        }
        if (rootDir.exists() && !rootDir.renameTo(old)) {
            commitMarker.delete()
            throw IOException("Could not swap card artwork folder.")
        }
        if (!staging.renameTo(rootDir)) {
            old.renameTo(rootDir)
            commitMarker.delete()
            throw IOException("Could not swap card artwork folder.")
        }
        bitmapCache.evictAll()
        commitMarker.delete()
        old.deleteRecursively()
    }

    fun discardStagedRestore(staging: File) {
        staging.deleteRecursively()
    }

    fun clearAllFiles() {
        bitmapCache.evictAll()
        rootDir.listFiles()?.forEach { if (it.isFile) it.delete() }
        siblingDir(STAGING_SUFFIX).deleteRecursively()
        siblingDir(OLD_SUFFIX).deleteRecursively()
        siblingDir(COMMIT_MARKER_SUFFIX).deleteRecursively()
    }

    private fun siblingDir(suffix: String): File =
        File(rootDir.absoluteFile.parentFile, rootDir.name + suffix)

    private fun readCappedBytes(context: Context, uri: Uri, maxBytes: Long): ByteArray {
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IOException("Could not open selected photo.")
        return input.use { stream ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(16 * 1024)
            var total = 0L
            while (true) {
                val read = stream.read(buf)
                if (read <= 0) break
                total += read
                if (total > maxBytes) {
                    throw IOException("Selected photo exceeds ${maxBytes / (1024 * 1024)} MB limit.")
                }
                out.write(buf, 0, read)
            }
            out.toByteArray()
        }
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f); matrix.preScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f); matrix.preScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return runCatching {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }.getOrDefault(bitmap)
    }

    private fun sampleBitmapLuminance(bitmap: Bitmap): Float {
        val cols = 12
        val rows = 8
        val samples = IntArray(cols * rows)
        var idx = 0
        for (y in 0 until rows) {
            val py = ((y + 0.5f) / rows * bitmap.height).toInt().coerceIn(0, (bitmap.height - 1).coerceAtLeast(0))
            for (x in 0 until cols) {
                val px = ((x + 0.5f) / cols * bitmap.width).toInt().coerceIn(0, (bitmap.width - 1).coerceAtLeast(0))
                samples[idx++] = bitmap.getPixel(px, py)
            }
        }
        return CardAppearanceSpec.estimateRelativeLuminance(samples)
    }

    private fun computeInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        val largest = max(width, height)
        while (largest / (sample * 2) >= maxDim) {
            sample *= 2
        }
        return sample
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val w = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val h = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }

    companion object {
        const val ARTWORK_DIR_NAME = "card_artwork"
        const val MAX_FILE_BYTES = 3L * 1024L * 1024L
        const val MAX_BACKUP_ARTWORK_BYTES = 8L * 1024L * 1024L
        private const val MAX_RAW_IMAGE_BYTES = 20L * 1024L * 1024L
        private const val MAX_ARTWORK_DIMENSION_PX = 1280
        private const val JPEG_QUALITY = 84
        private const val CACHE_MAX_BYTES = 6 * 1024 * 1024
        private const val STAGING_SUFFIX = ".restore-staging"
        private const val OLD_SUFFIX = ".restore-old"
        private const val COMMIT_MARKER_SUFFIX = ".restore-commit"
        private val SAFE_NAME_REGEX = Regex("^[A-Za-z0-9._-]+$")
    }
}
