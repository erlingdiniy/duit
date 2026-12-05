package com.diniy.duit.data.preferences

import kotlinx.coroutines.flow.first
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.diniy.duit.domain.model.AnimationIntensity
import com.diniy.duit.domain.model.AppSettingsSnapshot
import com.diniy.duit.domain.model.BudgetPeriodType
import com.diniy.duit.domain.model.CommissionFormulaConfig
import com.diniy.duit.domain.model.DashboardSectionKey
import com.diniy.duit.domain.model.GlassIntensity
import com.diniy.duit.domain.model.ThemeMode
import com.diniy.duit.domain.model.VisualTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.duitDataStore: DataStore<Preferences> by preferencesDataStore(name = "duit_preferences")

class UserPreferencesDataStore(context: Context) {

    private val dataStore = context.applicationContext.duitDataStore

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val VISUAL_THEME = stringPreferencesKey("visual_theme")
        val LAST_VALID_VISUAL_THEME = stringPreferencesKey("last_valid_visual_theme")
        val WIDGET_STYLE = stringPreferencesKey("widget_style")
        val WIDGET_APPEARANCE = stringPreferencesKey("widget_appearance")
        val WIDGET_GOAL_ID = androidx.datastore.preferences.core.longPreferencesKey("widget_goal_id")
        val GLASS_INTENSITY = stringPreferencesKey("glass_intensity")
        val HAPTIC_FEEDBACK_ENABLED = booleanPreferencesKey("haptic_feedback_enabled")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val ANIMATION_INTENSITY = stringPreferencesKey("animation_intensity")
        val HIDDEN_DASHBOARD_SECTIONS = stringPreferencesKey("hidden_dashboard_sections")
        val DASHBOARD_SECTION_ORDER = stringPreferencesKey("dashboard_section_order")
        val DEFAULT_WALLET_ID = longPreferencesKey("default_wallet_id")
        val DEFAULT_CARD_ID = longPreferencesKey("default_card_id")
        val CARD_ORDER_IDS = stringPreferencesKey("card_order_ids")
        val LAST_EXPENSE_WALLET_ID = longPreferencesKey("last_expense_wallet_id")
        val LAST_INCOME_WALLET_ID = longPreferencesKey("last_income_wallet_id")
        val LAST_EXPENSE_CATEGORY_ID = longPreferencesKey("last_expense_category_id")
        val LAST_INCOME_CATEGORY_ID = longPreferencesKey("last_income_category_id")
        val DEFAULT_BUDGET_PERIOD_TYPE = stringPreferencesKey("default_budget_period_type")
        val AUTO_ADVANCE_RECURRING = booleanPreferencesKey("auto_advance_recurring_commitments")
        val COMMISSION_TRACKING_ENABLED = booleanPreferencesKey("commission_tracking_enabled")
        val COMMISSION_FEATURE_ENABLED = booleanPreferencesKey("commission_feature_enabled")
        val COMMISSION_FORMULA_NAME = stringPreferencesKey("commission_formula_name")
        val COMMISSION_CONFIGURED = booleanPreferencesKey("commission_configured")
        val COMMISSION_ENABLED = booleanPreferencesKey("commission_enabled")
        val COMMISSION_THRESHOLD_SEN = longPreferencesKey("commission_threshold_sen")
        val COMMISSION_RATE_BPS = intPreferencesKey("commission_rate_bps")
        val COMMISSION_FLAT_BONUS_SEN = longPreferencesKey("commission_flat_bonus_sen")
        val CRASH_REPORTING_ENABLED = booleanPreferencesKey("crash_reporting_enabled")
        val USAGE_ANALYTICS_ENABLED = booleanPreferencesKey("usage_analytics_enabled")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val ONBOARDING_GOALS = stringPreferencesKey("onboarding_goals")
        val GETTING_STARTED_DISMISSED = booleanPreferencesKey("getting_started_dismissed")
        val FAVORITE_HUB_TOOLS = stringPreferencesKey("favorite_hub_tools")
        val ACTIVE_FINANCIAL_SPACE = stringPreferencesKey("active_financial_space")
    }

    val appSettings: Flow<AppSettingsSnapshot> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs ->
            val theme = ThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] } ?: ThemeMode.SYSTEM
            val visualTheme = VisualTheme.resolveActive(
                rawName = prefs[Keys.VISUAL_THEME],
                previousValidName = prefs[Keys.LAST_VALID_VISUAL_THEME]
            )
            val glass = GlassIntensity.entries.firstOrNull { it.name == prefs[Keys.GLASS_INTENSITY] } ?: GlassIntensity.BALANCED
            val anim = AnimationIntensity.entries.firstOrNull { it.name == prefs[Keys.ANIMATION_INTENSITY] } ?: AnimationIntensity.BALANCED
            val hidden = prefs[Keys.HIDDEN_DASHBOARD_SECTIONS]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.mapNotNull { key -> DashboardSectionKey.entries.firstOrNull { it.name == key } }
                ?.toSet()
                ?: emptySet()

            val parsedOrder = prefs[Keys.DASHBOARD_SECTION_ORDER]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.mapNotNull { key -> DashboardSectionKey.entries.firstOrNull { it.name == key } }
                ?.distinct()
                ?: emptyList()
            val fullOrder = (parsedOrder + DashboardSectionKey.entries.filterNot { it in parsedOrder })

            val budgetPeriod = BudgetPeriodType.entries.firstOrNull { it.name == prefs[Keys.DEFAULT_BUDGET_PERIOD_TYPE] }
                ?: BudgetPeriodType.MONTHLY
            val defaultWalletId = prefs[Keys.DEFAULT_WALLET_ID]?.takeIf { it > 0L }
            val defaultCardId = prefs[Keys.DEFAULT_CARD_ID]?.takeIf { it > 0L }
            val cardOrderIds = prefs[Keys.CARD_ORDER_IDS]
                ?.split(",")
                ?.mapNotNull { it.trim().toLongOrNull() }
                ?.filter { it > 0L }
                ?.distinct()
                ?: emptyList()

            AppSettingsSnapshot(
                themeMode = theme,
                visualTheme = visualTheme,
                glassIntensity = glass,
                hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK_ENABLED] ?: true,
                reduceMotion = prefs[Keys.REDUCE_MOTION] ?: false,
                animationIntensity = anim,
                hiddenDashboardSections = hidden,
                dashboardSectionOrder = fullOrder,
                defaultWalletId = defaultWalletId,
                defaultCardId = defaultCardId,
                cardOrderIds = cardOrderIds,
                lastUsedExpenseWalletId = prefs[Keys.LAST_EXPENSE_WALLET_ID]?.takeIf { it > 0L },
                lastUsedIncomeWalletId = prefs[Keys.LAST_INCOME_WALLET_ID]?.takeIf { it > 0L },
                lastUsedExpenseCategoryId = prefs[Keys.LAST_EXPENSE_CATEGORY_ID]?.takeIf { it > 0L },
                lastUsedIncomeCategoryId = prefs[Keys.LAST_INCOME_CATEGORY_ID]?.takeIf { it > 0L },
                defaultBudgetPeriodType = budgetPeriod,
                autoAdvanceRecurringCommitments = prefs[Keys.AUTO_ADVANCE_RECURRING] ?: true,
                commissionTrackingEnabled = prefs[Keys.COMMISSION_TRACKING_ENABLED] ?: true,
                // Personal edition: always on. Public edition: off until chosen (startup turns it on for existing records).
                commissionFeatureEnabled = !com.diniy.duit.BuildConfig.OPTIONAL_COMMISSION ||
                    (prefs[Keys.COMMISSION_FEATURE_ENABLED] ?: false),
                commissionFormulaConfig = CommissionFormulaConfig(
                    formulaName = prefs[Keys.COMMISSION_FORMULA_NAME] ?: "",
                    isConfigured = prefs[Keys.COMMISSION_CONFIGURED] ?: false,
                    isEnabled = prefs[Keys.COMMISSION_ENABLED] ?: false,
                    minimumSalesThresholdSen = prefs[Keys.COMMISSION_THRESHOLD_SEN] ?: 0L,
                    rateBps = prefs[Keys.COMMISSION_RATE_BPS] ?: 0,
                    flatBonusSen = prefs[Keys.COMMISSION_FLAT_BONUS_SEN] ?: 0L
                ),
                crashReportingEnabled = prefs[Keys.CRASH_REPORTING_ENABLED] ?: false,
                usageAnalyticsEnabled = prefs[Keys.USAGE_ANALYTICS_ENABLED] ?: false,
                hasCompletedOnboarding = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                widgetStyle = com.diniy.duit.domain.model.WidgetStyle.resolveActive(prefs[Keys.WIDGET_STYLE]),
                widgetAppearance = com.diniy.duit.domain.model.WidgetAppearance.entries.firstOrNull { it.name == prefs[Keys.WIDGET_APPEARANCE] }
                    ?: com.diniy.duit.domain.model.WidgetAppearance.FOLLOW_APP,
                widgetGoalId = prefs[Keys.WIDGET_GOAL_ID]?.takeIf { it > 0L },
                favoriteHubTools = prefs[Keys.FAVORITE_HUB_TOOLS]
                    ?.split(",")
                    ?.map { it.trim() }
                    ?.filter { it.isNotEmpty() }
                    ?.toSet()
                    ?: emptySet(),
                activeFinancialSpace = com.diniy.duit.domain.model.FinancialSpaceMode.entries
                    .firstOrNull { it.name == prefs[Keys.ACTIVE_FINANCIAL_SPACE] }
                    ?: com.diniy.duit.domain.model.FinancialSpaceMode.PERSONAL,
                onboardingGoals = prefs[Keys.ONBOARDING_GOALS]
                    ?.split(",")
                    ?.mapNotNull { name -> com.diniy.duit.domain.model.OnboardingGoal.entries.firstOrNull { it.name == name.trim() } }
                    ?.toSet()
                    ?: emptySet(),
                gettingStartedDismissed = prefs[Keys.GETTING_STARTED_DISMISSED] ?: false
            )
        }

    val onboardingCompletedFlow: Flow<Boolean?> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs -> prefs[Keys.ONBOARDING_COMPLETED] }

    /**
     * True if user preferences or restored settings were stored. Excludes internal lifecycle
     * markers (`ONBOARDING_COMPLETED`, `GETTING_STARTED_DISMISSED`) and the automatic startup
     * default `COMMISSION_FEATURE_ENABLED` so fresh installs do not bypass onboarding.
     */
    suspend fun hasStoredPreferences(): Boolean =
        dataStore.data
            .catch { exception -> if (exception is IOException) emit(emptyPreferences()) else throw exception }
            .first()
            .asMap().keys.any {
                it != Keys.ONBOARDING_COMPLETED &&
                    it != Keys.GETTING_STARTED_DISMISSED &&
                    it != Keys.COMMISSION_FEATURE_ENABLED
            }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setOnboardingGoals(goals: Set<com.diniy.duit.domain.model.OnboardingGoal>) {
        dataStore.edit { prefs ->
            if (goals.isEmpty()) prefs.remove(Keys.ONBOARDING_GOALS)
            else prefs[Keys.ONBOARDING_GOALS] = goals.joinToString(",") { it.name }
        }
    }

    suspend fun setGettingStartedDismissed(dismissed: Boolean) {
        dataStore.edit { it[Keys.GETTING_STARTED_DISMISSED] = dismissed }
    }

    val themeMode: Flow<ThemeMode> = appSettings.map { it.themeMode }

    val commissionFormulaConfig: Flow<CommissionFormulaConfig> = appSettings.map { it.commissionFormulaConfig }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setWidgetStyle(style: com.diniy.duit.domain.model.WidgetStyle) {
        val safe = com.diniy.duit.domain.model.WidgetStyle.resolveActive(style.name)
        dataStore.edit { it[Keys.WIDGET_STYLE] = safe.name }
    }

    suspend fun setWidgetAppearance(appearance: com.diniy.duit.domain.model.WidgetAppearance) {
        dataStore.edit { it[Keys.WIDGET_APPEARANCE] = appearance.name }
    }

    suspend fun setWidgetGoalId(goalId: Long?) {
        dataStore.edit { if (goalId == null) it.remove(Keys.WIDGET_GOAL_ID) else it[Keys.WIDGET_GOAL_ID] = goalId }
    }

    suspend fun setVisualTheme(theme: VisualTheme) {
        dataStore.edit { prefs ->
            val safe = VisualTheme.resolveActive(theme.name, prefs[Keys.LAST_VALID_VISUAL_THEME])
            prefs[Keys.VISUAL_THEME] = safe.name
            prefs[Keys.LAST_VALID_VISUAL_THEME] = safe.name
        }
    }

    /**
     * Safely migrates any archived Mono. preference/widget style stored by older QA builds to the
     * user's previous valid theme or the default Candy Bubble theme without touching financial data.
     */
    @Suppress("DEPRECATION")
    suspend fun migrateLegacyThemePreferencesIfNeeded() {
        dataStore.edit { prefs ->
            val rawVisual = prefs[Keys.VISUAL_THEME]
            if (rawVisual == VisualTheme.MONO.name) {
                val migrated = VisualTheme.resolveActive(rawVisual, prefs[Keys.LAST_VALID_VISUAL_THEME])
                prefs[Keys.VISUAL_THEME] = migrated.name
                prefs[Keys.LAST_VALID_VISUAL_THEME] = migrated.name
            } else if (rawVisual != null) {
                val active = VisualTheme.activeEntries.firstOrNull { it.name == rawVisual }
                if (active != null) {
                    prefs[Keys.LAST_VALID_VISUAL_THEME] = active.name
                }
            }
            if (prefs[Keys.WIDGET_STYLE] == com.diniy.duit.domain.model.WidgetStyle.MONO.name) {
                prefs[Keys.WIDGET_STYLE] = com.diniy.duit.domain.model.WidgetStyle.FOLLOW_APP.name
            }
        }
    }

    suspend fun setGlassIntensity(intensity: GlassIntensity) {
        dataStore.edit { it[Keys.GLASS_INTENSITY] = intensity.name }
    }

    suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.HAPTIC_FEEDBACK_ENABLED] = enabled }
    }

    suspend fun setReduceMotion(enabled: Boolean) {
        dataStore.edit { it[Keys.REDUCE_MOTION] = enabled }
    }

    suspend fun setAnimationIntensity(intensity: AnimationIntensity) {
        dataStore.edit { it[Keys.ANIMATION_INTENSITY] = intensity.name }
    }

    suspend fun setDashboardSectionVisible(section: DashboardSectionKey, visible: Boolean) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.HIDDEN_DASHBOARD_SECTIONS]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.mapNotNull { key -> DashboardSectionKey.entries.firstOrNull { it.name == key } }
                ?.toMutableSet()
                ?: mutableSetOf()
            if (visible) current.remove(section) else current.add(section)
            prefs[Keys.HIDDEN_DASHBOARD_SECTIONS] = current.joinToString(",") { it.name }
        }
    }

    suspend fun setDashboardSectionOrder(order: List<DashboardSectionKey>) {
        val normalized = (order.distinct() + DashboardSectionKey.entries.filterNot { it in order })
        dataStore.edit { prefs ->
            prefs[Keys.DASHBOARD_SECTION_ORDER] = normalized.joinToString(",") { it.name }
        }
    }

    suspend fun restoreDefaultDashboardLayout() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.HIDDEN_DASHBOARD_SECTIONS)
            prefs.remove(Keys.DASHBOARD_SECTION_ORDER)
        }
    }

    suspend fun setDefaultWalletId(walletId: Long?) {
        dataStore.edit { prefs ->
            if (walletId != null && walletId > 0L) prefs[Keys.DEFAULT_WALLET_ID] = walletId
            else prefs.remove(Keys.DEFAULT_WALLET_ID)
        }
    }

    suspend fun setDefaultCardId(cardId: Long?) {
        dataStore.edit { prefs ->
            if (cardId != null && cardId > 0L) prefs[Keys.DEFAULT_CARD_ID] = cardId
            else prefs.remove(Keys.DEFAULT_CARD_ID)
        }
    }

    suspend fun setCardOrderIds(orderIds: List<Long>) {
        val cleaned = orderIds.filter { it > 0L }.distinct()
        dataStore.edit { prefs ->
            if (cleaned.isEmpty()) prefs.remove(Keys.CARD_ORDER_IDS)
            else prefs[Keys.CARD_ORDER_IDS] = cleaned.joinToString(",")
        }
    }

    suspend fun recordLastTransactionDefaults(
        type: com.diniy.duit.domain.model.TransactionType,
        walletId: Long,
        categoryId: Long?
    ) {
        if (walletId <= 0L) return
        dataStore.edit { prefs ->
            when (type) {
                com.diniy.duit.domain.model.TransactionType.EXPENSE -> {
                    prefs[Keys.LAST_EXPENSE_WALLET_ID] = walletId
                    if (categoryId != null && categoryId > 0L) prefs[Keys.LAST_EXPENSE_CATEGORY_ID] = categoryId
                }
                com.diniy.duit.domain.model.TransactionType.INCOME -> {
                    prefs[Keys.LAST_INCOME_WALLET_ID] = walletId
                    if (categoryId != null && categoryId > 0L) prefs[Keys.LAST_INCOME_CATEGORY_ID] = categoryId
                }
                com.diniy.duit.domain.model.TransactionType.TRANSFER -> Unit
            }
        }
    }

    suspend fun setDefaultBudgetPeriodType(periodType: BudgetPeriodType) {
        dataStore.edit { it[Keys.DEFAULT_BUDGET_PERIOD_TYPE] = periodType.name }
    }

    suspend fun setAutoAdvanceRecurringCommitments(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_ADVANCE_RECURRING] = enabled }
    }

    suspend fun setCommissionFeatureEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.COMMISSION_FEATURE_ENABLED] = enabled }
    }

    suspend fun setCrashReportingEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.CRASH_REPORTING_ENABLED] = enabled }
    }

    suspend fun setUsageAnalyticsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.USAGE_ANALYTICS_ENABLED] = enabled }
    }

    suspend fun toggleFavoriteHubTool(toolName: String) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_HUB_TOOLS]
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.toMutableSet()
                ?: mutableSetOf()
            if (!current.add(toolName)) current.remove(toolName)
            if (current.isEmpty()) prefs.remove(Keys.FAVORITE_HUB_TOOLS)
            else prefs[Keys.FAVORITE_HUB_TOOLS] = current.joinToString(",")
        }
    }

    suspend fun setActiveFinancialSpace(space: com.diniy.duit.domain.model.FinancialSpaceMode) {
        dataStore.edit { it[Keys.ACTIVE_FINANCIAL_SPACE] = space.name }
    }

    suspend fun setFavoriteHubTools(toolNames: Set<String>) {
        val cleaned = toolNames.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        dataStore.edit { prefs ->
            if (cleaned.isEmpty()) prefs.remove(Keys.FAVORITE_HUB_TOOLS)
            else prefs[Keys.FAVORITE_HUB_TOOLS] = cleaned.joinToString(",")
        }
    }

    /** True once the public-edition commission choice was stored (by the user, startup or a restore). */
    suspend fun hasCommissionFeatureChoice(): Boolean = dataStore.data
        .catch { exception -> if (exception is IOException) emit(emptyPreferences()) else throw exception }
        .first()
        .contains(Keys.COMMISSION_FEATURE_ENABLED)

    suspend fun setCommissionTrackingEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.COMMISSION_TRACKING_ENABLED] = enabled }
    }

    suspend fun saveCommissionFormulaConfig(config: CommissionFormulaConfig) {
        dataStore.edit { prefs ->
            prefs[Keys.COMMISSION_FORMULA_NAME] = config.formulaName
            prefs[Keys.COMMISSION_CONFIGURED] = config.isConfigured
            prefs[Keys.COMMISSION_ENABLED] = config.isEnabled
            prefs[Keys.COMMISSION_THRESHOLD_SEN] = config.minimumSalesThresholdSen
            prefs[Keys.COMMISSION_RATE_BPS] = config.rateBps
            prefs[Keys.COMMISSION_FLAT_BONUS_SEN] = config.flatBonusSen
        }
    }

    suspend fun resetCommissionFormulaConfig() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.COMMISSION_FORMULA_NAME)
            prefs.remove(Keys.COMMISSION_CONFIGURED)
            prefs.remove(Keys.COMMISSION_ENABLED)
            prefs.remove(Keys.COMMISSION_THRESHOLD_SEN)
            prefs.remove(Keys.COMMISSION_RATE_BPS)
            prefs.remove(Keys.COMMISSION_FLAT_BONUS_SEN)
        }
    }

    suspend fun applyPortableSettings(snapshot: AppSettingsSnapshot) {
        dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = snapshot.themeMode.name
            val safeVisual = VisualTheme.resolveActive(
                rawName = snapshot.visualTheme.name,
                previousValidName = prefs[Keys.LAST_VALID_VISUAL_THEME]
            )
            prefs[Keys.VISUAL_THEME] = safeVisual.name
            prefs[Keys.LAST_VALID_VISUAL_THEME] = safeVisual.name
            val safeWidgetStyle = com.diniy.duit.domain.model.WidgetStyle.resolveActive(snapshot.widgetStyle.name)
            prefs[Keys.WIDGET_STYLE] = safeWidgetStyle.name
            prefs[Keys.GLASS_INTENSITY] = snapshot.glassIntensity.name
            prefs[Keys.HAPTIC_FEEDBACK_ENABLED] = snapshot.hapticFeedbackEnabled
            prefs[Keys.REDUCE_MOTION] = snapshot.reduceMotion
            prefs[Keys.ANIMATION_INTENSITY] = snapshot.animationIntensity.name
            prefs[Keys.HIDDEN_DASHBOARD_SECTIONS] = snapshot.hiddenDashboardSections.joinToString(",") { it.name }
            prefs[Keys.DASHBOARD_SECTION_ORDER] = snapshot.dashboardSectionOrder.joinToString(",") { it.name }
            if (snapshot.defaultWalletId != null && snapshot.defaultWalletId > 0L) {
                prefs[Keys.DEFAULT_WALLET_ID] = snapshot.defaultWalletId
            } else {
                prefs.remove(Keys.DEFAULT_WALLET_ID)
            }
            if (snapshot.defaultCardId != null && snapshot.defaultCardId > 0L) {
                prefs[Keys.DEFAULT_CARD_ID] = snapshot.defaultCardId
            } else {
                prefs.remove(Keys.DEFAULT_CARD_ID)
            }
            val cleanedCardOrder = snapshot.cardOrderIds.filter { it > 0L }.distinct()
            if (cleanedCardOrder.isEmpty()) prefs.remove(Keys.CARD_ORDER_IDS)
            else prefs[Keys.CARD_ORDER_IDS] = cleanedCardOrder.joinToString(",")
            if (snapshot.favoriteHubTools.isEmpty()) prefs.remove(Keys.FAVORITE_HUB_TOOLS)
            else prefs[Keys.FAVORITE_HUB_TOOLS] = snapshot.favoriteHubTools.joinToString(",")
            prefs[Keys.ACTIVE_FINANCIAL_SPACE] = snapshot.activeFinancialSpace.name
            if (snapshot.onboardingGoals.isEmpty()) prefs.remove(Keys.ONBOARDING_GOALS)
            else prefs[Keys.ONBOARDING_GOALS] = snapshot.onboardingGoals.joinToString(",") { it.name }
            prefs[Keys.GETTING_STARTED_DISMISSED] = snapshot.gettingStartedDismissed
            prefs[Keys.DEFAULT_BUDGET_PERIOD_TYPE] = snapshot.defaultBudgetPeriodType.name
            prefs[Keys.AUTO_ADVANCE_RECURRING] = snapshot.autoAdvanceRecurringCommitments
            prefs[Keys.COMMISSION_TRACKING_ENABLED] = snapshot.commissionTrackingEnabled
            prefs[Keys.COMMISSION_FEATURE_ENABLED] = snapshot.commissionFeatureEnabled
            prefs[Keys.COMMISSION_FORMULA_NAME] = snapshot.commissionFormulaConfig.formulaName
            prefs[Keys.COMMISSION_CONFIGURED] = snapshot.commissionFormulaConfig.isConfigured
            prefs[Keys.COMMISSION_ENABLED] = snapshot.commissionFormulaConfig.isEnabled
            prefs[Keys.COMMISSION_THRESHOLD_SEN] = snapshot.commissionFormulaConfig.minimumSalesThresholdSen
            prefs[Keys.COMMISSION_RATE_BPS] = snapshot.commissionFormulaConfig.rateBps
            prefs[Keys.COMMISSION_FLAT_BONUS_SEN] = snapshot.commissionFormulaConfig.flatBonusSen
            prefs[Keys.ONBOARDING_COMPLETED] = true
        }
    }

    suspend fun restoreDefaultPreferences() {
        dataStore.edit { it.clear() }
    }
}
