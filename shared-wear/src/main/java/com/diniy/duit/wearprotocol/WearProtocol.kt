package com.diniy.duit.wearprotocol

/**
 * Phone <-> watch messages over the Wear OS Data Layer (which only connects paired devices running
 * the same app id and signing key). Shared as source by :app and :wear. Money is Long sen.
 */
object WearProtocol {
    const val PATH_SUMMARY = "/duit/summary"
    const val PATH_QUICK_ADD = "/duit/quick-add"
    const val PATH_ACK = "/duit/quick-add/ack"

    const val KEY_MASKED = "masked"
    const val KEY_SAFE_SEN = "safeSen"
    const val KEY_TOTAL_SEN = "totalSen"
    const val KEY_UPDATED_AT = "updatedAt"

    const val MAX_AMOUNT_SEN = 10_000_000L // RM100,000 per watch entry
    const val MAX_NOTE = 40

    data class QuickAdd(val id: String, val amountSen: Long, val note: String)

    fun encode(q: QuickAdd): ByteArray {
        require(q.amountSen in 1..MAX_AMOUNT_SEN && ID.matches(q.id))
        return "v1|${q.id}|${q.amountSen}|${clean(q.note)}".toByteArray(Charsets.UTF_8)
    }

    /** null for anything malformed or out of range. */
    fun decode(bytes: ByteArray): QuickAdd? {
        if (bytes.size > 256) return null
        val parts = String(bytes, Charsets.UTF_8).split('|', limit = 4)
        if (parts.size != 4 || parts[0] != "v1" || !ID.matches(parts[1])) return null
        val sen = parts[2].toLongOrNull()?.takeIf { it in 1..MAX_AMOUNT_SEN } ?: return null
        return QuickAdd(parts[1], sen, clean(parts[3]))
    }

    private fun clean(s: String) = s.filter { it >= ' ' && it != '|' }.trim().take(MAX_NOTE)
    private val ID = Regex("[0-9a-f]{32}")
}
