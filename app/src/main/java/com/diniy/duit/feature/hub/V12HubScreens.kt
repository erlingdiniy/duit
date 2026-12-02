package com.diniy.duit.feature.hub

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.diniy.duit.DuitApplication
import com.diniy.duit.core.currency.MyrFormatter
import com.diniy.duit.core.ui.components.PrismaticButton
import com.diniy.duit.core.ui.components.PrismaticButtonVariant
import com.diniy.duit.core.ui.components.PrismaticMoneyField
import com.diniy.duit.core.ui.components.PrismaticTextField
import com.diniy.duit.core.ui.components.SpatialGlassCard
import com.diniy.duit.core.ui.components.SpatialGlassSection
import com.diniy.duit.core.ui.state.LocalPrivacySettings
import com.diniy.duit.core.ui.state.PrivacyMask
import com.diniy.duit.core.ui.theme.SpatialTheme
import com.diniy.duit.data.local.entity.AssetEntity
import com.diniy.duit.domain.automation.AutomationMode
import com.diniy.duit.domain.automation.Direction
import com.diniy.duit.domain.automation.Providers
import com.diniy.duit.domain.intelligence.FinancialIntelligence
import com.diniy.duit.domain.model.DebtDirection
import com.diniy.duit.domain.model.TransactionType
import com.diniy.duit.domain.wealth.AssetType
import com.diniy.duit.domain.wealth.NetWorthCalculator
import com.diniy.duit.notifications.DuitNotificationListener
import java.time.LocalDate
import kotlinx.coroutines.launch

@Composable
private fun container() = (LocalContext.current.applicationContext as DuitApplication).container

@Composable
private fun money(sen: Long): String = PrivacyMask.formatBalance(sen, LocalPrivacySettings.current)

@Composable
private fun Caption(text: String) =
    Text(text, style = SpatialTheme.typography.caption, color = SpatialTheme.colors.secondaryText)

// ---------------- Financial Health ----------------

internal fun LazyListScope.healthTool() = item(key = "health") {
    val c = container()
    val wallets by c.walletRepository.observeActiveWallets().collectAsState(initial = emptyList())
    val txs by c.transactionRepository.observeTransactions().collectAsState(initial = emptyList())
    val debts by c.obligationRepository.observeDebts().collectAsState(initial = emptyList())
    val payLater by c.obligationRepository.observePayLaterPlans().collectAsState(initial = emptyList())
    val now = remember { System.currentTimeMillis() }
    val liquid = wallets.filter { it.isIncludedInTotalBalance && !it.isExcludedFromSafeToSpend }.sumOf { it.balanceSen }
    val monthlyDebt = debts.filter { !it.isArchived && it.direction == DebtDirection.I_OWE }.sumOf { it.scheduledRepaymentSen ?: 0L } +
        payLater.filter { !it.isArchived && it.instalmentCount > 0 && it.paidSen < it.purchaseAmountSen + it.feeOrInterestSen }
            .sumOf { (it.purchaseAmountSen + it.feeOrInterestSen) / it.instalmentCount }
    val score = remember(txs, liquid, monthlyDebt) { FinancialIntelligence.healthScore(txs, liquid, monthlyDebt, now) }
    val forecast = remember(txs, liquid, monthlyDebt) { FinancialIntelligence.cashFlowForecast(txs, liquid, monthlyDebt, now) }
    val anomalies = remember(txs) { FinancialIntelligence.anomalies(txs, LocalDate.now()) }
    val recurring = remember(txs) { FinancialIntelligence.recurring(txs) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!score.hasEnoughData) {
            ResultCard("Health Score", listOf("Status" to "Not enough history"), note = "Record at least 30 days of income and spending to see your score.")
        } else {
            ResultCard(
                "Health Score ${score.score} / 100",
                score.factors.map { it.name to "${it.points} / ${it.maxPoints}" },
                note = score.factors.joinToString("\n") { "• ${it.explanation}" }
            )
        }
        ResultCard(
            "Next 30 days (projection)",
            listOf(
                "Everyday money today" to money(forecast.startSen),
                "Average daily net" to money(forecast.avgDailyNetSen),
                "Known repayments" to money(monthlyDebt),
                "Projected in 30 days" to money(forecast.endSen)
            ),
            note = "A trend projection from your last 90 days, not a promise. Transfers between wallets are ignored."
        )
        if (anomalies.isEmpty()) {
            ResultCard("Unusual spending", listOf("This month" to "Nothing unusual"))
        } else {
            ResultCard(
                "Unusual spending",
                anomalies.take(5).map { it.category to "${money(it.thisMonthSen)} vs ${money(it.usualSen)}" },
                note = "Categories over 150% of your 3-month average."
            )
        }
        if (recurring.isEmpty()) {
            ResultCard("Recurring & subscriptions", listOf("Found" to "None yet"), note = "Payments with the same name seen 3+ times about a month apart show here.")
        } else {
            ResultCard(
                "Recurring & subscriptions",
                recurring.take(8).map { (if (it.isSubscription) "${it.title} · subscription" else it.title) to "${money(it.typicalSen)}/mo" },
                note = "Monthly total ${money(recurring.sumOf { it.typicalSen })}. Next dates are estimates."
            )
        }
    }
}

