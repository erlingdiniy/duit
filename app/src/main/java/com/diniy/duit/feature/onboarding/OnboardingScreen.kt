package com.diniy.duit.feature.onboarding

import androidx.compose.ui.semantics.role
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.diniy.duit.core.ui.components.CandyBubbleCard
import com.diniy.duit.core.ui.components.CandyIconBlob
import com.diniy.duit.core.ui.components.CandyTone
import com.diniy.duit.core.ui.components.PrismaticBackground
import com.diniy.duit.core.ui.components.candyPressable
import com.diniy.duit.core.ui.components.candyTone
import com.diniy.duit.core.ui.components.rememberDuitHaptic
import com.diniy.duit.core.ui.components.rememberReducedMotionEnabled
import com.diniy.duit.core.ui.theme.SpatialTheme
import kotlinx.coroutines.launch

/**
 * Candy Bubble 2.0 Welcome Onboarding & Feature Tour screen.
 * 5 short interactive slides introducing duit.'s offline-first finance philosophy.
 */
@Composable
fun OnboardingScreen(
    onFinishTour: () -> Unit,
    onProceedToSetup: () -> Unit,
    modifier: Modifier = Modifier,
    isReplayTour: Boolean = false,
    allowCloseOnFirstPage: Boolean = isReplayTour,
    /** First-run only: "Make it yours" theme step, shown as step 2 right after Welcome. */
    themePage: (@Composable () -> Unit)? = null,
    /** First-run only: direct `.duitbackup` restore launcher from Welcome. */
    onRestoreBackup: (() -> Unit)? = null,
    /** Optional inline status/error banner (e.g. backup inspection failure). */
    statusError: String? = null,
    onDismissStatusError: (() -> Unit)? = null,
    /** True when returning from wallet setup with Back, so step 2 ("Make it yours") reopens cleanly. */
    startAtLastPage: Boolean = false
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val visualTheme = com.diniy.duit.core.ui.theme.LocalVisualTheme.current
    val intensity = com.diniy.duit.core.ui.components.LocalMotionPreferences.current.animationIntensity
    val isClean = visualTheme.isClean
    val ink = if (isClean) Color.Transparent else colors.sticker
    val haptic = rememberDuitHaptic()
    val reducedMotion = rememberReducedMotionEnabled()

    // Initial 4-step flow (Steps 1 & 2 live in this pager; Step 3 is Setup; Step 4 is Ready).
    val useMinimalFlow = !isReplayTour && themePage != null
    val slides = OnboardingContent.slides
    val pageCount = if (useMinimalFlow) 2 else slides.size
    val initialPage = if (startAtLastPage) pageCount - 1 else 0
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { pageCount })
    val coroutineScope = rememberCoroutineScope()

    suspend fun goTo(page: Int) {
        val clamped = page.coerceIn(0, pageCount - 1)
        if (reducedMotion) pagerState.scrollToPage(clamped) else pagerState.animateScrollToPage(clamped)
    }

    val isLastPage = pagerState.currentPage == pageCount - 1

    BackHandler(enabled = pagerState.currentPage > 0 || allowCloseOnFirstPage) {
        if (pagerState.currentPage > 0) {
            coroutineScope.launch { goTo(pagerState.currentPage - 1) }
        } else if (allowCloseOnFirstPage) {
            onFinishTour()
        }
    }

    PrismaticBackground(modifier = modifier.fillMaxSize()) {
        if (useMinimalFlow) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                // Minimal top bar: Back on step 2, quiet Close on QA preview only.
                Row(
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (pagerState.currentPage > 0) {
                        val prevLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_previous_page)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.floatingNavSurface)
                                .then(if (isClean) Modifier else Modifier.border(BorderStroke(1.5.dp, ink), RoundedCornerShape(14.dp)))
                                .candyPressable(
                                    onClick = { coroutineScope.launch { goTo(0) } },
                                    onClickLabel = prevLabel
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_back),
                                tint = colors.primaryText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else {
                        Spacer(Modifier.width(48.dp))
                    }

                    if (pagerState.currentPage > 0) {
                        OnboardingProgressIndicator(
                            totalPages = 4,
                            currentPage = 1,
                            onDotClick = { idx -> if (idx == 0) coroutineScope.launch { goTo(0) } }
                        )
                    } else {
                        Spacer(Modifier.width(48.dp))
                    }

                    if (allowCloseOnFirstPage) {
                        val closeLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_close_tour)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.floatingNavSurface)
                                .then(if (isClean) Modifier else Modifier.border(BorderStroke(1.5.dp, ink), RoundedCornerShape(14.dp)))
                                .candyPressable(onClick = onFinishTour, onClickLabel = closeLabel),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = closeLabel, tint = colors.primaryText, modifier = Modifier.size(20.dp))
                        }
                    } else {
                        Spacer(Modifier.width(48.dp))
                    }
                }

                if (statusError != null) {
                    Spacer(Modifier.height(8.dp))
                    com.diniy.duit.core.ui.components.PrismaticErrorBanner(
                        message = statusError,
                        onDismiss = { onDismissStatusError?.invoke() }
                    )
                }

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) { page ->
                    if (page == 0) {
                        WelcomeMinimalPage(
                            onGetStarted = {
                                haptic(HapticFeedbackType.TextHandleMove)
                                coroutineScope.launch { goTo(1) }
                            },
                            onRestoreBackup = onRestoreBackup
                        )
                    } else {
                        Column(Modifier.fillMaxSize()) {
                            Box(Modifier.weight(1f).fillMaxWidth()) {
                                themePage?.invoke()
                            }
                            Spacer(Modifier.height(12.dp))
                            OnboardingPrimaryCta(
                                label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_onboard_continue),
                                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                                onClick = {
                                    haptic(HapticFeedbackType.TextHandleMove)
                                    onProceedToSetup()
                                }
                            )
                        }
                    }
                }
            }
            return@PrismaticBackground
        }

        // View-only Replay Feature Tour from Settings -> Feature Guide
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (pagerState.currentPage > 0) {
                    val prevLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_previous_page)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.floatingNavSurface)
                            .border(BorderStroke(1.5.dp, ink), RoundedCornerShape(14.dp))
                            .candyPressable(
                                onClick = { coroutineScope.launch { goTo(pagerState.currentPage - 1) } },
                                onClickLabel = prevLabel
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_back),
                            tint = colors.primaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else {
                    val closeLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_close_tour)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.floatingNavSurface)
                            .border(BorderStroke(1.5.dp, ink), RoundedCornerShape(14.dp))
                            .candyPressable(onClick = onFinishTour, onClickLabel = closeLabel),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = Icons.Rounded.Close, contentDescription = closeLabel, tint = colors.primaryText, modifier = Modifier.size(20.dp))
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.aqua.copy(alpha = 0.35f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_feature_tour),
                        style = typography.caption.copy(fontWeight = FontWeight.Bold),
                        color = colors.primaryText
                    )
                }

                if (!isLastPage) {
                    val skipLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_close_tour)
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .candyPressable(onClick = onFinishTour, onClickLabel = skipLabel)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_close),
                            style = typography.caption.copy(fontWeight = FontWeight.Bold, color = colors.secondaryText)
                        )
                    }
                } else {
                    Spacer(Modifier.width(48.dp))
                }
            }

            Spacer(Modifier.height(8.dp))

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) { page ->
                OnboardingSlidePage(slide = slides[page], modifier = Modifier.fillMaxSize())
            }

            Spacer(Modifier.height(16.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OnboardingProgressIndicator(
                    totalPages = pageCount,
                    currentPage = pagerState.currentPage,
                    onDotClick = { targetPage ->
                        coroutineScope.launch {
                            haptic(HapticFeedbackType.TextHandleMove)
                            goTo(targetPage)
                        }
                    }
                )
                OnboardingPrimaryCta(
                    label = if (isLastPage) {
                        androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_onboard_done)
                    } else {
                        androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_onboard_continue)
                    },
                    icon = if (isLastPage) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                    onClick = {
                        haptic(HapticFeedbackType.TextHandleMove)
                        if (isLastPage) onFinishTour() else coroutineScope.launch { goTo(pagerState.currentPage + 1) }
                    }
                )
            }
        }
    }
}

