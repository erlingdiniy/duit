package com.diniy.duit.feature.onboarding

import com.diniy.duit.R
import androidx.compose.ui.res.stringResource
import com.diniy.duit.core.ui.components.CandyStatusBadge
import com.diniy.duit.core.ui.components.PrismaticButton
import com.diniy.duit.core.ui.components.PrismaticButtonVariant
import androidx.compose.ui.semantics.role
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.diniy.duit.BuildConfig
import com.diniy.duit.core.currency.MyrFormatter
import com.diniy.duit.core.ui.components.CandyBubbleCard
import com.diniy.duit.core.ui.components.CandyIconBlob
import com.diniy.duit.core.ui.components.CandyTone
import com.diniy.duit.core.ui.components.PrismaticBackground
import com.diniy.duit.core.ui.components.PrismaticTextField
import com.diniy.duit.core.ui.components.SpatialGlassPill
import com.diniy.duit.core.ui.components.candyPressable
import com.diniy.duit.core.ui.components.rememberDuitHaptic
import com.diniy.duit.core.ui.motion.DuitExpandableVisibility
import com.diniy.duit.core.ui.theme.SpatialTheme
import com.diniy.duit.domain.cards.CardLedger
import com.diniy.duit.domain.model.PrismaticAccentToken
import com.diniy.duit.domain.model.WalletType
import com.diniy.duit.feature.cards.MalaysianBankPresets
import com.diniy.duit.feature.notifications.ObservePermissionRefreshOnResume
import com.diniy.duit.feature.notifications.rememberNotificationPermissionRequester

/**
 * First-Time Setup screen for genuine new users.
 * Guides the user to create their primary wallet and configure optional preferences.
 */
