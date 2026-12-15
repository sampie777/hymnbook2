package dev.bellville.hymnbook.core

import dev.bellville.hymnbook.core.events.CivilDate
import dev.bellville.hymnbook.core.events.EventsEvent
import dev.bellville.hymnbook.core.events.EventsState
import dev.bellville.hymnbook.core.events.ServiceEvent
import dev.bellville.hymnbook.core.events.daysFromCivil
import dev.bellville.hymnbook.core.events.daysInMonth
import dev.bellville.hymnbook.core.events.formatDate
import dev.bellville.hymnbook.core.events.formatLongDate
import dev.bellville.hymnbook.core.events.monthGrid
import dev.bellville.hymnbook.core.events.monthName
import dev.bellville.hymnbook.core.events.newEventId
import dev.bellville.hymnbook.core.events.normalizeTime
import dev.bellville.hymnbook.core.events.reduce
import dev.bellville.hymnbook.core.events.relativeDateLabel
import dev.bellville.hymnbook.core.events.serviceListText
import dev.bellville.hymnbook.core.events.sortEvents
import dev.bellville.hymnbook.core.events.weekdayShort
import dev.bellville.hymnbook.core.songs.SongListEntry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CivilDateTest {
    @Test
    fun `days since epoch round trip every day of two years`() {
        var date = CivilDate(2025, 1, 1)
        val start = date.toDays()
        var checked = 0
        while (date.year < 2027) {
            assertEquals(date, CivilDate.fromDays(date.toDays()), date.toIso())
            date = date.plusDays(1)
            checked++
        }
        assertEquals(730, checked) // 2025 and 2026 are both non-leap years
        assertEquals(start + 1, CivilDate(2025, 1, 2).toDays())
        assertEquals(0L, CivilDate(1970, 1, 1).toDays())
        assertEquals(-1L, CivilDate(1969, 12, 31).toDays())
        assertEquals(1L, daysFromCivil(1970, 1, 2))
    }

    @Test
    fun `weekdays of known dates are right`() {
        assertEquals(3, CivilDate(1970, 1, 1).weekdayIndex()) // Thursday
        assertEquals(6, CivilDate(2026, 12, 20).weekdayIndex()) // Sunday
        assertEquals("Sun", weekdayShort(CivilDate(2026, 12, 20).weekdayIndex()))
        assertEquals(0, CivilDate(2026, 12, 21).weekdayIndex()) // Monday
        assertEquals("Sunday 20 December 2026", formatLongDate(CivilDate(2026, 12, 20)))
        assertEquals("Sun 20 Dec 2026", formatDate(CivilDate(2026, 12, 20)))
    }

    @Test
    fun `month lengths include leap years`() {
        assertEquals(28, daysInMonth(2026, 2))
        assertEquals(29, daysInMonth(2024, 2))
        assertEquals(31, daysInMonth(2026, 12))
        assertEquals(30, daysInMonth(2026, 11))
    }

    @Test
    fun `month grid starts on Monday and pads to whole weeks`() {
        // December 2026 starts on a Tuesday: one blank before the 1st.
        val december = monthGrid(2026, 12)
        assertEquals(listOf<Int?>(null, 1, 2, 3, 4, 5, 6), december.take(7))
        assertEquals(31, december.filterNotNull().last())
        assertEquals(0, december.size % 7)
        // February 2024 (leap, starts Thursday) has 29 days and five rows.
        val february = monthGrid(2024, 2)
        assertEquals(listOf<Int?>(null, null, null, 1, 2, 3, 4), february.take(7))
        assertEquals(29, february.filterNotNull().max())
    }

    @Test
    fun `relative labels and iso parsing`() {
        val today = CivilDate(2026, 12, 20)
        assertEquals("Today", relativeDateLabel(today, today))
        assertEquals("Tomorrow", relativeDateLabel(today.plusDays(1), today))
        assertEquals("Yesterday", relativeDateLabel(today.plusDays(-1), today))
        assertEquals("Fri 25 Dec 2026", relativeDateLabel(CivilDate(2026, 12, 25), today))

        assertEquals(CivilDate(2026, 12, 20), CivilDate.parse("2026-12-20"))
        assertEquals("2026-12-20", CivilDate(2026, 12, 20).toIso())
        assertNull(CivilDate.parse("2026-02-30"))
        assertNull(CivilDate.parse("20-12-2026"))
        assertEquals("December", monthName(12))
    }

    @Test
    fun `a typed time is normalised and nonsense is rejected`() {
        assertEquals("09:00", normalizeTime("9:00"))
        assertEquals("09:00", normalizeTime(" 09:00 "))
        assertEquals("09:30", normalizeTime("9.30"))
        assertEquals("09:00", normalizeTime("0900"))
        assertEquals("21:15", normalizeTime("21:15"))
        assertEquals("00:00", normalizeTime("0:00"))
        assertNull(normalizeTime(""))
        assertNull(normalizeTime("25:00"))
        assertNull(normalizeTime("9:61"))
        assertNull(normalizeTime("morning"))
    }
}

