package com.galib.dghsattendance.data

import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.TextNode

/** Thrown when a page doesn't contain the report layout we expect. */
class ReportParseException(message: String) : Exception(message)

/**
 * Reads the attendance HTML. Every lookup is by label or header name, and a missing item is
 * treated as "no value" rather than an error, so a small change on the site can't crash the app.
 * A page with no report table at all is an error, because the screen has nothing to show.
 */
object ReportParser {
    private const val NO_TABLE_MESSAGE =
        "The report could not be read. The attendance site may have changed."

    private fun String.parseFirstIntOrNull() : Int? {
        return Regex("\\d+").find(this)?.value?.toIntOrNull()
    }

    /** Value of the <b> that follows a "Label :" text node, e.g. "Designation : <b>X</b>". */
    private fun Element.valueAfterLabel(label: String) : String? {
        return select("b").firstOrNull { b ->
            (b.previousSibling() as? TextNode)?.text()?.contains(label, ignoreCase = true) == true
        }?.text()
    }

    /** Maps lowercase header labels (from the first row with <th>) to their cell index. */
    private fun Element.columnIndex() : Map<String, Int> {
        val header = select("tr").firstOrNull { it.select("th").isNotEmpty() }
            ?: return emptyMap()
        return header.select("th")
            .mapIndexed { i, th -> th.text().trim().lowercase() to i }
            .toMap()
    }

    private fun Element.cellText(columns: Map<String, Int>, label: String) : String {
        val index = columns[label] ?: return ""
        return select("td").getOrNull(index)?.text().orEmpty()
    }

    /** Text of the paragraph at [index], or empty if the page has fewer paragraphs. */
    private fun List<Element>.textAt(index: Int): String = getOrNull(index)?.text().orEmpty()

    private fun parseIndividualReportSummary(table: Element) : IndividualReportSummary {
        val name = table.valueAfterLabel("Name").orEmpty()
        val hrisId = table.valueAfterLabel("HRIS ID").orEmpty()
        val designation = table.valueAfterLabel("Designation").orEmpty()
        val totalDays = table.valueAfterLabel("Total Days")?.toIntOrNull() ?: 0
        val dateRange = table.select("p")
            .firstOrNull { it.text().startsWith("Report Date") }
            ?.text()?.substringAfter(":")?.trim().orEmpty()

        val images = table.select("h3 > div img")
        val biometricImage = images.getOrNull(0)?.attr("src").orEmpty()
        val hrmImageUrl = images.getOrNull(1)?.attr("src").orEmpty()

        val paragraphs = table.select("td > div > p")
        val present = paragraphs.textAt(0).parseFirstIntOrNull() ?: 0
        val leave = paragraphs.textAt(1).parseFirstIntOrNull() ?: 0
        val weekend = paragraphs.textAt(2).parseFirstIntOrNull() ?: 0
        val holiday = paragraphs.textAt(3).parseFirstIntOrNull() ?: 0
        val absent = paragraphs.textAt(4).parseFirstIntOrNull() ?: 0

        val percentage = table.select("td > div > div")
            .firstOrNull()?.text()?.trimEnd('%')?.toFloatOrNull()
            ?: 0f

        val mobile = table.valueAfterLabel("Mobile").orEmpty().trim()
        val printedAt = table.select("p")
            .firstOrNull { it.text().startsWith("Print Date") }
            ?.text()?.substringAfter(":")?.trim().orEmpty()

        return IndividualReportSummary(
            name,
            hrisId,
            designation,
            biometricImage,
            hrmImageUrl,
            dateRange,
            totalDays,
            present,
            leave,
            weekend,
            holiday,
            absent,
            percentage,
            mobile = mobile,
            printedAt = printedAt
        )
    }

    private fun parseIndividualReportDetails(table: Element) : List<IndividualReportEntry> {
        val details = mutableListOf<IndividualReportEntry>()
        val columns = table.columnIndex()
        val rows = table.select("tbody > tr")
        for (row in rows) {
            if (row.select("td").isEmpty()) continue
            val date = row.cellText(columns, "work date")
            val facilityName = row.cellText(columns, "facility")
            val inTime = row.cellText(columns, "in time")
            val outTime = row.cellText(columns, "out time")
            // The site sends the literal "H M" when it has no duration. Work it out from the punches instead.
            val rawDuration = row.cellText(columns, "hour:min")
            val duration = if (rawDuration.any(Char::isDigit)) {
                rawDuration
            } else {
                ClockTime.durationMinutes(inTime, outTime)?.let(ClockTime::formatDuration).orEmpty()
            }
            val type = row.cellText(columns, "type")
            val status = row.cellText(columns, "status")

            details.add(IndividualReportEntry(
                date, facilityName, inTime, outTime, duration, type, status
            ))
        }
        return details
    }

