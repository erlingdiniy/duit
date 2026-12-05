package com.diniy.duit.feature.hub

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.diniy.duit.DuitApplication
import com.diniy.duit.R
import com.diniy.duit.core.currency.MyrFormatter
import com.diniy.duit.core.ocr.LocalOcr
import com.diniy.duit.core.ui.components.CandyTone
import com.diniy.duit.core.ui.components.FeatureFirstTimeGuideCard
import com.diniy.duit.core.ui.components.PrismaticButton
import com.diniy.duit.core.ui.components.PrismaticButtonVariant
import com.diniy.duit.core.ui.components.PrismaticMoneyField
import com.diniy.duit.core.ui.components.PrismaticTextField
import com.diniy.duit.core.ui.theme.SpatialTheme
import com.diniy.duit.domain.automation.MerchantCategorizer
import com.diniy.duit.domain.importer.CsvImport
import com.diniy.duit.domain.importer.ReceiptTextParser
import com.diniy.duit.domain.model.FinanceTransaction
import com.diniy.duit.domain.model.TransactionType
import com.diniy.duit.domain.receipt.ReceiptRecord
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Receipt scan: photo or image -> on-device Tesseract OCR -> editable form. Nothing is saved until the user taps
 * Save, and low-confidence reads are flagged. The original image is kept in Receipt Vault.
 */
