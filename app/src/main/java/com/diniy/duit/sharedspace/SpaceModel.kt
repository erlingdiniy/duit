package com.diniy.duit.sharedspace

import java.security.PrivateKey
import java.security.PublicKey
import org.json.JSONArray
import org.json.JSONObject

class InviteException(message: String) : IllegalArgumentException(message)

/** What the admin's phone shows as a QR (or a code) in person. Carries a secret: never send it through chat. */
data class Invite(
    val spaceId: String,
    val spaceName: String,
    val epoch: Int,
    val key: ByteArray,
    val adminId: String,
    val adminPublicKey: ByteArray,
    val expiresAtMs: Long
) {
    companion object {
        private const val PREFIX = "DUITSPACE1."
        const val VALID_MS = 24L * 60 * 60 * 1000

        fun decode(text: String, nowMs: Long): Invite {
            val t = text.trim().replace(Regex("\\s"), "")
            if (!t.startsWith(PREFIX)) throw InviteException("This isn't a duit. Shared Finance invite.")
            val parts = t.removePrefix(PREFIX).split('.')
            if (parts.size != 2) throw InviteException("The invite code is incomplete.")
            val json = runCatching { String(SpaceCrypto.dec(parts[0]), Charsets.UTF_8) }.getOrNull() ?: throw InviteException("The invite code is damaged.")
            if (SpaceCrypto.enc(SpaceCrypto.sha256(json.toByteArray()).copyOf(6)) != parts[1]) throw InviteException("The invite code has a typo or is damaged.")
            val o = JSONObject(json)
            val inv = Invite(o.getString("s"), o.getString("n"), o.getInt("e"), SpaceCrypto.dec(o.getString("k")), o.getString("a"),
                SpaceCrypto.dec(o.getString("p")), o.getLong("x"))
            if (inv.key.size != 32) throw InviteException("The invite code is damaged.")
            if (nowMs > inv.expiresAtMs) throw InviteException("This invite has expired. Ask for a new one.")
            return inv
        }
    }

    fun encode(): String {
        val json = JSONObject().put("s", spaceId).put("n", spaceName).put("e", epoch).put("k", SpaceCrypto.enc(key)).put("a", adminId)
            .put("p", SpaceCrypto.enc(adminPublicKey)).put("x", expiresAtMs).toString()
        return PREFIX + SpaceCrypto.enc(json.toByteArray()) + "." + SpaceCrypto.enc(SpaceCrypto.sha256(json.toByteArray()).copyOf(6))
    }
}

/** One signed entry in a member's own log. [body] is signed exactly as stored, so no canonical form is needed. */
data class SignedEvent(val body: String, val sig: String) {
    val json: JSONObject get() = JSONObject(body)
    fun toJson(): JSONObject = JSONObject().put("b", body).put("s", sig)

    companion object {
        fun create(key: PrivateKey, seq: Int, type: String, nowMs: Long, fields: JSONObject.() -> Unit): SignedEvent {
            val body = JSONObject().put("seq", seq).put("t", type).put("ts", nowMs).apply(fields).toString()
            return SignedEvent(body, SpaceCrypto.sign(key, body))
        }
    }
}

/**
 * File formats in the shared folder:
 * - `duit-space-<space>-<member>.log`: that member's events, AES-GCM sealed with the space key of one epoch. Only its
 *   owner writes it, so members never overwrite each other.
 * - `duit-space-<space>-keys.json`: admin-signed key grants and rotations, each key wrapped for one member's public key.
 */
object SpaceFiles {
    fun logName(spaceId: String, memberId: String) = "duit-space-$spaceId-$memberId.log"
    fun keysName(spaceId: String) = "duit-space-$spaceId-keys.json"
    fun isSpaceFile(spaceId: String, name: String) = name.startsWith("duit-space-$spaceId-")

