package com.diniy.duit.core.ui.motion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.diniy.duit.core.ui.components.LocalMotionPreferences
import com.diniy.duit.core.ui.components.rememberReducedMotionEnabled
import com.diniy.duit.core.ui.theme.LocalVisualTheme
import com.diniy.duit.domain.model.AnimationIntensity
import com.diniy.duit.domain.model.VisualTheme
import kotlinx.coroutines.delay

/**
 * Calibrated physics profile for a specific [VisualTheme] and [AnimationIntensity].
 */
@Immutable
data class DuitPhysicsProfile(
    val pressDamping: Float,
    val pressStiffness: Float,
    val cardDamping: Float,
    val cardStiffness: Float,
    val expandDamping: Float,
    val expandStiffness: Float,
    val entranceOffsetDp: Float,
    val staggerStepMs: Int,
    val durationScale: Float
)

/**
 * Centralized Signature Motion Engine (v12.0.0 Experience Refinement).
 *
 * All transitions, springs, keypads, cards, and staggered entrances query this engine so each
 * of duit.'s 3 active visual identities maintains its unmistakable physical character while obeying
 * [AnimationIntensity] (Minimal / Balanced / Expressive / Maximum) and instantaneously snapping
 * whenever user or system Reduced Motion is active.
 */
object DuitMotion {

    fun profileFor(
        theme: VisualTheme,
        intensity: AnimationIntensity
    ): DuitPhysicsProfile {
        val bounceDelta = when (intensity) {
            AnimationIntensity.SUBTLE -> 0.14f
            AnimationIntensity.BALANCED -> 0f
            AnimationIntensity.EXPRESSIVE -> -0.06f
            AnimationIntensity.MAXIMUM -> -0.10f
        }
        val stiffnessMult = when (intensity) {
            AnimationIntensity.SUBTLE -> 1.35f
            AnimationIntensity.BALANCED -> 1.0f
            AnimationIntensity.EXPRESSIVE -> 0.90f
            AnimationIntensity.MAXIMUM -> 0.84f
        }
        val offsetScale = when (intensity) {
            AnimationIntensity.SUBTLE -> 0.45f
            AnimationIntensity.BALANCED -> 1.0f
            AnimationIntensity.EXPRESSIVE -> 1.2f
            AnimationIntensity.MAXIMUM -> 1.35f
        }

        return when (theme) {
            VisualTheme.CANDY_BUBBLE -> DuitPhysicsProfile(
                pressDamping = (0.70f + bounceDelta).coerceIn(0.54f, 0.95f),
                pressStiffness = Spring.StiffnessMedium * stiffnessMult,
                cardDamping = (0.74f + bounceDelta).coerceIn(0.58f, 0.96f),
                cardStiffness = Spring.StiffnessMediumLow * stiffnessMult,
                expandDamping = (0.78f + bounceDelta * 0.5f).coerceIn(0.64f, 1.0f),
                expandStiffness = Spring.StiffnessMediumLow * stiffnessMult,
                entranceOffsetDp = 18f * offsetScale,
                staggerStepMs = (36 * intensity.durationScale).toInt().coerceIn(0, 56),
                durationScale = intensity.durationScale
            )
            VisualTheme.LIQUID_GLASS -> DuitPhysicsProfile(
                pressDamping = (0.80f + bounceDelta * 0.6f).coerceIn(0.66f, 0.98f),
                pressStiffness = Spring.StiffnessMedium * stiffnessMult,
                cardDamping = (0.84f + bounceDelta * 0.5f).coerceIn(0.68f, 1.0f),
                cardStiffness = Spring.StiffnessLow * stiffnessMult * 1.35f,
                expandDamping = (0.86f + bounceDelta * 0.4f).coerceIn(0.72f, 1.0f),
                expandStiffness = Spring.StiffnessLow * 1.4f,
                entranceOffsetDp = 16f * offsetScale,
                staggerStepMs = (32 * intensity.durationScale).toInt().coerceIn(0, 50),
                durationScale = intensity.durationScale
            )
            VisualTheme.VERDE -> DuitPhysicsProfile(
                pressDamping = (0.94f + bounceDelta * 0.3f).coerceIn(0.78f, 1.0f),
                pressStiffness = Spring.StiffnessMedium * 1.35f * stiffnessMult,
                cardDamping = (0.92f + bounceDelta * 0.35f).coerceIn(0.76f, 1.0f),
                cardStiffness = Spring.StiffnessMedium * stiffnessMult,
                expandDamping = 0.96f,
                expandStiffness = Spring.StiffnessMedium,
                entranceOffsetDp = 12f * offsetScale,
                staggerStepMs = (24 * intensity.durationScale).toInt().coerceIn(0, 40),
                durationScale = intensity.durationScale
            )
            @Suppress("DEPRECATION")
            VisualTheme.MONO -> DuitPhysicsProfile(
                pressDamping = Spring.DampingRatioNoBouncy,
                pressStiffness = Spring.StiffnessHigh * stiffnessMult,
                cardDamping = (0.98f + bounceDelta * 0.2f).coerceIn(0.84f, 1.0f),
                cardStiffness = Spring.StiffnessMedium * 1.6f * stiffnessMult,
                expandDamping = Spring.DampingRatioNoBouncy,
                expandStiffness = Spring.StiffnessMedium * 1.5f,
                entranceOffsetDp = 10f * offsetScale,
                staggerStepMs = (20 * intensity.durationScale).toInt().coerceIn(0, 32),
                durationScale = intensity.durationScale
            )
        }
    }