@Composable
private fun WelcomeMinimalPage(
    onGetStarted: () -> Unit,
    onRestoreBackup: (() -> Unit)?
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val visualTheme = com.diniy.duit.core.ui.theme.LocalVisualTheme.current
    val intensity = com.diniy.duit.core.ui.components.LocalMotionPreferences.current.animationIntensity
    val reducedMotion = rememberReducedMotionEnabled()

    val reveal = remember(reducedMotion) {
        androidx.compose.animation.core.Animatable(if (reducedMotion) 1f else 0.72f)
    }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            reveal.snapTo(1f)
        } else {
            reveal.animateTo(
                targetValue = 1f,
                animationSpec = com.diniy.duit.core.ui.motion.DuitMotion.logoRevealSpring(
                    reducedMotion = false,
                    theme = visualTheme,
                    intensity = intensity
                )
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(Modifier.weight(1f))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .graphicsLayer {
                    val p = reveal.value
                    scaleX = p
                    scaleY = p
                    alpha = ((p - 0.72f) / 0.28f).coerceIn(if (reducedMotion) 1f else 0f, 1f)
                }
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.semantics(mergeDescendants = true) {
                    heading()
                    contentDescription = "duit."
                }
            ) {
                val wordColor = colors.primaryText
                val dotColor = colors.coral
                val wordStyle = typography.screenHeading.copy(
                    fontSize = 56.sp,
                    lineHeight = 62.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-1.4).sp
                )
                Text(text = "duit", style = wordStyle, color = wordColor)
                Text(text = ".", style = wordStyle, color = dotColor)
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.welcome_tagline),
                style = typography.supportingInfo.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium),
                color = colors.secondaryText,
                textAlign = TextAlign.Center
            )
        }

        Spacer(Modifier.weight(1.25f))

        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OnboardingPrimaryCta(
                label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_onboard_get_started),
                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                onClick = onGetStarted
            )
            if (onRestoreBackup != null) {
                TextButton(
                    onClick = onRestoreBackup,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.welcome_restore_backup),
                        style = typography.buttonLabel.copy(fontSize = 14.sp),
                        color = colors.secondaryText
                    )
                }
            }
        }
    }
}

