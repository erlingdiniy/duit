package com.diniy.duit.qa

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.diniy.duit.DuitApplication
import com.diniy.duit.domain.model.FinanceTransaction
import com.diniy.duit.domain.model.PrismaticAccentToken
import com.diniy.duit.domain.model.TransactionType
import com.diniy.duit.domain.model.Wallet
import com.diniy.duit.domain.model.WalletType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * QA-only seeder for an ISOLATED emulator debug install (never run against a real phone).
 * Run explicitly: `adb -s <emulator> shell am instrument -w -e class com.diniy.duit.qa.HighVolumeSeedTest
 * com.diniy.duit.test/androidx.test.runner.AndroidJUnitRunner`. Skipped unless `-e qaSeed true` is passed.
 * Writes 2,000 transactions across 3 wallets and checks the ledger totals stay exact (Long sen).
 */
@RunWith(AndroidJUnit4::class)
class HighVolumeSeedTest {
    @Test
    fun seedTwoThousandTransactions_andTotalsStayExact() = runBlocking {
        assumeTrue(InstrumentationRegistry.getArguments().getString("qaSeed") == "true")
        val container = (InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as DuitApplication).container
        val now = System.currentTimeMillis()
        val walletIds = (1..3).map { i ->
            container.walletRepository.upsertWallet(
                Wallet(
                    id = 0L, name = "QA Wallet $i", type = WalletType.BANK, balanceSen = 1_000_000_00L,
                    isExcludedFromSafeToSpend = false, accentToken = PrismaticAccentToken.entries[i % PrismaticAccentToken.entries.size],
                    createdAtEpochMs = now, updatedAtEpochMs = now, isIncludedInTotalBalance = true, isArchived = false
                )
            )
        }
        val before = container.walletRepository.observeWallets().first().sumOf { it.balanceSen }
        var expectedDelta = 0L
        val day = 86_400_000L
        repeat(2_000) { n ->
            val income = n % 7 == 0
            val amount = 101L + (n * 37L % 9_000L) // 1.01 .. 91.00 MYR, odd sen on purpose
            container.transactionRepository.recordTransaction(
                FinanceTransaction(
                    id = 0L, walletId = walletIds[n % 3], targetWalletId = null,
                    type = if (income) TransactionType.INCOME else TransactionType.EXPENSE,
                    amountSen = amount, category = if (income) "Salary" else "Food & Dining",
                    title = "QA ${n + 1}", note = "", commitmentId = null,
                    occurredAtEpochMs = now - (n % 120) * day, createdAtEpochMs = now
                )
            )
            expectedDelta += if (income) amount else -amount
        }
        val after = container.walletRepository.observeWallets().first().sumOf { it.balanceSen }
        assertEquals(before + expectedDelta, after)
    }
}
