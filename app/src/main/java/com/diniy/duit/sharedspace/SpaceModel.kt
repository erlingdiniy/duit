package com.diniy.duit.sharedspace

import java.security.PrivateKey
import java.security.PublicKey
import org.json.JSONArray
import org.json.JSONObject

class InviteException(message: String) : IllegalArgumentException(message)

/**
 * An invite holds no secret: space id and name, the admin's public key and an expiry, signed by the admin. Space keys
 * are only handed out after the admin approves the joiner in person. The QR carries the whole record; the short
 * code is a 60-bit hash of it, so a record found in the shared folder can't be swapped for one with another admin key.
 */
data class Invite(val spaceId: String, val spaceName: String, val adminId: String, val adminPublicKey: ByteArray, val expiresAtMs: Long, val nonce: String) {
    companion object {
        const val VALID_MS = 24L * 60 * 60 * 1000
        internal fun parse(body: String): Invite = JSONObject(body).let { o ->
            Invite(o.getString("s"), o.getString("n"), o.getString("a"), SpaceCrypto.dec(o.getString("p")), o.getLong("x"), o.getString("r"))
        }
    }

    fun body(): String = JSONObject().put("s", spaceId).put("n", spaceName).put("a", adminId).put("p", SpaceCrypto.enc(adminPublicKey))
        .put("x", expiresAtMs).put("r", nonce).toString()
}

class SignedInvite private constructor(val body: String, val sig: String) {
    val invite: Invite = Invite.parse(body)
    val shortCode: String get() = ShortCode.of(body.toByteArray(Charsets.UTF_8))
    fun qrText(): String = PREFIX + SpaceCrypto.enc(body.toByteArray()) + "." + sig
    fun fileText(): String = JSONObject().put("b", body).put("s", sig).toString()

    companion object {
        private const val PREFIX = "DUITSPACE2."

        fun create(invite: Invite, admin: java.security.PrivateKey): SignedInvite = invite.body().let { SignedInvite(it, SpaceCrypto.sign(admin, it)) }

        private fun checked(body: String, sig: String, nowMs: Long): SignedInvite {
            val si = runCatching { SignedInvite(body, sig) }.getOrNull() ?: throw InviteException("The invite is damaged.")
            if (!SpaceCrypto.verify(SpaceCrypto.publicKey(si.invite.adminPublicKey), body, sig)) throw InviteException("The invite is damaged.")
            if (nowMs > si.invite.expiresAtMs) throw InviteException("This invite has expired. Ask for a new one.")
            return si
        }

        fun fromQr(text: String, nowMs: Long): SignedInvite {
            val t = text.trim()
            if (!t.startsWith(PREFIX)) throw InviteException("This isn't a duit. Shared Finance invite.")
            val parts = t.removePrefix(PREFIX).split('.')
            if (parts.size != 2) throw InviteException("The invite is damaged.")
            val body = runCatching { String(SpaceCrypto.dec(parts[0]), Charsets.UTF_8) }.getOrNull() ?: throw InviteException("The invite is damaged.")
            return checked(body, parts[1], nowMs)
        }

        /** Finds the invite whose hash is [code] among invite files read from the shared folder. */
        fun fromFolder(code: String, fileTexts: List<String>, nowMs: Long): SignedInvite {
            val want = ShortCode.normalize(code)
            if (want.length != ShortCode.LENGTH) throw InviteException("Invite codes have ${ShortCode.LENGTH} letters and numbers.")
            val match = fileTexts.mapNotNull { runCatching { JSONObject(it) }.getOrNull() }
                .firstOrNull { ShortCode.of(it.optString("b").toByteArray(Charsets.UTF_8)) == want }
                ?: throw InviteException("No invite with that code in this folder. Check the code, and that the folder has finished syncing.")
            return checked(match.getString("b"), match.getString("s"), nowMs)
        }
    }
}

/** 12 Crockford base32 characters = 60 bits; easy to read aloud and type (no I, L, O or U). */
object ShortCode {
    const val LENGTH = 12
    private const val ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"

    fun of(bytes: ByteArray): String {
        val h = SpaceCrypto.sha256(bytes)
        var v = 0L
        for (i in 0 until 8) v = (v shl 8) or (h[i].toLong() and 0xff)
        v = v ushr 4
        return (0 until LENGTH).map { ALPHABET[((v ushr (55 - 5 * it)) and 31).toInt()] }.joinToString("")
    }

    fun normalize(input: String): String = input.uppercase().replace('I', '1').replace('L', '1').replace('O', '0').filter { it in ALPHABET }
    fun pretty(code: String): String = code.chunked(4).joinToString("-")
}

/**
 * A request to join, readable only by the admin (ECDH-wrapped to the admin's key) and signed by the joiner's key.
 * File: `duit-space-<space>-<member>.join`.
 */
