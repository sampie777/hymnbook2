package dev.bellville.hymnbook.core.songs

/** A one-line excerpt of [content] around the first match of [query] (or of any of [matchTokens]). */
fun snippetAround(content: String, query: String, radius: Int = 56, matchTokens: List<String> = emptyList()): String {
    val flat = content.replace('\n', ' ').replace(Regex("\\s+"), " ").trim()
    val candidates = (listOf(query.trim()) + matchTokens).filter { it.isNotEmpty() }
    if (candidates.isEmpty()) return flat.take(radius * 2)
    var at = -1
    var length = 0
    for (candidate in candidates) {
        val i = flat.indexOf(candidate, ignoreCase = true)
        if (i >= 0) { at = i; length = candidate.length; break }
    }
    if (at < 0) return flat.take(radius * 2)
    val start = (at - radius).coerceAtLeast(0)
    val end = (at + length + radius).coerceAtMost(flat.length)
    return buildString {
        if (start > 0) append('…')
        append(flat, start, end)
        if (end < flat.length) append('…')
    }
}
