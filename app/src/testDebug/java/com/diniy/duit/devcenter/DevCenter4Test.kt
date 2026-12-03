package com.diniy.duit.devcenter

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DevCenter4Test {

    @Test
    fun legacyFeedbackStatusesMapToTheFourPointZeroWorkflow() {
        assertEquals(FeedbackTriageStatus.NEW, FeedbackTriageStatus.fromStored("PENDING"))
        assertEquals(FeedbackTriageStatus.RESOLVED, FeedbackTriageStatus.fromStored("ARCHIVED"))
        assertEquals(FeedbackTriageStatus.REJECTED, FeedbackTriageStatus.fromStored("spam"))
        assertEquals(FeedbackTriageStatus.REVIEWING, FeedbackTriageStatus.fromStored("reviewing"))
        assertEquals(FeedbackTriageStatus.PLANNED, FeedbackTriageStatus.fromStored(null, fallbackSheetStatus = "Planned"))
        assertTrue(FeedbackTriageStatus.isLegacyArchived("SPAM"))
        assertFalse(FeedbackTriageStatus.isLegacyArchived("NEW"))
    }

    @Test
    fun archiveIsItsOwnViewAndServerDuplicatesJoinOneGroup() {
        val entries = listOf(
            FeedbackEntry("a", "2026-12-01T00:00:00Z", "Bug Report", "Budget card overlaps", "", "12.0.0", "New", null),
            FeedbackEntry("b", "2026-12-02T00:00:00Z", "Bug Report", "Cut off on my phone", "", "12.0.0", "New", null)
        )
        val triage = mapOf("b" to FeedbackTriageRecord("b", archived = true, duplicateOf = "a", status = FeedbackTriageStatus.REJECTED))
        val items = DevFeedbackTriageEngine.mergeAndCluster(entries, triage)
        assertEquals(items[0].duplicateGroupId, items[1].duplicateGroupId)
        fun view(archived: Boolean) = DevFeedbackTriageEngine.filterAndSort(items, "", "All", null, null, false, FeedbackSortOrder.NEWEST, archived)
        assertEquals(listOf("a"), view(false).map { it.entry.id })
        assertEquals(listOf("b"), view(true).map { it.entry.id })
        assertFalse(items[1].isOpenBug)
    }

    @Test
    fun communityAndPerformanceParsersKeepUnavailableAsUnavailable() {
        val (req, pending) = DevCommunityParser.requests(
            JSONObject("""{"items":[{"id":"fr_1","title":"Dark widgets","status":"pending_review","votes":3,"plannedVersion":"12.1"}],"pendingReview":1}""")
        )
        assertEquals(1, pending)
        assertEquals("fr_1", req.single().id)
        assertEquals(3, req.single().votes)
        val rm = DevCommunityParser.roadmap(JSONObject("""{"items":[{"id":"rm_1","title":"Widgets","stage":"in_progress","visible":true}]}"""))
        assertTrue(rm.single().visible)
        val empty = DevCommunityParser.performance(JSONObject("""{"startup":{"available":false,"byVersion":[]},"stability":null}"""))
        assertFalse(empty.available)
        assertNull(empty.crashFreePercent)
        val perf = DevCommunityParser.performance(
            JSONObject("""{"startup":{"available":true,"byVersion":[{"appVersion":"12.0.0","fast":8,"ok":0,"slow":2,"slowPercent":20}]},"stability":{"crashFreeObservedPercent":99.5,"exceptionEvents":4}}""")
        )
        assertEquals(20.0, perf.startup.single().slowPercent!!, 0.0)
        assertEquals(99.5, perf.crashFreePercent!!, 0.0)
    }
}
