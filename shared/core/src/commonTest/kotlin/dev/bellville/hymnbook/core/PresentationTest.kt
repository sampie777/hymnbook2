package dev.bellville.hymnbook.core

import dev.bellville.hymnbook.core.songs.clampVerseIndex
import dev.bellville.hymnbook.core.songs.nextVerseIndex
import dev.bellville.hymnbook.core.songs.previousVerseIndex
import kotlin.test.Test
import kotlin.test.assertEquals

class PresentationTest {
    @Test
    fun `next and previous stay inside the verses`() {
        assertEquals(1, nextVerseIndex(0, 4))
        assertEquals(3, nextVerseIndex(3, 4))
        assertEquals(0, nextVerseIndex(0, 1))
        assertEquals(0, previousVerseIndex(0, 4))
        assertEquals(2, previousVerseIndex(3, 4))
    }

    @Test
    fun `an empty hymn never leaves index zero`() {
        assertEquals(0, nextVerseIndex(0, 0))
        assertEquals(0, previousVerseIndex(0, 0))
        assertEquals(0, clampVerseIndex(5, 0))
        assertEquals(3, clampVerseIndex(9, 4))
        assertEquals(0, clampVerseIndex(-3, 4))
    }
}
