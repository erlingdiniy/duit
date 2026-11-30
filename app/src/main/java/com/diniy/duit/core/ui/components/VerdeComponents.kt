package com.diniy.duit.core.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.rounded.Add
import kotlinx.coroutines.launch
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.diniy.duit.core.ui.state.LocalPrivacySettings
import com.diniy.duit.core.ui.theme.SpatialTheme
import com.diniy.duit.core.ui.theme.VerdePalette
import com.diniy.duit.domain.model.FinanceTransaction
import com.diniy.duit.domain.model.TransactionType
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/*
 * Verde. component kit (v11.1.0). Shapes and spacing follow the approved mockup:
 * 24dp cards, pill buttons, a floating pill nav with a centre lime + button, flat surfaces.
 */

/**
 * Expense totals (sen) for Monday..Sunday of the week containing [today].
 * Transfers and income are ignored; amounts are summed as Long so nothing is rounded.
 */
fun weeklyExpenseSen(
    transactions: List<FinanceTransaction>,
    today: LocalDate,
    zone: ZoneId = ZoneId.systemDefault()
): List<Long> {
    val monday = today.with(DayOfWeek.MONDAY)
    val totals = LongArray(7)
    transactions.forEach { tx ->
        if (tx.type != TransactionType.EXPENSE) return@forEach
        val day = Instant.ofEpochMilli(tx.occurredAtEpochMs).atZone(zone).toLocalDate()
        val idx = (day.toEpochDay() - monday.toEpochDay()).toInt()
        if (idx in 0..6) totals[idx] += tx.amountSen
    }
    return totals.toList()
}

private val WeekdayInitials = listOf("M", "T", "W", "T", "F", "S", "S")

/** Rounded weekly bars. The highlighted day is drawn in the strong accent; bars grow in once. */
@Composable
fun VerdeWeeklyBars(
    valuesSen: List<Long>,
    highlightIndex: Int,
    modifier: Modifier = Modifier,
    barHeight: Dp = 44.dp,
    masked: Boolean = false
) {
    val colors = SpatialTheme.colors
    val reduced = rememberReducedMotionEnabled()
    val grow = remember { Animatable(if (reduced) 1f else 0f) }
    val growMs = SpatialTheme.motion.durationEmphasizedMs * 2
    LaunchedEffect(Unit) { if (!reduced) grow.animateTo(1f, prismaticTween(reducedMotion = false, durationMillis = growMs)) }
    val max = (valuesSen.maxOrNull() ?: 0L).coerceAtLeast(1L)
    val track = if (colors.isDark) Color.White.copy(alpha = 0.10f) else VerdePalette.MutedOlive.copy(alpha = 0.55f)
    val strong = if (colors.isDark) VerdePalette.Lime else VerdePalette.DeepOlive
    val soft = if (colors.isDark) VerdePalette.Sage.copy(alpha = 0.75f) else VerdePalette.Lime
    Row(
        modifier = modifier
            .fillMaxWidth()
            // Values are private: TalkBack gets a summary, never per-day amounts when masked.
            .clearAndSetSemantics { contentDescription = if (masked) "Weekly spending chart, hidden for privacy" else "Weekly spending chart" },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        valuesSen.forEachIndexed { i, v ->
            val fraction = if (masked) 0.35f else (v.toFloat() / max).coerceIn(0.06f, 1f)
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Box(
                    Modifier
                        .height(barHeight)
                        .width(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(track),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(fraction)
                            // Grow in the draw phase only: no recomposition per animation frame.
                            .graphicsLayer {
                                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                                scaleY = grow.value
                            }
                            .clip(RoundedCornerShape(50))
                            .background(if (i == highlightIndex) strong else soft)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = WeekdayInitials.getOrElse(i) { "" },
                    style = SpatialTheme.typography.caption,
                    color = colors.secondaryText
                )
            }
        }
    }
}

enum class VerdePillStyle { Dark, Lime, Soft }

