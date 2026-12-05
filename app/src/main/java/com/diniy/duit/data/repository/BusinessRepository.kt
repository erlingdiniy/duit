package com.diniy.duit.data.repository

import androidx.room.withTransaction
import com.diniy.duit.data.local.DuitDatabase
import com.diniy.duit.data.local.entity.BizDocumentEntity
import com.diniy.duit.data.local.entity.BizEntryEntity
import com.diniy.duit.data.local.entity.BizItemEntity
import com.diniy.duit.data.local.entity.BizLineEntity
import com.diniy.duit.data.local.entity.BizPartyEntity
import com.diniy.duit.data.local.entity.BizSpaceEntity
import com.diniy.duit.data.local.entity.LifeEntryEntity
import com.diniy.duit.data.local.entity.LifeItemEntity
import com.diniy.duit.domain.business.BusinessAccounting
import com.diniy.duit.domain.business.DocKind
import com.diniy.duit.domain.business.DocStatus
import com.diniy.duit.domain.business.EntryKind

/** Business Spaces. Every write is scoped to one space; nothing here touches personal wallets or transactions. */
class BusinessRepository(private val database: DuitDatabase, private val clock: () -> Long = System::currentTimeMillis) {
    val dao = database.bizDao()

    suspend fun saveSpace(id: Long?, name: String, registrationNo: String, defaultTaxBps: Int): Long {
        val n = name.trim()
        require(n.length in 1..60) { "Name must be 1-60 characters" }
        require(defaultTaxBps in 0..10_000)
        val saved = dao.upsertSpace(BizSpaceEntity(id ?: 0L, n, registrationNo.trim().take(40), defaultTaxBps, false, clock()))
        return if (saved == -1L) id!! else saved
    }

    suspend fun archiveSpace(space: BizSpaceEntity) = dao.upsertSpace(space.copy(isArchived = true))

    suspend fun saveParty(spaceId: Long, id: Long?, kind: String, name: String, contact: String): Long {
        require(kind == "CUSTOMER" || kind == "SUPPLIER")
        require(name.isNotBlank())
        val saved = dao.upsertParty(BizPartyEntity(id ?: 0L, spaceId, kind, name.trim().take(80), contact.trim().take(120), ""))
        return if (saved == -1L) id!! else saved
    }

    suspend fun saveItem(spaceId: Long, id: Long?, name: String, costSen: Long, priceSen: Long, stockMilli: Long): Long {
        require(name.isNotBlank() && costSen >= 0 && priceSen >= 0)
        val saved = dao.upsertItem(BizItemEntity(id ?: 0L, spaceId, name.trim().take(80), costSen, priceSen, stockMilli, false))
        return if (saved == -1L) id!! else saved
    }

    /** Creates an invoice/quotation/bill/claim with the next number; invoices take stock out for item lines. */
    suspend fun createDocument(
        spaceId: Long, kind: String, partyId: Long?, issueEpochDay: Long, dueEpochDay: Long?,
        lines: List<BusinessAccounting.LineInput>, taxBps: Int, note: String
    ): Long = database.withTransaction {
        require(lines.isNotEmpty()) { "Add at least one line" }
        val t = BusinessAccounting.totals(lines, taxBps)
        val number = "${BusinessAccounting.prefix(kind)}-" + (dao.countDocuments(spaceId, kind) + 1).toString().padStart(4, '0')
        val id = dao.createDocument(
            BizDocumentEntity(0L, spaceId, kind, number, partyId, issueEpochDay, dueEpochDay, DocStatus.OPEN,
                t.subtotalSen, taxBps, t.taxSen, t.totalSen, 0L, note.trim().take(300), clock()),
            lines.mapIndexed { i, l -> BizLineEntity(0L, 0L, l.itemId, l.description.trim().take(120), l.quantityMilli, l.unitPriceSen, t.lineTotalsSen[i]) }
        )
        if (kind == DocKind.INVOICE) lines.forEach { l -> l.itemId?.let { dao.adjustStock(it, -l.quantityMilli) } }
        id
    }

