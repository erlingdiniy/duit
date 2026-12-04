package com.diniy.duit.backup

import com.diniy.duit.data.local.dao.LedgerDatabaseSnapshot
import com.diniy.duit.data.local.entity.BudgetEntity
import com.diniy.duit.data.local.entity.CategoryEntity
import com.diniy.duit.data.local.entity.CommissionEntity
import com.diniy.duit.data.local.entity.CommissionPaymentEntity
import com.diniy.duit.data.local.entity.CommissionRuleVersionEntity
import com.diniy.duit.data.local.entity.CommissionSourceEntity
import com.diniy.duit.data.local.entity.CommitmentEntity
import com.diniy.duit.data.local.entity.DailySalesRecordEntity
import com.diniy.duit.data.local.entity.DebtEntity
import com.diniy.duit.data.local.entity.EarnedMilestoneEntity
import com.diniy.duit.data.local.entity.ChallengeSkippedSlotEntity
import com.diniy.duit.data.local.entity.ChallengeStickerEntity
import com.diniy.duit.data.local.entity.MoneyReminderEntity
import com.diniy.duit.data.local.entity.SavingsChallengeEntity
import com.diniy.duit.data.local.entity.NotificationHistoryEntity
import com.diniy.duit.data.local.entity.ObligationPaymentEntity
import com.diniy.duit.data.local.entity.PayLaterPlanEntity
import com.diniy.duit.data.local.entity.ReceiptEntity
import com.diniy.duit.data.local.entity.SalaryCycleEntity
import com.diniy.duit.data.local.entity.SavingsAllocationEntity
import com.diniy.duit.data.local.entity.SavingsGoalEntity
import com.diniy.duit.data.local.entity.SavingsMovementEntity
import com.diniy.duit.data.local.entity.TaxReliefEntryEntity
import com.diniy.duit.data.local.entity.TransactionEntity
import com.diniy.duit.data.local.entity.WalletEntity
import com.diniy.duit.domain.model.AnimationIntensity
import com.diniy.duit.domain.model.AppSettingsSnapshot
import com.diniy.duit.domain.model.BudgetPeriodType
import com.diniy.duit.domain.model.BudgetScope
import com.diniy.duit.domain.model.CommissionFormulaConfig
import com.diniy.duit.domain.model.CommissionStatus
import com.diniy.duit.domain.model.CommitmentFrequency
import com.diniy.duit.domain.model.CommitmentStatus
import com.diniy.duit.domain.model.DashboardSectionKey
import com.diniy.duit.domain.model.DebtDirection
import com.diniy.duit.domain.model.GlassIntensity
import com.diniy.duit.domain.model.ObligationType
import com.diniy.duit.domain.model.PrismaticAccentToken
import com.diniy.duit.domain.model.SavingsGoalStatus
import com.diniy.duit.domain.model.SavingsMovementType
import com.diniy.duit.domain.model.ThemeMode
import com.diniy.duit.domain.model.TransactionType
import com.diniy.duit.domain.model.WalletType
import com.diniy.duit.notifications.BudgetAlertThreshold
import com.diniy.duit.notifications.NotificationCategory
import com.diniy.duit.notifications.NotificationSettingsSnapshot
import com.diniy.duit.notifications.ReminderOffset
import org.json.JSONArray
import org.json.JSONObject
import java.util.Base64

data class PortablePrivacyPreferences(
    val hideSensitiveBalances: Boolean = false,
    val privacyModeEnabled: Boolean = false,
    val alwaysMaskWidgetAmounts: Boolean = false
)

data class PortablePreferencesBackup(
    val appSettings: AppSettingsSnapshot,
    val notificationSettings: NotificationSettingsSnapshot,
    val privacyPreferences: PortablePrivacyPreferences
)

data class BackupPreviewSummary(
    val formatVersion: Int,
    val dbSchemaVersion: Int,
    val createdAtEpochMs: Long,
    val walletCount: Int,
    val transactionCount: Int,
    val commitmentCount: Int,
    val payLaterPlanCount: Int,
    val debtCount: Int,
    val savingsGoalCount: Int,
    val budgetCount: Int,
    val commissionCount: Int,
    val salaryCycleCount: Int,
    val receiptCount: Int = 0
)

data class DecryptedBackupBundle(
    val header: BackupEnvelopeHeader,
    val ledger: LedgerDatabaseSnapshot,
    val preferences: PortablePreferencesBackup,
    val preview: BackupPreviewSummary,
    /** Private receipt attachment bytes keyed by sanitized relative filename (schema v12+). */
    val receiptFiles: Map<String, ByteArray> = emptyMap(),
    /** Private bank card artwork bytes keyed by sanitized relative filename (schema v21+). */
    val cardArtworkFiles: Map<String, ByteArray> = emptyMap()
)

data class LedgerStorageSummary(
    val walletCount: Int = 0,
    val transactionCount: Int = 0,
    val commitmentCount: Int = 0,
    val payLaterPlanCount: Int = 0,
    val debtCount: Int = 0,
    val savingsGoalCount: Int = 0,
    val budgetCount: Int = 0,
    val commissionCount: Int = 0,
    val salaryCycleCount: Int = 0,
    val notificationHistoryCount: Int = 0,
    val receiptCount: Int = 0
) {
    val totalFinancialRecords: Int
        get() = walletCount + transactionCount + commitmentCount + payLaterPlanCount +
            debtCount + savingsGoalCount + budgetCount + commissionCount + salaryCycleCount
}

/**
 * Lossless JSON serializer for Room ledger records and portable preferences.
 * Device-bound security credentials (PIN envelopes, biometric enrollment, lockout state) are
 * intentionally excluded so restoring never overwrites or bricks target device authentication.
 */
object BackupSerializer {

    fun encodePayload(
        ledger: LedgerDatabaseSnapshot,
        preferences: PortablePreferencesBackup,
        createdAtEpochMs: Long = System.currentTimeMillis(),
        dbSchemaVersion: Int = BackupCryptoEngine.CURRENT_DB_SCHEMA_VERSION,
        receiptFiles: Map<String, ByteArray> = emptyMap(),
        cardArtworkFiles: Map<String, ByteArray> = emptyMap()
    ): String {
        return JSONObject().apply {
            put("dbSchemaVersion", dbSchemaVersion)
            put("createdAtEpochMs", createdAtEpochMs)
            put("ledger", encodeLedger(ledger))
            put("preferences", encodePreferences(preferences))
            if (receiptFiles.isNotEmpty()) {
                val b64 = Base64.getEncoder()
                put("receiptFiles", JSONObject().apply {
                    receiptFiles.forEach { (name, bytes) ->
                        if (name.isNotBlank() && bytes.isNotEmpty()) {
                            put(name, b64.encodeToString(bytes))
                        }
                    }
                })
            }
            if (cardArtworkFiles.isNotEmpty()) {
                val b64 = Base64.getEncoder()
                put("cardArtworkFiles", JSONObject().apply {
                    cardArtworkFiles.forEach { (name, bytes) ->
                        if (name.isNotBlank() && bytes.isNotEmpty()) {
                            put(name, b64.encodeToString(bytes))
                        }
                    }
                })
            }
        }.toString()
    }

