package com.diniy.duit.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.diniy.duit.R
import com.diniy.duit.core.ui.components.CandyBubbleCard
import com.diniy.duit.core.ui.components.CandyTone
import com.diniy.duit.core.ui.components.PrismaticBackground
import com.diniy.duit.core.ui.components.candyPressable
import com.diniy.duit.core.ui.components.rememberDuitHaptic
import com.diniy.duit.core.ui.theme.LocalVisualTheme
import com.diniy.duit.core.ui.theme.SpatialTheme
import com.diniy.duit.domain.model.OnboardingGoal

@Composable
fun OnboardingGoalsPage(
    initialGoals: Set<OnboardingGoal>,
    onContinue: (Set<OnboardingGoal>) -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit,
    onClosePreview: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val isClean = LocalVisualTheme.current.isClean
    val ink = if (isClean) Color.Transparent else colors.sticker
    val haptic = rememberDuitHaptic()

    var selected by rememberSaveable {
        mutableStateOf(
            if (initialGoals.isEmpty()) setOf(OnboardingGoal.DAILY_SPENDING, OnboardingGoal.BUDGET_SAVE)
            else initialGoals
        )
    }

    BackHandler(onBack = onBack)

    PrismaticBackground(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.floatingNavSurface)
                        .then(if (isClean) Modifier else Modifier.border(BorderStroke(1.5.dp, ink), RoundedCornerShape(14.dp)))
                        .candyPressable(onClick = onBack, onClickLabel = stringResource(R.string.t_back)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.t_back), tint = colors.primaryText, modifier = Modifier.size(20.dp))
                }
                if (onClosePreview != null) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.floatingNavSurface)
                            .candyPressable(onClick = onClosePreview, onClickLabel = stringResource(R.string.common_close)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.common_close), tint = colors.primaryText, modifier = Modifier.size(20.dp))
                    }
                } else {
                    Spacer(Modifier.width(48.dp))
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.onboard_goals_title),
                    style = typography.screenHeading,
                    color = colors.primaryText,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = stringResource(R.string.onboard_goals_subtitle),
                    style = typography.supportingInfo,
                    color = colors.secondaryText
                )
                Spacer(Modifier.height(4.dp))

                OnboardingGoal.entries.forEach { goal ->
                    val isChecked = goal in selected
                    val (icon, titleRes, descRes) = goalMeta(goal)
                    GoalChoiceCard(
                        icon = icon,
                        title = stringResource(titleRes),
                        description = stringResource(descRes),
                        selected = isChecked,
                        onToggle = {
                            haptic(HapticFeedbackType.TextHandleMove)
                            selected = if (isChecked) selected - goal else selected + goal
                        }
                    )
                }
                Spacer(Modifier.height(6.dp))
            }

            Spacer(Modifier.height(8.dp))

            OnboardingPrimaryCta(
                label = stringResource(R.string.t_onboard_continue),
                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                onClick = {
                    haptic(HapticFeedbackType.TextHandleMove)
                    onContinue(selected)
                }
            )
            TextButton(
                onClick = onSkip,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.onboard_skip), style = typography.caption, color = colors.secondaryText)
            }
        }
    }
}

private fun goalMeta(goal: OnboardingGoal): Triple<ImageVector, Int, Int> = when (goal) {
    OnboardingGoal.DAILY_SPENDING -> Triple(Icons.Rounded.Payments, R.string.onboard_goal_daily_title, R.string.onboard_goal_daily_desc)
    OnboardingGoal.BUDGET_SAVE -> Triple(Icons.Rounded.Savings, R.string.onboard_goal_budget_title, R.string.onboard_goal_budget_desc)
    OnboardingGoal.AUTO_TRACK -> Triple(Icons.Rounded.AutoMode, R.string.onboard_goal_auto_title, R.string.onboard_goal_auto_desc)
    OnboardingGoal.BILLS_DEBTS -> Triple(Icons.Rounded.CalendarMonth, R.string.onboard_goal_bills_title, R.string.onboard_goal_bills_desc)
    OnboardingGoal.INVESTMENTS -> Triple(Icons.AutoMirrored.Rounded.TrendingUp, R.string.onboard_goal_invest_title, R.string.onboard_goal_invest_desc)
    OnboardingGoal.BUSINESS -> Triple(Icons.Rounded.Storefront, R.string.onboard_goal_biz_title, R.string.onboard_goal_biz_desc)
    OnboardingGoal.FAMILY -> Triple(Icons.Rounded.Groups, R.string.onboard_goal_family_title, R.string.onboard_goal_family_desc)
}

@Composable
private fun GoalChoiceCard(
    icon: ImageVector,
    title: String,
    description: String,
    selected: Boolean,
    onToggle: () -> Unit
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val isClean = LocalVisualTheme.current.isClean
    val shape = RoundedCornerShape(20.dp)
    val borderColor = if (selected) colors.primaryAction else colors.divider

    CandyBubbleCard(
        tone = if (selected) CandyTone.Mint else CandyTone.Neutral,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .border(BorderStroke(if (selected) 2.dp else if (isClean) 0.75.dp else 1.5.dp, borderColor), shape)
            .toggleable(value = selected, role = Role.Checkbox, onValueChange = { onToggle() })
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) colors.primaryAction.copy(alpha = if (colors.isDark) 0.24f else 0.14f) else colors.baseSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) colors.primaryAction else colors.secondaryText,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = typography.cardTitle.copy(fontSize = 15.sp), color = colors.primaryText)
                Text(description, style = typography.caption, color = colors.secondaryText)
            }
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(if (selected) colors.primaryAction else colors.baseSurface)
                    .border(BorderStroke(1.dp, if (selected) colors.primaryAction else colors.divider), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = colors.onPrimaryAction,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
