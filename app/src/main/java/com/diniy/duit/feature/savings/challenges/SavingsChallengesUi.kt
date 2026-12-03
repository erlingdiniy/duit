package com.diniy.duit.feature.savings.challenges

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.diniy.duit.R
import com.diniy.duit.core.currency.MyrFormatter
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.ui.graphics.vector.ImageVector
import com.diniy.duit.core.ui.components.CandyBubbleCard
import com.diniy.duit.core.ui.components.CandyIconBlob
import com.diniy.duit.core.ui.components.CandyDialog
import com.diniy.duit.core.ui.components.CandyFullScreenForm
import com.diniy.duit.core.ui.components.CandyTone
import com.diniy.duit.core.ui.components.PrismaticEmptyStateCard
import com.diniy.duit.core.ui.components.PrismaticTextField
import com.diniy.duit.core.ui.components.SpatialButtonVariant
import com.diniy.duit.core.ui.components.SpatialGlassButton
import com.diniy.duit.core.ui.components.SpatialGlassPill
import com.diniy.duit.core.ui.components.prismaticTween
import com.diniy.duit.core.ui.components.rememberReducedMotionEnabled
import com.diniy.duit.core.ui.state.LocalPrivacySettings
import com.diniy.duit.core.ui.state.PrivacyMask
import com.diniy.duit.core.ui.theme.SpatialTheme
import com.diniy.duit.core.util.DateTimeFormatters
import com.diniy.duit.domain.challenge.ChallengeCalculator
import com.diniy.duit.domain.challenge.ChallengeType
import com.diniy.duit.domain.challenge.GardenStage
import com.diniy.duit.domain.challenge.SavingsChallenge
import com.diniy.duit.domain.model.SavingsGoal

internal fun ChallengeType.label() = when (this) {
    ChallengeType.WEEK_52 -> "52-Week"
    ChallengeType.DAILY -> "Daily"
    ChallengeType.CUSTOM -> "Custom"
    ChallengeType.RANDOM -> "Random"
}

private fun ChallengeType.roundName() = when (this) {
    ChallengeType.WEEK_52 -> "Week"
    ChallengeType.DAILY -> "Day"
    else -> "Round"
}

/** One consistent vector icon per challenge type. */
internal fun ChallengeType.icon(): ImageVector = when (this) {
    ChallengeType.WEEK_52 -> Icons.Rounded.CalendarMonth
    ChallengeType.DAILY -> Icons.Rounded.Today
    ChallengeType.CUSTOM -> Icons.Rounded.Tune
    ChallengeType.RANDOM -> Icons.Rounded.Shuffle
}

internal fun GardenStage.label() = when (this) {
    GardenStage.SEED -> "Seed"
    GardenStage.SPROUT -> "Sprout · 25%"
    GardenStage.BUD -> "Bud · 50%"
    GardenStage.BLOOM -> "Bloom · 75%"
    GardenStage.HARVEST -> "Harvest · 100%"
}

private val STICKER_STAGES = GardenStage.entries - GardenStage.SEED

@Composable
private fun money(sen: Long) = PrivacyMask.formatAmount(sen, LocalPrivacySettings.current)

