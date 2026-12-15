package dev.bellville.hymnbook.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.bellville.hymnbook.core.catalogue.CatalogueSession
import dev.bellville.hymnbook.core.model.SongRef
import dev.bellville.hymnbook.core.settings.SettingsStore
import dev.bellville.hymnbook.core.songs.HymnSearch
import dev.bellville.hymnbook.core.songs.SmartSearch
import dev.bellville.hymnbook.core.songs.SongListStore
import dev.bellville.hymnbook.core.songs.snippetAround
import dev.bellville.hymnbook.core.songs.verseShortName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

enum class SearchMode { Number, Text }

data class SearchRow(
    val ref: SongRef,
    val snippet: String? = null,
    val verseName: String? = null,
    val highlight: String? = null,
    val matchedTitle: Boolean = false,
    val approximate: Boolean = false,
)

data class SearchResults(
    val query: String,
    val mode: SearchMode,
    val rows: List<SearchRow> = emptyList(),
)

private data class SearchRequest(val query: String, val mode: SearchMode)

/**
 * The Songs tab's state: the number/text query and the rows it matches. The matching runs off the main
 * thread (a full-text search over a few hundred hymns and their verses) and re-runs when the query,
 * the installed bundles, the settings or the song list change.
 */
class SearchViewModel(
    private val catalogue: CatalogueSession,
    settingsStore: SettingsStore,
    songList: SongListStore,
) : ViewModel() {

    var query: String by mutableStateOf("")
        private set
    var mode: SearchMode by mutableStateOf(SearchMode.Number)
        private set

    private val request = MutableStateFlow(SearchRequest("", SearchMode.Number))

    val results: StateFlow<SearchResults> =
        combine(request, catalogue.state, settingsStore.settings, songList.state) { req, cat, settings, _ ->
            val selected = settings?.selectedBundles.orEmpty().toSet()
            when (req.mode) {
                SearchMode.Number -> {
                    val number = req.query.toIntOrNull()
                    val rows = if (number == null || number <= 0) emptyList()
                    else HymnSearch.byNumber(cat.installed, number, selected).map { SearchRow(it) }
                    SearchResults(req.query, req.mode, rows)
                }
                SearchMode.Text -> {
                    val rows = SmartSearch.search(
                        bundles = cat.installed,
                        query = req.query,
                        searchInTitles = settings?.searchInTitles ?: true,
                        searchInVerses = settings?.searchInVerses ?: true,
                        selected = selected,
                    ).map { match ->
                        val verse = match.matchedVerse
                        SearchRow(
                            ref = match.ref,
                            snippet = verse?.let { snippetAround(it.content, req.query, matchTokens = SmartSearch.tokens(req.query)) },
                            verseName = verse?.let { verseShortName(it.name) },
                            highlight = req.query.trim().takeIf { it.isNotEmpty() },
                            matchedTitle = match.titleMatch || match.alternativeTitleMatch,
                            approximate = match.approximate,
                        )
                    }
                    SearchResults(req.query, req.mode, rows)
                }
            }
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchResults("", SearchMode.Number))

    fun applyQuery(value: String) {
        query = value
        request.value = SearchRequest(value, mode)
    }

    fun chooseMode(value: SearchMode) {
        if (mode == value) return
        mode = value
        request.value = SearchRequest(query, mode)
    }

    /** Keypad digit: numbers have at most four digits. */
    fun press(digit: Char) {
        if (mode == SearchMode.Number) {
            if (query.length < 4) applyQuery(query + digit)
        } else {
            applyQuery(query + digit)
        }
    }

    fun backspace() {
        if (query.isNotEmpty()) applyQuery(query.dropLast(1))
    }

    fun clear() = applyQuery("")
}
