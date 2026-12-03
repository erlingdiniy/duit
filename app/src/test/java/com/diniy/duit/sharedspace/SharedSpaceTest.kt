package com.diniy.duit.sharedspace

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.diniy.duit.data.local.DuitDatabase
import com.diniy.duit.data.repository.OfflineFirstFinanceRepository
import com.diniy.duit.domain.model.FinanceTransaction
import com.diniy.duit.domain.model.PrismaticAccentToken
import com.diniy.duit.domain.model.TransactionType
import com.diniy.duit.domain.model.Wallet
import com.diniy.duit.domain.model.WalletType
import java.security.KeyPair
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// Robolectric only for org.json.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class SharedSpaceTest {
    private val space = "sp1"
    private val now = 1_800_000_000_000L

    private class Device(val id: String, val name: String) {
        val keys: KeyPair = SpaceCrypto.newIdentity()
        val pub: ByteArray get() = keys.public.encoded
        val events = mutableListOf<SignedEvent>()
        fun add(type: String, fields: org.json.JSONObject.() -> Unit) { events += SignedEvent.create(keys.private, events.size + 1, type, 1L, fields) }
        fun join() = add("join") { put("name", name); put("pub", SpaceCrypto.enc(pub)) }
    }

    private val admin = Device("A", "Aina").apply { join() }
    private val k0 = SpaceCrypto.newSpaceKey()

    private fun log(d: Device, epoch: Int, key: ByteArray, memberId: String = d.id) =
        SpaceFiles.encodeLog(space, memberId, epoch, key, d.pub, d.events)

    private fun state(keyring: Map<Int, ByteArray>, vararg files: String) =
        SpaceReducer.reduce(space, admin.id, admin.pub, files.mapNotNull { SpaceFiles.decodeLog(space, it, keyring) })

    private fun pubHash(d: Device) = SpaceCrypto.enc(SpaceCrypto.sha256(d.pub))
    private fun approve(d: Device) = admin.add("approve") { put("member", d.id); put("pub", pubHash(d)) }
    private fun expense(d: Device, id: String, sen: Long, vararg split: String) =
        d.add("expense") { put("id", id); put("title", id); put("amount", sen); put("split", JSONArray(split.toList())); put("day", 1L) }

    @Test fun invitesCarryNoKey_qrAndShortCodeRoundTrip_tamperAndExpiry() {
        val inv = Invite(space, "Rumah", admin.id, admin.pub, now + Invite.VALID_MS, "n1")
        val signed = SignedInvite.create(inv, admin.keys.private)
        assertTrue(!signed.qrText().contains(SpaceCrypto.enc(k0)))
        assertEquals(inv, SignedInvite.fromQr(signed.qrText(), now).invite.copy(adminPublicKey = inv.adminPublicKey))
        val code = signed.shortCode
        assertEquals(12, code.length)
        // Typed loosely: lower case, dashes, O for 0 and I/L for 1 all work.
        val typed = ShortCode.pretty(code).lowercase().replace('0', 'o').replace('1', 'l')
        val other = SignedInvite.create(inv.copy(nonce = "n2"), admin.keys.private)
        assertEquals(inv.nonce, SignedInvite.fromFolder(typed, listOf(other.fileText(), signed.fileText()), now).invite.nonce)
        // Someone with folder access swaps in their own admin key: the code no longer matches.
        val evil = Device("A", "Aina")
        val forged = SignedInvite.create(inv.copy(adminPublicKey = evil.pub), evil.keys.private)
        assertTrue(runCatching { SignedInvite.fromFolder(code, listOf(forged.fileText()), now) }.exceptionOrNull() is InviteException)
        assertTrue(runCatching { SignedInvite.fromQr(signed.qrText(), now + Invite.VALID_MS + 1) }.exceptionOrNull()?.message!!.contains("expired"))
        assertTrue(runCatching { SignedInvite.fromQr(signed.qrText().dropLast(4) + "AAAA", now) }.exceptionOrNull() is InviteException)
    }

    @Test fun joinRequestIsForTheAdminOnly_andMustBeSignedByItsKey() {
        val bee = Device("B", "Badrul")
        val text = JoinRequests.encode(space, admin.keys.public, "B", "Badrul", bee.keys, "n1")
        val req = JoinRequests.decode(space, text, admin.keys.private)!!
        assertEquals("Badrul", req.name); assertTrue(req.publicKey.contentEquals(bee.pub)); assertEquals("n1", req.nonce)
        assertNull(JoinRequests.decode(space, text, Device("X", "x").keys.private))
        assertNull(JoinRequests.decode("otherSpace", text, admin.keys.private))
        assertEquals(SpaceCrypto.safetyCode(space, bee.pub), SpaceMember("B", req.name, req.publicKey, MemberStatus.PENDING, false).safetyCode(space))
    }

    @Test fun joinNeedsInPersonApproval_andForgeriesAreIgnored() {
        val bee = Device("B", "Badrul").apply { join() }
        var s = state(mapOf(0 to k0), log(admin, 0, k0), log(bee, 0, k0))
        assertEquals(MemberStatus.PENDING, s.members.first { it.id == "B" }.status)
        // Both phones show the same safety code for B's key.
        assertEquals(SpaceCrypto.safetyCode(space, bee.pub), s.members.first { it.id == "B" }.safetyCode(space))

        expense(bee, "x1", 5_000, "A", "B") // written while pending: must not count yet... but counts once approved
        approve(bee)
        s = state(mapOf(0 to k0), log(admin, 0, k0), log(bee, 0, k0))
        assertEquals(MemberStatus.APPROVED, s.members.first { it.id == "B" }.status)
        assertEquals(2_500L, s.balances["B"]); assertEquals(-2_500L, s.balances["A"])

        // Someone else with the invite pretends to be B: different key, so not the approved member.
        val mallory = Device("B", "Badrul").apply { join(); expense(this, "steal", 100_000, "A", "B") }
        s = state(mapOf(0 to k0), log(admin, 0, k0), log(bee, 0, k0), log(mallory, 0, k0))
        assertEquals(2_500L, s.balances["B"])
        // A file whose event was altered after signing is dropped.
        val tampered = Device("C", "Chong").apply { join() }
        tampered.events[0] = tampered.events[0].copy(body = tampered.events[0].body.replace("Chong", "Admin"))
        s = state(mapOf(0 to k0), log(admin, 0, k0), log(tampered, 0, k0))
        assertTrue(s.members.none { it.id == "C" }); assertTrue(s.warnings.isNotEmpty())
        // Admin impersonation: right id, wrong key.
        val fakeAdmin = Device("A", "Aina").apply { join(); approve(this) }
        assertTrue(state(mapOf(0 to k0), log(fakeAdmin, 0, k0)).members.isEmpty())
    }

    @Test fun keyGrant_revokeRotatesKey_andCutsOffLaterEntries() {
        val bee = Device("B", "Badrul").apply { join() }
        val cat = Device("C", "Chong").apply { join() }
        approve(bee); approve(cat)
        val adminPub = SpaceCrypto.publicKey(admin.pub)
        val grant = SpaceFiles.keyEntry(space, admin.keys.private, listOf(Triple("B", bee.keys.public, 0 to k0), Triple("C", cat.keys.public, 0 to k0)), now)
        val beeKeys = SpaceFiles.unwrapMyKeys(space, listOf(grant), adminPub, "B", bee.keys.private)
        assertTrue(beeKeys.getValue(0).contentEquals(k0))
        // Grants not signed by the admin are ignored.
        val forged = SpaceFiles.keyEntry(space, bee.keys.private, listOf(Triple("C", cat.keys.public, 9 to SpaceCrypto.newSpaceKey())), now)
        assertTrue(SpaceFiles.unwrapMyKeys(space, listOf(forged), adminPub, "C", cat.keys.private).isEmpty())

        expense(bee, "dinner", 3_000, "A", "B", "C")
        admin.add("revoke") { put("member", "B"); put("lastSeq", bee.events.size) }
        val k1 = SpaceCrypto.newSpaceKey()
        val rekey = SpaceFiles.keyEntry(space, admin.keys.private, listOf(Triple("A", admin.keys.public, 1 to k1), Triple("C", cat.keys.public, 1 to k1)), now)
        assertTrue(SpaceFiles.unwrapMyKeys(space, listOf(grant, rekey), adminPub, "B", bee.keys.private).keys == setOf(0))
        val catKeys = SpaceFiles.unwrapMyKeys(space, listOf(grant, rekey), adminPub, "C", cat.keys.private)
        assertEquals(setOf(0, 1), catKeys.keys)

        expense(bee, "after", 90_000, "A", "B", "C") // after revocation: ignored
        val files = arrayOf(log(admin, 1, k1), log(bee, 0, k0), log(cat, 0, k0))
        val s = state(catKeys, *files)
        assertEquals(MemberStatus.REVOKED, s.members.first { it.id == "B" }.status)
        assertEquals(listOf("B:dinner"), s.expenses.map { it.key })
        // B can no longer read the admin's re-encrypted file.
        assertNull(SpaceFiles.decodeLog(space, log(admin, 1, k1), beeKeys))
    }

    @Test fun balancesSumToZero_andSettleUpClearsThem() {
        val bee = Device("B", "Badrul").apply { join() }
        val cat = Device("C", "Chong").apply { join() }
        approve(bee); approve(cat)
        expense(admin, "groceries", 1_001, "A", "B", "C") // 334 + 334 + 333
        expense(bee, "petrol", 6_000, "B", "C")
        assertEquals(mapOf("A" to 334L, "B" to 334L, "C" to 333L), SpaceReducer.shares(1_001, listOf("C", "A", "B")))
        cat.add("settle") { put("id", "s1"); put("to", "B"); put("amount", 1_000L); put("day", 2L) }
        val s = state(mapOf(0 to k0), log(admin, 0, k0), log(bee, 0, k0), log(cat, 0, k0))
        assertEquals(0L, s.balances.values.sum())
        assertEquals(667L, s.balances["A"]); assertEquals(1_666L, s.balances["B"]); assertEquals(-2_333L, s.balances["C"])
        val after = HashMap(s.balances)
        s.suggested.forEach { after.merge(it.from, it.amountSen, Long::plus); after.merge(it.to, -it.amountSen, Long::plus) }
        assertTrue(after.values.all { it == 0L })
        // Deleting your own entry removes it; nobody can delete someone else's.
        bee.add("delete") { put("target", "petrol") }
        admin.add("delete") { put("target", "s1") }
        val s2 = state(mapOf(0 to k0), log(admin, 0, k0), log(bee, 0, k0), log(cat, 0, k0))
        assertEquals(listOf("A:groceries"), s2.expenses.map { it.key })
        assertEquals(1, s2.settlements.size)
    }

    private fun parsed(d: Device) = SpaceFiles.decodeLog(space, log(d, 0, k0), mapOf(0 to k0))!!

    @Test fun history_keepsSeenEntries_againstRollbackRewriteAndHalfSyncedCopies() {
        val bee = Device("B", "Badrul").apply { join() }
        expense(bee, "x1", 1_000, "A", "B")
        val v2 = parsed(bee)
        expense(bee, "x2", 2_000, "A", "B")
        val v3 = parsed(bee)
        // First sight, plus a stale duplicate copy (as a storage app may keep): the longest consistent one wins.
        var h = LogHistory.merge(emptyList(), listOf(v2, v3))
        assertEquals(3, h.kept.single().events.size); assertTrue(h.warnings.isEmpty())
        // Rolled back to an older file, or the file vanished mid-sync: entries already seen stay.
        h = LogHistory.merge(h.kept, listOf(v2)); assertEquals(3, h.kept.single().events.size); assertTrue(h.warnings.isEmpty())
        h = LogHistory.merge(h.kept, emptyList()); assertEquals(3, h.kept.single().events.size)
        // B quietly rewrites a shared entry (re-signs it with their own key): kept version wins, everyone is told.
        bee.events[1] = SignedEvent.create(bee.keys.private, 2, "expense", 1L) { put("id", "x1"); put("title", "x1"); put("amount", 99_000L); put("split", JSONArray(listOf("A", "B"))); put("day", 1L) }
        h = LogHistory.merge(h.kept, listOf(parsed(bee)))
        assertEquals(1_000L, h.kept.single().events[1].json.getLong("amount")); assertEquals(1, h.warnings.size)
        // Growth on top of the kept history is accepted; the cache survives a save/load.
        val good = Device("C", "Chong").apply { join() }
        h = LogHistory.merge(LogHistory.decode(LogHistory.encode(h.kept)), listOf(parsed(good)))
        expense(good, "y", 500, "A", "C")
        h = LogHistory.merge(h.kept, listOf(parsed(good)))
        assertEquals(2, h.kept.first { it.memberId == "C" }.events.size)
        // A file with a broken signature is passed on (so the reducer warns) but never cached.
        val bad = Device("D", "Dev").apply { join() }.also { it.events[0] = it.events[0].copy(body = it.events[0].body.replace("Dev", "Admin")) }
        h = LogHistory.merge(h.kept, listOf(parsed(bad)))
        assertTrue(h.kept.none { it.memberId == "D" }); assertEquals(1, h.invalid.size)
    }

    @Test fun replayedEntries_countOnce_andCantBeMovedToAnotherMembersFile() {
        val bee = Device("B", "Badrul").apply { join() }
        val cat = Device("C", "Chong").apply { join() }
        approve(bee); approve(cat)
        expense(bee, "same", 2_000, "A", "B")
        expense(bee, "same", 2_000, "A", "B") // same entry id written twice (retry after an interrupted save)
        var s = state(mapOf(0 to k0), log(admin, 0, k0), log(bee, 0, k0), log(cat, 0, k0))
        assertEquals(1, s.expenses.size); assertEquals(1_000L, s.balances["B"])
        // C copies B's signed entry into C's own file: signature doesn't match C's key, so C's whole file is ignored.
        cat.events += bee.events[1] // seq 2 fits C's file too
        s = state(mapOf(0 to k0), log(admin, 0, k0), log(bee, 0, k0), log(cat, 0, k0))
        assertTrue(s.members.none { it.id == "C" }); assertEquals(1, s.expenses.size)
    }

    @Test fun concurrentEntries_fromEveryMember_allCount_inAnyFileOrder() {
        val bee = Device("B", "Badrul").apply { join() }
        val cat = Device("C", "Chong").apply { join() }
        approve(bee); approve(cat)
        // Written "at the same time" on three phones: each phone only writes its own file, so nothing overwrites.
        expense(admin, "a", 9_000, "A", "B", "C"); expense(bee, "b", 4_500, "A", "B", "C"); expense(cat, "c", 3_000, "B", "C")
        val files = listOf(log(admin, 0, k0), log(bee, 0, k0), log(cat, 0, k0))
        val one = state(mapOf(0 to k0), *files.toTypedArray())
        val other = state(mapOf(0 to k0), *files.reversed().toTypedArray())
        assertEquals(3, one.expenses.size)
        assertEquals(one.balances, other.balances); assertEquals(one.suggested, other.suggested)
        assertEquals(mapOf("A" to 4_500L, "B" to -1_500L, "C" to -3_000L), one.balances)
    }

    @Test fun splitsAndSettleUp_exactInSen_forRandomLedgers() {
        assertEquals(mapOf("A" to 3_334L, "B" to 3_333L, "C" to 3_333L), SpaceReducer.shares(10_000, listOf("B", "C", "A")))
        val rnd = java.util.Random(12)
        repeat(200) {
            val ids = (0 until 2 + rnd.nextInt(5)).map { "m$it" }
            val bal = HashMap<String, Long>().apply { ids.forEach { put(it, 0L) } }
            repeat(1 + rnd.nextInt(10)) {
                val payer = ids[rnd.nextInt(ids.size)]; val split = ids.filter { rnd.nextBoolean() }.ifEmpty { listOf(payer) }
                val amount = 1L + rnd.nextInt(1_000_000)
                val shares = SpaceReducer.shares(amount, split)
                assertEquals(amount, shares.values.sum())
                bal.merge(payer, amount, Long::plus); shares.forEach { (m, v) -> bal.merge(m, -v, Long::plus) }
            }
            assertEquals(0L, bal.values.sum())
            val plan = SpaceReducer.settleUp(bal)
            assertTrue(plan.size <= ids.size - 1); assertTrue(plan.all { it.amountSen > 0 })
            plan.forEach { bal.merge(it.from, it.amountSen, Long::plus); bal.merge(it.to, -it.amountSen, Long::plus) }
            assertTrue(bal.values.all { it == 0L })
        }
    }

    @Test fun signedCheckpoints_protectHistory_forPhonesThatJoinLater() {
        val bee = Device("B", "Badrul").apply { join() }
        val cat = Device("C", "Chong").apply { join() }
        approve(bee); approve(cat)
        expense(bee, "dinner", 3_000, "A", "B")
        // Admin revokes B with a signed hash of B's history up to the cut-off.
        admin.add("revoke") { put("member", "B"); put("lastSeq", bee.events.size); put("h", SpaceFiles.historyHash(bee.events, bee.events.size)) }
        expense(cat, "petrol", 1_000, "A", "C")
        admin.add("checkpoint") { put("member", "C"); put("upTo", cat.events.size); put("h", SpaceFiles.historyHash(cat.events, cat.events.size)) }
        var s = state(mapOf(0 to k0), log(admin, 0, k0), log(bee, 0, k0), log(cat, 0, k0))
        assertEquals(setOf("B:dinner", "C:petrol"), s.expenses.map { it.key }.toSet()); assertTrue(s.warnings.isEmpty())

        // B, already removed, re-signs a rewritten "dinner" with their own key. A phone with no cache (a new member) still catches it.
        bee.events[1] = SignedEvent.create(bee.keys.private, 2, "expense", 1L) { put("id", "dinner"); put("title", "dinner"); put("amount", 900_000L); put("split", JSONArray(listOf("A", "B"))); put("day", 1L) }
        s = state(mapOf(0 to k0), log(admin, 0, k0), log(bee, 0, k0), log(cat, 0, k0))
        assertEquals(listOf("C:petrol"), s.expenses.map { it.key }); assertTrue(s.warnings.any { it.contains("Badrul") })
        assertEquals(0L, s.balances.values.sum())

        // C adds more after the checkpoint: accepted. An older copy of C's file: counted, with a warning.
        val older = SpaceFiles.encodeLog(space, "C", 0, k0, cat.pub, cat.events.take(1))
        expense(cat, "lunch", 500, "A", "C")
        s = state(mapOf(0 to k0), log(admin, 0, k0), log(cat, 0, k0))
        assertEquals(setOf("C:petrol", "C:lunch"), s.expenses.map { it.key }.toSet())
        s = state(mapOf(0 to k0), log(admin, 0, k0), older)
        assertTrue(s.warnings.any { it.contains("older copy") })
        // C rewrites an entry the admin already checkpointed: left out for everyone.
        cat.events[1] = SignedEvent.create(cat.keys.private, 2, "expense", 1L) { put("id", "petrol"); put("title", "petrol"); put("amount", 1L); put("split", JSONArray(listOf("A", "C"))); put("day", 1L) }
        s = state(mapOf(0 to k0), log(admin, 0, k0), log(cat, 0, k0))
        assertTrue(s.expenses.none { it.author == "C" }); assertTrue(s.warnings.any { it.contains("Chong") })
    }

    @Test fun shareForMatchesOddSenSplit_andPersonalWalletPostIsIdempotent() = runBlocking {
        val exp = SharedExpense(key = "A:e1", author = "A", title = "Dinner", amountSen = 1_233L, split = listOf("B", "A"), epochDay = 20_000L)
        assertEquals(617L, exp.shareFor("A"))
        assertEquals(616L, exp.shareFor("B"))
        assertEquals(0L, exp.shareFor("C"))

        val subId = personalShareSubmissionId(space, exp.key, "A")
        assertEquals("shared:sp1:A:e1:A", subId)

        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), DuitDatabase::class.java)
            .addCallback(DuitDatabase.SYNC_TRIGGERS_CALLBACK)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        try {
            val repo = OfflineFirstFinanceRepository(db)
            val walletId = repo.upsertWallet(
                Wallet(
                    id = 0L,
                    name = "MAE",
                    type = WalletType.BANK,
                    balanceSen = 5_000L,
                    isExcludedFromSafeToSpend = false,
                    accentToken = PrismaticAccentToken.AQUA,
                    createdAtEpochMs = 1L,
                    updatedAtEpochMs = 1L
                )
            )
            val tx = FinanceTransaction(
                id = 0L,
                walletId = walletId,
                targetWalletId = null,
                type = TransactionType.EXPENSE,
                amountSen = exp.shareFor("A"),
                category = "Other Expense",
                title = exp.title,
                note = "Shared space: Rumah",
                commitmentId = null,
                occurredAtEpochMs = 1_728_000_000_000L,
                createdAtEpochMs = 1_728_000_000_000L,
                submissionId = subId
            )
            val id1 = repo.recordTransaction(tx)
            val id2 = repo.recordTransaction(tx)
            assertEquals(id1, id2)
            assertEquals(1, repo.observeTransactions().first().size)
            assertEquals(5_000L - 617L, repo.observeWallets().first().single().balanceSen)
        } finally {
            db.close()
        }
    }
}