/** The Challenges view inside Planning → Savings. Progress comes from each goal's real savings. */
@Composable
fun SavingsChallengesSection(
    state: ChallengesUiState,
    isPreview: Boolean,
    onCreate: () -> Unit,
    onOpen: (Long) -> Unit,
    onRetry: () -> Unit
) {
    val colors = SpatialTheme.colors
    val type = SpatialTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when {
            state.isLoading -> Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_loading_your_challenges), style = type.supportingInfo, color = colors.secondaryText)
            state.errorMessage != null -> PrismaticEmptyStateCard(
                iconRes = R.drawable.ic_solar_planning, title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_challenges_didn_t_load), message = state.errorMessage,
                actionLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_retry), onActionClick = onRetry
            )
            state.items.isEmpty() -> PrismaticEmptyStateCard(
                iconRes = R.drawable.ic_solar_planning,
                title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_grow_a_savings_garden),
                message = if (state.activeGoals.isEmpty()) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_create_a_savings_goal_first_then_t_a7ea)
                else "Pick a goal and save a little at a time. Every real deposit helps your garden grow.",
                actionLabel = if (!isPreview && state.activeGoals.isNotEmpty()) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_start_a_challenge) else null,
                onActionClick = if (!isPreview && state.activeGoals.isNotEmpty()) onCreate else null
            )
            else -> {
                state.items.forEach { item -> ChallengeCard(item, onClick = { onOpen(item.challenge.id) }) }
                if (!isPreview && state.activeGoals.isNotEmpty()) {
                    SpatialGlassButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_start_a_challenge), onClick = onCreate, variant = SpatialButtonVariant.SecondaryGlass,
                        modifier = Modifier.fillMaxWidth())
                }
            }
        }
        state.actionMessage?.let { Text(it, style = type.caption, color = colors.error) }
    }
}

@Composable
private fun ChallengeCard(item: ChallengeItem, onClick: () -> Unit) {
    val colors = SpatialTheme.colors
    val type = SpatialTheme.typography
    val p = item.progress
    CandyBubbleCard(tone = CandyTone.Mint, onClick = onClick, onClickLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_open_challenge_44e1)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CandyIconBlob(icon = item.challenge.type.icon(), tone = CandyTone.Mint, size = 44.dp,
                modifier = Modifier.semantics { contentDescription = "${item.challenge.type.label()} challenge" })
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_x_challenge_03c7, (item.challenge.type.label())), style = type.cardTitle, color = colors.primaryText)
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_for_x_7430, item.goal.name), style = type.supportingInfo, color = colors.secondaryText)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                GardenIllustration(p.stage, 44.dp)
                Text("${p.percent}%", style = type.transactionAmount, color = colors.primaryText)
            }
        }
        Spacer(Modifier.height(10.dp))
        GardenBar(p.percent)
        Spacer(Modifier.height(8.dp))
        Text(
            when {
                item.challenge.isPaused -> "Paused · take your time"
                p.nextSlot == null -> "Garden complete!"
                else -> "Next: ${item.challenge.type.roundName()} ${p.nextSlot.index} · ${money(p.nextSlot.amountSen)}"
            },
            style = type.caption, color = colors.secondaryText
        )
        if (item.stickers.isNotEmpty()) {
            Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_x_of_x_stickers_collected_75f3, item.stickers.size, STICKER_STAGES.size), style = type.caption, color = colors.secondaryText)
        }
    }
}

@Composable
private fun GardenBar(percent: Int) {
    val colors = SpatialTheme.colors
    val fraction by animateFloatAsState(percent.coerceIn(0, 100) / 100f, prismaticTween(rememberReducedMotionEnabled(), 400), label = "garden")
    Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(colors.glassSurfaceSubtle)) {
        Box(Modifier.fillMaxWidth(fraction).height(10.dp).clip(RoundedCornerShape(5.dp)).background(colors.income))
    }
}