object JoinRequests {
    data class Request(val memberId: String, val name: String, val publicKey: ByteArray, val nonce: String)

    private fun context(spaceId: String, memberId: String) = "duit-space-join|$spaceId|$memberId"

    fun encode(spaceId: String, admin: java.security.PublicKey, memberId: String, name: String, me: java.security.KeyPair, nonce: String): String {
        val inner = JSONObject().put("member", memberId).put("name", name).put("pub", SpaceCrypto.enc(me.public.encoded)).put("nonce", nonce).toString()
        val signed = JSONObject().put("b", inner).put("s", SpaceCrypto.sign(me.private, inner)).toString()
        val (eph, ct) = SpaceCrypto.wrapFor(admin, signed.toByteArray(), context(spaceId, memberId))
        return JSONObject().put("v", 1).put("space", spaceId).put("member", memberId).put("eph", eph).put("ct", ct).toString()
    }

    /** null if it isn't for this admin, was altered, or isn't signed by the key it carries. */
    fun decode(spaceId: String, text: String, admin: java.security.PrivateKey): Request? = runCatching {
        val o = JSONObject(text)
        if (o.getString("space") != spaceId) return null
        val member = o.getString("member")
        val signed = JSONObject(String(SpaceCrypto.unwrap(admin, o.getString("eph"), o.getString("ct"), context(spaceId, member)), Charsets.UTF_8))
        val inner = JSONObject(signed.getString("b"))
        val pub = SpaceCrypto.dec(inner.getString("pub"))
        if (inner.getString("member") != member || !SpaceCrypto.verify(SpaceCrypto.publicKey(pub), signed.getString("b"), signed.getString("s"))) return null
        Request(member, inner.getString("name").take(40), pub, inner.getString("nonce"))
    }.getOrNull()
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
    /**
     * Hash chain over a log's first [upTo] events (body and signature). The admin signs it into its own log as a
     * checkpoint, so any phone, including one that joins later, can tell if a member rewrote entries already shared.
     */
    fun historyHash(events: List<SignedEvent>, upTo: Int): String {
        var h = ByteArray(0)
        events.take(upTo).forEach { e -> h = SpaceCrypto.sha256(h + e.body.toByteArray(Charsets.UTF_8) + byteArrayOf(10) + e.sig.toByteArray(Charsets.UTF_8)) }
        return SpaceCrypto.enc(h)
    }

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

/**
 * Keeps the last accepted copy of each member's log, so a stale, cut-short, duplicated or rewritten file in the folder
 * can't roll back or change entries this phone already saw. Logs only grow: a newer copy must extend the kept one.
 */
object LogHistory {
    class Result(val kept: List<SpaceFiles.Log>, val invalid: List<SpaceFiles.Log>, val warnings: List<String>) {
        val logs: List<SpaceFiles.Log> get() = kept + invalid
    }

    private fun key(l: SpaceFiles.Log) = l.memberId + "|" + SpaceCrypto.enc(SpaceCrypto.sha256(l.publicKey))
    private fun extends(longer: SpaceFiles.Log, shorter: SpaceFiles.Log) =
        longer.events.size >= shorter.events.size && shorter.events.indices.all { longer.events[it] == shorter.events[it] }

    fun merge(kept: List<SpaceFiles.Log>, read: List<SpaceFiles.Log>): Result {
        val out = LinkedHashMap<String, SpaceFiles.Log>().apply { kept.forEach { put(key(it), it) } }
        val invalid = mutableListOf<SpaceFiles.Log>(); val warnings = mutableListOf<String>()
        read.sortedByDescending { it.events.size }.forEach { log ->
            if (!SpaceReducer.selfConsistent(log)) { invalid += log; return@forEach }
            val k = key(log); val cur = out[k]
            when {
                cur == null || extends(log, cur) -> out[k] = log
                extends(cur, log) -> Unit // older or half-synced copy: keep what was already seen
                else -> warnings += "${cur.events.first().json.optString("name", "A member").take(40)}'s file changed entries that were already shared. This phone kept the earlier entries."
            }
        }
        return Result(out.values.toList(), invalid, warnings.distinct())
    }

    fun encode(logs: List<SpaceFiles.Log>): String = JSONArray().apply {
        logs.forEach { l -> put(JSONObject().put("m", l.memberId).put("p", SpaceCrypto.enc(l.publicKey)).put("e", JSONArray().apply { l.events.forEach { put(it.toJson()) } })) }
    }.toString()

