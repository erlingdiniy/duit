package com.diniy.duit.cards

import com.diniy.duit.data.local.entity.CardEntity
import com.diniy.duit.domain.cards.CardKind
import com.diniy.duit.feature.cards.orderCards
import com.diniy.duit.feature.cards.shiftCardOrder
import org.junit.Assert.assertEquals
import org.junit.Test

class BankCardCarouselTest {

    private fun card(id: Long, archived: Boolean = false) = CardEntity(
        id = id,
        name = "Card $id",
        kind = CardKind.CREDIT,
        bank = "Maybank",
        network = "VISA",
        last4 = "100$id".takeLast(4),
        expiryMonth = 12,
        expiryYear = 2029,
        colorArgb = 0xFF202022,
        walletId = null,
        linkedDebtId = null,
        creditLimitSen = 500_000L,
        statementDay = 15,
        dueDays = 20,
        minPaymentBps = 500,
        minPaymentFloorSen = 5_000L,
        monthlyLimitSen = null,
        cashbackBps = 0,
        isArchived = archived,
        createdAtEpochMs = 1L
    )

    @Test
    fun orderCards_prioritizesDefaultAndArchivedStayExcluded() {
        val cards = listOf(card(1L), card(2L), card(3L, archived = true), card(4L))
        val ordered = orderCards(cards = cards, cardOrderIds = emptyList(), defaultCardId = 4L)
        assertEquals(listOf(4L, 1L, 2L), ordered.map { it.id })
    }

    @Test
    fun orderCards_respectsCustomOrderAndAppendsNewCards() {
        val cards = listOf(card(1L), card(2L), card(4L))
        val ordered = orderCards(cards = cards, cardOrderIds = listOf(2L, 1L, 99L), defaultCardId = 4L)
        assertEquals(listOf(2L, 1L, 4L), ordered.map { it.id })
    }

    @Test
    fun shiftCardOrder_movesCardLeftOrRightSafely() {
        val ordered = listOf(card(10L), card(20L), card(30L))
        assertEquals(listOf(20L, 10L, 30L), shiftCardOrder(ordered, 20L, -1))
        assertEquals(listOf(10L, 30L, 20L), shiftCardOrder(ordered, 20L, +1))
        assertEquals(listOf(10L, 20L, 30L), shiftCardOrder(ordered, 10L, -1))
        assertEquals(listOf(10L, 20L, 30L), shiftCardOrder(ordered, 30L, +1))
    }
}
