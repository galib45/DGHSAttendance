package com.galib.dghsattendance.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ClockTimeTest {

    @Test
    fun toMinutes_readsTwelveHourTimes() {
        assertEquals(9 * 60 + 2, ClockTime.toMinutes("09:02 am"))
        assertEquals(17 * 60 + 10, ClockTime.toMinutes("05:10 pm"))
        assertEquals(0, ClockTime.toMinutes("12:00 am"))          // midnight
        assertEquals(12 * 60, ClockTime.toMinutes("12:00 pm"))    // noon
        assertEquals(13 * 60 + 14, ClockTime.toMinutes("01:14:05 pm")) // with seconds
    }

    @Test
    fun toMinutes_readsTwentyFourHourAndUppercaseTimes() {
        assertEquals(13 * 60 + 5, ClockTime.toMinutes("13:05"))
        assertEquals(9 * 60, ClockTime.toMinutes("9:00 AM"))
    }

    @Test
    fun toMinutes_rejectsNonTimes() {
        assertNull(ClockTime.toMinutes(""))
        assertNull(ClockTime.toMinutes("H M"))
        assertNull(ClockTime.toMinutes("13:00 pm"))
        assertNull(ClockTime.toMinutes("09:75 am"))
    }

    @Test
    fun durationMinutes_sameDay() {
        assertEquals(8 * 60 + 8, ClockTime.durationMinutes("09:02 am", "05:10 pm"))
    }

    @Test
    fun durationMinutes_crossingMidnightWraps() {
        // Check-in 10 pm, check-out 6 am the next day: 8 hours.
        assertEquals(8 * 60, ClockTime.durationMinutes("10:00 pm", "06:00 am"))
    }

    @Test
    fun durationMinutes_missingPunchGivesNull() {
        assertNull(ClockTime.durationMinutes("09:02 am", ""))
        assertNull(ClockTime.durationMinutes("", "05:10 pm"))
    }

    @Test
    fun formatDuration_hoursAndMinutes() {
        assertEquals("8h 08m", ClockTime.formatDuration(8 * 60 + 8))
        assertEquals("26m", ClockTime.formatDuration(26))
        assertEquals("0m", ClockTime.formatDuration(0))
    }

    @Test
    fun formatClock_twelveHourDisplay() {
        assertEquals("9:02 AM", ClockTime.formatClock(9 * 60 + 2))
        assertEquals("12:00 PM", ClockTime.formatClock(12 * 60))
        assertEquals("12:30 AM", ClockTime.formatClock(30))
        assertEquals("5:10 PM", ClockTime.formatClock(17 * 60 + 10))
    }
}
