package com.diniy.duit.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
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

data class LedgerDatabaseSnapshot(
    val wallets: List<WalletEntity>,
    val categories: List<CategoryEntity>,
    val salaryCycles: List<SalaryCycleEntity>,
    val commitments: List<CommitmentEntity>,
    val commissionSources: List<CommissionSourceEntity>,
    val commissions: List<CommissionEntity>,
    val commissionPayments: List<CommissionPaymentEntity>,
    val commissionRuleVersions: List<CommissionRuleVersionEntity>,
    val dailySalesRecords: List<DailySalesRecordEntity>,
    val savingsGoals: List<SavingsGoalEntity>,
    val savingsAllocations: List<SavingsAllocationEntity>,
    val savingsMovements: List<SavingsMovementEntity>,
    val budgets: List<BudgetEntity>,
    val payLaterPlans: List<PayLaterPlanEntity>,
    val debts: List<DebtEntity>,
    val obligationPayments: List<ObligationPaymentEntity>,
    val transactions: List<TransactionEntity>,
    val notificationHistory: List<NotificationHistoryEntity>,
    /** Schema v10+. Older backups have none, so it defaults to empty on restore. */
    val moneyReminders: List<MoneyReminderEntity> = emptyList(),
    /** Schema v11+. Older backups have none, so these default to empty on restore. */
    val savingsChallenges: List<SavingsChallengeEntity> = emptyList(),
    val challengeSkippedSlots: List<ChallengeSkippedSlotEntity> = emptyList(),
    val challengeStickers: List<ChallengeStickerEntity> = emptyList(),
    /** Schema v12+. Older backups have none, so it defaults to empty on restore. */
    val receipts: List<ReceiptEntity> = emptyList(),
    /** Schema v13+. Older backups have none, so it defaults to empty on restore. */
    val earnedMilestones: List<EarnedMilestoneEntity> = emptyList(),
    /** Schema v14+. Older backups have none, so it defaults to empty on restore. */
    val taxReliefEntries: List<TaxReliefEntryEntity> = emptyList(),
    /** Schema v15+. Older backups have none, so these default to empty on restore. */
    val assets: List<com.diniy.duit.data.local.entity.AssetEntity> = emptyList(),
    val assetValuations: List<com.diniy.duit.data.local.entity.AssetValuationEntity> = emptyList(),
    val automationInbox: List<com.diniy.duit.data.local.entity.AutomationInboxEntity> = emptyList(),
    val automationRules: List<com.diniy.duit.data.local.entity.AutomationRuleEntity> = emptyList(),
    /** Schema v16+. Older backups have none, so these default to empty on restore. */
    val bizSpaces: List<com.diniy.duit.data.local.entity.BizSpaceEntity> = emptyList(),
    val bizParties: List<com.diniy.duit.data.local.entity.BizPartyEntity> = emptyList(),
    val bizItems: List<com.diniy.duit.data.local.entity.BizItemEntity> = emptyList(),
    val bizDocuments: List<com.diniy.duit.data.local.entity.BizDocumentEntity> = emptyList(),
    val bizLines: List<com.diniy.duit.data.local.entity.BizLineEntity> = emptyList(),
    val bizEntries: List<com.diniy.duit.data.local.entity.BizEntryEntity> = emptyList(),
    val lifeItems: List<com.diniy.duit.data.local.entity.LifeItemEntity> = emptyList(),
    val lifeEntries: List<com.diniy.duit.data.local.entity.LifeEntryEntity> = emptyList(),
    /** Schema v17+. */
    val cards: List<com.diniy.duit.data.local.entity.CardEntity> = emptyList(),
    val cardEntries: List<com.diniy.duit.data.local.entity.CardEntryEntity> = emptyList(),
    /** Schema v18+. */
    val assetCashflows: List<com.diniy.duit.data.local.entity.AssetCashflowEntity> = emptyList(),
    // v19: stable sync ids and tombstones. Empty from older backups: restore then assigns fresh ids.
    val syncRecords: List<com.diniy.duit.data.local.entity.SyncRecordEntity> = emptyList()
)

