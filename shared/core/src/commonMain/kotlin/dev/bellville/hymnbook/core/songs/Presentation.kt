package dev.bellville.hymnbook.core.songs

/** Stepping through verses for the sing-along screen: clamped, never wraps, safe on an empty list. */
fun nextVerseIndex(current: Int, count: Int): Int = if (count <= 0) 0 else (current + 1).coerceAtMost(count - 1)

fun previousVerseIndex(current: Int, count: Int): Int = (current - 1).coerceAtLeast(0)

fun clampVerseIndex(current: Int, count: Int): Int = if (count <= 0) 0 else current.coerceIn(0, count - 1)
