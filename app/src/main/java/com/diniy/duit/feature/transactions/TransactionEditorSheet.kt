package com.diniy.duit.feature.transactions

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.diniy.duit.R
import com.diniy.duit.core.currency.MyrFormatter
import com.diniy.duit.core.ui.components.GlassCardTier
import com.diniy.duit.core.ui.components.PrismaticButton
import com.diniy.duit.core.ui.components.PrismaticButtonVariant
import com.diniy.duit.core.ui.components.PrismaticGlassCard
import com.diniy.duit.core.ui.components.PrismaticModalBottomSheet
import com.diniy.duit.core.ui.components.PrismaticTextField
import com.diniy.duit.core.ui.components.SpatialGlassPill
import com.diniy.duit.core.ui.components.candyPressable
import com.diniy.duit.core.ui.components.candySwitchColors
import com.diniy.duit.core.ui.components.rememberReducedMotionEnabled
import com.diniy.duit.core.ui.motion.DuitExpandableVisibility
import com.diniy.duit.core.ui.motion.DuitMotion
import com.diniy.duit.core.ui.theme.SpatialTheme
import com.diniy.duit.core.util.DateTimeFormatters
import com.diniy.duit.data.local.entity.CardEntity
import com.diniy.duit.domain.cards.CardKind
import com.diniy.duit.domain.model.AppSettingsSnapshot
import com.diniy.duit.domain.model.Category
import com.diniy.duit.domain.model.FinanceTransaction
import com.diniy.duit.domain.model.TransactionType
import com.diniy.duit.domain.model.Wallet
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.UUID

/**
 * Pure keypad state transition helper for rapid ringgit/sen entry:
 * avoids leading double-zeros, limits decimal digits to 2 and whole digits to 9.
 */
internal fun applyTransactionKeypadKey(current: String, key: String): String = when (key) {
    "BACKSPACE" -> current.dropLast(1)
    "CLEAR" -> ""
    "." -> when {
        '.' in current -> current
        current.isEmpty() -> "0."
        else -> "$current."
    }
    else -> {
        val digit = key.singleOrNull()?.takeIf { it.isDigit() } ?: return current
        when {
            '.' in current -> {
                val frac = current.substringAfter('.')
                if (frac.length >= 2) current else "$current$digit"
            }
            current == "0" -> if (digit == '0') "0" else digit.toString()
            current.length >= 9 -> current
            else -> "$current$digit"
        }
    }
}

/**
 * Resolves initial wallet ID prioritizing existing tx -> last-used per type -> user default wallet -> first spendable.
 */
internal fun resolveInitialTransactionWalletId(
    type: TransactionType,
    activeWallets: List<Wallet>,
    existingWalletId: Long?,
    defaultWalletId: Long?,
    appSettings: AppSettingsSnapshot?
): Long {
    val validIds = activeWallets.map { it.id }.toSet()
    val lastForType = when (type) {
        TransactionType.EXPENSE -> appSettings?.lastUsedExpenseWalletId
        TransactionType.INCOME -> appSettings?.lastUsedIncomeWalletId
        TransactionType.TRANSFER -> null
    }
    return existingWalletId?.takeIf { it in validIds }
        ?: lastForType?.takeIf { it in validIds }
        ?: defaultWalletId?.takeIf { it in validIds }
        ?: activeWallets.firstOrNull { !it.isExcludedFromSafeToSpend }?.id
        ?: activeWallets.firstOrNull()?.id
        ?: 0L
}

/**
 * Resolves initial category ID prioritizing existing tx -> last-used per type -> first active category.
 */
internal fun resolveInitialTransactionCategoryId(
    type: TransactionType,
    categories: List<Category>,
    existing: FinanceTransaction?,
    appSettings: AppSettingsSnapshot?
): Long? {
    if (type == TransactionType.TRANSFER) return null
    val available = categories.filter { it.type == type && !it.isArchived }
    val validIds = available.map { it.id }.toSet()
    val fromExisting = existing?.takeIf { it.type == type }?.let { tx ->
        available.firstOrNull {
            (tx.categoryId != null && it.id == tx.categoryId) || it.name == tx.category
        }?.id
    }
    val lastForType = when (type) {
        TransactionType.EXPENSE -> appSettings?.lastUsedExpenseCategoryId
        TransactionType.INCOME -> appSettings?.lastUsedIncomeCategoryId
        TransactionType.TRANSFER -> null
    }
    return fromExisting
        ?: lastForType?.takeIf { it in validIds }
        ?: available.firstOrNull()?.id
}

