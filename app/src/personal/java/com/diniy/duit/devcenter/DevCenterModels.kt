package com.diniy.duit.devcenter

/**
 * Sections inside the Personal Edition Developer Center.
 */
enum class DevCenterSection(val label: String) {
    OVERVIEW("Overview"),
    ANALYTICS("Analytics"),
    FEEDBACK("Feedback"),
    CRASH_REPORTS("Crash Reports"),
    NOTIFICATIONS("Notifications"),
    RELEASES("Releases"),
    REMOTE_CONFIG("Remote Config"),
    GITHUB("GitHub"),
    INFRASTRUCTURE("Infrastructure"),
    AUDIT_LOGS("Audit Logs"),
    SETTINGS("Settings"),
    COMMUNITY("Community"),
    PERFORMANCE("Performance"),
    SECURITY("Security Center")
}

enum class AnalyticsDateRange(val days: Int, val label: String, val startDate: String) {
    SEVEN_DAYS(7, "7d", "7daysAgo"),
    THIRTY_DAYS(30, "30d", "30daysAgo"),
    NINETY_DAYS(90, "90d", "90daysAgo")
}

data class AnalyticsDailyPoint(
    val dateLabel: String,
    val activeUsers: Long,
    val newUsers: Long
)

data class AnalyticsRankedItem(
    val label: String,
    val count: Long,
    val users: Long
)

data class AnalyticsDashboardSnapshot(
    val dateRange: AnalyticsDateRange,
    val activeUsers: Long,
    val newUsers: Long,
    val returningRatePercent: Int,
    val avgEngagementSeconds: Long,
    val growthTrend: List<AnalyticsDailyPoint>,
    val popularFeatures: List<AnalyticsRankedItem>,
    val appVersions: List<AnalyticsRankedItem>,
    val updateAdoptions: Long,
    val syncedAtIso: String,
    val realtimeActiveUsers: Long = 0L,
    val realtimeEventCount: Long = 0L,
    val realtimeEvents: List<AnalyticsRankedItem> = emptyList(),
    val totalUsers: Long = activeUsers,
    val dau: Long = growthTrend.lastOrNull()?.activeUsers ?: 0L,
    val wau: Long = 0L,
    val mau: Long = activeUsers,
    val sessions: Long = 0L,
    val returningUsers: Long = (activeUsers - newUsers).coerceAtLeast(0L),
    val dauPerMauPercent: Int = 0,
    val wauPerMauPercent: Int = 0,
    val countries: List<AnalyticsRankedItem> = emptyList(),
    val androidVersions: List<AnalyticsRankedItem> = emptyList(),
    val deviceModels: List<AnalyticsRankedItem> = emptyList(),
    val themePopularity: List<AnalyticsRankedItem> = emptyList(),
    val widgetUsageCount: Long = 0L,
    val widgetUsers: Long = 0L,
    val releaseChannels: List<AnalyticsRankedItem> = emptyList(),
    val crashFreeUsersPercent: Double? = null,
    val crashFreeSessionsPercent: Double? = null,
    val crashAffectedUsers: Long = 0L,
    val crashEventCount: Long = 0L,
    val crashesByAppVersion: List<AnalyticsRankedItem> = emptyList(),
    val crashesByOsVersion: List<AnalyticsRankedItem> = emptyList(),
    val crashesByDevice: List<AnalyticsRankedItem> = emptyList(),
    val quotaHourlyRemaining: Int? = null,
    val quotaDailyRemaining: Int? = null,
    val isCached: Boolean = false,
    /** False when GA4 did not return rolling DAU/WAU/MAU; the UI shows a dash, never 0. */
    val activeCountsAvailable: Boolean = true,
    /** Week-1 cohort retention from GA4; null = not enough data yet. */
    val retentionWeek1Percent: Double? = null,
    val languages: List<AnalyticsRankedItem> = emptyList(),
    val newVsReturning: List<AnalyticsRankedItem> = emptyList(),
    /** Users per feature (privacy-safe feature names only) and share of active users. */
    val featureAdoption: List<FeatureAdoptionRow> = emptyList(),
    /** fresh | stale | sync_error | never_synced, from the Worker. Blank for direct GA4 reads. */
    val freshnessStatus: String = ""
)