@Composable
internal fun OnboardingPrimaryCta(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val ink = if (com.diniy.duit.core.ui.theme.LocalVisualTheme.current.isClean) Color.Transparent else colors.sticker
    val primaryShape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .drawBehind {
                if (ink != Color.Transparent) {
                    val o = 3.dp.toPx()
                    val outline = primaryShape.createOutline(size, layoutDirection, this)
                    translate(left = 0f, top = o) { drawOutline(outline, ink) }
                }
            }
            .clip(primaryShape)
            .background(colors.coral)
            .then(if (ink == Color.Transparent) Modifier else Modifier.border(BorderStroke(2.dp, ink), primaryShape))
            .candyPressable(onClick = onClick, onClickLabel = label)
            .semantics {
                role = Role.Button
                contentDescription = label
            },
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = label,
                style = typography.buttonLabel.copy(
                    fontFamily = typography.screenHeading.fontFamily,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = colors.onCoral
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.onCoral,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** Step 4 of onboarding: calm confirmation right before landing on Home. */
@Composable
fun OnboardingReadyScreen(
    summaryText: String,
    onEnterHome: () -> Unit,
    modifier: Modifier = Modifier,
    onClosePreview: (() -> Unit)? = null
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val visualTheme = com.diniy.duit.core.ui.theme.LocalVisualTheme.current
    val intensity = com.diniy.duit.core.ui.components.LocalMotionPreferences.current.animationIntensity
    val reducedMotion = rememberReducedMotionEnabled()
    val haptic = rememberDuitHaptic()

    val pop = remember(reducedMotion) {
        androidx.compose.animation.core.Animatable(if (reducedMotion) 1f else 0.5f)
    }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            pop.snapTo(1f)
        } else {
            pop.animateTo(
                targetValue = 1f,
                animationSpec = com.diniy.duit.core.ui.motion.DuitMotion.logoRevealSpring(
                    reducedMotion = false,
                    theme = visualTheme,
                    intensity = intensity
                )
            )
        }
    }

    PrismaticBackground(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(Modifier.width(48.dp))
                OnboardingProgressIndicator(totalPages = 4, currentPage = 3, onDotClick = {})
                if (onClosePreview != null) {
                    val closeLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.common_close)
                    IconButton(onClick = onClosePreview) {
                        Icon(Icons.Rounded.Close, contentDescription = closeLabel, tint = colors.primaryText)
                    }
                } else {
                    Spacer(Modifier.width(48.dp))
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .graphicsLayer {
                            scaleX = pop.value
                            scaleY = pop.value
                        }
                        .clip(CircleShape)
                        .background(colors.aqua.copy(alpha = if (colors.isDark) 0.24f else 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = if (colors.isDark) colors.aqua else colors.income,
                        modifier = Modifier.size(40.dp)
                    )
                }
                Text(
                    text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.onboard_ready_title),
                    style = typography.screenHeading,
                    color = colors.primaryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = summaryText,
                    style = typography.supportingInfo.copy(fontSize = 15.sp),
                    color = colors.secondaryText,
                    textAlign = TextAlign.Center
                )
            }

            OnboardingPrimaryCta(
                label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.onboard_enter_home),
                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                onClick = {
                    haptic(HapticFeedbackType.Confirm)
                    onEnterHome()
                },
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
    }
}

