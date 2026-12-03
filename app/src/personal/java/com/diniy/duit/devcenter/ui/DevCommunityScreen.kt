package com.diniy.duit.devcenter.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.diniy.duit.core.ui.components.PrismaticButton
import com.diniy.duit.core.ui.components.PrismaticButtonVariant
import com.diniy.duit.core.ui.components.PrismaticTextField
import com.diniy.duit.core.ui.components.SpatialGlassCard
import com.diniy.duit.core.ui.components.SpatialGlassTier
import com.diniy.duit.core.ui.components.candyPressable
import com.diniy.duit.core.ui.theme.SpatialTheme
import com.diniy.duit.devcenter.DevCenterUiState
import com.diniy.duit.devcenter.DevCenterViewModel
import com.diniy.duit.devcenter.FeatureRequestItem
import com.diniy.duit.devcenter.REQUEST_STATUSES
import com.diniy.duit.devcenter.ROADMAP_STAGES
import com.diniy.duit.devcenter.RoadmapItem

private enum class CommunityTab(val label: String) { REQUESTS("Feature requests"), ROADMAP("Roadmap") }

private fun statusLabel(raw: String): String = when (raw) {
    "pending_review" -> "Needs review"
    "in_progress" -> "In progress"
    else -> raw.replaceFirstChar { it.uppercase() }
}

private val VERSION_RE = Regex("""^$|^\d+\.\d+(\.\d+)?$""")
private val DATE_RE = Regex("""^$|^\d{4}-\d{2}(-\d{2})?$""")

/** Owner moderation for public feature requests and the public roadmap (Worker routes /v1/admin/requests, /v1/admin/roadmap). */
@Composable
fun DevCommunityScreen(
    uiState: DevCenterUiState,
    viewModel: DevCenterViewModel,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SpatialTheme.colors
    val state = uiState.community
    var tab by rememberSaveable { mutableStateOf(CommunityTab.REQUESTS) }
    var editingRequest by remember { mutableStateOf<FeatureRequestItem?>(null) }
    var editingRoadmap by remember { mutableStateOf<RoadmapItem?>(null) }
    var addingRoadmap by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.vault.isBackendEnrolled) {
        if (!state.loadedOnce && uiState.vault.isBackendEnrolled) viewModel.loadCommunity()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = devListContentPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "cm_tabs") {
            DevSegmentedBar(
                items = CommunityTab.entries,
                selected = tab,
                labelOf = { it.label },
                onSelect = { tab = it },
                badgeCountOf = { if (it == CommunityTab.REQUESTS) state.pendingReview else 0 }
            )
        }
        when {
            !uiState.vault.isBackendEnrolled -> item(key = "cm_unenrolled") {
                DevUnavailableCard(
                    title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_community_bfd5),
                    summary = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_feature_requests_and_the_roa_e260),
                    actionLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_settings_c7f7),
                    onAction = onOpenSettings
                )
            }
            state.isLoading && !state.loadedOnce -> item(key = "cm_loading") { DevLoadingSkeletonCard(lines = 4) }
            state.error != null -> item(key = "cm_error") {
                DevUnavailableCard(title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_could_not_load_c735), summary = state.error, actionLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_retry_9f5c), onAction = viewModel::loadCommunity)
            }
            tab == CommunityTab.REQUESTS -> {
                item(key = "cm_req_note") {
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_new_requests_stay_hidden_unt_f665),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText
                    )
                }
                if (state.requests.isEmpty()) {
                    item(key = "cm_req_empty") {
                        DevEmptyStateCard(icon = Icons.Rounded.Lightbulb, title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_no_feature_requests_yet_727e), subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_requests_sent_from_the_app_a_4ece))
                    }
                }
                items(state.requests.filter { it.status != "merged" }, key = { "req_${it.id}" }) { req ->
                    CommunityRow(
                        title = req.title,
                        detail = buildString {
                            append("${req.votes} votes")
                            if (req.plannedVersion.isNotBlank()) append(", v${req.plannedVersion}")
                        },
                        badge = statusLabel(req.status),
                        badgeTone = if (req.status == "pending_review") "warning" else if (req.status == "declined") "error" else "ok",
                        onClick = { editingRequest = req }
                    )
                }
            }
            else -> {
                item(key = "cm_rm_add") {
                    PrismaticButton(
                        text = "Add roadmap item",
                        onClick = { addingRoadmap = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (state.roadmap.isEmpty()) {
                    item(key = "cm_rm_empty") {
                        DevEmptyStateCard(icon = Icons.Rounded.Map, title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_roadmap_is_empty_5dda), subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_items_are_hidden_from_the_pu_afb9))
                    }
                }
                items(state.roadmap, key = { "rm_${it.id}" }) { rm ->
                    CommunityRow(
                        title = rm.title,
                        detail = listOfNotNull(
                            rm.plannedVersion.takeIf { it.isNotBlank() }?.let { "v$it" },
                            rm.targetDate.takeIf { it.isNotBlank() },
                            if (rm.visible) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_public_dc5e) else "Hidden"
                        ).joinToString(", "),
                        badge = statusLabel(rm.stage),
                        badgeTone = if (rm.stage == "completed") "ok" else "planned",
                        onClick = { editingRoadmap = rm }
                    )
                }
            }
        }
    }

    editingRequest?.let { req ->
        RequestDialog(
            item = req,
            mergeTargets = state.requests.filter { it.id != req.id && it.status != "merged" && it.status != "pending_review" },
            onDismiss = { editingRequest = null },
            onSave = { status, version -> viewModel.moderateRequest(req.id, status = status, plannedVersion = version) },
            onMerge = { target -> viewModel.moderateRequest(req.id, mergeInto = target) }
        )
    }
    if (addingRoadmap || editingRoadmap != null) {
        RoadmapDialog(
            item = editingRoadmap,
            requests = state.requests.filter { it.status != "merged" && it.status != "pending_review" && it.status != "declined" },
            onDismiss = { addingRoadmap = false; editingRoadmap = null },
            onSave = { t, d, s, v, date, vis, rid -> viewModel.saveRoadmapItem(editingRoadmap?.id, t, d, s, v, date, vis, rid) },
            onDelete = editingRoadmap?.let { rm -> { viewModel.deleteRoadmapItem(rm.id) } }
        )
    }
}

