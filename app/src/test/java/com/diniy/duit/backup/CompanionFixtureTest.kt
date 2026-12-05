package com.diniy.duit.backup

import java.io.File
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Synthetic encrypted backup used by the Web and Desktop companions' tests, made by the real
 * BackupCryptoEngine. Set DUIT_WRITE_FIXTURE=1 to (re)write companions/fixtures/synthetic-sample.duitbackup.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CompanionFixtureTest {
    @Test
    fun syntheticBackupRoundTrips() {
        val day = 86_400_000L
        val t0 = 1_793_000_000_000L // Oct 2026
        val wallets = JSONArray()
        listOf(Triple(1L, "Maybank", 523_450L), Triple(2L, "Cash", 8_020L), Triple(3L, "Emergency Vault", 1_200_000L)).forEach { (id, n, b) ->
            wallets.put(JSONObject().put("id", id).put("name", n).put("type", if (id == 3L) "SAVINGS" else if (id == 2L) "CASH" else "BANK")
                .put("balanceSen", b).put("isIncludedInTotalBalance", true).put("isArchived", false).put("isExcludedFromSafeToSpend", id == 3L))
        }
        wallets.put(JSONObject().put("id", 4L).put("name", "Old card").put("type", "BANK").put("balanceSen", 0L).put("isIncludedInTotalBalance", true).put("isArchived", true))
        val tx = JSONArray()
        var id = 1L
        fun add(w: Long, type: String, sen: Long, cat: String, title: String, at: Long, target: Long? = null) {
            tx.put(JSONObject().put("id", id++).put("walletId", w).put("targetWalletId", target ?: JSONObject.NULL).put("type", type)
                .put("amountSen", sen).put("category", cat).put("title", title).put("note", "").put("occurredAtEpochMs", at))
        }
        for (m in 0 until 3) {
            val base = t0 + m * 30 * day
            add(1, "INCOME", 450_000, "Salary", "Salary", base)
            add(1, "EXPENSE", 120_000, "Housing", "Rent", base + day)
            add(2, "EXPENSE", 1_550, "Food & Drink", "Nasi lemak \"special\"", base + 2 * day)
            add(1, "EXPENSE", 8_990, "Transport", "Touch 'n Go reload", base + 3 * day)
            add(1, "TRANSFER", 50_000, "Transfer", "To vault", base + 4 * day, 3)
        }
        val payload = JSONObject().put("dbSchemaVersion", 19).put("createdAtEpochMs", t0 + 95 * day)
            .put("ledger", JSONObject().put("wallets", wallets).put("transactions", tx).put("categories", JSONArray()))
            .put("preferences", JSONObject()).toString()
        val bytes = BackupCryptoEngine.encrypt(payload, "sample-pass".toCharArray(), iterations = 150_000)
        assertEquals(payload, BackupCryptoEngine.decrypt(bytes, "sample-pass".toCharArray()))
        if (System.getenv("DUIT_WRITE_FIXTURE") == "1") {
            val dir = listOf(File("../companions/fixtures"), File("companions/fixtures")).first { it.isDirectory }
            File(dir, "synthetic-sample.duitbackup").writeBytes(bytes)
        }
    }

    @Test
    fun formattedJsonNormalizesDigestConsistently() {
        val pretty = """
            {
              "dbSchemaVersion": 21,
              "ledger": { "wallets": [], "transactions": [] },
              "extra": "ok"
            }
        """.trimIndent()
        val encrypted = BackupCryptoEngine.encrypt(pretty, "strong-pass-123".toCharArray(), iterations = 10_000)
        val decrypted = BackupCryptoEngine.decrypt(encrypted, "strong-pass-123".toCharArray())
        assertEquals(JSONObject(pretty).toString(), JSONObject(decrypted).toString())
    }
}