@Composable
private fun OnboardingSlidePage(
    slide: OnboardingSlide,
    modifier: Modifier = Modifier
) {
    val colors = SpatialTheme.colors
    // Sticker outlines belong to Candy Bubble only; Pure and Verde. stay clean.
    val ink = if (com.diniy.duit.core.ui.theme.LocalVisualTheme.current.isClean) androidx.compose.ui.graphics.Color.Transparent else colors.sticker
    val typography = SpatialTheme.typography
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .verticalScroll(scrollState)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(Modifier.height(8.dp))

        // Cute Hero Icon Bubble
        Box(
            modifier = Modifier
                .size(88.dp)
                .rotate(-4f),
            contentAlignment = Alignment.Center
        ) {
            CandyIconBlob(
                icon = slide.heroIcon,
                tone = slide.heroTone,
                size = 84.dp,
            )
        }

        // Title and Subtitle Lockup
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = com.diniy.duit.core.locale.tr(slide.title),
                style = typography.screenHeading.copy(
                    fontFamily = SpatialTheme.typography.screenHeading.fontFamily, // theme display font (Fredoka in Candy/Pure, Plus Jakarta in Verde.)
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = colors.primaryText,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = com.diniy.duit.core.locale.tr(slide.subtitle),
                style = typography.supportingInfo.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = colors.secondaryText,
                textAlign = TextAlign.Center
            )
        }

        Spacer(Modifier.height(4.dp))

        // Feature Bullets Bubble Card
        CandyBubbleCard(
            tone = CandyTone.Neutral,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                slide.items.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(36.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.floatingNavSurface)
                                .border(BorderStroke(1.5.dp, ink), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = colors.coral,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = com.diniy.duit.core.locale.tr(item.title),
                                style = typography.cardTitle.copy(fontSize = 15.sp),
                                color = colors.primaryText
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = com.diniy.duit.core.locale.tr(item.description),
                                style = typography.supportingInfo.copy(fontSize = 13.sp, lineHeight = 18.sp),
                                color = colors.secondaryText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingProgressIndicator(
    totalPages: Int,
    currentPage: Int,
    onDotClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SpatialTheme.colors
    // Sticker outlines belong to Candy Bubble only; Pure and Verde. stay clean.
    val ink = if (com.diniy.duit.core.ui.theme.LocalVisualTheme.current.isClean) androidx.compose.ui.graphics.Color.Transparent else colors.sticker
    val reducedMotion = rememberReducedMotionEnabled()

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colors.floatingNavSurface.copy(alpha = 0.8f))
            .border(BorderStroke(1.5.dp, ink), RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(totalPages) { index ->
            val isSelected = index == currentPage
            val slideLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.t_onboard_slide_label, index + 1, totalPages)
            val dotWidth by animateDpAsState(
                targetValue = if (isSelected) 24.dp else 8.dp,
                animationSpec = if (reducedMotion) androidx.compose.animation.core.snap() else spring(dampingRatio = 0.8f, stiffness = 400f),
                label = "onboarding_dot_width"
            )

            Box(
                modifier = Modifier
                    .height(8.dp)
                    .width(dotWidth)
                    .clip(CircleShape)
                    .background(if (isSelected) colors.coral else colors.secondaryText.copy(alpha = 0.4f))
                    .candyPressable(
                        onClick = { onDotClick(index) },
                        onClickLabel = slideLabel
                    )
                    .semantics {
                        contentDescription = slideLabel
                    }
            )
        }
    }
}
