package com.diniy.duit.feature.settings

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.diniy.duit.backup.BackupCryptoEngine
import com.diniy.duit.core.ui.components.GlassCardTier
import com.diniy.duit.core.ui.components.PrismaticButton
import com.diniy.duit.core.ui.components.PrismaticButtonVariant
import com.diniy.duit.core.ui.components.PrismaticGlassCard
import com.diniy.duit.core.ui.theme.LocalPrismaticGlass
import com.diniy.duit.core.util.DateTimeFormatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private enum class ProtectedAction {
    CREATE_BACKUP,
    RESTORE_CONFIRM,
    EXPORT_TRANSACTIONS_CSV,
    EXPORT_ALL_CSV,
    DELETE_ALL_DATA
}

@Composable
internal fun BackupAndRestoreScreen(
    uiState: SettingsHubUiState,
    onBack: () -> Unit,
    onVerifyPin: suspend (String) -> Boolean,
    viewModel: SettingsViewModel
) {
    val glass = LocalPrismaticGlass.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pendingBackupBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pendingCsvText by remember { mutableStateOf<String?>(null) }
    var showCreatePasswordDialog by rememberSaveable { mutableStateOf(false) }
    var pendingCsvWarningFull by remember { mutableStateOf<Boolean?>(null) }
    var authChallengeAction by remember { mutableStateOf<ProtectedAction?>(null) }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val bytes = pendingBackupBytes
        pendingBackupBytes = null
        if (uri != null && bytes != null) {
            scope.launch {
                runCatching { writeBytesToUri(context, uri, bytes) }
                    .onSuccess { viewModel.notifyBackupWritten(resolveDisplayName(context, uri)) }
                    .onFailure { viewModel.reportError(it.message ?: "Unable to write backup file.") }
            }
        }
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching { readBytesFromUri(context, uri) }
                    .onSuccess { raw -> viewModel.inspectSelectedBackup(raw, resolveDisplayName(context, uri)) }
                    .onFailure { viewModel.reportError(it.message ?: "Unable to read selected file.") }
            }
        }
    }

    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val csv = pendingCsvText
        pendingCsvText = null
        if (uri != null && csv != null) {
            scope.launch {
                runCatching { writeBytesToUri(context, uri, csv.toByteArray(StandardCharsets.UTF_8)) }
                    .onSuccess { viewModel.notifyCsvWritten(resolveDisplayName(context, uri)) }
                    .onFailure { viewModel.reportError(it.message ?: "Unable to save CSV file.") }
            }
        }
    }

    fun executeProtected(action: ProtectedAction) {
        when (action) {
            ProtectedAction.CREATE_BACKUP -> showCreatePasswordDialog = true
            ProtectedAction.RESTORE_CONFIRM -> viewModel.confirmRestoreBackup()
            ProtectedAction.EXPORT_TRANSACTIONS_CSV -> viewModel.buildCsvExport(includeAllRecords = false) { csv ->
                pendingCsvText = csv
                createCsvLauncher.launch("duit-transactions-${timestampSuffix()}.csv")
            }
            ProtectedAction.EXPORT_ALL_CSV -> viewModel.buildCsvExport(includeAllRecords = true) { csv ->
                pendingCsvText = csv
                createCsvLauncher.launch("duit-ledger-${timestampSuffix()}.csv")
            }
            ProtectedAction.DELETE_ALL_DATA -> Unit
        }
    }

    fun gateOrExecute(action: ProtectedAction) {
        if (uiState.securityState.isAppLockEnabled) {
            authChallengeAction = action
        } else {
            executeProtected(action)
        }
    }

    SettingsPageScaffold(
        title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_backup_restore),
        subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_encrypted_local_backups_duitbackup_p),
        onBack = onBack,
        statusMessage = uiState.statusMessage,
        errorMessage = uiState.errorMessage,
        onClearFeedback = viewModel::clearFeedback
    ) {
        item(key = "encrypted_backup_card") {
            PrismaticGlassCard(modifier = Modifier.fillMaxWidth(), tier = GlassCardTier.Elevated, accentTint = glass.aquaAccent) {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_encrypted_local_backup), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_uses_pbkdf2withhmacsha256_x_iterat_a21f, BackupCryptoEngine.DEFAULT_ITERATIONS),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                PrismaticButton(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_create_encrypted_backup),
                    onClick = { gateOrExecute(ProtectedAction.CREATE_BACKUP) },
                    enabled = !uiState.isBusy,
                    variant = PrismaticButtonVariant.Primary
                )
            }
        }

        item(key = "restore_card") {
            PrismaticGlassCard(modifier = Modifier.fillMaxWidth(), tier = GlassCardTier.Standard, accentTint = glass.lavenderAccent) {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_restore_from_backup), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_validates_file_structure_decrypts_wi),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                PrismaticButton(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_select_backup_file),
                    onClick = { openBackupLauncher.launch(arrayOf("*/*")) },
                    enabled = !uiState.isBusy,
                    variant = PrismaticButtonVariant.Secondary
                )
            }
        }

        item(key = "csv_export_card") {
            PrismaticGlassCard(modifier = Modifier.fillMaxWidth(), tier = GlassCardTier.Standard, accentTint = glass.peachAccent) {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_csv_export_unencrypted), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_warning_csv_exports_are_saved_as_une),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrismaticButton(
                        text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_transactions_csv),
                        onClick = { pendingCsvWarningFull = false },
                        enabled = !uiState.isBusy,
                        variant = PrismaticButtonVariant.Secondary
                    )
                    PrismaticButton(
                        text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_full_ledger_csv),
                        onClick = { pendingCsvWarningFull = true },
                        enabled = !uiState.isBusy,
                        variant = PrismaticButtonVariant.Ghost
                    )
                }
            }
        }
    }

    if (showCreatePasswordDialog) {
        BackupPasswordCreateDialog(
            onDismiss = { showCreatePasswordDialog = false },
            onConfirm = { password ->
                showCreatePasswordDialog = false
                viewModel.buildEncryptedBackup(password) { bytes ->
                    pendingBackupBytes = bytes
                    createBackupLauncher.launch("duit-backup-${timestampSuffix()}.duitbackup")
                }
            }
        )
    }

    BackupRestoreDialogsHost(
        uiState = uiState,
        onCancel = viewModel::cancelRestoreFlow,
        onDecrypt = { pwd -> viewModel.decryptSelectedBackup(pwd) },
        onConfirmRestore = { gateOrExecute(ProtectedAction.RESTORE_CONFIRM) }
    )

    pendingCsvWarningFull?.let { fullExport ->
        AlertDialog(
            onDismissRequest = { pendingCsvWarningFull = null },
            title = { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_unencrypted_csv_export_warning)) },
            text = {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_csv_files_are_not_encrypted_or_passw))
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingCsvWarningFull = null
                    gateOrExecute(if (fullExport) ProtectedAction.EXPORT_ALL_CSV else ProtectedAction.EXPORT_TRANSACTIONS_CSV)
                }) { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_continue_export)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingCsvWarningFull = null }) { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_cancel)) }
            }
        )
    }

    authChallengeAction?.let { action ->
        PinChallengeDialog(
            title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_confirm_your_app_pin),
            subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_enter_your_6_digit_app_lock_pin_befo),
            onVerifyPin = onVerifyPin,
            onVerified = {
                authChallengeAction = null
                executeProtected(action)
            },
            onDismiss = { authChallengeAction = null }
        )
    }
}