/** Pill button with press scale and haptic. 48dp min touch target. */
@Composable
fun VerdePillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: VerdePillStyle = VerdePillStyle.Lime,
    icon: ImageVector? = null
) {
    val colors = SpatialTheme.colors
    val (bg, fg) = when (style) {
        VerdePillStyle.Dark -> if (colors.isDark) Color.White.copy(alpha = 0.10f) to colors.primaryText else VerdePalette.DeepOlive to VerdePalette.LightCard
        VerdePillStyle.Lime -> VerdePalette.Lime to VerdePalette.DeepOlive
        VerdePillStyle.Soft -> colors.baseSurface to colors.primaryText
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reduced = rememberReducedMotionEnabled()
    val haptic = rememberDuitHaptic()
    val motion = SpatialTheme.motion
    val scale by animateFloatAsState(
        if (pressed && !reduced) motion.pressedScaleButton else 1f,
        prismaticSpring(reduced, motion.pressDampingRatio, motion.pressStiffness),
        label = "verde_pill"
    )
    Row(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button) {
                haptic(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Very large font sizes drop the decorative icon so the label keeps its room.
        val largeFont = androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.5f
        if (icon != null && !largeFont) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, style = SpatialTheme.typography.buttonLabel, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Round icon button used in Verde. headers (eye, bell, calendar, settings). */
@Composable
fun VerdeIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    badge: Boolean = false,
    surface: Color? = null
) {
    val colors = SpatialTheme.colors
    val haptic = rememberDuitHaptic()
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClickLabel = contentDescription) {
                haptic(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (filled) colors.primaryAction else surface ?: colors.elevatedSurface),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = contentDescription,
                tint = if (filled) colors.onPrimaryAction else colors.primaryText,
                modifier = Modifier.size(20.dp)
            )
        }
        if (badge) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-6).dp, y = 6.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(VerdePalette.Lime)
            )
        }
    }
}

/**
 * Verde. Home hero: total balance, weekly spending bars and Income / Expense pills.
 * Safe to Spend stays on the card so no Home information is lost.
 */