    /** Money received for an invoice, or paid for a bill/claim. Over-payment is rejected. */
    suspend fun recordPayment(documentId: Long, amountSen: Long, epochDay: Long) = database.withTransaction {
        val doc = requireNotNull(dao.getDocument(documentId))
        require(doc.kind != DocKind.QUOTATION && doc.status != DocStatus.VOID) { "This document can't take payments" }
        val remaining = (doc.totalSen - doc.paidSen).coerceAtLeast(0L)
        require(amountSen > 0L && amountSen <= remaining) { "Amount is more than what is still owed" }
        dao.insertEntry(
            BizEntryEntity(0L, doc.spaceId, if (doc.kind == DocKind.INVOICE) EntryKind.RECEIPT else EntryKind.PAYMENT, doc.id,
                doc.kind, amountSen, 0L, epochDay, doc.number, clock())
        )
        val paid = doc.paidSen + amountSen
        dao.updateDocument(doc.copy(paidSen = paid, status = if (paid >= doc.totalSen) DocStatus.PAID else DocStatus.OPEN))
    }

    /** Voiding an unpaid invoice returns its stock. Paid documents can't be voided. */
    suspend fun voidDocument(documentId: Long) = database.withTransaction {
        val doc = requireNotNull(dao.getDocument(documentId))
        require(doc.paidSen == 0L) { "Paid documents can't be voided" }
        if (doc.kind == DocKind.INVOICE && doc.status != DocStatus.VOID) {
            dao.linesFor(doc.id).forEach { l -> l.itemId?.let { dao.adjustStock(it, l.quantityMilli) } }
        }
        dao.updateDocument(doc.copy(status = DocStatus.VOID))
    }

    /** Turns an accepted quotation into a new invoice with the same lines. */
    suspend fun convertQuotation(documentId: Long, issueEpochDay: Long, dueEpochDay: Long?): Long = database.withTransaction {
        val q = requireNotNull(dao.getDocument(documentId))
        require(q.kind == DocKind.QUOTATION && q.status == DocStatus.OPEN)
        val lines = dao.linesFor(q.id).map { BusinessAccounting.LineInput(it.description, it.quantityMilli, it.unitPriceSen, it.itemId) }
        val inv = createDocument(q.spaceId, DocKind.INVOICE, q.partyId, issueEpochDay, dueEpochDay, lines, q.taxBps, "From ${q.number}")
        dao.updateDocument(q.copy(status = DocStatus.ACCEPTED))
        inv
    }

    /** Walk-in cash sale. With an item, stock goes down and its cost is kept for an exact margin. */
    suspend fun cashSale(spaceId: Long, itemId: Long?, quantityMilli: Long, amountSen: Long, epochDay: Long, note: String) = database.withTransaction {
        require(amountSen > 0 && quantityMilli > 0)
        val cost = itemId?.let { dao.getItem(it) }?.let { BusinessAccounting.lineTotal(quantityMilli, it.costSen) } ?: 0L
        itemId?.let { dao.adjustStock(it, -quantityMilli) }
        dao.insertEntry(BizEntryEntity(0L, spaceId, EntryKind.CASH_SALE, null, "Sales", amountSen, cost, epochDay, note.take(120), clock()))
    }

    suspend fun cashExpense(spaceId: Long, category: String, amountSen: Long, epochDay: Long, note: String) {
        require(amountSen > 0)
        dao.insertEntry(BizEntryEntity(0L, spaceId, EntryKind.CASH_EXPENSE, null, category.ifBlank { "Expense" }.take(40), amountSen, 0L, epochDay, note.take(120), clock()))
    }

    /** Cost of goods for one invoice from its stock lines (current item cost). */
    suspend fun invoiceCost(doc: BizDocumentEntity): Long =
        dao.linesFor(doc.id).sumOf { l -> l.itemId?.let { dao.getItem(it) }?.let { BusinessAccounting.lineTotal(l.quantityMilli, it.costSen) } ?: 0L }
}

/** Life & Family: wishlist, journal, event budgets, group expenses and no-spend challenges (all local). */
class LifeRepository(private val database: DuitDatabase, private val clock: () -> Long = System::currentTimeMillis) {
    val dao = database.lifeDao()

    suspend fun saveItem(item: LifeItemEntity): Long {
        require(item.title.isNotBlank() && item.title.length <= 80)
        require(item.amountSen == null || item.amountSen >= 0)
        val saved = dao.upsertItem(item.copy(createdAtEpochMs = if (item.id == 0L) clock() else item.createdAtEpochMs))
        return if (saved == -1L) item.id else saved
    }

    suspend fun addEntry(itemId: Long, amountSen: Long, person: String, note: String, epochDay: Long): Long {
        require(amountSen >= 0)
        requireNotNull(dao.getItem(itemId))
        return dao.insertEntry(LifeEntryEntity(0L, itemId, amountSen, person.trim().take(40), note.trim().take(200), epochDay))
    }
}
