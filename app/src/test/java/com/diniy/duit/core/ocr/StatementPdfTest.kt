package com.diniy.duit.core.ocr

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import java.io.File
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Guards the PDF import path against dependency bumps (pdfbox-android + BouncyCastle). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class StatementPdfTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val line = "QA STATEMENT 01/12 GROCERY PURCHASE RM 25.50 BALANCE RM 4,976.35"

    private fun pdf(protect: Boolean, userPassword: String = "user-pw"): File {
        PDFBoxResourceLoader.init(context)
        val file = File.createTempFile("statement", ".pdf", context.cacheDir)
        PDDocument().use { doc ->
            val page = PDPage().also(doc::addPage)
            PDPageContentStream(doc, page).use { cs ->
                cs.beginText()
                cs.setFont(PDType1Font.HELVETICA, 10f)
                cs.newLineAtOffset(40f, 700f)
                cs.showText(line)
                cs.endText()
            }
            if (protect) {
                doc.protect(StandardProtectionPolicy("owner-pw", userPassword, AccessPermission()).apply { encryptionKeyLength = 256 })
            }
            doc.save(file)
        }
        return file
    }

    @Test
    fun plainPdf_extractsEmbeddedText_withoutOcr() {
        val result = StatementPdf.extract(context, pdf(protect = false))
        assertEquals(1, result.pages)
        assertEquals(0, result.ocrPages)
        assertTrue(result.text, result.text.contains("GROCERY PURCHASE RM 25.50"))
    }

    @Test
    fun ownerPasswordOnlyPdf_likeManyBankStatements_isDecryptedAndRead() {
        val result = StatementPdf.extract(context, pdf(protect = true, userPassword = ""))
        assertEquals(0, result.ocrPages)
        assertTrue(result.text, result.text.contains("GROCERY PURCHASE RM 25.50"))
    }

    @Test
    fun passwordProtectedPdf_isRejectedWithFriendlyMessage() {
        try {
            StatementPdf.extract(context, pdf(protect = true))
            fail("Expected IOException")
        } catch (e: IOException) {
            assertTrue(e.message.orEmpty(), e.message.orEmpty().contains("password-protected"))
        }
    }
}
