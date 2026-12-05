package com.diniy.duit.feature.hub

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.diniy.duit.DuitApplication
import com.diniy.duit.core.ui.components.SpatialGlassCard
import com.diniy.duit.core.ui.state.LocalPrivacySettings
import com.diniy.duit.core.ui.state.PrivacyMask
import com.diniy.duit.core.ui.theme.SpatialTheme
import com.diniy.duit.domain.intelligence.FinancialIntelligence
import com.diniy.duit.domain.model.DebtDirection
import com.diniy.duit.domain.wealth.NetWorthCalculator

/** Home 3.0 "Financial overview" module: net worth, health score and inbox count, one tap to the Financial Hub. */
@Composable
fun HomeFinancialOverviewCard(onOpenHub: () -> Unit) {
    val c = (LocalContext.current.applicationContext as DuitApplication).container
    val wallets by c.walletRepository.observeWallets().collectAsState(initial = emptyList())
    val assets by c.wealthRepository.observeAssets().collectAsState(initial = emptyList())
    val debts by c.obligationRepository.observeDebts().collectAsState(initial = emptyList())
    val payLater by c.obligationRepository.observePayLaterPlans().collectAsState(initial = emptyList())
    val txs by c.transactionRepository.observeTransactions().collectAsState(initial = emptyList())
    val pending by c.automationRepository.observePending().collectAsState(initial = emptyList())
    val privacy = LocalPrivacySettings.current
    val cardRows by c.cardRepository.dao.observeCards().collectAsState(initial = emptyList())
    val cardEntryRows by c.cardRepository.dao.observeEntries().collectAsState(initial = emptyList())
    val (cardOwed, cardDebtIds) = cardLiabilities(cardRows, cardEntryRows)
    val netWorth = NetWorthCalculator.compute(wallets, assets, debts, payLater, cardOwed, cardDebtIds).netWorthSen
    val liquid = wallets.filter { !it.isArchived && it.isIncludedInTotalBalance && !it.isExcludedFromSafeToSpend }.sumOf { it.balanceSen }
    val monthlyDebt = monthlyRepaymentsSen(debts, payLater)
    val now = remember { System.currentTimeMillis() }
    val health = remember(txs, liquid, monthlyDebt) { FinancialIntelligence.healthScore(txs, liquid, monthlyDebt, now) }

    SpatialGlassCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenHub, onClickLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_open_financial_hub_e3d1)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_financial_overview), style = SpatialTheme.typography.cardTitle, color = SpatialTheme.colors.primaryText, modifier = Modifier.semantics { heading() })
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Metric("Net worth", PrivacyMask.formatBalance(netWorth, privacy), Modifier.weight(1.6f))
            Metric("Health", if (health.hasEnoughData) "${health.score}/100" else "—", Modifier.weight(1f))
            Metric(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.ex_to_review_short), pending.size.toString(), Modifier.weight(1f))
        }
        Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_open_financial_hub_for_tools_and_cal), style = SpatialTheme.typography.caption, color = SpatialTheme.colors.secondaryText)
        }
    }
}

@Composable
private fun Metric(label: String, value: String, modifier: Modifier) {
    Column(modifier = modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = SpatialTheme.typography.caption, color = SpatialTheme.colors.secondaryText)
        Text(value, style = SpatialTheme.typography.transactionAmount, color = SpatialTheme.colors.primaryText, maxLines = 1)
    }
}