@Composable
internal fun DataManagementScreen(
    uiState: SettingsHubUiState,
    onBack: () -> Unit,
    onVerifyPin: suspend (String) -> Boolean,
    viewModel: SettingsViewModel
) {
    val glass = LocalPrismaticGlass.current
    val summary = uiState.storageSummary
    var showConfirmResetPrefs by rememberSaveable { mutableStateOf(false) }
    var showConfirmClearTemp by rememberSaveable { mutableStateOf(false) }
    var showConfirmDeleteAll by rememberSaveable { mutableStateOf(false) }
    var showPinForDelete by rememberSaveable { mutableStateOf(false) }

    SettingsPageScaffold(
        title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_data_management),
        subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_local_storage_summary_preference_res),
        onBack = onBack,
        statusMessage = uiState.statusMessage,
        errorMessage = uiState.errorMessage,
        onClearFeedback = viewModel::clearFeedback
    ) {
        item(key = "storage_info") {
            PrismaticGlassCard(modifier = Modifier.fillMaxWidth(), tier = GlassCardTier.Elevated, accentTint = glass.skyBlueAccent) {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_local_storage_summary), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "• Wallets: ${summary.walletCount}\n" +
                        "• Transactions: ${summary.transactionCount}\n" +
                        "• Commitments: ${summary.commitmentCount}\n" +
                        "• PayLater Plans: ${summary.payLaterPlanCount} · Debts: ${summary.debtCount}\n" +
                        "• Savings Goals: ${summary.savingsGoalCount} · Budgets: ${summary.budgetCount}\n" +
                        "• Commissions: ${summary.commissionCount} · Salary Cycles: ${summary.salaryCycleCount}\n" +
                        "• Notification History Entries: ${summary.notificationHistoryCount}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "preferences_reset_card") {
            PrismaticGlassCard(modifier = Modifier.fillMaxWidth(), tier = GlassCardTier.Standard, accentTint = glass.aquaAccent) {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_non_destructive_resets), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_reset_visual_dashboard_financial_and),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrismaticButton(
                        text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_restore_default_preferences),
                        onClick = { showConfirmResetPrefs = true },
                        enabled = !uiState.isBusy,
                        variant = PrismaticButtonVariant.Secondary
                    )
                    PrismaticButton(
                        text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_clear_history_cache),
                        onClick = { showConfirmClearTemp = true },
                        enabled = !uiState.isBusy,
                        variant = PrismaticButtonVariant.Ghost
                    )
                }
            }
        }

        item(key = "delete_financial_card") {
            PrismaticGlassCard(modifier = Modifier.fillMaxWidth(), tier = GlassCardTier.Standard, accentTint = glass.peachAccent) {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_delete_all_financial_data), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_permanently_erases_all_wallets_trans),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                PrismaticButton(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_delete_all_financial_data),
                    onClick = { showConfirmDeleteAll = true },
                    enabled = !uiState.isBusy,
                    variant = PrismaticButtonVariant.Secondary
                )
            }
        }
    }

    if (showConfirmResetPrefs) {
        AlertDialog(
            onDismissRequest = { showConfirmResetPrefs = false },
            title = { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_restore_default_preferences_f6f10)) },
            text = { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_resets_theme_glass_motion_dashboard_)) },
            confirmButton = {
                TextButton(onClick = {
                    showConfirmResetPrefs = false
                    viewModel.restoreDefaultPreferences()
                }) { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_restore_defaults)) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmResetPrefs = false }) { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_cancel)) }
            }
        )
    }

    if (showConfirmClearTemp) {
        AlertDialog(
            onDismissRequest = { showConfirmClearTemp = false },
            title = { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_clear_notification_history)) },
            text = { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_removes_delivered_reminder_logs_from)) },
            confirmButton = {
                TextButton(onClick = {
                    showConfirmClearTemp = false
                    viewModel.clearNonEssentialData()
                }) { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_clear)) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmClearTemp = false }) { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_cancel)) }
            }
        )
    }

    if (showConfirmDeleteAll) {
        var acknowledged by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showConfirmDeleteAll = false },
            title = { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_delete_all_financial_data_67d1b)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_this_permanently_wipes_all_wallets_t))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = acknowledged, onCheckedChange = { acknowledged = it })
                        Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_i_understand_all_financial_data_will), style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = acknowledged,
                    onClick = {
                        showConfirmDeleteAll = false
                        if (uiState.securityState.isAppLockEnabled) {
                            showPinForDelete = true
                        } else {
                            viewModel.deleteAllFinancialData()
                        }
                    }
                ) { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_delete_everything), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDeleteAll = false }) { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_cancel)) }
            }
        )
    }

    if (showPinForDelete) {
        PinChallengeDialog(
            title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_authorize_financial_data_wipe),
            subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_enter_your_6_digit_app_lock_pin_to_c),
            onVerifyPin = onVerifyPin,
            onVerified = {
                showPinForDelete = false
                viewModel.deleteAllFinancialData()
            },
            onDismiss = { showPinForDelete = false }
        )
    }
}

