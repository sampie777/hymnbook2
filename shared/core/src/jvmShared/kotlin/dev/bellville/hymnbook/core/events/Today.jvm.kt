package dev.bellville.hymnbook.core.events

import java.util.Calendar

actual fun todayCivilDate(): CivilDate {
    val calendar = Calendar.getInstance()
    return CivilDate(
        year = calendar.get(Calendar.YEAR),
        month = calendar.get(Calendar.MONTH) + 1,
        day = calendar.get(Calendar.DAY_OF_MONTH),
    )
}
