package dev.bellville.hymnbook.core.share

import dev.bellville.hymnbook.core.model.Song
import dev.bellville.hymnbook.core.model.Verse

/** Sends text to another app (the Android share sheet). A platform seam; tests and the JVM get [NoTextSharer]. */
interface TextSharer {
    fun share(subject: String, text: String)
}

class NoTextSharer : TextSharer {
    override fun share(subject: String, text: String) = Unit
}

/**
 * A hymn as plain text, ready for a message, an email or the clipboard: number and title, each verse
 * with its label, and a line naming the bundle it came from.
 */
fun shareableText(bundleName: String, song: Song, verses: List<Verse>): String = buildString {
    song.number?.let { append("#").append(it).append(" · ") }
    append(song.name)
    append("\n\n")
    verses.forEach { verse ->
        if (verses.size > 1 && verse.name.isNotBlank()) {
            append(verse.name)
            append('\n')
        }
        append(verse.content.trim())
        append("\n\n")
    }
    val body = toString().trimEnd()
    clear()
    append(body)
    append("\n\n— ")
    append(bundleName)
    append(", via Hymnbook")
}
