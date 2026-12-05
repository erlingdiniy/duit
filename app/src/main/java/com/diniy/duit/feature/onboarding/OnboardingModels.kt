package com.diniy.duit.feature.onboarding

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.ui.graphics.vector.ImageVector
import com.diniy.duit.R
import com.diniy.duit.core.ui.components.CandyTone

data class OnboardingSlideItem(
    val title: String,
    val description: String,
    val icon: ImageVector
)

data class OnboardingSlide(
    val id: Int,
    val title: String,
    val subtitle: String,
    val heroIcon: ImageVector,
    val heroTone: CandyTone,
    val items: List<OnboardingSlideItem>
)

object OnboardingContent {
    val slides = listOf(
        OnboardingSlide(
            id = 1,
            title = "Welcome to duit.",
            subtitle = "Your money, made simple.",
            heroIcon = Icons.Rounded.AccountBalanceWallet,
            heroTone = CandyTone.Mint,
            items = listOf(
                OnboardingSlideItem(
                    title = "Friendly & Local-First",
                    description = "A cute, privacy-respecting financial companion that runs entirely on your device.",
                    icon = Icons.Rounded.Shield
                ),
                OnboardingSlideItem(
                    title = "No Cloud Tracking",
                    description = "Your income, balances and budgets stay in your hands. No account to create, no cloud sync.",
                    icon = Icons.Rounded.Lock
                ),
                OnboardingSlideItem(
                    title = "Built for Malaysia (MYR)",
                    description = "Designed around Ringgit Malaysia, local salary cycles, commissions, and everyday spending.",
                    icon = Icons.Rounded.Payments
                )
            )
        ),
        OnboardingSlide(
            id = 2,
            title = "Know where it goes",
            subtitle = "Track your money across all accounts",
            heroIcon = Icons.AutoMirrored.Rounded.ReceiptLong,
            heroTone = CandyTone.Coral,
            items = listOf(
                OnboardingSlideItem(
                    title = "Wallets & Accounts",
                    description = "Organize cash, bank accounts, and e-wallets with instant balance updates.",
                    icon = Icons.Rounded.AccountBalanceWallet
                ),
                OnboardingSlideItem(
                    title = "Income & Expenses",
                    description = "Log everyday spending with custom categories in just a few taps.",
                    icon = Icons.Rounded.Payments
                ),
                OnboardingSlideItem(
                    title = "Transfers & Quick Add",
                    description = "Move funds seamlessly between accounts without inflating spending totals.",
                    icon = Icons.Rounded.SwapHoriz
                ),
                OnboardingSlideItem(
                    title = "Commission Tracking",
                    description = "Track your sales, gross profit and commission payouts in one place.",
                    icon = Icons.Rounded.Calculate
                )
            )
        ),
        OnboardingSlide(
            id = 3,
            title = "Make room for your goals",
            subtitle = "Plan ahead with clarity and confidence",
            heroIcon = Icons.Rounded.Savings,
            heroTone = CandyTone.Sunny,
            items = listOf(
                OnboardingSlideItem(
                    title = "Safe to Spend",
                    description = "See the exact money you can spend freely after reserving for bills and savings.",
                    icon = Icons.Rounded.Dashboard
                ),
                OnboardingSlideItem(
                    title = "Protected Savings & Goals",
                    description = "Ring-fence money for emergency funds or big dreams with visual progress rings.",
                    icon = Icons.Rounded.Savings
                ),
                OnboardingSlideItem(
                    title = "Monthly Budgets",
                    description = "Set spending limits and get warned as you get close to them.",
                    icon = Icons.Rounded.Category
                ),
                OnboardingSlideItem(
                    title = "Bills, PayLater & Debts",
                    description = "Keep upcoming commitments, installments, and friend debts in view.",
                    icon = Icons.Rounded.Handshake
                )
            )
        ),
        OnboardingSlide(
            id = 4,
            title = "See the bigger picture",
            subtitle = "Understand your money through rich insights",
            heroIcon = Icons.Rounded.Insights,
            heroTone = CandyTone.Mint,
            items = listOf(
                OnboardingSlideItem(
                    title = "Interactive Doughnut Breakdown",
                    description = "See where your spending goes by category, and tap one to see its transactions.",
                    icon = Icons.Rounded.PieChart
                ),
                OnboardingSlideItem(
                    title = "Spending Trends & History",
                    description = "Compare income and expenses month by month.",
                    icon = Icons.Rounded.Insights
                ),
                OnboardingSlideItem(
                    title = "Commitment Horizons",
                    description = "Track what's due next so you're never caught off-guard before payday.",
                    icon = Icons.Rounded.CreditCard
                )
            )
        ),
        OnboardingSlide(
            id = 5,
            title = "Your money, your control",
            subtitle = "Privacy, protection and peace of mind",
            heroIcon = Icons.Rounded.Shield,
            heroTone = CandyTone.Sky,
            items = listOf(
                OnboardingSlideItem(
                    title = "Offline-First Storage",
                    description = "Your database never leaves your phone. Full functionality even without internet.",
                    icon = Icons.Rounded.Shield
                ),
                OnboardingSlideItem(
                    title = "App Lock & Biometrics",
                    description = "Lock the app with a 6-digit PIN, and use your fingerprint where your phone supports it.",
                    icon = Icons.Rounded.Lock
                ),
                OnboardingSlideItem(
                    title = "Encrypted Backup & CSV Export",
                    description = "Create password-protected backups, or export your records as CSV. CSV files are not encrypted.",
                    icon = Icons.Rounded.FileDownload
                ),
                OnboardingSlideItem(
                    title = "Smart Reminders",
                    description = "Gentle local notifications before bills are due or when budgets near capacity.",
                    icon = Icons.Rounded.Notifications
                )
            )
        )
    )
}