// ---------------- Net Worth ----------------

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.netWorthTool() = item(key = "networth") {
    val c = container()
    val scope = rememberCoroutineScope()
    val wallets by c.walletRepository.observeWallets().collectAsState(initial = emptyList())
    val assets by c.wealthRepository.observeAssets().collectAsState(initial = emptyList())
    val debts by c.obligationRepository.observeDebts().collectAsState(initial = emptyList())
    val payLater by c.obligationRepository.observePayLaterPlans().collectAsState(initial = emptyList())
    val nw = NetWorthCalculator.compute(wallets, assets, debts, payLater)

    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showForm by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf(AssetType.EPF.name) }
    var value by rememberSaveable { mutableStateOf("") }
    var invested by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    fun edit(a: AssetEntity?) {
        editingId = a?.id; name = a?.name.orEmpty(); type = a?.type ?: AssetType.EPF.name
        value = a?.let { MyrFormatter.formatInputValue(it.valueSen) }.orEmpty()
        invested = a?.investedSen?.let { MyrFormatter.formatInputValue(it) }.orEmpty()
        error = null; showForm = true
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ResultCard(
            "Net worth ${money(nw.netWorthSen)}",
            listOf(
                "Wallets" to money(nw.cashSen),
                "Assets" to money(nw.assetsSen),
                "Owed to you" to money(nw.receivablesSen),
                "Debts & PayLater" to (if (nw.liabilitiesSen > 0) "-" else "") + money(nw.liabilitiesSen),
                "Unrealised gain" to money(nw.unrealisedGainSen)
            ),
            note = "Assets are values you enter. Wallets and debts come from your records, each counted once."
        )
        nw.byGroupSen.forEach { (group, total) ->
            SpatialGlassSection(title = "$group · ${money(total)}") {
                SpatialGlassCard(modifier = Modifier.fillMaxWidth()) {
                    assets.filter { AssetType.from(it.type).group == group }.forEach { a ->
                        val gain = a.investedSen?.let { a.valueSen - it }
                        HubRow(a.name, "${AssetType.from(a.type).label} · ${money(a.valueSen)}" + (gain?.let { " · gain ${money(it)}" } ?: "")) { edit(a) }
                    }
                }
            }
        }
        if (!showForm) {
            PrismaticButton(text = "Add asset", onClick = { edit(null) }, modifier = Modifier.fillMaxWidth())
        } else {
            InputsCard {
                Text(if (editingId == null) "New asset" else "Update asset", style = SpatialTheme.typography.cardTitle, color = SpatialTheme.colors.primaryText)
                PrismaticTextField(name, { name = it.take(60) }, "Name (e.g. KWSP Akaun 1)")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AssetType.entries.forEach { t ->
                        PrismaticButton(
                            text = t.label,
                            onClick = { type = t.name },
                            variant = if (type == t.name) PrismaticButtonVariant.Primary else PrismaticButtonVariant.Ghost
                        )
                    }
                }
                PrismaticMoneyField(value, { value = it }, "Current value")
                PrismaticMoneyField(invested, { invested = it }, "Total put in (optional)", supportingText = "Used to show gain or loss")
                error?.let { Text(it, color = SpatialTheme.colors.coral, style = SpatialTheme.typography.caption) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrismaticButton(text = "Save", modifier = Modifier.weight(1f), onClick = {
                        val v = sen(value)
                        if (name.isBlank() || v == null) { error = "Enter a name and a value."; return@PrismaticButton }
                        scope.launch {
                            runCatching { c.wealthRepository.saveAsset(editingId, name, AssetType.from(type), v, sen(invested), "") }
                                .onSuccess { showForm = false }.onFailure { error = it.message }
                        }
                    })
                    if (editingId != null) {
                        PrismaticButton(text = "Delete", variant = PrismaticButtonVariant.Ghost, modifier = Modifier.weight(1f), onClick = {
                            val id = editingId ?: return@PrismaticButton
                            scope.launch { c.wealthRepository.deleteAsset(id); showForm = false }
                        })
                    }
                    PrismaticButton(text = "Cancel", variant = PrismaticButtonVariant.Ghost, modifier = Modifier.weight(1f), onClick = { showForm = false })
                }
            }
        }
        Caption("duit. does not connect to KWSP, PNB, Tabung Haji or brokers. Update values yourself when your statement arrives.")
    }
}

// ---------------- Smart Automation ----------------

