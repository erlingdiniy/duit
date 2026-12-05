package com.diniy.duit.feature.hub

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExploreSearchIndexTest {

    @Test
    fun everyHubToolBelongsToOneExploreGroup_andMoreToolsHaveSubgroups() {
        for (tool in HubTool.entries) {
            assertNotNull(tool.exploreGroup)
            if (tool.exploreGroup == ExploreGroup.MORE_TOOLS) {
                assertNotNull("${tool.name} in MORE_TOOLS must declare a subgroup", tool.moreToolsSubgroup)
            }
        }
    }

    @Test
    fun everydayEnglishAndMalaySynonyms_resolveCanonicalTools() {
        assertTrue(HubTool.SALARY in ExploreSearchIndex.search("Gaji"))
        val hutangHits = ExploreSearchIndex.search("Hutang")
        assertTrue(HubTool.DEBT_DASHBOARD in hutangHits && HubTool.DEBT_PAYOFF in hutangHits)
        val savingsHits = ExploreSearchIndex.search("Simpan duit")
        assertTrue(HubTool.SAVINGS_GOALS in savingsHits)
        val billHits = ExploreSearchIndex.search("Bil")
        assertTrue(HubTool.COMMITMENTS in billHits)
        assertTrue(HubTool.CARDS in ExploreSearchIndex.search("Kad bank"))
        val resitHits = ExploreSearchIndex.search("Resit")
        assertTrue(HubTool.SCAN_RECEIPT in resitHits && HubTool.RECEIPT_VAULT in resitHits)
        assertTrue(HubTool.NET_WORTH in ExploreSearchIndex.search("KWSP"))
        assertTrue(HubTool.AUTOMATION in ExploreSearchIndex.search("Auto record"))
        assertTrue(HubTool.BUSINESS in ExploreSearchIndex.search("Bisnes"))
        assertTrue(HubTool.SHARED_FINANCE in ExploreSearchIndex.search("Keluarga"))
        assertTrue(HubTool.AFFORDABILITY in ExploreSearchIndex.search("Mampu beli"))
        assertTrue(HubTool.ZAKAT in ExploreSearchIndex.search("Zakat"))
        assertTrue(HubTool.IMPORT_CSV in ExploreSearchIndex.search("Penyata"))
        assertTrue(HubTool.NET_WORTH in ExploreSearchIndex.search("XIRR"))
    }

    @Test
    fun searchNeverExposesOwnerOrDevCenterTerms() {
        assertTrue(ExploreSearchIndex.search("dev center").isEmpty())
        assertTrue(ExploreSearchIndex.search("developer console").isEmpty())
        assertTrue(ExploreSearchIndex.search("cloudflare worker").isEmpty())
        assertFalse(
            HubTool.entries.any {
                it.name.contains("DEV_CENTER", ignoreCase = true) ||
                    it.name.contains("OWNER", ignoreCase = true) ||
                    it.title.contains("Developer", ignoreCase = true)
            }
        )
    }
}
