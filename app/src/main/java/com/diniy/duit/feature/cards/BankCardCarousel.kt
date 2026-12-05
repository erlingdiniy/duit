package com.diniy.duit.feature.cards

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.diniy.duit.DuitApplication
import com.diniy.duit.R
import com.diniy.duit.core.currency.MyrFormatter
import com.diniy.duit.core.ui.components.CandyStatusBadge
import com.diniy.duit.core.ui.components.CandyTone
import com.diniy.duit.core.ui.components.PrismaticButton
import com.diniy.duit.core.ui.components.PrismaticButtonVariant
import com.diniy.duit.core.ui.components.PrismaticMoneyField
import com.diniy.duit.core.ui.components.PrismaticTextField
import com.diniy.duit.core.ui.components.SpatialGlassBottomSheetSurface
import com.diniy.duit.core.ui.components.SpatialGlassCard
import com.diniy.duit.core.ui.components.SpatialGlassPill
import com.diniy.duit.core.ui.components.SpatialGlassTier
import com.diniy.duit.core.ui.components.candyPressable
import com.diniy.duit.core.ui.components.rememberReducedMotionEnabled
import com.diniy.duit.core.ui.motion.DuitExpandableVisibility
import com.diniy.duit.core.ui.motion.DuitMotion
import com.diniy.duit.core.ui.state.LocalPrivacySettings
import com.diniy.duit.core.ui.state.PrivacyMask
import com.diniy.duit.core.ui.theme.LocalVisualTheme
import com.diniy.duit.core.ui.theme.SpatialTheme
import com.diniy.duit.data.local.entity.CardEntity
import com.diniy.duit.data.local.entity.CardEntryEntity
import com.diniy.duit.domain.cards.CardKind
import com.diniy.duit.domain.cards.CardLedger
import com.diniy.duit.domain.cards.EntryKind
import com.diniy.duit.domain.model.DebtDirection
import com.diniy.duit.domain.model.PrismaticAccentToken
import com.diniy.duit.domain.model.VisualTheme
import com.diniy.duit.domain.model.Wallet
import com.diniy.duit.domain.model.WalletType
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.abs

@Immutable
data class BankPreset(
    val bank: String,
    val primaryArgb: Long,
    val secondaryArgb: Long,
    val defaultNetwork: String
)

internal val MalaysianBankPresets = listOf(
    BankPreset("Maybank", 0xFF202022, 0xFF8E6D08, "VISA"),
    BankPreset("CIMB", 0xFF780E1A, 0xFF2B060B, "MASTERCARD"),
    BankPreset("Public Bank", 0xFF9C1B30, 0xFF3E1019, "VISA"),
    BankPreset("RHB", 0xFF0A4D7C, 0xFF06253E, "VISA"),
    BankPreset("Hong Leong", 0xFF173D7A, 0xFF0B1C3D, "MASTERCARD"),
    BankPreset("GXBank", 0xFF3F2378, 0xFF1B0F3A, "MASTERCARD"),
    BankPreset("Touch 'n Go", 0xFF0B58B8, 0xFF072B5E, "VISA"),
    BankPreset("AmBank", 0xFF7D242E, 0xFF1D2433, "VISA"),
    BankPreset("OCBC", 0xFF8C1D18, 0xFF2E1E1D, "MASTERCARD")
)

private val CarouselCardColors = listOf(
    0xFF202022,
    0xFF780E1A,
    0xFF0A4D7C,
    0xFF3F2378,
    0xFF0F5132,
    0xFF173D7A,
    0xFF5E6A4C,
    0xFFB8860B
)

private val CardNetworkOptions = listOf("VISA", "MASTERCARD", "MYDEBIT", "AMEX", "UNIONPAY", "OTHER")

/**
 * Pure deterministic ordering helper for user cards:
 * respects saved [cardOrderIds], appends newly added cards cleanly, and prioritizes [defaultCardId]
 * when no custom order exists yet.
 */
