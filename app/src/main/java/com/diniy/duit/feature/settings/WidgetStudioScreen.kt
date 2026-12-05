package com.diniy.duit.feature.settings

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.diniy.duit.DuitApplication
import com.diniy.duit.core.ui.components.SpatialButtonVariant
import com.diniy.duit.core.ui.components.SpatialGlassButton
import com.diniy.duit.core.ui.components.SpatialGlassCard
import com.diniy.duit.core.ui.components.SpatialGlassPill
import com.diniy.duit.core.ui.theme.SpatialTheme
import com.diniy.duit.widgets.DuitBalanceWidgetReceiver
import com.diniy.duit.widgets.DuitBudgetWidgetReceiver
import com.diniy.duit.widgets.DuitBuddyWidgetReceiver
import com.diniy.duit.widgets.DuitCommitmentsWidgetReceiver
import com.diniy.duit.widgets.DuitPaydayWidgetReceiver
import com.diniy.duit.widgets.DuitPrivacyWidgetReceiver
import com.diniy.duit.widgets.DuitPulseWidgetReceiver
import com.diniy.duit.widgets.DuitQuickAddWidgetReceiver
import com.diniy.duit.widgets.DuitSavingsGoalsWidgetReceiver
import com.diniy.duit.widgets.DuitSummaryWidgetReceiver
import com.diniy.duit.widgets.DuitUpcomingPaymentsWidgetReceiver
import com.diniy.duit.widgets.DuitWalletsWidgetReceiver
import com.diniy.duit.widgets.DuitWidgetsSnapshot

/** One entry in Widget Studio, tied to an existing Glance receiver (no new widget infrastructure). */
enum class StudioWidget(val title: String, val summary: String, val receiver: Class<*>, val featured: Boolean = true) {
    TOTAL_BALANCE("Total Balance", "All wallets at a glance", DuitWalletsWidgetReceiver::class.java),
    SAFE_TO_SPEND("Safe to Spend", "What you can spend this cycle", DuitBalanceWidgetReceiver::class.java),
    QUICK_ACTIONS("Quick Actions", "Add expense, income or transfer", DuitQuickAddWidgetReceiver::class.java),
    SAVINGS_GOALS("Savings Goals", "Progress toward your top goal", DuitSavingsGoalsWidgetReceiver::class.java),
    UPCOMING("Upcoming Commitments", "Your next bill and due date", DuitUpcomingPaymentsWidgetReceiver::class.java),
    MONTHLY_SPENDING("Monthly Spending", "Income vs spending this cycle", DuitSummaryWidgetReceiver::class.java),
    WEEKLY_PULSE("Spending Pulse", "Last 7 days of spending", DuitPulseWidgetReceiver::class.java, featured = false),
    BUDGET("Budget", "Your tightest budget", DuitBudgetWidgetReceiver::class.java, featured = false),
    PAYDAY("Payday", "Days until salary", DuitPaydayWidgetReceiver::class.java, featured = false),
    COMMITMENTS("Commitments", "Bills settled this cycle", DuitCommitmentsWidgetReceiver::class.java, featured = false),
    BUDDY("Money Buddy", "A friendly daily nudge", DuitBuddyWidgetReceiver::class.java, featured = false),
    PRIVACY("Privacy", "Amounts-hidden status", DuitPrivacyWidgetReceiver::class.java, featured = false)
}

/** Asks the launcher to pin [widget]. Returns false when the launcher cannot pin widgets. */
internal fun requestPinWidget(context: Context, widget: StudioWidget): Boolean {
    val manager = AppWidgetManager.getInstance(context)
    if (!manager.isRequestPinAppWidgetSupported) return false
    return manager.requestPinAppWidget(ComponentName(context, widget.receiver), null, null)
}

/**
 * Widget Studio: choose a widget, see a live preview built from the same snapshot the launcher
 * widgets use (so privacy masking matches), pin it, and control widget privacy.
 * Widgets follow the app's design theme and Light / Dark / System mode.
 */