private fun hasNotificationAccess(context: Context): Boolean {
    val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: return false
    val me = ComponentName(context, DuitNotificationListener::class.java)
    return flat.split(":").any { ComponentName.unflattenFromString(it) == me }
}

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.automationTool() = item(key = "automation") {
    val c = container()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = c.automationRepository
    val mode by repo.mode.collectAsState()
    val pending by repo.observePending().collectAsState(initial = emptyList())
    val rules by repo.observeRules().collectAsState(initial = emptyList())
    val wallets by c.walletRepository.observeActiveWallets().collectAsState(initial = emptyList())
    val categories by c.categoryRepository.observeCategories().collectAsState(initial = emptyList())
    var access by remember { mutableStateOf(hasNotificationAccess(context)) }
    val lifecycle = LocalLifecycleOwner.current
    LaunchedEffect(lifecycle) { lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { access = hasNotificationAccess(context) } }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        InputsCard {
            Text("Recording mode", style = SpatialTheme.typography.cardTitle, color = SpatialTheme.colors.primaryText)
            AutomationMode.entries.forEach { m ->
                PrismaticButton(
                    text = m.label,
                    onClick = { repo.setMode(m) },
                    variant = if (mode == m) PrismaticButtonVariant.Primary else PrismaticButtonVariant.Ghost,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Caption(mode.description)
            if (mode != AutomationMode.OFF) {
                Caption(if (access) "Notification access is on." else "Notification access is off. duit. can't see payments until you allow it.")
                PrismaticButton(
                    text = if (access) "Manage notification access" else "Allow notification access",
                    variant = PrismaticButtonVariant.Secondary,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                )
            }
            Caption("Only notifications from the apps below are read, on this phone only. OTP, TAC and password messages are ignored, and message text is never stored.")
        }

        SpatialGlassSection(title = "Automation Inbox · ${pending.size}") {
            if (pending.isEmpty()) Caption("Nothing to review.")
            pending.forEach { item ->
                var walletIndex by rememberSaveable(item.id) {
                    mutableStateOf(wallets.indexOfFirst { it.id == item.suggestedWalletId }.coerceAtLeast(0))
                }
                val type = if (item.direction == Direction.INCOME.name) TransactionType.INCOME else TransactionType.EXPENSE
                val typed = categories.filter { it.type == type && !it.isArchived }
                var categoryId by rememberSaveable(item.id) { mutableStateOf(item.suggestedCategoryId) }
                SpatialGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val sign = if (type == TransactionType.INCOME) "+" else "-"
                        Text("$sign${money(item.amountSen)} · ${item.merchant.ifBlank { "Unknown merchant" }}", style = SpatialTheme.typography.cardTitle, color = SpatialTheme.colors.primaryText)
                        Caption("${Providers.forKey(item.providerKey)?.displayName ?: item.providerKey} · confidence ${item.confidence}%")
                        val wallet = wallets.getOrNull(walletIndex)
                        PrismaticButton(
                            text = "Wallet: ${wallet?.name ?: "Add a wallet first"}",
                            variant = PrismaticButtonVariant.Ghost,
                            enabled = wallets.size > 1,
                            onClick = { walletIndex = (walletIndex + 1) % wallets.size },
                            modifier = Modifier.fillMaxWidth()
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            typed.forEach { cat ->
                                PrismaticButton(
                                    text = cat.name,
                                    onClick = { categoryId = cat.id },
                                    variant = if (categoryId == cat.id) PrismaticButtonVariant.Primary else PrismaticButtonVariant.Ghost
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrismaticButton(text = "Record", enabled = wallet != null, modifier = Modifier.weight(1f), onClick = {
                                val w = wallet ?: return@PrismaticButton
                                scope.launch { runCatching { repo.accept(item.id, w.id, categoryId) } }
                            })
                            PrismaticButton(text = "Dismiss", variant = PrismaticButtonVariant.Ghost, modifier = Modifier.weight(1f), onClick = {
                                scope.launch { repo.dismiss(item.id) }
                            })
                        }
                    }
                }
            }
        }

        if (rules.isNotEmpty()) {
            SpatialGlassSection(title = "Rules") {
                SpatialGlassCard(modifier = Modifier.fillMaxWidth()) {
                    rules.forEach { r ->
                        val cat = categories.firstOrNull { it.id == r.categoryId }?.name ?: "No category"
                        HubRow("\"${r.matchText}\" → $cat", if (r.source == "USER") "Your rule · tap to delete" else "Learned from your choices · tap to delete") {
                            scope.launch { repo.deleteRule(r.id) }
                        }
                    }
                }
            }
        }

        SpatialGlassSection(title = "Supported apps") {
            SpatialGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Providers.all.forEach { p ->
                        Caption("${p.displayName} · " + if (p.formatValidated) "Validated" else "Beta: format not yet validated on real notifications")
                    }
                }
            }
        }
    }
}