    /** SHA-256 of the ledger JSON, without notification history (device-local) or sync bookkeeping (timestamps). */
    fun ledgerFingerprint(ledger: LedgerDatabaseSnapshot): String {
        val json = encodeLedger(ledger.copy(notificationHistory = emptyList(), syncRecords = emptyList())).toString()
        return java.security.MessageDigest.getInstance("SHA-256").digest(json.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    fun decodePayload(
        header: BackupEnvelopeHeader,
        plaintextJson: String
    ): DecryptedBackupBundle {
        val root = runCatching { JSONObject(plaintextJson) }.getOrElse {
            throw BackupFormatException("Malformed decrypted backup payload.", it)
        }
        val payloadSchema = root.optInt("dbSchemaVersion", header.dbSchemaVersion)
        if (payloadSchema !in 1..BackupCryptoEngine.CURRENT_DB_SCHEMA_VERSION) {
            throw BackupVersionException("Unsupported backup schema version: $payloadSchema.")
        }
        val ledgerJson = root.optJSONObject("ledger")
            ?: throw BackupFormatException("Backup payload is missing ledger section.")
        val prefsJson = root.optJSONObject("preferences") ?: JSONObject()

        val ledger = decodeLedger(ledgerJson)
        validateRelationalIntegrity(ledger)
        // Backups from before schema v10 predate Money Reminders: keep that category on, like a fresh install.
        val preferences = decodePreferences(prefsJson).let { p ->
            if (payloadSchema >= 10) p else p.copy(
                notificationSettings = p.notificationSettings.copy(
                    enabledCategories = p.notificationSettings.enabledCategories + NotificationCategory.MONEY_REMINDERS
                )
            )
        }
        val preview = BackupPreviewSummary(
            formatVersion = header.formatVersion,
            dbSchemaVersion = payloadSchema,
            createdAtEpochMs = root.optLong("createdAtEpochMs", header.createdAtEpochMs),
            walletCount = ledger.wallets.size,
            transactionCount = ledger.transactions.size,
            commitmentCount = ledger.commitments.size,
            payLaterPlanCount = ledger.payLaterPlans.size,
            debtCount = ledger.debts.size,
            savingsGoalCount = ledger.savingsGoals.size,
            budgetCount = ledger.budgets.size,
            commissionCount = ledger.commissions.size,
            salaryCycleCount = ledger.salaryCycles.size,
            receiptCount = ledger.receipts.size
        )

        val receiptFiles = decodeBase64FileMap(root.optJSONObject("receiptFiles"))
        val cardArtworkFiles = decodeBase64FileMap(root.optJSONObject("cardArtworkFiles"))

        return DecryptedBackupBundle(
            header = header,
            ledger = ledger,
            preferences = preferences,
            preview = preview,
            receiptFiles = receiptFiles,
            cardArtworkFiles = cardArtworkFiles
        )
    }

    private fun decodeBase64FileMap(filesJson: JSONObject?): Map<String, ByteArray> = buildMap {
        if (filesJson == null) return@buildMap
        val decoder = Base64.getDecoder()
        val keys = filesJson.keys()
        while (keys.hasNext()) {
            val name = keys.next()
            val encoded = filesJson.optString(name, "")
            if (name.isNotBlank() && encoded.isNotBlank()) {
                val decoded = runCatching { decoder.decode(encoded) }.getOrNull()
                if (decoded != null && decoded.isNotEmpty()) put(name, decoded)
            }
        }
    }

    private fun validateRelationalIntegrity(ledger: LedgerDatabaseSnapshot) {
        val walletIds = ledger.wallets.map { it.id }.toSet()
        val goalIds = ledger.savingsGoals.map { it.id }.toSet()

        for (tx in ledger.transactions) {
            if (tx.walletId !in walletIds) {
                throw BackupFormatException("Backup transaction ${tx.id} references missing wallet ${tx.walletId}.")
            }
            if (tx.targetWalletId != null && tx.targetWalletId !in walletIds) {
                throw BackupFormatException("Backup transaction ${tx.id} references missing target wallet ${tx.targetWalletId}.")
            }
        }
        val challengeIds = ledger.savingsChallenges.map { it.id }.toSet()
        for (challenge in ledger.savingsChallenges) {
            if (challenge.goalId !in goalIds) {
                throw BackupFormatException("Backup savings challenge ${challenge.id} references missing goal ${challenge.goalId}.")
            }
        }
        for (slot in ledger.challengeSkippedSlots) {
            if (slot.challengeId !in challengeIds) {
                throw BackupFormatException("Backup skipped slot references missing challenge ${slot.challengeId}.")
            }
        }
        for (alloc in ledger.savingsAllocations) {
            if (alloc.walletId !in walletIds || alloc.goalId !in goalIds) {
                throw BackupFormatException("Backup savings allocation ${alloc.id} has invalid references.")
            }
        }
        val txIds = ledger.transactions.map { it.id }.toSet()
        for (receipt in ledger.receipts) {
            if (receipt.transactionId != null && receipt.transactionId !in txIds) {
                throw BackupFormatException("Backup receipt ${receipt.id} references missing transaction ${receipt.transactionId}.")
            }
        }
        val receiptIds = ledger.receipts.map { it.id }.toSet()
        for (taxEntry in ledger.taxReliefEntries) {
            if (taxEntry.receiptId != null && taxEntry.receiptId !in receiptIds) {
                throw BackupFormatException("Backup tax entry ${taxEntry.id} references missing receipt ${taxEntry.receiptId}.")
            }
        }
        val bizSpaceIds = ledger.bizSpaces.map { it.id }.toSet()
        val bizPartyIds = ledger.bizParties.map { it.id }.toSet()
        val bizItemIds = ledger.bizItems.map { it.id }.toSet()
        val bizDocIds = ledger.bizDocuments.map { it.id }.toSet()
        if (ledger.bizParties.any { it.spaceId !in bizSpaceIds } || ledger.bizItems.any { it.spaceId !in bizSpaceIds } ||
            ledger.bizDocuments.any { it.spaceId !in bizSpaceIds || (it.partyId != null && it.partyId !in bizPartyIds) } ||
            ledger.bizLines.any { it.documentId !in bizDocIds || (it.itemId != null && it.itemId !in bizItemIds) } ||
            ledger.bizEntries.any { it.spaceId !in bizSpaceIds || (it.documentId != null && it.documentId !in bizDocIds) }
        ) throw BackupFormatException("Backup business records have invalid references.")
        if (ledger.assetCashflows.any { f -> ledger.assets.none { it.id == f.assetId } }) throw BackupFormatException("Backup asset cash flows have invalid references.")
        if (ledger.syncRecords.isNotEmpty()) {
            val idPattern = Regex("[0-9a-f]{32}")
            if (ledger.syncRecords.any { it.tableName !in com.diniy.duit.data.local.SyncRecords.TABLES || !idPattern.matches(it.syncId) } ||
                ledger.syncRecords.map { it.syncId }.toSet().size != ledger.syncRecords.size ||
                ledger.syncRecords.map { it.tableName to it.rowId }.toSet().size != ledger.syncRecords.size
            ) throw BackupFormatException("Backup sync records are damaged.")
        }
        val cardIds = ledger.cards.map { it.id }.toSet()
        if (ledger.cards.any { it.walletId != null && it.walletId !in walletIds } || ledger.cardEntries.any { it.cardId !in cardIds })
            throw BackupFormatException("Backup cards have invalid references.")
        val lifeIds = ledger.lifeItems.map { it.id }.toSet()
        if (ledger.lifeEntries.any { it.itemId !in lifeIds }) throw BackupFormatException("Backup life entries have invalid references.")
        val assetIds = ledger.assets.map { it.id }.toSet()
        for (v in ledger.assetValuations) {
            if (v.assetId !in assetIds) throw BackupFormatException("Backup asset valuation ${v.id} references missing asset ${v.assetId}.")
        }
    }

    private fun encodeLedger(s: LedgerDatabaseSnapshot): JSONObject = JSONObject().apply {
        put("wallets", JSONArray().apply {
            s.wallets.forEach { w ->
                put(JSONObject().apply {
                    put("id", w.id)
                    put("name", w.name)
                    put("type", w.type.name)
                    put("balanceSen", w.balanceSen)
                    put("isExcludedFromSafeToSpend", w.isExcludedFromSafeToSpend)
                    put("accentToken", w.accentToken.name)
                    put("createdAtEpochMs", w.createdAtEpochMs)
                    put("updatedAtEpochMs", w.updatedAtEpochMs)
                    put("isIncludedInTotalBalance", w.isIncludedInTotalBalance)
                    put("isArchived", w.isArchived)
                })
            }
        })
        put("categories", JSONArray().apply {
            s.categories.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("type", c.type.name)
                    put("iconKey", c.iconKey)
                    put("accentToken", c.accentToken.name)
                    put("isDefault", c.isDefault)
                    put("isArchived", c.isArchived)
                    put("sortOrder", c.sortOrder)
                })
            }
        })
        put("salaryCycles", JSONArray().apply {
            s.salaryCycles.forEach { sc ->
                put(JSONObject().apply {
                    put("id", sc.id)
                    put("label", sc.label)
                    put("startDateEpochDay", sc.startDateEpochDay)
                    put("endDateEpochDay", sc.endDateEpochDay)
                    put("paydayEpochDay", sc.paydayEpochDay)
                    put("baseSalarySen", sc.baseSalarySen)
                    put("committedBudgetSen", sc.committedBudgetSen)
                    put("isActive", sc.isActive)
                    put("receivedSalarySen", sc.receivedSalarySen)
                    putNullable("salaryTransactionId", sc.salaryTransactionId)
                    put("isOpenEnded", sc.isOpenEnded)
                })
            }
        })
        put("commitments", JSONArray().apply {
            s.commitments.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("title", c.title)
                    put("amountSen", c.amountSen)
                    put("dueDateEpochDay", c.dueDateEpochDay)
                    put("status", c.status.name)
                    putNullable("walletId", c.walletId)
                    put("isRecurring", c.isRecurring)
                    putNullable("salaryCycleId", c.salaryCycleId)
                    put("category", c.category)
                    putNullable("categoryId", c.categoryId)
                    put("frequency", c.frequency.name)
                    putNullable("customIntervalDays", c.customIntervalDays)
                    putNullable("anchorDayOfMonth", c.anchorDayOfMonth)
                    put("paidSen", c.paidSen)
                    putNullable("nextDueDateEpochDay", c.nextDueDateEpochDay)
                    put("note", c.note)
                    put("isArchived", c.isArchived)
                    put("createdAtEpochMs", c.createdAtEpochMs)
                    put("updatedAtEpochMs", c.updatedAtEpochMs)
                })
            }
        })
        put("commissionSources", JSONArray().apply {
            s.commissionSources.forEach { cs ->
                put(JSONObject().apply {
                    put("id", cs.id)
                    put("name", cs.name)
                    put("accentToken", cs.accentToken.name)
                    put("isDefault", cs.isDefault)
                    put("isArchived", cs.isArchived)
                    put("sortOrder", cs.sortOrder)
                })
            }
        })
        put("commissions", JSONArray().apply {
            s.commissions.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("title", c.title)
                    put("sourceLabel", c.sourceLabel)
                    put("amountSen", c.amountSen)
                    put("status", c.status.name)
                    put("earnedDateEpochDay", c.earnedDateEpochDay)
                    putNullable("payoutDateEpochDay", c.payoutDateEpochDay)
                    putNullable("linkedTransactionId", c.linkedTransactionId)
                    put("notes", c.notes)
                    putNullable("sourceId", c.sourceId)
                    put("yearMonth", c.yearMonth)
                    putNullable("estimatedGrossSen", c.estimatedGrossSen)
                    put("actualGrossSen", c.actualGrossSen)
                    put("receivedNetSen", c.receivedNetSen)
                    put("adjustmentNote", c.adjustmentNote)
                })
            }
        })
        put("commissionPayments", JSONArray().apply {
            s.commissionPayments.forEach { cp ->
                put(JSONObject().apply {
                    put("id", cp.id)
                    put("commissionId", cp.commissionId)
                    putNullable("sourceId", cp.sourceId)
                    put("sourceName", cp.sourceName)
                    put("walletId", cp.walletId)
                    putNullable("linkedTransactionId", cp.linkedTransactionId)
                    put("receivedAtEpochMs", cp.receivedAtEpochMs)
                    put("actualGrossSen", cp.actualGrossSen)
                    putNullable("epfDeductionSen", cp.epfDeductionSen)
                    putNullable("socsoDeductionSen", cp.socsoDeductionSen)
                    putNullable("eisDeductionSen", cp.eisDeductionSen)
                    put("actualNetSen", cp.actualNetSen)
                    put("notes", cp.notes)
                    putNullable("submissionId", cp.submissionId)
                })
            }
        })
        put("commissionRuleVersions", JSONArray().apply {
            s.commissionRuleVersions.forEach { rv ->
                put(JSONObject().apply {
                    put("id", rv.id)
                    put("ruleName", rv.ruleName)
                    put("effectiveFromEpochDay", rv.effectiveFromEpochDay)
                    put("basicSalarySen", rv.basicSalarySen)
                    put("minMonthlySalesSen", rv.minMonthlySalesSen)
                    put("employerCostRateBps", rv.employerCostRateBps)
                    put("standardRateBps", rv.standardRateBps)
                    put("incentiveBaselineThresholdSen", rv.incentiveBaselineThresholdSen)
                    put("incentiveRateBps", rv.incentiveRateBps)
                    put("createdAtEpochMs", rv.createdAtEpochMs)
                })
            }
        })
        put("dailySalesRecords", JSONArray().apply {
            s.dailySalesRecords.forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id)
                    put("recordDateEpochDay", d.recordDateEpochDay)
                    put("grossSalesSen", d.grossSalesSen)
                    put("netSalesSen", d.netSalesSen)
                    put("unitsSold", d.unitsSold)
                    put("notes", d.notes)
                    put("createdAtEpochMs", d.createdAtEpochMs)
                    put("grossProfitSen", d.grossProfitSen)
                })
            }
        })
        put("savingsGoals", JSONArray().apply {
            s.savingsGoals.forEach { g ->
                put(JSONObject().apply {
                    put("id", g.id)
                    put("name", g.name)
                    put("targetAmountSen", g.targetAmountSen)
                    putNullable("targetDateEpochDay", g.targetDateEpochDay)
                    put("description", g.description)
                    put("iconKey", g.iconKey)
                    put("accentToken", g.accentToken.name)
                    put("status", g.status.name)
                    put("createdAtEpochMs", g.createdAtEpochMs)
                    put("updatedAtEpochMs", g.updatedAtEpochMs)
                })
            }
        })
        put("savingsAllocations", JSONArray().apply {
            s.savingsAllocations.forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id)
                    put("goalId", a.goalId)
                    put("walletId", a.walletId)
                    put("allocatedSen", a.allocatedSen)
                    put("updatedAtEpochMs", a.updatedAtEpochMs)
                })
            }
        })
        put("savingsMovements", JSONArray().apply {
            s.savingsMovements.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("goalId", m.goalId)
                    putNullable("sourceWalletId", m.sourceWalletId)
                    putNullable("targetWalletId", m.targetWalletId)
                    putNullable("relatedGoalId", m.relatedGoalId)
                    put("type", m.type.name)
                    put("amountSen", m.amountSen)
                    putNullable("linkedTransactionId", m.linkedTransactionId)
                    put("note", m.note)
                    put("occurredAtEpochMs", m.occurredAtEpochMs)
                    putNullable("submissionId", m.submissionId)
                })
            }
        })
        put("budgets", JSONArray().apply {
            s.budgets.forEach { b ->
                put(JSONObject().apply {
                    put("id", b.id)
                    put("name", b.name)
                    put("scope", b.scope.name)
                    put("periodType", b.periodType.name)
                    put("yearMonth", b.yearMonth)
                    putNullable("salaryCycleId", b.salaryCycleId)
                    putNullable("categoryId", b.categoryId)
                    put("categoryName", b.categoryName)
                    put("limitSen", b.limitSen)
                    put("accentToken", b.accentToken.name)
                    put("note", b.note)
                    put("isArchived", b.isArchived)
                    put("createdAtEpochMs", b.createdAtEpochMs)
                    put("updatedAtEpochMs", b.updatedAtEpochMs)
                })
            }
        })
        put("payLaterPlans", JSONArray().apply {
            s.payLaterPlans.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("title", p.title)
                    put("providerName", p.providerName)
                    put("purchaseAmountSen", p.purchaseAmountSen)
                    put("feeOrInterestSen", p.feeOrInterestSen)
                    put("paidSen", p.paidSen)
                    put("instalmentCount", p.instalmentCount)
                    put("firstDueDateEpochDay", p.firstDueDateEpochDay)
                    put("nextDueDateEpochDay", p.nextDueDateEpochDay)
                    put("accentToken", p.accentToken.name)
                    put("note", p.note)
                    put("isArchived", p.isArchived)
                    put("createdAtEpochMs", p.createdAtEpochMs)
                    put("updatedAtEpochMs", p.updatedAtEpochMs)
                })
            }
        })
        put("debts", JSONArray().apply {
            s.debts.forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id)
                    put("direction", d.direction.name)
                    put("counterpartyName", d.counterpartyName)
                    put("title", d.title)
                    put("originalAmountSen", d.originalAmountSen)
                    put("paidSen", d.paidSen)
                    putNullable("dueDateEpochDay", d.dueDateEpochDay)
                    put("accentToken", d.accentToken.name)
                    put("note", d.note)
                    put("isArchived", d.isArchived)
                    put("createdAtEpochMs", d.createdAtEpochMs)
                    put("updatedAtEpochMs", d.updatedAtEpochMs)
                    putNullable("scheduledRepaymentSen", d.scheduledRepaymentSen)
                })
            }
        })
        put("obligationPayments", JSONArray().apply {
            s.obligationPayments.forEach { op ->
                put(JSONObject().apply {
                    put("id", op.id)
                    put("obligationType", op.obligationType.name)
                    put("obligationId", op.obligationId)
                    put("walletId", op.walletId)
                    putNullable("linkedTransactionId", op.linkedTransactionId)
                    put("amountSen", op.amountSen)
                    putNullable("occurrenceEpochDay", op.occurrenceEpochDay)
                    put("paidAtEpochMs", op.paidAtEpochMs)
                    put("note", op.note)
                    putNullable("submissionId", op.submissionId)
                })
            }
        })
        put("transactions", JSONArray().apply {
            s.transactions.forEach { tx ->
                put(JSONObject().apply {
                    put("id", tx.id)
                    put("walletId", tx.walletId)
                    putNullable("targetWalletId", tx.targetWalletId)
                    put("type", tx.type.name)
                    put("amountSen", tx.amountSen)
                    put("category", tx.category)
                    put("title", tx.title)
                    put("note", tx.note)
                    putNullable("commitmentId", tx.commitmentId)
                    put("occurredAtEpochMs", tx.occurredAtEpochMs)
                    put("createdAtEpochMs", tx.createdAtEpochMs)
                    putNullable("categoryId", tx.categoryId)
                    putNullable("submissionId", tx.submissionId)
                })
            }
        })
        put("notificationHistory", JSONArray().apply {
            s.notificationHistory.forEach { nh ->
                put(JSONObject().apply {
                    put("id", nh.id)
                    put("dedupKey", nh.dedupKey)
                    put("notificationId", nh.notificationId)
                    put("category", nh.category)
                    put("entityId", nh.entityId)
                    put("targetEpochDay", nh.targetEpochDay)
                    put("title", nh.title)
                    put("message", nh.message)
                    putNullable("amountSen", nh.amountSen)
                    put("isOverdue", nh.isOverdue)
                    put("isRead", nh.isRead)
                    put("deepLink", nh.deepLink)
                    put("deliveredAtEpochMs", nh.deliveredAtEpochMs)
                })
            }
        })
        put("moneyReminders", JSONArray().apply {
            s.moneyReminders.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    put("title", r.title)
                    put("dateEpochDay", r.dateEpochDay)
                    put("repeatFrequency", r.repeatFrequency.name)
                    putNullable("customIntervalDays", r.customIntervalDays)
                    put("note", r.note)
                    put("createdAtEpochMs", r.createdAtEpochMs)
                    put("updatedAtEpochMs", r.updatedAtEpochMs)
                })
            }
        })
        put("savingsChallenges", JSONArray().apply {
            s.savingsChallenges.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("goalId", c.goalId)
                    put("type", c.type)
                    put("baseAmountSen", c.baseAmountSen)
                    put("startEpochDay", c.startEpochDay)
                    put("slotCount", c.slotCount)
                    put("intervalDays", c.intervalDays)
                    put("randomSeed", c.randomSeed)
                    put("isPaused", c.isPaused)
                    put("createdAtEpochMs", c.createdAtEpochMs)
                    put("updatedAtEpochMs", c.updatedAtEpochMs)
                })
            }
        })
        put("challengeSkippedSlots", JSONArray().apply {
            s.challengeSkippedSlots.forEach { k ->
                put(JSONObject().apply { put("id", k.id); put("challengeId", k.challengeId); put("slotIndex", k.slotIndex) })
            }
        })
        put("challengeStickers", JSONArray().apply {
            s.challengeStickers.forEach { st ->
                put(JSONObject().apply {
                    put("id", st.id); put("challengeId", st.challengeId); put("stage", st.stage); put("earnedAtEpochMs", st.earnedAtEpochMs)
                })
            }
        })
        put("receipts", JSONArray().apply {
            s.receipts.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    putNullable("transactionId", r.transactionId)
                    put("merchant", r.merchant)
                    put("dateEpochDay", r.dateEpochDay)
                    putNullable("amountSen", r.amountSen)
                    put("category", r.category)
                    put("note", r.note)
                    put("taxTag", r.taxTag)
                    put("fileRelativePath", r.fileRelativePath)
                    put("mimeType", r.mimeType)
                    put("originalFileName", r.originalFileName)
                    put("fileSizeBytes", r.fileSizeBytes)
                    put("createdAtEpochMs", r.createdAtEpochMs)
                    put("updatedAtEpochMs", r.updatedAtEpochMs)
                })
            }
        })
        put("earnedMilestones", JSONArray().apply {
            s.earnedMilestones.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("milestoneKey", m.milestoneKey)
                    put("earnedAtEpochMs", m.earnedAtEpochMs)
                    putNullable("celebratedAtEpochMs", m.celebratedAtEpochMs)
                })
            }
        })
        put("taxReliefEntries", JSONArray().apply {
            s.taxReliefEntries.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("assessmentYear", t.assessmentYear)
                    put("categoryKey", t.categoryKey)
                    put("title", t.title)
                    put("dateEpochDay", t.dateEpochDay)
                    putNullable("totalSpentSen", t.totalSpentSen)
                    put("eligibleAmountSen", t.eligibleAmountSen)
                    putNullable("receiptId", t.receiptId)
                    put("reviewStatus", t.reviewStatus)
                    put("note", t.note)
                    put("createdAtEpochMs", t.createdAtEpochMs)
                    put("updatedAtEpochMs", t.updatedAtEpochMs)
                })
            }
        })
        put("assets", JSONArray().apply {
            s.assets.forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id); put("name", a.name); put("type", a.type); put("valueSen", a.valueSen)
                    putNullable("investedSen", a.investedSen); put("note", a.note); put("isArchived", a.isArchived)
                    put("createdAtEpochMs", a.createdAtEpochMs); put("updatedAtEpochMs", a.updatedAtEpochMs)
                })
            }
        })
        put("assetValuations", JSONArray().apply {
            s.assetValuations.forEach { v ->
                put(JSONObject().apply { put("id", v.id); put("assetId", v.assetId); put("epochDay", v.epochDay); put("valueSen", v.valueSen) })
            }
        })
        put("automationInbox", JSONArray().apply {
            s.automationInbox.forEach { i ->
                put(JSONObject().apply {
                    put("id", i.id); put("providerKey", i.providerKey); put("direction", i.direction); put("amountSen", i.amountSen)
                    put("merchant", i.merchant); put("postedAtEpochMs", i.postedAtEpochMs); put("fingerprint", i.fingerprint)
                    put("status", i.status); putNullable("suggestedCategoryId", i.suggestedCategoryId)
                    putNullable("suggestedWalletId", i.suggestedWalletId); putNullable("transactionId", i.transactionId)
                    put("confidence", i.confidence); put("createdAtEpochMs", i.createdAtEpochMs); put("kind", i.kind); putNullable("cardId", i.cardId)
                })
            }
        })
        put("bizSpaces", JSONArray().apply { s.bizSpaces.forEach { x -> put(JSONObject().apply { put("id", x.id); put("name", x.name); put("registrationNo", x.registrationNo); put("defaultTaxBps", x.defaultTaxBps); put("isArchived", x.isArchived); put("createdAtEpochMs", x.createdAtEpochMs) }) } })
        put("bizParties", JSONArray().apply { s.bizParties.forEach { x -> put(JSONObject().apply { put("id", x.id); put("spaceId", x.spaceId); put("kind", x.kind); put("name", x.name); put("contact", x.contact); put("note", x.note) }) } })
        put("bizItems", JSONArray().apply { s.bizItems.forEach { x -> put(JSONObject().apply { put("id", x.id); put("spaceId", x.spaceId); put("name", x.name); put("costSen", x.costSen); put("priceSen", x.priceSen); put("stockMilli", x.stockMilli); put("isArchived", x.isArchived) }) } })
        put("bizDocuments", JSONArray().apply { s.bizDocuments.forEach { x -> put(JSONObject().apply { put("id", x.id); put("spaceId", x.spaceId); put("kind", x.kind); put("number", x.number); putNullable("partyId", x.partyId); put("issueEpochDay", x.issueEpochDay); putNullable("dueEpochDay", x.dueEpochDay); put("status", x.status); put("subtotalSen", x.subtotalSen); put("taxBps", x.taxBps); put("taxSen", x.taxSen); put("totalSen", x.totalSen); put("paidSen", x.paidSen); put("note", x.note); put("createdAtEpochMs", x.createdAtEpochMs) }) } })
        put("bizLines", JSONArray().apply { s.bizLines.forEach { x -> put(JSONObject().apply { put("id", x.id); put("documentId", x.documentId); putNullable("itemId", x.itemId); put("description", x.description); put("quantityMilli", x.quantityMilli); put("unitPriceSen", x.unitPriceSen); put("lineTotalSen", x.lineTotalSen) }) } })
        put("bizEntries", JSONArray().apply { s.bizEntries.forEach { x -> put(JSONObject().apply { put("id", x.id); put("spaceId", x.spaceId); put("kind", x.kind); putNullable("documentId", x.documentId); put("category", x.category); put("amountSen", x.amountSen); put("costSen", x.costSen); put("epochDay", x.epochDay); put("note", x.note); put("createdAtEpochMs", x.createdAtEpochMs) }) } })
        put("lifeItems", JSONArray().apply { s.lifeItems.forEach { x -> put(JSONObject().apply { put("id", x.id); put("kind", x.kind); put("title", x.title); putNullable("amountSen", x.amountSen); putNullable("startEpochDay", x.startEpochDay); putNullable("endEpochDay", x.endEpochDay); put("members", x.members); put("status", x.status); put("note", x.note); put("createdAtEpochMs", x.createdAtEpochMs) }) } })
        put("lifeEntries", JSONArray().apply { s.lifeEntries.forEach { x -> put(JSONObject().apply { put("id", x.id); put("itemId", x.itemId); put("amountSen", x.amountSen); put("person", x.person); put("note", x.note); put("epochDay", x.epochDay) }) } })
        put("cards", JSONArray().apply { s.cards.forEach { x -> put(JSONObject().apply { put("id", x.id); put("name", x.name); put("kind", x.kind); put("bank", x.bank); put("network", x.network); put("last4", x.last4); putNullable("expiryMonth", x.expiryMonth); putNullable("expiryYear", x.expiryYear); put("colorArgb", x.colorArgb); putNullable("walletId", x.walletId); putNullable("linkedDebtId", x.linkedDebtId); putNullable("creditLimitSen", x.creditLimitSen); putNullable("statementDay", x.statementDay); putNullable("dueDays", x.dueDays); put("minPaymentBps", x.minPaymentBps); put("minPaymentFloorSen", x.minPaymentFloorSen); putNullable("monthlyLimitSen", x.monthlyLimitSen); put("cashbackBps", x.cashbackBps); put("isArchived", x.isArchived); put("createdAtEpochMs", x.createdAtEpochMs); putNullable("appearanceJson", x.appearanceJson) }) } })
        put("cardEntries", JSONArray().apply { s.cardEntries.forEach { x -> put(JSONObject().apply { put("id", x.id); put("cardId", x.cardId); put("kind", x.kind); put("amount", x.amount); put("merchant", x.merchant); put("category", x.category); put("epochDay", x.epochDay); putNullable("transactionId", x.transactionId); putNullable("submissionId", x.submissionId); put("createdAtEpochMs", x.createdAtEpochMs) }) } })
        put("assetCashflows", JSONArray().apply { s.assetCashflows.forEach { x -> put(JSONObject().apply { put("id", x.id); put("assetId", x.assetId); put("kind", x.kind); put("amountSen", x.amountSen); put("epochDay", x.epochDay); put("note", x.note) }) } })
        put("syncRecords", JSONArray().apply { s.syncRecords.forEach { x -> put(JSONObject().apply { put("t", x.tableName); put("r", x.rowId); put("id", x.syncId); put("u", x.updatedAtMs); put("d", x.deleted) }) } })
        put("automationRules", JSONArray().apply {
            s.automationRules.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id); put("matchText", r.matchText); putNullable("categoryId", r.categoryId)
                    putNullable("walletId", r.walletId); put("source", r.source); put("isEnabled", r.isEnabled)
                    put("createdAtEpochMs", r.createdAtEpochMs)
                })
            }
        })
    }

    private fun decodeLedger(json: JSONObject): LedgerDatabaseSnapshot = LedgerDatabaseSnapshot(
        wallets = json.optArrayObjects("wallets").map { o ->
            WalletEntity(
                id = o.getLong("id"),
                name = o.getString("name"),
                type = o.optEnum("type", WalletType.BANK),
                balanceSen = o.getLong("balanceSen"),
                isExcludedFromSafeToSpend = o.optBoolean("isExcludedFromSafeToSpend", false),
                accentToken = o.optEnum("accentToken", PrismaticAccentToken.AQUA),
                createdAtEpochMs = o.optLong("createdAtEpochMs", 0L),
                updatedAtEpochMs = o.optLong("updatedAtEpochMs", 0L),
                isIncludedInTotalBalance = o.optBoolean("isIncludedInTotalBalance", true),
                isArchived = o.optBoolean("isArchived", false)
            )
        },
        categories = json.optArrayObjects("categories").map { o ->
            CategoryEntity(
                id = o.getLong("id"),
                name = o.getString("name"),
                type = o.optEnum("type", TransactionType.EXPENSE),
                iconKey = o.optString("iconKey", "tag"),
                accentToken = o.optEnum("accentToken", PrismaticAccentToken.SKY_BLUE),
                isDefault = o.optBoolean("isDefault", false),
                isArchived = o.optBoolean("isArchived", false),
                sortOrder = o.optInt("sortOrder", 0)
            )
        },
        salaryCycles = json.optArrayObjects("salaryCycles").map { o ->
            SalaryCycleEntity(
                id = o.getLong("id"),
                label = o.getString("label"),
                startDateEpochDay = o.getLong("startDateEpochDay"),
                endDateEpochDay = o.getLong("endDateEpochDay"),
                paydayEpochDay = o.getLong("paydayEpochDay"),
                baseSalarySen = o.getLong("baseSalarySen"),
                committedBudgetSen = o.optLong("committedBudgetSen", 0L),
                isActive = o.optBoolean("isActive", false),
                receivedSalarySen = o.optLong("receivedSalarySen", 0L),
                salaryTransactionId = o.optNullableLong("salaryTransactionId"),
                isOpenEnded = o.optBoolean("isOpenEnded", true)
            )
        },
        commitments = json.optArrayObjects("commitments").map { o ->
            CommitmentEntity(
                id = o.getLong("id"),
                title = o.getString("title"),
                amountSen = o.getLong("amountSen"),
                dueDateEpochDay = o.getLong("dueDateEpochDay"),
                status = o.optEnum("status", CommitmentStatus.UPCOMING),
                walletId = o.optNullableLong("walletId"),
                isRecurring = o.optBoolean("isRecurring", false),
                salaryCycleId = o.optNullableLong("salaryCycleId"),
                category = o.optString("category", "Bills & Utilities"),
                categoryId = o.optNullableLong("categoryId"),
                frequency = o.optEnum("frequency", CommitmentFrequency.MONTHLY),
                customIntervalDays = o.optNullableInt("customIntervalDays"),
                anchorDayOfMonth = o.optNullableInt("anchorDayOfMonth"),
                paidSen = o.optLong("paidSen", 0L),
                nextDueDateEpochDay = o.optNullableLong("nextDueDateEpochDay"),
                note = o.optString("note", ""),
                isArchived = o.optBoolean("isArchived", false),
                createdAtEpochMs = o.optLong("createdAtEpochMs", 0L),
                updatedAtEpochMs = o.optLong("updatedAtEpochMs", 0L)
            )
        },
        commissionSources = json.optArrayObjects("commissionSources").map { o ->
            CommissionSourceEntity(
                id = o.getLong("id"),
                name = o.getString("name"),
                accentToken = o.optEnum("accentToken", PrismaticAccentToken.LAVENDER),
                isDefault = o.optBoolean("isDefault", false),
                isArchived = o.optBoolean("isArchived", false),
                sortOrder = o.optInt("sortOrder", 0)
            )
        },
        commissions = json.optArrayObjects("commissions").map { o ->
            CommissionEntity(
                id = o.getLong("id"),
                title = o.getString("title"),
                sourceLabel = o.optString("sourceLabel", ""),
                amountSen = o.getLong("amountSen"),
                status = o.optEnum("status", CommissionStatus.PENDING),
                earnedDateEpochDay = o.getLong("earnedDateEpochDay"),
                payoutDateEpochDay = o.optNullableLong("payoutDateEpochDay"),
                linkedTransactionId = o.optNullableLong("linkedTransactionId"),
                notes = o.optString("notes", ""),
                sourceId = o.optNullableLong("sourceId"),
                yearMonth = o.optString("yearMonth", ""),
                estimatedGrossSen = o.optNullableLong("estimatedGrossSen"),
                actualGrossSen = o.optLong("actualGrossSen", 0L),
                receivedNetSen = o.optLong("receivedNetSen", 0L),
                adjustmentNote = o.optString("adjustmentNote", "")
            )
        },
        commissionPayments = json.optArrayObjects("commissionPayments").map { o ->
            CommissionPaymentEntity(
                id = o.getLong("id"),
                commissionId = o.getLong("commissionId"),
                sourceId = o.optNullableLong("sourceId"),
                sourceName = o.optString("sourceName", ""),
                walletId = o.getLong("walletId"),
                linkedTransactionId = o.optNullableLong("linkedTransactionId"),
                receivedAtEpochMs = o.getLong("receivedAtEpochMs"),
                actualGrossSen = o.getLong("actualGrossSen"),
                epfDeductionSen = o.optNullableLong("epfDeductionSen"),
                socsoDeductionSen = o.optNullableLong("socsoDeductionSen"),
                eisDeductionSen = o.optNullableLong("eisDeductionSen"),
                actualNetSen = o.getLong("actualNetSen"),
                notes = o.optString("notes", ""),
                submissionId = o.optNullableString("submissionId")
            )
        },
        commissionRuleVersions = json.optArrayObjects("commissionRuleVersions").map { o ->
            CommissionRuleVersionEntity(
                id = o.getLong("id"),
                ruleName = o.getString("ruleName"),
                effectiveFromEpochDay = o.getLong("effectiveFromEpochDay"),
                basicSalarySen = o.getLong("basicSalarySen"),
                minMonthlySalesSen = o.getLong("minMonthlySalesSen"),
                employerCostRateBps = o.getInt("employerCostRateBps"),
                standardRateBps = o.getInt("standardRateBps"),
                incentiveBaselineThresholdSen = o.getLong("incentiveBaselineThresholdSen"),
                incentiveRateBps = o.getInt("incentiveRateBps"),
                createdAtEpochMs = o.getLong("createdAtEpochMs")
            )
        },
        dailySalesRecords = json.optArrayObjects("dailySalesRecords").map { o ->
            DailySalesRecordEntity(
                id = o.getLong("id"),
                recordDateEpochDay = o.getLong("recordDateEpochDay"),
                grossSalesSen = o.getLong("grossSalesSen"),
                netSalesSen = o.getLong("netSalesSen"),
                unitsSold = o.optInt("unitsSold", 0),
                notes = o.optString("notes", ""),
                createdAtEpochMs = o.optLong("createdAtEpochMs", 0L),
                grossProfitSen = o.optLong("grossProfitSen", 0L)
            )
        },
        savingsGoals = json.optArrayObjects("savingsGoals").map { o ->
            SavingsGoalEntity(
                id = o.getLong("id"),
                name = o.getString("name"),
                targetAmountSen = o.getLong("targetAmountSen"),
                targetDateEpochDay = o.optNullableLong("targetDateEpochDay"),
                description = o.optString("description", ""),
                iconKey = o.optString("iconKey", "shield"),
                accentToken = o.optEnum("accentToken", PrismaticAccentToken.AQUA),
                status = o.optEnum("status", SavingsGoalStatus.ACTIVE),
                createdAtEpochMs = o.optLong("createdAtEpochMs", 0L),
                updatedAtEpochMs = o.optLong("updatedAtEpochMs", 0L)
            )
        },
        savingsAllocations = json.optArrayObjects("savingsAllocations").map { o ->
            SavingsAllocationEntity(
                id = o.getLong("id"),
                goalId = o.getLong("goalId"),
                walletId = o.getLong("walletId"),
                allocatedSen = o.getLong("allocatedSen"),
                updatedAtEpochMs = o.optLong("updatedAtEpochMs", 0L)
            )
        },
        savingsMovements = json.optArrayObjects("savingsMovements").map { o ->
            SavingsMovementEntity(
                id = o.getLong("id"),
                goalId = o.getLong("goalId"),
                sourceWalletId = o.optNullableLong("sourceWalletId"),
                targetWalletId = o.optNullableLong("targetWalletId"),
                relatedGoalId = o.optNullableLong("relatedGoalId"),
                type = o.optEnum("type", SavingsMovementType.ALLOCATE),
                amountSen = o.getLong("amountSen"),
                linkedTransactionId = o.optNullableLong("linkedTransactionId"),
                note = o.optString("note", ""),
                occurredAtEpochMs = o.getLong("occurredAtEpochMs"),
                submissionId = o.optNullableString("submissionId")
            )
        },
        budgets = json.optArrayObjects("budgets").map { o ->
            BudgetEntity(
                id = o.getLong("id"),
                name = o.getString("name"),
                scope = o.optEnum("scope", BudgetScope.OVERALL),
                periodType = o.optEnum("periodType", BudgetPeriodType.MONTHLY),
                yearMonth = o.optString("yearMonth", ""),
                salaryCycleId = o.optNullableLong("salaryCycleId"),
                categoryId = o.optNullableLong("categoryId"),
                categoryName = o.optString("categoryName", ""),
                limitSen = o.getLong("limitSen"),
                accentToken = o.optEnum("accentToken", PrismaticAccentToken.SKY_BLUE),
                note = o.optString("note", ""),
                isArchived = o.optBoolean("isArchived", false),
                createdAtEpochMs = o.optLong("createdAtEpochMs", 0L),
                updatedAtEpochMs = o.optLong("updatedAtEpochMs", 0L)
            )
        },
        payLaterPlans = json.optArrayObjects("payLaterPlans").map { o ->
            PayLaterPlanEntity(
                id = o.getLong("id"),
                title = o.getString("title"),
                providerName = o.getString("providerName"),
                purchaseAmountSen = o.getLong("purchaseAmountSen"),
                feeOrInterestSen = o.optLong("feeOrInterestSen", 0L),
                paidSen = o.optLong("paidSen", 0L),
                instalmentCount = o.optInt("instalmentCount", 1),
                firstDueDateEpochDay = o.getLong("firstDueDateEpochDay"),
                nextDueDateEpochDay = o.getLong("nextDueDateEpochDay"),
                accentToken = o.optEnum("accentToken", PrismaticAccentToken.PEACH),
                note = o.optString("note", ""),
                isArchived = o.optBoolean("isArchived", false),
                createdAtEpochMs = o.optLong("createdAtEpochMs", 0L),
                updatedAtEpochMs = o.optLong("updatedAtEpochMs", 0L)
            )
        },
        debts = json.optArrayObjects("debts").map { o ->
            DebtEntity(
                id = o.getLong("id"),
                direction = o.optEnum("direction", DebtDirection.I_OWE),
                counterpartyName = o.getString("counterpartyName"),
                title = o.optString("title", ""),
                originalAmountSen = o.getLong("originalAmountSen"),
                paidSen = o.optLong("paidSen", 0L),
                dueDateEpochDay = o.optNullableLong("dueDateEpochDay"),
                accentToken = o.optEnum("accentToken", PrismaticAccentToken.SKY_BLUE),
                note = o.optString("note", ""),
                isArchived = o.optBoolean("isArchived", false),
                createdAtEpochMs = o.optLong("createdAtEpochMs", 0L),
                updatedAtEpochMs = o.optLong("updatedAtEpochMs", 0L),
                scheduledRepaymentSen = o.optNullableLong("scheduledRepaymentSen")
            )
        },
        obligationPayments = json.optArrayObjects("obligationPayments").map { o ->
            ObligationPaymentEntity(
                id = o.getLong("id"),
                obligationType = o.optEnum("obligationType", ObligationType.COMMITMENT),
                obligationId = o.getLong("obligationId"),
                walletId = o.getLong("walletId"),
                linkedTransactionId = o.optNullableLong("linkedTransactionId"),
                amountSen = o.getLong("amountSen"),
                occurrenceEpochDay = o.optNullableLong("occurrenceEpochDay"),
                paidAtEpochMs = o.getLong("paidAtEpochMs"),
                note = o.optString("note", ""),
                submissionId = o.optNullableString("submissionId")
            )
        },
        transactions = json.optArrayObjects("transactions").map { o ->
            TransactionEntity(
                id = o.getLong("id"),
                walletId = o.getLong("walletId"),
                targetWalletId = o.optNullableLong("targetWalletId"),
                type = o.optEnum("type", TransactionType.EXPENSE),
                amountSen = o.getLong("amountSen"),
                category = o.optString("category", "General"),
                title = o.optString("title", ""),
                note = o.optString("note", ""),
                commitmentId = o.optNullableLong("commitmentId"),
                occurredAtEpochMs = o.getLong("occurredAtEpochMs"),
                createdAtEpochMs = o.optLong("createdAtEpochMs", 0L),
                categoryId = o.optNullableLong("categoryId"),
                submissionId = o.optNullableString("submissionId")
            )
        },
        notificationHistory = json.optArrayObjects("notificationHistory").map { o ->
            NotificationHistoryEntity(
                id = o.getLong("id"),
                dedupKey = o.getString("dedupKey"),
                notificationId = o.getInt("notificationId"),
                category = o.optString("category", NotificationCategory.COMMITMENTS.name),
                entityId = o.getLong("entityId"),
                targetEpochDay = o.getLong("targetEpochDay"),
                title = o.getString("title"),
                message = o.getString("message"),
                amountSen = o.optNullableLong("amountSen"),
                isOverdue = o.optBoolean("isOverdue", false),
                isRead = o.optBoolean("isRead", false),
                deepLink = o.optString("deepLink", "PLANNING_COMMITMENTS"),
                deliveredAtEpochMs = o.getLong("deliveredAtEpochMs")
            )
        },
        // Absent in backups made before schema v10: restores as no reminders.
        moneyReminders = json.optArrayObjects("moneyReminders").map { o ->
            MoneyReminderEntity(
                id = o.getLong("id"),
                title = o.getString("title"),
                dateEpochDay = o.getLong("dateEpochDay"),
                repeatFrequency = runCatching { CommitmentFrequency.valueOf(o.optString("repeatFrequency")) }
                    .getOrDefault(CommitmentFrequency.ONE_TIME),
                customIntervalDays = o.optNullableInt("customIntervalDays"),
                note = o.optString("note", ""),
                createdAtEpochMs = o.optLong("createdAtEpochMs", 0L),
                updatedAtEpochMs = o.optLong("updatedAtEpochMs", 0L)
            )
        },
        // Absent in backups made before schema v11: restores as no challenges.
        savingsChallenges = json.optArrayObjects("savingsChallenges").map { o ->
            SavingsChallengeEntity(
                id = o.getLong("id"),
                goalId = o.getLong("goalId"),
                type = o.getString("type"),
                baseAmountSen = o.getLong("baseAmountSen"),
                startEpochDay = o.getLong("startEpochDay"),
                slotCount = o.getInt("slotCount"),
                intervalDays = o.getInt("intervalDays"),
                randomSeed = o.optLong("randomSeed", 0L),
                isPaused = o.optBoolean("isPaused", false),
                createdAtEpochMs = o.optLong("createdAtEpochMs", 0L),
                updatedAtEpochMs = o.optLong("updatedAtEpochMs", 0L)
            )
        },
        challengeSkippedSlots = json.optArrayObjects("challengeSkippedSlots").map { o ->
            ChallengeSkippedSlotEntity(challengeId = o.getLong("challengeId"), slotIndex = o.getInt("slotIndex"), id = o.optLong("id", 0L))
        },
        challengeStickers = json.optArrayObjects("challengeStickers").map { o ->
            ChallengeStickerEntity(id = o.getLong("id"), challengeId = o.getLong("challengeId"), stage = o.getString("stage"),
                earnedAtEpochMs = o.optLong("earnedAtEpochMs", 0L))
        },
        // Absent in backups made before schema v12: restores as no receipts.
        receipts = json.optArrayObjects("receipts").map { o ->
            ReceiptEntity(
                id = o.getLong("id"),
                transactionId = o.optNullableLong("transactionId"),
                merchant = o.optString("merchant", ""),
                dateEpochDay = o.getLong("dateEpochDay"),
                amountSen = o.optNullableLong("amountSen"),
                category = o.optString("category", ""),
                note = o.optString("note", ""),
                taxTag = o.optString("taxTag", "NONE"),
                fileRelativePath = o.optString("fileRelativePath", ""),
                mimeType = o.optString("mimeType", ""),
                originalFileName = o.optString("originalFileName", ""),
                fileSizeBytes = o.optLong("fileSizeBytes", 0L),
                createdAtEpochMs = o.optLong("createdAtEpochMs", 0L),
                updatedAtEpochMs = o.optLong("updatedAtEpochMs", 0L)
            )
        },
        // Absent in backups made before schema v13: restores as no milestone stickers.
        earnedMilestones = json.optArrayObjects("earnedMilestones").map { o ->
            EarnedMilestoneEntity(
                id = o.getLong("id"),
                milestoneKey = o.getString("milestoneKey"),
                earnedAtEpochMs = o.optLong("earnedAtEpochMs", 0L),
                celebratedAtEpochMs = o.optNullableLong("celebratedAtEpochMs")
            )
        },
        // Absent in backups made before schema v14: restores as no tax relief entries.
        taxReliefEntries = json.optArrayObjects("taxReliefEntries").map { o ->
            TaxReliefEntryEntity(
                id = o.getLong("id"),
                assessmentYear = o.getInt("assessmentYear"),
                categoryKey = o.getString("categoryKey"),
                title = o.optString("title", ""),
                dateEpochDay = o.getLong("dateEpochDay"),
                totalSpentSen = o.optNullableLong("totalSpentSen"),
                eligibleAmountSen = o.getLong("eligibleAmountSen"),
                receiptId = o.optNullableLong("receiptId"),
                reviewStatus = o.optString("reviewStatus", "NEEDS_REVIEW"),
                note = o.optString("note", ""),
                createdAtEpochMs = o.optLong("createdAtEpochMs", 0L),
                updatedAtEpochMs = o.optLong("updatedAtEpochMs", 0L)
            )
        },
        // Absent in backups made before schema v15: restores as empty.
        assets = json.optArrayObjects("assets").map { o ->
            com.diniy.duit.data.local.entity.AssetEntity(
                id = o.getLong("id"), name = o.getString("name"), type = o.optString("type", "OTHER"),
                valueSen = o.getLong("valueSen"), investedSen = o.optNullableLong("investedSen"), note = o.optString("note", ""),
                isArchived = o.optBoolean("isArchived", false), createdAtEpochMs = o.optLong("createdAtEpochMs", 0L),
                updatedAtEpochMs = o.optLong("updatedAtEpochMs", 0L)
            )
        },
        assetValuations = json.optArrayObjects("assetValuations").map { o ->
            com.diniy.duit.data.local.entity.AssetValuationEntity(
                id = o.getLong("id"), assetId = o.getLong("assetId"), epochDay = o.getLong("epochDay"), valueSen = o.getLong("valueSen")
            )
        },
        automationInbox = json.optArrayObjects("automationInbox").map { o ->
            com.diniy.duit.data.local.entity.AutomationInboxEntity(
                id = o.getLong("id"), providerKey = o.getString("providerKey"), direction = o.getString("direction"),
                amountSen = o.getLong("amountSen"), merchant = o.optString("merchant", ""), postedAtEpochMs = o.getLong("postedAtEpochMs"),
                fingerprint = o.getString("fingerprint"), status = o.optString("status", "PENDING"),
                suggestedCategoryId = o.optNullableLong("suggestedCategoryId"), suggestedWalletId = o.optNullableLong("suggestedWalletId"),
                transactionId = o.optNullableLong("transactionId"), confidence = o.optInt("confidence", 0),
                createdAtEpochMs = o.optLong("createdAtEpochMs", 0L), kind = o.optString("kind", "PAYMENT"), cardId = o.optNullableLong("cardId")
            )
        },
        // Absent before schema v16: restores as empty.
        bizSpaces = json.optArrayObjects("bizSpaces").map { o -> com.diniy.duit.data.local.entity.BizSpaceEntity(id = o.getLong("id"), name = o.optString("name", ""), registrationNo = o.optString("registrationNo", ""), defaultTaxBps = o.optInt("defaultTaxBps", 0), isArchived = o.optBoolean("isArchived", false), createdAtEpochMs = o.getLong("createdAtEpochMs")) },
        bizParties = json.optArrayObjects("bizParties").map { o -> com.diniy.duit.data.local.entity.BizPartyEntity(id = o.getLong("id"), spaceId = o.getLong("spaceId"), kind = o.optString("kind", ""), name = o.optString("name", ""), contact = o.optString("contact", ""), note = o.optString("note", "")) },
        bizItems = json.optArrayObjects("bizItems").map { o -> com.diniy.duit.data.local.entity.BizItemEntity(id = o.getLong("id"), spaceId = o.getLong("spaceId"), name = o.optString("name", ""), costSen = o.getLong("costSen"), priceSen = o.getLong("priceSen"), stockMilli = o.getLong("stockMilli"), isArchived = o.optBoolean("isArchived", false)) },
        bizDocuments = json.optArrayObjects("bizDocuments").map { o -> com.diniy.duit.data.local.entity.BizDocumentEntity(id = o.getLong("id"), spaceId = o.getLong("spaceId"), kind = o.optString("kind", ""), number = o.optString("number", ""), partyId = o.optNullableLong("partyId"), issueEpochDay = o.getLong("issueEpochDay"), dueEpochDay = o.optNullableLong("dueEpochDay"), status = o.optString("status", ""), subtotalSen = o.getLong("subtotalSen"), taxBps = o.optInt("taxBps", 0), taxSen = o.getLong("taxSen"), totalSen = o.getLong("totalSen"), paidSen = o.getLong("paidSen"), note = o.optString("note", ""), createdAtEpochMs = o.getLong("createdAtEpochMs")) },
        bizLines = json.optArrayObjects("bizLines").map { o -> com.diniy.duit.data.local.entity.BizLineEntity(id = o.getLong("id"), documentId = o.getLong("documentId"), itemId = o.optNullableLong("itemId"), description = o.optString("description", ""), quantityMilli = o.getLong("quantityMilli"), unitPriceSen = o.getLong("unitPriceSen"), lineTotalSen = o.getLong("lineTotalSen")) },
        bizEntries = json.optArrayObjects("bizEntries").map { o -> com.diniy.duit.data.local.entity.BizEntryEntity(id = o.getLong("id"), spaceId = o.getLong("spaceId"), kind = o.optString("kind", ""), documentId = o.optNullableLong("documentId"), category = o.optString("category", ""), amountSen = o.getLong("amountSen"), costSen = o.getLong("costSen"), epochDay = o.getLong("epochDay"), note = o.optString("note", ""), createdAtEpochMs = o.getLong("createdAtEpochMs")) },
        lifeItems = json.optArrayObjects("lifeItems").map { o -> com.diniy.duit.data.local.entity.LifeItemEntity(id = o.getLong("id"), kind = o.optString("kind", ""), title = o.optString("title", ""), amountSen = o.optNullableLong("amountSen"), startEpochDay = o.optNullableLong("startEpochDay"), endEpochDay = o.optNullableLong("endEpochDay"), members = o.optString("members", ""), status = o.optString("status", ""), note = o.optString("note", ""), createdAtEpochMs = o.getLong("createdAtEpochMs")) },
        lifeEntries = json.optArrayObjects("lifeEntries").map { o -> com.diniy.duit.data.local.entity.LifeEntryEntity(id = o.getLong("id"), itemId = o.getLong("itemId"), amountSen = o.getLong("amountSen"), person = o.optString("person", ""), note = o.optString("note", ""), epochDay = o.getLong("epochDay")) },
        // Absent before schema v17: restores as no cards.
        cards = json.optArrayObjects("cards").map { o -> com.diniy.duit.data.local.entity.CardEntity(id = o.getLong("id"), name = o.optString("name", ""), kind = o.optString("kind", ""), bank = o.optString("bank", ""), network = o.optString("network", ""), last4 = o.optString("last4", ""), expiryMonth = o.optNullableLong("expiryMonth")?.toInt(), expiryYear = o.optNullableLong("expiryYear")?.toInt(), colorArgb = o.getLong("colorArgb"), walletId = o.optNullableLong("walletId"), linkedDebtId = o.optNullableLong("linkedDebtId"), creditLimitSen = o.optNullableLong("creditLimitSen"), statementDay = o.optNullableLong("statementDay")?.toInt(), dueDays = o.optNullableLong("dueDays")?.toInt(), minPaymentBps = o.optInt("minPaymentBps", 0), minPaymentFloorSen = o.getLong("minPaymentFloorSen"), monthlyLimitSen = o.optNullableLong("monthlyLimitSen"), cashbackBps = o.optInt("cashbackBps", 0), isArchived = o.optBoolean("isArchived", false), createdAtEpochMs = o.getLong("createdAtEpochMs"), appearanceJson = o.optNullableString("appearanceJson")) },
        cardEntries = json.optArrayObjects("cardEntries").map { o -> com.diniy.duit.data.local.entity.CardEntryEntity(id = o.getLong("id"), cardId = o.getLong("cardId"), kind = o.optString("kind", ""), amount = o.getLong("amount"), merchant = o.optString("merchant", ""), category = o.optString("category", ""), epochDay = o.getLong("epochDay"), transactionId = o.optNullableLong("transactionId"), submissionId = if (o.isNull("submissionId")) null else o.optString("submissionId"), createdAtEpochMs = o.getLong("createdAtEpochMs")) },
        assetCashflows = json.optArrayObjects("assetCashflows").map { o -> com.diniy.duit.data.local.entity.AssetCashflowEntity(id = o.getLong("id"), assetId = o.getLong("assetId"), kind = o.optString("kind", "CONTRIBUTION"), amountSen = o.getLong("amountSen"), epochDay = o.getLong("epochDay"), note = o.optString("note", "")) },
        syncRecords = json.optArrayObjects("syncRecords").map { o -> com.diniy.duit.data.local.entity.SyncRecordEntity(tableName = o.getString("t"), rowId = o.getLong("r"), syncId = o.getString("id"), updatedAtMs = o.getLong("u"), deleted = o.optBoolean("d", false)) },
        automationRules = json.optArrayObjects("automationRules").map { o ->
            com.diniy.duit.data.local.entity.AutomationRuleEntity(
                id = o.getLong("id"), matchText = o.getString("matchText"), categoryId = o.optNullableLong("categoryId"),
                walletId = o.optNullableLong("walletId"), source = o.optString("source", "USER"),
                isEnabled = o.optBoolean("isEnabled", true), createdAtEpochMs = o.optLong("createdAtEpochMs", 0L)
            )
        }
    )

    private fun encodePreferences(p: PortablePreferencesBackup): JSONObject = JSONObject().apply {
        val a = p.appSettings
        put("themeMode", a.themeMode.name)
        put("glassIntensity", a.glassIntensity.name)
        put("hapticFeedbackEnabled", a.hapticFeedbackEnabled)
        put("reduceMotion", a.reduceMotion)
        put("animationIntensity", a.animationIntensity.name)
        put("hiddenDashboardSections", JSONArray(a.hiddenDashboardSections.map { it.name }))
        put("dashboardSectionOrder", JSONArray(a.dashboardSectionOrder.map { it.name }))
        putNullable("defaultWalletId", a.defaultWalletId)
        putNullable("defaultCardId", a.defaultCardId)
        put("cardOrderIds", JSONArray(a.cardOrderIds))
        put("favoriteHubTools", JSONArray(a.favoriteHubTools.sorted()))
        put("activeFinancialSpace", a.activeFinancialSpace.name)
        put("defaultBudgetPeriodType", a.defaultBudgetPeriodType.name)
        put("autoAdvanceRecurringCommitments", a.autoAdvanceRecurringCommitments)
        put("commissionTrackingEnabled", a.commissionTrackingEnabled)
        put("commissionFeatureEnabled", a.commissionFeatureEnabled)
        put("commissionFormula", JSONObject().apply {
            put("formulaName", a.commissionFormulaConfig.formulaName)
            put("isConfigured", a.commissionFormulaConfig.isConfigured)
            put("isEnabled", a.commissionFormulaConfig.isEnabled)
            put("minimumSalesThresholdSen", a.commissionFormulaConfig.minimumSalesThresholdSen)
            put("rateBps", a.commissionFormulaConfig.rateBps)
            put("flatBonusSen", a.commissionFormulaConfig.flatBonusSen)
        })

        val n = p.notificationSettings
        put("notifications", JSONObject().apply {
            put("masterEnabled", n.masterEnabled)
            put("enabledCategories", JSONArray(n.enabledCategories.map { it.name }))
            put("enabledOffsets", JSONArray(n.enabledOffsets.map { it.name }))
            put("enabledBudgetThresholds", JSONArray(n.enabledBudgetThresholds.map { it.name }))
            put("overdueEnabled", n.overdueEnabled)
            put("reminderHour", n.reminderHour)
            put("reminderMinute", n.reminderMinute)
            put("hideLockScreenAmounts", n.hideLockScreenAmounts)
        })

        val sec = p.privacyPreferences
        put("privacy", JSONObject().apply {
            put("hideSensitiveBalances", sec.hideSensitiveBalances)
            put("privacyModeEnabled", sec.privacyModeEnabled)
            put("alwaysMaskWidgetAmounts", sec.alwaysMaskWidgetAmounts)
        })
    }

    private fun decodePreferences(json: JSONObject): PortablePreferencesBackup {
        val hiddenSet = json.optStringList("hiddenDashboardSections")
            .mapNotNull { name -> DashboardSectionKey.entries.firstOrNull { it.name == name } }
            .toSet()
        val parsedOrder = json.optStringList("dashboardSectionOrder")
            .mapNotNull { name -> DashboardSectionKey.entries.firstOrNull { it.name == name } }
            .distinct()
        val fullOrder = parsedOrder + DashboardSectionKey.entries.filterNot { it in parsedOrder }

        val cfJson = json.optJSONObject("commissionFormula")
        val formulaConfig = if (cfJson == null) {
            CommissionFormulaConfig()
        } else {
            CommissionFormulaConfig(
                formulaName = cfJson.optString("formulaName", ""),
                isConfigured = cfJson.optBoolean("isConfigured", false),
                isEnabled = cfJson.optBoolean("isEnabled", false),
                minimumSalesThresholdSen = cfJson.optLong("minimumSalesThresholdSen", 0L),
                rateBps = cfJson.optInt("rateBps", 0),
                flatBonusSen = cfJson.optLong("flatBonusSen", 0L)
            )
        }

        val appSettings = AppSettingsSnapshot(
            themeMode = json.optEnum("themeMode", ThemeMode.SYSTEM),
            glassIntensity = json.optEnum("glassIntensity", GlassIntensity.BALANCED),
            hapticFeedbackEnabled = json.optBoolean("hapticFeedbackEnabled", true),
            reduceMotion = json.optBoolean("reduceMotion", false),
            animationIntensity = json.optEnum("animationIntensity", AnimationIntensity.BALANCED),
            hiddenDashboardSections = hiddenSet,
            dashboardSectionOrder = fullOrder,
            defaultWalletId = json.optNullableLong("defaultWalletId"),
            defaultCardId = json.optNullableLong("defaultCardId"),
            cardOrderIds = json.optJSONArray("cardOrderIds")?.let { arr ->
                (0 until arr.length()).mapNotNull { idx -> arr.optLong(idx, -1L).takeIf { it > 0L } }.distinct()
            } ?: emptyList(),
            favoriteHubTools = json.optStringList("favoriteHubTools").toSet(),
            activeFinancialSpace = json.optEnum(
                "activeFinancialSpace",
                com.diniy.duit.domain.model.FinancialSpaceMode.PERSONAL
            ),
            defaultBudgetPeriodType = json.optEnum("defaultBudgetPeriodType", BudgetPeriodType.MONTHLY),
            autoAdvanceRecurringCommitments = json.optBoolean("autoAdvanceRecurringCommitments", true),
            commissionTrackingEnabled = json.optBoolean("commissionTrackingEnabled", true),
            // Older backups predate the toggle; restoring them keeps commission tools visible.
            commissionFeatureEnabled = json.optBoolean("commissionFeatureEnabled", true),
            commissionFormulaConfig = formulaConfig
        )

        val nJson = json.optJSONObject("notifications")
        val notifSettings = if (nJson == null) {
            NotificationSettingsSnapshot()
        } else {
            val cats = if (nJson.has("enabledCategories")) {
                nJson.optStringList("enabledCategories")
                    .mapNotNull { name -> NotificationCategory.entries.firstOrNull { it.name == name } }
                    .toSet()
            } else NotificationCategory.DEFAULT_ENABLED
            val offsets = if (nJson.has("enabledOffsets")) {
                nJson.optStringList("enabledOffsets")
                    .mapNotNull { name -> ReminderOffset.entries.firstOrNull { it.name == name } }
                    .toSet()
            } else ReminderOffset.entries.toSet()
            val thresholds = if (nJson.has("enabledBudgetThresholds")) {
                nJson.optStringList("enabledBudgetThresholds")
                    .mapNotNull { name -> BudgetAlertThreshold.entries.firstOrNull { it.name == name } }
                    .toSet()
            } else BudgetAlertThreshold.entries.toSet()

            NotificationSettingsSnapshot(
                masterEnabled = nJson.optBoolean("masterEnabled", true),
                enabledCategories = cats,
                enabledOffsets = offsets,
                enabledBudgetThresholds = thresholds,
                overdueEnabled = nJson.optBoolean("overdueEnabled", true),
                reminderHour = nJson.optInt("reminderHour", 9).coerceIn(0, 23),
                reminderMinute = nJson.optInt("reminderMinute", 0).coerceIn(0, 59),
                hideLockScreenAmounts = nJson.optBoolean("hideLockScreenAmounts", true)
            )
        }

        val pJson = json.optJSONObject("privacy")
        val privacyPrefs = if (pJson == null) {
            PortablePrivacyPreferences()
        } else {
            PortablePrivacyPreferences(
                hideSensitiveBalances = pJson.optBoolean("hideSensitiveBalances", false),
                privacyModeEnabled = pJson.optBoolean("privacyModeEnabled", false),
                alwaysMaskWidgetAmounts = pJson.optBoolean("alwaysMaskWidgetAmounts", false)
            )
        }

        return PortablePreferencesBackup(
            appSettings = appSettings,
            notificationSettings = notifSettings,
            privacyPreferences = privacyPrefs
        )
    }

    private fun JSONObject.putNullable(key: String, value: Any?) {
        put(key, value ?: JSONObject.NULL)
    }

    private fun JSONObject.optNullableLong(key: String): Long? =
        if (has(key) && !isNull(key)) getLong(key) else null

    private fun JSONObject.optNullableInt(key: String): Int? =
        if (has(key) && !isNull(key)) getInt(key) else null

    private fun JSONObject.optNullableString(key: String): String? =
        if (has(key) && !isNull(key)) getString(key) else null

    private inline fun <reified T : Enum<T>> JSONObject.optEnum(key: String, fallback: T): T {
        val raw = optNullableString(key) ?: return fallback
        return enumValues<T>().firstOrNull { it.name == raw } ?: fallback
    }

    private fun JSONObject.optArrayObjects(key: String): List<JSONObject> {
        val arr = optJSONArray(key) ?: return emptyList()
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                add(arr.getJSONObject(i))
            }
        }
    }

    private fun JSONObject.optStringList(key: String): List<String> {
        val arr = optJSONArray(key) ?: return emptyList()
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                add(arr.getString(i))
            }
        }
    }
}
