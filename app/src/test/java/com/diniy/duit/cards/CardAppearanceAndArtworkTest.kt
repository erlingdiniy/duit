package com.diniy.duit.cards

import android.graphics.Bitmap
import android.graphics.Color
import android.media.ExifInterface
import com.diniy.duit.backup.BackupCryptoEngine
import com.diniy.duit.backup.BackupEnvelopeHeader
import com.diniy.duit.backup.BackupSerializer
import com.diniy.duit.backup.PortablePreferencesBackup
import com.diniy.duit.backup.PortablePrivacyPreferences
import com.diniy.duit.data.cards.CardArtworkStorage
import com.diniy.duit.data.local.dao.LedgerDatabaseSnapshot
import com.diniy.duit.data.local.entity.CardEntity
import com.diniy.duit.domain.cards.CardAppearanceSpec
import com.diniy.duit.domain.cards.CardAppearanceStyle
import com.diniy.duit.domain.cards.CardKind
import com.diniy.duit.domain.cards.CardTextTone
import com.diniy.duit.domain.model.AppSettingsSnapshot
import com.diniy.duit.notifications.NotificationSettingsSnapshot
import org.json.JSONObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CardAppearanceAndArtworkTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun appearanceSpec_roundTripsJsonAndNormalizesBounds() {
        val rawSpec = CardAppearanceSpec(
            style = CardAppearanceStyle.GRADIENT,
            primaryArgb = 0xFF0A4D7C,
            secondaryArgb = 0xFF3F2378,
            gradientAngleDeg = 420f,
            imageFileName = "cardart_abc123.jpg",
            cropOffsetX = -2.5f,
            cropOffsetY = 3.0f,
            zoomScale = 5.5f,
            overlayStrength = 1.4f,
            blurDp = 24f,
            textTone = CardTextTone.LIGHT,
            computedLuminance = 1.8f
        )
        val parsed = CardAppearanceSpec.fromJsonOrNull(rawSpec.toJsonString())
        assertNotNull(parsed)
        parsed!!
        assertEquals(CardAppearanceStyle.GRADIENT, parsed.style)
        assertEquals(0xFF0A4D7C, parsed.primaryArgb)
        assertEquals(0xFF3F2378, parsed.secondaryArgb)
        assertEquals(360f, parsed.gradientAngleDeg, 0.001f)
        assertEquals("cardart_abc123.jpg", parsed.imageFileName)
        assertEquals(-1f, parsed.cropOffsetX, 0.001f)
        assertEquals(1f, parsed.cropOffsetY, 0.001f)
        assertEquals(3f, parsed.zoomScale, 0.001f)
        assertEquals(0.85f, parsed.overlayStrength, 0.001f)
        assertEquals(14f, parsed.blurDp, 0.001f)
        assertEquals(CardTextTone.LIGHT, parsed.textTone)
        assertEquals(1f, parsed.computedLuminance!!, 0.001f)
        assertNull(CardAppearanceSpec.fromJsonOrNull("{invalid json"))
        assertNull(CardAppearanceSpec.fromJsonOrNull(" "))
    }

    @Test
    fun appearanceSpec_luminanceAndContrastAdaptCleanly() {
        val darkLum = CardAppearanceSpec.estimateRelativeLuminance(intArrayOf(Color.BLACK, 0xFF1B1F3B.toInt()))
        val lightLum = CardAppearanceSpec.estimateRelativeLuminance(intArrayOf(Color.WHITE, 0xFFF5F7E8.toInt()))
        assertTrue(darkLum < 0.05f)
        assertTrue(lightLum > 0.85f)

        assertTrue(CardAppearanceSpec.shouldUseLightForeground(darkLum, CardTextTone.AUTO))
        assertFalse(CardAppearanceSpec.shouldUseLightForeground(lightLum, CardTextTone.AUTO))
        assertTrue(CardAppearanceSpec.shouldUseLightForeground(lightLum, CardTextTone.LIGHT))
        assertFalse(CardAppearanceSpec.shouldUseLightForeground(darkLum, CardTextTone.DARK))

        // Bright photo stays dark-text with zero scrim, switches to white text once darkened enough.
        assertFalse(
            CardAppearanceSpec.shouldUseLightForeground(
                surfaceLuminance = 0.90f,
                textTone = CardTextTone.AUTO,
                overlayStrength = 0f,
                hasCustomImage = true
            )
        )
        assertTrue(
            CardAppearanceSpec.shouldUseLightForeground(
                surfaceLuminance = 0.80f,
                textTone = CardTextTone.AUTO,
                overlayStrength = 0.70f,
                hasCustomImage = true
            )
        )
    }

    @Test
    fun artworkStorage_stripsExifMetadataAndNormalizesOrientation() {
        val storage = CardArtworkStorage(File(tempFolder.root, "card_artwork"))
        val srcBitmap = Bitmap.createBitmap(16, 8, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(220, 210, 40))
        }
        val rawJpegFile = File(tempFolder.root, "camera_raw.jpg")
        rawJpegFile.outputStream().use { out ->
            assertTrue(srcBitmap.compress(Bitmap.CompressFormat.JPEG, 95, out))
        }
        srcBitmap.recycle()

        ExifInterface(rawJpegFile.absolutePath).apply {
            setAttribute(ExifInterface.TAG_MAKE, "SensitiveCameraMake")
            setAttribute(ExifInterface.TAG_MODEL, "SecretPhone99")
            setAttribute(ExifInterface.TAG_GPS_LATITUDE, "3/1,8/1,50/1")
            setAttribute(ExifInterface.TAG_GPS_LATITUDE_REF, "N")
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
            saveAttributes()
        }

        val prepared = storage.prepareFromRawBytes(rawJpegFile.readBytes())
        assertTrue(prepared.computedLuminance in 0f..1f)
        // Rotating a 16x8 bitmap 90 degrees swaps its width and height.
        assertEquals(8, prepared.previewBitmap.width)
        assertEquals(16, prepared.previewBitmap.height)

        val exif = ExifInterface(ByteArrayInputStream(prepared.jpegBytes))
        assertNull(exif.getAttribute(ExifInterface.TAG_MAKE))
        assertNull(exif.getAttribute(ExifInterface.TAG_MODEL))
        assertNull(exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE))
        val outOrientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_UNDEFINED)
        assertTrue(
            outOrientation == ExifInterface.ORIENTATION_UNDEFINED ||
                outOrientation == ExifInterface.ORIENTATION_NORMAL
        )

        val savedName = storage.commitPreparedArtwork(prepared)
        assertNotNull(storage.resolveFile(savedName))
        assertNotNull(storage.loadBitmap(savedName))
    }

    @Test
    fun artworkStorage_acceptsPngAndDefendsFileNamesAndStagedSwap() {
        val artworkRoot = File(tempFolder.root, "card_artwork")
        val storage = CardArtworkStorage(artworkRoot)

        assertNull(storage.sanitizeFileName("../secret.jpg"))
        assertNull(storage.sanitizeFileName("sub/card.jpg"))
        assertNull(storage.sanitizeFileName("bad name!.png"))
        assertEquals("cardart_123456.jpg", storage.sanitizeFileName("cardart_123456.jpg"))

        val pngBytes = ByteArrayOutputStream().use { out ->
            val bmp = Bitmap.createBitmap(12, 12, Bitmap.Config.ARGB_8888).apply {
                eraseColor(Color.BLUE)
            }
            assertTrue(bmp.compress(Bitmap.CompressFormat.PNG, 100, out))
            bmp.recycle()
            out.toByteArray()
        }
        val firstFile = storage.commitPreparedArtwork(storage.prepareFromRawBytes(pngBytes))
        val secondFile = storage.commitPreparedArtwork(storage.prepareFromRawBytes(pngBytes))

        storage.removeOrphanFiles(setOf(firstFile))
        assertNotNull(storage.resolveFile(firstFile))
        assertNull(storage.resolveFile(secondFile))

        val discardedStage = storage.stageRestoredFiles(mapOf("cardart_restored.jpg" to byteArrayOf(1, 2, 3)))
        storage.discardStagedRestore(discardedStage)
        assertNotNull(storage.resolveFile(firstFile))
        assertNull(storage.resolveFile("cardart_restored.jpg"))

        val committedStage = storage.stageRestoredFiles(
            mapOf(
                "cardart_restored.jpg" to byteArrayOf(4, 5, 6),
                "../evil.jpg" to byteArrayOf(9, 9)
            )
        )
        storage.commitStagedRestore(committedStage)
        assertNull(storage.resolveFile(firstFile))
        assertArrayEquals(byteArrayOf(4, 5, 6), storage.readFileBytes("cardart_restored.jpg"))
        assertFalse(File(artworkRoot, "evil.jpg").exists())
    }

    @Test
    fun backupSerializer_roundTripsCardAppearanceAndArtworkWithV20Compatibility() {
        val specJson = CardAppearanceSpec(
            style = CardAppearanceStyle.CUSTOM_IMAGE,
            primaryArgb = 0xFF1B1F3B,
            imageFileName = "cardart_test99.jpg",
            cropOffsetX = 0.25f,
            cropOffsetY = -0.15f,
            zoomScale = 1.6f,
            overlayStrength = 0.42f,
            blurDp = 4f,
            textTone = CardTextTone.LIGHT,
            computedLuminance = 0.65f
        ).toJsonString()
        val card = CardEntity(
            id = 7L,
            name = "Maybank Travel",
            kind = CardKind.CREDIT,
            bank = "Maybank",
            network = "VISA",
            last4 = "4821",
            expiryMonth = 8,
            expiryYear = 2029,
            colorArgb = 0xFF1B1F3B,
            walletId = null,
            linkedDebtId = null,
            creditLimitSen = 500_000L,
            statementDay = 15,
            dueDays = 20,
            minPaymentBps = 500,
            minPaymentFloorSen = 5_000L,
            monthlyLimitSen = null,
            cashbackBps = 150,
            isArchived = false,
            createdAtEpochMs = 1_700_000_000_000L,
            appearanceJson = specJson
        )
        val fakeArtwork = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0x11, 0x22, 0xFF.toByte(), 0xD9.toByte())
        val payload = BackupSerializer.encodePayload(
            ledger = emptyLedger().copy(cards = listOf(card)),
            preferences = PortablePreferencesBackup(
                appSettings = AppSettingsSnapshot(),
                notificationSettings = NotificationSettingsSnapshot(),
                privacyPreferences = PortablePrivacyPreferences()
            ),
            createdAtEpochMs = 1_700_000_000_123L,
            dbSchemaVersion = BackupCryptoEngine.CURRENT_DB_SCHEMA_VERSION,
            cardArtworkFiles = mapOf("cardart_test99.jpg" to fakeArtwork)
        )
        val header = BackupEnvelopeHeader(
            formatVersion = 1,
            dbSchemaVersion = BackupCryptoEngine.CURRENT_DB_SCHEMA_VERSION,
            createdAtEpochMs = 1_700_000_000_123L,
            kdf = "PBKDF2WithHmacSHA256",
            iterations = 150_000,
            salt = ByteArray(16),
            iv = ByteArray(12),
            ciphertext = ByteArray(16)
        )

        val decoded = BackupSerializer.decodePayload(header, payload)
        assertEquals(1, decoded.ledger.cards.size)
        assertEquals(specJson, decoded.ledger.cards.single().appearanceJson)
        assertArrayEquals(fakeArtwork, decoded.cardArtworkFiles["cardart_test99.jpg"])

        // Pre-v21 backups lack cards.appearanceJson and cardArtworkFiles: decode cleanly as null/empty.
        val legacyRoot = JSONObject(payload).apply {
            put("dbSchemaVersion", 20)
            remove("cardArtworkFiles")
            val arr = getJSONObject("ledger").getJSONArray("cards")
            arr.getJSONObject(0).remove("appearanceJson")
        }
        val legacyDecoded = BackupSerializer.decodePayload(header.copy(dbSchemaVersion = 20), legacyRoot.toString())
        assertEquals(1, legacyDecoded.ledger.cards.size)
        assertNull(legacyDecoded.ledger.cards.single().appearanceJson)
        assertTrue(legacyDecoded.cardArtworkFiles.isEmpty())
    }

    private fun emptyLedger() = LedgerDatabaseSnapshot(
        wallets = emptyList(),
        categories = emptyList(),
        salaryCycles = emptyList(),
        commitments = emptyList(),
        commissionSources = emptyList(),
        commissions = emptyList(),
        commissionPayments = emptyList(),
        commissionRuleVersions = emptyList(),
        dailySalesRecords = emptyList(),
        savingsGoals = emptyList(),
        savingsAllocations = emptyList(),
        savingsMovements = emptyList(),
        budgets = emptyList(),
        payLaterPlans = emptyList(),
        debts = emptyList(),
        obligationPayments = emptyList(),
        transactions = emptyList(),
        notificationHistory = emptyList()
    )
}
