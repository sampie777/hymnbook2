package dev.bellville.hymnbook.core.settings

import kotlinx.serialization.Serializable

enum class ThemeMode { System, Light, Dark }

/** How much bigger or smaller than the system font size the app draws text. */
enum class TextScale(val scale: Float) {
    Small(0.9f),
    Default(1f),
    Large(1.15f),
    Largest(1.3f),
}

/**
 * App-side preferences, kept on the device. New fields need defaults so an older stored blob still reads.
 */
@Serializable
data class AppSettings(
    val theme: ThemeMode = ThemeMode.System,
    /** Dark mode uses true black backgrounds (OLED). */
    val pureBlack: Boolean = false,
    val textScale: TextScale = TextScale.Default,
    /** The verse text size picked on the song screen with its − and + buttons. */
    val songScale: Float = 1f,
    val keepScreenAwake: Boolean = true,
    val searchInTitles: Boolean = true,
    val searchInVerses: Boolean = true,
    /** The Songs tab remembers the last number or text searched when you come back to it. */
    val rememberSearch: Boolean = true,
    /** The bundles the Songs tab searches; empty means every installed bundle. */
    val selectedBundles: List<String> = emptyList(),
    val showVerseNumbers: Boolean = true,
    val recordHistory: Boolean = true,
    /** The last song opened from the song list stays selected there. */
    val showSongListBadge: Boolean = true,
    /** A card on the Songs tab with one hymn picked for the day. */
    val dailyHymn: Boolean = true,
    /** The starting note the pitch pipe plays, one of PITCH_NOTES. */
    val pitchNote: String = "C",
)
