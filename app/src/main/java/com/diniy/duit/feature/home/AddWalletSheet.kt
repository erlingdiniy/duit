package com.diniy.duit.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import com.diniy.duit.core.ui.components.PrismaticButton
import com.diniy.duit.core.ui.components.PrismaticButtonVariant
import com.diniy.duit.core.ui.components.PrismaticModalBottomSheet
import com.diniy.duit.core.ui.components.PrismaticMoneyField
import com.diniy.duit.core.ui.components.PrismaticTextField
import com.diniy.duit.domain.model.PrismaticAccentToken
import com.diniy.duit.domain.model.WalletType

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddWalletSheet(
    onSaveWallet: (
        name: String,
        type: WalletType,
        openingBalanceInput: String,
        excludeFromSafeToSpend: Boolean,
        includeInTotalBalance: Boolean,
        accent: PrismaticAccentToken,
        onValidationError: (String) -> Unit
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var selectedType by rememberSaveable { mutableStateOf(WalletType.BANK) }
    var openingBalance by rememberSaveable { mutableStateOf("") }
    var excludeFromSafe by rememberSaveable { mutableStateOf(false) }
    var includeInTotal by rememberSaveable { mutableStateOf(true) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var isSaving by rememberSaveable { mutableStateOf(false) }

    val effectiveExcludedFromSafe = excludeFromSafe || selectedType == WalletType.SAVINGS || !includeInTotal

    PrismaticModalBottomSheet(
        title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_add_wallet),
        subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_track_balances_in_malaysian_ringgit_),
        onDismissRequest = { if (!isSaving) onDismiss() }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            PrismaticTextField(
                value = name,
                onValueChange = {
                    name = it
                    errorMessage = null
                },
                label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_wallet_name),
                placeholder = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_e_g_maybank_savings_cash_tng)
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_wallet_type),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WalletType.entries.forEach { walletType ->
                        FilterChip(
                            selected = selectedType == walletType,
                            onClick = { selectedType = walletType },
                            label = { Text(com.diniy.duit.core.locale.tr(walletType.displayName)) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                Text(
                    text = androidx.compose.ui.res.stringResource(
                        when (selectedType) {
                            WalletType.CASH -> com.diniy.duit.R.string.wallet_desc_cash
                            WalletType.BANK -> com.diniy.duit.R.string.wallet_desc_bank
                            WalletType.EWALLET -> com.diniy.duit.R.string.wallet_desc_ewallet
                            WalletType.SAVINGS -> com.diniy.duit.R.string.wallet_desc_savings
                        }
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            PrismaticMoneyField(
                value = openingBalance,
                onValueChange = {
                    openingBalance = it
                    errorMessage = null
                },
                label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_opening_balance),
                supportingText = "Optional starting balance. Leave blank to start at RM 0.00.",
                errorText = errorMessage
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(
                        value = includeInTotal,
                        role = Role.Checkbox,
                        onValueChange = { includeInTotal = it }
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = includeInTotal,
                    onCheckedChange = null
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_include_in_total_balance),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_uncheck_to_keep_this_wallet_hidden_f),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(
                        value = effectiveExcludedFromSafe,
                        enabled = selectedType != WalletType.SAVINGS && includeInTotal,
                        role = Role.Checkbox,
                        onValueChange = { excludeFromSafe = it }
                    )
                    .semantics {
                        toggleableState = if (effectiveExcludedFromSafe) ToggleableState.On else ToggleableState.Off
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = effectiveExcludedFromSafe,
                    onCheckedChange = null,
                    enabled = selectedType != WalletType.SAVINGS && includeInTotal
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_exclude_from_safe_to_spend),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_savings_vaults_are_automatically_hel),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PrismaticButton(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_cancel),
                    onClick = onDismiss,
                    enabled = !isSaving,
                    variant = PrismaticButtonVariant.Secondary,
                    modifier = Modifier.weight(1f)
                )
                PrismaticButton(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_save_wallet),
                    enabled = !isSaving,
                    isLoading = isSaving,
                    onClick = {
                        if (isSaving) return@PrismaticButton
                        isSaving = true
                        val accent = when (selectedType) {
                            WalletType.BANK -> PrismaticAccentToken.AQUA
                            WalletType.EWALLET -> PrismaticAccentToken.LAVENDER
                            WalletType.SAVINGS -> PrismaticAccentToken.SKY_BLUE
                            WalletType.CASH -> PrismaticAccentToken.PEACH
                        }
                        onSaveWallet(
                            name,
                            selectedType,
                            openingBalance,
                            effectiveExcludedFromSafe,
                            includeInTotal,
                            accent
                        ) { err ->
                            isSaving = false
                            errorMessage = err
                        }
                    },
                    variant = PrismaticButtonVariant.Primary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