fun orderCards(
    cards: List<CardEntity>,
    cardOrderIds: List<Long>,
    defaultCardId: Long?
): List<CardEntity> {
    val active = cards.filter { !it.isArchived }
    if (active.isEmpty()) return emptyList()
    if (cardOrderIds.isNotEmpty()) {
        val byId = active.associateBy { it.id }
        val ordered = cardOrderIds.mapNotNull { byId[it] }
        val remaining = active.filter { it.id !in cardOrderIds }.sortedBy { it.id }
        return ordered + remaining
    }
    if (defaultCardId != null) {
        val defaultCard = active.firstOrNull { it.id == defaultCardId }
        if (defaultCard != null) {
            return listOf(defaultCard) + active.filter { it.id != defaultCardId }.sortedBy { it.id }
        }
    }
    return active.sortedBy { it.id }
}

/**
 * Computes new [cardOrderIds] after shifting [cardId] by [delta] (-1 left, +1 right).
 */
fun shiftCardOrder(
    currentCards: List<CardEntity>,
    cardId: Long,
    delta: Int
): List<Long> {
    val ids = currentCards.map { it.id }.toMutableList()
    val idx = ids.indexOf(cardId)
    val target = idx + delta
    if (idx < 0 || target !in ids.indices) return ids
    val moved = ids.removeAt(idx)
    ids.add(target, moved)
    return ids
}

/**
 * Interactive swipeable Malaysian Bank Card carousel, shared across Home and Wallets & Cards.
 * Clearly distinguishes recorded linked-wallet balances from credit card liabilities without double-counting.
 */