@Composable
fun VerdeBalanceHeroCard(
    totalBalanceSen: Long,
    walletCount: Int,
    safeToSpendSen: Long,
    activeReservePeriodLabel: String,
    weeklySen: List<Long>,
    todayIndex: Int,
    onToggleBalanceVisibility: () -> Unit,
    onAddIncome: () -> Unit,
    onAddExpense: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val masked = LocalPrivacySettings.current.isAnyMaskActive
    SpatialGlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(SpatialTheme.geometry.radiusXl),
        containerColor = colors.elevatedSurface
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Total balance", style = typography.supportingInfo, color = colors.secondaryText)
                    SpatialAnimatedCounterText(
                        amountSen = totalBalanceSen,
                        accessibilityLabel = "Total balance",
                        style = typography.largeBalance,
                        color = colors.primaryText
                    )
                    Text(
                        text = if (walletCount == 1) "Across 1 wallet" else "Across $walletCount wallets",
                        style = typography.caption,
                        color = colors.secondaryText
                    )
                }
                VerdeIconButton(
                    icon = if (masked) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = if (masked) "Show amounts" else "Hide amounts",
                    onClick = onToggleBalanceVisibility,
                    surface = colors.baseSurface
                )
            }
            Spacer(Modifier.height(16.dp))
            VerdeWeeklyBars(valuesSen = weeklySen, highlightIndex = todayIndex, masked = masked)
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.baseSurface)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Safe to spend", style = typography.caption, color = colors.secondaryText)
                    Text(
                        text = activeReservePeriodLabel,
                        style = typography.caption,
                        color = colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                SpatialAnimatedCounterText(
                    amountSen = safeToSpendSen,
                    accessibilityLabel = "Safe to spend",
                    style = typography.transactionAmount,
                    color = if (safeToSpendSen < 0L) colors.expense else colors.primaryText
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                VerdePillButton(
                    text = "Income",
                    onClick = onAddIncome,
                    style = VerdePillStyle.Dark,
                    icon = Icons.AutoMirrored.Rounded.CallReceived,
                    modifier = Modifier.weight(1f)
                )
                VerdePillButton(
                    text = "Expense",
                    onClick = onAddExpense,
                    style = VerdePillStyle.Lime,
                    icon = Icons.AutoMirrored.Rounded.CallMade,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * Verde. floating pill navigation: four tabs with a sliding round indicator and a centre lime + button.
 * Tabs are icon-only like the mockup; each keeps its label for TalkBack.
 */
@Composable
fun VerdeFloatingBottomBar(
    items: List<PrismaticNavItem>,
    currentRoute: String,
    onSelect: (PrismaticNavItem) -> Unit,
    onQuickAddClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val colors = SpatialTheme.colors
    val reduced = rememberReducedMotionEnabled()
    val haptic = rememberDuitHaptic()
    val selectedIndex = items.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
    val hasCenter = onQuickAddClick != null && items.size == 4
    val slots = if (hasCenter) items.size + 1 else items.size
    val selectedSlot = if (hasCenter && selectedIndex >= 2) selectedIndex + 1 else selectedIndex
    val slot by animateFloatAsState(
        targetValue = selectedSlot.toFloat(),
        animationSpec = prismaticSpring(reduced, SpatialTheme.motion.spatialDampingRatio, SpatialTheme.motion.spatialStiffness),
        label = "verde_nav_slot"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .shadow(SpatialTheme.geometry.elevationFloatingLight, RoundedCornerShape(50), ambientColor = colors.glassShadowAmbient, spotColor = colors.glassShadowSpot)
                .clip(RoundedCornerShape(50))
                .background(colors.floatingNavSurface)
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            val slotWidth = maxWidth / slots
            val indicator = 44.dp
            Box(
                Modifier
                    .offset { IntOffset(((slotWidth * slot) + (slotWidth - indicator) / 2).roundToPx(), 0) }
                    .padding(top = 2.dp)
                    .size(indicator)
                    .clip(CircleShape)
                    .background(colors.floatingNavActivePill)
            )
            Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                items.forEachIndexed { index, item ->
                    if (hasCenter && index == 2) {
                        VerdeCenterAddButton(onClick = { haptic(HapticFeedbackType.TextHandleMove); onQuickAddClick?.invoke() })
                    }
                    VerdeNavTab(
                        item = item,
                        selected = index == selectedIndex,
                        onClick = {
                            if (index != selectedIndex) {
                                haptic(HapticFeedbackType.SegmentTick)
                                onSelect(item)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun RowScope.VerdeNavTab(item: PrismaticNavItem, selected: Boolean, onClick: () -> Unit) {
    val colors = SpatialTheme.colors
    val selectedInk = if (colors.isDark) VerdePalette.DeepOlive else VerdePalette.LightCard
    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .semantics(mergeDescendants = true) { this.selected = selected }
            .clickable(role = Role.Tab, onClickLabel = "Open ${item.label}", onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(item.iconRes),
            contentDescription = item.contentDescription,
            tint = if (selected) selectedInk else colors.secondaryText,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun RowScope.VerdeCenterAddButton(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reduced = rememberReducedMotionEnabled()
    val motion = SpatialTheme.motion
    val press by animateFloatAsState(
        if (pressed && !reduced) 1f else 0f,
        prismaticSpring(reduced, motion.pressDampingRatio, motion.pressStiffness),
        label = "verde_add"
    )
    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .graphicsLayer { val s = 1f - 0.08f * press; scaleX = s; scaleY = s }
                .size(48.dp)
                .clip(CircleShape)
                .background(VerdePalette.Lime)
                .semantics { contentDescription = "Quick add transaction or action" }
                .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClickLabel = "Quick add", onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.Add,
                contentDescription = null,
                tint = VerdePalette.DeepOlive,
                modifier = Modifier.size(26.dp).graphicsLayer { rotationZ = 90f * press }
            )
        }
    }
}

/** Index of [today] inside its Monday-first week (0..6). */
fun weekdayIndex(today: LocalDate): Int = today.dayOfWeek.value - 1

private enum class VerdeTileStyle { Lime, Dark, Card }

/**
 * Verde. Quick Action sheet: Expense (lime) and Income (deep olive) lead, Transfer and Commission
 * follow as calm cards, Manage Categories sits below as a pill row. Same actions as the other themes.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun VerdeQuickActionSheet(
    onDismiss: () -> Unit,
    onSelectTransactionType: (TransactionType) -> Unit,
    /** Null hides the Commission tile (Commission Tracking off). */
    onOpenCommissionTools: (() -> Unit)?,
    onOpenCategories: () -> Unit
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var closing by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    // Slide the sheet away first, then run exactly one action.
    fun closeThen(action: () -> Unit) {
        if (closing) return
        closing = true
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            onDismiss()
            action()
        }
    }
    SpatialGlassBottomSheetSurface(
        title = "Quick Action",
        subtitle = "Record money in or out, or open your tools",
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                VerdeActionTile("Expense", "Record spend", Icons.AutoMirrored.Rounded.CallMade, VerdeTileStyle.Lime,
                    Modifier.weight(1f)) { closeThen { onSelectTransactionType(TransactionType.EXPENSE) } }
                VerdeActionTile("Income", "Salary or credit", Icons.AutoMirrored.Rounded.CallReceived, VerdeTileStyle.Dark,
                    Modifier.weight(1f)) { closeThen { onSelectTransactionType(TransactionType.INCOME) } }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                VerdeActionTile("Transfer", "Between wallets", Icons.Rounded.SwapHoriz, VerdeTileStyle.Card,
                    Modifier.weight(1f)) { closeThen { onSelectTransactionType(TransactionType.TRANSFER) } }
                if (onOpenCommissionTools != null) {
                    VerdeActionTile("Commission", "Sales, profit & payout", Icons.Rounded.Calculate, VerdeTileStyle.Card,
                        Modifier.weight(1f)) { closeThen { onOpenCommissionTools() } }
                } else {
                    Spacer(Modifier.weight(1f))
                }
            }
            val haptic = rememberDuitHaptic()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(50))
                    .background(colors.baseSurface)
                    .clickable(role = Role.Button, onClickLabel = "Manage categories") {
                        haptic(HapticFeedbackType.TextHandleMove)
                        closeThen { onOpenCategories() }
                    }
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(colors.elevatedSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Category, contentDescription = null, tint = colors.primaryText, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Manage Categories", style = typography.cardTitle, color = colors.primaryText)
                    Text("Income & expense categories", style = typography.caption, color = colors.secondaryText)
                }
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.secondaryText)
                Spacer(Modifier.width(8.dp))
            }
        }
    }
}

@Composable
private fun VerdeActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    style: VerdeTileStyle,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val (bg, ink, sub, iconBg) = when (style) {
        VerdeTileStyle.Lime -> listOf(VerdePalette.Lime, VerdePalette.DeepOlive, VerdePalette.DeepOlive.copy(alpha = 0.72f), VerdePalette.DeepOlive.copy(alpha = 0.10f))
        VerdeTileStyle.Dark -> if (colors.isDark) {
            listOf(colors.glassSurfaceElevated, colors.primaryText, colors.secondaryText, Color.White.copy(alpha = 0.10f))
        } else {
            listOf(VerdePalette.DeepOlive, VerdePalette.LightCard, VerdePalette.LightCard.copy(alpha = 0.72f), Color.White.copy(alpha = 0.12f))
        }
        VerdeTileStyle.Card -> listOf(colors.baseSurface, colors.primaryText, colors.secondaryText, colors.elevatedSurface)
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reduced = rememberReducedMotionEnabled()
    val haptic = rememberDuitHaptic()
    val motion = SpatialTheme.motion
    val scale by animateFloatAsState(
        if (pressed && !reduced) motion.pressedScaleCard else 1f,
        prismaticSpring(reduced, motion.pressDampingRatio, motion.pressStiffness),
        label = "verde_tile"
    )
    Column(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .heightIn(min = 112.dp)
            .clip(RoundedCornerShape(SpatialTheme.geometry.radiusLg))
            .background(bg)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClickLabel = title) {
                haptic(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(16.dp)
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(iconBg), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(title, style = typography.cardTitle, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, style = typography.caption, color = sub, maxLines = 2)
    }
}
