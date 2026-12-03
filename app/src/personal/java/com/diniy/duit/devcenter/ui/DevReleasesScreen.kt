package com.diniy.duit.devcenter.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.diniy.duit.BuildConfig
import com.diniy.duit.core.ui.components.PrismaticButton
import com.diniy.duit.core.ui.components.PrismaticButtonVariant
import com.diniy.duit.core.ui.components.SpatialGlassCard
import com.diniy.duit.core.ui.components.SpatialGlassTier
import com.diniy.duit.core.ui.theme.SpatialTheme
import com.diniy.duit.devcenter.AnalyticsSourceState
import com.diniy.duit.devcenter.DevCenterUiState
import com.diniy.duit.devcenter.DevCenterViewModel
import com.diniy.duit.devcenter.ReleaseChannelFilter

@Composable
fun DevReleasesScreen(
    uiState: DevCenterUiState,
    viewModel: DevCenterViewModel,
    onSelectFilter: (ReleaseChannelFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SpatialTheme.colors
    val tokens = rememberDevThemeTokens()
    val context = LocalContext.current
    val dash = uiState.dashboard
    val gaSnap = (uiState.analyticsState as? AnalyticsSourceState.Ready)?.snapshot
    val expandedNotes = remember { mutableStateMapOf<String, Boolean>() }

    val releases = when (uiState.releaseFilter) {
        ReleaseChannelFilter.ALL -> dash.releases
        ReleaseChannelFilter.STABLE -> dash.releases.filter { !it.isPrivate && !it.prerelease }
        ReleaseChannelFilter.BETA -> dash.releases.filter { !it.isPrivate && it.prerelease }
        ReleaseChannelFilter.PRIVATE_DEV -> dash.releases.filter { it.isPrivate }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = devListContentPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "rel_summary") {
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DevMetricTile(
                    title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_stable_d96e),
                    value = dash.latestStable?.version ?: "—",
                    sub = "${dash.latestStable?.downloadCount ?: 0} downloads",
                    icon = Icons.Rounded.Verified,
                    accentTint = tokens.healthyTint,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                DevMetricTile(
                    title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_private_dev_dca7),
                    value = dash.latestPrivateDev?.version ?: "—",
                    sub = "${dash.latestBeta?.version ?: "No beta"} beta",
                    icon = Icons.Rounded.Code,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
        }

        uiState.apkIntegrity?.let { integrity ->
            item(key = "rel_apk_integrity") {
                SpatialGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    tier = SpatialGlassTier.Elevated,
                    accentTint = if (integrity.matchesOriginalCert) colors.success else colors.error
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DevSectionTitle(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_installed_apk_integrity_d090), modifier = Modifier.weight(1f).padding(end = 8.dp))
                        DevToneBadge(
                            label = if (integrity.matchesOriginalCert) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_verified_aed3) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_mismatch_787b),
                            tone = if (integrity.matchesOriginalCert) "verified" else "mismatch"
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_package_7431), value = integrity.packageName, monospaced = true)
                    DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_version_2da6), value = "v${integrity.versionName} (${integrity.versionCode})")
                    DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_private_meta_499c), value = if (integrity.hasPrivateDevMeta) androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_present_4e9f) else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_absent_e924))
                    DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_signer_sha_256_128a), value = "${integrity.signerSha256.take(16)}...", monospaced = true)
                    Spacer(Modifier.height(6.dp))
                    PrismaticButton(
                        text = "Copy Cert",
                        onClick = { context.copyToClipboard("signer SHA-256", integrity.signerSha256) },
                        variant = PrismaticButtonVariant.Ghost,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (BuildConfig.PUBLIC_EDITION || BuildConfig.PRIVATE_DEV_EDITION) {
            item(key = "rel_private_ota") {
                com.diniy.duit.update.EditionUpdateSettingsCard()
            }
        }

        item(key = "release_filter_chips") {
            DevSegmentedBar(
                items = ReleaseChannelFilter.entries,
                selected = uiState.releaseFilter,
                labelOf = { filter ->
                    if (filter == ReleaseChannelFilter.PRIVATE_DEV) "Private" else filter.label
                },
                onSelect = onSelectFilter
            )
        }

        if (releases.isEmpty()) {
            item(key = "releases_empty") {
                DevEmptyStateCard(
                    icon = Icons.Rounded.NewReleases,
                    title = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_no_matching_releases_3aa1),
                    subtitle = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_switch_channel_filter_or_tap_4514),
                    actionLabel = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_refresh_56e3),
                    onAction = viewModel::refreshAll
                )
            }
        } else {
            items(releases, key = { "${it.repoSlug}-${it.tag}" }) { release ->
                val isNotesExpanded = expandedNotes[release.tag] == true
                val channelBadge = when {
                    release.isPrivate -> androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_private_dev_dca7) to "private"
                    release.prerelease -> "Beta" to "warning"
                    else -> androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_stable_d96e) to "success"
                }
                val adoptionUsers = gaSnap?.appVersions?.firstOrNull {
                    it.label.equals(release.version, ignoreCase = true)
                }?.users
                val adoptionText = if (adoptionUsers != null && gaSnap.totalUsers > 0L) {
                    val pct = ((adoptionUsers * 100L) / gaSnap.totalUsers).coerceIn(0L, 100L)
                    "$adoptionUsers users ($pct%)"
                } else androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_unavailable_2c9c)

                SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(release.title, style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                            Text(
                                text = "${release.tag}, ${formatIsoShort(release.publishedAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText
                            )
                        }
                        DevToneBadge(label = channelBadge.first, tone = channelBadge.second)
                    }
                    Spacer(Modifier.height(8.dp))
                    DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_repository_3123), value = release.repoSlug, monospaced = true)
                    DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_apk_file_3a9d), value = release.assetName ?: androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_no_apk_attached_1fa0), monospaced = true)
                    DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_apk_size_c121), value = formatApkSizeMb(release.assetSizeBytes))
                    DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_downloads_a862), value = release.downloadCount.toString())
                    DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_ga4_adoption_985f), value = adoptionText)
                    release.versionCode?.let { DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_version_code_85da), value = it.toString()) }
                    release.sha256?.let { DevKeyValueRow(label = "SHA-256", value = "${it.take(16)}...", monospaced = true) }
                    DevKeyValueRow(label = androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_broadcast_ledger_72b9), value = release.notificationStatus)

                    if (release.changelogBullets.isNotEmpty() || release.rawBody.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        val bulletsToShow = if (isNotesExpanded) release.changelogBullets else release.changelogBullets.take(3)
                        bulletsToShow.forEach { bullet ->
                            Text(
                                text = "• $bullet",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText
                            )
                        }
                        if (release.changelogBullets.size > 3 || release.rawBody.isNotBlank()) {
                            PrismaticButton(
                                text = if (isNotesExpanded) "Hide Notes" else "Full Notes",
                                onClick = { expandedNotes[release.tag] = !isNotesExpanded },
                                variant = PrismaticButtonVariant.Ghost
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrismaticButton(
                            text = "Open Release",
                            onClick = { context.openHttpsUrl(release.htmlUrl) },
                            variant = PrismaticButtonVariant.Secondary,
                            modifier = Modifier.weight(1f)
                        )
                        release.sha256?.let { sha ->
                            PrismaticButton(
                                text = "Copy SHA",
                                onClick = { context.copyToClipboard("APK SHA-256", sha) },
                                variant = PrismaticButtonVariant.Ghost,
                                modifier = Modifier.weight(1f)
                            )
                        } ?: release.assetDownloadUrl?.let { assetUrl ->
                            PrismaticButton(
                                text = "Download",
                                onClick = { context.openHttpsUrl(assetUrl) },
                                variant = PrismaticButtonVariant.Ghost,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        if (dash.workflowRuns.isNotEmpty()) {
            item(key = "release_workflows_header") {
                DevSectionTitle(androidx.compose.ui.res.stringResource(com.diniy.duit.R.string.dc_actions_workflows_1abe), modifier = Modifier.padding(top = 4.dp))
            }
            items(dash.workflowRuns.take(8), key = { "${it.repo}-${it.id}" }) { run ->
                val jobs = uiState.inspectedWorkflowJobs[run.id].orEmpty()
                SpatialGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    tier = SpatialGlassTier.Standard,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "${run.workflowName} #${run.id}",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${run.repo}, ${run.branchOrTag}, ${formatIsoShort(run.createdAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        DevToneBadge(label = run.conclusion, tone = run.conclusion)
                    }
                    if (jobs.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        jobs.forEach { job ->
                            DevKeyValueRow(
                                label = job.name,
                                value = if (job.failedSteps.isNotEmpty()) "Failed: ${job.failedSteps.joinToString()}" else job.conclusion
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrismaticButton(
                            text = "Inspect Jobs",
                            onClick = { viewModel.inspectWorkflowJobs(run.repo, run.id) },
                            variant = PrismaticButtonVariant.Secondary,
                            modifier = Modifier.weight(1f)
                        )
                        if (run.htmlUrl.startsWith("https://")) {
                            PrismaticButton(
                                text = "View Run",
                                onClick = { context.openHttpsUrl(run.htmlUrl) },
                                variant = PrismaticButtonVariant.Ghost,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
