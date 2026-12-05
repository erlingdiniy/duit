package com.diniy.duit.feature.home

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.diniy.duit.R
import com.diniy.duit.backup.AutoBackup
import com.diniy.duit.core.ui.components.SpatialGlassCard
import com.diniy.duit.core.ui.components.SpatialGlassTier
import com.diniy.duit.core.ui.components.candyPressable
import com.diniy.duit.core.ui.theme.SpatialTheme
import com.diniy.duit.domain.automation.AutomationMode
import com.diniy.duit.domain.model.OnboardingGoal
import com.diniy.duit.feature.notifications.ObservePermissionRefreshOnResume
import com.diniy.duit.notifications.DuitNotificationListener

private data class GettingStartedTask(
    val id: String,
    val icon: ImageVector,
    val titleRes: Int,
    val subtitleRes: Int,
    val priorityBoostGoals: Set<OnboardingGoal>,
    val onClick: () -> Unit
)

private fun hasListenerAccess(context: Context): Boolean {
    val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty()
    val me = ComponentName(context, DuitNotificationListener::class.java)
    return flat.split(":").any { ComponentName.unflattenFromString(it) == me }
}

/**
 * Contextual post-onboarding Getting Started checklist driven strictly by real application state.
 * Completed tasks drop out automatically, and the card disappears completely when dismissed,
 * when all setup items are complete, or for mature existing accounts.
 */
@Composable
fun GettingStartedChecklistCard(
    uiState: HomeUiState,
    onAddWallet: () -> Unit,
    onOpenCards: () -> Unit,
    onAddTransaction: () -> Unit,
    onOpenAutomation: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenSavings: () -> Unit,
    onOpenBackup: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (uiState.isSamplePreview || uiState.appSettings.gettingStartedDismissed) return

    val context = LocalContext.current
    var listenerOn by remember { mutableStateOf(hasListenerAccess(context)) }
    var backupConfigured by remember { mutableStateOf(AutoBackup.settings(context).enabled || AutoBackup.settings(context).lastSuccessMs > 0L) }
    ObservePermissionRefreshOnResume {
        listenerOn = hasListenerAccess(context)
        val s = AutoBackup.settings(context)
        backupConfigured = s.enabled || s.lastSuccessMs > 0L
    }

    // Never crowd established accounts that already actively use duit.
    val isMatureAccount = uiState.wallets.isNotEmpty() &&
        uiState.transactions.size >= 5 &&
        (uiState.hasBudgets || uiState.hasSavingsGoals)
    if (isMatureAccount) return

    val unfinished = buildList {
        if (uiState.wallets.isEmpty()) {
            add(GettingStartedTask("wallet", Icons.Rounded.AccountBalanceWallet, R.string.gs_task_wallet, R.string.gs_task_wallet_sub, setOf(OnboardingGoal.DAILY_SPENDING), onAddWallet))
        }
        if (uiState.cards.isEmpty()) {
            add(GettingStartedTask("card", Icons.Rounded.CreditCard, R.string.gs_task_card, R.string.gs_task_card_sub, setOf(OnboardingGoal.DAILY_SPENDING), onOpenCards))
        }
        if (uiState.transactions.isEmpty()) {
            add(GettingStartedTask("tx", Icons.AutoMirrored.Rounded.ReceiptLong, R.string.gs_task_tx, R.string.gs_task_tx_sub, setOf(OnboardingGoal.DAILY_SPENDING), onAddTransaction))
        }
        if (!listenerOn && uiState.automationMode == AutomationMode.OFF) {
            add(GettingStartedTask("auto", Icons.Rounded.AutoMode, R.string.gs_task_auto, R.string.gs_task_auto_sub, setOf(OnboardingGoal.AUTO_TRACK), onOpenAutomation))
        }
        if (!uiState.hasBudgets) {
            add(GettingStartedTask("budget", Icons.Rounded.PieChart, R.string.gs_task_budget, R.string.gs_task_budget_sub, setOf(OnboardingGoal.BUDGET_SAVE), onOpenBudgets))
        }
        if (!uiState.hasSavingsGoals) {
            add(GettingStartedTask("savings", Icons.Rounded.Savings, R.string.gs_task_savings, R.string.gs_task_savings_sub, setOf(OnboardingGoal.BUDGET_SAVE), onOpenSavings))
        }
        if (!backupConfigured) {
            add(GettingStartedTask("backup", Icons.Rounded.Backup, R.string.gs_task_backup, R.string.gs_task_backup_sub, emptySet(), onOpenBackup))
        }
    }

    if (unfinished.isEmpty()) return

    val selectedGoals = uiState.appSettings.onboardingGoals
    val prioritized = remember(unfinished, selectedGoals) {
        unfinished.sortedByDescending { task ->
            task.priorityBoostGoals.count { it in selectedGoals }
        }.take(4)
    }

    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography

    SpatialGlassCard(
        modifier = modifier.fillMaxWidth(),
        tier = SpatialGlassTier.Standard,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.gs_title), style = typography.cardTitle, color = colors.primaryText)
                Text(stringResource(R.string.gs_subtitle), style = typography.caption, color = colors.secondaryText)
            }
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.gs_hide), color = colors.secondaryText)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(top = 6.dp)) {
            prioritized.forEachIndexed { idx, task ->
                if (idx > 0) HorizontalDivider(color = colors.divider)
                val title = stringResource(task.titleRes)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .candyPressable(onClick = task.onClick, onClickLabel = title)
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = task.icon,
                        contentDescription = null,
                        tint = colors.primaryAction,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = typography.transactionDescription, color = colors.primaryText)
                        Text(stringResource(task.subtitleRes), style = typography.caption, color = colors.secondaryText)
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = colors.secondaryText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