    private fun aad(spaceId: String, memberId: String, epoch: Int) = "duit-space|$spaceId|$memberId|$epoch"
    private fun wrapContext(spaceId: String, epoch: Int, memberId: String) = "duit-space-key|$spaceId|$epoch|$memberId"

    fun encodeLog(spaceId: String, memberId: String, epoch: Int, key: ByteArray, publicKey: ByteArray, events: List<SignedEvent>): String {
        val inner = JSONObject().put("pub", SpaceCrypto.enc(publicKey)).put("events", JSONArray().apply { events.forEach { put(it.toJson()) } }).toString()
        return JSONObject().put("v", 1).put("space", spaceId).put("member", memberId).put("epoch", epoch)
            .put("data", SpaceCrypto.enc(SpaceCrypto.seal(key, inner.toByteArray(), aad(spaceId, memberId, epoch)))).toString()
    }

    class Log(val memberId: String, val publicKey: ByteArray, val events: List<SignedEvent>)

    /** null when this device has no key for the file's epoch (e.g. after it was revoked). Throws on tampering. */
    fun decodeLog(spaceId: String, text: String, keyring: Map<Int, ByteArray>): Log? {
        val o = JSONObject(text)
        require(o.getInt("v") == 1 && o.getString("space") == spaceId) { "Not this space" }
        val member = o.getString("member"); val epoch = o.getInt("epoch")
        val key = keyring[epoch] ?: return null
        val inner = JSONObject(String(SpaceCrypto.open(key, SpaceCrypto.dec(o.getString("data")), aad(spaceId, member, epoch)), Charsets.UTF_8))
        val events = inner.getJSONArray("events").let { a -> (0 until a.length()).map { a.getJSONObject(it).let { e -> SignedEvent(e.getString("b"), e.getString("s")) } } }
        return Log(member, SpaceCrypto.dec(inner.getString("pub")), events)
    }

    /** A keys-file entry wrapping each (member, epoch) key; signed by the admin. */
    fun keyEntry(spaceId: String, admin: PrivateKey, grants: List<Triple<String, PublicKey, Pair<Int, ByteArray>>>, nowMs: Long): SignedEvent {
        val wraps = JSONArray()
        grants.forEach { (member, pub, ek) ->
            val (eph, ct) = SpaceCrypto.wrapFor(pub, ek.second, wrapContext(spaceId, ek.first, member))
            wraps.put(JSONObject().put("m", member).put("e", ek.first).put("eph", eph).put("ct", ct))
        }
        val body = JSONObject().put("t", "keys").put("ts", nowMs).put("w", wraps).toString()
        return SignedEvent(body, SpaceCrypto.sign(admin, body))
    }

    fun encodeKeys(spaceId: String, entries: List<SignedEvent>): String =
        JSONObject().put("v", 1).put("space", spaceId).put("entries", JSONArray().apply { entries.forEach { put(it.toJson()) } }).toString()

    fun decodeKeyEntries(spaceId: String, text: String): List<SignedEvent> {
        val o = JSONObject(text)
        require(o.getInt("v") == 1 && o.getString("space") == spaceId) { "Not this space" }
        return o.getJSONArray("entries").let { a -> (0 until a.length()).map { a.getJSONObject(it).let { e -> SignedEvent(e.getString("b"), e.getString("s")) } } }
    }

    /** Every space key granted to [me], from admin-signed entries only. */
    fun unwrapMyKeys(spaceId: String, entries: List<SignedEvent>, adminPublic: PublicKey, me: String, mine: PrivateKey): Map<Int, ByteArray> {
        val out = HashMap<Int, ByteArray>()
        entries.filter { SpaceCrypto.verify(adminPublic, it.body, it.sig) }.forEach { e ->
            val w = e.json.getJSONArray("w")
            for (i in 0 until w.length()) {
                val x = w.getJSONObject(i)
                if (x.getString("m") != me) continue
                val epoch = x.getInt("e")
                runCatching { SpaceCrypto.unwrap(mine, x.getString("eph"), x.getString("ct"), wrapContext(spaceId, epoch, me)) }.getOrNull()?.let { out[epoch] = it }
            }
        }
        return out
    }
}