    /** @throws ReportParseException if the page has no report table. */
    fun parseIndividualReport(html: String) : IndividualReport {
        val document = Jsoup.parse(html)
        val tables = document.select("div#ptable3 table")
        val summaryTable = tables.firstOrNull() ?: throw ReportParseException(NO_TABLE_MESSAGE)
        val detailsTable = tables.lastOrNull() ?: throw ReportParseException(NO_TABLE_MESSAGE)
        val summary = parseIndividualReportSummary(summaryTable)
        val details = parseIndividualReportDetails(detailsTable)

        return IndividualReport(summary, details)
    }

    /** @throws ReportParseException if the page has no report table. */
    fun parseFacilityReport(html: String) : FacilityReport {
        val document = Jsoup.parse(html)
        val tables = document.select("div#ptable3 table")
        val summaryTable = tables.firstOrNull() ?: throw ReportParseException(NO_TABLE_MESSAGE)
        val detailsTable = tables.lastOrNull() ?: throw ReportParseException(NO_TABLE_MESSAGE)
        var summary = parseFacilityReportSummary(summaryTable)
        val result = parseFacilityReportDetails(detailsTable)
        val (present, absent, leave) = result.second
        summary = summary.copy(
            present = present.toString(),
            absent = absent.toString(),
            leave = leave.toString(),
        )

        return FacilityReport(summary, result.first)
    }

    private val LOCATION_REGEX = Regex(
        """Division\s*:\s*(.*?)\s*\|\s*District\s*:\s*(.*?)\s*\|\s*Upazila\s*:\s*(.*)"""
    )
    // Server output looks like "Organization : Name, , 10002208," (extra commas), so skip any commas before the code.
    private val FACILITY_REGEX = Regex("""Organization\s*:\s*(.*?)\s*,[\s,]*(\d+)""")
    private val STATS_REGEX = Regex(
        """Total\s*Staff\s*:\s*(\d+)\s*\|\s*Present\s*:\s*(\d+)\s*\|\s*Leave\s*:\s*(\d+)\s*\|\s*Absent\s*:\s*(\d+)"""
    )

    private fun parseFacilityReportSummary(table: Element) : FacilityReportSummary {
        val paragraphs = table.select("td > h3 > p")
        val locationText = paragraphs.textAt(1)
        val (division, district, upazila) = LOCATION_REGEX
            .find(locationText)
            ?.destructured
            ?.let { (d1, d2, d3) ->
                Triple(d1.trim(), d2.trim(), d3.trim())
            } ?: Triple("N/A", "N/A", "N/A")

        val facilityText = paragraphs.textAt(2)
        val (name, code) = FACILITY_REGEX
            .find(facilityText)
            ?.destructured
            ?.let { (d1, d2) ->
                Pair(d1.trim(), d2.trim())
            } ?: Pair("N/A", "N/A")

        val reportDate = paragraphs.textAt(3).substringAfter(" : ", "").trim()
        val statsText = paragraphs.textAt(5)
        val (totalStaffs, present, leave, absent) = STATS_REGEX
            .find(statsText)
            ?.destructured
            ?.let { (d1, d2, d3, d4) ->
                listOf(d1.trim(), d2.trim(), d3.trim(), d4.trim())
            } ?: List(4) { "N/A" }

        val printedAt = paragraphs.firstOrNull { it.text().startsWith("Print Date") }
            ?.text()?.substringAfter(":")?.trim().orEmpty()

        return FacilityReportSummary(
            name,
            code,
            division,
            district,
            upazila,
            reportDate,
            totalStaffs,
            present,
            leave,
            absent,
            printedAt = printedAt
        )
    }

    private fun parseFacilityReportDetails(table: Element)
    : Pair<List<FacilityReportEntry>, Triple<Int, Int, Int>> {
        val details = mutableListOf<FacilityReportEntry>()
        val rows = table.select("tbody > tr")
        var present = 0
        var absent = 0
        var leave = 0
        val columns = table.columnIndex()
        for (row in rows) {
            if (row.select("td").isEmpty()) continue
            val hrisId = row.cellText(columns, "hris id")
            val name = row.cellText(columns, "name of staff")
            val designation = row.cellText(columns, "designation")
            val inTime = row.cellText(columns, "in time")
            val outTime = row.cellText(columns, "out time")
            // The facility report has no duration column, so work it out from the punches.
            val duration = ClockTime.durationMinutes(inTime, outTime)?.let(ClockTime::formatDuration).orEmpty()
            val type = row.cellText(columns, "type")
            val status = row.cellText(columns, "status")
            val biometricType = row.cellText(columns, "b.type")
            val mobile = row.cellText(columns, "mobile")

            when(type.lowercase()) {
                "present" -> present++
                "absent" -> absent++
                "leave" -> leave++
            }

            details.add(FacilityReportEntry(
                name, hrisId, designation, inTime, outTime, duration, type, status,
                biometricType = biometricType,
                mobile = mobile
            ))
        }
        return Pair(details, Triple(present, absent, leave))
    }
}
