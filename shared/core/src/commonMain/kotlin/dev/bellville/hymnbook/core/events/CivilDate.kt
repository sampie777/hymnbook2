package dev.bellville.hymnbook.core.events

/** A calendar date without a clock or a time zone. Dates are stored and sorted as `yyyy-mm-dd`. */
data class CivilDate(val year: Int, val month: Int, val day: Int) : Comparable<CivilDate> {

    /** Days since 1970-01-01 (negative before it). */
    fun toDays(): Long = daysFromCivil(year, month, day)

    fun toIso(): String = buildString {
        append(year.toString().padStart(4, '0'))
        append('-')
        append(month.toString().padStart(2, '0'))
        append('-')
        append(day.toString().padStart(2, '0'))
    }

    fun plusDays(days: Int): CivilDate = civilFromDays(toDays() + days)

    /** 0 = Monday … 6 = Sunday. 1970-01-01 was a Thursday. */
    fun weekdayIndex(): Int = floorMod(toDays() + 3, 7)

    fun daysInMonth(): Int = daysInMonth(year, month)

    override fun compareTo(other: CivilDate): Int =
        compareValuesBy(this, other, { it.year }, { it.month }, { it.day })

    companion object {
        fun parse(iso: String): CivilDate? {
            val match = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$").matchEntire(iso.trim()) ?: return null
            val (y, m, d) = match.destructured
            val year = y.toInt()
            val month = m.toInt()
            val day = d.toInt()
            if (month !in 1..12) return null
            if (day !in 1..daysInMonth(year, month)) return null
            return CivilDate(year, month, day)
        }

        fun fromDays(days: Long): CivilDate = civilFromDays(days)

        /** The device's local date. */
        fun today(): CivilDate = todayCivilDate()
    }
}

/** The device's local calendar date; an expect/actual because "today" is a time-zone fact. */
expect fun todayCivilDate(): CivilDate

fun isLeapYear(year: Int): Boolean = (year % 4 == 0 && year % 100 != 0) || year % 400 == 0

fun daysInMonth(year: Int, month: Int): Int = when (month) {
    2 -> if (isLeapYear(year)) 29 else 28
    4, 6, 9, 11 -> 30
    else -> 31
}

/** Howard Hinnant's days-from-civil: exact for every proleptic Gregorian date. */
fun daysFromCivil(year: Int, month: Int, day: Int): Long {
    val y = (if (month <= 2) year - 1 else year).toLong()
    val era = (if (y >= 0) y else y - 399) / 400
    val yoe = y - era * 400
    val mp = (month + 9) % 12
    val doy = (153 * mp + 2) / 5 + day - 1
    val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
    return era * 146097 + doe - 719468
}

/** Howard Hinnant's civil-from-days, the exact inverse of [daysFromCivil]. */
fun civilFromDays(days: Long): CivilDate {
    val z = days + 719468
    val era = (if (z >= 0) z else z - 146096) / 146097
    val doe = z - era * 146097
    val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
    val y = yoe + era * 400
    val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
    val mp = (5 * doy + 2) / 153
    val day = (doy - (153 * mp + 2) / 5 + 1).toInt()
    val month = (if (mp < 10) mp + 3 else mp - 9).toInt()
    return CivilDate((if (month <= 2) y + 1 else y).toInt(), month, day)
}

private fun floorMod(value: Long, modulus: Int): Int {
    val m = value % modulus
    return ((if (m < 0) m + modulus else m)).toInt()
}

/** Weeks start on Monday (as in South Africa); nulls pad the first and last week. */
fun monthGrid(year: Int, month: Int): List<Int?> {
    val first = CivilDate(year, month, 1)
    val leading = first.weekdayIndex()
    val length = daysInMonth(year, month)
    val cells = ArrayList<Int?>(42)
    repeat(leading) { cells += null }
    for (day in 1..length) cells += day
    while (cells.size % 7 != 0) cells += null
    return cells
}

private val monthNames = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December",
)

private val weekdayShortNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
private val weekdayNames = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

fun monthName(month: Int): String = monthNames[(month - 1).coerceIn(0, 11)]

fun weekdayShort(index: Int): String = weekdayShortNames[((index % 7) + 7) % 7]

fun weekdayName(index: Int): String = weekdayNames[((index % 7) + 7) % 7]

/** "Sun 20 Dec 2026". */
fun formatDate(date: CivilDate): String =
    "${weekdayShort(date.weekdayIndex())} ${date.day} ${monthName(date.month).take(3)} ${date.year}"

/** "Sunday 20 December 2026". */
fun formatLongDate(date: CivilDate): String =
    "${weekdayName(date.weekdayIndex())} ${date.day} ${monthName(date.month)} ${date.year}"

/** "Today", "Tomorrow", "Yesterday", or the short date. */
fun relativeDateLabel(date: CivilDate, today: CivilDate): String = when (date) {
    today -> "Today"
    today.plusDays(1) -> "Tomorrow"
    today.plusDays(-1) -> "Yesterday"
    else -> formatDate(date)
}

/**
 * Normalises a typed clock time to 24-hour "HH:mm". Accepts "9:00", "09:00", "9.30", "0900" and
 * "21:15"; returns null for anything else (including empty input, which callers treat as "no time").
 */
fun normalizeTime(input: String): String? {
    val text = input.trim()
    if (text.isEmpty()) return null
    val match = Regex("^(\\d{1,2})[:.]?(\\d{2})$").matchEntire(text) ?: return null
    val hour = match.groupValues[1].toInt()
    val minute = match.groupValues[2].toInt()
    if (hour !in 0..23 || minute !in 0..59) return null
    return hour.toString().padStart(2, '0') + ":" + minute.toString().padStart(2, '0')
}
