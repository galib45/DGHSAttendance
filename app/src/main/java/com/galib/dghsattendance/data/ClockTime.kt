package com.galib.dghsattendance.data

/**
 * Reads the site's clock values ("09:02 am", "01:49:14 pm", "13:05") and works out durations.
 * All values are minutes after midnight.
 */
object ClockTime {
    private val CLOCK = Regex("""^(\d{1,2}):(\d{2})(?::\d{2})?\s*([AaPp][Mm])?$""")
    private const val MINUTES_PER_DAY = 24 * 60

    /** Minutes after midnight, or null if the text isn't a clock value. */
    fun toMinutes(text: String): Int? {
        val match = CLOCK.find(text.trim()) ?: return null
        var hour = match.groupValues[1].toInt()
        val minute = match.groupValues[2].toInt()
        val suffix = match.groupValues[3].lowercase()
        if (minute > 59) return null
        if (suffix.isNotEmpty()) {
            if (hour !in 1..12) return null
            hour = hour % 12 + if (suffix == "pm") 12 else 0
        } else if (hour > 23) {
            return null
        }
        return hour * 60 + minute
    }

    /**
     * Time between a check-in and a check-out. A check-out earlier than the check-in is treated as
     * a shift that crosses midnight. Returns null if either value is missing or unreadable.
     */
    fun durationMinutes(inTime: String, outTime: String): Int? {
        val start = toMinutes(inTime) ?: return null
        val end = toMinutes(outTime) ?: return null
        return if (end >= start) end - start else end + MINUTES_PER_DAY - start
    }

    /** "8h 26m", or "26m" when under an hour. */
    fun formatDuration(minutes: Int): String {
        val hours = minutes / 60
        val mins = minutes % 60
        return if (hours == 0) "${mins}m" else "${hours}h ${mins.toString().padStart(2, '0')}m"
    }

    /** "9:05 AM" style, for averages. */
    fun formatClock(minutes: Int): String {
        val hour24 = (minutes / 60) % 24
        val minute = minutes % 60
        val suffix = if (hour24 < 12) "AM" else "PM"
        val hour12 = if (hour24 % 12 == 0) 12 else hour24 % 12
        return "$hour12:${minute.toString().padStart(2, '0')} $suffix"
    }
}