internal fun LazyListScope.receiptScanTool() = item(key = "scan") {
    val context = LocalContext.current
    val c = (context.applicationContext as DuitApplication).container
    val scope = rememberCoroutineScope()
    val wallets by c.walletRepository.observeActiveWallets().collectAsState(initial = emptyList())
    val categories by c.categoryRepository.observeCategories().collectAsState(initial = emptyList())
    var busy by remember { mutableStateOf(false) }
    var sourceFilePath by rememberSaveable { mutableStateOf<String?>(null) }
    var sourceUriText by rememberSaveable { mutableStateOf<String?>(null) }
    val source: Pair<File?, Uri?>? = when {
        sourceFilePath != null -> File(sourceFilePath!!) to null
        sourceUriText != null -> null to Uri.parse(sourceUriText!!)
        else -> null
    }
    var merchant by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable { mutableStateOf("") }
    var categoryName by rememberSaveable { mutableStateOf<String?>(null) }
    var walletIndex by rememberSaveable { mutableStateOf(0) }
    var ocrInfo by rememberSaveable { mutableStateOf<String?>(null) }
    var ocrText by rememberSaveable { mutableStateOf("") }
    var lowConfidence by rememberSaveable { mutableStateOf(false) }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var scanSessionId by rememberSaveable { mutableStateOf(java.util.UUID.randomUUID().toString()) }
    var cameraFilePath by rememberSaveable { mutableStateOf<String?>(null) }

    fun runOcr(file: File, keep: Pair<File?, Uri?>) {
        busy = true; message = null
        scope.launch {
            runCatching {
                withContext(Dispatchers.Default) {
                    val bmp = LocalOcr.decodeImage(file)
                    try { LocalOcr.recognize(context, bmp) } finally { bmp.recycle() }
                }
            }.onSuccess { out ->
                val r = ReceiptTextParser.parse(out.text)
                merchant = r.merchant
                amount = r.totalSen?.let { MyrFormatter.formatInputValue(it) }.orEmpty()
                date = (r.date ?: LocalDate.now()).toString()
                categoryName = MerchantCategorizer.keywordCategory(r.merchant + " " + out.text.take(400))
                ocrText = out.text.take(1_500)
                lowConfidence = out.meanConfidence < 60 || r.confidence < 80
                ocrInfo = "Read on this phone in ${out.millis} ms · OCR confidence ${out.meanConfidence}% · fields found ${r.confidence}%"
                scanSessionId = java.util.UUID.randomUUID().toString()
                sourceFilePath = keep.first?.absolutePath
                sourceUriText = keep.second?.toString()
            }.onFailure { message = it.message ?: "Couldn't read the receipt." }
            busy = false
        }
    }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val path = cameraFilePath ?: return@rememberLauncherForActivityResult
        cameraFilePath = null
        val file = File(path)
        if (ok) runOcr(file, file to null) else file.delete()
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val tmp = File(context.cacheDir, "ocr-input.jpg")
        runCatching { context.contentResolver.openInputStream(uri)!!.use { i -> tmp.outputStream().use { i.copyTo(it) } } }
            .onSuccess { runOcr(tmp, null to uri) }.onFailure { message = context.getString(com.diniy.duit.R.string.t_couldn_t_open_that_image_5872) }
    }

    fun reset() { sourceFilePath = null; sourceUriText = null; merchant = ""; amount = ""; date = ""; ocrInfo = null; ocrText = ""; categoryName = null; scanSessionId = java.util.UUID.randomUUID().toString() }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (source == null) {
            FeatureFirstTimeGuideCard(
                icon = Icons.Rounded.CameraAlt,
                title = stringResource(R.string.guide_scan_title),
                description = stringResource(R.string.guide_scan_desc),
                highlights = listOf(
                    stringResource(R.string.guide_scan_h1),
                    stringResource(R.string.guide_scan_h2)
                ),
                tone = CandyTone.Peach
            )
        }
        InputsCard {
            Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_text_is_read_on_this_phone_with_tess))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_take_photo), enabled = !busy, modifier = Modifier.weight(1f), onClick = {
                    runCatching { c.receiptFileStorage.createTempCameraTarget(context) }.onSuccess { cameraFilePath = it.first.absolutePath; camera.launch(it.second) }
                        .onFailure { message = context.getString(com.diniy.duit.R.string.t_camera_isn_t_available_7c0e) }
                })
                PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_choose_image), enabled = !busy, variant = PrismaticButtonVariant.Secondary, modifier = Modifier.weight(1f), onClick = { gallery.launch("image/*") })
            }
            if (busy) Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_reading_the_receipt))
            message?.let { Text(it, color = SpatialTheme.colors.expense, style = SpatialTheme.typography.supportingInfo) }
        }
        if (source != null) {
            InputsCard {
                ocrInfo?.let { Caption(it) }
                if (lowConfidence) Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_some_details_may_be_wrong_please_che), color = SpatialTheme.colors.warning, style = SpatialTheme.typography.supportingInfo)
                PrismaticTextField(merchant, { merchant = it.take(60) }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_merchant_0ed5))
                PrismaticMoneyField(amount, { amount = it }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_total_b259))
                PrismaticTextField(date, { date = it.take(10) }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_date_yyyy_mm_dd_d59d), errorText = if (date.isNotBlank() && runCatching { LocalDate.parse(date) }.isFailure) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_use_yyyy_mm_dd_8a01) else null)
                val expenseCats = categories.filter { it.type == TransactionType.EXPENSE && !it.isArchived }
                PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_category_x_515e, (categoryName ?: androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_other_expense_dac9))), variant = PrismaticButtonVariant.Ghost, modifier = Modifier.fillMaxWidth(), enabled = expenseCats.isNotEmpty(), onClick = {
                    val i = expenseCats.indexOfFirst { it.name == categoryName }
                    categoryName = expenseCats.getOrNull((i + 1) % expenseCats.size)?.name
                })
                PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_wallet_x_38ad, (wallets.getOrNull(walletIndex)?.name ?: androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_add_a_wallet_first_cfc5))), variant = PrismaticButtonVariant.Ghost, modifier = Modifier.fillMaxWidth(), enabled = wallets.size > 1, onClick = { walletIndex = (walletIndex + 1) % wallets.size })
                val total = MyrFormatter.parseToSen(amount)
                val day = runCatching { LocalDate.parse(date) }.getOrNull()
                fun save(record: Boolean) {
                    if (day == null || merchant.isBlank()) { message = context.getString(com.diniy.duit.R.string.t_add_a_merchant_and_a_valid_date_2755); return }
                    busy = true
                    scope.launch {
                        runCatching {
                            withContext(Dispatchers.IO) {
                                val att = source?.first?.takeIf { it.exists() }?.let { c.receiptFileStorage.importCameraFile(it) }
                                    ?: source?.second?.let { c.receiptFileStorage.importFromUri(context, it) }
                                val cat = categories.firstOrNull { it.name == categoryName && it.type == TransactionType.EXPENSE }
                                val txId = if (record) {
                                    val w = requireNotNull(wallets.getOrNull(walletIndex)) { "Add a wallet first" }
                                    require(total != null && total > 0) { "Enter the total" }
                                    val at = CsvImport.occurredAt(day, java.time.ZoneId.systemDefault())
                                    c.transactionRepository.recordTransaction(FinanceTransaction(0, w.id, null, TransactionType.EXPENSE, total, cat?.name ?: "Other Expense",
                                        merchant, "From scanned receipt", null, at, System.currentTimeMillis(), cat?.id, "scan:$scanSessionId"))
                                } else null
                                c.receiptRepository.saveReceipt(ReceiptRecord(transactionId = txId, merchant = merchant.trim(), dateEpochDay = day.toEpochDay(), amountSen = total,
                                    category = cat?.name.orEmpty(), note = context.getString(com.diniy.duit.R.string.hb_scanned_78a2), fileRelativePath = att?.relativePath.orEmpty(), mimeType = att?.mimeType.orEmpty(),
                                    originalFileName = att?.originalFileName.orEmpty(), fileSizeBytes = att?.fileSizeBytes ?: 0L, createdAtEpochMs = System.currentTimeMillis(), updatedAtEpochMs = System.currentTimeMillis()))
                            }
                        }.onSuccess { message = if (record) "Expense recorded and receipt saved to Receipt Vault." else "Receipt saved to Receipt Vault."; reset() }
                            .onFailure { message = it.message ?: "Couldn't save." }
                        busy = false
                    }
                }
                PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_record_expense_save_receipt), enabled = !busy && total != null && total > 0, modifier = Modifier.fillMaxWidth(), onClick = { save(true) })
                PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_save_receipt_only), enabled = !busy, variant = PrismaticButtonVariant.Secondary, modifier = Modifier.fillMaxWidth(), onClick = { save(false) })
                PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_discard), variant = PrismaticButtonVariant.Ghost, modifier = Modifier.fillMaxWidth(), onClick = { source?.first?.delete(); reset() })
            }
            if (ocrText.isNotBlank()) ResultCard(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_recognised_text_9b56), emptyList(), note = ocrText)
        }
    }
}
