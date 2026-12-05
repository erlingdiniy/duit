package com.diniy.duit.data.repository

import android.content.Context
import com.diniy.duit.data.local.DuitDatabase
import com.diniy.duit.data.local.entity.AssetEntity
import com.diniy.duit.data.local.entity.AssetValuationEntity
import com.diniy.duit.data.local.entity.AutomationInboxEntity
import com.diniy.duit.data.local.entity.AutomationRuleEntity
import com.diniy.duit.domain.automation.AutomationMode
import com.diniy.duit.domain.automation.Direction
import com.diniy.duit.domain.automation.MerchantCategorizer
import com.diniy.duit.domain.automation.NotificationParser
import com.diniy.duit.domain.automation.Providers
import com.diniy.duit.domain.model.FinanceTransaction
import com.diniy.duit.domain.model.TransactionType
import com.diniy.duit.domain.wealth.AssetType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import java.time.LocalDate

class WealthRepository(private val database: DuitDatabase, private val clock: () -> Long = System::currentTimeMillis) {
    private val dao = database.assetDao()

    fun observeAssets(): Flow<List<AssetEntity>> = dao.observeActive()
    fun observeValuations(): Flow<List<AssetValuationEntity>> = dao.observeValuations()

    /** Saves the asset and records today's value for the history chart. */
    suspend fun saveAsset(id: Long?, name: String, type: AssetType, valueSen: Long, investedSen: Long?, note: String): Long {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty() && cleanName.length <= 60) { "Name must be 1-60 characters" }
        require(valueSen in 0..MAX_SEN) { "Value is out of range" }
        require(investedSen == null || investedSen in 0..MAX_SEN) { "Invested amount is out of range" }
        val now = clock()
        val existing = id?.let { dao.get(it) }
        val savedId = dao.upsert(
            AssetEntity(
                id = existing?.id ?: 0L, name = cleanName, type = type.name, valueSen = valueSen, investedSen = investedSen,
                note = note.trim().take(200), isArchived = false, createdAtEpochMs = existing?.createdAtEpochMs ?: now, updatedAtEpochMs = now
            )
        ).let { if (it == -1L) existing!!.id else it }
        dao.putValuation(AssetValuationEntity(assetId = savedId, epochDay = LocalDate.now().toEpochDay(), valueSen = valueSen))
        return savedId
    }

    suspend fun deleteAsset(id: Long) = dao.delete(id)

    fun observeCashflows() = dao.observeCashflows()

    suspend fun addCashflow(assetId: Long, kind: String, amountSen: Long, epochDay: Long, note: String): Long {
        require(kind in setOf("CONTRIBUTION", "WITHDRAWAL", "DIVIDEND")) { "Unknown kind" }
        require(amountSen in 1..MAX_SEN) { "Amount must be above zero" }
        requireNotNull(dao.get(assetId)) { "Asset not found" }
        return dao.insertCashflow(com.diniy.duit.data.local.entity.AssetCashflowEntity(0, assetId, kind, amountSen, epochDay, note.trim().take(80)))
    }

    suspend fun deleteCashflow(id: Long) = dao.deleteCashflow(id)

    companion object { const val MAX_SEN = 100_000_000_000L } // RM1 billion
}

/**
 * Automation Inbox: parsed notifications become PENDING items; accepting one records a normal transaction
 * through [TransactionRepository] with submissionId "auto:<fingerprint>", so the same item can never be recorded twice.
 */