@Composable
fun FirstTimeSetupScreen(
    hasOsNotificationPermission: Boolean,
    onPermissionUpdated: () -> Unit,
    onCompleteSetup: (
        walletName: String,
        walletType: WalletType,
        openingBalanceSen: Long,
        enableNotifications: Boolean,
        accentToken: PrismaticAccentToken,
        modules: OnboardingModuleChoice
    ) -> Unit,
    modifier: Modifier = Modifier,
    /** Lets a new user who wants to restore a backup skip wallet creation. */
    onSkipSetup: (() -> Unit)? = null,
    errorMessage: String? = null
) {
    val colors = SpatialTheme.colors
    // Sticker outlines belong to Candy Bubble only; Pure and Verde. stay clean.
    val ink = if (com.diniy.duit.core.ui.theme.LocalVisualTheme.current.isClean) androidx.compose.ui.graphics.Color.Transparent else colors.sticker
    val typography = SpatialTheme.typography
    val haptic = rememberDuitHaptic()
    val scrollState = rememberScrollState()

    var walletName by rememberSaveable { mutableStateOf("Cash") }
    var selectedWalletType by rememberSaveable { mutableStateOf(WalletType.CASH) }
    var openingBalanceInput by rememberSaveable { mutableStateOf("") }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }
    var notificationsEnabled by rememberSaveable { mutableStateOf(false) }
    var showFinancialOverview by rememberSaveable { mutableStateOf(true) }
    var trackCommission by rememberSaveable { mutableStateOf(false) }
    var addStarterCard by rememberSaveable { mutableStateOf(false) }
    var starterCardBank by rememberSaveable { mutableStateOf(MalaysianBankPresets.first().bank) }
    var starterCardLast4 by rememberSaveable { mutableStateOf("") }
    var starterCardIsCredit by rememberSaveable { mutableStateOf(false) }
    var enableCrashReporting by rememberSaveable { mutableStateOf(false) }
    var enableUsageAnalytics by rememberSaveable { mutableStateOf(false) }

    val permissionRequester = rememberNotificationPermissionRequester(
        hasOsPermission = hasOsNotificationPermission,
        onPermissionUpdated = onPermissionUpdated
    )
    ObservePermissionRefreshOnResume(onResumeAfterPause = onPermissionUpdated)

    PrismaticBackground(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Spacer(Modifier.height(8.dp))

                // Hero Header
                CandyIconBlob(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    tone = CandyTone.Mint,
                    size = 72.dp,
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.setup_title),
                        style = typography.screenHeading.copy(
                            fontFamily = SpatialTheme.typography.screenHeading.fontFamily, // theme display font (Fredoka in Candy/Pure, Plus Jakarta in Verde.)
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.primaryText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { heading() }
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.setup_subtitle),
                        style = typography.supportingInfo.copy(fontSize = 14.sp),
                        color = colors.secondaryText,
                        textAlign = TextAlign.Center
                    )
                }

                // Currency Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.floatingNavSurface)
                        .border(BorderStroke(1.5.dp, ink), RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.setup_currency),
                        style = typography.caption.copy(fontWeight = FontWeight.Bold),
                        color = colors.primaryText
                    )
                }

                // Wallet Configuration Card
                CandyBubbleCard(
                    tone = CandyTone.Neutral,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.setup_account_details),
                            style = typography.cardTitle.copy(fontSize = 16.sp),
                            color = colors.primaryText
                        )

                        // Wallet Name Input
                        PrismaticTextField(
                            value = walletName,
                            onValueChange = {
                                walletName = it
                                validationError = null
                            },
                            label = stringResource(R.string.setup_wallet_name),
                            placeholder = stringResource(R.string.setup_wallet_name_hint),
                            errorText = validationError,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                        )

                        // Account Type Selector
                        Text(
                            text = stringResource(R.string.setup_account_type),
                            style = typography.caption.copy(fontWeight = FontWeight.Bold),
                            color = colors.secondaryText
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WalletType.entries.forEach { type ->
                                val isSelected = selectedWalletType == type
                                val pillShape = RoundedCornerShape(16.dp)
                                val (icon, label) = when (type) {
                                    WalletType.CASH -> Icons.Rounded.Payments to stringResource(R.string.wallet_type_cash)
                                    WalletType.BANK -> Icons.Rounded.AccountBalance to stringResource(R.string.wallet_type_bank)
                                    WalletType.EWALLET -> Icons.Rounded.AccountBalanceWallet to stringResource(R.string.wallet_type_ewallet)
                                    WalletType.SAVINGS -> Icons.Rounded.Savings to stringResource(R.string.wallet_type_vault)
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .clip(pillShape)
                                        .background(if (isSelected) colors.coral else colors.floatingNavSurface)
                                        .border(
                                            BorderStroke(1.5.dp, if (isSelected) ink else colors.secondaryText.copy(alpha = 0.3f)),
                                            pillShape
                                        )
                                        .candyPressable(
                                            onClick = {
                                                haptic(HapticFeedbackType.TextHandleMove)
                                                selectedWalletType = type
                                                if (walletName.isBlank() || walletName in listOf("Cash", "Bank Account", "e-Wallet", "Savings Vault")) {
                                                    walletName = type.displayName
                                                }
                                            },
                                            onClickLabel = label
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (isSelected) colors.onCoral else colors.primaryText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = label,
                                            style = typography.caption.copy(
                                                fontSize = 11.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (isSelected) colors.onCoral else colors.primaryText
                                        )
                                    }
                                }
                            }
                        }

                        // Opening Balance Input
                        PrismaticTextField(
                            value = openingBalanceInput,
                            onValueChange = {
                                openingBalanceInput = it
                                validationError = null
                            },
                            label = stringResource(R.string.setup_opening_balance),
                            placeholder = "0.00",
                            prefixText = "RM ",
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Done
                            )
                        )
                    }
                }

                // Onboarding 3.0: pick the modules this user wants; maps onto existing settings only.
                CandyBubbleCard(
                    tone = CandyTone.Neutral,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.setup_modules_title),
                            style = typography.cardTitle.copy(fontSize = 16.sp),
                            color = colors.primaryText,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = stringResource(R.string.setup_modules_body),
                            style = typography.caption,
                            color = colors.secondaryText
                        )
                        ModuleToggleRow(
                            title = stringResource(R.string.setup_module_overview),
                            body = stringResource(R.string.setup_module_overview_body),
                            checked = showFinancialOverview,
                            onCheckedChange = { showFinancialOverview = it }
                        )
                        ModuleToggleRow(
                            title = stringResource(R.string.setup_module_commission),
                            body = stringResource(R.string.setup_module_commission_body),
                            checked = trackCommission,
                            onCheckedChange = { trackCommission = it }
                        )
                        ModuleToggleRow(
                            title = stringResource(R.string.setup_card_toggle_title),
                            body = stringResource(R.string.setup_card_toggle_body),
                            checked = addStarterCard,
                            onCheckedChange = {
                                addStarterCard = it
                                validationError = null
                            }
                        )
                        DuitExpandableVisibility(visible = addStarterCard) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MalaysianBankPresets.take(6).forEach { preset ->
                                        SpatialGlassPill(
                                            label = preset.bank,
                                            selected = starterCardBank == preset.bank,
                                            onClick = { starterCardBank = preset.bank }
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SpatialGlassPill(
                                        label = stringResource(R.string.setup_card_type_debit),
                                        selected = !starterCardIsCredit,
                                        onClick = { starterCardIsCredit = false },
                                        modifier = Modifier.weight(1f)
                                    )
                                    SpatialGlassPill(
                                        label = stringResource(R.string.setup_card_type_credit),
                                        selected = starterCardIsCredit,
                                        onClick = { starterCardIsCredit = true },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                PrismaticTextField(
                                    value = starterCardLast4,
                                    onValueChange = { raw ->
                                        starterCardLast4 = raw.filter(Char::isDigit).take(4)
                                        validationError = null
                                    },
                                    label = stringResource(R.string.setup_card_last4),
                                    placeholder = "4812",
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Done
                                    )
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.setup_modules_footer),
                            style = typography.caption,
                            color = colors.secondaryText
                        )
                    }
                }

                // Optional Preferences Card
                CandyBubbleCard(
                    tone = CandyTone.Neutral,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.setup_preferences),
                            style = typography.cardTitle.copy(fontSize = 16.sp),
                            color = colors.primaryText
                        )

                        // Notification Toggle Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.floatingNavSurface)
                                        .border(BorderStroke(1.5.dp, ink), RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Notifications,
                                        contentDescription = null,
                                        tint = colors.sunny,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Column {
                                    Text(
                                        text = stringResource(R.string.setup_reminders),
                                        style = typography.cardTitle.copy(fontSize = 14.sp),
                                        color = colors.primaryText
                                    )
                                    Text(
                                        text = stringResource(R.string.setup_reminders_body),
                                        style = typography.caption,
                                        color = colors.secondaryText
                                    )
                                }
                            }

                            // Shows the real Android permission state, never an assumed "on".
                            CandyStatusBadge(
                                text = if (hasOsNotificationPermission) stringResource(R.string.common_allowed) else stringResource(R.string.common_not_allowed),
                                tone = if (hasOsNotificationPermission) CandyTone.Mint else CandyTone.Neutral
                            )
                        }
                        if (!hasOsNotificationPermission) {
                            // Asked once, only when the user chooses it; "Not Now" is respected.
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PrismaticButton(
                                    text = stringResource(R.string.setup_enable_notifications),
                                    onClick = {
                                        notificationsEnabled = true
                                        permissionRequester.requestOrOpenSettings()
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                PrismaticButton(
                                    text = stringResource(R.string.common_not_now),
                                    onClick = { notificationsEnabled = false },
                                    variant = PrismaticButtonVariant.Ghost
                                )
                            }
                        }
                        // App Lock Notice
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.floatingNavSurface)
                                    .border(BorderStroke(1.5.dp, ink), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = colors.aqua,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.setup_security),
                                    style = typography.cardTitle.copy(fontSize = 14.sp),
                                    color = colors.primaryText
                                )
                                Text(
                                    text = stringResource(R.string.setup_security_body),
                                    style = typography.caption,
                                    color = colors.secondaryText
                                )
                            }
                        }

                        if (BuildConfig.PUBLIC_EDITION) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.setup_privacy_consent_title),
                                style = typography.cardTitle.copy(fontSize = 14.sp),
                                color = colors.primaryText
                            )
                            Text(
                                text = stringResource(R.string.setup_privacy_consent_body),
                                style = typography.caption,
                                color = colors.secondaryText
                            )
                            ModuleToggleRow(
                                title = stringResource(R.string.pr_crash_toggle_title),
                                body = stringResource(R.string.pr_crash_toggle_desc),
                                checked = enableCrashReporting,
                                onCheckedChange = { enableCrashReporting = it }
                            )
                            ModuleToggleRow(
                                title = stringResource(R.string.pr_analytics_toggle_title),
                                body = stringResource(R.string.pr_analytics_toggle_desc),
                                checked = enableUsageAnalytics,
                                onCheckedChange = { enableUsageAnalytics = it }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
            }

            // Finish Setup Button
            val finishLabel = stringResource(R.string.setup_finish)
            val nameRequired = stringResource(R.string.setup_error_name)
            val amountInvalid = stringResource(R.string.setup_error_amount)
            val cardInvalid = stringResource(R.string.setup_card_last4_error)
            val primaryShape = RoundedCornerShape(24.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .drawBehind {
                        val o = 3.dp.toPx()
                        val outline = primaryShape.createOutline(size, layoutDirection, this)
                        translate(left = 0f, top = o) { drawOutline(outline, ink) }
                    }
                    .clip(primaryShape)
                    .background(colors.coral)
                    .border(BorderStroke(2.dp, ink), primaryShape)
                    .candyPressable(
                        onClick = {
                            val trimmedName = walletName.trim()
                            if (trimmedName.isEmpty()) {
                                validationError = nameRequired
                                return@candyPressable
                            }
                            val balanceSen = if (openingBalanceInput.isBlank()) {
                                0L
                            } else {
                                MyrFormatter.parseToSen(openingBalanceInput) ?: run {
                                    validationError = amountInvalid
                                    return@candyPressable
                                }
                            }
                            val resolvedLast4 = if (addStarterCard) {
                                val cleaned = starterCardLast4.trim()
                                if (!CardLedger.isValidLast4(cleaned)) {
                                    validationError = cardInvalid
                                    return@candyPressable
                                }
                                cleaned
                            } else {
                                null
                            }
                            haptic(HapticFeedbackType.TextHandleMove)
                            onCompleteSetup(
                                trimmedName,
                                selectedWalletType,
                                balanceSen,
                                notificationsEnabled,
                                PrismaticAccentToken.AQUA,
                                OnboardingModuleChoice(
                                    showFinancialOverview = showFinancialOverview,
                                    trackCommission = trackCommission,
                                    starterCardBankName = if (resolvedLast4 != null) starterCardBank else null,
                                    starterCardLast4 = resolvedLast4,
                                    starterCardIsCredit = starterCardIsCredit,
                                    enableCrashReporting = if (BuildConfig.PUBLIC_EDITION) enableCrashReporting else false,
                                    enableUsageAnalytics = if (BuildConfig.PUBLIC_EDITION) enableUsageAnalytics else false
                                )
                            )
                        },
                        onClickLabel = finishLabel
                    )
                    .semantics {
                        role = Role.Button
                        contentDescription = finishLabel
                    },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = finishLabel,
                        style = typography.buttonLabel.copy(
                            fontFamily = SpatialTheme.typography.screenHeading.fontFamily, // theme display font (Fredoka in Candy/Pure, Plus Jakarta in Verde.)
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.onCoral
                    )
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = colors.onCoral,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    style = typography.caption,
                    color = colors.error,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
            }
            if (onSkipSetup != null) {
                androidx.compose.material3.TextButton(onClick = onSkipSetup, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.setup_later), style = typography.caption, color = colors.secondaryText)
                }
            }
        }
    }
}

/** Modules a new user chose during setup. Applied once to existing settings; changeable later in Settings. */
data class OnboardingModuleChoice(
    val showFinancialOverview: Boolean,
    val trackCommission: Boolean,
    val starterCardBankName: String? = null,
    val starterCardLast4: String? = null,
    val starterCardIsCredit: Boolean = false,
    val enableCrashReporting: Boolean = false,
    val enableUsageAnalytics: Boolean = false
)

@Composable
private fun ModuleToggleRow(
    title: String,
    body: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = typography.cardTitle.copy(fontSize = 14.sp), color = colors.primaryText)
            Text(text = body, style = typography.caption, color = colors.secondaryText)
        }
        // Row owns the toggle semantics; the switch is visual only.
        Switch(checked = checked, onCheckedChange = null)
    }
}
