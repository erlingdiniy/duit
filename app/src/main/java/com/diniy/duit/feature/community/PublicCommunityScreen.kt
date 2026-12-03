package com.diniy.duit.feature.community

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.diniy.duit.BuildConfig
import com.diniy.duit.R
import com.diniy.duit.core.ui.components.PrismaticButton
import com.diniy.duit.core.ui.components.PrismaticButtonVariant
import com.diniy.duit.core.ui.components.PrismaticTextField
import com.diniy.duit.core.ui.components.SpatialGlassCard
import com.diniy.duit.core.ui.components.SpatialGlassPill
import com.diniy.duit.core.ui.components.SpatialGlassTier
import com.diniy.duit.core.ui.theme.SpatialTheme
import com.diniy.duit.feature.settings.SettingsPageScaffold
import kotlinx.coroutines.launch

/** Only builds that ship the duit. Worker URL and declare INTERNET (beta, debug) show this screen; QA bench does not. */
fun publicCommunityAvailable(context: android.content.Context): Boolean =
    BuildConfig.DEV_BACKEND_URL.isNotEmpty() &&
        context.checkSelfPermission(android.Manifest.permission.INTERNET) == android.content.pm.PackageManager.PERMISSION_GRANTED

private enum class CommunityTab { IDEAS, ROADMAP, SUGGEST }

