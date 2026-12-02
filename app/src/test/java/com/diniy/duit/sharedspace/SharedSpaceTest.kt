package com.diniy.duit.sharedspace

import java.security.KeyPair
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
}
