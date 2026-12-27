package com.dafeiyu.bills.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoDataTest {
    @Test
    fun demoDashboardIncludesBothUsagePlatforms() {
        val dashboard = DemoData.dashboard
        assertEquals(2, dashboard.platformUsage.size)
        dashboard.platformUsage.forEach { usage ->
            assertEquals(30, usage.daily.size)
            assertTrue(usage.models.isNotEmpty())
            assertTrue(usage.totalTokens > 0L)
            assertTrue(usage.totalRequests > 0L)
        }
    }

    @Test
    fun demoDashboardIncludesGoModelsForAllPlans() {
        val models = DemoData.dashboard.goModels
        assertTrue(models.size >= 6)
        assertTrue(models.any { it.featured })
        assertTrue(models.any { it.monthlyUsageUsd["go-teams"] != null })
    }
}
