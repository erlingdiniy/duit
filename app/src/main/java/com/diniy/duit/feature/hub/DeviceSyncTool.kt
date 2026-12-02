package com.diniy.duit.feature.hub

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.diniy.duit.backup.DeviceSync
import com.diniy.duit.backup.SyncDecision
import com.diniy.duit.core.ui.components.PrismaticButton
import com.diniy.duit.core.ui.components.PrismaticButtonVariant
import com.diniy.duit.core.ui.components.PrismaticTextField
import com.diniy.duit.core.ui.theme.SpatialTheme
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.launch

internal fun LazyListScope.deviceSyncTool() = item(key = "devicesync") {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tick by remember { mutableStateOf(0) }
    val s = remember(tick) { DeviceSync.settings(context) }
    var pw by remember { mutableStateOf("") }
    var pw2 by remember { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf(s.deviceName) }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var check by remember { mutableStateOf<DeviceSync.Check?>(null) }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) runCatching { DeviceSync.setFolder(context, uri) }.onSuccess { check = null; tick++ }.onFailure { message = "That folder can't be used." }
    }
    fun when_(ms: Long) = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDateTime().toString().replace('T', ' ').take(16)
    fun run(block: suspend () -> String) {
        busy = true
        scope.launch {
            runCatching { block() }.onSuccess { message = it }.onFailure { message = it.message ?: "Sync failed. Nothing was changed." }
            busy = false; check = null; tick++
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        InputsCard {
            Caption("Keep your own phones in step through one encrypted file (AES-256) in a folder you choose, such as a Google Drive folder from the picker. No duit. server, no account.")
            Caption("Beta. Not real-time and not for sharing with other people: one device's data replaces the other's. When both changed, you choose which to keep, and a safety backup is saved first.")
            PrismaticButton(text = if (s.folderUri == null) "Choose sync folder" else "Change folder", variant = PrismaticButtonVariant.Secondary, modifier = Modifier.fillMaxWidth(), onClick = { folderPicker.launch(null) })
            s.folderUri?.let { Caption("Folder: ${it.lastPathSegment?.substringAfterLast(':') ?: it}") }
            if (!s.enabled) {
                PrismaticTextField(name, { name = it.take(40) }, "This device's name")
                PrismaticTextField(pw, { pw = it.take(64) }, "Sync password (12+ characters)", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false), visualTransformation = PasswordVisualTransformation())
                PrismaticTextField(pw2, { pw2 = it.take(64) }, "Repeat password", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false), visualTransformation = PasswordVisualTransformation(),
                    errorText = if (pw2.isNotEmpty() && pw2 != pw) "Passwords don't match" else null)
                Caption("Use the same password on every device. duit. can't recover it.")
                PrismaticButton(text = "Turn on device sync", enabled = s.folderUri != null && pw.length >= 12 && pw == pw2, modifier = Modifier.fillMaxWidth(), onClick = {
                    runCatching { DeviceSync.enable(context, pw.toCharArray(), name) }.onSuccess { pw = ""; pw2 = ""; message = "Device sync is on. Tap Check to compare with the folder."; tick++ }.onFailure { message = it.message }
                })
            } else {
                PrismaticButton(text = "Check for changes", enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                    busy = true
                    scope.launch {
                        runCatching { DeviceSync.check(context) }.onSuccess { check = it; message = null }.onFailure { message = it.message; check = null }
                        busy = false; tick++
                    }
                })
                PrismaticButton(text = "Turn off", variant = PrismaticButtonVariant.Ghost, modifier = Modifier.fillMaxWidth(), onClick = { DeviceSync.disable(context); check = null; tick++; message = "Device sync is off. Files in the folder are kept." })
            }
            ResultCard("Status", listOf(
                "Device sync" to if (s.enabled) "On as ${s.deviceName}" else "Off",
                "Last sync" to if (s.lastSyncMs > 0) "${when_(s.lastSyncMs)} (version ${s.lastGeneration})" else "Never"
            ), note = s.lastError?.let { "Last attempt failed: $it" })
            message?.let { Text(it, style = SpatialTheme.typography.supportingInfo, color = SpatialTheme.colors.primaryText) }
        }
        check?.let { ck ->
            val preview = ck.remote?.preview
            val remoteRows = preview?.let { listOf("Wallets" to "${it.walletCount}", "Transactions" to "${it.transactionCount}", "Budgets" to "${it.budgetCount}", "Debts" to "${it.debtCount}") }.orEmpty()
            InputsCard {
                when (val d = ck.decision) {
                    is SyncDecision.UpToDate -> {
                        Text("Up to date", style = SpatialTheme.typography.cardTitle, color = SpatialTheme.colors.primaryText)
                        d.adopt?.let { meta ->
                            androidx.compose.runtime.LaunchedEffect(meta) { DeviceSync.adopt(context, meta, ck.remoteBytes) }
                            Caption("This device already matches the folder.")
                        }
                    }
                    is SyncDecision.Push -> {
                        Text("Only this device changed", style = SpatialTheme.typography.cardTitle, color = SpatialTheme.colors.primaryText)
                        Caption("Send this device's data to the folder so your other devices can pick it up.")
                        PrismaticButton(text = "Send to folder", enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                            run { DeviceSync.push(context, d.nextGeneration, d.expectedRemote); "Sent. Other devices will see version ${d.nextGeneration}." }
                        })
                    }
                    is SyncDecision.Pull -> {
                        Text("${d.remote.writerDeviceName} has newer data", style = SpatialTheme.typography.cardTitle, color = SpatialTheme.colors.primaryText)
                        ResultCard("In the folder (from ${when_(d.remote.writtenAtEpochMs)})", remoteRows, note = "This device has no changes since the last sync. A safety backup of it is saved to the folder first.")
                        PrismaticButton(text = "Update this device", enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                            val b = ck.remote ?: return@PrismaticButton
                            val bytes = ck.remoteBytes ?: return@PrismaticButton
                            run { val safety = DeviceSync.pull(context, d.remote, b, bytes); "Updated. Safety backup: $safety" }
                        })
                    }
                    is SyncDecision.Conflict -> {
                        Text(if (d.firstJoin) "Join this sync folder" else "Both devices changed", style = SpatialTheme.typography.cardTitle, color = SpatialTheme.colors.primaryText)
                        ResultCard("In the folder: ${d.remote.writerDeviceName}, ${when_(d.remote.writtenAtEpochMs)}", remoteRows,
                            note = if (d.firstJoin) "This device has never synced with this folder. Choose which data to keep. The other side is replaced, after a safety backup."
                            else if (ck.canMerge) "Both devices changed since the last sync. Merge keeps both; or choose one side to keep."
                            else "These changes can't be merged this time. Choose which to keep; the other side's changes since the last sync are replaced (a safety backup is saved when this device is replaced).")
                        if (ck.duplicateFiles > 0) Caption("The folder holds ${ck.duplicateFiles + 1} sync files, probably from two devices writing at once. Keeping one side tidies them up.")
                        if (ck.canMerge) {
                            var plan by remember(ck) { mutableStateOf<com.diniy.duit.backup.RecordMerge.Plan?>(null) }
                            androidx.compose.runtime.LaunchedEffect(ck) {
                                val remote = ck.remote ?: return@LaunchedEffect
                                plan = runCatching { DeviceSync.previewMerge(context, remote) }.onFailure { message = it.message }.getOrNull()
                            }
                            plan?.let { p ->
                                ResultCard("Merge both (recommended)", p.countsByTable().map { (t, n) ->
                                    t.replace('_', ' ').replaceFirstChar { it.uppercase() } to listOfNotNull(
                                        n.first.takeIf { it > 0 }?.let { "+$it new" }, n.second.takeIf { it > 0 }?.let { "$it updated" }, n.third.takeIf { it > 0 }?.let { "$it removed" }
                                    ).joinToString(", ")
                                }.ifEmpty { listOf("Changes from the other device" to "none") },
                                    note = "Keeps the changes from both devices. Balances add up both sides' spending. A safety backup is saved first." +
                                        if (p.conflicts.isEmpty()) "" else " ${p.conflicts.size} item(s) were edited on both devices; the newer edit is kept:")
                                p.conflicts.take(5).forEach { Caption(it) }
                                if (p.conflicts.size > 5) Caption("…and ${p.conflicts.size - 5} more.")
                                PrismaticButton(text = "Merge both", enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                                    val b = ck.remote ?: return@PrismaticButton
                                    val bytes = ck.remoteBytes ?: return@PrismaticButton
                                    run {
                                        val res = DeviceSync.merge(context, d.remote, b, bytes)
                                        "Merged: ${res.inserted} added, ${res.updated} updated, ${res.deleted} removed." +
                                            if (res.skipped.isEmpty()) "" else " ${res.skipped.size} not merged: ${res.skipped.take(3).joinToString(" ")}"
                                    }
                                })
                            } ?: Caption("Preparing a merge preview…")
                        } else if (!d.firstJoin) {
                            Caption("Merging needs the copy from this device's last sync, which it doesn't have (for example after an update). Choose which data to keep this time; next time both can be merged.")
                        }
                        PrismaticButton(text = "Keep the folder's data", enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                            val b = ck.remote ?: return@PrismaticButton
                            val bytes = ck.remoteBytes ?: return@PrismaticButton
                            run { val safety = DeviceSync.pull(context, d.remote, b, bytes); "This device now matches the folder. Safety backup: $safety" }
                        })
                        PrismaticButton(text = "Keep this device's data", variant = PrismaticButtonVariant.Secondary, enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                            run { DeviceSync.push(context, d.remote.generation + 1, d.remote.generation); "The folder now holds this device's data." }
                        })
                    }
                    is SyncDecision.Rollback -> {
                        Text("Older file found", style = SpatialTheme.typography.cardTitle, color = SpatialTheme.colors.primaryText)
                        Caption("The folder holds version ${d.remote.generation}, but this device already synced version ${d.lastGeneration}. It may be an old copy restored by the storage app. duit. won't apply it.")
                        PrismaticButton(text = "Replace it with this device's data", variant = PrismaticButtonVariant.Secondary, enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                            run { DeviceSync.push(context, d.lastGeneration + 1, d.remote.generation); "The folder now holds this device's data." }
                        })
                    }
                }
            }
        }
    }
}