class EventsReducerTest {
    private val sunday = "2026-12-20"
    private val morning = ServiceEvent(id = "e1", name = "Sunday morning service", date = sunday, time = "09:00")
    private val evening = ServiceEvent(id = "e2", name = "Sunday evening service", date = sunday, time = "18:30")
    private val carol = ServiceEvent(id = "e3", name = "Carols by candlelight", date = "2026-12-24", time = "19:00")

    @Test
    fun `two services on one day sort by time and the next day comes after both`() {
        val state = EventsState().reduce(EventsEvent.Added(carol)).reduce(EventsEvent.Added(evening)).reduce(EventsEvent.Added(morning))
        assertEquals(listOf("e1", "e2", "e3"), state.events.map { it.id })
    }

    @Test
    fun `untimed events come after timed ones and same-time events sort by name`() {
        val untimed = ServiceEvent(id = "e9", name = "Prayer meeting", date = sunday)
        val alsoMorning = ServiceEvent(id = "e10", name = "Baptism", date = sunday, time = "09:00")
        val state = EventsState().reduce(EventsEvent.Restored(listOf(untimed, morning, alsoMorning, evening)))
        assertEquals(listOf("e10", "e1", "e2", "e9"), state.events.map { it.id })
    }

    @Test
    fun `adding songs is idempotent and order is kept, moving swaps, removing drops one`() {
        val one = SongListEntry("bundle-a", "s-1")
        val two = SongListEntry("bundle-a", "s-12a")
        var state = EventsState().reduce(EventsEvent.Added(morning))
        state = state.reduce(EventsEvent.SongAdded("e1", one))
        state = state.reduce(EventsEvent.SongAdded("e1", two))
        state = state.reduce(EventsEvent.SongAdded("e1", one))
        assertEquals(listOf(one, two), state.byId("e1")!!.songs)

        state = state.reduce(EventsEvent.SongMoved("e1", 1, -1))
        assertEquals(listOf(two, one), state.byId("e1")!!.songs)
        state = state.reduce(EventsEvent.SongMoved("e1", 0, -1)) // out of range: no-op
        assertEquals(listOf(two, one), state.byId("e1")!!.songs)

        state = state.reduce(EventsEvent.SongRemoved("e1", two))
        assertEquals(listOf(one), state.byId("e1")!!.songs)
    }

    @Test
    fun `editing an event reschedules it and removing a bundle prunes every service`() {
        var state = EventsState().reduce(EventsEvent.Added(morning))
        state = state.reduce(EventsEvent.SongAdded("e1", SongListEntry("bundle-a", "s-1")))
        state = state.reduce(EventsEvent.SongAdded("e1", SongListEntry("bundle-b", "s-b1")))

        val moved = state.byId("e1")!!.copy(date = "2026-12-27", time = "10:30")
        state = state.reduce(EventsEvent.Updated(moved))
        assertEquals("2026-12-27", state.byId("e1")!!.date)
        assertEquals("10:30", state.byId("e1")!!.time)

        state = state.reduce(EventsEvent.BundleRemoved("bundle-a"))
        assertEquals(listOf(SongListEntry("bundle-b", "s-b1")), state.byId("e1")!!.songs)

        state = state.reduce(EventsEvent.SongsCleared("e1"))
        assertTrue(state.byId("e1")!!.songs.isEmpty())
        state = state.reduce(EventsEvent.Removed("e1"))
        assertNull(state.byId("e1"))
    }

    @Test
    fun `upcoming and past split on today, with today's services upcoming`() {
        val state = EventsState(sortEvents(listOf(evening, carol, morning)))
        val today = CivilDate(2026, 12, 20)
        assertEquals(listOf("e1", "e2", "e3"), state.upcoming(today).map { it.id })
        assertTrue(state.past(today).isEmpty())
        val after = CivilDate(2026, 12, 21)
        assertEquals(listOf("e3"), state.upcoming(after).map { it.id })
        assertEquals(listOf("e1", "e2"), state.past(after).map { it.id })
        assertEquals("Today · 09:00", morning.whenLabel(today))
        assertEquals("Thu 24 Dec 2026 · 19:00", carol.whenLabel(today))
        assertEquals("Sun 20 Dec 2026", morning.copy(time = null).whenLabel(CivilDate(2026, 12, 1)))
    }

    @Test
    fun `new event ids avoid collisions in the same millisecond`() {
        assertEquals("ev-100", newEventId(100, emptySet()))
        assertEquals("ev-100-2", newEventId(100, setOf("ev-100")))
        assertEquals("ev-100-3", newEventId(100, setOf("ev-100", "ev-100-2")))
    }

    @Test
    fun `the shared service list numbers the hymns and carries the date, time and note`() {
        val event = morning.copy(note = "Led by the youth")
        val text = serviceListText(event, listOf(Fixtures.bundleA.songs[0].let { dev.bellville.hymnbook.core.model.SongRef(Fixtures.bundleA, it) }))
        assertEquals(
            """
            Sunday morning service
            Sunday 20 December 2026 · 09:00

            Led by the youth

            1. #1 · Lofsy die Heer — Klein Boek A

            — Hymnbook
            """.trimIndent(),
            text.trimEnd(),
        )
    }
}