/**
 * Rapid `<10s` modal bottom sheet for creating or editing Income, Expense, and Transfer entries.
 * Features an instant in-sheet tactile numeric keypad, smart card/wallet prefill, integer sen math,
 * and unique submissionId tokens to prevent duplicate submissions.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionEditorSheet(
    wallets: List<Wallet>,
    categories: List<Category>,
    initialType: TransactionType = TransactionType.EXPENSE,
    existingTransaction: FinanceTransaction? = null,
    defaultWalletId: Long? = null,
    isSubmitting: Boolean = false,
    externalError: String? = null,
    onManageCategories: (TransactionType) -> Unit,
    onSubmit: (
        transaction: FinanceTransaction,
        startNewSalaryCycle: Boolean,
        salaryCycleLabel: String,
        onError: (String) -> Unit
    ) -> Unit = { _, _, _, _ -> },
    cards: List<CardEntity> = emptyList(),
    appSettings: AppSettingsSnapshot? = null,
    onOpenCommissionTools: (() -> Unit)? = null,
    onSubmitWithCard: ((
        transaction: FinanceTransaction,
        startNewSalaryCycle: Boolean,
        salaryCycleLabel: String,
        cardId: Long?,
        onError: (String) -> Unit
    ) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val view = LocalView.current
    val reducedMotion = rememberReducedMotionEnabled()

    val activeWallets = remember(wallets, existingTransaction) {
        wallets.filter {
            !it.isArchived ||
                it.id == existingTransaction?.walletId ||
                it.id == existingTransaction?.targetWalletId
        }
    }
    val activeCards = remember(cards) { cards.filter { !it.isArchived } }

    val isEditMode = existingTransaction != null
    val sessionSubmissionId = rememberSaveable(existingTransaction?.id) {
        existingTransaction?.submissionId ?: UUID.randomUUID().toString()
    }

    var selectedType by rememberSaveable(existingTransaction?.id) {
        mutableStateOf(existingTransaction?.type ?: initialType)
    }
    var amountInput by rememberSaveable(existingTransaction?.id) {
        mutableStateOf(
            existingTransaction?.let { MyrFormatter.formatInputValue(it.amountSen) } ?: ""
        )
    }
    var titleInput by rememberSaveable(existingTransaction?.id) {
        mutableStateOf(existingTransaction?.title ?: "")
    }
    var noteInput by rememberSaveable(existingTransaction?.id) {
        mutableStateOf(existingTransaction?.note ?: "")
    }
    var selectedWalletId by rememberSaveable(existingTransaction?.id, activeWallets.size, defaultWalletId) {
        mutableLongStateOf(
            resolveInitialTransactionWalletId(
                type = existingTransaction?.type ?: initialType,
                activeWallets = activeWallets,
                existingWalletId = existingTransaction?.walletId,
                defaultWalletId = defaultWalletId,
                appSettings = appSettings
            )
        )
    }
    var targetWalletId by rememberSaveable(existingTransaction?.id, activeWallets.size) {
        mutableLongStateOf(
            existingTransaction?.targetWalletId
                ?: activeWallets.firstOrNull { it.id != selectedWalletId }?.id
                ?: 0L
        )
    }
    var selectedCardId by rememberSaveable(existingTransaction?.id) {
        mutableStateOf<Long?>(null)
    }

    val availableCategories = remember(categories, selectedType) {
        categories.filter { it.type == selectedType && !it.isArchived }
    }

    var selectedCategoryId by rememberSaveable(existingTransaction?.id, selectedType) {
        mutableStateOf(
            resolveInitialTransactionCategoryId(
                type = selectedType,
                categories = categories,
                existing = existingTransaction,
                appSettings = appSettings
            )
        )
    }

    var occurredAtEpochMs by rememberSaveable(existingTransaction?.id) {
        mutableLongStateOf(existingTransaction?.occurredAtEpochMs ?: System.currentTimeMillis())
    }
    var startNewSalaryCycle by rememberSaveable(existingTransaction?.id) { mutableStateOf(false) }
    var salaryCycleLabel by rememberSaveable(existingTransaction?.id) { mutableStateOf("") }
    var showMoreDetails by rememberSaveable(existingTransaction?.id) {
        mutableStateOf(
            existingTransaction != null &&
                (existingTransaction.title.isNotBlank() || existingTransaction.note.isNotBlank())
        )
    }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }

    val selectedCard = activeCards.firstOrNull { it.id == selectedCardId }
    val selectedWallet = activeWallets.firstOrNull { it.id == selectedWalletId }
    val selectedCategory = availableCategories.firstOrNull { it.id == selectedCategoryId }
    val displayError = localError ?: externalError
    val isCreditPurchase = !isEditMode && selectedCard?.kind == CardKind.CREDIT && selectedType != TransactionType.TRANSFER

    val amountPulse = remember { Animatable(1f) }
    val keypadSpringSpec = DuitMotion.keypadSpring<Float>()
    LaunchedEffect(amountInput) {
        if (!reducedMotion && amountInput.isNotEmpty()) {
            amountPulse.snapTo(1.035f)
            amountPulse.animateTo(1f, keypadSpringSpec)
        } else {
            amountPulse.snapTo(1f)
        }
    }

    val typeAccent by animateColorAsState(
        targetValue = when (selectedType) {
            TransactionType.EXPENSE -> colors.expense
            TransactionType.INCOME -> colors.income
            TransactionType.TRANSFER -> colors.savings
        },
        animationSpec = DuitMotion.cardSpring(),
        label = "tx_type_accent"
    )

    PrismaticModalBottomSheet(
        title = if (isEditMode) stringResource(R.string.t_edit_transaction_8172) else stringResource(R.string.t_new_transaction_cfc6),
        subtitle = null,
        onDismissRequest = { if (!isSubmitting) onDismiss() }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (activeWallets.isEmpty() && activeCards.none { it.kind == CardKind.CREDIT }) {
                PrismaticGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    tier = GlassCardTier.Muted
                ) {
                    Text(
                        text = stringResource(R.string.tx_no_wallets),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.primaryText
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.tx_no_wallets_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText
                    )
                }
                PrismaticButton(
                    text = stringResource(R.string.common_close),
                    onClick = onDismiss,
                    variant = PrismaticButtonVariant.Secondary,
                    modifier = Modifier.fillMaxWidth()
                )
                return@PrismaticModalBottomSheet
            }

            // 1. Segmented Type Row (+ Commission shortcut if enabled)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TransactionType.entries.forEach { type ->
                    val pillAccent = when (type) {
                        TransactionType.EXPENSE -> colors.expense
                        TransactionType.INCOME -> colors.income
                        TransactionType.TRANSFER -> colors.savings
                    }
                    SpatialGlassPill(
                        label = com.diniy.duit.core.locale.tr(type.displayName),
                        selected = selectedType == type,
                        accentColor = pillAccent,
                        onClick = {
                            if (selectedType != type) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                selectedType = type
                                localError = null
                                if (type == TransactionType.TRANSFER) {
                                    selectedCardId = null
                                    if (targetWalletId == selectedWalletId) {
                                        targetWalletId = activeWallets.firstOrNull { it.id != selectedWalletId }?.id ?: 0L
                                    }
                                } else if (!isEditMode) {
                                    if (selectedCardId == null) {
                                        selectedWalletId = resolveInitialTransactionWalletId(
                                            type = type,
                                            activeWallets = activeWallets,
                                            existingWalletId = null,
                                            defaultWalletId = defaultWalletId,
                                            appSettings = appSettings
                                        )
                                    }
                                    selectedCategoryId = resolveInitialTransactionCategoryId(
                                        type = type,
                                        categories = categories,
                                        existing = null,
                                        appSettings = appSettings
                                    )
                                }
                            }
                        }
                    )
                }
                if (!isEditMode && onOpenCommissionTools != null) {
                    SpatialGlassPill(
                        label = stringResource(R.string.t_commission),
                        selected = false,
                        accentColor = colors.lavender,
                        onClick = {
                            onDismiss()
                            onOpenCommissionTools()
                        }
                    )
                }
            }

            // 2. Hero Amount Display (instant focus, zero IME wait)
            PrismaticGlassCard(
                modifier = Modifier.fillMaxWidth(),
                tier = GlassCardTier.Standard,
                accentTint = typeAccent,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.tx_amount),
                            style = typography.caption,
                            color = colors.secondaryText
                        )
                        val displayAmount = if (amountInput.isEmpty()) "0.00" else amountInput
                        Text(
                            text = "RM $displayAmount",
                            style = typography.largeBalance.copy(fontSize = 32.sp, letterSpacing = (-0.8).sp),
                            color = if (amountInput.isEmpty()) colors.secondaryText.copy(alpha = 0.65f) else typeAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.graphicsLayer {
                                val s = amountPulse.value
                                scaleX = s
                                scaleY = s
                            }
                        )
                    }
                    if (amountInput.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                amountInput = ""
                                localError = null
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = stringResource(R.string.tx_keypad_clear),
                                tint = colors.secondaryText
                            )
                        }
                    }
                }
                if (displayError != null) {
                    Text(
                        text = displayError,
                        style = typography.caption,
                        color = colors.expense,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            // 3. In-Sheet Tactile Numeric Keypad (1-tap speed)
            TransactionNumericKeypad(
                onKeyPress = { key ->
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    amountInput = applyTransactionKeypadKey(amountInput, key)
                    localError = null
                }
            )

            // 4. Quick Category Strip (Expense / Income)
            if (selectedType != TransactionType.TRANSFER) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.tx_category),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.primaryText
                        )
                        TextButton(
                            onClick = { onManageCategories(selectedType) },
                            modifier = Modifier.heightIn(min = 40.dp)
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.common_manage), style = typography.caption)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableCategories.forEach { cat ->
                            SpatialGlassPill(
                                label = cat.name,
                                selected = selectedCategoryId == cat.id,
                                accentColor = typeAccent,
                                leadingIcon = {
                                    Icon(
                                        imageVector = CategoryIconMapper.iconFor(cat.iconKey, selectedType),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                onClick = {
                                    selectedCategoryId = cat.id
                                    localError = null
                                }
                            )
                        }
                    }
                }
            }

            // 5. Optional Card Selector + Wallet Strip
            if (!isEditMode && selectedType != TransactionType.TRANSFER && activeCards.isNotEmpty() && onSubmitWithCard != null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.tx_pay_with_card),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primaryText
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpatialGlassPill(
                            label = stringResource(R.string.tx_none_card),
                            selected = selectedCardId == null,
                            onClick = { selectedCardId = null }
                        )
                        activeCards.forEach { card ->
                            SpatialGlassPill(
                                label = "${card.name} · ${card.last4}",
                                selected = selectedCardId == card.id,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.CreditCard,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                onClick = {
                                    selectedCardId = card.id
                                    localError = null
                                    if (card.kind != CardKind.CREDIT && card.walletId != null) {
                                        if (activeWallets.any { it.id == card.walletId }) {
                                            selectedWalletId = card.walletId
                                        }
                                    }
                                }
                            )
                        }
                    }
                    val activeSelCard = selectedCard
                    if (activeSelCard != null) {
                        val cardHint = if (activeSelCard.kind == CardKind.CREDIT) {
                            stringResource(R.string.tx_card_credit_hint)
                        } else {
                            val wName = activeWallets.firstOrNull { it.id == activeSelCard.walletId }?.name ?: "Wallet"
                            stringResource(R.string.tx_card_debit_hint, wName)
                        }
                        Text(cardHint, style = typography.caption, color = colors.secondaryText)
                    }
                }
            }

            if (!isCreditPurchase && activeWallets.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = when (selectedType) {
                            TransactionType.EXPENSE -> stringResource(R.string.tx_pay_wallet)
                            TransactionType.INCOME -> stringResource(R.string.tx_deposit_wallet)
                            TransactionType.TRANSFER -> stringResource(R.string.tx_from_wallet)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primaryText
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val walletPrivacy = com.diniy.duit.core.ui.state.LocalPrivacySettings.current
                        activeWallets.forEach { wallet ->
                            SpatialGlassPill(
                                label = "${wallet.name} (${com.diniy.duit.core.ui.state.PrivacyMask.formatBalance(wallet.balanceSen, walletPrivacy)})",
                                selected = selectedWalletId == wallet.id,
                                onClick = {
                                    selectedWalletId = wallet.id
                                    localError = null
                                    if (selectedCard != null && selectedCard.kind != CardKind.CREDIT && selectedCard.walletId != wallet.id) {
                                        selectedCardId = null
                                    }
                                    if (selectedType == TransactionType.TRANSFER && targetWalletId == wallet.id) {
                                        targetWalletId = activeWallets.firstOrNull { it.id != wallet.id }?.id ?: 0L
                                    }
                                }
                            )
                        }
                    }
                }
            }

            if (selectedType == TransactionType.TRANSFER) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.tx_to_wallet),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primaryText
                    )
                    if (activeWallets.size < 2) {
                        Text(
                            text = stringResource(R.string.tx_second_wallet),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.expense
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            activeWallets.filter { it.id != selectedWalletId }.forEach { wallet ->
                                SpatialGlassPill(
                                    label = wallet.name,
                                    selected = targetWalletId == wallet.id,
                                    onClick = {
                                        targetWalletId = wallet.id
                                        localError = null
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 6. Collapsible "More details" (Title, Date/Time, Salary cycle, Notes)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .candyPressable(
                        onClick = { showMoreDetails = !showMoreDetails },
                        onClickLabel = stringResource(if (showMoreDetails) R.string.tx_less_details else R.string.tx_more_details)
                    )
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(if (showMoreDetails) R.string.tx_less_details else R.string.tx_more_details),
                    style = typography.caption.copy(fontFamily = typography.cardTitle.fontFamily),
                    color = colors.primaryAction
                )
                Icon(
                    imageVector = if (showMoreDetails) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = colors.primaryAction,
                    modifier = Modifier.size(20.dp)
                )
            }

            DuitExpandableVisibility(visible = showMoreDetails) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrismaticTextField(
                        value = titleInput,
                        onValueChange = {
                            titleInput = it
                            localError = null
                        },
                        label = stringResource(R.string.tx_title),
                        placeholder = when (selectedType) {
                            TransactionType.EXPENSE -> "e.g. Lunch, Petrol, Electricity"
                            TransactionType.INCOME -> "e.g. Monthly Salary, Commission"
                            TransactionType.TRANSFER -> "e.g. Top up e-Wallet"
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PrismaticButton(
                            text = DateTimeFormatters.formatDateOnly(occurredAtEpochMs),
                            onClick = { showDatePicker = true },
                            variant = PrismaticButtonVariant.Secondary,
                            leadingIcon = { Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.weight(1f)
                        )
                        PrismaticButton(
                            text = DateTimeFormatters.formatTimeOnly(occurredAtEpochMs),
                            onClick = { showTimePicker = true },
                            variant = PrismaticButtonVariant.Secondary,
                            leadingIcon = { Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    PrismaticTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        label = stringResource(R.string.tx_notes),
                        placeholder = stringResource(R.string.t_reference_merchant_or_memo),
                        singleLine = false
                    )
                }
            }

            val isSalaryIncomeNew = !isEditMode &&
                selectedType == TransactionType.INCOME &&
                (selectedCategory?.name?.equals("Salary", ignoreCase = true) == true)

            if (isSalaryIncomeNew) {
                PrismaticGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    tier = GlassCardTier.Muted,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .toggleable(
                                value = startNewSalaryCycle,
                                role = Role.Switch,
                                onValueChange = { startNewSalaryCycle = it }
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.tx_save_new_cycle), style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                            Text(stringResource(R.string.tx_new_cycle_body), style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                        }
                        Switch(checked = startNewSalaryCycle, onCheckedChange = null, colors = candySwitchColors())
                    }
                    if (startNewSalaryCycle) {
                        Spacer(Modifier.height(10.dp))
                        val suggestedDate = DateTimeFormatters.toLocalDate(occurredAtEpochMs)
                        val defaultCycleHint = "${suggestedDate.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${suggestedDate.year} Cycle"
                        PrismaticTextField(
                            value = salaryCycleLabel,
                            onValueChange = { salaryCycleLabel = it },
                            label = stringResource(R.string.tx_cycle_label),
                            placeholder = defaultCycleHint
                        )
                    }
                }
            }

            // 7. Cancel & Save Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PrismaticButton(
                    text = stringResource(R.string.common_cancel),
                    onClick = onDismiss,
                    enabled = !isSubmitting,
                    variant = PrismaticButtonVariant.Secondary,
                    modifier = Modifier.weight(1f)
                )
                PrismaticButton(
                    text = when {
                        isEditMode -> stringResource(R.string.t_save)
                        isSalaryIncomeNew && startNewSalaryCycle -> "Save & Start Cycle"
                        else -> stringResource(R.string.t_save)
                    },
                    isLoading = isSubmitting,
                    enabled = !isSubmitting && (selectedType != TransactionType.TRANSFER || activeWallets.size >= 2),
                    onClick = {
                        val parsedAmount = MyrFormatter.parseToSen(amountInput)
                        if (parsedAmount == null || parsedAmount <= 0L) {
                            localError = "Enter an amount greater than RM 0.00."
                            return@PrismaticButton
                        }
                        if (!isCreditPurchase && selectedWallet == null) {
                            localError = "Select a wallet."
                            return@PrismaticButton
                        }
                        if (selectedType == TransactionType.TRANSFER) {
                            if (targetWalletId == 0L || targetWalletId == selectedWalletId) {
                                localError = "Select a different destination wallet."
                                return@PrismaticButton
                            }
                        }
                        val resolvedCategoryName = if (selectedType == TransactionType.TRANSFER) {
                            "Wallet Transfer"
                        } else {
                            selectedCategory?.name
                                ?: existingTransaction?.category
                                ?: selectedType.displayName
                        }
                        val resolvedTitle = titleInput.trim().ifEmpty {
                            when {
                                selectedType == TransactionType.TRANSFER -> {
                                    val targetName = activeWallets.firstOrNull { it.id == targetWalletId }?.name ?: "Wallet"
                                    "Transfer to $targetName"
                                }
                                selectedCard != null -> "${selectedCard.name} · $resolvedCategoryName"
                                else -> resolvedCategoryName
                            }
                        }

                        val tx = FinanceTransaction(
                            id = existingTransaction?.id ?: 0L,
                            walletId = selectedWallet?.id ?: selectedCard?.walletId ?: 0L,
                            targetWalletId = if (selectedType == TransactionType.TRANSFER) targetWalletId else null,
                            type = selectedType,
                            amountSen = parsedAmount,
                            category = resolvedCategoryName,
                            title = resolvedTitle,
                            note = noteInput.trim(),
                            commitmentId = existingTransaction?.commitmentId,
                            occurredAtEpochMs = occurredAtEpochMs,
                            createdAtEpochMs = existingTransaction?.createdAtEpochMs ?: System.currentTimeMillis(),
                            categoryId = if (selectedType == TransactionType.TRANSFER) null else selectedCategory?.id,
                            submissionId = sessionSubmissionId
                        )

                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        val activeCardForSubmit = selectedCardId?.takeIf { !isEditMode && selectedType != TransactionType.TRANSFER }
                        if (onSubmitWithCard != null) {
                            onSubmitWithCard(tx, isSalaryIncomeNew && startNewSalaryCycle, salaryCycleLabel, activeCardForSubmit) { err ->
                                localError = err
                            }
                        } else {
                            onSubmit(tx, isSalaryIncomeNew && startNewSalaryCycle, salaryCycleLabel) { err ->
                                localError = err
                            }
                        }
                    },
                    variant = PrismaticButtonVariant.Primary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (showDatePicker) {
        val currentZoned = Instant.ofEpochMilli(occurredAtEpochMs).atZone(ZoneId.systemDefault())
        val initialUtcMillis = currentZoned.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val pickedUtc = datePickerState.selectedDateMillis
                        if (pickedUtc != null) {
                            val pickedDate = Instant.ofEpochMilli(pickedUtc).atZone(ZoneOffset.UTC).toLocalDate()
                            val combined = LocalDateTime.of(pickedDate, currentZoned.toLocalTime())
                            occurredAtEpochMs = combined.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                        }
                        showDatePicker = false
                    }
                ) { Text(stringResource(R.string.common_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.common_cancel)) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val currentZoned = Instant.ofEpochMilli(occurredAtEpochMs).atZone(ZoneId.systemDefault())
        val timePickerState = rememberTimePickerState(
            initialHour = currentZoned.hour,
            initialMinute = currentZoned.minute
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text(stringResource(R.string.tx_select_time)) },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val pickedTime = LocalTime.of(timePickerState.hour, timePickerState.minute)
                        val combined = LocalDateTime.of(currentZoned.toLocalDate(), pickedTime)
                        occurredAtEpochMs = combined.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                        showTimePicker = false
                    }
                ) { Text(stringResource(R.string.common_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text(stringResource(R.string.common_cancel)) }
            }
        )
    }
}

@Composable
private fun TransactionNumericKeypad(
    onKeyPress: (String) -> Unit
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val rows = remember {
        listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf(".", "0", "BACKSPACE")
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row.forEach { key ->
                    val isBack = key == "BACKSPACE"
                    val keyShape = RoundedCornerShape(14.dp)
                    val a11yLabel = when (key) {
                        "BACKSPACE" -> "Backspace"
                        "." -> "Decimal point"
                        else -> "Digit $key"
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(keyShape)
                            .background(colors.elevatedSurface)
                            .border(BorderStroke(0.75.dp, colors.divider), keyShape)
                            .candyPressable(
                                onClick = { onKeyPress(key) },
                                onClickLabel = a11yLabel
                            )
                            .semantics { contentDescription = a11yLabel },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                contentDescription = null,
                                tint = colors.primaryText,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Text(
                                text = key,
                                style = typography.cardTitle.copy(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
                                color = colors.primaryText
                            )
                        }
                    }
                }
            }
        }
    }
}
