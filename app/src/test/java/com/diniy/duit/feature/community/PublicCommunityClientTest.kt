package com.diniy.duit.feature.community

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PublicCommunityClientTest {
    @Test
    fun parsesPublicListsAndToleratesMissingFields() {
        val reqs = PublicCommunityClient.parseRequests(JSONObject("""{"items":[{"id":"fr_1","title":"Dark widgets","votes":5,"status":"planned"},{}]}"""))
        assertEquals(2, reqs.size)
        assertEquals(5, reqs[0].votes)
        assertEquals("", reqs[1].title)
        assertTrue(PublicCommunityClient.parseRoadmap(JSONObject("{}")).isEmpty())
        assertEquals("upcoming", PublicCommunityClient.parseRoadmap(JSONObject("""{"items":[{"id":"r","stage":"upcoming"}]}""")).single().stage)
    }
}