/** Challenge detail. "Save" opens the existing goal deposit flow, so only real money counts. */
@Composable
fun ChallengeDetail(
    item: ChallengeItem,
    safeToSpendSen: Long,
    isPreview: Boolean,
    onClose: () -> Unit,
    onSaveToGoal: (Long) -> Unit,
    onSkip: (Int) -> Unit,
    onUnskip: (Int) -> Unit,
    onSetPaused: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = SpatialTheme.colors
    val type = SpatialTheme.typography
    val p = item.progress
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    CandyFullScreenForm(title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_x_challenge_03c7, (item.challenge.type.label())), subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_for_x_7430, item.goal.name), onDismissRequest = onClose) {
        CandyBubbleCard(tone = CandyTone.Mint) {
            GardenIllustration(p.stage, 120.dp, modifier = Modifier.align(Alignment.CenterHorizontally))
            Text(p.stage.label(), style = type.cardTitle, color = colors.primaryText, modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(10.dp))
            GardenBar(p.percent)
            Spacer(Modifier.height(6.dp))
            Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_x_of_x_saved_x_fe6d, (money(p.savedSen)), (money(p.targetSen)), p.percent), style = type.supportingInfo, color = colors.secondaryText)
            Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_from_real_deposits_into_x_since_x_3b3f, item.goal.name, (DateTimeFormatters.formatEpochDay(item.challenge.startEpochDay))),
                style = type.caption, color = colors.secondaryText)
        }
        Spacer(Modifier.height(16.dp))
        Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_sticker_collection), style = type.sectionHeading, color = colors.primaryText, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            STICKER_STAGES.forEach { stage ->
                val earned = stage in item.stickers
                Box(
                    Modifier.size(56.dp).clip(CircleShape).background(if (earned) colors.sunny.copy(alpha = 0.35f) else colors.glassSurfaceSubtle),
                    contentAlignment = Alignment.Center
                ) {
                    GardenIllustration(stage, 40.dp, muted = !earned,
                        description = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_x_sticker_x_10b1, (stage.label()), (if (earned) "earned" else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_not_earned_yet_33aa))))
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        val next = p.nextSlot
        when {
            item.challenge.isPaused -> Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_paused_your_garden_waits_for_you_no_), style = type.supportingInfo, color = colors.secondaryText)
            next == null -> Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_every_round_is_done_lovely_work), style = type.supportingInfo, color = colors.secondaryText)
            else -> {
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_next_x_x_x_59d0, (item.challenge.type.roundName()), next.index, (money(next.amountSen))), style = type.cardTitle, color = colors.primaryText)
                Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_planned_for_x_e7cf, (DateTimeFormatters.formatEpochDay(next.dueEpochDay))), style = type.caption, color = colors.secondaryText)
                if (!ChallengeCalculator.isComfortable(next.amountSen, safeToSpendSen)) {
                    Spacer(Modifier.height(6.dp))
                    Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_money_looks_a_bit_tight_right_now_it),
                        style = type.supportingInfo, color = colors.secondaryText)
                }
                if (!isPreview) {
                    Spacer(Modifier.height(10.dp))
                    SpatialGlassButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_save_to_x_1dc6, item.goal.name), onClick = { onSaveToGoal(item.goal.id) }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    SpatialGlassButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_skip_this_round), onClick = { onSkip(next.index) }, variant = SpatialButtonVariant.Ghost,
                        modifier = Modifier.fillMaxWidth())
                }
            }
        }
        if (item.skipped.isNotEmpty() && !isPreview) {
            Spacer(Modifier.height(12.dp))
            Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_skipped_rounds), style = type.inputLabel, color = colors.secondaryText)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item.skipped.sorted().forEach { idx ->
                    SpatialGlassPill(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.f_x_x_undo_00bc, (item.challenge.type.roundName()), idx), onClick = { onUnskip(idx) })
                }
            }
        }
        if (!isPreview) {
            Spacer(Modifier.height(20.dp))
            SpatialGlassButton(
                text = if (item.challenge.isPaused) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_resume_challenge_eb74) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_pause_challenge_f574),
                onClick = { onSetPaused(!item.challenge.isPaused) },
                variant = SpatialButtonVariant.SecondaryGlass, modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            SpatialGlassButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_edit_challenge), onClick = onEdit, variant = SpatialButtonVariant.SecondaryGlass, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            SpatialGlassButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_delete_challenge), onClick = { confirmDelete = true }, variant = SpatialButtonVariant.Destructive,
                modifier = Modifier.fillMaxWidth())
        }
    }
    if (confirmDelete) {
        CandyDialog(onDismiss = { confirmDelete = false }) {
            Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_delete_this_challenge), style = type.sectionHeading, color = colors.primaryText, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.height(8.dp))
            Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_your_goal_and_the_money_in_it_stay_e),
                style = type.supportingInfo, color = colors.secondaryText)
            Spacer(Modifier.height(20.dp))
            SpatialGlassButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_delete_challenge), onClick = { confirmDelete = false; onDelete() },
                variant = SpatialButtonVariant.Destructive, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            SpatialGlassButton(text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_keep_it), onClick = { confirmDelete = false }, variant = SpatialButtonVariant.Ghost, modifier = Modifier.fillMaxWidth())
        }
    }
}

