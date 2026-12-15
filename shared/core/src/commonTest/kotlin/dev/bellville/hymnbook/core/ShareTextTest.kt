package dev.bellville.hymnbook.core

import dev.bellville.hymnbook.core.share.shareableText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ShareTextTest {
    @Test
    fun `a hymn is formatted with its number, verses and bundle credit`() {
        val song = Fixtures.bundleA.songs[0] // #1 Lofsy die Heer, two verses
        val text = shareableText("Klein Boek A", song, song.verses)
        assertEquals(
            """
            #1 · Lofsy die Heer

            Verse 1
            Halleluja lof sy die Heer

            Verse 2
            Aanbid die Vader gee Hom eer

            — Klein Boek A, via Hymnbook
            """.trimIndent(),
            text,
        )
    }

    @Test
    fun `a single chosen verse is shared without its label and a song without a number has no hash`() {
        val song = Fixtures.bundleA.songs[1].copy(number = null)
        val text = shareableText("Klein Boek A", song, song.verses)
        assertTrue(text.startsWith("Psalm 12\n\nHelp Heer"), text)
        assertTrue(text.endsWith("— Klein Boek A, via Hymnbook"), text)
    }
}