@Composable
fun BankCardCarouselSection(
    cards: List<CardEntity>,
    entries: List<CardEntryEntity>,
    wallets: List<Wallet>,
    defaultCardId: Long?,
    cardOrderIds: List<Long>,
    onSetDefaultCard: (Long?) -> Unit,
    onReorderCards: (List<Long>) -> Unit,
    onOpenCardsManager: () -> Unit,
    isSamplePreview: Boolean = false,
    allowQuickEdit: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val reducedMotion = rememberReducedMotionEnabled()

    val orderedCards = remember(cards, cardOrderIds, defaultCardId) {
        orderCards(cards, cardOrderIds, defaultCardId)
    }
    val walletsById = remember(wallets) { wallets.associateBy { it.id } }

    var inspectedCardId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editingCardId by rememberSaveable { mutableStateOf<Long?>(null) } // -1L = new card
    var customizingCardId by rememberSaveable { mutableStateOf<Long?>(null) }

    if (orderedCards.isEmpty()) {
        SpatialGlassCard(
            modifier = modifier.fillMaxWidth(),
            tier = SpatialGlassTier.Standard,
            onClick = if (!isSamplePreview && allowQuickEdit) ({ editingCardId = -1L }) else onOpenCardsManager,
            onClickLabel = stringResource(R.string.ex_add_your_first_card)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 46.dp, height = 32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(colors.primaryAction, colors.primaryAction.copy(alpha = 0.72f))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.CreditCard, contentDescription = null, tint = colors.onPrimaryAction, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.ex_add_your_first_card),
                        style = typography.cardTitle,
                        color = colors.primaryText
                    )
                    Text(
                        text = stringResource(R.string.st_debit_credit_prepaid_cards_statements_an),
                        style = typography.caption,
                        color = colors.secondaryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colors.primaryAction.copy(alpha = if (colors.isDark) 0.18f else 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.primaryAction, modifier = Modifier.size(18.dp))
                }
            }
        }
    } else {
        val pagerState = rememberPagerState(pageCount = { orderedCards.size })
        Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(end = if (orderedCards.size > 1) 28.dp else 0.dp),
                pageSpacing = 12.dp,
                key = { idx -> orderedCards[idx].id }
            ) { page ->
                val card = orderedCards[page]
                val cardEntries = remember(entries, card.id) { entries.filter { it.cardId == card.id } }
                val linkedWallet = card.walletId?.let { walletsById[it] }
                val isDefault = card.id == defaultCardId || (defaultCardId == null && page == 0)

                val parallaxOffset = if (!reducedMotion && orderedCards.size > 1) {
                    (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                } else 0f

                BankCardFaceTile(
                    card = card,
                    cardEntries = cardEntries,
                    linkedWallet = linkedWallet,
                    isDefault = isDefault,
                    parallaxFraction = parallaxOffset,
                    onClick = { inspectedCardId = card.id },
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            if (!reducedMotion && orderedCards.size > 1) {
                                val frac = abs(parallaxOffset).coerceIn(0f, 1f)
                                val scale = 1f - frac * 0.04f
                                scaleX = scale
                                scaleY = scale
                                alpha = 1f - frac * 0.14f
                            }
                        }
                )
            }

            if (orderedCards.size > 1 || (!isSamplePreview && allowQuickEdit)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (orderedCards.size > 1) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            orderedCards.forEachIndexed { idx, card ->
                                val active = pagerState.currentPage == idx
                                val dotW by animateDpAsState(
                                    targetValue = if (active) 18.dp else 6.dp,
                                    animationSpec = DuitMotion.cardSpring(),
                                    label = "card_dot_w"
                                )
                                val dotColor by animateColorAsState(
                                    targetValue = if (active) colors.primaryAction else colors.secondaryText.copy(alpha = 0.35f),
                                    animationSpec = DuitMotion.cardSpring(),
                                    label = "card_dot_c"
                                )
                                Box(
                                    modifier = Modifier
                                        .height(6.dp)
                                        .width(dotW)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                            }
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }

                    if (!isSamplePreview && allowQuickEdit) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SpatialGlassPill(
                                label = "+ " + stringResource(R.string.t_add_card),
                                selected = false,
                                onClick = { editingCardId = -1L }
                            )
                        }
                    }
                }
            }
        }
    }

    val inspectedCard = inspectedCardId?.let { id -> orderedCards.firstOrNull { it.id == id } }
    if (inspectedCard != null) {
        val cardEntries = remember(entries, inspectedCard.id) {
            entries.filter { it.cardId == inspectedCard.id }.sortedByDescending { it.epochDay }
        }
        BankCardDetailSheet(
            card = inspectedCard,
            cardEntries = cardEntries,
            wallets = wallets,
            isDefault = inspectedCard.id == defaultCardId || (defaultCardId == null && orderedCards.firstOrNull()?.id == inspectedCard.id),
            canMoveLeft = orderedCards.indexOfFirst { it.id == inspectedCard.id } > 0,
            canMoveRight = orderedCards.indexOfFirst { it.id == inspectedCard.id } in 0 until orderedCards.lastIndex,
            isReadOnlyPreview = isSamplePreview,
            onSetDefault = {
                val target = if (inspectedCard.id == defaultCardId) null else inspectedCard.id
                onSetDefaultCard(target)
            },
            onMoveLeft = { onReorderCards(shiftCardOrder(orderedCards, inspectedCard.id, -1)) },
            onMoveRight = { onReorderCards(shiftCardOrder(orderedCards, inspectedCard.id, +1)) },
            onEdit = {
                inspectedCardId = null
                editingCardId = inspectedCard.id
            },
            onCustomizeAppearance = {
                inspectedCardId = null
                customizingCardId = inspectedCard.id
            },
            onOpenFullManager = {
                inspectedCardId = null
                onOpenCardsManager()
            },
            onDismiss = { inspectedCardId = null }
        )
    }

    val targetCustomize = customizingCardId
    if (targetCustomize != null && !isSamplePreview) {
        val card = cards.firstOrNull { it.id == targetCustomize }
        if (card != null) {
            val cardEntries = remember(entries, card.id) { entries.filter { it.cardId == card.id } }
            val linkedWallet = card.walletId?.let { walletsById[it] }
            val isDefault = card.id == defaultCardId || (defaultCardId == null && orderedCards.firstOrNull()?.id == card.id)
            CardAppearanceEditorSheet(
                card = card,
                cardEntries = cardEntries,
                linkedWallet = linkedWallet,
                isDefault = isDefault,
                onDismiss = { customizingCardId = null }
            )
        }
    }

    val targetEdit = editingCardId
    if (targetEdit != null && !isSamplePreview) {
        val existing = if (targetEdit > 0L) cards.firstOrNull { it.id == targetEdit } else null
        BankCardEditorSheet(
            existing = existing,
            wallets = wallets,
            onDismiss = { editingCardId = null },
            onCustomizeAppearance = if (existing != null) ({
                val id = existing.id
                editingCardId = null
                customizingCardId = id
            }) else null
        )
    }
}

