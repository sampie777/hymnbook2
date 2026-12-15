package dev.bellville.hymnbook.core

import dev.bellville.hymnbook.core.model.BundleSummary
import dev.bellville.hymnbook.core.model.BundleUpdate
import dev.bellville.hymnbook.core.model.Song
import dev.bellville.hymnbook.core.model.SongBundle
import dev.bellville.hymnbook.core.model.Verse
import dev.bellville.hymnbook.core.network.HymnTransport
import dev.bellville.hymnbook.core.network.HymnTransportException
import dev.bellville.hymnbook.core.songs.HymnSearch
import dev.bellville.hymnbook.core.songs.SmartSearch
import dev.bellville.hymnbook.core.songs.SongListEvent
import dev.bellville.hymnbook.core.songs.SongListState
import dev.bellville.hymnbook.core.songs.reduce
import dev.bellville.hymnbook.core.songs.verseShortName
import dev.bellville.hymnbook.core.songs.verseType
import dev.bellville.hymnbook.core.songs.VerseType
import dev.bellville.hymnbook.core.songs.versesLabel
import dev.bellville.hymnbook.core.songs.verseSelectionLabel
import dev.bellville.hymnbook.core.history.HistoryEvent
import dev.bellville.hymnbook.core.history.HistoryState
import dev.bellville.hymnbook.core.history.reduce
import dev.bellville.hymnbook.core.catalogue.CatalogueEvent
import dev.bellville.hymnbook.core.catalogue.CatalogueState
import dev.bellville.hymnbook.core.catalogue.reduce
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Fixtures shared by the core tests. */
object Fixtures {
    fun verse(name: String, content: String, index: Int) = Verse(name, content, "AF", index, "v-$index")

    fun song(
        number: Int,
        name: String,
        verses: List<Verse>,
        metadata: List<dev.bellville.hymnbook.core.model.SongMetadata> = emptyList(),
        uuid: String = "s-$number",
    ) = Song(id = number.toLong(), uuid = uuid, name = name, number = number, language = "AF", verses = verses, metadata = metadata)

    val bundleA = SongBundle(
        uuid = "bundle-a",
        abbreviation = "KA",
        name = "Klein Boek A",
        language = "AF",
        hash = "hash-a1",
        size = 2,
        songs = listOf(
            song(1, "Lofsy die Heer", listOf(verse("Verse 1", "Halleluja lof sy die Heer", 0), verse("Verse 2", "Aanbid die Vader gee Hom eer", 1))),
            song(
                12,
                "Psalm 12",
                listOf(verse("Verse 1", "Help Heer want die getroue mense is min", 0)),
                metadata = listOf(
                    dev.bellville.hymnbook.core.model.SongMetadata(dev.bellville.hymnbook.core.model.SongMetadata.ALTERNATIVE_TITLE, "Red my van die leuen"),
                    dev.bellville.hymnbook.core.model.SongMetadata(dev.bellville.hymnbook.core.model.SongMetadata.AUTHOR, "Totius"),
                ),
                uuid = "s-12a",
            ),
        ),
    )

    val bundleB = SongBundle(
        uuid = "bundle-b",
        abbreviation = "KB",
        name = "Klein Boek B",
        language = "EN",
        hash = "hash-b1",
        size = 1,
        songs = listOf(
            song(1, "Praise the Lord", listOf(verse("Verse 1", "Praise the Lord on high", 0)), uuid = "s-b1"),
        ),
    )

    fun bundleSummary(bundle: SongBundle) = bundle.summary()
}

/** A fake transport: every session test runs without a network, and failures are just a flag. */
class FakeTransport(
    var summaries: List<BundleSummary> = emptyList(),
    var bundles: Map<String, SongBundle> = emptyMap(),
    var failList: Boolean = false,
    var failFetch: Boolean = false,
) : HymnTransport {
    var fetched = mutableListOf<String>()

    override suspend fun listBundles(): List<BundleSummary> {
        if (failList) throw HymnTransportException("offline")
        return summaries
    }

    override suspend fun fetchBundle(uuid: String): SongBundle {
        if (failFetch) throw HymnTransportException("download failed")
        fetched += uuid
        return bundles[uuid] ?: throw HymnTransportException("no bundle $uuid")
    }

    override suspend fun fetchBundleUpdates(): List<BundleUpdate> = emptyList()
}