@Composable
private fun CommunityRow(title: String, detail: String, badge: String, badgeTone: String, onClick: () -> Unit) {
    val colors = SpatialTheme.colors
    SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .candyPressable(onClick = onClick, onClickLabel = "Edit $title"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = colors.primaryText, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText, maxLines = 1)
            }
            DevToneBadge(label = badge, tone = badgeTone)
        }
    }
}

@Composable
private fun RequestDialog(
    item: FeatureRequestItem,
    mergeTargets: List<FeatureRequestItem>,
    onDismiss: () -> Unit,
    onSave: (status: String, version: String) -> Unit,
    onMerge: (targetId: String) -> Unit
) {
    var status by remember(item.id) { mutableStateOf(item.status) }
    var version by remember(item.id) { mutableStateOf(item.plannedVersion) }
    var mergeTarget by remember(item.id) { mutableStateOf<FeatureRequestItem?>(null) }
    val versionOk = VERSION_RE.matches(version.trim())
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(item.title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (item.description.isNotBlank()) Text(item.description, style = MaterialTheme.typography.bodyMedium)
                Text("${item.votes} votes", style = MaterialTheme.typography.labelMedium)
                DevChoiceChipRow(items = REQUEST_STATUSES, selected = status, labelOf = ::statusLabel, onSelect = { status = it })
                PrismaticTextField(
                    value = version,
                    onValueChange = { version = it.take(12) },
                    label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_planned_version_c21a),
                    placeholder = "12.1",
                    errorText = if (versionOk) null else "Use a version like 12.1 or 12.1.0"
                )
                if (mergeTargets.isNotEmpty()) {
                    Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_merge_as_duplicate_of_82e1), style = MaterialTheme.typography.labelLarge)
                    val notDupLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_not_a_duplicate_f9ae)
                    DevChoiceChipRow(
                        items = listOf<FeatureRequestItem?>(null) + mergeTargets,
                        selected = mergeTarget,
                        labelOf = { it?.title?.take(28) ?: notDupLabel },
                        onSelect = { mergeTarget = it }
                    )
                    if (mergeTarget != null) {
                        Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_votes_move_to_the_kept_reque_b926), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val target = mergeTarget
                    if (target != null) onMerge(target.id) else onSave(status, version.trim())
                    onDismiss()
                },
                enabled = versionOk,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text(if (mergeTarget != null) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_merge_ea8f) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_save_efc0)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        }
    )
}