@Dao
interface BackupDao {

    @Query("SELECT * FROM wallets ORDER BY id ASC")
    suspend fun getAllWallets(): List<WalletEntity>

    @Query("SELECT * FROM categories ORDER BY id ASC")
    suspend fun getAllCategories(): List<CategoryEntity>

    @Query("SELECT * FROM salary_cycles ORDER BY id ASC")
    suspend fun getAllSalaryCycles(): List<SalaryCycleEntity>

    @Query("SELECT * FROM commitments ORDER BY id ASC")
    suspend fun getAllCommitments(): List<CommitmentEntity>

    @Query("SELECT * FROM commission_sources ORDER BY id ASC")
    suspend fun getAllCommissionSources(): List<CommissionSourceEntity>

    @Query("SELECT * FROM commissions ORDER BY id ASC")
    suspend fun getAllCommissions(): List<CommissionEntity>

    @Query("SELECT * FROM commission_payments ORDER BY id ASC")
    suspend fun getAllCommissionPayments(): List<CommissionPaymentEntity>

    @Query("SELECT * FROM commission_rule_versions ORDER BY id ASC")
    suspend fun getAllCommissionRuleVersions(): List<CommissionRuleVersionEntity>

    @Query("SELECT * FROM daily_sales_records ORDER BY id ASC")
    suspend fun getAllDailySalesRecords(): List<DailySalesRecordEntity>

    @Query("SELECT * FROM savings_goals ORDER BY id ASC")
    suspend fun getAllSavingsGoals(): List<SavingsGoalEntity>

    @Query("SELECT * FROM savings_wallet_allocations ORDER BY id ASC")
    suspend fun getAllSavingsAllocations(): List<SavingsAllocationEntity>

    @Query("SELECT * FROM savings_movements ORDER BY id ASC")
    suspend fun getAllSavingsMovements(): List<SavingsMovementEntity>

    @Query("SELECT * FROM budgets ORDER BY id ASC")
    suspend fun getAllBudgets(): List<BudgetEntity>

    @Query("SELECT * FROM paylater_plans ORDER BY id ASC")
    suspend fun getAllPayLaterPlans(): List<PayLaterPlanEntity>

    @Query("SELECT * FROM debts ORDER BY id ASC")
    suspend fun getAllDebts(): List<DebtEntity>

    @Query("SELECT * FROM obligation_payments ORDER BY id ASC")
    suspend fun getAllObligationPayments(): List<ObligationPaymentEntity>

    @Query("SELECT * FROM transactions ORDER BY id ASC")
    suspend fun getAllTransactions(): List<TransactionEntity>

    @Query("SELECT * FROM notification_history ORDER BY id ASC")
    suspend fun getAllNotificationHistory(): List<NotificationHistoryEntity>

    @Query("SELECT * FROM money_reminders ORDER BY id ASC")
    suspend fun getAllMoneyReminders(): List<MoneyReminderEntity>

    @Query("SELECT * FROM savings_challenges ORDER BY id ASC")
    suspend fun getAllSavingsChallenges(): List<SavingsChallengeEntity>

    @Query("SELECT * FROM challenge_skipped_slots ORDER BY challengeId ASC, slotIndex ASC")
    suspend fun getAllChallengeSkippedSlots(): List<ChallengeSkippedSlotEntity>

    @Query("SELECT * FROM challenge_stickers ORDER BY id ASC")
    suspend fun getAllChallengeStickers(): List<ChallengeStickerEntity>

    @Query("SELECT * FROM receipts ORDER BY id ASC")
    suspend fun getAllReceipts(): List<ReceiptEntity>

    @Query("SELECT * FROM earned_milestones ORDER BY id ASC")
    suspend fun getAllEarnedMilestones(): List<EarnedMilestoneEntity>

    @Query("SELECT * FROM tax_relief_entries ORDER BY id ASC")
    suspend fun getAllTaxReliefEntries(): List<TaxReliefEntryEntity>

    @Query("SELECT * FROM assets ORDER BY id ASC")
    suspend fun getAllAssets(): List<com.diniy.duit.data.local.entity.AssetEntity>

