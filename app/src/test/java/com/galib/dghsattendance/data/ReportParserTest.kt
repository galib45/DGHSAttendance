package com.galib.dghsattendance.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Parser tests use synthetic HTML that follows the structure the attendance site currently
 * serves. Names and IDs are made up. If the site's layout changes, update these fixtures from a
 * real page (with personal data removed) and check that the parser still reads the right fields.
 */
class ReportParserTest {

    // ---------- Individual report ----------

    private fun individualHtml(
        detailHeaders: List<String> = listOf(
            "SL", "Work Date", "Facility", "In Time", "Out Time", "Hour:Min", "Type", "Status"
        ),
        detailRows: List<List<String>> = listOf(
            listOf("1", "01-Dec-26", "Sample Upazila Health Complex", "09:02 am", "05:10 pm", "H M", "Present", "On Time"),
            listOf("2", "02-Dec-26", "Sample Upazila Health Complex", "09:45 am", "11:59 pm", "H M", "Present", "Late"),
        )
    ): String {
        val headerCells = detailHeaders.joinToString("") { "<th>$it</th>" }
        val rows = detailRows.joinToString("") { cells ->
            "<tr>" + cells.joinToString("") { "<td>$it</td>" } + "</tr>"
        }
        return """
            <html><body>
            <div id="ptable3">
              <table>
                <tbody>
                  <tr>
                    <td colspan="6">
                      <h3>
                        <p>Employee Attendance Report</p>
                        <div><img src="data:image/jpeg;base64,AAAA"/><div>Biometric</div></div>
                        <div><img src="https://hrm.example.test/photo.jpg"/><div>HRM</div></div>
                        <p>Name : <b>TEST STAFF</b>| HRIS ID : <b>100001</b></p>
                        <p>Mobile : <b>01000000000</b></p>
                        <p>Designation : <b>Sample Officer</b></p>
                        <p>Total Days : <b>10</b></p>
                        <p>Report Date : <b>01/12/2026</b> to <b>10/12/2026</b></p>
                        <p>Print Date : December 10,2026 10:00 pm</p>
                      </h3>
                    </td>
                    <td>
                      <div>
                        <p><b>Present:</b> 8</p>
                        <p><b>Leave:</b> 1</p>
                        <p><b>Weekend:</b> 0</p>
                        <p><b>Holiday:</b> 0</p>
                        <p><b>Absent:</b> 1</p>
                        <div>80.00%</div>
                      </div>
                    </td>
                  </tr>
                </tbody>
              </table>
              <table>
                <thead><tr>$headerCells</tr></thead>
                <tbody>$rows</tbody>
              </table>
            </div>
            </body></html>
        """.trimIndent()
    }

    @Test
    fun individualSummary_readsLabelledFieldsEvenWithPhoneRow() {
        val summary = ReportParser.parseIndividualReport(individualHtml()).summary
        assertNotNull(summary)
        summary!!
        assertEquals("TEST STAFF", summary.name)
        assertEquals("100001", summary.hrisId)
        assertEquals("Sample Officer", summary.designation)
        assertEquals(10, summary.totalDays)
        assertEquals("01/12/2026 to 10/12/2026", summary.dateRange)
        assertEquals(8, summary.present)
        assertEquals(1, summary.leave)
        assertEquals(1, summary.absent)
        assertEquals(80f, summary.percentage, 0.001f)
        assertEquals("https://hrm.example.test/photo.jpg", summary.hrmImageUrl)
        assertEquals("01000000000", summary.mobile)
        assertEquals("December 10,2026 10:00 pm", summary.printedAt)
    }

    @Test
    fun individualDetails_readsRowsByHeaderName() {
        val details = ReportParser.parseIndividualReport(individualHtml()).details
        assertEquals(2, details.size)
        assertEquals(
            IndividualReportEntry(
                date = "01-Dec-26",
                facilityName = "Sample Upazila Health Complex",
                inTime = "09:02 am",
                outTime = "05:10 pm",
                duration = "8h 08m",
                type = "Present",
                status = "On Time"
            ),
            details[0]
        )
        assertEquals("Late", details[1].status)
    }

    @Test
    fun individualDetails_survivesAnExtraColumnBeforeType() {
        // If the site adds a column, the header lookup should still find the right cells.
        val html = individualHtml(
            detailHeaders = listOf(
                "SL", "Work Date", "Facility", "Remarks", "In Time", "Out Time", "Hour:Min", "Type", "Status"
            ),
            detailRows = listOf(
                listOf("1", "01-Dec-26", "Sample Upazila Health Complex", "none", "09:02 am", "05:10 pm", "H M", "Present", "On Time")
            )
        )
        val entry = ReportParser.parseIndividualReport(html).details.single()
        assertEquals("09:02 am", entry.inTime)
        assertEquals("05:10 pm", entry.outTime)
        assertEquals("Present", entry.type)
        assertEquals("On Time", entry.status)
    }

    @Test
    fun individualReport_withoutTables_throwsParseException() {
        // A page without the report table is shown as "could not be read", not as an empty report.
        org.junit.Assert.assertThrows(ReportParseException::class.java) {
            ReportParser.parseIndividualReport("<html><body>Session expired</body></html>")
        }
    }

    // ---------- Facility report ----------

