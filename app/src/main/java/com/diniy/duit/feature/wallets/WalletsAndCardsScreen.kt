package com.diniy.duit.feature.wallets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.diniy.duit.DuitApplication
import com.diniy.duit.R
import com.diniy.duit.core.locale.tr
import com.diniy.duit.core.ui.components.CandyStatusBadge
import com.diniy.duit.core.ui.components.CandyTone
import com.diniy.duit.core.ui.components.FeatureFirstTimeGuideCard
import com.diniy.duit.core.ui.components.PrismaticEmptyStateCard
import com.diniy.duit.core.ui.components.SamplePreviewBanner
import com.diniy.duit.core.ui.components.SpatialBentoMetricCard
import com.diniy.duit.core.ui.components.SpatialBentoMetricItem
import com.diniy.duit.core.ui.components.SpatialBentoSummaryRow
import com.diniy.duit.core.ui.components.SpatialGlassCard
import com.diniy.duit.core.ui.components.SpatialGlassIconButton
import com.diniy.duit.core.ui.components.SpatialGlassSection
import com.diniy.duit.core.ui.components.SpatialGlassTier
import com.diniy.duit.core.ui.motion.DuitStaggeredEntrance
import com.diniy.duit.core.ui.state.LocalPrivacySettings
import com.diniy.duit.core.ui.state.maskedBalance
import com.diniy.duit.core.ui.state.privacySafeAmountSemantics
import com.diniy.duit.core.ui.theme.SpatialTheme
import com.diniy.duit.data.local.entity.CardEntity
import com.diniy.duit.data.local.entity.CardEntryEntity
import com.diniy.duit.domain.cards.CardKind
import com.diniy.duit.domain.cards.CardLedger
import com.diniy.duit.domain.model.PrismaticAccentToken
import com.diniy.duit.domain.model.Wallet
import com.diniy.duit.domain.model.WalletType
import com.diniy.duit.feature.home.AddWalletSheet
import com.diniy.duit.feature.home.HomeUiState

/**
 * Tab 2 canonical destination: unified Wallets & Cards hub.
 * Distinguishes recorded wallet balances from credit card liabilities without double-counting
 * linked debit or prepaid cards.
 */
