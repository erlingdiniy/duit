package com.diniy.duit.feature.budgets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.diniy.duit.core.currency.MyrFormatter
import com.diniy.duit.core.ui.components.GlassCardTier
import com.diniy.duit.core.ui.components.PrismaticBadge
import com.diniy.duit.core.ui.components.PrismaticButton
import com.diniy.duit.core.ui.components.PrismaticButtonVariant
import com.diniy.duit.core.ui.components.PrismaticErrorBanner
import com.diniy.duit.core.ui.components.PrismaticGlassCard
import com.diniy.duit.core.ui.components.PrismaticModalBottomSheet
import com.diniy.duit.core.ui.components.PrismaticTextField
import com.diniy.duit.core.ui.theme.LocalPrismaticGlass
import com.diniy.duit.core.util.DateTimeFormatters
import com.diniy.duit.domain.calculator.BudgetCalculator
import com.diniy.duit.domain.calculator.BudgetProgress
import com.diniy.duit.domain.model.Budget
import com.diniy.duit.domain.model.BudgetPeriodType
import com.diniy.duit.domain.model.BudgetScope
import com.diniy.duit.domain.model.BudgetWarningLevel
import com.diniy.duit.domain.model.Category
import com.diniy.duit.domain.model.PrismaticAccentToken
import com.diniy.duit.domain.model.SalaryCycle
import com.diniy.duit.domain.model.TransactionType
import com.diniy.duit.feature.savings.SavingsIconMapper
import com.diniy.duit.feature.transactions.CategoryIconMapper
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BudgetEditorSheet(
    existingBudget: Budget?,
    initialPeriodType: BudgetPeriodType,
    initialYearMonth: YearMonth,
    initialCycleId: Long?,
    salaryCycles: List<SalaryCycle>,
    categories: List<Category>,
    onSave: (Budget, onError: (String) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    suggestedIncomeSen: Long? = null
) {
    val expenseCategories = categories.filter { it.type == TransactionType.EXPENSE && !it.isArchived }

    var scope by rememberSaveable(existingBudget?.id) {
        mutableStateOf(existingBudget?.scope ?: BudgetScope.CATEGORY)
    }
    var periodType by rememberSaveable(existingBudget?.id) {
        mutableStateOf(existingBudget?.periodType ?: initialPeriodType)
    }
    var yearMonthStr by rememberSaveable(existingBudget?.id) {
        mutableStateOf(
            existingBudget?.yearMonth?.takeIf { it.isNotBlank() } ?: initialYearMonth.toString()
        )
    }
    var selectedCycleId by rememberSaveable(existingBudget?.id) {
        mutableStateOf(
            existingBudget?.salaryCycleId
                ?: initialCycleId
                ?: salaryCycles.lastOrNull { it.isActive }?.id
                ?: salaryCycles.lastOrNull()?.id
        )
    }
    var selectedCategoryId by rememberSaveable(existingBudget?.id) {
        mutableStateOf(
            existingBudget?.categoryId
                ?: expenseCategories.firstOrNull {
                    existingBudget == null || it.name.equals(existingBudget.categoryName, ignoreCase = true)
                }?.id
                ?: expenseCategories.firstOrNull()?.id
        )
    }
    var limitInput by rememberSaveable(existingBudget?.id) {
        mutableStateOf(
            if (existingBudget != null && existingBudget.limitSen > 0L) {
                MyrFormatter.formatInputValue(existingBudget.limitSen)
            } else {
                ""
            }
        )
    }
    var customName by rememberSaveable(existingBudget?.id) {
        mutableStateOf(existingBudget?.name.orEmpty())
    }
    var note by rememberSaveable(existingBudget?.id) {
        mutableStateOf(existingBudget?.note.orEmpty())
    }
    var accentToken by rememberSaveable(existingBudget?.id) {
        mutableStateOf(existingBudget?.accentToken ?: PrismaticAccentToken.LAVENDER)
    }
    var show503020Guide by rememberSaveable(existingBudget?.id) { mutableStateOf(false) }
    var guideIncomeInput by rememberSaveable(existingBudget?.id) {
        mutableStateOf(suggestedIncomeSen?.takeIf { it > 0L }?.let { MyrFormatter.formatInputValue(it) }.orEmpty())
    }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var isSubmitting by rememberSaveable { mutableStateOf(false) }

    val selectedCategory = expenseCategories.firstOrNull { it.id == selectedCategoryId }

    PrismaticModalBottomSheet(
        title = androidx.compose.ui.res.stringResource(if (existingBudget == null) com.diniy.duit.R.string.ui_new_budget else com.diniy.duit.R.string.ui_edit_budget),
        subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.bud_subtitle),
        onDismissRequest = onDismiss
    ) {
        if (errorMessage != null) {
            PrismaticErrorBanner(
                message = errorMessage!!,
                onDismiss = { errorMessage = null }
            )
            Spacer(Modifier.height(10.dp))
        }

        Text(
            text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.bud_scope),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BudgetScope.entries.forEach { option ->
                FilterChip(
                    selected = scope == option,
                    onClick = {
                        scope = option
                        errorMessage = null
                        if (option == BudgetScope.OVERALL) {
                            accentToken = PrismaticAccentToken.LAVENDER
                        }
                    },
                    label = { Text(com.diniy.duit.core.locale.tr(option.displayName)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Text(
            text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.bud_period_type),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BudgetPeriodType.entries.forEach { option ->
                FilterChip(
                    selected = periodType == option,
                    onClick = {
                        periodType = option
                        errorMessage = null
                    },
                    label = { Text(com.diniy.duit.core.locale.tr(option.label)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        if (periodType == BudgetPeriodType.MONTHLY) {
            val currentYm = runCatching { YearMonth.parse(yearMonthStr) }.getOrElse { initialYearMonth }
            PrismaticGlassCard(
                modifier = Modifier.fillMaxWidth(),
                tier = GlassCardTier.Muted,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { yearMonthStr = currentYm.minusMonths(1).toString() }) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_previous_month))
                    }
                    Text(
                        text = BudgetCalculator.formatYearMonthLabel(currentYm.toString()),
                        style = MaterialTheme.typography.titleSmall
                    )
                    IconButton(onClick = { yearMonthStr = currentYm.plusMonths(1).toString() }) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_next_month))
                    }
                }
            }
        } else {
            if (salaryCycles.isEmpty()) {
                Text(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.bud_need_cycle),
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalPrismaticGlass.current.cautionText
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    salaryCycles.forEach { cycle ->
                        FilterChip(
                            selected = selectedCycleId == cycle.id,
                            onClick = {
                                selectedCycleId = cycle.id
                                errorMessage = null
                            },
                            label = { Text(cycle.label) }
                        )
                    }
                }
            }
        }

        if (scope == BudgetScope.CATEGORY) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.bud_category),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                expenseCategories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategoryId == cat.id,
                        onClick = {
                            selectedCategoryId = cat.id
                            accentToken = cat.accentToken
                            errorMessage = null
                        },
                        label = { Text(cat.name) },
                        leadingIcon = {
                            Icon(
                                imageVector = CategoryIconMapper.iconFor(cat.iconKey, TransactionType.EXPENSE),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        if (existingBudget == null) {
            PrismaticButton(
                text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.bud_503020_toggle),
                onClick = { show503020Guide = !show503020Guide },
                variant = PrismaticButtonVariant.Ghost,
                modifier = Modifier.fillMaxWidth()
            )
            com.diniy.duit.core.ui.motion.DuitExpandableVisibility(visible = show503020Guide) {
                PrismaticGlassCard(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    tier = GlassCardTier.Muted,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.bud_503020_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    PrismaticTextField(
                        value = guideIncomeInput,
                        onValueChange = { guideIncomeInput = it },
                        label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.bud_503020_income_label),
                        placeholder = "4000.00",
                        prefixText = "RM ",
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done
                        )
                    )
                    val parsedIncome = MyrFormatter.parseToSen(guideIncomeInput)?.takeIf { it > 0L }
                    if (parsedIncome != null) {
                        val split = BudgetCalculator.compute503020SplitSen(parsedIncome)
                        val splitPrivacy = com.diniy.duit.core.ui.state.LocalPrivacySettings.current
                        val fmtSplit: (Long) -> String = { com.diniy.duit.core.ui.state.PrivacyMask.formatAmount(it, splitPrivacy) }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.bud_503020_needs), style = MaterialTheme.typography.bodySmall)
                            Text(fmtSplit(split.needsSen), style = MaterialTheme.typography.labelLarge)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.bud_503020_wants), style = MaterialTheme.typography.bodySmall)
                            Text(fmtSplit(split.wantsSen), style = MaterialTheme.typography.labelLarge)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.bud_503020_savings), style = MaterialTheme.typography.bodySmall)
                            Text(fmtSplit(split.savingsSen), style = MaterialTheme.typography.labelLarge)
                        }
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PrismaticButton(
                                text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.bud_503020_apply_needs),
                                variant = PrismaticButtonVariant.Secondary,
                                onClick = {
                                    limitInput = MyrFormatter.formatInputValue(split.needsSen)
                                    if (customName.isBlank()) customName = "Needs (50%)"
                                }
                            )
                            PrismaticButton(
                                text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.bud_503020_apply_wants),
                                variant = PrismaticButtonVariant.Secondary,
                                onClick = {
                                    limitInput = MyrFormatter.formatInputValue(split.wantsSen)
                                    if (customName.isBlank()) customName = "Wants (30%)"
                                }
                            )
                            if (scope == BudgetScope.OVERALL) {
                                PrismaticButton(
                                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.bud_503020_apply_spending),
                                    variant = PrismaticButtonVariant.Primary,
                                    onClick = {
                                        limitInput = MyrFormatter.formatInputValue(split.needsSen + split.wantsSen)
                                        if (customName.isBlank()) customName = "Monthly Spending (80%)"
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        PrismaticTextField(
            value = limitInput,
            onValueChange = {
                limitInput = it
                errorMessage = null
            },
            label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.bud_limit),
            placeholder = "500.00",
            prefixText = "RM ",
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Next
            )
        )

        Spacer(Modifier.height(10.dp))

        PrismaticTextField(
            value = customName,
            onValueChange = { customName = it },
            label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.bud_label),
            placeholder = if (scope == BudgetScope.OVERALL) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.ui_overall_monthly_cap) else (selectedCategory?.name ?: androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.ui_category_limit)),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            )
        )

        Spacer(Modifier.height(10.dp))

        PrismaticTextField(
            value = note,
            onValueChange = { note = it },
            label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.bud_note),
            placeholder = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_personal_reminder_for_this_spending_),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done
            )
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.bud_accent),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            PrismaticAccentToken.entries.forEach { token ->
                val (accentColor, _, _) = SavingsIconMapper.accentColors(token)
                FilterChip(
                    selected = accentToken == token,
                    onClick = { accentToken = token },
                    label = {
                        Text(
                            token.name.lowercase()
                                .replace('_', ' ')
                                .replaceFirstChar { it.uppercase() }
                        )
                    },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(accentColor)
                        )
                    }
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PrismaticButton(
                text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_cancel),
                onClick = onDismiss,
                variant = PrismaticButtonVariant.Secondary,
                enabled = !isSubmitting,
                modifier = Modifier.weight(1f)
            )
            PrismaticButton(
                text = androidx.compose.ui.res.stringResource(if (existingBudget == null) com.diniy.duit.R.string.ui_save_budget else com.diniy.duit.R.string.ui_save_changes),
                isLoading = isSubmitting,
                enabled = !isSubmitting,
                onClick = {
                    val limitSen = MyrFormatter.parseToSen(limitInput)
                    if (limitSen == null || limitSen <= 0L) {
                        errorMessage = "Enter a spending limit greater than RM 0.00."
                        return@PrismaticButton
                    }
                    if (periodType == BudgetPeriodType.SALARY_CYCLE && selectedCycleId == null) {
                        errorMessage = "Select a salary cycle for this budget."
                        return@PrismaticButton
                    }
                    if (scope == BudgetScope.CATEGORY && selectedCategory == null && existingBudget?.categoryName.isNullOrBlank()) {
                        errorMessage = "Select an expense category."
                        return@PrismaticButton
                    }

                    val catName = if (scope == BudgetScope.CATEGORY) {
                        selectedCategory?.name ?: existingBudget?.categoryName.orEmpty()
                    } else {
                        ""
                    }
                    val now = System.currentTimeMillis()
                    val candidate = Budget(
                        id = existingBudget?.id ?: 0L,
                        name = customName.trim(),
                        scope = scope,
                        periodType = periodType,
                        yearMonth = if (periodType == BudgetPeriodType.MONTHLY) yearMonthStr else "",
                        salaryCycleId = if (periodType == BudgetPeriodType.SALARY_CYCLE) selectedCycleId else null,
                        categoryId = if (scope == BudgetScope.CATEGORY) (selectedCategory?.id ?: existingBudget?.categoryId) else null,
                        categoryName = catName,
                        limitSen = limitSen,
                        accentToken = accentToken,
                        note = note.trim(),
                        isArchived = existingBudget?.isArchived ?: false,
                        createdAtEpochMs = existingBudget?.createdAtEpochMs ?: now,
                        updatedAtEpochMs = now
                    )
                    isSubmitting = true
                    onSave(candidate) { err ->
                        isSubmitting = false
                        errorMessage = err
                    }
                },
                modifier = Modifier.weight(1.4f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BudgetDetailSheet(
    progress: BudgetProgress,
    categories: List<Category>,
    isPreview: Boolean,
    onEdit: () -> Unit,
    onToggleArchive: (id: Long, archived: Boolean, onError: (String) -> Unit) -> Unit,
    onDelete: (id: Long, onError: (String) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalPrismaticGlass.current
    val budget = progress.budget
    val category = budget.categoryId?.let { id -> categories.firstOrNull { it.id == id } }
    val (accentColor, badgeBg, badgeFg) = SavingsIconMapper.accentColors(budget.accentToken)

    var errorText by rememberSaveable { mutableStateOf<String?>(null) }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }

    val statusColor = when (progress.warningLevel) {
        BudgetWarningLevel.SAFE -> accentColor
        BudgetWarningLevel.APPROACHING_80 -> glass.peachAccent
        BudgetWarningLevel.AT_LIMIT_100, BudgetWarningLevel.EXCEEDED -> MaterialTheme.colorScheme.error
    }

    PrismaticModalBottomSheet(
        title = budget.name,
        subtitle = "${com.diniy.duit.core.locale.tr(budget.periodType.label)} · ${progress.periodLabel}",
        onDismissRequest = onDismiss
    ) {
        if (errorText != null) {
            PrismaticErrorBanner(
                message = errorText!!,
                onDismiss = { errorText = null }
            )
            Spacer(Modifier.height(10.dp))
        }

        PrismaticGlassCard(
            modifier = Modifier.fillMaxWidth(),
            tier = GlassCardTier.Elevated,
            accentTint = statusColor,
            contentPadding = PaddingValues(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(badgeBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (budget.scope == BudgetScope.OVERALL) {
                                Icons.Rounded.AccountBalanceWallet
                            } else {
                                CategoryIconMapper.iconFor(category?.iconKey, TransactionType.EXPENSE)
                            },
                            contentDescription = null,
                            tint = badgeFg,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    val detailPrivacy = com.diniy.duit.core.ui.state.LocalPrivacySettings.current
                    Column {
                        Text(
                            text = com.diniy.duit.core.ui.state.PrivacyMask.formatBalance(progress.spentSen, detailPrivacy),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_of_x_limit_8968, com.diniy.duit.core.ui.state.PrivacyMask.formatBalance(progress.limitSen, detailPrivacy)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                PrismaticBadge(
                    label = if (budget.isArchived) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_archived) else progress.usedPercentDisplay,
                    containerColor = when (progress.warningLevel) {
                        BudgetWarningLevel.SAFE -> badgeBg
                        BudgetWarningLevel.APPROACHING_80 -> glass.peachContainer
                        BudgetWarningLevel.AT_LIMIT_100, BudgetWarningLevel.EXCEEDED -> MaterialTheme.colorScheme.errorContainer
                    },
                    contentColor = when (progress.warningLevel) {
                        BudgetWarningLevel.SAFE -> badgeFg
                        BudgetWarningLevel.APPROACHING_80 -> glass.onPeachContainer
                        BudgetWarningLevel.AT_LIMIT_100, BudgetWarningLevel.EXCEEDED -> MaterialTheme.colorScheme.onErrorContainer
                    }
                )
            }

            Spacer(Modifier.height(12.dp))

            LinearProgressIndicator(
                progress = { progress.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(50)),
                color = statusColor,
                trackColor = glass.glassSurfaceMuted,
                strokeCap = StrokeCap.Round
            )

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val warnPrivacy = com.diniy.duit.core.ui.state.LocalPrivacySettings.current
                val overTxt = com.diniy.duit.core.ui.state.PrivacyMask.formatBalance(progress.overspentSen, warnPrivacy)
                val remTxt = com.diniy.duit.core.ui.state.PrivacyMask.formatBalance(progress.remainingSen, warnPrivacy)
                Text(
                    text = when (progress.warningLevel) {
                        BudgetWarningLevel.EXCEEDED -> "Over budget by $overTxt"
                        BudgetWarningLevel.AT_LIMIT_100 -> "100% of limit used · ${if (warnPrivacy.isAnyMaskActive) com.diniy.duit.core.ui.state.PrivacyMask.MASKED_MYR else "RM 0.00"} left"
                        BudgetWarningLevel.APPROACHING_80 -> "$remTxt left · Approaching limit"
                        BudgetWarningLevel.SAFE -> "$remTxt remaining"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = when (progress.warningLevel) {
                        BudgetWarningLevel.EXCEEDED -> MaterialTheme.colorScheme.error
                        BudgetWarningLevel.AT_LIMIT_100, BudgetWarningLevel.APPROACHING_80 -> glass.cautionText
                        BudgetWarningLevel.SAFE -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                if (progress.warningLevel != BudgetWarningLevel.SAFE) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (budget.note.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = budget.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_eligible_expenses_in_period_x_14a4, progress.matchingTransactions.size),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))

        if (progress.matchingTransactions.isEmpty()) {
            Text(
                text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.bud_no_tx),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                progress.matchingTransactions.take(15).forEach { tx ->
                    PrismaticGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        tier = GlassCardTier.Muted,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tx.title.ifBlank { tx.category },
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "${tx.category} · ${DateTimeFormatters.formatTimestamp(tx.occurredAtEpochMs)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            val txPrivacy = com.diniy.duit.core.ui.state.LocalPrivacySettings.current
                            Text(
                                text = if (txPrivacy.privacyModeEnabled) com.diniy.duit.core.ui.state.PrivacyMask.MASKED_MYR else "-${MyrFormatter.format(tx.amountSen)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        if (!isPreview) {
            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = glass.glassBorderSubtle)
            Spacer(Modifier.height(12.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PrismaticButton(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.bud_edit),
                    onClick = onEdit,
                    variant = PrismaticButtonVariant.Secondary
                )
                PrismaticButton(
                    text = if (budget.isArchived) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_restore_3cbe) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_archive),
                    onClick = {
                        onToggleArchive(budget.id, !budget.isArchived) { err ->
                            errorText = err
                        }
                    },
                    variant = PrismaticButtonVariant.Ghost
                )
                PrismaticButton(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_delete),
                    onClick = { showDeleteConfirm = true },
                    variant = PrismaticButtonVariant.Ghost
                )
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_delete_x_0c60, budget.name)) },
            text = {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.bud_delete_body))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(budget.id) { err -> errorText = err }
                    }
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_cancel)) }
            }
        )
    }
}