    @Composable
    fun currentProfile(): DuitPhysicsProfile {
        val theme = LocalVisualTheme.current
        val intensity = LocalMotionPreferences.current.animationIntensity
        return remember(theme, intensity) { profileFor(theme, intensity) }
    }

    fun <T> pressSpring(
        reducedMotion: Boolean,
        theme: VisualTheme,
        intensity: AnimationIntensity
    ): FiniteAnimationSpec<T> {
        if (reducedMotion) return snap()
        val p = profileFor(theme, intensity)
        return spring(dampingRatio = p.pressDamping, stiffness = p.pressStiffness)
    }

    fun <T> cardSpring(
        reducedMotion: Boolean,
        theme: VisualTheme,
        intensity: AnimationIntensity
    ): FiniteAnimationSpec<T> {
        if (reducedMotion) return snap()
        val p = profileFor(theme, intensity)
        return spring(dampingRatio = p.cardDamping, stiffness = p.cardStiffness)
    }

    fun <T> expandSpring(
        reducedMotion: Boolean,
        theme: VisualTheme,
        intensity: AnimationIntensity
    ): FiniteAnimationSpec<T> {
        if (reducedMotion) return snap()
        val p = profileFor(theme, intensity)
        return spring(dampingRatio = p.expandDamping, stiffness = p.expandStiffness)
    }

    /** Expressive logo/wordmark entrance spring tailored to Candy, Pure, and Verde. */
    fun <T> logoRevealSpring(
        reducedMotion: Boolean,
        theme: VisualTheme,
        intensity: AnimationIntensity
    ): FiniteAnimationSpec<T> {
        if (reducedMotion) return snap()
        val damping = when (theme) {
            VisualTheme.CANDY_BUBBLE -> 0.62f
            VisualTheme.LIQUID_GLASS -> 0.78f
            else -> 0.88f
        }
        val stiffness = Spring.StiffnessLow * (if (intensity == AnimationIntensity.SUBTLE) 1.4f else 1.05f)
        return spring(dampingRatio = damping, stiffness = stiffness)
    }

    /** Fluid container transform spring for card detail sheets, editors, and modal expansions. */
    fun <T> sheetContainerSpring(
        reducedMotion: Boolean,
        theme: VisualTheme,
        intensity: AnimationIntensity
    ): FiniteAnimationSpec<T> {
        if (reducedMotion) return snap()
        val p = profileFor(theme, intensity)
        return spring(dampingRatio = p.cardDamping, stiffness = p.cardStiffness * 1.08f)
    }

    @Composable
    fun <T> pressSpring(): FiniteAnimationSpec<T> {
        val reduced = rememberReducedMotionEnabled()
        val theme = LocalVisualTheme.current
        val intensity = LocalMotionPreferences.current.animationIntensity
        return remember(reduced, theme, intensity) { pressSpring(reduced, theme, intensity) }
    }

    @Composable
    fun <T> cardSpring(): FiniteAnimationSpec<T> {
        val reduced = rememberReducedMotionEnabled()
        val theme = LocalVisualTheme.current
        val intensity = LocalMotionPreferences.current.animationIntensity
        return remember(reduced, theme, intensity) { cardSpring(reduced, theme, intensity) }
    }

    @Composable
    fun <T> expandSpring(): FiniteAnimationSpec<T> {
        val reduced = rememberReducedMotionEnabled()
        val theme = LocalVisualTheme.current
        val intensity = LocalMotionPreferences.current.animationIntensity
        return remember(reduced, theme, intensity) { expandSpring(reduced, theme, intensity) }
    }

    @Composable
    fun <T> sheetContainerSpring(): FiniteAnimationSpec<T> {
        val reduced = rememberReducedMotionEnabled()
        val theme = LocalVisualTheme.current
        val intensity = LocalMotionPreferences.current.animationIntensity
        return remember(reduced, theme, intensity) { sheetContainerSpring(reduced, theme, intensity) }
    }