@Composable
internal fun WidgetStudioScreen(
    uiState: SettingsHubUiState,
    onBack: () -> Unit,
    onOpenAppearance: () -> Unit,
    onSetAlwaysMask: (Boolean) -> Unit,
    onSetWidgetStyle: (com.diniy.duit.domain.model.WidgetStyle) -> Unit = {},
    onSetWidgetAppearance: (com.diniy.duit.domain.model.WidgetAppearance) -> Unit = {},
    onSetWidgetGoal: (Long?) -> Unit = {}
) {
    val context = LocalContext.current
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val provider = remember(context) { (context.applicationContext as DuitApplication).container.widgetDataProvider }
    val snapshot by remember(provider) { provider.observeSnapshot() }.collectAsState(initial = null)
    var selected by rememberSaveable { mutableStateOf(StudioWidget.TOTAL_BALANCE) }
    var feedback by remember { mutableStateOf<String?>(null) }
    val app = uiState.appSettings

    SettingsPageScaffold(
        title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_widgets),
        subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.st_home_screen_widgets_previews_privacy),
        onBack = onBack,
        statusMessage = feedback,
        onClearFeedback = { feedback = null }
    ) {
        item(key = "studio_picker") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 2.dp)) {
                items(StudioWidget.entries.filter { it.featured }, key = { it.name }) { w ->
                    SpatialGlassPill(label = w.title, selected = w == selected, onClick = { selected = w })
                }
            }
        }
        item(key = "studio_preview") {
            SpatialGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_live_preview), style = typography.caption, color = colors.secondaryText)
                Spacer(Modifier.height(10.dp))
                val s = snapshot
                if (s == null) {
                    Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_loading_your_data), style = typography.supportingInfo, color = colors.secondaryText)
                } else {
                    // Preview in the widget's own design and colour mode, not the app's.
                    com.diniy.duit.core.ui.theme.DuitTheme(
                        themeMode = app.effectiveWidgetThemeMode,
                        visualTheme = app.effectiveWidgetVisualTheme
                    ) {
                        WidgetPreviewCard(selected, s)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(selected.summary, style = typography.supportingInfo, color = colors.secondaryText)
                Spacer(Modifier.height(12.dp))
                SpatialGlassButton(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_add_to_home_screen),
                    onClick = {
                        feedback = if (requestPinWidget(context, selected)) {
                            "Follow your launcher's prompt to place ${selected.title}."
                        } else {
                            "Your launcher can't add widgets from apps. Long-press the Home screen, tap Widgets and find duit."
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        item(key = "studio_appearance") {
            SpatialGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_widget_design), style = typography.cardTitle, color = colors.primaryText)
                Text(
                    "Applies to every duit. widget. They resize to your launcher grid.",
                    style = typography.supportingInfo,
                    color = colors.secondaryText
                )
                Spacer(Modifier.height(10.dp))
                StudioChoiceRow(com.diniy.duit.domain.model.WidgetStyle.activeEntries, app.widgetStyle, { it.label }, onSetWidgetStyle)
                Spacer(Modifier.height(14.dp))
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_colour_mode), style = typography.cardTitle, color = colors.primaryText)
                Spacer(Modifier.height(8.dp))
                StudioChoiceRow(com.diniy.duit.domain.model.WidgetAppearance.entries, app.widgetAppearance, { it.label }, onSetWidgetAppearance)
                Spacer(Modifier.height(10.dp))
                SpatialGlassButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_app_theme_settings), onClick = onOpenAppearance, variant = SpatialButtonVariant.Ghost, modifier = Modifier.fillMaxWidth())
            }
        }
        val goals = snapshot?.savingsGoals?.goals.orEmpty()
        if (goals.isNotEmpty()) {
            item(key = "studio_goal") {
                SpatialGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                    Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_savings_goals_widget_shows), style = typography.cardTitle, color = colors.primaryText)
                    Spacer(Modifier.height(8.dp))
                    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                    androidx.compose.foundation.layout.FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpatialGlassPill(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_top_goal), selected = app.widgetGoalId == null || goals.none { it.id == app.widgetGoalId }, onClick = { onSetWidgetGoal(null) })
                        goals.forEach { g ->
                            SpatialGlassPill(label = g.name, selected = g.id == app.widgetGoalId, onClick = { onSetWidgetGoal(g.id) })
                        }
                    }
                }
            }
        }
        item(key = "studio_privacy") {
            SpatialGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_always_mask_amounts), style = typography.cardTitle, color = colors.primaryText)
                        Text(
                            "Hide amounts on widgets even when they show in the app. App Lock and Privacy Mode always mask widgets.",
                            style = typography.supportingInfo,
                            color = colors.secondaryText
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = uiState.securityState.alwaysMaskWidgetAmounts,
                        onCheckedChange = onSetAlwaysMask,
                        colors = com.diniy.duit.core.ui.components.candySwitchColors()
                    )
                }
            }
        }
        item(key = "studio_more") {
            SpatialGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 8.dp, horizontal = 16.dp)) {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_more_widgets), style = typography.cardTitle, color = colors.primaryText, modifier = Modifier.padding(vertical = 8.dp))
                StudioWidget.entries.filter { !it.featured }.forEach { w ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(w.title, style = typography.transactionDescription, color = colors.primaryText)
                            Text(w.summary, style = typography.caption, color = colors.secondaryText)
                        }
                        SpatialGlassButton(
                            text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_add),
                            onClick = {
                                feedback = if (requestPinWidget(context, w)) "Follow your launcher's prompt to place ${w.title}."
                                else "Long-press the Home screen, tap Widgets and find duit."
                            },
                            variant = SpatialButtonVariant.TonalAccent
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> StudioChoiceRow(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
    androidx.compose.foundation.layout.FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { o -> SpatialGlassPill(label = label(o), selected = o == selected, onClick = { onSelect(o) }) }
    }
}

