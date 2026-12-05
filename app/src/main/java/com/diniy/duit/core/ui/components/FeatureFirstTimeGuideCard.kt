package com.diniy.duit.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.diniy.duit.core.ui.theme.SpatialTheme

/**
 * Friendly, theme-aware contextual introduction card for first-time or empty screens.
 * Uses [SpatialGlassCard] so Verde., Pure, and Candy Bubble Light/Dark each preserve their
 * locked visual tokens while respecting reduced-motion preferences and 48dp targets.
 */
@Composable
fun FeatureFirstTimeGuideCard(
    icon: ImageVector,
    title: String,
    description: String,
    highlights: List<String> = emptyList(),
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    tone: CandyTone = CandyTone.Mint,
    modifier: Modifier = Modifier
) {
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography

    SpatialGlassCard(
        modifier = modifier.fillMaxWidth(),
        tier = SpatialGlassTier.Standard,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CandyIconBlob(
                    icon = icon,
                    tone = tone,
                    size = 44.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = typography.cardTitle,
                        color = colors.primaryText,
                        modifier = Modifier.semantics { heading() }
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = description,
                        style = typography.supportingInfo,
                        color = colors.secondaryText
                    )
                }
            }

            if (highlights.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    highlights.forEach { point ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = colors.primaryAction,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = point,
                                style = typography.caption,
                                color = colors.primaryText,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (actionLabel != null && onAction != null) {
                PrismaticButton(
                    text = actionLabel,
                    onClick = onAction,
                    variant = PrismaticButtonVariant.Primary,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