data class FeatureAdoptionRow(val feature: String, val users: Long, val events: Long, val percentOfActive: Double?)

sealed interface AnalyticsSourceState {
    data object Loading : AnalyticsSourceState
    data class Unavailable(
        val summary: String,
        val hasPropertyId: Boolean,
        val hasToken: Boolean,
        val canSignInWithGoogle: Boolean = false
    ) : AnalyticsSourceState
    data class Empty(
        val dateRange: AnalyticsDateRange,
        val syncedAtIso: String
    ) : AnalyticsSourceState
    data class Ready(val snapshot: AnalyticsDashboardSnapshot) : AnalyticsSourceState
    data class Error(
        val message: String,
        val syncedAtIso: String? = null
    ) : AnalyticsSourceState
}

enum class DevAutoLockTimeout(val timeoutMs: Long, val label: String) {
    IMMEDIATE(0L, "Immediate"),
    ONE_MINUTE(60_000L, "1 min"),
    FIVE_MINUTES(300_000L, "5 min"),
    FIFTEEN_MINUTES(900_000L, "15 min");

    companion object {
        fun fromTimeoutMs(ms: Long): DevAutoLockTimeout =
            entries.firstOrNull { it.timeoutMs == ms } ?: FIVE_MINUTES
    }
}

enum class BroadcastCategory(val apiValue: String, val label: String) {
    ANNOUNCEMENT("announcement", "Announcement"),
    MAINTENANCE("maintenance", "Maintenance"),
    UPDATE("update", "Update"),
    GENERAL("general", "General");

    companion object {
        fun fromApiValue(raw: String): BroadcastCategory? =
            entries.firstOrNull { it.apiValue.equals(raw.trim(), ignoreCase = true) }
    }
}

enum class BroadcastAudience(
    val apiValue: String,
    val label: String,
    val topics: List<String>,
    val confirmationPhrase: String
) {
    BETA("beta", "Beta", listOf("duit_beta_broadcasts"), "SEND BETA"),
    STABLE("stable", "Stable", listOf("duit_announcements"), "SEND STABLE"),
    BOTH("both", "Both", listOf("duit_announcements", "duit_beta_broadcasts"), "SEND ALL");

    companion object {
        fun fromApiValue(raw: String): BroadcastAudience? =
            entries.firstOrNull { it.apiValue.equals(raw.trim(), ignoreCase = true) }
    }
}

enum class BroadcastDestination(val apiValue: String, val label: String) {
    HOME("home", "Home"),
    ACTIVITY("activity", "Activity"),
    PLANNING("planning", "Planning"),
    BUDGETS("budgets", "Budgets"),
    BILLS("bills", "Bills"),
    INSIGHTS("insights", "Insights"),
    CALENDAR("calendar", "Calendar");

    companion object {
        fun fromApiValue(raw: String): BroadcastDestination? =
            entries.firstOrNull { it.apiValue.equals(raw.trim(), ignoreCase = true) }
    }
}

enum class KillSwitchTarget(
    val id: String,
    val label: String,
    val variableName: String,
    val defaultRepo: String,
    val enablePhrase: String,
    val disablePhrase: String
) {
    CUSTOM_BROADCAST(
        id = "custom_broadcast",
        label = "Custom Broadcasts",
        variableName = "ENABLE_CUSTOM_FCM_DISPATCH",
        defaultRepo = DEFAULT_CONSOLE_REPO,
        enablePhrase = "ENABLE CUSTOM BROADCAST",
        disablePhrase = "DISABLE CUSTOM BROADCAST"
    ),
    RELEASE_AUTOMATION(
        id = "release_automation",
        label = "Release Automation",
        variableName = "ENABLE_LIVE_FCM_DISPATCH",
        defaultRepo = DEFAULT_DISTRIBUTION_REPO,
        enablePhrase = "ENABLE RELEASE AUTOMATION",
        disablePhrase = "DISABLE RELEASE AUTOMATION"
    );

    fun confirmationPhrase(enable: Boolean): String = if (enable) enablePhrase else disablePhrase
}