/** In-app stand-in for the launcher widget, using the widget snapshot's own masking rules. */
@Composable
private fun WidgetPreviewCard(widget: StudioWidget, s: DuitWidgetsSnapshot) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val (label, value, caption) = when (widget) {
        StudioWidget.TOTAL_BALANCE -> Triple("Total balance", s.formatMoney(s.balance.totalBalanceSen), if (s.balance.walletCount == 1) "1 wallet" else "${s.balance.walletCount} wallets")
        StudioWidget.SAFE_TO_SPEND -> Triple("Safe to spend", s.formatMoney(s.balance.safeToSpendSen), "This cycle")
        StudioWidget.QUICK_ACTIONS -> Triple("Quick add", "Expense · Income · Transfer", "Opens straight into the form")
        StudioWidget.SAVINGS_GOALS -> s.savingsGoals.goals.firstOrNull().let { g ->
            if (g == null) Triple("Savings goals", "No goals yet", "Create one in Planning")
            else Triple(g.name, s.formatMoney(g.savedSen), "of ${s.formatMoney(g.targetSen)}")
        }
        StudioWidget.UPCOMING -> s.upcomingPayments.items.firstOrNull().let { b ->
            if (b == null) Triple("Next bill", "All clear", "No upcoming bills")
            else Triple(b.title, s.formatMoney(b.amountSen), b.dueLabel)
        }
        StudioWidget.MONTHLY_SPENDING -> Triple("This cycle", s.formatMoney(s.balance.cycleExpenseSen), "Income ${s.formatMoney(s.balance.cycleIncomeSen)}")
        else -> Triple(widget.title, "", widget.summary)
    }
    val desc266 = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_x_widget_preview_c159, widget.title)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.baseSurface)
            .padding(18.dp)
            .semantics(mergeDescendants = true) { contentDescription = desc266 }
    ) {
        Text("duit.", style = typography.cardTitle, color = colors.primaryText)
        Spacer(Modifier.height(6.dp))
        Text(label, style = typography.caption, color = colors.secondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (value.isNotEmpty()) Text(value, style = typography.largeBalance, color = colors.primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(caption, style = typography.caption, color = colors.secondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
