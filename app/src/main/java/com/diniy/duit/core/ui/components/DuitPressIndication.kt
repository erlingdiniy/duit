package com.diniy.duit.core.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min

/**
 * App-wide default touch feedback (replaces Material's rectangular ripple for plain `clickable`).
 * The pressed element shrinks slightly and dims a little: nothing is drawn outside the element,
 * so feedback always follows its real shape. Keyboard focus still gets a visible outline.
 * Durations go through Compose's animation clock, so the system animator scale (and 0 = off) applies.
 */
data class DuitPressIndication(
    /** Largest shrink in dp on the longer side; big rows shrink proportionally less. */
    private val depthDp: Float,
    private val pressedAlpha: Float,
    private val focusColor: Color,
    private val reducedMotion: Boolean = false
) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        PressNode(interactionSource, depthDp, pressedAlpha, focusColor, reducedMotion)
}

private class PressNode(
    private val source: InteractionSource,
    private val depthDp: Float,
    private val pressedAlpha: Float,
    private val focusColor: Color,
    private val reducedMotion: Boolean
) : Modifier.Node(), DrawModifierNode {
    private val press = Animatable(0f)
    private var focused = false
    private val layerPaint = Paint()

    override fun onAttach() {
        coroutineScope.launch {
            var pressCount = 0
            source.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> pressCount++
                    is PressInteraction.Release, is PressInteraction.Cancel -> pressCount = max(0, pressCount - 1)
                    is FocusInteraction.Focus -> { focused = true; invalidateDraw() }
                    is FocusInteraction.Unfocus -> { focused = false; invalidateDraw() }
                }
                val target = if (pressCount > 0) 1f else 0f
                if (reducedMotion) {
                    launch {
                        press.snapTo(target)
                        invalidateDraw()
                    }
                } else {
                    // Interruptible spring press/release so rapid taps feel responsive across all shapes.
                    val spec = if (target == 1f) {
                        spring<Float>(dampingRatio = 0.85f, stiffness = Spring.StiffnessHigh)
                    } else {
                        spring<Float>(dampingRatio = 0.76f, stiffness = Spring.StiffnessMediumLow)
                    }
                    launch { press.animateTo(target, spec) { invalidateDraw() } }
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        val p = press.value
        if (p == 0f) {
            drawContent()
        } else {
            val longest = max(size.width, size.height).coerceAtLeast(1f)
            val s = if (reducedMotion) 1f else 1f - min(0.04f, depthDp.dp.toPx() / longest) * p
            layerPaint.alpha = 1f - (1f - pressedAlpha) * p
            scale(s) {
                drawIntoCanvas { canvas ->
                    canvas.saveLayer(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height), layerPaint)
                    this@draw.drawContent()
                    canvas.restore()
                }
            }
        }
        if (focused) {
            val w = 2.dp.toPx()
            drawRoundRect(
                color = focusColor,
                topLeft = androidx.compose.ui.geometry.Offset(w / 2, w / 2),
                size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
                cornerRadius = CornerRadius(12.dp.toPx()),
                style = Stroke(w)
            )
        }
    }
}
