package com.diniy.duit.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.diniy.duit.R
import com.diniy.duit.core.ui.components.CandyBubbleCard
import com.diniy.duit.core.ui.components.CandyIconBlob
import com.diniy.duit.core.ui.components.CandyStatusBadge
import com.diniy.duit.core.ui.components.CandyTone
import com.diniy.duit.core.ui.components.PrismaticBackground
import com.diniy.duit.core.ui.components.LocalMotionPreferences
import com.diniy.duit.core.ui.components.candyPressable
import com.diniy.duit.core.ui.components.rememberDuitHaptic
import com.diniy.duit.core.ui.components.rememberReducedMotionEnabled
import com.diniy.duit.core.ui.motion.DuitMotion
import com.diniy.duit.core.ui.theme.LocalVisualTheme
import com.diniy.duit.core.ui.theme.SpatialTheme
import kotlinx.coroutines.launch

private data class FeatureIntroCategory(
    val titleRes: Int,
    val subtitleRes: Int,
    val descRes: Int,
    val icon: ImageVector,
    val tone: CandyTone,
    val previewHighlights: List<String>,
    val previewAmountLabel: String? = null
)

private val FeatureIntroCategories = listOf(
    FeatureIntroCategory(
        titleRes = R.string.intro_cat_1_title,
        subtitleRes = R.string.intro_cat_1_sub,
        descRes = R.string.intro_cat_1_desc,
        icon = Icons.Rounded.AccountBalanceWallet,
        tone = CandyTone.Mint,
        previewHighlights = listOf("Cash · Bank · E-Wallet", "Debit & Credit Cards", "<10s Quick Add"),
        previewAmountLabel = "MYR · 100% Local"
    ),
    FeatureIntroCategory(
        titleRes = R.string.intro_cat_2_title,
        subtitleRes = R.string.intro_cat_2_sub,
        descRes = R.string.intro_cat_2_desc,
        icon = Icons.Rounded.AutoMode,
        tone = CandyTone.Coral,
        previewHighlights = listOf("Alert Detection (Beta)", "Receipt OCR", "CSV / Excel / PDF"),
        previewAmountLabel = "Review Before Save"
    ),
    FeatureIntroCategory(
        titleRes = R.string.intro_cat_3_title,
        subtitleRes = R.string.intro_cat_3_sub,
        descRes = R.string.intro_cat_3_desc,
        icon = Icons.Rounded.Savings,
        tone = CandyTone.Sunny,
        previewHighlights = listOf("Safe to Spend", "50/30/20 Budgets", "Bills · PayLater · Debts"),
        previewAmountLabel = "Protected Savings"
    ),
    FeatureIntroCategory(
        titleRes = R.string.intro_cat_4_title,
        subtitleRes = R.string.intro_cat_4_sub,
        descRes = R.string.intro_cat_4_desc,
        icon = Icons.Rounded.Insights,
        tone = CandyTone.Sky,
        previewHighlights = listOf("Money Health", "30-Day Future Balance", "Spending Recap & PDF"),
        previewAmountLabel = "Plain-Language Answers"
    ),
    FeatureIntroCategory(
        titleRes = R.string.intro_cat_5_title,
        subtitleRes = R.string.intro_cat_5_sub,
        descRes = R.string.intro_cat_5_desc,
        icon = Icons.AutoMirrored.Rounded.TrendingUp,
        tone = CandyTone.Mint,
        previewHighlights = listOf("Net Worth", "Dividends & XIRR", "Assets & Liabilities"),
        previewAmountLabel = "Manual Valuations"
    ),
    FeatureIntroCategory(
        titleRes = R.string.intro_cat_6_title,
        subtitleRes = R.string.intro_cat_6_sub,
        descRes = R.string.intro_cat_6_desc,
        icon = Icons.Rounded.Public,
        tone = CandyTone.Peach,
        previewHighlights = listOf("Salary & PCB/MTD", "Income Tax & Zakat", "PTPTN & Road Tax"),
        previewAmountLabel = "Statutory Estimates"
    ),
    FeatureIntroCategory(
        titleRes = R.string.intro_cat_7_title,
        subtitleRes = R.string.intro_cat_7_sub,
        descRes = R.string.intro_cat_7_desc,
        icon = Icons.Rounded.Storefront,
        tone = CandyTone.Sunny,
        previewHighlights = listOf("Business Invoices & P&L", "Stock & Contacts", "Shared Family (Beta)"),
        previewAmountLabel = "Separated Spaces"
    ),
    FeatureIntroCategory(
        titleRes = R.string.intro_cat_8_title,
        subtitleRes = R.string.intro_cat_8_sub,
        descRes = R.string.intro_cat_8_desc,
        icon = Icons.Rounded.Shield,
        tone = CandyTone.Sky,
        previewHighlights = listOf("PIN & Biometrics", "AES-256 Backup", "No Ads · No Bank Login"),
        previewAmountLabel = "Your Device Only"
    )
)

/**
 * Interactive 8-category Feature Introduction used both in first-run onboarding and
 * when replaying the tour from Help & Support -> Feature Guide.
 */