/** Create or edit a challenge linked to an existing active goal. */
@Composable
fun ChallengeEditor(
    existing: SavingsChallenge?,
    activeGoals: List<SavingsGoal>,
    onClose: () -> Unit,
    onSave: (SavingsChallenge?, Long?, ChallengeType, Long?, Int?, Int?, () -> Unit) -> String?
) {
    val colors = SpatialTheme.colors
    val type = SpatialTheme.typography
    var goalId by rememberSaveable { mutableStateOf(existing?.goalId ?: activeGoals.singleOrNull()?.id) }
    var kind by rememberSaveable { mutableStateOf(existing?.type ?: ChallengeType.WEEK_52) }
    var amount by rememberSaveable { mutableStateOf(existing?.let { MyrFormatter.formatInputValue(it.baseAmountSen) } ?: "") }
    var rounds by rememberSaveable { mutableStateOf(existing?.slotCount?.toString() ?: "30") }
    var every by rememberSaveable { mutableStateOf(existing?.intervalDays?.toString() ?: "7") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    CandyFullScreenForm(
        title = androidx.compose.ui.res.stringResource(if (existing == null) com.diniy.duit.R.string.ui_new_challenge else com.diniy.duit.R.string.ui_edit_challenge),
        subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_a_fun_plan_for_a_goal_only_real_depo),
        onDismissRequest = onClose
    ) {
        Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_savings_goal), style = type.inputLabel, color = colors.secondaryText)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            activeGoals.forEach { g -> SpatialGlassPill(label = g.name, selected = g.id == goalId, onClick = { goalId = g.id; error = null }) }
        }
        Spacer(Modifier.height(16.dp))
        Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_challenge_type), style = type.inputLabel, color = colors.secondaryText)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ChallengeType.entries.forEach { t -> SpatialGlassPill(label = t.label(), selected = t == kind, onClick = { kind = t; error = null }) }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            when (kind) {
                ChallengeType.WEEK_52 -> "Week 1 saves your amount, week 2 saves double, up to 52 weeks."
                ChallengeType.DAILY -> "Save the same small amount every day."
                ChallengeType.CUSTOM -> "Save the same amount on your own schedule."
                ChallengeType.RANDOM -> "Surprise amounts in a shuffled order, on your schedule."
            },
            style = type.caption, color = colors.secondaryText
        )
        Spacer(Modifier.height(16.dp))
        PrismaticTextField(
            value = amount, onValueChange = { amount = it; error = null },
            label = androidx.compose.ui.res.stringResource(if (kind == ChallengeType.WEEK_52 || kind == ChallengeType.RANDOM) com.diniy.duit.R.string.ui_starting_amount else com.diniy.duit.R.string.ui_amount_each_round),
            prefixText = "RM ", placeholder = "1.00",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
        )
        if (kind != ChallengeType.WEEK_52) {
            Spacer(Modifier.height(12.dp))
            PrismaticTextField(value = rounds, onValueChange = { rounds = it.filter(Char::isDigit); error = null },
                label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_number_of_rounds), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        }
        if (kind == ChallengeType.CUSTOM || kind == ChallengeType.RANDOM) {
            Spacer(Modifier.height(12.dp))
            PrismaticTextField(value = every, onValueChange = { every = it.filter(Char::isDigit); error = null },
                label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_every_how_many_days), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        }
        error?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, style = type.caption, color = colors.error)
        }
        Spacer(Modifier.height(24.dp))
        SpatialGlassButton(
            text = androidx.compose.ui.res.stringResource(if (existing == null) com.diniy.duit.R.string.ui_start_challenge else com.diniy.duit.R.string.ui_save_changes),
            onClick = {
                error = onSave(existing, goalId, kind, MyrFormatter.parseToSen(amount), rounds.toIntOrNull(), every.toIntOrNull(), onClose)
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
