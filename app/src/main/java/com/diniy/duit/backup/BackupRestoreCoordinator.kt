package com.diniy.duit.backup

import com.diniy.duit.data.cards.CardArtworkStorage
import com.diniy.duit.data.local.dao.BackupDao
import com.diniy.duit.data.receipt.ReceiptFileStorage
import com.diniy.duit.data.repository.UserPreferencesRepository
import com.diniy.duit.domain.cards.CardAppearanceSpec
import com.diniy.duit.notifications.NotificationHistoryRepository
import com.diniy.duit.notifications.NotificationPreferencesRepository
import com.diniy.duit.notifications.ReminderScheduler
import com.diniy.duit.security.SecurityRepository
import com.diniy.duit.widgets.WidgetUpdateCoordinator
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Coordinates encrypted local backup, validated atomic restore, plaintext CSV export,
 * storage statistics, preference resets, and authenticated data deletion.
 */
class BackupRestoreCoordinator(
    private val backupDao: BackupDao,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val notificationPreferencesRepository: NotificationPreferencesRepository,
    private val notificationHistoryRepository: NotificationHistoryRepository,
    private val securityRepository: SecurityRepository,
    private val reminderScheduler: ReminderScheduler,
    private val widgetUpdateCoordinator: WidgetUpdateCoordinator,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val receiptFileStorage: ReceiptFileStorage? = null,
    private val cardArtworkStorage: CardArtworkStorage? = null,
    private val onClearCompanionState: (suspend () -> Unit)? = null
) {

    suspend fun loadStorageSummary(): LedgerStorageSummary = withContext(ioDispatcher) {
        val snap = backupDao.exportFullSnapshot()
        LedgerStorageSummary(
            walletCount = snap.wallets.size,
            transactionCount = snap.transactions.size,
            commitmentCount = snap.commitments.size,
            payLaterPlanCount = snap.payLaterPlans.size,
            debtCount = snap.debts.size,
            savingsGoalCount = snap.savingsGoals.size,
            budgetCount = snap.budgets.size,
            commissionCount = snap.commissions.size,
            salaryCycleCount = snap.salaryCycles.size,
            notificationHistoryCount = snap.notificationHistory.size,
            receiptCount = snap.receipts.size
        )
    }

    suspend fun createEncryptedBackup(password: CharArray): ByteArray = withContext(ioDispatcher) {
        val passwordCopy = password.copyOf()
        try {
            val nowMs = System.currentTimeMillis()
            encryptWithinLimit(buildPayloadJson(nowMs), passwordCopy, nowMs)
        } finally {
            passwordCopy.fill('\u0000')
        }
    }

    /** Plain backup payload JSON (ledger, portable preferences, receipt files). Caller encrypts it. */
    private suspend fun buildPayloadJson(nowMs: Long): String {
            val ledger = backupDao.exportFullSnapshot()
            val receiptFiles = buildMap<String, ByteArray> {
                val storage = receiptFileStorage ?: return@buildMap
                // Size check before reading any bytes: fail with a clear message instead of OOM.
                val totalBytes = ledger.receipts.sumOf { storage.storedFileSize(it.fileRelativePath) }
                if (totalBytes > ReceiptFileStorage.MAX_BACKUP_RECEIPT_BYTES) {
                    throw BackupFormatException(
                        "Backup not created: receipt files total ${BackupCryptoEngine.ceilMb(totalBytes)} MB, " +
                            "but a backup can hold up to " +
                            "${BackupCryptoEngine.ceilMb(ReceiptFileStorage.MAX_BACKUP_RECEIPT_BYTES)} MB of receipts. " +
                            "Remove or replace large receipt files in Receipt Vault, then try again. Nothing was changed."
                    )
                }
                ledger.receipts.forEach { r ->
                    if (r.fileRelativePath.isNotBlank()) {
                        storage.readFileBytes(r.fileRelativePath)?.let { put(r.fileRelativePath, it) }
                    }
                }
            }
            val cardArtworkFiles = buildMap<String, ByteArray> {
                val artStorage = cardArtworkStorage ?: return@buildMap
                val names = ledger.cards.mapNotNull { CardAppearanceSpec.fromJsonOrNull(it.appearanceJson)?.imageFileName }.distinct()
                val totalArtBytes = names.sumOf { artStorage.storedFileSize(it) }
                if (totalArtBytes > CardArtworkStorage.MAX_BACKUP_ARTWORK_BYTES) {
                    throw BackupFormatException(
                        "Backup not created: card artwork totals ${BackupCryptoEngine.ceilMb(totalArtBytes)} MB, " +
                            "above the ${BackupCryptoEngine.ceilMb(CardArtworkStorage.MAX_BACKUP_ARTWORK_BYTES)} MB artwork limit."
                    )
                }
                names.forEach { fileName ->
                    artStorage.readFileBytes(fileName)?.let { put(fileName, it) }
                }
            }
            val appSettings = userPreferencesRepository.observeAppSettings().first()
            val notifSettings = notificationPreferencesRepository.observeSettings().first()
            val sec = securityRepository.observeSecurityConfig().first()

            val portablePrefs = PortablePreferencesBackup(
                appSettings = appSettings,
                notificationSettings = notifSettings,
                privacyPreferences = PortablePrivacyPreferences(
                    hideSensitiveBalances = sec.hideSensitiveBalances,
                    privacyModeEnabled = sec.privacyModeEnabled,
                    alwaysMaskWidgetAmounts = sec.alwaysMaskWidgetAmounts
                )
            )
            return BackupSerializer.encodePayload(
                ledger = ledger,
                preferences = portablePrefs,
                createdAtEpochMs = nowMs,
                receiptFiles = receiptFiles,
                cardArtworkFiles = cardArtworkFiles
            )
    }

    private fun encryptWithinLimit(plaintextJson: String, password: CharArray, nowMs: Long): ByteArray {
            val encrypted = BackupCryptoEngine.encrypt(
                plaintextJson = plaintextJson,
                password = password,
                createdAtEpochMs = nowMs
            )
            // Never hand out a backup this app would refuse to restore.
            if (encrypted.size.toLong() > BackupCryptoEngine.MAX_BACKUP_FILE_BYTES) {
                throw BackupFormatException(
                    "Backup not created: it would be ${BackupCryptoEngine.ceilMb(encrypted.size.toLong())} MB, " +
                        "over the ${BackupCryptoEngine.ceilMb(BackupCryptoEngine.MAX_BACKUP_FILE_BYTES)} MB limit. " +
                        "Remove some receipt files, then try again. Nothing was changed."
                )
            }
            return encrypted
    }

    /** Ledger hash used by device sync to tell whether this device changed. Notification history is device-local noise. */
    suspend fun currentLedgerFingerprint(): String = withContext(ioDispatcher) {
        BackupSerializer.ledgerFingerprint(backupDao.exportFullSnapshot())
    }

    /** Encrypted sync file: the normal backup payload plus [SyncMeta], both inside the same AES-GCM envelope. */
    suspend fun createSyncFile(password: CharArray, meta: SyncMeta): ByteArray = withContext(ioDispatcher) {
        val passwordCopy = password.copyOf()
        try {
            val nowMs = System.currentTimeMillis()
            encryptWithinLimit(SyncEnvelope.wrap(meta, buildPayloadJson(nowMs)), passwordCopy, nowMs)
        } finally {
            passwordCopy.fill('\u0000')
        }
    }

    /** Decrypts and validates a sync file. Throws [BackupAuthOrIntegrityException] on a wrong password or tampering. */
    suspend fun openSyncFile(rawBytes: ByteArray, password: CharArray): Pair<SyncMeta, DecryptedBackupBundle> = withContext(ioDispatcher) {
        val passwordCopy = password.copyOf()
        try {
            BackupCryptoEngine.requireBackupSizeWithinLimit(rawBytes.size.toLong())
            val header = BackupCryptoEngine.inspectEnvelope(rawBytes)
            val (meta, payload) = SyncEnvelope.unwrap(BackupCryptoEngine.decrypt(rawBytes, passwordCopy))
            meta to BackupSerializer.decodePayload(header, payload)
        } finally {
            passwordCopy.fill('\u0000')
        }
    }

    suspend fun inspectBackupFile(rawBytes: ByteArray): BackupEnvelopeHeader = withContext(ioDispatcher) {
        BackupCryptoEngine.requireBackupSizeWithinLimit(rawBytes.size.toLong())
        BackupCryptoEngine.inspectEnvelope(rawBytes)
    }

    suspend fun decryptAndPreviewBackup(
        rawBytes: ByteArray,
        password: CharArray
    ): DecryptedBackupBundle = withContext(ioDispatcher) {
        val passwordCopy = password.copyOf()
        try {
            BackupCryptoEngine.requireBackupSizeWithinLimit(rawBytes.size.toLong())
            val header = BackupCryptoEngine.inspectEnvelope(rawBytes)
            val plaintext = BackupCryptoEngine.decrypt(rawBytes, passwordCopy)
            BackupSerializer.decodePayload(header, plaintext)
        } finally {
            passwordCopy.fill('\u0000')
        }
    }

    /**
     * Atomically replaces all Room financial records inside one SQLite transaction,
     * then restores portable DataStore preferences without overwriting current device PIN/biometric state.
     */
    suspend fun restoreBackupAtomically(bundle: DecryptedBackupBundle) = withContext(ioDispatcher) {
        if (bundle.preview.dbSchemaVersion > BackupCryptoEngine.CURRENT_DB_SCHEMA_VERSION) {
            throw BackupVersionException(
                "Backup requires newer app version (schema v${bundle.preview.dbSchemaVersion})."
            )
        }

        // Stage attachment & card artwork files first: a write failure aborts before any Room or live-file change.
        val staging = receiptFileStorage?.stageRestoredFiles(bundle.receiptFiles)
        val artStaging = try {
            cardArtworkStorage?.stageRestoredFiles(bundle.cardArtworkFiles)
        } catch (t: Throwable) {
            staging?.let { receiptFileStorage?.discardStagedRestore(it) }
            throw t
        }
        // Once Room commit starts, run commit/preference swap non-cancellably so navigation cannot split state.
        withContext(NonCancellable) {
            try {
                // Atomic Room replacement: throws & rolls back cleanly on any SQLite/FK failure.
                backupDao.replaceAllLedgerDataAtomically(bundle.ledger)
            } catch (t: Throwable) {
                staging?.let { receiptFileStorage?.discardStagedRestore(it) }
                artStaging?.let { cardArtworkStorage?.discardStagedRestore(it) }
                throw t
            }
            staging?.let { receiptFileStorage?.commitStagedRestore(it) }
            artStaging?.let { cardArtworkStorage?.commitStagedRestore(it) }

            val validWalletIds = bundle.ledger.wallets.map { it.id }.toSet()
            val sanitizedAppSettings = bundle.preferences.appSettings.let { prefs ->
                if (prefs.defaultWalletId != null && prefs.defaultWalletId !in validWalletIds) {
                    prefs.copy(defaultWalletId = null)
                } else {
                    prefs
                }
            }

            userPreferencesRepository.applyPortableSettings(sanitizedAppSettings)
            notificationPreferencesRepository.applyPortableSettings(bundle.preferences.notificationSettings)
            securityRepository.setHideSensitiveBalances(bundle.preferences.privacyPreferences.hideSensitiveBalances)
            securityRepository.setPrivacyModeEnabled(bundle.preferences.privacyPreferences.privacyModeEnabled)
            securityRepository.setAlwaysMaskWidgetAmounts(bundle.preferences.privacyPreferences.alwaysMaskWidgetAmounts)

            reminderScheduler.enqueueImmediateSync()
            widgetUpdateCoordinator.refreshAllWidgetsNow()
        }
    }

    suspend fun exportTransactionsCsv(): String = withContext(ioDispatcher) {
        CsvExporter.exportTransactionsCsv(backupDao.exportFullSnapshot())
    }

    suspend fun exportFullLedgerCsv(): String = withContext(ioDispatcher) {
        CsvExporter.exportFullLedgerCsv(backupDao.exportFullSnapshot())
    }

    suspend fun restoreDefaultPreferences() = withContext(ioDispatcher) {
        userPreferencesRepository.restoreDefaultPreferences()
        notificationPreferencesRepository.resetDefaults()
        securityRepository.resetPrivacyDefaults()
        reminderScheduler.enqueueImmediateSync()
        widgetUpdateCoordinator.refreshAllWidgetsNow()
    }

    suspend fun clearNonEssentialData() = withContext(ioDispatcher) {
        notificationHistoryRepository.clearHistory()
        reminderScheduler.enqueueImmediateSync()
    }

    /**
     * Deletes all financial records atomically while preserving database schema integrity,
     * user's current PIN / biometric lock configuration, and notification preferences.
     */
    suspend fun deleteAllFinancialData() = withContext(ioDispatcher) {
        backupDao.deleteAllLedgerDataAtomically()
        receiptFileStorage?.clearAllFiles()
        cardArtworkStorage?.clearAllFiles()
        onClearCompanionState?.invoke()
        userPreferencesRepository.setDefaultWalletId(null)
        reminderScheduler.enqueueImmediateSync()
        widgetUpdateCoordinator.refreshAllWidgetsNow()
    }
}