@Composable
private fun RoadmapDialog(
    item: RoadmapItem?,
    requests: List<FeatureRequestItem>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, Boolean, String) -> Unit,
    onDelete: (() -> Unit)?
) {
    var title by remember(item?.id) { mutableStateOf(item?.title.orEmpty()) }
    var description by remember(item?.id) { mutableStateOf(item?.description.orEmpty()) }
    var stage by remember(item?.id) { mutableStateOf(item?.stage ?: "upcoming") }
    var version by remember(item?.id) { mutableStateOf(item?.plannedVersion.orEmpty()) }
    var date by remember(item?.id) { mutableStateOf(item?.targetDate.orEmpty()) }
    var visible by remember(item?.id) { mutableStateOf(item?.visible ?: false) }
    var linked by remember(item?.id) { mutableStateOf(requests.firstOrNull { it.id == item?.requestId }) }
    var confirmDelete by remember(item?.id) { mutableStateOf(false) }
    val valid = title.trim().length >= 3 && VERSION_RE.matches(version.trim()) && DATE_RE.matches(date.trim())
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (item == null) "New roadmap item" else "Edit roadmap item") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PrismaticTextField(value = title, onValueChange = { title = it.take(90) }, label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_public_title_6650))
                PrismaticTextField(
                    value = description,
                    onValueChange = { description = it.take(600) },
                    label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_public_description_2f5c),
                    singleLine = false,
                    supportingText = "Visible to everyone. No internal notes."
                )
                DevChoiceChipRow(items = ROADMAP_STAGES, selected = stage, labelOf = ::statusLabel, onSelect = { stage = it })
                PrismaticTextField(value = version, onValueChange = { version = it.take(12) }, label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_planned_version_c21a), placeholder = "12.1")
                PrismaticTextField(value = date, onValueChange = { date = it.take(10) }, label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_target_date_optional_bb33), placeholder = "2027-01")
                if (requests.isNotEmpty()) {
                    Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_linked_feature_request_f789), style = MaterialTheme.typography.labelLarge)
                    val noneChoiceLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_none_6eef)
                    DevChoiceChipRow(
                        items = listOf<FeatureRequestItem?>(null) + requests,
                        selected = linked,
                        labelOf = { it?.title?.take(28) ?: noneChoiceLabel },
                        onSelect = { linked = it }
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .toggleable(value = visible, role = Role.Switch, onValueChange = { visible = it }),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_show_on_public_roadmap_e842), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = visible, onCheckedChange = null)
                }
                if (onDelete != null) {
                    Spacer(Modifier.height(4.dp))
                    PrismaticButton(
                        text = if (confirmDelete) "Tap again to delete" else "Delete item",
                        onClick = {
                            if (confirmDelete) { onDelete(); onDismiss() } else confirmDelete = true
                        },
                        variant = PrismaticButtonVariant.Ghost,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(title.trim(), description.trim(), stage, version.trim(), date.trim(), visible, linked?.id.orEmpty())
                    onDismiss()
                },
                enabled = valid,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_save_efc0)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        }
    )
}
