package dev.bellville.hymnbook.core.songs

import dev.bellville.hymnbook.core.model.Verse

/** What kind of stanza a verse name says it is (verse titles in the wild are numbered or labelled). */
enum class VerseType { Verse, PreChorus, Chorus, Bridge, Intro, End }

private val preChorus = Regex("^(pre[-_ ]?chorus)\\W?", RegexOption.IGNORE_CASE)
private val chorus = Regex("(chorus|refrein|refrain)\\W?", RegexOption.IGNORE_CASE)
private val bridge = Regex("(bridge|tussenspel)\\W?", RegexOption.IGNORE_CASE)
private val intro = Regex("(intro|inleiding|voorzang)\\W?", RegexOption.IGNORE_CASE)
private val end = Regex("(end|slot|outro)\\W?", RegexOption.IGNORE_CASE)

fun verseType(name: String): VerseType = when {
    preChorus.containsMatchIn(name) -> VerseType.PreChorus
    chorus.containsMatchIn(name) -> VerseType.Chorus
    bridge.containsMatchIn(name) -> VerseType.Bridge
    intro.containsMatchIn(name) -> VerseType.Intro
    end.containsMatchIn(name) -> VerseType.End
    else -> VerseType.Verse
}

/** A verse's compact label: "3" for "Verse 3", "C" for "Chorus", "PC" for "Pre-chorus". */
fun verseShortName(name: String): String {
    val trimmed = name.trim()
    val stripped = trimmed
        .replace(Regex("(?i)(verse|vers) *"), "")
        .replace(Regex("(?i)(pre[-_ ]?chorus) *"), "PC")
        .replace(Regex("(?i)(chorus|refrein|refrain) *"), "C")
        .replace(Regex("(?i)(bridge|tussenspel) *"), "B")
        .replace(Regex("(?i)(intro|inleiding|voorzang) *"), "I")
        .replace(Regex("(?i)(end|slot|outro) *"), "E")
        .trim()
    return stripped.ifEmpty { trimmed }
}

/**
 * A label for the chosen verses, squeezing runs: 1, 2, 3, 5 becomes "1-3, 5". Non-numbered verses keep
 * their short name. Port of the React Native app's generateSongTitleVersesString.
 */
fun versesLabel(selected: List<Verse>): String {
    if (selected.isEmpty()) return ""
    val numbers = selected.filter { it.name.contains("verse", ignoreCase = true) }
        .map { it.name.replace(Regex("(?i)verse *"), "").trim() }
    if (numbers.isEmpty()) return selected.joinToString(", ") { verseShortName(it.name) }
    val display = mutableListOf<String>()
    for (name in numbers) {
        val current = name.toIntOrNull()
        if (current == null || display.size < 2) {
            display += name
            continue
        }
        val last = display.last()
        val secondLast = display[display.size - 2]
        val lastNumber = last.toIntOrNull()
        if (lastNumber == null) {
            display += name
            continue
        }
        if (secondLast == "-") {
            if (lastNumber + 1 == current) {
                display.removeAt(display.lastIndex)
                display += name
            } else {
                display += name
            }
            continue
        }
        val secondLastNumber = secondLast.toIntOrNull()
        if (secondLastNumber != null && lastNumber + 1 == current && secondLastNumber + 2 == current) {
            display.removeAt(display.lastIndex)
            display += "-"
            display += name
        } else {
            display += name
        }
    }
    // Same join as the original app: no comma next to the dash ("1-3, 5").
    return display.fold("") { result, item ->
        when {
            item == "-" -> result + item
            result.isEmpty() -> result + item
            result.endsWith("-") -> result + item
            else -> "$result, $item"
        }
    }
}

/** "All verses" or the squeezed label of a chosen subset; used under the song title. */
fun verseSelectionLabel(verses: List<Verse>, selected: List<Verse>): String {
    if (selected.isEmpty() || selected.size == verses.size) return "All verses"
    return versesLabel(selected)
}