@Composable
fun WalletsAndCardsScreen(
    uiState: HomeUiState,
    contentPadding: PaddingValues,
    onAddWallet: (
        name: String,
        type: WalletType,
        openingBalanceInput: String,
        excludeFromSafeToSpend: Boolean,
        includeInTotalBalance: Boolean,
        accentToken: PrismaticAccentToken,
        onSuccess: () -> Unit,
        onValidationError: (String) -> Unit
    ) -> Unit,
    onSelectWallet: (Wallet) -> Unit,
    onTransfer: () -> Unit,
    onOpenCardsManager: () -> Unit,
    onOpenWealth: () -> Unit,
    onSetDefaultCard: (Long?) -> Unit = {},
    onReorderCards: (List<Long>) -> Unit = {},
    onExitPreview: () -> Unit = {},
    cardCarouselContent: (@Composable (List<CardEntity>, List<CardEntryEntity>) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val spacing = SpatialTheme.spacing

    val container = (LocalContext.current.applicationContext as DuitApplication).container
    val cards by container.cardRepository.dao.observeCards().collectAsState(initial = emptyList())
    val cardEntries by container.cardRepository.dao.observeEntries().collectAsState(initial = emptyList())
    val activeCards = remember(cards) { cards.filter { !it.isArchived } }
    val visibleCards = if (uiState.isSamplePreview) emptyList() else activeCards
    val visibleCardEntries = if (uiState.isSamplePreview) emptyList() else cardEntries
    val creditCards = remember(visibleCards) { visibleCards.filter { it.kind == CardKind.CREDIT } }
    val creditOwedSen = remember(creditCards, visibleCardEntries) {
        creditCards.sumOf { card -> CardLedger.outstandingSen(visibleCardEntries.filter { it.cardId == card.id }) }
    }

    var showAddWalletSheet by rememberSaveable { mutableStateOf(false) }

    val cashAndBankWallets = remember(uiState.wallets) {
        uiState.wallets.filter { !it.isExcludedFromSafeToSpend && (it.type == WalletType.BANK || it.type == WalletType.CASH) }
    }
    val eWallets = remember(uiState.wallets) {
        uiState.wallets.filter { !it.isExcludedFromSafeToSpend && it.type == WalletType.EWALLET }
    }
    val otherLiquidWallets = remember(uiState.wallets) {
        uiState.wallets.filter {
            !it.isExcludedFromSafeToSpend &&
                it.type != WalletType.BANK &&
                it.type != WalletType.CASH &&
                it.type != WalletType.EWALLET
        }
    }
    val protectedWallets = remember(uiState.wallets) {
        uiState.wallets.filter { it.isExcludedFromSafeToSpend }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(spacing.sectionSpacing)
    ) {
        item(key = "wallets_header", contentType = "header") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.st_wallets_cards),
                        style = typography.screenHeading,
                        color = colors.primaryText,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = stringResource(R.string.ex_wallets_tab_subtitle),
                        style = typography.supportingInfo,
                        color = colors.secondaryText
                    )
                }
                Spacer(Modifier.width(8.dp))
                SpatialGlassIconButton(
                    icon = Icons.Rounded.SwapHoriz,
                    contentDescription = stringResource(R.string.t_transfer),
                    onClick = onTransfer
                )
                Spacer(Modifier.width(8.dp))
                SpatialGlassIconButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.t_add_wallet),
                    onClick = { showAddWalletSheet = true }
                )
            }
        }

        if (uiState.isSamplePreview) {
            item(key = "wallets_preview_banner", contentType = "banner") {
                SamplePreviewBanner(onExitPreview = onExitPreview)
            }
        }

        item(key = "wallets_summary", contentType = "summary") {
            DuitStaggeredEntrance(index = 0) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.bentoGap)) {
                    SpatialBentoSummaryRow(
                        leftMetric = SpatialBentoMetricItem(
                            label = stringResource(R.string.home_total_balance),
                            amountSen = uiState.summary.totalBalanceSen,
                            caption = if (uiState.wallets.size == 1) stringResource(R.string.ui_wallet_count_one) else stringResource(R.string.ui_across_many_wallets, uiState.wallets.size),
                            accentColor = colors.skyBlue
                        ),
                        rightMetric = SpatialBentoMetricItem(
                            label = stringResource(R.string.home_protected_savings),
                            amountSen = uiState.summary.savingsBalanceSen,
                            caption = stringResource(R.string.ui_kept_out_of_safe_to_spend),
                            accentColor = colors.aqua
                        )
                    )
                    if (creditCards.isNotEmpty() || creditOwedSen > 0L) {
                        SpatialBentoMetricCard(
                            modifier = Modifier.fillMaxWidth(),
                            item = SpatialBentoMetricItem(
                                label = stringResource(R.string.ex_credit_owed),
                                amountSen = creditOwedSen,
                                caption = stringResource(R.string.ex_recorded_locally_only),
                                accentColor = colors.coral,
                                onClick = onOpenCardsManager
                            )
                        )
                    }
                }
            }
        }

        item(key = "my_bank_cards", contentType = "cards_carousel") {
            DuitStaggeredEntrance(index = 1) {
                SpatialGlassSection(
                    title = stringResource(R.string.ex_my_bank_cards),
                    actionLabel = stringResource(R.string.t_view_all_931e),
                    onActionClick = onOpenCardsManager
                ) {
                    if (cardCarouselContent != null) {
                        cardCarouselContent(visibleCards, visibleCardEntries)
                    } else {
                        com.diniy.duit.feature.cards.BankCardCarouselSection(
                            cards = visibleCards,
                            entries = visibleCardEntries,
                            wallets = uiState.wallets,
                            defaultCardId = uiState.appSettings.defaultCardId,
                            cardOrderIds = uiState.appSettings.cardOrderIds,
                            onSetDefaultCard = onSetDefaultCard,
                            onReorderCards = onReorderCards,
                            onOpenCardsManager = onOpenCardsManager,
                            isSamplePreview = uiState.isSamplePreview
                        )
                    }
                }
            }
        }

        if (uiState.wallets.isEmpty()) {
            item(key = "wallets_empty_header", contentType = "section_header") {
                DuitStaggeredEntrance(index = 2) {
                    SpatialGlassSection(
                        title = stringResource(R.string.nav_wallets),
                        actionLabel = stringResource(R.string.t_add_wallet),
                        onActionClick = { showAddWalletSheet = true }
                    ) {}
                }
            }
            item(key = "no_wallets", contentType = "empty_state") {
                FeatureFirstTimeGuideCard(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = stringResource(R.string.guide_wallets_title),
                    description = stringResource(R.string.guide_wallets_desc),
                    highlights = listOf(
                        stringResource(R.string.guide_wallets_h1),
                        stringResource(R.string.guide_wallets_h2)
                    ),
                    actionLabel = stringResource(R.string.t_add_wallet),
                    onAction = { showAddWalletSheet = true },
                    tone = CandyTone.Mint
                )
            }
        } else {
            var addActionPlaced = false
            if (cashAndBankWallets.isNotEmpty()) {
                val showAdd = !addActionPlaced.also { addActionPlaced = true }
                item(key = "cash_bank_header", contentType = "section_header") {
                    DuitStaggeredEntrance(index = 2) {
                        SpatialGlassSection(
                            title = stringResource(R.string.wallet_group_cash_bank),
                            actionLabel = if (showAdd) stringResource(R.string.t_add_wallet) else null,
                            onActionClick = if (showAdd) ({ showAddWalletSheet = true }) else null
                        ) {}
                    }
                }
                items(cashAndBankWallets, key = { "w_cb_${it.id}" }, contentType = { "wallet_row" }) { wallet ->
                    WalletAccountRow(wallet = wallet, onClick = { onSelectWallet(wallet) })
                }
            }
            if (eWallets.isNotEmpty()) {
                val showAdd = !addActionPlaced.also { addActionPlaced = true }
                item(key = "ewallets_header", contentType = "section_header") {
                    SpatialGlassSection(
                        title = stringResource(R.string.wallet_group_ewallets),
                        actionLabel = if (showAdd) stringResource(R.string.t_add_wallet) else null,
                        onActionClick = if (showAdd) ({ showAddWalletSheet = true }) else null
                    ) {}
                }
                items(eWallets, key = { "w_ew_${it.id}" }, contentType = { "wallet_row" }) { wallet ->
                    WalletAccountRow(wallet = wallet, onClick = { onSelectWallet(wallet) })
                }
            }
            if (otherLiquidWallets.isNotEmpty()) {
                val showAdd = !addActionPlaced.also { addActionPlaced = true }
                item(key = "other_wallets_header", contentType = "section_header") {
                    SpatialGlassSection(
                        title = stringResource(R.string.nav_wallets),
                        actionLabel = if (showAdd) stringResource(R.string.t_add_wallet) else null,
                        onActionClick = if (showAdd) ({ showAddWalletSheet = true }) else null
                    ) {}
                }
                items(otherLiquidWallets, key = { "w_ot_${it.id}" }, contentType = { "wallet_row" }) { wallet ->
                    WalletAccountRow(wallet = wallet, onClick = { onSelectWallet(wallet) })
                }
            }
            if (protectedWallets.isNotEmpty()) {
                val showAdd = !addActionPlaced
                item(key = "protected_wallets_header", contentType = "section_header") {
                    SpatialGlassSection(
                        title = stringResource(R.string.home_protected_savings),
                        actionLabel = if (showAdd) stringResource(R.string.t_add_wallet) else null,
                        onActionClick = if (showAdd) ({ showAddWalletSheet = true }) else null
                    ) {}
                }
                items(protectedWallets, key = { "pw_${it.id}" }, contentType = { "wallet_row" }) { wallet ->
                    WalletAccountRow(wallet = wallet, onClick = { onSelectWallet(wallet) })
                }
            }
        }

        item(key = "wealth_link", contentType = "shortcut_card") {
            SpatialGlassCard(
                modifier = Modifier.fillMaxWidth(),
                tier = SpatialGlassTier.Standard,
                onClick = onOpenWealth
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.skyBlue.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.TrendingUp, contentDescription = null, tint = colors.skyBlue)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr("Net Worth & Assets"), style = typography.transactionDescription, color = colors.primaryText)
                        Text(tr("EPF, ASB, Tabung Haji, investments, property and more"), style = typography.caption, color = colors.secondaryText)
                    }
                }
            }
        }

        if (uiState.archivedWallets.isNotEmpty()) {
            item(key = "archived_wallets_header", contentType = "section_header") {
                SpatialGlassSection(
                    title = stringResource(R.string.f_archived_wallets_x_7d39, uiState.archivedWallets.size.toString())
                ) {}
            }
            items(uiState.archivedWallets, key = { "aw_${it.id}" }, contentType = { "wallet_row" }) { wallet ->
                WalletAccountRow(wallet = wallet, onClick = { onSelectWallet(wallet) })
            }
        }

        item(key = "wallets_disclaimer", contentType = "note") {
            Text(
                text = stringResource(R.string.ex_wallets_local_disclaimer),
                style = typography.caption,
                color = colors.secondaryText
            )
        }
    }

    if (showAddWalletSheet) {
        AddWalletSheet(
            onSaveWallet = { name, type, openingBalance, exclude, includeTotal, accent, onError ->
                onAddWallet(
                    name,
                    type,
                    openingBalance,
                    exclude,
                    includeTotal,
                    accent,
                    { showAddWalletSheet = false },
                    onError
                )
            },
            onDismiss = { showAddWalletSheet = false }
        )
    }
}

