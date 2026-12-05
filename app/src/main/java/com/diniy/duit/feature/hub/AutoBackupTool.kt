package com.diniy.duit.feature.hub

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import com.diniy.duit.DuitApplication
import com.diniy.duit.backup.AutoBackup
import com.diniy.duit.core.ui.components.PrismaticButton
import com.diniy.duit.core.ui.components.PrismaticButtonVariant
import com.diniy.duit.core.ui.components.PrismaticTextField
import com.diniy.duit.core.ui.theme.SpatialTheme
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun LazyListScope.autoBackupTool() = item(key = "autobackup") {
    val context = LocalContext.current
    val c = (context.applicationContext as DuitApplication).container
    val scope = rememberCoroutineScope()
    var tick by remember { mutableStateOf(0) }
    val s = remember(tick) { AutoBackup.settings(context) }
    val files = remember(tick) { runCatching { AutoBackup.list(context) }.getOrDefault(emptyList()) }
    var pw by remember { mutableStateOf("") }
    var pw2 by remember { mutableStateOf("") }
    var every by rememberSaveable { mutableStateOf(s.everyDays) }
    var keep by rememberSaveable { mutableStateOf(s.keep.toString()) }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var restoreTarget by remember { mutableStateOf<AutoBackup.BackupFile?>(null) }
    var restorePw by remember { mutableStateOf("") }
    var confirmText by rememberSaveable { mutableStateOf<String?>(null) }
    var pending by remember { mutableStateOf<com.diniy.duit.backup.DecryptedBackupBundle?>(null) }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) runCatching { AutoBackup.setFolder(context, uri) }.onSuccess { tick++ }.onFailure { message = context.getString(com.diniy.duit.R.string.t_that_folder_can_t_be_used_fdc9) }
    }
    fun when_(ms: Long) = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDateTime().toString().replace('T', ' ').take(16)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        InputsCard {
            Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_backups_are_encrypted_on_this_phone_))
            PrismaticButton(text = if (s.folderUri == null) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_choose_backup_folder_0001) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_change_folder_2de7), variant = PrismaticButtonVariant.Secondary, modifier = Modifier.fillMaxWidth(), onClick = { folderPicker.launch(null) })
            s.folderUri?.let { Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_folder_x_e294, (it.lastPathSegment?.substringAfterLast(':') ?: it))) }
            if (!s.enabled) {
                PrismaticTextField(pw, { pw = it.take(64) }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_backup_password_8_characters_fa38), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false), visualTransformation = PasswordVisualTransformation())
                PrismaticTextField(pw2, { pw2 = it.take(64) }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_repeat_password_366c), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false), visualTransformation = PasswordVisualTransformation(),
                    errorText = if (pw2.isNotEmpty() && pw2 != pw) "Passwords don't match" else null)
                Caption(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_keep_this_password_safe_duit_can_t_r))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1 to "Daily", 7 to androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_weekly_158f)).forEach { (d, l) ->
                    PrismaticButton(text = l, modifier = Modifier.weight(1f), onClick = { every = d }, variant = if (every == d) PrismaticButtonVariant.Primary else PrismaticButtonVariant.Ghost)
                }
            }
            CountField(keep, { keep = it }, "Keep the latest", "backups")
            if (!s.enabled) {
                PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_turn_on_automatic_backup), enabled = s.folderUri != null && pw.length >= 8 && pw == pw2, modifier = Modifier.fillMaxWidth(), onClick = {
                    runCatching { AutoBackup.enable(context, pw.toCharArray(), every, keep.toIntOrNull() ?: 10) }.onSuccess { pw = ""; pw2 = ""; message = context.getString(com.diniy.duit.R.string.t_automatic_backup_is_on_4813); tick++ }.onFailure { message = it.message }
                })
            } else {
                val parsedKeep = (keep.toIntOrNull() ?: s.keep).coerceIn(1, 60)
                if (every != s.everyDays || parsedKeep != s.keep) {
                    PrismaticButton(
                        text = "Save schedule",
                        enabled = !busy,
                        variant = PrismaticButtonVariant.Secondary,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            AutoBackup.updateSchedule(context, every, parsedKeep)
                            tick++
                            message = "Schedule updated."
                        }
                    )
                }
                PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_back_up_now), enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                    busy = true
                    scope.launch { runCatching { AutoBackup.runNow(context) }.onSuccess { message = context.getString(com.diniy.duit.R.string.f_saved_x_52af, it) }.onFailure { message = it.message }; busy = false; tick++ }
                })
                PrismaticButton(text = context.getString(com.diniy.duit.R.string.t_turn_off_8807), variant = PrismaticButtonVariant.Ghost, modifier = Modifier.fillMaxWidth(), onClick = { AutoBackup.disable(context); tick++; message = context.getString(com.diniy.duit.R.string.t_automatic_backup_is_off_existing_f_5bd8) })
            }
            ResultCard(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_status_bae7), listOf(
                "Automatic backup" to if (s.enabled) "On, every ${if (s.everyDays == 1) "day" else "${s.everyDays} days"}" else "Off",
                "Last successful backup" to if (s.lastSuccessMs > 0) when_(s.lastSuccessMs) else "Never"
            ), note = s.lastError?.let { "Last attempt failed: $it. It will retry when the phone is online and charged enough." })
            message?.let { Text(it, style = SpatialTheme.typography.supportingInfo, color = SpatialTheme.colors.primaryText) }
        }
        if (files.isNotEmpty()) {
            ResultCard(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_backup_history_a98a), files.take(10).map { it.name.removePrefix("duit-auto-").removeSuffix(".duitbackup") to "${it.sizeBytes / 1024} KB" },
                note = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_tap_restore_under_a_backup_to__3627))
            files.take(10).forEach { f -> HubRow(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_restore_x_7706, (f.name.removePrefix("duit-auto-").removeSuffix(".duitbackup"))), androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_needs_the_backup_password_170f)) { restoreTarget = f; restorePw = ""; confirmText = null; pending = null } }
        }
        restoreTarget?.let { f ->
            InputsCard {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_restore_x_7706, f.name), style = SpatialTheme.typography.cardTitle, color = SpatialTheme.colors.primaryText)
                if (pending == null) {
                    PrismaticTextField(restorePw, { restorePw = it.take(64) }, androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.hb_backup_password_d96a), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false), visualTransformation = PasswordVisualTransformation())
                    PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_check_backup), enabled = restorePw.isNotEmpty() && !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                        busy = true
                        scope.launch {
                            runCatching { withContext(Dispatchers.IO) { c.backupRestoreCoordinator.decryptAndPreviewBackup(AutoBackup.read(context, f), restorePw.toCharArray()) } }
                                .onSuccess { b -> pending = b; confirmText = "Backup from ${when_(b.preview.createdAtEpochMs)}. Restoring replaces everything on this phone with it." }
                                .onFailure { message = context.getString(com.diniy.duit.R.string.t_couldn_t_open_this_backup_check_th_83ac) }
                            busy = false
                        }
                    })
                } else {
                    confirmText?.let { Caption(it) }
                    PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_replace_my_data_with_this_backup), enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                        val b = pending ?: return@PrismaticButton
                        busy = true
                        scope.launch { runCatching { c.backupRestoreCoordinator.restoreBackupAtomically(b) }.onSuccess { message = context.getString(com.diniy.duit.R.string.t_restored_12cb); restoreTarget = null; pending = null }.onFailure { message = it.message ?: "Restore failed; your data was not changed." }; busy = false }
                    })
                }
                PrismaticButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_cancel), variant = PrismaticButtonVariant.Ghost, modifier = Modifier.fillMaxWidth(), onClick = { restoreTarget = null; pending = null })
            }
        }
    }
}