    @Composable
    fun <T> keypadSpring(): FiniteAnimationSpec<T> {
        val reduced = rememberReducedMotionEnabled()
        val theme = LocalVisualTheme.current
        val intensity = LocalMotionPreferences.current.animationIntensity
        return remember(reduced, theme, intensity) {
            if (reduced) snap() else {
                val p = profileFor(theme, intensity)
                spring(dampingRatio = p.pressDamping, stiffness = (p.pressStiffness * 1.2f).coerceAtMost(Spring.StiffnessHigh))
            }
        }
    }

    fun counterContentTransform(
        reducedMotion: Boolean,
        intensity: AnimationIntensity
    ): ContentTransform {
        if (reducedMotion) return EnterTransition.None togetherWith ExitTransition.None
        val dur = (190 * intensity.durationScale).toInt().coerceIn(80, 260)
        return (slideInVertically(tween(dur)) { it / 4 } + fadeIn(animationSpec = tween(dur))) togetherWith
            (slideOutVertically(tween((dur * 0.65f).toInt())) { -it / 5 } + fadeOut(animationSpec = tween((dur * 0.6f).toInt())))
    }

    @Composable
    fun counterContentTransform(reducedMotion: Boolean): ContentTransform {
        val intensity = LocalMotionPreferences.current.animationIntensity
        return remember(reducedMotion, intensity) { counterContentTransform(reducedMotion, intensity) }
    }

    fun directionalSlideTransform(
        forward: Boolean,
        reducedMotion: Boolean,
        durationMs: Int = 220
    ): ContentTransform {
        if (reducedMotion) return EnterTransition.None togetherWith ExitTransition.None
        val dir = if (forward) 1 else -1
        return (slideInHorizontally(animationSpec = tween(durationMs)) { it / 5 * dir } + fadeIn(tween(durationMs))) togetherWith
            (slideOutHorizontally(animationSpec = tween(durationMs)) { -it / 7 * dir } + fadeOut(tween((durationMs * 0.7f).toInt())))
    }
}

/** Smooth tabular numeral display with directional vertical transition, obeying Reduce Motion. */
@Composable
fun DuitAnimatedCounterText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = 1
) {
    val reducedMotion = rememberReducedMotionEnabled()
    if (reducedMotion) {
        Text(
            text = text,
            style = style,
            color = color,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier
        )
        return
    }
    val transform = DuitMotion.counterContentTransform(reducedMotion = false)
    AnimatedContent(
        targetState = text,
        transitionSpec = { transform },
        label = "duit_counter_text",
        modifier = modifier
    ) { value ->
        Text(
            text = value,
            style = style,
            color = color,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Draw-phase staggered entrance for dashboard & list sections.
 * Uses graphicsLayer only (zero layout pass invalidation), caps index stagger so long lists remain instant,
 * and snaps cleanly when Reduced Motion is active.
 */
@Composable
fun DuitStaggeredEntrance(
    index: Int,
    modifier: Modifier = Modifier,
    entranceKey: Any? = Unit,
    content: @Composable () -> Unit
) {
    val reducedMotion = rememberReducedMotionEnabled()
    var hasFinishedEntrance by rememberSaveable(entranceKey, index) { mutableStateOf(false) }
    if (reducedMotion || index <= 0 || hasFinishedEntrance) {
        Box(modifier = modifier) { content() }
        return
    }
    val profile = DuitMotion.currentProfile()
    val clampedIndex = index.coerceIn(0, 6)
    val offsetPx = with(LocalDensity.current) { profile.entranceOffsetDp.dp.toPx() }
    val progress = remember(entranceKey, index, reducedMotion) { Animatable(0f) }

    LaunchedEffect(entranceKey, index, reducedMotion) {
        try {
            if (reducedMotion) {
                progress.snapTo(1f)
                return@LaunchedEffect
            }
            val waitMs = clampedIndex * profile.staggerStepMs
            if (waitMs > 0) delay(waitMs.toLong())
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = profile.cardDamping, stiffness = profile.cardStiffness)
            )
        } finally {
            hasFinishedEntrance = true
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            val v = progress.value
            alpha = v.coerceIn(0f, 1f)
            translationY = (1f - v) * offsetPx
        }
    ) {
        content()
    }
}

/**
 * Spring-backed vertical expand/collapse helper for progressive disclosure sections (e.g. "More details").
 */
@Composable
fun DuitExpandableVisibility(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable AnimatedVisibilityScope.() -> Unit
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val sizeSpec: FiniteAnimationSpec<IntSize> = DuitMotion.expandSpring()
    val fadeSpec: FiniteAnimationSpec<Float> = if (reducedMotion) snap() else tween(160)
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = expandVertically(animationSpec = sizeSpec, expandFrom = Alignment.Top) + fadeIn(fadeSpec),
        exit = shrinkVertically(animationSpec = sizeSpec, shrinkTowards = Alignment.Top) + fadeOut(fadeSpec),
        content = content
    )
}