class HymnSearchTest {
    @Test
    fun `number search finds both bundles and sorts by bundle name`() {
        val hits = HymnSearch.byNumber(listOf(Fixtures.bundleA, Fixtures.bundleB), 1)
        assertEquals(2, hits.size)
        assertEquals(listOf("Klein Boek A", "Klein Boek B"), hits.map { it.bundle.name })
        assertEquals(listOf("Lofsy die Heer", "Praise the Lord"), hits.map { it.song.name })
    }

    @Test
    fun `number search respects the selected bundles`() {
        val hits = HymnSearch.byNumber(listOf(Fixtures.bundleA, Fixtures.bundleB), 1, setOf("bundle-b"))
        assertEquals(listOf("Praise the Lord"), hits.map { it.song.name })
    }

    @Test
    fun `text search scores title above the alternative title above verses`() {
        val bundles = listOf(Fixtures.bundleA, Fixtures.bundleB)
        val titleHit = HymnSearch.text(bundles, "Psalm 12")
        assertEquals(1, titleHit.size)
        assertTrue(titleHit[0].titleMatch)
        assertFalse(titleHit[0].verseMatch)

        val altHit = HymnSearch.text(bundles, "leuen")
        assertEquals(1, altHit.size)
        assertEquals("Psalm 12", altHit[0].ref.song.name)
        assertTrue(altHit[0].alternativeTitleMatch)
        assertEquals(HymnSearch.ALTERNATIVE_TITLE_POINTS, altHit[0].score, 0.0001)
    }

    @Test
    fun `text search sums a point per matching verse`() {
        val hit = HymnSearch.text(listOf(Fixtures.bundleA), "halleluja")
        assertEquals(1, hit.size)
        // One verse contains "halleluja"; title has no hit.
        assertEquals(HymnSearch.VERSE_POINTS, hit[0].score, 0.0001)
        assertTrue(hit[0].verseMatch)
        assertNotNull(hit[0].matchedVerse)
    }

    @Test
    fun `text search can be limited to titles`() {
        val bundles = listOf(Fixtures.bundleA, Fixtures.bundleB)
        val hits = HymnSearch.text(bundles, "halleluja", searchInVerses = false)
        assertTrue(hits.isEmpty())
        val hitsWithVerses = HymnSearch.text(bundles, "halleluja", searchInVerses = true)
        assertEquals(1, hitsWithVerses.size)
    }

    @Test
    fun `text search honours the selected bundles and ignores blank queries`() {
        val bundles = listOf(Fixtures.bundleA, Fixtures.bundleB)
        assertEquals(listOf("Praise the Lord"), HymnSearch.text(bundles, "lord", selected = setOf("bundle-b")).map { it.ref.song.name })
        assertTrue(HymnSearch.text(bundles, "   ").isEmpty())
    }

    @Test
    fun `find resolves a saved pair and returns null when the bundle or song is gone`() {
        val bundles = listOf(Fixtures.bundleA, Fixtures.bundleB)
        assertNotNull(HymnSearch.find(bundles, "bundle-a", "s-12a"))
        assertNull(HymnSearch.find(bundles, "bundle-a", "nope"))
        assertNull(HymnSearch.find(bundles, "nope", "s-12a"))
    }
}

class SmartSearchTest {
    @Test
    fun `normalize folds accents, case and punctuation`() {
        assertEquals("gebede heer", SmartSearch.normalize("Gebéde, Heer!"))
        assertEquals(listOf("lof", "sy", "die", "heer"), SmartSearch.tokens("  Lof  sy   die Heer "))
    }

    @Test
    fun `every word must match, in any order, at a word start`() {
        val bundles = listOf(Fixtures.bundleA, Fixtures.bundleB)
        val hits = SmartSearch.search(bundles, "heer lof")
        // Both words appear in the first title/verse; "Psalm 12" has Heer but not lof.
        assertEquals(1, hits.size)
        assertEquals("Lofsy die Heer", hits[0].ref.song.name)

        // A prefix at a word start matches ("hallel" finds "halleluja"), but not mid-word ("eer" is not "Heer").
        assertEquals(1, SmartSearch.search(bundles, "hallel").size)
        assertTrue(SmartSearch.search(bundles, "eer").none { it.ref.song.name == "Lofsy die Heer" && it.titleMatch })
    }

