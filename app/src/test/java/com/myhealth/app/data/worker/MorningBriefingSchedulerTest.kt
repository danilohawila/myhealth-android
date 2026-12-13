package com.myhealth.app.data.worker

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class MorningBriefingSchedulerTest {

    @Test
    fun `computeInitialDelayMinutes schedules same day when target is ahead`() {
        val now = LocalDateTime.of(2026, 12, 13, 6, 0)
        assertEquals(90L, MorningBriefingScheduler.computeInitialDelayMinutes(now, 7, 30))
    }

    @Test
    fun `computeInitialDelayMinutes schedules next day when target already passed`() {
        val now = LocalDateTime.of(2026, 12, 13, 8, 0)
        assertEquals(1410L, MorningBriefingScheduler.computeInitialDelayMinutes(now, 7, 30))
    }

    @Test
    fun `computeInitialDelayMinutes schedules next day when at exact target time`() {
        val now = LocalDateTime.of(2026, 12, 13, 7, 30)
        assertEquals(1440L, MorningBriefingScheduler.computeInitialDelayMinutes(now, 7, 30))
    }
}
