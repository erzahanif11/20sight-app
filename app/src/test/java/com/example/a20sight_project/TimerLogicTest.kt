package com.example.a20sight_project

import com.example.a20sight_project.service.TimerMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerLogicTest {

    @Test
    fun formatMmSs_formatsStandardAndLongDurations() {
        assertEquals("20:00", TimerMath.formatMmSs(20 * 60))
        assertEquals("00:05", TimerMath.formatMmSs(5))
        assertEquals("00:00", TimerMath.formatMmSs(-3))
        assertEquals("1:05:09", TimerMath.formatMmSs(3909))
    }

    @Test
    fun formatDurationLabel_handlesMinutesAndSeconds() {
        assertEquals("20 mnt", TimerMath.formatDurationLabel(20 * 60))
        assertEquals("10 dtk", TimerMath.formatDurationLabel(10))
        assertEquals("1 mnt 30 dtk", TimerMath.formatDurationLabel(90))
    }

    @Test
    fun shouldResetAfterScreenOff_respectsThresholdAndToggle() {
        assertFalse(TimerMath.shouldResetAfterScreenOff(19_999L, 20, resetEnabled = true))
        assertTrue(TimerMath.shouldResetAfterScreenOff(20_000L, 20, resetEnabled = true))
        assertTrue(TimerMath.shouldResetAfterScreenOff(45_000L, 20, resetEnabled = true))
        assertFalse(TimerMath.shouldResetAfterScreenOff(60_000L, 20, resetEnabled = false))
    }

    @Test
    fun remainingAfterElapsed_clampsAtZero() {
        assertEquals(15, TimerMath.remainingAfterElapsed(20, 5_500L))
        assertEquals(0, TimerMath.remainingAfterElapsed(10, 12_000L))
        assertEquals(0, TimerMath.remainingAfterElapsed(5, 5_000L))
    }
}
