package dev.bellville.hymnbook.core

import dev.bellville.hymnbook.core.model.SongBundle
import dev.bellville.hymnbook.core.songs.DailyHymn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DailyHymnTest {
    private val bundles = listOf(Fixtures.bundleA, Fixtures.bundleB)

    @Test
    fun `the same day always picks the same hymn, whatever order the bundles arrive in`() {
        val day = 20_000L * 86_400_000L + 3_600_000L
        val first = assertNotNull(DailyHymn.pick(bundles, day))
        val reordered = assertNotNull(DailyHymn.pick(bundles.reversed(), day))
        assertEquals(first.key, reordered.key)
        assertEquals(first.key, DailyHymn.pick(bundles, day + 86_400_000L - 3_600_000L - 1L)?.key)
    }

    @Test
    fun `the pick moves on as the days pass`() {
        val start = 20_000L * 86_400_000L
        val picks = (0 until 30).map { DailyHymn.pick(bundles, start + it * 86_400_000L)?.key }.toSet()
        // Three hymns to choose from: a month of days must visit more than one of them.
        assertTrue(picks.size >= 2, "picks: $picks")
    }

    @Test
    fun `no bundles means no hymn of the day`() {
        assertNull(DailyHymn.pick(emptyList(), 1_000L))
    }

    @Test
    fun `a bundle without songs yields nothing`() {
        assertNull(DailyHymn.pick(listOf(SongBundle(uuid = "empty", name = "Leeg")), 1_000L))
    }
}
