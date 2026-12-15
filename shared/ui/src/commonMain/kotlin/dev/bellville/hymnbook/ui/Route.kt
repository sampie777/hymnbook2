package dev.bellville.hymnbook.ui

/** The bottom tabs. */
enum class Tab { Songs, List, More }

/** Where the app is: the tabs, or one page pushed over them. */
sealed interface Route {
    data class Tabs(val tab: Tab = Tab.Songs) : Route
    data class Song(val bundleUuid: String, val songUuid: String, val highlight: String? = null) : Route
    data class Present(val bundleUuid: String, val songUuid: String) : Route
    data object Settings : Route
    data object Bundles : Route
    data object History : Route
    data object About : Route
}

/** The parameter a song's view model is made with. */
data class SongKey(val bundleUuid: String, val songUuid: String, val highlight: String? = null)
