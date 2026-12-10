package com.galib.dghsattendance.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReportInsightsTest {

    private fun entry(
        inTime: String, outTime: String, status: String, type: String = "Present"
    ) = IndividualReportEntry(
        date = "01-Dec-26", facilityName = "Sample", inTime = inTime, outTime = outTime,
        duration = "H M", type = type, status = status
    )

    @Test
    fun individualInsights_countsStatusesAndMissingCheckOuts() {
        val report = IndividualReport(
            summary = null,
            details = listOf(
                entry("09:02 am", "05:10 pm", "On Time"),
                entry("09:45 am", "", "Late"),
                entry("09:30 am", "06:00 pm", "Late"),
            )
        )
        val insights = report.insights()
        assertEquals(3, insights.days)
        assertEquals(1, insights.onTime)
        assertEquals(2, insights.late)
        assertEquals(1, insights.missingCheckOut)
    }

    @Test
    fun individualInsights_hoursUseEveryDayThatHasBothPunches() {
        val report = IndividualReport(
            summary = null,
            details = listOf(
                entry("09:00 am", "05:00 pm", "On Time"),   // 8h
                entry("10:00 am", "06:00 pm", "Late"),      // 8h
                entry("09:00 am", "", "On Time"),           // no check-out: no hours for this day
            )
        )
        val insights = report.insights()
        assertEquals("8h 00m", insights.averageDailyHours)
        assertEquals("16h 00m", insights.totalHours)
    }

    @Test
    fun individualInsights_lateNightCheckOutCountsInHours() {
        // No punching errors exist on the site, so a 11:59 pm check-out is a real punch and counts.
        val report = IndividualReport(
            summary = null,
            details = listOf(
                entry("09:02 am", "11:59 pm", "Late"),   // 14h 57m
                entry("09:00 am", "05:00 pm", "On Time"), // 8h
            )
        )
        val insights = report.insights()
        assertEquals("22h 57m", insights.totalHours)
        assertEquals("11h 28m", insights.averageDailyHours)
    }

    @Test
    fun individualInsights_averageCheckInUsesMorningPunchesOnly() {
        val report = IndividualReport(
            summary = null,
            details = listOf(
                entry("09:00 am", "05:00 pm", "On Time"),
                entry("10:00 am", "06:00 pm", "Late"),
                entry("02:30 pm", "09:00 pm", "Late"),     // afternoon punch: left out of the check-in average
            )
        )
        assertEquals("9:30 AM", report.insights().averageCheckIn)
    }

    @Test
    fun individualInsights_morningWindowStartsAtFourAm() {
        val report = IndividualReport(
            summary = null,
            details = listOf(
                entry("12:01 am", "05:00 pm", "On Time"),  // before 4 am: not a morning check-in
                entry("03:59 am", "05:00 pm", "On Time"),  // before 4 am: not a morning check-in
                entry("04:00 am", "05:00 pm", "On Time"),  // 4:00 am counts
                entry("08:00 am", "05:00 pm", "On Time"),
            )
        )
        // (4:00 + 8:00) / 2 = 6:00 AM
        assertEquals("6:00 AM", report.insights().averageCheckIn)
    }

    @Test
    fun individualInsights_noMorningPunchesGivesNoAverageCheckIn() {
        val report = IndividualReport(
            summary = null,
            details = listOf(entry("02:30 pm", "09:00 pm", "Late"))
        )
        assertNull(report.insights().averageCheckIn)
    }

    @Test
    fun individualInsights_emptyReportHasNoAverages() {
        val insights = IndividualReport(summary = null, details = emptyList()).insights()
        assertEquals(0, insights.days)
        assertNull(insights.averageCheckIn)
        assertNull(insights.averageDailyHours)
        assertNull(insights.totalHours)
    }

    private fun staff(
        designation: String, inTime: String, outTime: String, type: String, status: String, bio: String = "FACE"
    ) = FacilityReportEntry(
        name = "Sample", hrisId = "1", designation = designation, inTime = inTime, outTime = outTime,
        duration = "", type = type, status = status, biometricType = bio
    )

    @Test
    fun facilityInsights_countsTypesAndRate() {
        val report = FacilityReport(
            summary = null,
            details = listOf(
                staff("Nurse", "08:30 am", "04:30 pm", "Present", "On Time"),
                staff("Nurse", "09:30 am", "", "Present", "Late"),
                staff("Cleaner", "", "", "Absent", "", bio = ""),
                staff("Cleaner", "", "", "Leave", "Maternity Leave", bio = ""),
            )
        )
        val insights = report.insights()
        assertEquals(4, insights.staff)
        assertEquals(2, insights.present)
        assertEquals(1, insights.absent)
        assertEquals(1, insights.leave)
        assertEquals(50f, insights.attendanceRate, 0.001f)
        assertEquals(1, insights.onTime)
        assertEquals(1, insights.late)
        assertEquals(2, insights.faceVerified)
        assertEquals(1, insights.missingCheckOut)
        assertEquals("9:00 AM", insights.averageCheckIn)
    }

    @Test
    fun facilityInsights_topDesignationsLargestFirst() {
        val report = FacilityReport(
            summary = null,
            details = listOf(
                staff("Sr. Staff Nurse", "", "", "Present", "On Time"),
                staff("Sr. Staff Nurse", "", "", "Present", "On Time"),
                staff("Cleaner", "", "", "Present", "On Time"),
            )
        )
        assertEquals(listOf("Sr. Staff Nurse" to 2, "Cleaner" to 1), report.insights().topDesignations)
    }

    @Test
    fun facilityInsights_emptyReportHasZeroRate() {
        val insights = FacilityReport(summary = null, details = emptyList()).insights()
        assertEquals(0f, insights.attendanceRate, 0.001f)
        assertNull(insights.averageCheckIn)
    }
}
