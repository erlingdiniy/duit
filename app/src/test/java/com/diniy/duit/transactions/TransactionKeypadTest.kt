package com.diniy.duit.transactions

import com.diniy.duit.domain.model.AppSettingsSnapshot
import com.diniy.duit.domain.model.Category
import com.diniy.duit.domain.model.PrismaticAccentToken
import com.diniy.duit.domain.model.TransactionType
import com.diniy.duit.domain.model.Wallet
import com.diniy.duit.domain.model.WalletType
import com.diniy.duit.feature.transactions.applyTransactionKeypadKey
import com.diniy.duit.feature.transactions.resolveInitialTransactionCategoryId
import com.diniy.duit.feature.transactions.resolveInitialTransactionWalletId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TransactionKeypadTest {

    @Test
    fun keypadInput_handlesDigitsLeadingZerosDecimalsAndBackspaceSafely() {
        var value = ""
        value = applyTransactionKeypadKey(value, "1")
        value = applyTransactionKeypadKey(value, "2")
        value = applyTransactionKeypadKey(value, ".")
        value = applyTransactionKeypadKey(value, "5")
        value = applyTransactionKeypadKey(value, "9")
        value = applyTransactionKeypadKey(value, "8") // capped at 2 decimals
        assertEquals("12.59", value)

        value = applyTransactionKeypadKey(value, ".") // second dot ignored
        assertEquals("12.59", value)

        value = applyTransactionKeypadKey(value, "BACKSPACE")
        assertEquals("12.5", value)

        value = applyTransactionKeypadKey(value, "CLEAR")
        assertEquals("", value)

        value = applyTransactionKeypadKey("", ".")
        assertEquals("0.", value)

        value = applyTransactionKeypadKey("0", "0")
        assertEquals("0", value)
        value = applyTransactionKeypadKey("0", "7")
        assertEquals("7", value)
    }

    @Test
    fun transactionDefaults_resolveLastUsedPerTypeBeforeFallback() {
        val wCash = Wallet(1L, "Cash", WalletType.CASH, 10_000L, false, PrismaticAccentToken.AQUA, 1L, 1L)
        val wBank = Wallet(2L, "Maybank", WalletType.BANK, 50_000L, false, PrismaticAccentToken.SKY_BLUE, 1L, 1L)
        val wVault = Wallet(3L, "Vault", WalletType.SAVINGS, 80_000L, true, PrismaticAccentToken.PEACH, 1L, 1L)
        val wallets = listOf(wVault, wCash, wBank)

        val settings = AppSettingsSnapshot(
            defaultWalletId = 1L,
            lastUsedExpenseWalletId = 2L,
            lastUsedIncomeWalletId = 3L,
            lastUsedExpenseCategoryId = 12L,
            lastUsedIncomeCategoryId = 22L
        )

        assertEquals(2L, resolveInitialTransactionWalletId(TransactionType.EXPENSE, wallets, null, 1L, settings))
        assertEquals(3L, resolveInitialTransactionWalletId(TransactionType.INCOME, wallets, null, 1L, settings))
        assertEquals(1L, resolveInitialTransactionWalletId(TransactionType.TRANSFER, wallets, null, 1L, settings))

        val cats = listOf(
            Category(11L, "Food", TransactionType.EXPENSE, "food", PrismaticAccentToken.AQUA, isDefault = true, sortOrder = 0),
            Category(12L, "Transport", TransactionType.EXPENSE, "car", PrismaticAccentToken.SKY_BLUE, isDefault = true, sortOrder = 1),
            Category(21L, "Salary", TransactionType.INCOME, "work", PrismaticAccentToken.AQUA, isDefault = true, sortOrder = 0),
            Category(22L, "Bonus", TransactionType.INCOME, "gift", PrismaticAccentToken.PEACH, isDefault = true, sortOrder = 1)
        )
        assertEquals(12L, resolveInitialTransactionCategoryId(TransactionType.EXPENSE, cats, null, settings))
        assertEquals(22L, resolveInitialTransactionCategoryId(TransactionType.INCOME, cats, null, settings))
        assertNull(resolveInitialTransactionCategoryId(TransactionType.TRANSFER, cats, null, settings))
    }
}
