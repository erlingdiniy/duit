package com.diniy.duit.wear

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import com.diniy.duit.wearprotocol.WearProtocol
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.MessageClient
import com.google.android.gms.wearable.Wearable
import java.text.DateFormat
import java.util.Date
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

data class Summary(val masked: Boolean, val safeSen: Long, val totalSen: Long, val updatedAt: Long)

/** RM from sen without floating point. */
fun rm(sen: Long): String {
    val a = kotlin.math.abs(sen)
    return (if (sen < 0) "-" else "") + "RM" + "%,d".format(a / 100) + "." + (a % 100).toString().padStart(2, '0')
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { DuitWatch() } }
    }
}

@Composable
private fun DuitWatch() {
    val context = LocalContext.current
    var summary by remember { mutableStateOf<Summary?>(null) }
    var revealed by remember { mutableStateOf(false) }
    var entering by remember { mutableStateOf(false) }

    // Read the last summary once, then listen only while the app is open (no background work).
    DisposableEffect(Unit) {
        val client = Wearable.getDataClient(context)
        client.getDataItems(android.net.Uri.parse("wear://*" + WearProtocol.PATH_SUMMARY)).addOnSuccessListener { items ->
            items.lastOrNull()?.let { summary = DataMapItem.fromDataItem(it).dataMap.toSummary() }
            items.release()
        }
        val listener = com.google.android.gms.wearable.DataClient.OnDataChangedListener { events ->
            events.filter { it.dataItem.uri.path == WearProtocol.PATH_SUMMARY }.lastOrNull()?.let {
                summary = DataMapItem.fromDataItem(it.dataItem).dataMap.toSummary()
                revealed = false
            }
        }
        client.addListener(listener)
        onDispose { client.removeListener(listener) }
    }

    if (entering) QuickExpense(onDone = { entering = false }) else ScalingLazyColumn(Modifier.fillMaxWidth()) {
        item { Text(stringResource(R.string.safe_to_spend), style = MaterialTheme.typography.caption1) }
        item {
            val s = summary
            when {
                s == null -> Text(stringResource(R.string.open_phone), textAlign = TextAlign.Center)
                s.masked -> Text(stringResource(R.string.hidden_on_phone), textAlign = TextAlign.Center)
                revealed -> Chip(
                    onClick = { revealed = false },
                    label = { Text(rm(s.safeSen), style = MaterialTheme.typography.title2) },
                    secondaryLabel = { Text(stringResource(R.string.total, rm(s.totalSen))) },
                    colors = ChipDefaults.secondaryChipColors()
                )
                else -> Chip(
                    onClick = { revealed = true },
                    label = { Text("RM •••", style = MaterialTheme.typography.title2) },
                    secondaryLabel = { Text(stringResource(R.string.tap_to_show)) },
                    colors = ChipDefaults.secondaryChipColors()
                )
            }
        }
        summary?.let { s -> item { Text(stringResource(R.string.updated, DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(s.updatedAt))), style = MaterialTheme.typography.caption2) } }
        item { Chip(onClick = { entering = true }, label = { Text(stringResource(R.string.quick_expense)) }, modifier = Modifier.padding(top = 8.dp)) }
    }
}

private fun com.google.android.gms.wearable.DataMap.toSummary() = Summary(
    masked = getBoolean(WearProtocol.KEY_MASKED, true),
    safeSen = getLong(WearProtocol.KEY_SAFE_SEN),
    totalSen = getLong(WearProtocol.KEY_TOTAL_SEN),
    updatedAt = getLong(WearProtocol.KEY_UPDATED_AT)
)

@Composable
private fun QuickExpense(onDone: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sen by remember { mutableLongStateOf(0L) }
    var status by remember { mutableStateOf<Int?>(null) }
    var busy by remember { mutableStateOf(false) }
    val amount = rm(sen)
    ScalingLazyColumn(Modifier.fillMaxWidth()) {
        item { Text(stringResource(R.string.quick_expense), style = MaterialTheme.typography.caption1) }
        item { Text(amount, style = MaterialTheme.typography.title1, modifier = Modifier.semantics { contentDescription = amount }) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(100L, 500L, 1000L).forEach { step ->
                    Button(onClick = { sen = (sen + step).coerceAtMost(WearProtocol.MAX_AMOUNT_SEN); status = null }) { Text("+${step / 100}") }
                }
            }
        }
        item { Chip(onClick = { sen = (sen - 100).coerceAtLeast(0); status = null }, label = { Text(stringResource(R.string.minus) + " RM1") }, colors = ChipDefaults.secondaryChipColors()) }
        item {
            Chip(
                enabled = sen > 0 && !busy,
                onClick = {
                    busy = true; status = R.string.sending
                    scope.launch { status = send(context, sen); busy = false; if (status == R.string.sent) { sen = 0; delay(1500); onDone() } }
                },
                label = { Text(stringResource(R.string.send)) }
            )
        }
        status?.let { item { Text(stringResource(it), textAlign = TextAlign.Center) } }
        item { Chip(onClick = onDone, label = { Text(stringResource(R.string.back)) }, colors = ChipDefaults.secondaryChipColors()) }
    }
}

/** Sends to the connected phone and waits briefly for its acknowledgement. Returns a status string id. */
private suspend fun send(context: android.content.Context, sen: Long): Int {
    val id = UUID.randomUUID().toString().replace("-", "")
    val nodes = runCatching { Wearable.getNodeClient(context).connectedNodes.await() }.getOrNull().orEmpty()
    if (nodes.isEmpty()) return R.string.no_phone
    val messages = Wearable.getMessageClient(context)
    val acked = kotlinx.coroutines.CompletableDeferred<Unit>()
    val listener = MessageClient.OnMessageReceivedListener { e ->
        if (e.path == WearProtocol.PATH_ACK && String(e.data) == id) acked.complete(Unit)
    }
    messages.addListener(listener)
    return try {
        val bytes = WearProtocol.encode(WearProtocol.QuickAdd(id, sen, ""))
        val sent = nodes.count { n -> runCatching { messages.sendMessage(n.id, WearProtocol.PATH_QUICK_ADD, bytes).await() }.isSuccess }
        when {
            sent == 0 -> R.string.no_phone
            withTimeoutOrNull(5_000) { acked.await() } != null -> R.string.sent
            else -> R.string.no_ack
        }
    } finally {
        messages.removeListener(listener)
    }
}