enum class MemberStatus { PENDING, APPROVED, REVOKED }

data class SpaceMember(val id: String, val name: String, val publicKey: ByteArray, val status: MemberStatus, val isAdmin: Boolean) {
    fun safetyCode(spaceId: String) = SpaceCrypto.safetyCode(spaceId, publicKey)
}

data class SharedExpense(val key: String, val author: String, val title: String, val amountSen: Long, val split: List<String>, val epochDay: Long)
data class Settlement(val key: String, val from: String, val to: String, val amountSen: Long, val epochDay: Long)
data class Transfer(val from: String, val to: String, val amountSen: Long)

data class SpaceState(
    val members: List<SpaceMember>,
    val expenses: List<SharedExpense>,
    val settlements: List<Settlement>,
    /** Positive = others owe this member. Sums to zero. */
    val balances: Map<String, Long>,
    val suggested: List<Transfer>,
    val warnings: List<String>,
    /** Member files sealed with a key this phone doesn't have (it was left out of a key change). */
    val lockedFiles: Int = 0
) {
    fun name(id: String) = members.firstOrNull { it.id == id }?.name ?: "Former member"
}

/**
 * Builds the shared state from every member's log. Trust comes from the admin key in the invite (seen in person):
 * a member counts only after the admin approved that exact public key; every event must carry its author's valid
 * signature; a revoked member's events after the revocation point are ignored.
 */
object SpaceReducer {
    private const val MAX_SEN = 1_000_000_000_000L

