package com.diniy.duit.wear

import android.content.Context
import com.diniy.duit.data.local.DuitDatabase
import com.diniy.duit.data.local.entity.AutomationInboxEntity
import com.diniy.duit.widgets.DuitWidgetsSnapshot
import com.diniy.duit.wearprotocol.WearProtocol
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import java.security.MessageDigest
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await

/** Sends the watch the same summary the home-screen widgets show, masked under the same privacy rules. */
object WearBridge {
    suspend fun publish(context: Context, snapshot: DuitWidgetsSnapshot) {
        // No paired watch (or no Play services): nothing to do, and no error for the phone.
        val nodes = runCatching { Wearable.getNodeClient(context).connectedNodes.await() }.getOrNull().orEmpty()
        if (nodes.isEmpty()) return
        val req = PutDataMapRequest.create(WearProtocol.PATH_SUMMARY).apply {
            val masked = snapshot.shouldMaskAmounts
            dataMap.putBoolean(WearProtocol.KEY_MASKED, masked)
            // Amounts never leave the phone while widgets are masked.
            dataMap.putLong(WearProtocol.KEY_SAFE_SEN, if (masked) 0L else snapshot.balance.safeToSpendSen)
            dataMap.putLong(WearProtocol.KEY_TOTAL_SEN, if (masked) 0L else snapshot.balance.totalBalanceSen)
            dataMap.putLong(WearProtocol.KEY_UPDATED_AT, System.currentTimeMillis())
        }.asPutDataRequest()
        runCatching { Wearable.getDataClient(context).putDataItem(req).await() }
    }

    /** Puts a watch entry in the Automation Inbox for review on the phone; never writes the ledger directly. */
    suspend fun receiveQuickAdd(
        context: Context,
        bytes: ByteArray,
        nowMs: Long = System.currentTimeMillis(),
        dao: com.diniy.duit.data.local.dao.AutomationDao = DuitDatabase.getInstance(context).automationDao()
    ): Boolean {
        val q = WearProtocol.decode(bytes) ?: return false
        val fingerprint = MessageDigest.getInstance("SHA-256").digest("wear|${q.id}".toByteArray())
            .joinToString("") { "%02x".format(it) }
        // A replayed id hits the unique fingerprint and is ignored; it is still acknowledged.
        dao.insertIfNew(
            AutomationInboxEntity(
                providerKey = PROVIDER_KEY, direction = "EXPENSE", amountSen = q.amountSen,
                merchant = q.note.ifBlank { "Watch entry" }, postedAtEpochMs = nowMs, fingerprint = fingerprint,
                status = "PENDING", suggestedCategoryId = null, suggestedWalletId = null, transactionId = null,
                confidence = 100, createdAtEpochMs = nowMs
            )
        )
        return true
    }

    const val PROVIDER_KEY = "wear"
}

class WearQuickAddService : WearableListenerService() {
    override fun onMessageReceived(event: MessageEvent) {
        if (event.path != WearProtocol.PATH_QUICK_ADD) return
        val ok = runBlocking { WearBridge.receiveQuickAdd(applicationContext, event.data) }
        if (ok) {
            val id = WearProtocol.decode(event.data)?.id ?: return
            Wearable.getMessageClient(this).sendMessage(event.sourceNodeId, WearProtocol.PATH_ACK, id.toByteArray())
        }
    }
}