@Composable
internal fun PublicCommunityScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val client = remember { PublicCommunityClient(BuildConfig.DEV_BACKEND_URL, context.applicationContext) }
    val scope = rememberCoroutineScope()
    var tab by rememberSaveable { mutableStateOf(CommunityTab.IDEAS) }
    var requests by remember { mutableStateOf<List<PublicRequest>?>(null) }
    var roadmap by remember { mutableStateOf<List<PublicRoadmapItem>?>(null) }
    var voted by remember { mutableStateOf(client.votedIds()) }
    var loadError by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }

    val msgSent = stringResource(R.string.cm_sent)
    val msgDuplicate = stringResource(R.string.cm_duplicate)
    val msgLimited = stringResource(R.string.cm_rate_limited)
    val msgFailed = stringResource(R.string.cm_failed)

    LaunchedEffect(reload) {
        loadError = false
        runCatching { client.requests() to client.roadmap() }
            .onSuccess { (r, m) -> requests = r; roadmap = m }
            .onFailure { loadError = true }
    }

    SettingsPageScaffold(
        title = stringResource(R.string.cm_title),
        subtitle = stringResource(R.string.cm_subtitle),
        onBack = onBack,
        statusMessage = message,
        onClearFeedback = { message = null }
    ) {
        item(key = "cm_tabs") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CommunityTab.entries.forEach { t ->
                    SpatialGlassPill(
                        label = stringResource(
                            when (t) {
                                CommunityTab.IDEAS -> R.string.cm_tab_ideas
                                CommunityTab.ROADMAP -> R.string.cm_tab_roadmap
                                CommunityTab.SUGGEST -> R.string.cm_tab_suggest
                            }
                        ),
                        selected = tab == t,
                        onClick = { tab = t },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }
        if (loadError && tab != CommunityTab.SUGGEST) {
            item(key = "cm_error") {
                SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                    Text(stringResource(R.string.cm_offline), style = MaterialTheme.typography.bodyMedium, color = SpatialTheme.colors.primaryText)
                    Spacer(Modifier.height(8.dp))
                    PrismaticButton(text = stringResource(R.string.cm_retry), onClick = { reload++ }, variant = PrismaticButtonVariant.Secondary)
                }
            }
        }
        when (tab) {
            CommunityTab.IDEAS -> {
                val list = requests
                if (list != null && list.isEmpty()) {
                    item(key = "cm_ideas_empty") { InfoText(stringResource(R.string.cm_ideas_empty)) }
                }
                items(list.orEmpty(), key = { "idea_${it.id}" }) { req ->
                    val hasVoted = req.id in voted
                    val canVote = req.status != "completed"
                    val voteDesc = stringResource(if (hasVoted) R.string.cm_unvote_desc else R.string.cm_vote_desc, req.title)
                    SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text(req.title, style = MaterialTheme.typography.titleSmall, color = SpatialTheme.colors.primaryText)
                                if (req.description.isNotBlank()) {
                                    Text(req.description, style = MaterialTheme.typography.bodySmall, color = SpatialTheme.colors.secondaryText, maxLines = 3)
                                }
                                Text(stageLabel(req.status, req.plannedVersion), style = MaterialTheme.typography.labelMedium, color = SpatialTheme.colors.secondaryText)
                            }
                            SpatialGlassPill(
                                label = "▲ ${req.votes}",
                                selected = hasVoted,
                                onClick = if (!canVote || busy) null else {
                                    {
                                        busy = true
                                        scope.launch {
                                            val count = runCatching { client.vote(req.id, remove = hasVoted) }.getOrNull()
                                            if (count == null) message = msgFailed else {
                                                voted = client.votedIds()
                                                requests = requests?.map { if (it.id == req.id) it.copy(votes = count) else it }
                                            }
                                            busy = false
                                        }
                                    }
                                },
                                modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = voteDesc }
                            )
                        }
                    }
                }
            }
            CommunityTab.ROADMAP -> {
                val list = roadmap
                if (list != null && list.isEmpty()) {
                    item(key = "cm_rm_empty") { InfoText(stringResource(R.string.cm_roadmap_empty)) }
                }
                listOf("in_progress", "upcoming", "completed").forEach { stage ->
                    val inStage = list.orEmpty().filter { it.stage == stage }
                    if (inStage.isNotEmpty()) {
                        item(key = "cm_stage_$stage") {
                            Text(stageLabel(stage, ""), style = MaterialTheme.typography.titleMedium, color = SpatialTheme.colors.primaryText)
                        }
                        items(inStage, key = { "rm_${it.id}" }) { rm ->
                            SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                                Text(rm.title, style = MaterialTheme.typography.titleSmall, color = SpatialTheme.colors.primaryText)
                                if (rm.description.isNotBlank()) {
                                    Text(rm.description, style = MaterialTheme.typography.bodySmall, color = SpatialTheme.colors.secondaryText)
                                }
                                val meta = listOfNotNull(
                                    rm.plannedVersion.takeIf { it.isNotBlank() }?.let { "v$it" },
                                    rm.targetDate.takeIf { it.isNotBlank() }
                                ).joinToString(" · ")
                                if (meta.isNotBlank()) Text(meta, style = MaterialTheme.typography.labelMedium, color = SpatialTheme.colors.secondaryText)
                            }
                        }
                    }
                }
            }
            CommunityTab.SUGGEST -> item(key = "cm_suggest") {
                SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(stringResource(R.string.cm_privacy_note), style = MaterialTheme.typography.bodySmall, color = SpatialTheme.colors.secondaryText)
                        PrismaticTextField(value = title, onValueChange = { title = it.take(90) }, label = stringResource(R.string.cm_field_title))
                        PrismaticTextField(
                            value = description,
                            onValueChange = { description = it.take(600) },
                            label = stringResource(R.string.cm_field_description),
                            singleLine = false
                        )
                        PrismaticButton(
                            text = stringResource(R.string.cm_send),
                            enabled = title.trim().length >= 8 && !busy,
                            isLoading = busy,
                            onClick = {
                                busy = true
                                scope.launch {
                                    val res = runCatching { client.submit(title.trim(), description.trim()) }.getOrNull()
                                    message = when (res) {
                                        SubmitResult.Sent -> msgSent.also { title = ""; description = "" }
                                        SubmitResult.Duplicate -> msgDuplicate
                                        SubmitResult.RateLimited -> msgLimited
                                        else -> msgFailed
                                    }
                                    busy = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = SpatialTheme.colors.secondaryText)
}

@Composable
private fun stageLabel(status: String, version: String): String {
    val base = stringResource(
        when (status) {
            "planned", "upcoming" -> R.string.cm_stage_upcoming
            "in_progress" -> R.string.cm_stage_in_progress
            "completed" -> R.string.cm_stage_completed
            else -> R.string.cm_stage_open
        }
    )
    return if (version.isNotBlank()) "$base · v$version" else base
}
