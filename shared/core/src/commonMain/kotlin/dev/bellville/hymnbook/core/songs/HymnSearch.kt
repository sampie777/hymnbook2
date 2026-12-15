package dev.bellville.hymnbook.core.songs

import dev.bellville.hymnbook.core.model.Song
import dev.bellville.hymnbook.core.model.SongBundle
import dev.bellville.hymnbook.core.model.SongMetadata
import dev.bellville.hymnbook.core.model.SongRef
import dev.bellville.hymnbook.core.model.Verse

/**
 * Pure search over installed bundles: no I/O, no coroutines, no clock. Same scoring as the React Native
 * app: an exact title title-match is worth 2, an alternative title 1.9, and each matching verse 1 point.
 */
data class SongMatch(
    val ref: SongRef,
    val score: Double,
    val titleMatch: Boolean,
    val alternativeTitleMatch: Boolean,
    val verseMatch: Boolean,
    val matchedVerse: Verse? = null,
    /** True when the match came from the spelling-tolerant pass rather than the exact one. */
    val approximate: Boolean = false,
)

object HymnSearch {
    const val TITLE_POINTS = 2.0
    const val ALTERNATIVE_TITLE_POINTS = 1.9
    const val VERSE_POINTS = 1.0
    const val MAX_RESULTS = 200

    /** Songs whose number equals [number], across the selected bundles (empty selection = all). */
    fun byNumber(
        bundles: Collection<SongBundle>,
        number: Int,
        selected: Set<String> = emptySet(),
    ): List<SongRef> =
        bundles.filter { selected.isEmpty() || it.uuid in selected }
            .flatMap { bundle -> bundle.songs.filter { it.number == number }.map { SongRef(bundle, it) } }
            .sortedWith(compareBy({ it.bundle.name.lowercase() }, { it.song.name.lowercase() }))
            .take(MAX_RESULTS)

    /** Case-insensitive substring search over titles, alternative titles and verse text. */
    fun text(
        bundles: Collection<SongBundle>,
        query: String,
        searchInTitles: Boolean = true,
        searchInVerses: Boolean = true,
        selected: Set<String> = emptySet(),
    ): List<SongMatch> {
        val needle = query.trim().lowercase()
        if (needle.isEmpty()) return emptyList()
        val out = mutableListOf<SongMatch>()
        for (bundle in bundles) {
            if (selected.isNotEmpty() && bundle.uuid !in selected) continue
            for (song in bundle.songs) {
                var score = 0.0
                var titleMatch = false
                var alternativeTitleMatch = false
                val matchingVerses = mutableListOf<Verse>()
                if (searchInTitles) {
                    if (song.name.lowercase().contains(needle)) {
                        score += TITLE_POINTS
                        titleMatch = true
                    } else if (song.metadataValues(SongMetadata.ALTERNATIVE_TITLE).any { it.lowercase().contains(needle) }) {
                        score += ALTERNATIVE_TITLE_POINTS
                        alternativeTitleMatch = true
                    }
                }
                if (searchInVerses) {
                    song.verses.filterTo(matchingVerses) { it.content.lowercase().contains(needle) }
                    if (matchingVerses.isNotEmpty()) score += VERSE_POINTS * matchingVerses.size
                }
                if (score > 0) {
                    out += SongMatch(
                        ref = SongRef(bundle, song),
                        score = score,
                        titleMatch = titleMatch,
                        alternativeTitleMatch = alternativeTitleMatch,
                        verseMatch = matchingVerses.isNotEmpty(),
                        matchedVerse = matchingVerses.firstOrNull(),
                    )
                }
            }
        }
        return out
            .sortedWith(
                compareByDescending<SongMatch> { it.score }
                    .thenBy { it.ref.song.number ?: Int.MAX_VALUE }
                    .thenBy { it.ref.song.name.lowercase() },
            )
            .take(MAX_RESULTS)
    }

    /** Looks a saved (bundleUuid, songUuid) pair up in the installed bundles. */
    fun find(bundles: Collection<SongBundle>, bundleUuid: String, songUuid: String): SongRef? {
        val bundle = bundles.firstOrNull { it.uuid == bundleUuid } ?: return null
        val song = bundle.songs.firstOrNull { it.uuid == songUuid } ?: return null
        return SongRef(bundle, song)
    }

    /** Every song of the selected bundles, ordered by number then title (used for the "all songs" list). */
    fun all(bundles: Collection<SongBundle>, selected: Set<String> = emptySet()): List<SongRef> =
        bundles.filter { selected.isEmpty() || it.uuid in selected }
            .flatMap { bundle -> bundle.songs.map { SongRef(bundle, it) } }
            .sortedWith(
                compareBy(
                    { it.bundle.name.lowercase() },
                    { it.bundle.uuid },
                    { it.song.number ?: Int.MAX_VALUE },
                    { it.song.name.lowercase() },
                    { it.song.uuid },
                ),
            )
}

/** The song's display label: "12 · Psalm 12" style, or the title alone when it has no number. */
fun Song.displayTitle(): String = number?.let { "$it · $name" } ?: name