@Composable
internal fun BankCardFaceTile(
    card: CardEntity,
    cardEntries: List<CardEntryEntity>,
    linkedWallet: Wallet?,
    isDefault: Boolean,
    onClick: (() -> Unit)? = null,
    parallaxFraction: Float = 0f,
    modifier: Modifier = Modifier
) {
    PremiumBankCardFace(
        card = card,
        cardEntries = cardEntries,
        linkedWallet = linkedWallet,
        isDefault = isDefault,
        parallaxFraction = parallaxFraction,
        onClick = onClick,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun BankCardDetailSheet(
    card: CardEntity,
    cardEntries: List<CardEntryEntity>,
    wallets: List<Wallet>,
    isDefault: Boolean,
    canMoveLeft: Boolean,
    canMoveRight: Boolean,
    isReadOnlyPreview: Boolean,
    onSetDefault: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onEdit: () -> Unit,
    onCustomizeAppearance: () -> Unit,
    onOpenFullManager: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val privacy = LocalPrivacySettings.current
    val context = LocalContext.current
    val container = (context.applicationContext as DuitApplication).container
    val scope = rememberCoroutineScope()
    val linkedWallet = wallets.firstOrNull { it.id == card.walletId }
    val today = remember { LocalDate.now() }
    val monthStart = today.withDayOfMonth(1)

    var showRecorder by rememberSaveable(card.id) { mutableStateOf(false) }
    var entryAmount by rememberSaveable(card.id) { mutableStateOf("") }
    var entryMerchant by rememberSaveable(card.id) { mutableStateOf("") }
    var entryKindName by rememberSaveable(card.id) { mutableStateOf(EntryKind.PURCHASE.name) }
    var selectedPayWalletIndex by rememberSaveable(card.id) { mutableIntStateOf(0) }
    var recordError by rememberSaveable(card.id) { mutableStateOf<String?>(null) }
    var isRecording by rememberSaveable(card.id) { mutableStateOf(false) }

    SpatialGlassBottomSheetSurface(
        title = "${card.bank.ifBlank { card.name }} •••• ${card.last4}",
        subtitle = if (card.kind == CardKind.CREDIT) {
            stringResource(R.string.card_outstanding) + ": " + PrivacyMask.formatBalance(CardLedger.outstandingSen(cardEntries), privacy)
        } else {
            linkedWallet?.let { "${it.name} · ${PrivacyMask.formatBalance(it.balanceSen, privacy)}" } ?: ""
        },
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BankCardFaceTile(
                card = card,
                cardEntries = cardEntries,
                linkedWallet = linkedWallet,
                isDefault = isDefault
            )

            // Quick card actions: Set default, reorder, edit
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SpatialGlassPill(
                    label = if (isDefault) stringResource(R.string.card_default_badge) else stringResource(R.string.card_set_default),
                    selected = isDefault,
                    onClick = onSetDefault
                )
                IconButton(onClick = onMoveLeft, enabled = canMoveLeft) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = stringResource(R.string.card_move_left))
                }
                IconButton(onClick = onMoveRight, enabled = canMoveRight) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = stringResource(R.string.card_move_right))
                }
                if (!isReadOnlyPreview) {
                    SpatialGlassPill(
                        label = stringResource(R.string.card_customize_look),
                        selected = false,
                        onClick = onCustomizeAppearance
                    )
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.t_edit))
                    }
                }
            }

            // Metrics card (strictly distinguishes credit liability vs wallet cash)
            SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                val monthSpend = CardLedger.spendingSen(cardEntries, monthStart, today)
                val rows = buildList {
                    if (card.kind == CardKind.CREDIT) {
                        add(stringResource(R.string.card_outstanding) to PrivacyMask.formatBalance(CardLedger.outstandingSen(cardEntries), privacy))
                        CardLedger.availableCreditSen(card, cardEntries)?.let {
                            add(stringResource(R.string.card_available_credit) to PrivacyMask.formatBalance(it, privacy))
                        }
                        CardLedger.statement(card, cardEntries, today)?.let { st ->
                            add("Statement (${st.lastStatementDate})" to PrivacyMask.formatBalance(st.statementBalanceSen, privacy))
                            add("Due ${st.dueDate}" to PrivacyMask.formatBalance(st.remainingMinimumSen, privacy))
                        }
                    } else {
                        add(
                            stringResource(R.string.card_linked_wallet_bal) to
                                (linkedWallet?.let { PrivacyMask.formatBalance(it.balanceSen, privacy) } ?: "—")
                        )
                    }
                    add("Spent this month" to PrivacyMask.formatBalance(monthSpend, privacy))
                }
                rows.forEachIndexed { idx, (label, value) ->
                    if (idx > 0) Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(label, style = typography.supportingInfo, color = colors.secondaryText)
                        Text(value, style = typography.transactionAmount, color = colors.primaryText)
                    }
                }
            }

            if (!isReadOnlyPreview) {
                PrismaticButton(
                    text = stringResource(R.string.card_record_activity),
                    variant = if (showRecorder) PrismaticButtonVariant.Secondary else PrismaticButtonVariant.Primary,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { showRecorder = !showRecorder }
                )

                DuitExpandableVisibility(visible = showRecorder) {
                    SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                        val kinds = if (card.kind == CardKind.CREDIT) {
                            listOf(EntryKind.PURCHASE, EntryKind.REPAYMENT, EntryKind.REFUND, EntryKind.CASHBACK, EntryKind.FEE)
                        } else {
                            listOf(EntryKind.PURCHASE, EntryKind.REFUND, EntryKind.CASHBACK)
                        }
                        val k = EntryKind.valueOf(entryKindName)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            kinds.forEach { candidate ->
                                SpatialGlassPill(
                                    label = candidate.label,
                                    selected = candidate.name == entryKindName,
                                    onClick = { entryKindName = candidate.name }
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        PrismaticMoneyField(
                            value = entryAmount,
                            onValueChange = { entryAmount = it },
                            label = stringResource(R.string.hb_amount_43dc)
                        )
                        if (k == EntryKind.REPAYMENT && wallets.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            val chosenWallet = wallets.getOrElse(selectedPayWalletIndex) { wallets.first() }
                            PrismaticButton(
                                text = stringResource(R.string.f_paid_from_x_882b, chosenWallet.name),
                                variant = PrismaticButtonVariant.Ghost,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { selectedPayWalletIndex = (selectedPayWalletIndex + 1) % wallets.size }
                            )
                        } else {
                            Spacer(Modifier.height(8.dp))
                            PrismaticTextField(
                                value = entryMerchant,
                                onValueChange = { entryMerchant = it.take(60) },
                                label = stringResource(R.string.hb_merchant_0ed5)
                            )
                        }
                        recordError?.let { err ->
                            Text(err, style = typography.caption, color = colors.expense, modifier = Modifier.padding(top = 6.dp))
                        }
                        Spacer(Modifier.height(10.dp))
                        PrismaticButton(
                            text = stringResource(R.string.t_save),
                            variant = PrismaticButtonVariant.Primary,
                            enabled = !isRecording,
                            isLoading = isRecording,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                if (isRecording) return@PrismaticButton
                                val sen = MyrFormatter.parseToSen(entryAmount)
                                if (sen == null || sen <= 0L) {
                                    recordError = "Enter a valid amount."
                                    return@PrismaticButton
                                }
                                val payWallet = if (k == EntryKind.REPAYMENT) {
                                    wallets.getOrElse(selectedPayWalletIndex) { wallets.firstOrNull() }?.id
                                } else null
                                isRecording = true
                                recordError = null
                                scope.launch {
                                    try {
                                        runCatching {
                                            container.cardRepository.record(
                                                cardId = card.id,
                                                kind = k,
                                                amount = sen,
                                                merchant = entryMerchant,
                                                category = "",
                                                epochDay = today.toEpochDay(),
                                                occurredAtEpochMs = LocalDateTime.now().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                                                payFromWalletId = payWallet
                                            )
                                        }.onSuccess {
                                            entryAmount = ""
                                            entryMerchant = ""
                                            recordError = null
                                            showRecorder = false
                                        }.onFailure { err ->
                                            recordError = err.message
                                        }
                                    } finally {
                                        isRecording = false
                                    }
                                }
                            }
                        )
                    }
                }
            }

            if (cardEntries.isNotEmpty()) {
                SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                    cardEntries.take(8).forEachIndexed { idx, e ->
                        if (idx > 0) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = colors.divider)
                        }
                        val k = EntryKind.of(e.kind)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = e.merchant.ifBlank { k?.label ?: e.kind },
                                    style = typography.transactionDescription,
                                    color = colors.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${LocalDate.ofEpochDay(e.epochDay)} · ${k?.label ?: e.kind}",
                                    style = typography.caption,
                                    color = colors.secondaryText
                                )
                            }
                            Text(
                                text = if (k == EntryKind.POINTS) "${e.amount} pts" else PrivacyMask.formatBalance(e.amount, privacy),
                                style = typography.transactionAmount,
                                color = colors.primaryText
                            )
                        }
                    }
                }
            }

            PrismaticButton(
                text = stringResource(R.string.st_wallets_cards),
                variant = PrismaticButtonVariant.Ghost,
                modifier = Modifier.fillMaxWidth(),
                onClick = onOpenFullManager
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BankCardEditorSheet(
    existing: CardEntity?,
    wallets: List<Wallet>,
    onDismiss: () -> Unit,
    onSaved: (Long) -> Unit = {},
    onCustomizeAppearance: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val container = (context.applicationContext as DuitApplication).container
    val scope = rememberCoroutineScope()
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography

    var name by rememberSaveable(existing?.id) { mutableStateOf(existing?.name ?: "") }
    var kind by rememberSaveable(existing?.id) { mutableStateOf(existing?.kind ?: CardKind.DEBIT) }
    var bank by rememberSaveable(existing?.id) { mutableStateOf(existing?.bank ?: "") }
    var network by rememberSaveable(existing?.id) { mutableStateOf(existing?.network ?: "VISA") }
    var last4 by rememberSaveable(existing?.id) { mutableStateOf(existing?.last4 ?: "") }
    var colorArgb by rememberSaveable(existing?.id) { mutableStateOf(existing?.colorArgb ?: CarouselCardColors.first()) }
    var walletIndex by rememberSaveable(existing?.id) {
        mutableIntStateOf(wallets.indexOfFirst { it.id == existing?.walletId }.coerceAtLeast(0))
    }
    var createNewLinkedWallet by rememberSaveable(existing?.id) {
        mutableStateOf(existing == null && wallets.isEmpty())
    }
    var newWalletName by rememberSaveable(existing?.id) { mutableStateOf("") }
    var newWalletOpeningBalance by rememberSaveable(existing?.id) { mutableStateOf("") }
    var creditLimit by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.creditLimitSen?.let { MyrFormatter.formatInputValue(it) } ?: "")
    }
    var statementDay by rememberSaveable(existing?.id) { mutableStateOf(existing?.statementDay?.toString() ?: "") }
    var saveError by rememberSaveable(existing?.id) { mutableStateOf<String?>(null) }
    var isSaving by rememberSaveable(existing?.id) { mutableStateOf(false) }

    SpatialGlassBottomSheetSurface(
        title = if (existing == null) stringResource(R.string.hb_new_card_cf9c) else stringResource(R.string.hb_edit_card_2077),
        subtitle = stringResource(R.string.card_local_only_hint),
        onDismissRequest = { if (!isSaving) onDismiss() }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (existing == null) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MalaysianBankPresets.forEach { preset ->
                        SpatialGlassPill(
                            label = preset.bank,
                            selected = bank.equals(preset.bank, ignoreCase = true),
                            onClick = {
                                bank = preset.bank
                                if (name.isBlank()) name = "${preset.bank} Card"
                                if (newWalletName.isBlank()) newWalletName = "${preset.bank} Account"
                                colorArgb = preset.primaryArgb
                                network = preset.defaultNetwork
                            }
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(CardKind.DEBIT to "Debit", CardKind.CREDIT to "Credit", CardKind.PREPAID to "Prepaid").forEach { (k, label) ->
                    SpatialGlassPill(
                        label = label,
                        modifier = Modifier.weight(1f),
                        selected = kind == k,
                        onClick = { kind = k }
                    )
                }
            }
            Text(
                text = stringResource(
                    when (kind) {
                        CardKind.CREDIT -> R.string.card_desc_credit
                        CardKind.PREPAID -> R.string.card_desc_prepaid
                        else -> R.string.card_desc_debit
                    }
                ),
                style = typography.caption,
                color = colors.secondaryText
            )

            PrismaticTextField(name, { name = it.take(40) }, stringResource(R.string.hb_card_name_e_g_travel_card_a440))
            PrismaticTextField(bank, { bank = it.take(40) }, stringResource(R.string.hb_bank_or_issuer_b545))

            PrismaticTextField(
                value = last4,
                onValueChange = { v -> if (v.length <= 4 && v.all { it.isDigit() }) last4 = v },
                label = stringResource(R.string.hb_last_4_digits_fa05),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CardNetworkOptions.forEach { net ->
                    SpatialGlassPill(
                        label = net,
                        selected = network == net,
                        onClick = { network = net }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                CarouselCardColors.forEach { col ->
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .candyPressable(onClick = { colorArgb = col }, onClickLabel = "Card colour"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(col))
                                .border(if (colorArgb == col) 3.dp else 0.dp, colors.primaryText, CircleShape)
                        )
                    }
                }
            }

            if (kind != CardKind.CREDIT) {
                if (wallets.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SpatialGlassPill(
                            label = stringResource(R.string.card_link_existing_wallet),
                            modifier = Modifier.weight(1f),
                            selected = !createNewLinkedWallet,
                            onClick = { createNewLinkedWallet = false }
                        )
                        SpatialGlassPill(
                            label = stringResource(R.string.card_create_linked_wallet),
                            modifier = Modifier.weight(1f),
                            selected = createNewLinkedWallet,
                            onClick = {
                                createNewLinkedWallet = true
                                if (newWalletName.isBlank()) {
                                    newWalletName = bank.trim().ifBlank { name.trim() }.let { base ->
                                        if (base.isNotBlank()) "$base Account" else "Bank Account"
                                    }
                                }
                            }
                        )
                    }
                }
                if (createNewLinkedWallet || wallets.isEmpty()) {
                    PrismaticTextField(
                        value = newWalletName,
                        onValueChange = { newWalletName = it.take(40); saveError = null },
                        label = stringResource(R.string.card_new_wallet_name)
                    )
                    PrismaticMoneyField(
                        value = newWalletOpeningBalance,
                        onValueChange = { newWalletOpeningBalance = it; saveError = null },
                        label = stringResource(R.string.card_new_wallet_balance)
                    )
                } else {
                    val chosenWallet = wallets.getOrNull(walletIndex)
                    PrismaticButton(
                        text = stringResource(
                            R.string.f_spends_from_x_85ab,
                            chosenWallet?.name ?: stringResource(R.string.t_choose_wallet_01a4)
                        ),
                        variant = PrismaticButtonVariant.Ghost,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { walletIndex = (walletIndex + 1) % wallets.size }
                    )
                }
            } else {
                PrismaticMoneyField(creditLimit, { creditLimit = it }, stringResource(R.string.hb_credit_limit_8240))
                PrismaticTextField(
                    value = statementDay,
                    onValueChange = { v -> if (v.length <= 2 && v.all { it.isDigit() }) statementDay = v },
                    label = "Statement day (1-28)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }

            saveError?.let { err ->
                Text(err, style = typography.caption, color = colors.expense)
            }

            if (onCustomizeAppearance != null) {
                PrismaticButton(
                    text = stringResource(R.string.card_customize_look),
                    variant = PrismaticButtonVariant.Secondary,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onCustomizeAppearance
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrismaticButton(
                    text = stringResource(R.string.common_cancel),
                    variant = PrismaticButtonVariant.Ghost,
                    enabled = !isSaving,
                    modifier = Modifier.weight(1f),
                    onClick = onDismiss
                )
                PrismaticButton(
                    text = stringResource(R.string.t_save),
                    variant = PrismaticButtonVariant.Primary,
                    enabled = !isSaving,
                    isLoading = isSaving,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (isSaving) return@PrismaticButton
                        val trimmedName = name.trim()
                        if (trimmedName.isEmpty() || trimmedName.length > 40) {
                            saveError = "Name must be 1-40 characters"
                            return@PrismaticButton
                        }
                        if (!CardLedger.isValidLast4(last4)) {
                            saveError = "Enter exactly the last 4 digits"
                            return@PrismaticButton
                        }
                        val parsedStatementDay = if (kind == CardKind.CREDIT && statementDay.isNotBlank()) {
                            val d = statementDay.toIntOrNull()
                            if (d == null || d !in 1..28) {
                                saveError = "Statement day must be 1-28"
                                return@PrismaticButton
                            }
                            d
                        } else null
                        isSaving = true
                        saveError = null
                        scope.launch {
                            var createdWalletId: Long? = null
                            try {
                                runCatching {
                                    val resolvedWalletId: Long? = if (kind == CardKind.CREDIT) {
                                        null
                                    } else if (createNewLinkedWallet || wallets.isEmpty()) {
                                        val wName = newWalletName.trim().ifBlank { bank.trim().ifBlank { trimmedName } }.ifBlank { "Bank Account" }
                                        val openingSen = if (newWalletOpeningBalance.isBlank()) {
                                            0L
                                        } else {
                                            MyrFormatter.parseToSen(newWalletOpeningBalance)
                                                ?: throw IllegalArgumentException("Enter a valid opening balance.")
                                        }
                                        val now = System.currentTimeMillis()
                                        val wType = if (kind == CardKind.PREPAID) WalletType.EWALLET else WalletType.BANK
                                        container.walletRepository.upsertWallet(
                                            Wallet(
                                                id = 0L,
                                                name = wName,
                                                type = wType,
                                                balanceSen = openingSen,
                                                isExcludedFromSafeToSpend = false,
                                                accentToken = if (wType == WalletType.EWALLET) PrismaticAccentToken.LAVENDER else PrismaticAccentToken.AQUA,
                                                createdAtEpochMs = now,
                                                updatedAtEpochMs = now,
                                                isIncludedInTotalBalance = true,
                                                isArchived = false
                                            )
                                        ).also { createdWalletId = it }
                                    } else {
                                        wallets.getOrNull(walletIndex)?.id
                                    }
                                    val candidate = CardEntity(
                                        id = existing?.id ?: 0L,
                                        name = trimmedName,
                                        kind = kind,
                                        bank = bank.trim(),
                                        network = network,
                                        last4 = last4,
                                        expiryMonth = existing?.expiryMonth,
                                        expiryYear = existing?.expiryYear,
                                        colorArgb = colorArgb,
                                        walletId = resolvedWalletId,
                                        linkedDebtId = existing?.linkedDebtId,
                                        creditLimitSen = if (kind == CardKind.CREDIT) MyrFormatter.parseToSen(creditLimit) else null,
                                        statementDay = parsedStatementDay,
                                        dueDays = if (kind == CardKind.CREDIT) existing?.dueDays ?: 20 else null,
                                        minPaymentBps = existing?.minPaymentBps ?: 500,
                                        minPaymentFloorSen = existing?.minPaymentFloorSen ?: 5_000L,
                                        monthlyLimitSen = existing?.monthlyLimitSen,
                                        cashbackBps = existing?.cashbackBps ?: 0,
                                        isArchived = existing?.isArchived ?: false,
                                        createdAtEpochMs = existing?.createdAtEpochMs ?: 0L,
                                        appearanceJson = existing?.appearanceJson
                                    )
                                    container.cardRepository.saveCard(candidate)
                                }
                                    .onSuccess { id ->
                                        onSaved(id)
                                        onDismiss()
                                    }
                                    .onFailure { err ->
                                        createdWalletId?.let { orphanId ->
                                            runCatching { container.walletRepository.deleteWalletSafely(orphanId) }
                                        }
                                        saveError = err.message
                                    }
                            } finally {
                                isSaving = false
                            }
                        }
                    }
                )
            }
        }
    }
}
