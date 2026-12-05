package com.diniy.duit.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.diniy.duit.R
import com.diniy.duit.core.ui.components.CandyBubbleCard
import com.diniy.duit.core.ui.components.CandyIconBlob
import com.diniy.duit.core.ui.components.CandyTone
import com.diniy.duit.core.ui.components.PrismaticButton
import com.diniy.duit.core.ui.components.PrismaticButtonVariant
import com.diniy.duit.core.ui.components.candyPressable
import com.diniy.duit.core.ui.motion.DuitExpandableVisibility
import com.diniy.duit.core.ui.theme.SpatialTheme

/** One short guide. [link] opens a Settings destination; [opensFeedback] opens the feedback form. */
internal data class HelpTopic(
    @StringRes val titleRes: Int,
    val icon: ImageVector,
    val tone: CandyTone,
    @StringRes val answerRes: Int,
    val link: Pair<Int, SettingsHubRoute>? = null,
    val opensFeedback: Boolean = false
)

/** Every answer describes behaviour that exists in this build (see the matching feature code and tests). */
internal val HelpTopics = listOf(
    HelpTopic(R.string.hc_1_title, Icons.Rounded.AccountBalanceWallet, CandyTone.Mint, R.string.hc_1_body),
    HelpTopic(R.string.hc_2_title, Icons.Rounded.CreditCard, CandyTone.Sky, R.string.hc_2_body),
    HelpTopic(R.string.hc_3_title, Icons.Rounded.SwapHoriz, CandyTone.Coral, R.string.hc_3_body),
    HelpTopic(R.string.hc_4_title, Icons.Rounded.Calculate, CandyTone.Sunny, R.string.hc_4_body),
    HelpTopic(R.string.hc_5_title, Icons.Rounded.AutoMode, CandyTone.Sunny, R.string.hc_5_body),
    HelpTopic(R.string.hc_6_title, Icons.Rounded.PieChart, CandyTone.Mint, R.string.hc_6_body),
    HelpTopic(R.string.hc_7_title, Icons.AutoMirrored.Rounded.EventNote, CandyTone.Peach, R.string.hc_7_body),
    HelpTopic(R.string.hc_8_title, Icons.AutoMirrored.Rounded.TrendingUp, CandyTone.Mint, R.string.hc_8_body),
    HelpTopic(R.string.hc_9_title, Icons.Rounded.Storefront, CandyTone.Coral, R.string.hc_9_body),
    HelpTopic(
        R.string.hc_10_title,
        Icons.Rounded.Backup,
        CandyTone.Sky,
        R.string.hc_10_body,
        link = R.string.hc_10_btn to SettingsHubRoute.BACKUP_RESTORE
    ),
    HelpTopic(
        R.string.hc_11_title,
        Icons.Rounded.Shield,
        CandyTone.Mint,
        R.string.hc_11_body,
        link = R.string.hc_11_btn to SettingsHubRoute.PRIVACY_DATA
    ),
    HelpTopic(
        R.string.hc_12_title,
        Icons.Rounded.Forum,
        CandyTone.Peach,
        R.string.hc_12_body,
        opensFeedback = true
    )
)

/** Settings > Help Centre (public edition): short, collapsible guides. */
@Composable
internal fun HelpCentreScreen(onBack: () -> Unit, onOpenRoute: (SettingsHubRoute) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf<Int?>(0) }
    var showFeedback by rememberSaveable { mutableStateOf(false) }
    if (showFeedback) com.diniy.duit.feedback.HelpFeedbackScreen(onClose = { showFeedback = false })
    SettingsPageScaffold(
        title = stringResource(R.string.st_help_centre),
        subtitle = stringResource(R.string.t_quick_answers_about_using_duit),
        onBack = onBack
    ) {
        HelpTopics.forEachIndexed { index, topic ->
            item(key = "help_$index") {
                HelpTopicCard(
                    topic = topic,
                    expanded = expanded == index,
                    onToggle = { expanded = if (expanded == index) null else index },
                    onOpenRoute = onOpenRoute,
                    onOpenFeedback = { showFeedback = true }
                )
            }
        }
    }
}

@Composable
private fun HelpTopicCard(
    topic: HelpTopic,
    expanded: Boolean,
    onToggle: () -> Unit,
    onOpenRoute: (SettingsHubRoute) -> Unit,
    onOpenFeedback: () -> Unit
) {
    val colors = SpatialTheme.colors
    val type = SpatialTheme.typography
    CandyBubbleCard(tone = topic.tone, contentPadding = PaddingValues(0.dp), modifier = Modifier.fillMaxWidth()) {
        Column(
            Modifier
                .fillMaxWidth()
                .candyPressable(
                    role = Role.Button,
                    onClickLabel = stringResource(if (expanded) R.string.t_collapse_9cf1 else R.string.t_expand_9869),
                    onClick = onToggle
                )
                .semantics { stateDescription = if (expanded) "Expanded" else "Collapsed" }
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CandyIconBlob(icon = topic.icon, tone = topic.tone, size = 40.dp)
                Text(stringResource(topic.titleRes), style = type.cardTitle, color = colors.primaryText, modifier = Modifier.weight(1f).semantics { heading() })
                Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = null, tint = colors.primaryText)
            }
            DuitExpandableVisibility(visible = expanded) {
                Column(Modifier.padding(top = 12.dp)) {
                    Text(stringResource(topic.answerRes), style = type.supportingInfo, color = colors.primaryText)
                    val label = topic.link?.let { stringResource(it.first) }
                        ?: if (topic.opensFeedback && com.diniy.duit.BuildConfig.FEEDBACK_URL.isNotEmpty()) stringResource(R.string.t_send_feedback_c431) else null
                    if (label != null) {
                        Spacer(Modifier.height(10.dp))
                        PrismaticButton(
                            text = label,
                            onClick = { topic.link?.let { onOpenRoute(it.second) } ?: onOpenFeedback() },
                            variant = PrismaticButtonVariant.Secondary,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