@Composable
private fun WalletAccountRow(
    wallet: Wallet,
    onClick: () -> Unit
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val privacy = LocalPrivacySettings.current
    val balText = maskedBalance(wallet.balanceSen)
    val icon = when (wallet.type) {
        WalletType.CASH -> Icons.Rounded.AccountBalanceWallet
        WalletType.BANK -> Icons.Rounded.AccountBalance
        WalletType.EWALLET -> Icons.Rounded.CreditCard
        WalletType.SAVINGS -> Icons.Rounded.Savings
    }
    SpatialGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .privacySafeAmountSemantics(
                "${wallet.name}, ${tr(wallet.type.displayName)}",
                privacy.isAnyMaskActive,
                balText
            ),
        tier = SpatialGlassTier.Standard,
        onClick = onClick,
        onClickLabel = stringResource(R.string.ui_open_x, wallet.name)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.primaryAction.copy(alpha = if (colors.isDark) 0.16f else 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = colors.primaryAction, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = wallet.name,
                    style = typography.transactionDescription,
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr(wallet.type.displayName), style = typography.caption, color = colors.secondaryText)
                    if (wallet.isExcludedFromSafeToSpend) {
                        CandyStatusBadge(text = stringResource(R.string.ui_protected), tone = CandyTone.Sunny)
                    }
                    if (wallet.isArchived) {
                        CandyStatusBadge(text = stringResource(R.string.t_archived), tone = CandyTone.Peach)
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = balText,
                style = typography.transactionAmount,
                color = colors.primaryText
            )
        }
    }
}