@Composable
private fun BackupPasswordCreateDialog(
    onDismiss: () -> Unit,
    onConfirm: (CharArray) -> Unit
) {
    var pwd by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_encrypt_backup)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Choose a strong password (minimum ${BackupCryptoEngine.MIN_PASSWORD_LENGTH} characters). Without this password, the backup cannot be decrypted.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = pwd,
                    onValueChange = { pwd = it; error = null },
                    label = { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_backup_password)) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = confirm,
                    onValueChange = { confirm = it; error = null },
                    label = { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_confirm_password)) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
                if (error != null) {
                    Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                when {
                    pwd.length < BackupCryptoEngine.MIN_PASSWORD_LENGTH ->
                        error = "Use at least ${BackupCryptoEngine.MIN_PASSWORD_LENGTH} characters."
                    pwd != confirm ->
                        error = "Passwords do not match."
                    else -> onConfirm(pwd.toCharArray())
                }
            }) { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_choose_destination)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_cancel)) }
        }
    )
}

@Composable
internal fun BackupRestoreDialogsHost(
    uiState: SettingsHubUiState,
    onCancel: () -> Unit,
    onDecrypt: (CharArray) -> Unit,
    onConfirmRestore: () -> Unit,
    isQaPreview: Boolean = false
) {
    val glass = LocalPrismaticGlass.current
    when (val stage = uiState.restoreStage) {
        RestoreStage.Idle -> Unit
        is RestoreStage.AwaitingPassword -> {
            BackupPasswordUnlockDialog(
                fileName = stage.fileName,
                createdAtLabel = DateTimeFormatters.formatTimestamp(stage.header.createdAtEpochMs),
                schemaVersion = stage.header.dbSchemaVersion,
                errorMessage = uiState.errorMessage,
                onDismiss = onCancel,
                onDecrypt = onDecrypt
            )
        }
        is RestoreStage.PreviewReady -> {
            val preview = stage.bundle.preview
            AlertDialog(
                onDismissRequest = onCancel,
                title = { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_confirm_backup_restore)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "File: ${stage.fileName}\n" +
                                "Created: ${DateTimeFormatters.formatTimestamp(preview.createdAtEpochMs)}\n" +
                                "Format v${preview.formatVersion} · Schema v${preview.dbSchemaVersion}"
                        )
                        HorizontalDivider(color = glass.glassBorderSubtle)
                        Text(
                            "• Wallets: ${preview.walletCount}\n" +
                                "• Transactions: ${preview.transactionCount}\n" +
                                "• Commitments: ${preview.commitmentCount}\n" +
                                "• PayLater Plans: ${preview.payLaterPlanCount}\n" +
                                "• Debts: ${preview.debtCount}\n" +
                                "• Savings Goals: ${preview.savingsGoalCount}\n" +
                                "• Budgets: ${preview.budgetCount} · Commissions: ${preview.commissionCount}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            if (isQaPreview) {
                                androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.welcome_qa_restore_preview)
                            } else {
                                "Warning: Restoring replaces all current financial records atomically. Current device PIN and biometric settings remain preserved."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isQaPreview) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = onConfirmRestore) {
                        Text(
                            text = androidx.compose.ui.res.stringResource(
                                if (isQaPreview) com.diniy.duit.R.string.t_continue_export else com.diniy.duit.R.string.t_restore_replace
                            ),
                            color = if (isQaPreview) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = onCancel) { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_cancel)) }
                }
            )
        }
    }
}