    fun reduce(spaceId: String, adminId: String, adminPublicKey: ByteArray, logs: List<SpaceFiles.Log>): SpaceState {
        val warnings = mutableListOf<String>()
        val adminPub = SpaceCrypto.publicKey(adminPublicKey)
        fun pubHash(k: ByteArray) = SpaceCrypto.enc(SpaceCrypto.sha256(k))

        // Keep only self-consistent logs: signed by their own key, seq 1..n, first event is the join with that key.
        val valid = logs.mapNotNull { log ->
            val pub = runCatching { SpaceCrypto.publicKey(log.publicKey) }.getOrNull() ?: return@mapNotNull null
            val ok = log.events.withIndex().all { (i, e) -> SpaceCrypto.verify(pub, e.body, e.sig) && e.json.optInt("seq") == i + 1 } &&
                log.events.firstOrNull()?.json?.let { it.optString("t") == "join" && it.optString("pub") == SpaceCrypto.enc(log.publicKey) } == true
            if (!ok) { warnings += "Ignored a file that wasn't signed correctly."; null } else log
        }
        val adminLog = valid.firstOrNull { it.memberId == adminId && it.publicKey.contentEquals(adminPublicKey) }
        if (adminLog == null) warnings += "The admin's file isn't in the folder yet."

        val approved = HashMap<String, String>() // member -> pub hash
        val revokedAt = HashMap<String, Int>()
        adminLog?.events?.forEach { e ->
            val j = e.json
            when (j.optString("t")) {
                "approve" -> approved[j.getString("member")] = j.getString("pub")
                "revoke" -> revokedAt[j.getString("member")] = j.getInt("lastSeq")
            }
        }

        val members = mutableListOf<SpaceMember>()
        val counted = mutableListOf<Pair<SpaceFiles.Log, Int>>() // log, last accepted seq
        adminLog?.let {
            members += SpaceMember(adminId, it.events.first().json.optString("name", "Admin"), adminPublicKey, MemberStatus.APPROVED, true)
            counted += it to Int.MAX_VALUE
        }
        valid.filter { it.memberId != adminId }.groupBy { it.memberId }.forEach { (id, copies) ->
            val log = copies.firstOrNull { approved[id] == pubHash(it.publicKey) } ?: copies.first()
            val name = log.events.first().json.optString("name", "Member").take(40)
            val status = when {
                approved[id] != pubHash(log.publicKey) -> MemberStatus.PENDING
                id in revokedAt -> MemberStatus.REVOKED
                else -> MemberStatus.APPROVED
            }
            members += SpaceMember(id, name, log.publicKey, status, false)
            if (status != MemberStatus.PENDING) counted += log to (revokedAt[id] ?: Int.MAX_VALUE)
        }
        val known = members.filter { it.status != MemberStatus.PENDING }.map { it.id }.toSet()

        val expenses = LinkedHashMap<String, SharedExpense>()
        val settlements = LinkedHashMap<String, Settlement>()
        counted.forEach { (log, lastSeq) ->
            log.events.drop(1).forEach { e ->
                val j = e.json
                if (j.getInt("seq") > lastSeq) return@forEach
                val key = log.memberId + ":" + j.optString("id")
                when (j.optString("t")) {
                    "expense" -> {
                        val amount = j.optLong("amount"); val split = j.optJSONArray("split")?.let { a -> (0 until a.length()).map(a::getString) }.orEmpty().distinct()
                        if (amount in 1..MAX_SEN && split.isNotEmpty() && split.all { it in known })
                            expenses[key] = SharedExpense(key, log.memberId, j.optString("title").take(60), amount, split, j.optLong("day"))
                    }
                    "settle" -> {
                        val amount = j.optLong("amount"); val to = j.optString("to")
                        if (amount in 1..MAX_SEN && to in known && to != log.memberId)
                            settlements[key] = Settlement(key, log.memberId, to, amount, j.optLong("day"))
                    }
                    "delete" -> { expenses.remove(log.memberId + ":" + j.optString("target")); settlements.remove(log.memberId + ":" + j.optString("target")) }
                }
            }
        }

        val balances = HashMap<String, Long>().apply { members.forEach { put(it.id, 0L) } }
        expenses.values.forEach { x ->
            balances.merge(x.author, x.amountSen, Long::plus)
            shares(x.amountSen, x.split).forEach { (m, s) -> balances.merge(m, -s, Long::plus) }
        }
        settlements.values.forEach { s -> balances.merge(s.from, s.amountSen, Long::plus); balances.merge(s.to, -s.amountSen, Long::plus) }
        return SpaceState(members, expenses.values.toList(), settlements.values.toList(), balances, settleUp(balances), warnings)
    }

    /** Equal split in sen; the leftover sen go one each to the members first in id order, so every phone agrees. */
    fun shares(amountSen: Long, split: List<String>): Map<String, Long> {
        val sorted = split.sorted(); val base = amountSen / sorted.size; val extra = (amountSen % sorted.size).toInt()
        return sorted.withIndex().associate { (i, m) -> m to base + if (i < extra) 1 else 0 }
    }

    /** Fewest-steps greedy plan: the biggest debtor pays the biggest creditor until everyone is square. */
    fun settleUp(balances: Map<String, Long>): List<Transfer> {
        val credit = balances.filterValues { it > 0 }.map { it.key to it.value }.sortedWith(compareBy({ -it.second }, { it.first })).toMutableList()
        val debt = balances.filterValues { it < 0 }.map { it.key to -it.value }.sortedWith(compareBy({ -it.second }, { it.first })).toMutableList()
        val out = mutableListOf<Transfer>()
        var i = 0; var j = 0
        while (i < debt.size && j < credit.size) {
            val pay = minOf(debt[i].second, credit[j].second)
            out += Transfer(debt[i].first, credit[j].first, pay)
            debt[i] = debt[i].first to debt[i].second - pay; credit[j] = credit[j].first to credit[j].second - pay
            if (debt[i].second == 0L) i++
            if (credit[j].second == 0L) j++
        }
        return out
    }
}