data class FeatureGuideSection(
    val id: Int,
    @StringRes val titleRes: Int,
    val icon: ImageVector,
    val tone: CandyTone,
    @StringRes val whatItDoesRes: Int,
    @StringRes val whyItIsUsefulRes: Int,
    val stepResIds: List<Int>
)

object FeatureGuideContent {
    val sections = listOf(
        FeatureGuideSection(
            id = 1,
            titleRes = R.string.fg_1_title,
            icon = Icons.Rounded.Dashboard,
            tone = CandyTone.Coral,
            whatItDoesRes = R.string.fg_1_what,
            whyItIsUsefulRes = R.string.fg_1_why,
            stepResIds = listOf(R.string.fg_1_s1, R.string.fg_1_s2, R.string.fg_1_s3)
        ),
        FeatureGuideSection(
            id = 2,
            titleRes = R.string.fg_2_title,
            icon = Icons.Rounded.AccountBalanceWallet,
            tone = CandyTone.Mint,
            whatItDoesRes = R.string.fg_2_what,
            whyItIsUsefulRes = R.string.fg_2_why,
            stepResIds = listOf(R.string.fg_2_s1, R.string.fg_2_s2, R.string.fg_2_s3)
        ),
        FeatureGuideSection(
            id = 3,
            titleRes = R.string.fg_3_title,
            icon = Icons.AutoMirrored.Rounded.ReceiptLong,
            tone = CandyTone.Sunny,
            whatItDoesRes = R.string.fg_3_what,
            whyItIsUsefulRes = R.string.fg_3_why,
            stepResIds = listOf(R.string.fg_3_s1, R.string.fg_3_s2, R.string.fg_3_s3)
        ),
        FeatureGuideSection(
            id = 4,
            titleRes = R.string.fg_4_title,
            icon = Icons.Rounded.AutoMode,
            tone = CandyTone.Sky,
            whatItDoesRes = R.string.fg_4_what,
            whyItIsUsefulRes = R.string.fg_4_why,
            stepResIds = listOf(R.string.fg_4_s1, R.string.fg_4_s2, R.string.fg_4_s3)
        ),
        FeatureGuideSection(
            id = 5,
            titleRes = R.string.fg_5_title,
            icon = Icons.Rounded.PieChart,
            tone = CandyTone.Mint,
            whatItDoesRes = R.string.fg_5_what,
            whyItIsUsefulRes = R.string.fg_5_why,
            stepResIds = listOf(R.string.fg_5_s1, R.string.fg_5_s2, R.string.fg_5_s3)
        ),
        FeatureGuideSection(
            id = 6,
            titleRes = R.string.fg_6_title,
            icon = Icons.Rounded.Savings,
            tone = CandyTone.Coral,
            whatItDoesRes = R.string.fg_6_what,
            whyItIsUsefulRes = R.string.fg_6_why,
            stepResIds = listOf(R.string.fg_6_s1, R.string.fg_6_s2, R.string.fg_6_s3)
        ),
        FeatureGuideSection(
            id = 7,
            titleRes = R.string.fg_7_title,
            icon = Icons.Rounded.Payments,
            tone = CandyTone.Sunny,
            whatItDoesRes = R.string.fg_7_what,
            whyItIsUsefulRes = R.string.fg_7_why,
            stepResIds = listOf(R.string.fg_7_s1, R.string.fg_7_s2, R.string.fg_7_s3)
        ),
        FeatureGuideSection(
            id = 8,
            titleRes = R.string.fg_8_title,
            icon = Icons.Rounded.Handshake,
            tone = CandyTone.Peach,
            whatItDoesRes = R.string.fg_8_what,
            whyItIsUsefulRes = R.string.fg_8_why,
            stepResIds = listOf(R.string.fg_8_s1, R.string.fg_8_s2, R.string.fg_8_s3)
        ),
        FeatureGuideSection(
            id = 9,
            titleRes = R.string.fg_9_title,
            icon = Icons.AutoMirrored.Rounded.TrendingUp,
            tone = CandyTone.Mint,
            whatItDoesRes = R.string.fg_9_what,
            whyItIsUsefulRes = R.string.fg_9_why,
            stepResIds = listOf(R.string.fg_9_s1, R.string.fg_9_s2, R.string.fg_9_s3)
        ),
        FeatureGuideSection(
            id = 10,
            titleRes = R.string.fg_10_title,
            icon = Icons.Rounded.Storefront,
            tone = CandyTone.Sunny,
            whatItDoesRes = R.string.fg_10_what,
            whyItIsUsefulRes = R.string.fg_10_why,
            stepResIds = listOf(R.string.fg_10_s1, R.string.fg_10_s2, R.string.fg_10_s3)
        ),
        FeatureGuideSection(
            id = 11,
            titleRes = R.string.fg_11_title,
            icon = Icons.Rounded.FileDownload,
            tone = CandyTone.Sky,
            whatItDoesRes = R.string.fg_11_what,
            whyItIsUsefulRes = R.string.fg_11_why,
            stepResIds = listOf(R.string.fg_11_s1, R.string.fg_11_s2, R.string.fg_11_s3)
        ),
        FeatureGuideSection(
            id = 12,
            titleRes = R.string.fg_12_title,
            icon = Icons.Rounded.Shield,
            tone = CandyTone.Mint,
            whatItDoesRes = R.string.fg_12_what,
            whyItIsUsefulRes = R.string.fg_12_why,
            stepResIds = listOf(R.string.fg_12_s1, R.string.fg_12_s2, R.string.fg_12_s3)
        )
    )
}