@Composable
internal fun BackupPasswordUnlockDialog(
    fileName: String,
    createdAtLabel: String,
    schemaVersion: Int,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onDecrypt: (CharArray) -> Unit
) {
    var pwd by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_decrypt_backup)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "$fileName\nCreated $createdAtLabel · Schema v$schemaVersion",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = pwd,
                    onValueChange = { pwd = it },
                    label = { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_backup_password)) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
                if (errorMessage != null) {
                    Text(errorMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onDecrypt(pwd.toCharArray()) }, enabled = pwd.isNotEmpty()) {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_unlock_preview))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_cancel)) }
        }
    )
}

@Composable
private fun PinChallengeDialog(
    title: String,
    subtitle: String,
    onVerifyPin: suspend (String) -> Boolean,
    onVerified: () -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        if (it.length <= 6 && it.all { ch -> ch.isDigit() }) {
                            pin = it
                            error = null
                        }
                    },
                    label = { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_6_digit_app_pin)) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true
                )
                if (error != null) {
                    Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = pin.length == 6 && !busy,
                onClick = {
                    busy = true
                    scope.launch {
                        val ok = onVerifyPin(pin)
                        busy = false
                        if (ok) onVerified() else error = "Incorrect PIN. Try again."
                    }
                }
            ) { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_verify)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_cancel)) }
        }
    )
}

private suspend fun writeBytesToUri(context: Context, uri: Uri, bytes: ByteArray) = withContext(Dispatchers.IO) {
    context.contentResolver.openOutputStream(uri)?.use { out ->
        out.write(bytes)
        out.flush()
    } ?: error("Unable to open destination file for writing.")
}

internal suspend fun readBytesFromUri(context: Context, uri: Uri): ByteArray = withContext(Dispatchers.IO) {
    // Declared size may be missing or wrong; readBoundedBackup enforces the limit while reading too.
    val declaredSize = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
            val idx = c.getColumnIndex(OpenableColumns.SIZE)
            if (c.moveToFirst() && idx >= 0 && !c.isNull(idx)) c.getLong(idx) else null
        }
    }.getOrNull()
    context.contentResolver.openInputStream(uri)?.use { input ->
        BackupCryptoEngine.readBoundedBackup(input, declaredSize)
    } ?: error("Unable to read selected file.")
}

internal fun resolveDisplayName(context: Context, uri: Uri): String {
    val cursor = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
    cursor?.use {
        if (it.moveToFirst()) {
            val idx = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) return it.getString(idx) ?: uri.lastPathSegment ?: "backup"
        }
    }
    return uri.lastPathSegment ?: "backup"
}

private fun timestampSuffix(): String =
    LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmm"))
