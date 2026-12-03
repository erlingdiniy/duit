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
        if (uri != null) runCatching { DeviceSync.setFolder(context, uri) }.onSuccess { check = null; tick++ }.onFailure { message = context.getString(com.diniy.duit.R.string.t_that_folder_can_t_be_used_fdc9) }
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
            Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_keep_your_own_phones_in_step_through))
            Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_beta_not_real_time_and_not_for_shari))
            PrismaticButton(text = if (s.folderUri == null) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_choose_sync_folder_c4cd) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_change_folder_2de7), variant = PrismaticButtonVariant.Secondary, modifier = Modifier.fillMaxWidth(), onClick = { folderPicker.launch(null) })
            s.folderUri?.let { Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_folder_x_e294, (it.lastPathSegment?.substringAfterLast(':') ?: it))) }
            if (!s.enabled) {
                PrismaticTextField(name, { name = it.take(40) }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_this_device_s_name_082b))
                PrismaticTextField(pw, { pw = it.take(64) }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_sync_password_12_characters_a5d9), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false), visualTransformation = PasswordVisualTransformation())
                PrismaticTextField(pw2, { pw2 = it.take(64) }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_repeat_password_366c), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false), visualTransformation = PasswordVisualTransformation(),
                    errorText = if (pw2.isNotEmpty() && pw2 != pw) "Passwords don't match" else null)
                Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_use_the_same_password_on_every_devic))
                PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_turn_on_device_sync), enabled = s.folderUri != null && pw.length >= 12 && pw == pw2, modifier = Modifier.fillMaxWidth(), onClick = {
                    runCatching { DeviceSync.enable(context, pw.toCharArray(), name) }.onSuccess { pw = ""; pw2 = ""; message = context.getString(com.diniy.duit.R.string.t_device_sync_is_on_tap_check_to_com_e313); tick++ }.onFailure { message = it.message }
                })
            } else {
                PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_check_for_changes), enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                    busy = true
                    scope.launch {
                        runCatching { DeviceSync.check(context) }.onSuccess { check = it; message = null }.onFailure { message = it.message; check = null }
                        busy = false; tick++
                    }
                })
                PrismaticButton(text = context.getString(com.diniy.duit.R.string.t_turn_off_8807), variant = PrismaticButtonVariant.Ghost, modifier = Modifier.fillMaxWidth(), onClick = { DeviceSync.disable(context); check = null; tick++; message = context.getString(com.diniy.duit.R.string.t_device_sync_is_off_files_in_the_fo_b789) })
            }
            ResultCard(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_status_bae7), listOf(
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
                        Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_up_to_date), style = SpatialTheme.typography.cardTitle, color = SpatialTheme.colors.primaryText)
                        d.adopt?.let { meta ->
                            androidx.compose.runtime.LaunchedEffect(meta) { DeviceSync.adopt(context, meta, ck.remoteBytes) }
                            Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_this_device_already_matches_the_fold))
                        }
                    }
                    is SyncDecision.Push -> {
                        Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_only_this_device_changed), style = SpatialTheme.typography.cardTitle, color = SpatialTheme.colors.primaryText)
                        Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_send_this_device_s_data_to_the_folde))
                        PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_send_to_folder), enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                            run { DeviceSync.push(context, d.nextGeneration, d.expectedRemote); "Sent. Other devices will see version ${d.nextGeneration}." }
                        })
                    }
                    is SyncDecision.Pull -> {
                        Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_x_has_newer_data_5d73, d.remote.writerDeviceName), style = SpatialTheme.typography.cardTitle, color = SpatialTheme.colors.primaryText)
                        ResultCard("In the folder (from ${when_(d.remote.writtenAtEpochMs)})", remoteRows, note = "This device has no changes since the last sync. A safety backup of it is saved to the folder first.")
                        PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_update_this_device), enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                            val b = ck.remote ?: return@PrismaticButton
                            val bytes = ck.remoteBytes ?: return@PrismaticButton
                            run { val safety = DeviceSync.pull(context, d.remote, b, bytes); "Updated. Safety backup: $safety" }
                        })
                    }
                    is SyncDecision.Conflict -> {
                        Text(if (d.firstJoin) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_join_this_sync_folder_3cf6) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_both_devices_changed_fbdd), style = SpatialTheme.typography.cardTitle, color = SpatialTheme.colors.primaryText)
                        ResultCard("In the folder: ${d.remote.writerDeviceName}, ${when_(d.remote.writtenAtEpochMs)}", remoteRows,
                            note = if (d.firstJoin) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_this_device_has_never_synced_w_b4a6)
                            else if (ck.canMerge) "Both devices changed since the last sync. Merge keeps both; or choose one side to keep."
                            else "These changes can't be merged this time. Choose which to keep; the other side's changes since the last sync are replaced (a safety backup is saved when this device is replaced).")
                        if (ck.duplicateFiles > 0) Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_the_folder_holds_x_sync_files_prob_b80f, (ck.duplicateFiles + 1)))
                        if (ck.canMerge) {
                            var plan by remember(ck) { mutableStateOf<com.diniy.duit.backup.RecordMerge.Plan?>(null) }
                            androidx.compose.runtime.LaunchedEffect(ck) {
                                val remote = ck.remote ?: return@LaunchedEffect
                                plan = runCatching { DeviceSync.previewMerge(context, remote) }.onFailure { message = it.message }.getOrNull()
                            }
                            plan?.let { p ->
                                ResultCard(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_merge_both_recommended_3215), p.countsByTable().map { (t, n) ->
                                    t.replace('_', ' ').replaceFirstChar { it.uppercase() } to listOfNotNull(
                                        n.first.takeIf { it > 0 }?.let { "+$it new" }, n.second.takeIf { it > 0 }?.let { "$it updated" }, n.third.takeIf { it > 0 }?.let { "$it removed" }
                                    ).joinToString(", ")
                                }.ifEmpty { listOf("Changes from the other device" to "none") },
                                    note = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_keeps_the_changes_from_both_de_d7c6) +
                                        if (p.conflicts.isEmpty()) "" else " ${p.conflicts.size} item(s) were edited on both devices; the newer edit is kept:")
                                p.conflicts.take(5).forEach { Caption(it) }
                                if (p.conflicts.size > 5) Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_and_x_more_af71, (p.conflicts.size - 5)))
                                PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_merge_both), enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                                    val b = ck.remote ?: return@PrismaticButton
                                    val bytes = ck.remoteBytes ?: return@PrismaticButton
                                    run {
                                        val res = DeviceSync.merge(context, d.remote, b, bytes)
                                        "Merged: ${res.inserted} added, ${res.updated} updated, ${res.deleted} removed." +
                                            if (res.skipped.isEmpty()) "" else " ${res.skipped.size} not merged: ${res.skipped.take(3).joinToString(" ")}"
                                    }
                                })
                            } ?: Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_preparing_a_merge_preview))
                        } else if (!d.firstJoin) {
                            Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_merging_needs_the_copy_from_this_dev))
                        }
                        PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_keep_the_folder_s_data), enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                            val b = ck.remote ?: return@PrismaticButton
                            val bytes = ck.remoteBytes ?: return@PrismaticButton
                            run { val safety = DeviceSync.pull(context, d.remote, b, bytes); "This device now matches the folder. Safety backup: $safety" }
                        })
                        PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_keep_this_device_s_data), variant = PrismaticButtonVariant.Secondary, enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                            run { DeviceSync.push(context, d.remote.generation + 1, d.remote.generation); "The folder now holds this device's data." }
                        })
                    }
                    is SyncDecision.Rollback -> {
                        Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_older_file_found), style = SpatialTheme.typography.cardTitle, color = SpatialTheme.colors.primaryText)
                        Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_the_folder_holds_version_x_but_thi_528f, d.remote.generation, d.lastGeneration))
                        PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_replace_it_with_this_device_s_data), variant = PrismaticButtonVariant.Secondary, enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                            run { DeviceSync.push(context, d.lastGeneration + 1, d.remote.generation); "The folder now holds this device's data." }
                        })
                    }
                }
            }
        }
    }
}
