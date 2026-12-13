package com.myhealth.app.data.health

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BodyTrendSmoothingTest {

    @Test
    fun `computeSmoothedDelta returns null for fewer than 2 samples`() {
        assertNull(HealthConnectManager.computeSmoothedDelta(emptyList()))
        assertNull(HealthConnectManager.computeSmoothedDelta(listOf(80.0)))
    }

    @Test
    fun `computeSmoothedDelta uses first and last for 2 or 3 samples`() {
        assertEquals(-0.6, HealthConnectManager.computeSmoothedDelta(listOf(80.0, 79.4))!!, 0.01)
    }

    @Test
    fun `computeSmoothedDelta compares half averages for 4 or more samples`() {
        // First half avg: (80.0 + 80.2) / 2 = 80.1
        // Second half avg: (79.0 + 79.2) / 2 = 79.1 -> delta = -1.0
        assertEquals(-1.0, HealthConnectManager.computeSmoothedDelta(listOf(80.0, 80.2, 79.0, 79.2))!!, 0.01)
    }
}