    @Test
    fun `accent folding finds the plain spelling`() {
        val accented = SongBundle(
            uuid = "b",
            name = "B",
            songs = listOf(Fixtures.song(3, "Gebed", listOf(Fixtures.verse("Verse 1", "Ons kom met ons gebéde Here", 0)), uuid = "s-3")),
        )
        val hits = SmartSearch.search(listOf(accented), "gebede")
        assertEquals(1, hits.size)
        assertEquals("Gebed", hits[0].ref.song.name)
        assertFalse(hits[0].approximate)
    }

    @Test
    fun `exact results win over approximate ones, and spelling slips fall back to fuzzy`() {
        val bundles = listOf(Fixtures.bundleA)
        val exact = SmartSearch.search(bundles, "halleluja")
        assertEquals(1, exact.size)
        assertFalse(exact[0].approximate)
        assertEquals("Lofsy die Heer", exact[0].ref.song.name)

        val fuzzy = SmartSearch.search(bundles, "hallelujah")
        assertEquals(1, fuzzy.size)
        assertTrue(fuzzy[0].approximate)
        assertEquals("Lofsy die Heer", fuzzy[0].ref.song.name)
        assertTrue(fuzzy[0].score < HymnSearch.VERSE_POINTS)
    }

    @Test
    fun `distance honours the cap`() {
        assertEquals(1, SmartSearch.distance("halleluja", "hallelujah", 1))
        assertEquals(0, SmartSearch.distance("amen", "amen", 1))
        assertEquals(3, SmartSearch.distance("kitten", "sitting", 3))
        assertEquals(2, SmartSearch.distance("abc", "xyz", 1)) // cap + 1
    }
}

class VerseLabelTest {
    @Test
    fun `verse types read their names`() {
        assertEquals(VerseType.Verse, verseType("Verse 1"))
        assertEquals(VerseType.Chorus, verseType("Chorus"))
        assertEquals(VerseType.Chorus, verseType("Refrein"))
        assertEquals(VerseType.PreChorus, verseType("Pre-chorus"))
        assertEquals(VerseType.Bridge, verseType("Bridge"))
    }

    @Test
    fun `short names squeeze the label`() {
        assertEquals("3", verseShortName("Verse 3"))
        assertEquals("C", verseShortName("Chorus"))
        assertEquals("PC", verseShortName("Pre-chorus"))
    }

    @Test
    fun `selected verses squeeze runs into ranges`() {
        val verses = (1..6).map { Fixtures.verse("Verse $it", "text", it - 1) }
        assertEquals("1-3, 5", versesLabel(verses.filter { it.name in setOf("Verse 1", "Verse 2", "Verse 3", "Verse 5") }))
        assertEquals("1, 2, 5", versesLabel(verses.filter { it.name in setOf("Verse 1", "Verse 2", "Verse 5") }))
        assertEquals("All verses", verseSelectionLabel(verses, verses))
        assertEquals("1-3, 5", verseSelectionLabel(verses, verses.take(3) + verses[4]))
    }

    @Test
    fun `non numbered verses keep their short names`() {
        val chorus = Fixtures.verse("Chorus", "x", 9)
        val verse = Fixtures.verse("Verse 1", "y", 0)
        // Only the numbered verses go into the squeezed label, as in the original app.
        assertEquals("1", versesLabel(listOf(verse, chorus)))
        assertEquals("C", versesLabel(listOf(chorus)))
    }
}

class SongListReducerTest {
    private val entry1 = dev.bellville.hymnbook.core.songs.SongListEntry("bundle-a", "s-1")
    private val entry2 = dev.bellville.hymnbook.core.songs.SongListEntry("bundle-b", "s-b1")

    @Test
    fun `adding is idempotent and preserves order`() {
        var state = SongListState()
        state = state.reduce(SongListEvent.Added(entry1))
        state = state.reduce(SongListEvent.Added(entry2))
        state = state.reduce(SongListEvent.Added(entry1))
        assertEquals(listOf(entry1, entry2), state.entries)
        assertTrue(state.contains("bundle-a", "s-1"))
        assertEquals(2, state.size)
    }

