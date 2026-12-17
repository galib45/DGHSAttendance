package com.galib.dghsattendance.data

/** Figures worked out from a staff member's rows in an individual report. */
data class IndividualInsights(
    val days: Int,
    val absent: Int,
    val onTime: Int,
    val late: Int,
    /** Days with a check-in but no check-out recorded. */
    val missingCheckOut: Int,
    /** Average of morning check-ins (before 12:00 pm). */
    val averageCheckIn: String?,
    /** Average hours per day, over every day that has both punches. */
    val averageDailyHours: String?,
    /** Sum of hours over every day that has both punches. */
    val totalHours: String?
)

/** Figures worked out from the staff rows of a facility's daily report. */
data class FacilityInsights(
    val staff: Int,
    val present: Int,
    val absent: Int,
    val leave: Int,
    /** Present staff as a share of all staff on the list, 0–100. */
    val attendanceRate: Float,
    val onTime: Int,
    val late: Int,
    val faceVerified: Int,
    val missingCheckOut: Int,
    /** Average of morning check-ins (before 12:00 pm) among present staff. */
    val averageCheckIn: String?,
    /** Most common designations, largest first. */
    val topDesignations: List<Pair<String, Int>>
)

/** Morning check-ins run from 4:00 am up to noon. */
private const val MORNING_START = 4 * 60
private const val NOON = 12 * 60

/** Morning check-in in minutes after midnight, or null if the value isn't a morning time. */
private fun morningCheckIn(text: String): Int? =
    ClockTime.toMinutes(text)?.takeIf { it in MORNING_START until NOON }

private fun mean(values: List<Int>): Int = (values.sum().toDouble() / values.size).toInt()

fun IndividualReport.insights(): IndividualInsights {
    val rows = details
    val checkIns = rows.mapNotNull { morningCheckIn(it.inTime) }
    val durations = rows.mapNotNull { ClockTime.durationMinutes(it.inTime, it.outTime) }

    return IndividualInsights(
        days = rows.size,
        absent = rows.count { it.type.equals("Absent", ignoreCase = true) },
        onTime = rows.count { it.status.equals("On Time", ignoreCase = true) },
        late = rows.count { it.status.equals("Late", ignoreCase = true) },
        missingCheckOut = rows.count { it.inTime.isNotBlank() && it.outTime.isBlank() },
        averageCheckIn = checkIns.takeIf { it.isNotEmpty() }?.let { ClockTime.formatClock(mean(it)) },
        averageDailyHours = durations.takeIf { it.isNotEmpty() }?.let { ClockTime.formatDuration(mean(it)) },
        totalHours = durations.takeIf { it.isNotEmpty() }?.let { ClockTime.formatDuration(it.sum()) }
    )
}

fun FacilityReport.insights(): FacilityInsights {
    val rows = details
    val present = rows.filter { it.type.equals("Present", ignoreCase = true) }
    val checkIns = present.mapNotNull { morningCheckIn(it.inTime) }
    val staff = rows.size

    return FacilityInsights(
        staff = staff,
        present = present.size,
        absent = rows.count { it.type.equals("Absent", ignoreCase = true) },
        leave = rows.count { it.type.equals("Leave", ignoreCase = true) },
        attendanceRate = if (staff == 0) 0f else present.size * 100f / staff,
        onTime = present.count { it.status.equals("On Time", ignoreCase = true) },
        late = present.count { it.status.equals("Late", ignoreCase = true) },
        faceVerified = rows.count { it.biometricType.equals("FACE", ignoreCase = true) },
        missingCheckOut = present.count { it.outTime.isBlank() },
        averageCheckIn = checkIns.takeIf { it.isNotEmpty() }?.let { ClockTime.formatClock(mean(it)) },
        topDesignations = rows
            .map { it.designation.trim() }
            .filter { it.isNotEmpty() }
            .groupingBy { it.lowercase() }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(5)
            .map { entry ->
                // Show the spelling from the first row that uses this designation.
                val display = rows.first { it.designation.trim().equals(entry.key, ignoreCase = true) }
                    .designation.trim()
                display to entry.value
            }
    )
}
