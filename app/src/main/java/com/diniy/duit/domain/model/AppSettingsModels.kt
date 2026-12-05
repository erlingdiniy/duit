package com.diniy.duit.domain.model

enum class VisualTheme(
    val label: String,
    val summary: String
) {
    CANDY_BUBBLE("Candy Bubble", "Playful pastel cards, sticker outlines & soft shadows"),
    LIQUID_GLASS("Pure", "Translucent optical glass, bevel refraction & specular rims"),
    VERDE("Verde.", "Pale olive surfaces, lime actions & calm, scannable cards"),
    @Deprecated("Archived internal theme; migrated automatically to active themes in v12.0.0.")
    MONO("Mono.", "Archived monochrome preset");

    /** Pure and Verde. share the clean layout (no stickers, tilts or decor). Optical glass stays Pure-only. */
    val isClean: Boolean get() = this != CANDY_BUBBLE

    /** Solid matte surface and editorial/bento layout without optical blur. */
    @Suppress("DEPRECATION")
    val isMatte: Boolean get() = this == VERDE || this == MONO

    companion object {
        /** User-facing themes shown across Onboarding, Appearance Studio, and Settings. */
        val activeEntries: List<VisualTheme> = listOf(VERDE, LIQUID_GLASS, CANDY_BUBBLE)

        @Suppress("DEPRECATION")
        fun resolveActive(rawName: String?, previousValidName: String? = null): VisualTheme {
            val direct = activeEntries.firstOrNull { it.name == rawName }
            if (direct != null) return direct
            if (rawName == MONO.name) {
                val previous = activeEntries.firstOrNull { it.name == previousValidName }
                if (previous != null) return previous
            }
            return CANDY_BUBBLE
        }
    }
}

/** Widget Studio: widgets can follow the app or use their own design and colour mode. */
enum class WidgetStyle(val label: String) {
    FOLLOW_APP("Follow app"),
    CANDY_BUBBLE("Candy"),
    VERDE("Verde."),
    @Deprecated("Archived widget style; migrated automatically to Follow app in v12.0.0.")
    MONO("Mono.");

    companion object {
        val activeEntries: List<WidgetStyle> = listOf(FOLLOW_APP, CANDY_BUBBLE, VERDE)

        fun resolveActive(rawName: String?): WidgetStyle =
            activeEntries.firstOrNull { it.name == rawName } ?: FOLLOW_APP
    }
}

enum class WidgetAppearance(val label: String) { FOLLOW_APP("Follow app"), SYSTEM("System"), LIGHT("Light"), DARK("Dark") }

enum class GlassIntensity(
    val label: String,
    val alphaScale: Float,
    val summary: String
) {
    SUBTLE("Low", 0.5f, "Solid surfaces, no blur or refraction"),
    BALANCED("Mid", 1.0f, "Soft frosted glass with subtle refraction"),
    RICH("High", 1.6f, "Full Pure glass with chromatic lens")
}

enum class AnimationIntensity(
    val label: String,
    val durationScale: Float,
    val summary: String
) {
    SUBTLE("Minimal", 0.65f, "Fast, quiet transitions"),
    BALANCED("Balanced", 1.0f, "Smooth everyday spring physics"),
    EXPRESSIVE("Expressive", 1.3f, "Livelier springs and depth"),
    MAXIMUM("Maximum", 1.55f, "Full signature physics, richer springs and choreography")
}

/** Selected financial workspace mode in Explore. Strictly preserves underlying ledger isolation. */
enum class FinancialSpaceMode(val label: String) {
    PERSONAL("Personal"),
    BUSINESS("Business"),
    SHARED("Shared")
}

/** Personalization choices captured during guided onboarding ("What would you like to do with duit.?"). */
enum class OnboardingGoal(val suggestedFavoriteTools: Set<String>) {
    DAILY_SPENDING(emptySet()),
    BUDGET_SAVE(setOf("BUDGETS", "SAVINGS_GOALS")),
    AUTO_TRACK(setOf("AUTOMATION", "SCAN_RECEIPT")),
    BILLS_DEBTS(setOf("COMMITMENTS", "DEBT_DASHBOARD")),
    INVESTMENTS(setOf("NET_WORTH", "FINANCIAL_FREEDOM")),
    BUSINESS(setOf("BUSINESS")),
    FAMILY(setOf("SHARED_FINANCE", "LIFE"))
}