data class ReleaseInfo(
    val tag: String,
    val version: String,
    val versionCode: Long?,
    val title: String,
    val channel: String,
    val prerelease: Boolean,
    val publishedAt: String?,
    val htmlUrl: String,
    val assetName: String?,
    val assetSizeBytes: Long?,
    val downloadCount: Int,
    val assetDownloadUrl: String?,
    val sha256: String?,
    val notificationStatus: String,
    val changelogBullets: List<String>,
    val repoSlug: String = DEFAULT_DISTRIBUTION_REPO,
    val isPrivate: Boolean = false,
    val rawBody: String = ""
)

data class WorkflowRunInfo(
    val id: String,
    val repo: String,
    val workflowName: String,
    val eventTitle: String,
    val status: String,
    val conclusion: String,
    val createdAt: String?,
    val htmlUrl: String,
    val branchOrTag: String
)

data class BroadcastHistoryEntry(
    val id: String,
    val kind: String,
    val category: String,
    val broadcastId: String,
    val title: String,
    val body: String,
    val audience: String,
    val topics: List<String>,
    val route: String,
    val status: String,
    val statusLabel: String,
    val timestampIso: String,
    val note: String,
    val workflowUrl: String? = null
)

data class AuditLogEntry(
    val id: String,
    val timestampIso: String,
    val actor: String,
    val action: String,
    val target: String,
    val status: String,
    val summary: String
)

data class FeedbackEntry(
    val id: String,
    val timestampIso: String,
    val category: String,
    val message: String,
    val email: String,
    val appVersion: String,
    val status: String,
    val sheetRowNumber: Int? = null
)

sealed interface FeedbackSourceState {
    data class Unconfigured(val guideMessage: String) : FeedbackSourceState
    data class Ready(
        val sourceLabel: String,
        val items: List<FeedbackEntry>,
        val notice: String? = null
    ) : FeedbackSourceState
    data class Error(val message: String) : FeedbackSourceState
}

data class ConnectionHealth(
    val connected: Boolean = false,
    val authenticatedUser: String? = null,
    val distributionRepoOk: Boolean = false,
    val consoleRepoOk: Boolean = false,
    val ledgerOk: Boolean = false,
    val rateLimitRemaining: Int? = null,
    val statusSummary: String = "Connect a fine-grained GitHub token in Settings to verify live infrastructure.",
    val checkedAtIso: String? = null
)

data class AutomationKillSwitches(
    val customBroadcastEnabled: Boolean? = null,
    val releaseAutomationEnabled: Boolean? = null
)

data class DashboardSnapshot(
    val health: ConnectionHealth = ConnectionHealth(),
    val releases: List<ReleaseInfo> = emptyList(),
    val workflowRuns: List<WorkflowRunInfo> = emptyList(),
    val releaseBroadcasts: List<BroadcastHistoryEntry> = emptyList(),
    val killSwitches: AutomationKillSwitches = AutomationKillSwitches(),
    val minExclusiveVersionCode: Long? = null,
    val degradedNotice: String? = null
) {
    val latestStable: ReleaseInfo? get() = releases.firstOrNull { !it.isPrivate && !it.prerelease }
    val latestBeta: ReleaseInfo? get() = releases.firstOrNull { !it.isPrivate && it.prerelease }
    val latestPrivateDev: ReleaseInfo? get() = releases.firstOrNull { it.isPrivate }
    val totalApkDownloads: Int get() = releases.sumOf { it.downloadCount }
}

const val DEFAULT_DISTRIBUTION_REPO = "erlingdiniy/duit-beta"
const val DEFAULT_CONSOLE_REPO = "erlingdiniy/duit-developer-console"
const val DEFAULT_PRIVATE_UPDATE_REPO = "erlingdiniy/duit-developer-console"
const val DEFAULT_SOURCE_REPO = "erlingdiniy/duit"
const val DEFAULT_FIREBASE_PROJECT_ID = "duit-beta"
const val DEFAULT_FEEDBACK_RANGE = "Feedback!A1:F200"
const val ANDROID_BROADCAST_CHANNEL_ID = "duit_developer_broadcasts"
const val DEV_ALERTS_CHANNEL_ID = "duit_dev_alerts"

/**
 * Unified Google OAuth 2.0 PKCE + GA4 Data API integration enabled for Developer Center 2.0 Mission Control.
 */
const val EXPERIMENTAL_GA4_API_ENABLED: Boolean = true
