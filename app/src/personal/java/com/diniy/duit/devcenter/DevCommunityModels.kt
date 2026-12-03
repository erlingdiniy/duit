package com.diniy.duit.devcenter

import org.json.JSONArray
import org.json.JSONObject

/** Public feature request as the owner sees it (moderation view). Never holds submitter identity. */
data class FeatureRequestItem(
    val id: String,
    val title: String,
    val description: String,
    val status: String,
    val plannedVersion: String,
    val votes: Int,
    val mergedInto: String,
    val roadmapId: String,
    val createdAtMs: Long
)

data class RoadmapItem(
    val id: String,
    val title: String,
    val description: String,
    val stage: String,
    val plannedVersion: String,
    val targetDate: String,
    val visible: Boolean,
    val requestId: String
)

data class DevCommunityState(
    val isLoading: Boolean = false,
    val requests: List<FeatureRequestItem> = emptyList(),
    val roadmap: List<RoadmapItem> = emptyList(),
    val pendingReview: Int = 0,
    val error: String? = null,
    val loadedOnce: Boolean = false
)

data class StartupBucketRow(val appVersion: String, val fast: Long, val ok: Long, val slow: Long, val slowPercent: Double?)

data class DevPerformanceState(
    val isLoading: Boolean = false,
    val available: Boolean = false,
    val freshness: String = "",
    val startup: List<StartupBucketRow> = emptyList(),
    val crashFreePercent: Double? = null,
    val exceptionEvents: Long? = null,
    val limitation: String = "",
    val firebaseProjectId: String = "",
    val error: String? = null,
    val loadedOnce: Boolean = false
)

/** Owner workflow states. "pending_review" requests are not public until published. */
val REQUEST_STATUSES = listOf("pending_review", "published", "planned", "in_progress", "completed", "declined")
val ROADMAP_STAGES = listOf("upcoming", "in_progress", "completed")

internal object DevCommunityParser {
    fun requests(json: JSONObject): Pair<List<FeatureRequestItem>, Int> {
        val arr = json.optJSONArray("items") ?: JSONArray()
        val list = (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            FeatureRequestItem(
                id = o.optString("id"),
                title = o.optString("title"),
                description = o.optString("description"),
                status = o.optString("status"),
                plannedVersion = o.optString("plannedVersion"),
                votes = o.optInt("votes"),
                mergedInto = o.optString("mergedInto"),
                roadmapId = o.optString("roadmapId"),
                createdAtMs = o.optLong("createdAt")
            )
        }
        return list to json.optInt("pendingReview", 0)
    }

    fun roadmap(json: JSONObject): List<RoadmapItem> {
        val arr = json.optJSONArray("items") ?: JSONArray()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            RoadmapItem(
                id = o.optString("id"),
                title = o.optString("title"),
                description = o.optString("description"),
                stage = o.optString("stage", "upcoming"),
                plannedVersion = o.optString("plannedVersion"),
                targetDate = o.optString("targetDate"),
                visible = o.optBoolean("visible", false),
                requestId = o.optString("requestId")
            )
        }
    }

    fun performance(json: JSONObject): DevPerformanceState {
        val startup = json.optJSONObject("startup")
        val rows = startup?.optJSONArray("byVersion") ?: JSONArray()
        val stability = json.optJSONObject("stability")
        return DevPerformanceState(
            available = startup?.optBoolean("available", false) == true,
            freshness = json.optJSONObject("freshness")?.optString("status").orEmpty(),
            startup = (0 until rows.length()).mapNotNull { i ->
                val o = rows.optJSONObject(i) ?: return@mapNotNull null
                StartupBucketRow(
                    appVersion = o.optString("appVersion"),
                    fast = o.optLong("fast"),
                    ok = o.optLong("ok"),
                    slow = o.optLong("slow"),
                    slowPercent = o.takeIf { it.has("slowPercent") && !it.isNull("slowPercent") }?.optDouble("slowPercent")
                )
            },
            crashFreePercent = stability?.takeIf { it.has("crashFreeObservedPercent") && !it.isNull("crashFreeObservedPercent") }
                ?.optDouble("crashFreeObservedPercent"),
            exceptionEvents = stability?.optLong("exceptionEvents"),
            limitation = json.optString("limitationNotice"),
            firebaseProjectId = json.optString("firebaseProjectId"),
            loadedOnce = true
        )
    }
}