enum class DashboardSectionKey(
    val title: String,
    val description: String
) {
    BANK_CARDS(
        title = "My Bank Cards",
        description = "Swipeable bank, e-wallet and credit cards carousel"
    ),
    INCOME_EXPENSE(
        title = "Income & Expenses",
        description = "Inflows, spending and net cash flow this period"
    ),
    AUTO_REVIEW(
        title = "Automatic Transaction Review",
        description = "Detected payments waiting for confirmation"
    ),
    BUDGET_PROGRESS(
        title = "Budget Progress",
        description = "Spending progress against active budgets"
    ),
    UPCOMING_COMMITMENTS(
        title = "Upcoming Commitments",
        description = "Bills due in the active horizon"
    ),
    RECENT_ACTIVITY(
        title = "Recent Activity",
        description = "Latest transactions with quick link to Activity"
    ),
    PENDING_COMMISSIONS(
        title = "Pending Commissions",
        description = "Summary banner when unsettled commissions exist"
    ),
    SECONDARY_METRICS(
        title = "Savings & Obligations Summary",
        description = "Protected Savings and Current Cycle Reserved cards"
    ),
    WALLETS(
        title = "Wallets",
        description = "Active and archived MYR wallet accounts"
    ),
    FINANCIAL_OVERVIEW(
        title = "Financial Overview",
        description = "Net worth, health score and Automation Inbox, with a link to the Financial Hub"
    ),
    QUICK_ACTIONS(
        title = "Quick Actions",
        description = "Expense, Income, Transfer, and Commission shortcuts"
    )
}

data class AppSettingsSnapshot(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val visualTheme: VisualTheme = VisualTheme.CANDY_BUBBLE,
    val glassIntensity: GlassIntensity = GlassIntensity.BALANCED,
    val hapticFeedbackEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
    val animationIntensity: AnimationIntensity = AnimationIntensity.BALANCED,
    val hiddenDashboardSections: Set<DashboardSectionKey> = emptySet(),
    val dashboardSectionOrder: List<DashboardSectionKey> = DashboardSectionKey.entries.toList(),
    val defaultWalletId: Long? = null,
    val defaultCardId: Long? = null,
    val cardOrderIds: List<Long> = emptyList(),
    val lastUsedExpenseWalletId: Long? = null,
    val lastUsedIncomeWalletId: Long? = null,
    val lastUsedExpenseCategoryId: Long? = null,
    val lastUsedIncomeCategoryId: Long? = null,
    val defaultBudgetPeriodType: BudgetPeriodType = BudgetPeriodType.MONTHLY,
    val autoAdvanceRecurringCommitments: Boolean = true,
    val commissionTrackingEnabled: Boolean = true,
    /** Public edition only: Settings > Optional Features > Commission Tracking. Always true in the personal edition. */
    val commissionFeatureEnabled: Boolean = true,
    val commissionFormulaConfig: CommissionFormulaConfig = CommissionFormulaConfig(),
    val crashReportingEnabled: Boolean = false,
    val usageAnalyticsEnabled: Boolean = false,
    val hasCompletedOnboarding: Boolean = false,
    val widgetStyle: WidgetStyle = WidgetStyle.FOLLOW_APP,
    val widgetAppearance: WidgetAppearance = WidgetAppearance.FOLLOW_APP,
    /** Savings goal shown on the Savings Goals widget; null = the top goal. */
    val widgetGoalId: Long? = null,
    /** Pinned quick-access tool names in Explore (`HubTool.name`). */
    val favoriteHubTools: Set<String> = emptySet(),
    /** Selected workspace filter in Explore (`Personal`, `Business`, `Shared`). */
    val activeFinancialSpace: FinancialSpaceMode = FinancialSpaceMode.PERSONAL,
    /** Selected goals from personalized onboarding. */
    val onboardingGoals: Set<OnboardingGoal> = emptySet(),
    /** True once user dismisses the Home Getting Started checklist. */
    val gettingStartedDismissed: Boolean = false
) {
    /** Colour mode the widgets render in. */
    val effectiveWidgetThemeMode: ThemeMode
        get() = when (widgetAppearance) {
            WidgetAppearance.FOLLOW_APP -> themeMode
            WidgetAppearance.SYSTEM -> ThemeMode.SYSTEM
            WidgetAppearance.LIGHT -> ThemeMode.LIGHT
            WidgetAppearance.DARK -> ThemeMode.DARK
        }

    /** Design the widgets render in. Pure has no widget skin of its own, so it uses Candy; Verde. uses its matte skin. */
    @Suppress("DEPRECATION")
    val effectiveWidgetVisualTheme: VisualTheme
        get() = when (widgetStyle) {
            WidgetStyle.FOLLOW_APP -> if (visualTheme == VisualTheme.MONO) VisualTheme.CANDY_BUBBLE else visualTheme
            WidgetStyle.CANDY_BUBBLE -> VisualTheme.CANDY_BUBBLE
            WidgetStyle.VERDE -> VisualTheme.VERDE
            WidgetStyle.MONO -> if (visualTheme == VisualTheme.MONO) VisualTheme.CANDY_BUBBLE else visualTheme
        }
}