    fun decode(text: String): List<SpaceFiles.Log> = JSONArray(text).let { a ->
        (0 until a.length()).map { a.getJSONObject(it) }.map { o ->
            SpaceFiles.Log(o.getString("m"), SpaceCrypto.dec(o.getString("p")), o.getJSONArray("e").let { e -> (0 until e.length()).map { e.getJSONObject(it).let { x -> SignedEvent(x.getString("b"), x.getString("s")) } } })
        }
    }
}

/** APPROVED_SYNCING: approved by the admin, but their phone hasn't written to the folder yet (can't be split with). */
enum class MemberStatus { PENDING, APPROVED, APPROVED_SYNCING, REVOKED }

data class SpaceMember(val id: String, val name: String, val publicKey: ByteArray, val status: MemberStatus, val isAdmin: Boolean) {
    fun safetyCode(spaceId: String) = SpaceCrypto.safetyCode(spaceId, publicKey)
}

data class SharedExpense(val key: String, val author: String, val title: String, val amountSen: Long, val split: List<String>, val epochDay: Long) {
    /** Exact share in integer sen for [memberId] (0L if not in [split]). */
    fun shareFor(memberId: String): Long =
        if (memberId in split) SpaceReducer.shares(amountSen, split)[memberId] ?: 0L else 0L
}

/** Deterministic idempotency token when the user explicitly posts their shared expense share to a personal wallet. */
fun personalShareSubmissionId(spaceId: String, expenseKey: String, memberId: String): String =
    "shared:$spaceId:$expenseKey:$memberId"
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
    val lockedFiles: Int = 0,
    /** This phone asked to join and holds no space key yet. */
    val awaitingApproval: Boolean = false
) {
    fun name(id: String) = members.firstOrNull { it.id == id }?.name ?: "Former member"
}

/**
 * Builds the shared state from every member's log. Trust comes from the admin key in the invite (seen in person):
 * a member counts only after the admin approved that exact public key; every event must carry its author's valid
 * signature; a revoked member's events after the revocation point are ignored.
 */
object SpaceReducer {
    internal const val MAX_SEN = 1_000_000_000_000L

    fun reduce(spaceId: String, adminId: String, adminPublicKey: ByteArray, logs: List<SpaceFiles.Log>): SpaceState {
        val warnings = mutableListOf<String>()
        val adminPub = SpaceCrypto.publicKey(adminPublicKey)
        fun pubHash(k: ByteArray) = SpaceCrypto.enc(SpaceCrypto.sha256(k))

        val valid = logs.filter { log -> selfConsistent(log).also { if (!it) warnings += "Ignored a file that wasn't signed correctly." } }
        val adminLog = valid.firstOrNull { it.memberId == adminId && it.publicKey.contentEquals(adminPublicKey) }
        if (adminLog == null) warnings += "The admin's file isn't in the folder yet."

        val approved = HashMap<String, String>() // member -> pub hash
        val revokedAt = HashMap<String, Int>()
        val checkpoints = HashMap<String, MutableList<Pair<Int, String>>>() // member -> (seq, history hash)
        adminLog?.events?.forEach { e ->
            val j = e.json
            when (j.optString("t")) {
                "approve" -> approved[j.getString("member")] = j.getString("pub")
                "revoke" -> {
                    revokedAt[j.getString("member")] = j.getInt("lastSeq")
                    if (j.has("h")) checkpoints.getOrPut(j.getString("member")) { mutableListOf() } += j.getInt("lastSeq") to j.getString("h")
                }
                "checkpoint" -> checkpoints.getOrPut(j.getString("member")) { mutableListOf() } += j.getInt("upTo") to j.getString("h")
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
            if (status == MemberStatus.PENDING) return@forEach
            val cps = checkpoints[id].orEmpty()
            when {
                cps.any { (seq, h) -> log.events.size >= seq && SpaceFiles.historyHash(log.events, seq) != h } ->
                    warnings += "$name's file doesn't match the history the admin confirmed, so their entries are left out. Ask $name to open the space so their phone rewrites it."
                else -> {
                    if (cps.any { (seq, _) -> log.events.size < seq }) warnings += "Only an older copy of $name's file is in the folder; some of their entries are missing until it syncs."
                    counted += log to (revokedAt[id] ?: Int.MAX_VALUE)
                }
            }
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

    /** Signed by its own key, seq 1..n, and the first event is the join carrying that key. */
    fun selfConsistent(log: SpaceFiles.Log): Boolean = runCatching {
        val pub = SpaceCrypto.publicKey(log.publicKey)
        log.events.withIndex().all { (i, e) -> SpaceCrypto.verify(pub, e.body, e.sig) && e.json.optInt("seq") == i + 1 } &&
            log.events.firstOrNull()?.json?.let { it.optString("t") == "join" && it.optString("pub") == SpaceCrypto.enc(log.publicKey) } == true
    }.getOrDefault(false)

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