class AutomationRepository(
    context: Context,
    private val database: DuitDatabase,
    private val transactions: TransactionRepository,
    private val categories: CategoryRepository,
    private val clock: () -> Long = System::currentTimeMillis
) {
    private val dao = database.automationDao()
    private val cards by lazy { CardRepository(database, transactions, clock) }
    private val prefs = context.getSharedPreferences("duit_automation", Context.MODE_PRIVATE)
    private val _mode = MutableStateFlow(AutomationMode.entries.firstOrNull { it.name == prefs.getString(KEY_MODE, null) } ?: AutomationMode.OFF)
    /** Device-only setting (notification access is per device), so it is not part of backups. */
    val mode: StateFlow<AutomationMode> = _mode

    fun setMode(mode: AutomationMode) {
        prefs.edit().putString(KEY_MODE, mode.name).apply()
        _mode.value = mode
    }

    /** Clears device-only automation preferences during factory reset or full ledger wipe. */
    fun clearLocalState() {
        prefs.edit().clear().commit()
        _mode.value = AutomationMode.OFF
    }

    fun observePending(): Flow<List<AutomationInboxEntity>> = dao.observePending()
    fun observeRules(): Flow<List<AutomationRuleEntity>> = dao.observeRules()

    /** Returns the inbox id, or null when ignored (mode off, unknown app, unclear text, or duplicate). */
    suspend fun ingest(packageName: String, title: String?, text: String?, postedAtEpochMs: Long): Long? {
        if (_mode.value == AutomationMode.OFF) return null
        val parsed = NotificationParser.parse(packageName, title, text) ?: return null
        val rules = dao.enabledRules().map { MerchantCategorizer.Rule(it.matchText, it.categoryId, it.walletId, it.source == SOURCE_USER) }
        val rule = MerchantCategorizer.ruleFor(parsed.merchant, rules)
        val type = if (parsed.direction == Direction.INCOME) TransactionType.INCOME else TransactionType.EXPENSE
        val categoryId = rule?.categoryId ?: MerchantCategorizer.keywordCategory(parsed.merchant)?.let { name ->
            categories.observeCategories().first().firstOrNull { it.name == name && it.type == type && !it.isArchived }?.id
        }
        val fingerprint = NotificationParser.fingerprint(parsed, postedAtEpochMs)
        // Card digits are read from the text here and never stored; only a single exact match is kept.
        val card = com.diniy.duit.domain.cards.CardLedger.match(database.cardDao().activeCards(),
            com.diniy.duit.domain.cards.CardLedger.last4In(listOfNotNull(title, text).joinToString(" ")))
        val id = dao.insertIfNew(
            AutomationInboxEntity(
                providerKey = parsed.providerKey, direction = parsed.direction.name, amountSen = parsed.amountSen,
                merchant = parsed.merchant, postedAtEpochMs = postedAtEpochMs, fingerprint = fingerprint, status = STATUS_PENDING,
                suggestedCategoryId = categoryId, suggestedWalletId = rule?.walletId, transactionId = null,
                confidence = parsed.confidence, createdAtEpochMs = clock(), kind = parsed.kind.name, cardId = card?.id
            )
        )
        if (id == -1L) return null
        // Only format-validated providers with plain payments and a saved rule may record automatically.
        val provider = Providers.forKey(parsed.providerKey)
        if (_mode.value == AutomationMode.AUTO &&
            provider?.formatValidated == true &&
            parsed.kind == com.diniy.duit.domain.automation.Kind.PAYMENT &&
            rule?.walletId != null &&
            rule.categoryId != null &&
            parsed.confidence >= AUTO_MIN_CONFIDENCE
        ) {
            runCatching { accept(id, rule.walletId, rule.categoryId, learn = false) }
        }
        return id
    }

    /** Records the transaction and, when [learn] is true, remembers merchant -> category/wallet for next time. */
    suspend fun accept(inboxId: Long, walletId: Long, categoryId: Long?, learn: Boolean = true): Long {
        val item = requireNotNull(dao.get(inboxId)) { "Inbox item not found" }
        check(item.status == STATUS_PENDING) { "Already reviewed" }
        val type = if (item.direction == Direction.INCOME.name) TransactionType.INCOME else TransactionType.EXPENSE
        val category = categoryId?.let { id -> categories.observeCategories().first().firstOrNull { it.id == id } }
        val provider = Providers.forKey(item.providerKey)?.displayName ?: item.providerKey
        val now = clock()
        val card = item.cardId?.let { database.cardDao().getCard(it) }
        val title = item.merchant.ifBlank { provider }
        val epochDay = java.time.Instant.ofEpochMilli(item.postedAtEpochMs).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay()
        val learnedWalletId: Long?
        val txId: Long
        if (card != null && card.kind == com.diniy.duit.domain.cards.CardKind.CREDIT && item.kind in setOf("PAYMENT", "REFUND")) {
            // Credit-card purchase or refund updates the card liability directly rather than a wallet balance.
            cards.record(
                cardId = card.id,
                kind = if (item.kind == "REFUND") com.diniy.duit.domain.cards.EntryKind.REFUND else com.diniy.duit.domain.cards.EntryKind.PURCHASE,
                amount = item.amountSen,
                merchant = title,
                category = category?.name.orEmpty(),
                epochDay = epochDay,
                occurredAtEpochMs = item.postedAtEpochMs,
                submissionId = "auto:${item.fingerprint}",
                categoryId = category?.id
            )
            dao.setStatus(inboxId, STATUS_ACCEPTED, null)
            learnedWalletId = walletId.takeIf { it > 0L }
            txId = 0L
        } else if (card != null && card.kind != com.diniy.duit.domain.cards.CardKind.CREDIT && card.walletId != null && item.kind in setOf("PAYMENT", "REFUND")) {
            // Debit/prepaid purchases or refunds move the card's linked wallet and create a linked card entry in one transaction.
            val targetWalletId = card.walletId
            val entryId = cards.record(
                cardId = card.id,
                kind = if (item.kind == "REFUND") com.diniy.duit.domain.cards.EntryKind.REFUND else com.diniy.duit.domain.cards.EntryKind.PURCHASE,
                amount = item.amountSen,
                merchant = title,
                category = category?.name.orEmpty(),
                epochDay = epochDay,
                occurredAtEpochMs = item.postedAtEpochMs,
                submissionId = "auto:${item.fingerprint}",
                categoryId = category?.id
            )
            val linkedTxId = database.cardDao().entriesFor(card.id).firstOrNull { it.id == entryId }?.transactionId
            dao.setStatus(inboxId, STATUS_ACCEPTED, linkedTxId)
            learnedWalletId = targetWalletId
            txId = linkedTxId ?: 0L
        } else {
            require(walletId > 0L) { "Select a wallet first" }
            val createdTxId = transactions.recordTransaction(
                FinanceTransaction(
                    id = 0L, walletId = walletId, targetWalletId = null, type = type, amountSen = item.amountSen,
                    category = category?.name ?: if (type == TransactionType.INCOME) "Other Income" else "Other Expense",
                    title = title,
                    note = "${com.diniy.duit.domain.automation.Kind.entries.firstOrNull { it.name == item.kind }?.label ?: "Payment"} detected from $provider",
                    commitmentId = null,
                    occurredAtEpochMs = item.postedAtEpochMs, createdAtEpochMs = now, categoryId = category?.id,
                    submissionId = "auto:${item.fingerprint}"
                )
            )
            dao.setStatus(inboxId, STATUS_ACCEPTED, createdTxId)
            learnedWalletId = walletId
            txId = createdTxId
        }
        val key = MerchantCategorizer.normalize(item.merchant)
        if (learn && key.length >= 3) {
            val existing = dao.ruleFor(key)
            if (existing == null || existing.source == SOURCE_LEARNED) {
                dao.upsertRule(
                    AutomationRuleEntity(
                        id = existing?.id ?: 0L, matchText = key, categoryId = category?.id, walletId = learnedWalletId,
                        source = SOURCE_LEARNED, isEnabled = true, createdAtEpochMs = existing?.createdAtEpochMs ?: now
                    )
                )
            }
        }
        return txId
    }

    suspend fun dismiss(inboxId: Long) = dao.setStatus(inboxId, STATUS_DISMISSED, null)

    suspend fun saveUserRule(matchText: String, categoryId: Long?, walletId: Long?) {
        val key = MerchantCategorizer.normalize(matchText)
        require(key.length >= 2) { "Enter at least 2 characters" }
        val existing = dao.ruleFor(key)
        dao.upsertRule(AutomationRuleEntity(existing?.id ?: 0L, key, categoryId, walletId, SOURCE_USER, true, existing?.createdAtEpochMs ?: clock()))
    }

    suspend fun deleteRule(id: Long) = dao.deleteRule(id)

    companion object {
        const val STATUS_PENDING = "PENDING"
        const val STATUS_ACCEPTED = "ACCEPTED"
        const val STATUS_DISMISSED = "DISMISSED"
        const val SOURCE_USER = "USER"
        const val SOURCE_LEARNED = "LEARNED"
        const val AUTO_MIN_CONFIDENCE = 80
        private const val KEY_MODE = "mode"
    }
}
