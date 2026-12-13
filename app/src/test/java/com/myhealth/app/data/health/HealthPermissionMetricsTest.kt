package com.myhealth.app.data.health

import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.records.NutritionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HealthPermissionMetricsTest {

    @Test
    fun `dailyAggregateMetrics returns empty set when no permissions granted`() {
        val result = HealthConnectManager.dailyAggregateMetrics(emptySet())
        assertTrue(result.isEmpty())
    }

    @Test
    fun `dailyAggregateMetrics returns only steps metric when only steps granted`() {
        val granted = setOf(HealthPermission.getReadPermission(StepsRecord::class))
        val result = HealthConnectManager.dailyAggregateMetrics(granted)
        assertEquals(setOf(StepsRecord.COUNT_TOTAL), result)
    }

    @Test
    fun `dailyAggregateMetrics returns all 6 metrics when all daily permissions granted`() {
        val granted = setOf(
            HealthPermission.getReadPermission(StepsRecord::class),
            HealthPermission.getReadPermission(DistanceRecord::class),
            HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
            HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class),
            HealthPermission.getReadPermission(HydrationRecord::class),
            HealthPermission.getReadPermission(NutritionRecord::class)
        )
        val result = HealthConnectManager.dailyAggregateMetrics(granted)
        assertEquals(6, result.size)
    }
}