    private fun facilityHtml(
        detailHeaders: List<String> = listOf(
            "SL", "HRIS ID", "Name of Staff", "Mobile", "Designation", "In Time", "Out Time", "Type", "Status", "B.Type"
        ),
        detailRows: List<List<String>> = listOf(
            listOf("1", "900001", "Sample Staff A", "01000000001", "Cleaner", "08:00:00 am", "", "Present", "Late", "FACE"),
            listOf("2", "900002", "Sample Staff B", "01000000002", "Sub Asstt. Officer", "09:15:00 am", "04:30:00 pm", "Absent", "", "FACE"),
            listOf("3", "900003", "Sample Staff C", "01000000003", "Nurse", "08:30:00 am", "", "Leave", "", "FACE"),
        )
    ): String {
        val headerCells = detailHeaders.joinToString("") { "<th>$it</th>" }
        val rows = detailRows.joinToString("") { cells ->
            "<tr>" + cells.joinToString("") { "<td>$it</td>" } + "</tr>"
        }
        return """
            <html><body>
            <div id="ptable3">
              <table>
                <tbody>
                  <tr>
                    <td>
                      <h3>
                        <p>Daily Attendance Report</p>
                        <p>Division : Sample Division | District : Sample District | Upazila : Sample Upazila</p>
                        <p>Organization : Sample Health Complex, , 10000001,</p>
                        <p>Report Date : 10-Dec-2026</p>
                        <p>Print Date : December 10,2026 10:00 pm</p>
                        <p>Total Staff : 3 | Present: 0 | Leave :1 | Absent :1</p>
                      </h3>
                    </td>
                  </tr>
                </tbody>
              </table>
              <table>
                <thead><tr>$headerCells</tr></thead>
                <tbody>$rows</tbody>
              </table>
            </div>
            </body></html>
        """.trimIndent()
    }

    @Test
    fun facilitySummary_readsLocationAndCodeWithoutTrailingComma() {
        val summary = ReportParser.parseFacilityReport(facilityHtml()).summary
        assertNotNull(summary)
        summary!!
        assertEquals("Sample Health Complex", summary.name)
        assertEquals("10000001", summary.code)
        assertEquals("Sample Division", summary.division)
        assertEquals("Sample District", summary.district)
        assertEquals("Sample Upazila", summary.upazila)
        assertEquals("10-Dec-2026", summary.reportDate)
        assertEquals("3", summary.totalStaffs)
    }

    @Test
    fun facilityDetails_readsRowsByHeaderNameAndRecountsStatuses() {
        val report = ReportParser.parseFacilityReport(facilityHtml())
        assertEquals(3, report.details.size)

        val first = report.details[0]
        assertEquals("900001", first.hrisId)
        assertEquals("Sample Staff A", first.name)
        assertEquals("Cleaner", first.designation)
        assertEquals("08:00:00 am", first.inTime)
        assertEquals("", first.outTime)
        assertEquals("Present", first.type)
        assertEquals("Late", first.status)

        // Counts come from the rows, not the site's header line.
        val summary = report.summary!!
        assertEquals("1", summary.present)
        assertEquals("1", summary.absent)
        assertEquals("1", summary.leave)
    }

    @Test
    fun facilityDetails_duration_isWorkedOutFromPunches() {
        val report = ReportParser.parseFacilityReport(facilityHtml())
        // 08:00:00 am with no check-out, 09:15:00 am to 04:30:00 pm, 08:30:00 am with no check-out.
        assertEquals(listOf("", "7h 15m", ""), report.details.map { it.duration })
    }

    @Test
    fun facilityDetails_survivesColumnsBeingReordered() {
        val html = facilityHtml(
            detailHeaders = listOf("SL", "Name of Staff", "HRIS ID", "Designation", "Type", "In Time", "Out Time", "Status"),
            detailRows = listOf(
                listOf("1", "Sample Staff A", "900001", "Cleaner", "Present", "08:00:00 am", "", "Late")
            )
        )
        val entry = ReportParser.parseFacilityReport(html).details.single()
        assertEquals("900001", entry.hrisId)
        assertEquals("Sample Staff A", entry.name)
        assertEquals("Present", entry.type)
        assertEquals("08:00:00 am", entry.inTime)
    }

    @Test
    fun facilityReport_withNoStaffRows_hasZeroCounts() {
        val html = facilityHtml(detailRows = emptyList())
        val report = ReportParser.parseFacilityReport(html)
        assertTrue(report.details.isEmpty())
        val summary = requireNotNull(report.summary)
        assertEquals("0", summary.present)
        assertEquals("0", summary.absent)
        assertEquals("0", summary.leave)
    }

    // ---------- Login redirect detection ----------

    @Test
    fun isLoginRedirect_matchesLoginPageOnAnyHost() {
        assertTrue(ApiResult.Redirect("http://103.247.238.92/biometric/login").isLoginRedirect())
        assertTrue(ApiResult.Redirect("http://103.247.238.92/biometric/login/").isLoginRedirect())
        assertTrue(ApiResult.Redirect("https://attendance.dghs.gov.bd/biometric/login").isLoginRedirect())
    }

    @Test
    fun isLoginRedirect_ignoresOtherPagesAndResponses() {
        assertFalse(ApiResult.Redirect("http://103.247.238.92/biometric/home").isLoginRedirect())
        assertFalse(ApiResult.Redirect("not a url").isLoginRedirect())
        assertFalse(ApiResult.Success("<html/>").isLoginRedirect())
    }
}