@Composable
fun OnboardingFeatureIntroPage(
    onContinue: () -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit,
    isReplayMode: Boolean = false,
    onClosePreview: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val isClean = LocalVisualTheme.current.isClean
    val ink = if (isClean) Color.Transparent else colors.sticker
    val haptic = rememberDuitHaptic()
    val reducedMotion = rememberReducedMotionEnabled()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { FeatureIntroCategories.size })
    val scope = rememberCoroutineScope()
    val isLast = pagerState.currentPage == FeatureIntroCategories.lastIndex

    suspend fun goTo(page: Int) {
        val target = page.coerceIn(0, FeatureIntroCategories.lastIndex)
        if (reducedMotion) pagerState.scrollToPage(target) else pagerState.animateScrollToPage(target)
    }

    BackHandler {
        if (pagerState.currentPage > 0) {
            scope.launch { goTo(pagerState.currentPage - 1) }
        } else {
            onBack()
        }
    }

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
                val prevLabel = stringResource(R.string.t_previous_page)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.floatingNavSurface)
                        .then(if (isClean) Modifier else Modifier.border(BorderStroke(1.5.dp, ink), RoundedCornerShape(14.dp)))
                        .candyPressable(
                            onClick = {
                                haptic(HapticFeedbackType.TextHandleMove)
                                if (pagerState.currentPage > 0) scope.launch { goTo(pagerState.currentPage - 1) } else onBack()
                            },
                            onClickLabel = prevLabel
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.t_back), tint = colors.primaryText, modifier = Modifier.size(20.dp))
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.floatingNavSurface.copy(alpha = 0.85f))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.intro_cat_counter, pagerState.currentPage + 1, FeatureIntroCategories.size),
                        style = typography.caption.copy(fontWeight = FontWeight.Bold),
                        color = colors.primaryText
                    )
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
                    val skipText = stringResource(if (isReplayMode) R.string.common_close else R.string.onboard_skip)
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .candyPressable(onClick = onSkip, onClickLabel = skipText)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(skipText, style = typography.buttonLabel, color = colors.secondaryText)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) { idx ->
                FeatureIntroSlide(
                    category = FeatureIntroCategories[idx],
                    isActive = pagerState.currentPage == idx
                )
            }

            Spacer(Modifier.height(12.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.floatingNavSurface.copy(alpha = 0.85f))
                        .then(if (isClean) Modifier else Modifier.border(BorderStroke(1.5.dp, ink), RoundedCornerShape(16.dp)))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(FeatureIntroCategories.size) { index ->
                        val selected = index == pagerState.currentPage
                        val slideLabel = stringResource(R.string.t_onboard_slide_label, index + 1, FeatureIntroCategories.size)
                        val dotW by animateDpAsState(
                            targetValue = if (selected) 20.dp else 8.dp,
                            animationSpec = DuitMotion.cardSpring(reducedMotion, LocalVisualTheme.current, LocalMotionPreferences.current.animationIntensity),
                            label = "intro_dot_width"
                        )
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(dotW)
                                .clip(CircleShape)
                                .background(if (selected) colors.coral else colors.secondaryText.copy(alpha = 0.35f))
                                .candyPressable(
                                    onClick = { scope.launch { goTo(index) } },
                                    onClickLabel = slideLabel
                                )
                                .semantics { contentDescription = slideLabel }
                        )
                    }
                }

                OnboardingPrimaryCta(
                    label = stringResource(
                        when {
                            isLast && isReplayMode -> R.string.t_onboard_done
                            isLast -> R.string.t_onboard_continue
                            else -> R.string.onboard_next
                        }
                    ),
                    icon = if (isLast && isReplayMode) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                    onClick = {
                        haptic(HapticFeedbackType.TextHandleMove)
                        if (isLast) onContinue() else scope.launch { goTo(pagerState.currentPage + 1) }
                    }
                )
            }
        }
    }
}

@Composable
private fun FeatureIntroSlide(
    category: FeatureIntroCategory,
    isActive: Boolean
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val visualTheme = LocalVisualTheme.current
    val intensity = LocalMotionPreferences.current.animationIntensity
    val reducedMotion = rememberReducedMotionEnabled()

    val iconScale = remember(category.titleRes, reducedMotion) {
        Animatable(if (reducedMotion) 1f else 0.86f)
    }
    LaunchedEffect(isActive, reducedMotion) {
        if (reducedMotion) {
            iconScale.snapTo(1f)
        } else if (isActive) {
            iconScale.animateTo(1f, DuitMotion.logoRevealSpring(false, visualTheme, intensity))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .size(92.dp)
                .graphicsLayer {
                    scaleX = iconScale.value
                    scaleY = iconScale.value
                },
            contentAlignment = Alignment.Center
        ) {
            CandyIconBlob(
                icon = category.icon,
                tone = category.tone,
                size = 86.dp
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(category.titleRes),
                style = typography.screenHeading,
                color = colors.primaryText,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = stringResource(category.subtitleRes),
                style = typography.cardTitle.copy(fontSize = 15.sp),
                color = colors.primaryAction,
                textAlign = TextAlign.Center
            )
        }

        CandyBubbleCard(
            tone = category.tone,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(category.descRes),
                    style = typography.supportingInfo.copy(fontSize = 14.sp, lineHeight = 20.sp),
                    color = colors.primaryText
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    category.previewHighlights.forEach { bullet ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(colors.primaryAction.copy(alpha = if (colors.isDark) 0.22f else 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = colors.primaryAction,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = bullet,
                                style = typography.transactionDescription.copy(fontSize = 14.sp),
                                color = colors.primaryText
                            )
                        }
                    }
                }

                category.previewAmountLabel?.let { tag ->
                    CandyStatusBadge(text = tag, tone = category.tone)
                }
            }
        }
    }
}
