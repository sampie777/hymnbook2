package dev.bellville.hymnbook.core.songs

/** A one-line excerpt of [content] around the first [query] match, with ellipses where trimmed. */
fun snippetAround(content: String, query: String, radius: Int = 56): String {
    val flat = content.replace('\n', ' ').replace(Regex("\\s+"), " ").trim()
    val q = query.trim()
    if (q.isEmpty()) return flat.take(radius * 2)
    val at = flat.indexOf(q, ignoreCase = true)
    if (at < 0) return flat.take(radius * 2)
    val start = (at - radius).coerceAtLeast(0)
    val end = (at + q.length + radius).coerceAtMost(flat.length)
    return buildString {
        if (start > 0) append('…')
        append(flat, start, end)
        if (end < flat.length) append('…')
    }
}