    @Test
    fun `removing, moving and clearing work`() {
        val start = SongListState(listOf(entry1, entry2, dev.bellville.hymnbook.core.songs.SongListEntry("bundle-a", "s-12a")))
        assertEquals(listOf(entry2, entry1, dev.bellville.hymnbook.core.songs.SongListEntry("bundle-a", "s-12a")), start.reduce(SongListEvent.Moved(1, -1)).entries)
        assertEquals(listOf(entry1, dev.bellville.hymnbook.core.songs.SongListEntry("bundle-a", "s-12a"), entry2), start.reduce(SongListEvent.Moved(1, 1)).entries)
        // Out of range moves are no-ops.
        assertEquals(start, start.reduce(SongListEvent.Moved(0, -1)))
        assertEquals(start, start.reduce(SongListEvent.Moved(2, 1)))
        assertEquals(listOf(entry1, entry2), start.reduce(SongListEvent.Removed(dev.bellville.hymnbook.core.songs.SongListEntry("bundle-a", "s-12a"))).entries)
        assertTrue(start.reduce(SongListEvent.Cleared).entries.isEmpty())
    }

    @Test
    fun `removing a bundle takes its songs off the list`() {
        val start = SongListState(listOf(entry1, entry2))
        assertEquals(listOf(entry2), start.reduce(SongListEvent.BundleRemoved("bundle-a")).entries)
    }
}

class HistoryReducerTest {
    @Test
    fun `viewing moves a song to the front, once`() {
        var state = HistoryState()
        state = state.reduce(HistoryEvent.Viewed("a", "1", 100))
        state = state.reduce(HistoryEvent.Viewed("a", "2", 200))
        state = state.reduce(HistoryEvent.Viewed("a", "1", 300))
        assertEquals(listOf("1", "2"), state.entries.map { it.songUuid })
        assertEquals(300, state.entries.first().at)
    }

    @Test
    fun `history is capped and can be cleared or filtered by bundle`() {
        var state = HistoryState()
        repeat(120) { i -> state = state.reduce(HistoryEvent.Viewed("a", "s$i", i.toLong())) }
        assertEquals(100, state.entries.size)
        assertEquals("s119", state.entries.first().songUuid)

        val two = HistoryState(listOf(dev.bellville.hymnbook.core.history.HistoryEntry("a", "1", 1), dev.bellville.hymnbook.core.history.HistoryEntry("b", "2", 2)))
        assertEquals(listOf("2"), two.reduce(HistoryEvent.BundleRemoved("a")).entries.map { it.songUuid })
        assertTrue(two.reduce(HistoryEvent.Cleared).entries.isEmpty())
    }
}

class CatalogueReducerTest {
    @Test
    fun `a failed sync keeps the installed bundles and reports the error`() {
        val installed = CatalogueState(bundles = mapOf("bundle-a" to Fixtures.bundleA), loading = false)
        val failed = installed.reduce(CatalogueEvent.SyncFailed("offline"))
        assertEquals(setOf("bundle-a"), failed.bundles.keys)
        assertEquals("offline", failed.error)
        assertFalse(failed.syncing)
    }

    @Test
    fun `a failed bundle download clears its busy flag but keeps other work`() {
        val busy = CatalogueState(busy = setOf("x", "y"))
        val failed = busy.reduce(CatalogueEvent.BundleFailed("x", "boom"))
        assertEquals(setOf("y"), failed.busy)
        assertEquals("boom", failed.error)
    }

    @Test
    fun `an installed bundle replaces the old copy and clears busy`() {
        val old = CatalogueState(bundles = mapOf("bundle-a" to Fixtures.bundleA), busy = setOf("bundle-a"))
        val newer = Fixtures.bundleA.copy(hash = "hash-a2")
        val state = old.reduce(CatalogueEvent.BundleInstalled(newer))
        assertEquals("hash-a2", state.bundles.getValue("bundle-a").hash)
        assertTrue(state.busy.isEmpty())
    }

    @Test
    fun `hasUpdate compares the hashes`() {
        val state = CatalogueState(bundles = mapOf("bundle-a" to Fixtures.bundleA))
        assertTrue(state.hasUpdate(Fixtures.bundleSummary(Fixtures.bundleA).copy(hash = "hash-a2")))
        assertFalse(state.hasUpdate(Fixtures.bundleSummary(Fixtures.bundleA)))
        assertFalse(state.hasUpdate(Fixtures.bundleSummary(Fixtures.bundleA).copy(uuid = "unknown")))
    }
}