    @Query("SELECT * FROM asset_valuations ORDER BY id ASC")
    suspend fun getAllAssetValuations(): List<com.diniy.duit.data.local.entity.AssetValuationEntity>

    @Query("SELECT * FROM automation_inbox ORDER BY id ASC")
    suspend fun getAllAutomationInbox(): List<com.diniy.duit.data.local.entity.AutomationInboxEntity>

    @Query("SELECT * FROM automation_rules ORDER BY id ASC")
    suspend fun getAllAutomationRules(): List<com.diniy.duit.data.local.entity.AutomationRuleEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAssets(items: List<com.diniy.duit.data.local.entity.AssetEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAssetValuations(items: List<com.diniy.duit.data.local.entity.AssetValuationEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAutomationInbox(items: List<com.diniy.duit.data.local.entity.AutomationInboxEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAutomationRules(items: List<com.diniy.duit.data.local.entity.AutomationRuleEntity>)

    @Query("DELETE FROM asset_valuations")
    suspend fun deleteAllAssetValuations()

    @Query("DELETE FROM assets")
    suspend fun deleteAllAssets()

    @Query("DELETE FROM automation_inbox")
    suspend fun deleteAllAutomationInbox()

    @Query("DELETE FROM automation_rules")
    suspend fun deleteAllAutomationRules()

    @Query("SELECT * FROM biz_spaces ORDER BY id ASC")
    suspend fun getAllBizSpaces(): List<com.diniy.duit.data.local.entity.BizSpaceEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertBizSpaces(items: List<com.diniy.duit.data.local.entity.BizSpaceEntity>)

    @Query("DELETE FROM biz_spaces")
    suspend fun deleteAllBizSpaces()

    @Query("SELECT * FROM biz_parties ORDER BY id ASC")
    suspend fun getAllBizParties(): List<com.diniy.duit.data.local.entity.BizPartyEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertBizParties(items: List<com.diniy.duit.data.local.entity.BizPartyEntity>)

    @Query("DELETE FROM biz_parties")
    suspend fun deleteAllBizParties()

    @Query("SELECT * FROM biz_items ORDER BY id ASC")
    suspend fun getAllBizItems(): List<com.diniy.duit.data.local.entity.BizItemEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertBizItems(items: List<com.diniy.duit.data.local.entity.BizItemEntity>)

    @Query("DELETE FROM biz_items")
    suspend fun deleteAllBizItems()

    @Query("SELECT * FROM biz_documents ORDER BY id ASC")
    suspend fun getAllBizDocuments(): List<com.diniy.duit.data.local.entity.BizDocumentEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertBizDocuments(items: List<com.diniy.duit.data.local.entity.BizDocumentEntity>)

    @Query("DELETE FROM biz_documents")
    suspend fun deleteAllBizDocuments()

    @Query("SELECT * FROM biz_lines ORDER BY id ASC")
    suspend fun getAllBizLines(): List<com.diniy.duit.data.local.entity.BizLineEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertBizLines(items: List<com.diniy.duit.data.local.entity.BizLineEntity>)

    @Query("DELETE FROM biz_lines")
    suspend fun deleteAllBizLines()

    @Query("SELECT * FROM biz_entries ORDER BY id ASC")
    suspend fun getAllBizEntries(): List<com.diniy.duit.data.local.entity.BizEntryEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertBizEntries(items: List<com.diniy.duit.data.local.entity.BizEntryEntity>)

    @Query("DELETE FROM biz_entries")
    suspend fun deleteAllBizEntries()

    @Query("SELECT * FROM life_items ORDER BY id ASC")
    suspend fun getAllLifeItems(): List<com.diniy.duit.data.local.entity.LifeItemEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertLifeItems(items: List<com.diniy.duit.data.local.entity.LifeItemEntity>)

    @Query("DELETE FROM life_items")
    suspend fun deleteAllLifeItems()

    @Query("SELECT * FROM life_entries ORDER BY id ASC")
    suspend fun getAllLifeEntries(): List<com.diniy.duit.data.local.entity.LifeEntryEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertLifeEntries(items: List<com.diniy.duit.data.local.entity.LifeEntryEntity>)

    @Query("DELETE FROM life_entries")
    suspend fun deleteAllLifeEntries()

    @Query("SELECT * FROM asset_cashflows ORDER BY id ASC") suspend fun getAllAssetCashflows(): List<com.diniy.duit.data.local.entity.AssetCashflowEntity>
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertAssetCashflows(items: List<com.diniy.duit.data.local.entity.AssetCashflowEntity>)
    @Query("SELECT * FROM sync_records ORDER BY tableName ASC, rowId ASC") suspend fun getAllSyncRecords(): List<com.diniy.duit.data.local.entity.SyncRecordEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertSyncRecords(items: List<com.diniy.duit.data.local.entity.SyncRecordEntity>)
    @Query("DELETE FROM sync_records") suspend fun deleteAllSyncRecords()
    @Query("DELETE FROM asset_cashflows") suspend fun deleteAllAssetCashflows()
    @Query("SELECT * FROM cards ORDER BY id ASC") suspend fun getAllCards(): List<com.diniy.duit.data.local.entity.CardEntity>
    @Query("SELECT * FROM card_entries ORDER BY id ASC") suspend fun getAllCardEntries(): List<com.diniy.duit.data.local.entity.CardEntryEntity>
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertCards(items: List<com.diniy.duit.data.local.entity.CardEntity>)
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertCardEntries(items: List<com.diniy.duit.data.local.entity.CardEntryEntity>)
    @Query("DELETE FROM cards") suspend fun deleteAllCards()
    @Query("DELETE FROM card_entries") suspend fun deleteAllCardEntries()

    @Transaction
    suspend fun exportFullSnapshot(): LedgerDatabaseSnapshot = LedgerDatabaseSnapshot(
        wallets = getAllWallets(),
        categories = getAllCategories(),
        salaryCycles = getAllSalaryCycles(),
        commitments = getAllCommitments(),
        commissionSources = getAllCommissionSources(),
        commissions = getAllCommissions(),
        commissionPayments = getAllCommissionPayments(),
        commissionRuleVersions = getAllCommissionRuleVersions(),
        dailySalesRecords = getAllDailySalesRecords(),
        savingsGoals = getAllSavingsGoals(),
        savingsAllocations = getAllSavingsAllocations(),
        savingsMovements = getAllSavingsMovements(),
        budgets = getAllBudgets(),
        payLaterPlans = getAllPayLaterPlans(),
        debts = getAllDebts(),
        obligationPayments = getAllObligationPayments(),
        transactions = getAllTransactions(),
        notificationHistory = getAllNotificationHistory(),
        moneyReminders = getAllMoneyReminders(),
        savingsChallenges = getAllSavingsChallenges(),
        challengeSkippedSlots = getAllChallengeSkippedSlots(),
        challengeStickers = getAllChallengeStickers(),
        receipts = getAllReceipts(),
        earnedMilestones = getAllEarnedMilestones(),
        taxReliefEntries = getAllTaxReliefEntries(),
        assets = getAllAssets(),
        assetValuations = getAllAssetValuations(),
        automationInbox = getAllAutomationInbox(),
        automationRules = getAllAutomationRules(),
        bizSpaces = getAllBizSpaces(),
        bizParties = getAllBizParties(),
        bizItems = getAllBizItems(),
        bizDocuments = getAllBizDocuments(),
        bizLines = getAllBizLines(),
        bizEntries = getAllBizEntries(),
        lifeItems = getAllLifeItems(),
        lifeEntries = getAllLifeEntries(),
        cards = getAllCards(),
        cardEntries = getAllCardEntries(),
        assetCashflows = getAllAssetCashflows(),
        syncRecords = getAllSyncRecords()
    )

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertWallets(items: List<WalletEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCategories(items: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSalaryCycles(items: List<SalaryCycleEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCommitments(items: List<CommitmentEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCommissionSources(items: List<CommissionSourceEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCommissions(items: List<CommissionEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCommissionPayments(items: List<CommissionPaymentEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCommissionRuleVersions(items: List<CommissionRuleVersionEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertDailySalesRecords(items: List<DailySalesRecordEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSavingsGoals(items: List<SavingsGoalEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSavingsAllocations(items: List<SavingsAllocationEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSavingsMovements(items: List<SavingsMovementEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertBudgets(items: List<BudgetEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPayLaterPlans(items: List<PayLaterPlanEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertDebts(items: List<DebtEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertObligationPayments(items: List<ObligationPaymentEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTransactions(items: List<TransactionEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertNotificationHistory(items: List<NotificationHistoryEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertMoneyReminders(items: List<MoneyReminderEntity>)

    @Query("DELETE FROM money_reminders")
    suspend fun deleteAllMoneyReminders()

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSavingsChallenges(items: List<SavingsChallengeEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertChallengeSkippedSlots(items: List<ChallengeSkippedSlotEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertChallengeStickers(items: List<ChallengeStickerEntity>)

    @Query("DELETE FROM challenge_skipped_slots")
    suspend fun deleteAllChallengeSkippedSlots()

    @Query("DELETE FROM savings_challenges")
    suspend fun deleteAllSavingsChallenges()

    @Query("DELETE FROM challenge_stickers")
    suspend fun deleteAllChallengeStickers()

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertReceipts(items: List<ReceiptEntity>)

    @Query("DELETE FROM receipts")
    suspend fun deleteAllReceipts()

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertEarnedMilestones(items: List<EarnedMilestoneEntity>)

    @Query("DELETE FROM earned_milestones")
    suspend fun deleteAllEarnedMilestones()

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTaxReliefEntries(items: List<TaxReliefEntryEntity>)

    @Query("DELETE FROM tax_relief_entries")
    suspend fun deleteAllTaxReliefEntries()

    @Query("DELETE FROM transactions")
    suspend fun deleteAllTransactions()

    @Query("DELETE FROM savings_wallet_allocations")
    suspend fun deleteAllSavingsAllocations()

    @Query("DELETE FROM savings_movements")
    suspend fun deleteAllSavingsMovements()

    @Query("DELETE FROM obligation_payments")
    suspend fun deleteAllObligationPayments()

    @Query("DELETE FROM budgets")
    suspend fun deleteAllBudgets()

    @Query("DELETE FROM commission_payments")
    suspend fun deleteAllCommissionPayments()

    @Query("DELETE FROM commission_rule_versions")
    suspend fun deleteAllCommissionRuleVersions()

    @Query("DELETE FROM commissions")
    suspend fun deleteAllCommissions()

    @Query("DELETE FROM daily_sales_records")
    suspend fun deleteAllDailySalesRecords()

    @Query("DELETE FROM commitments")
    suspend fun deleteAllCommitments()

    @Query("DELETE FROM paylater_plans")
    suspend fun deleteAllPayLaterPlans()

    @Query("DELETE FROM debts")
    suspend fun deleteAllDebts()

    @Query("DELETE FROM savings_goals")
    suspend fun deleteAllSavingsGoals()

    @Query("DELETE FROM salary_cycles")
    suspend fun deleteAllSalaryCycles()

    @Query("DELETE FROM commission_sources")
    suspend fun deleteAllCommissionSources()

    @Query("DELETE FROM categories")
    suspend fun deleteAllCategories()

    @Query("DELETE FROM notification_history")
    suspend fun deleteAllNotificationHistory()

    @Query("DELETE FROM wallets")
    suspend fun deleteAllWallets()

    @Transaction
    suspend fun deleteAllLedgerDataAtomically() {
        // Delete child/FK-referencing tables first to honor ForeignKey constraints.
        deleteAllTaxReliefEntries()
        deleteAllCardEntries()
        deleteAllCards()
        deleteAllLifeEntries()
        deleteAllLifeItems()
        deleteAllBizEntries()
        deleteAllBizLines()
        deleteAllBizDocuments()
        deleteAllBizItems()
        deleteAllBizParties()
        deleteAllBizSpaces()
        deleteAllAssetCashflows()
        deleteAllAssetValuations()
        deleteAllAssets()
        deleteAllAutomationInbox()
        deleteAllAutomationRules()
        deleteAllReceipts()
        deleteAllTransactions()
        deleteAllSavingsAllocations()
        deleteAllSavingsMovements()
        // Challenges reference goals, so they go before savings_goals.
        deleteAllChallengeSkippedSlots()
        deleteAllSavingsChallenges()
        deleteAllChallengeStickers()
        deleteAllObligationPayments()
        deleteAllBudgets()
        deleteAllCommissionPayments()
        deleteAllCommissionRuleVersions()
        deleteAllCommissions()
        deleteAllDailySalesRecords()
        deleteAllCommitments()
        deleteAllPayLaterPlans()
        deleteAllDebts()
        deleteAllSavingsGoals()
        deleteAllSalaryCycles()
        deleteAllCommissionSources()
        deleteAllCategories()
        deleteAllNotificationHistory()
        deleteAllMoneyReminders()
        deleteAllEarnedMilestones()
        deleteAllWallets()
        // The delete triggers just tombstoned every row; an emptied ledger has nothing left to identify.
        deleteAllSyncRecords()
    }

    @Transaction
    suspend fun replaceAllLedgerDataAtomically(snapshot: LedgerDatabaseSnapshot) {
        deleteAllLedgerDataAtomically()
        // Insert parent tables before child tables to satisfy foreign key constraints.
        insertWallets(snapshot.wallets)
        insertCategories(snapshot.categories)
        insertSalaryCycles(snapshot.salaryCycles)
        insertCommissionSources(snapshot.commissionSources)
        insertSavingsGoals(snapshot.savingsGoals)
        insertCommitments(snapshot.commitments)
        insertPayLaterPlans(snapshot.payLaterPlans)
        insertDebts(snapshot.debts)
        insertCommissions(snapshot.commissions)
        insertBudgets(snapshot.budgets)
        insertTransactions(snapshot.transactions)
        insertSavingsAllocations(snapshot.savingsAllocations)
        insertSavingsMovements(snapshot.savingsMovements)
        insertObligationPayments(snapshot.obligationPayments)
        insertCommissionPayments(snapshot.commissionPayments)
        insertCommissionRuleVersions(snapshot.commissionRuleVersions)
        insertDailySalesRecords(snapshot.dailySalesRecords)
        insertNotificationHistory(snapshot.notificationHistory)
        insertMoneyReminders(snapshot.moneyReminders)
        insertSavingsChallenges(snapshot.savingsChallenges)
        insertChallengeSkippedSlots(snapshot.challengeSkippedSlots)
        insertChallengeStickers(snapshot.challengeStickers)
        insertReceipts(snapshot.receipts)
        insertEarnedMilestones(snapshot.earnedMilestones)
        insertTaxReliefEntries(snapshot.taxReliefEntries)
        insertAssets(snapshot.assets)
        insertAssetValuations(snapshot.assetValuations)
        insertAutomationInbox(snapshot.automationInbox)
        insertAutomationRules(snapshot.automationRules)
        insertBizSpaces(snapshot.bizSpaces)
        insertBizParties(snapshot.bizParties)
        insertBizItems(snapshot.bizItems)
        insertBizDocuments(snapshot.bizDocuments)
        insertBizLines(snapshot.bizLines)
        insertBizEntries(snapshot.bizEntries)
        insertLifeItems(snapshot.lifeItems)
        insertLifeEntries(snapshot.lifeEntries)
        insertCards(snapshot.cards)
        insertCardEntries(snapshot.cardEntries)
        insertAssetCashflows(snapshot.assetCashflows)
        // Insert triggers gave every restored row a fresh id; a v19 backup brings back the original ids instead.
        // REPLACE on (tableName, rowId): rows the backup has no record for keep the id their trigger gave them.
        if (snapshot.syncRecords.isNotEmpty()) insertSyncRecords(snapshot.syncRecords)
    }
}
