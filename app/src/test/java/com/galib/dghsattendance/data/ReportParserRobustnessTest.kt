package com.galib.dghsattendance.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/** The parsers must never crash on a page that differs from the expected layout. */
class ReportParserRobustnessTest {

    @Test
    fun individual_pageWithoutReportTable_throwsParseException() {
        assertThrows(ReportParseException::class.java) {
            ReportParser.parseIndividualReport("<html><body><p>Session error</p></body></html>")
        }
    }

    @Test
    fun facility_pageWithoutReportTable_throwsParseException() {
        assertThrows(ReportParseException::class.java) {
            ReportParser.parseFacilityReport("")
        }
    }

    @Test
    fun individual_tableWithMissingImagesAndParagraphs_doesNotCrash() {
        val html = """
            <html><body><div id="ptable3"><table>
              <tbody><tr><td><h3><p>Name : <b>X</b></p></h3></td></tr></tbody>
            </table></div></body></html>
        """.trimIndent()
        val report = ReportParser.parseIndividualReport(html)
        assertEquals("X", report.summary?.name)
        assertEquals("", report.summary?.biometricImage)
        assertEquals(0, report.summary?.present)
    }

    @Test
    fun facility_tableWithMissingParagraphs_doesNotCrash() {
        val html = """
            <html><body><div id="ptable3"><table>
              <tbody><tr><td><h3><p>Only one line</p></h3></td></tr></tbody>
            </table></div></body></html>
        """.trimIndent()
        val report = ReportParser.parseFacilityReport(html)
        assertEquals("N/A", report.summary?.division)
        assertEquals("N/A", report.summary?.totalStaffs)
        assertEquals("", report.summary?.reportDate)
    }
}
