package dev.bellville.hymnbook.core.songs

import dev.bellville.hymnbook.core.model.Song
import dev.bellville.hymnbook.core.model.SongBundle
import dev.bellville.hymnbook.core.model.SongMetadata
import dev.bellville.hymnbook.core.model.SongRef
import dev.bellville.hymnbook.core.model.Verse

/**
 * Smart search on top of the basic substring search: accented letters fold to their plain form
 * ("gebed" finds "gebéd"), every word in the query must match (AND, not the whole phrase), matches
 * start at a word boundary, and when nothing matches exactly a spelling-tolerant pass finds words
 * one or two edits away ("hallelujah" finds "halleluja").
 */
object SmartSearch {
    private val accents = mapOf(
        'á' to 'a', 'à' to 'a', 'â' to 'a', 'ä' to 'a', 'ã' to 'a', 'å' to 'a', 'ā' to 'a',
        'é' to 'e', 'è' to 'e', 'ê' to 'e', 'ë' to 'e', 'ē' to 'e',
        'í' to 'i', 'ì' to 'i', 'î' to 'i', 'ï' to 'i',
        'ó' to 'o', 'ò' to 'o', 'ô' to 'o', 'ö' to 'o', 'õ' to 'o',
        'ú' to 'u', 'ù' to 'u', 'û' to 'u', 'ü' to 'u',
        'ç' to 'c', 'ñ' to 'n', 'ý' to 'y', 'ÿ' to 'y', 'ß' to 's',
    )

    /** Lower case, accents folded, punctuation turned into single spaces. */
    fun normalize(text: String): String = buildString {
        for (raw in text.lowercase()) {
            val ch = accents[raw] ?: raw
            if (ch.isLetterOrDigit()) append(ch) else append(' ')
        }
    }.replace(Regex("\\s+"), " ").trim()

    fun tokens(query: String): List<String> = normalize(query).split(' ').filter { it.isNotEmpty() }

    /** Whether [token] starts a word in the already-normalized [haystack]. */
    private fun startsWord(haystack: String, token: String): Boolean = (" $haystack").contains(" $token")

    /** Edit distance (insert, delete, substitute) capped at [cap]: returns cap + 1 when beyond. */
    fun distance(a: String, b: String, cap: Int): Int {
        if (kotlin.math.abs(a.length - b.length) > cap) return cap + 1
        var previous = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val current = IntArray(b.length + 1)
            current[0] = i
            var rowMin = current[0]
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                current[j] = minOf(previous[j] + 1, current[j - 1] + 1, previous[j - 1] + cost)
                if (current[j] < rowMin) rowMin = current[j]
            }
            if (rowMin > cap) return cap + 1
            previous = current
        }
        return previous[b.length]
    }

    private fun fuzzyStartsWord(haystack: String, token: String): Boolean {
        val cap = when {
            token.length >= 8 -> 2
            token.length >= 4 -> 1
            else -> return false
        }
        return haystack.split(' ').any { word ->
            word.isNotEmpty() && kotlin.math.abs(word.length - token.length) <= cap && distance(word, token, cap) <= cap
        }
    }

    fun search(
        bundles: Collection<SongBundle>,
        query: String,
        searchInTitles: Boolean = true,
        searchInVerses: Boolean = true,
        selected: Set<String> = emptySet(),
    ): List<SongMatch> {
        val tokens = tokens(query)
        if (tokens.isEmpty()) return emptyList()
        val exact = scan(bundles, tokens, searchInTitles, searchInVerses, selected, fuzzy = false)
        if (exact.isNotEmpty()) return exact
        return scan(bundles, tokens, searchInTitles, searchInVerses, selected, fuzzy = true)
    }

    private fun scan(
        bundles: Collection<SongBundle>,
        tokens: List<String>,
        searchInTitles: Boolean,
        searchInVerses: Boolean,
        selected: Set<String>,
        fuzzy: Boolean,
    ): List<SongMatch> {
        val out = mutableListOf<SongMatch>()
        for (bundle in bundles) {
            if (selected.isNotEmpty() && bundle.uuid !in selected) continue
            for (song in bundle.songs) {
                val match = scoreSong(bundle, song, tokens, searchInTitles, searchInVerses, fuzzy) ?: continue
                out += match
            }
        }
        return out
            .sortedWith(
                compareByDescending<SongMatch> { it.score }
                    .thenBy { it.approximate }
                    .thenBy { it.ref.song.number ?: Int.MAX_VALUE }
                    .thenBy { it.ref.song.name.lowercase() },
            )
            .take(HymnSearch.MAX_RESULTS)
    }

    private fun scoreSong(
        bundle: SongBundle,
        song: Song,
        tokens: List<String>,
        searchInTitles: Boolean,
        searchInVerses: Boolean,
        fuzzy: Boolean,
    ): SongMatch? {
        val title = normalize(song.name)
        val altTitles = song.metadataValues(SongMetadata.ALTERNATIVE_TITLE).map(::normalize)
        val verses = if (searchInVerses) song.verses.map { it to normalize(it.content) } else emptyList()
        val matches: (String, String) -> Boolean = if (fuzzy) ::fuzzyStartsWord else ::startsWord

        var score = 0.0
        var titleMatch = false
        var alternativeTitleMatch = false
        var verseMatch = false
        var firstVerse: Verse? = null

        for (token in tokens) {
            var tokenScore = 0.0
            if (searchInTitles) {
                if (matches(title, token)) {
                    tokenScore = maxOf(tokenScore, HymnSearch.TITLE_POINTS)
                    titleMatch = true
                } else if (altTitles.any { matches(it, token) }) {
                    tokenScore = maxOf(tokenScore, HymnSearch.ALTERNATIVE_TITLE_POINTS)
                    alternativeTitleMatch = true
                }
            }
            if (searchInVerses) {
                val hits = verses.filter { (_, text) -> matches(text, token) }
                if (hits.isNotEmpty()) {
                    tokenScore = maxOf(tokenScore, HymnSearch.VERSE_POINTS * hits.size)
                    verseMatch = true
                    if (firstVerse == null) firstVerse = hits.first().first
                }
            }
            if (tokenScore == 0.0) return null
            score += tokenScore
        }
        return SongMatch(
            ref = SongRef(bundle = bundle, song = song),
            score = if (fuzzy) score * 0.75 else score,
            titleMatch = titleMatch,
            alternativeTitleMatch = alternativeTitleMatch,
            verseMatch = verseMatch,
            matchedVerse = firstVerse,
            approximate = fuzzy,
        )
    }
}
