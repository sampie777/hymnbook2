package dev.bellville.hymnbook.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.bellville.hymnbook.core.catalogue.CatalogueSession
import dev.bellville.hymnbook.core.history.HistoryStore
import dev.bellville.hymnbook.core.model.SongRef
import dev.bellville.hymnbook.core.settings.SettingsStore
import dev.bellville.hymnbook.core.songs.HymnSearch
import dev.bellville.hymnbook.core.songs.SongListEntry
import dev.bellville.hymnbook.core.songs.SongListEvent
import dev.bellville.hymnbook.core.songs.SongListStore
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * One open hymn: its live copy from the catalogue, whether it is on the user's list, which verses are
 * showing, and the reader's text size. Opening it records it in the history.
 */
class SongViewModel(
    private val key: SongKey,
    private val catalogue: CatalogueSession,
    private val settingsStore: SettingsStore,
    private val songList: SongListStore,
    private val history: HistoryStore,
) : ViewModel() {

    val highlight: String? = key.highlight

    val ref: StateFlow<SongRef?> = catalogue.state
        .map { HymnSearch.find(it.installed, key.bundleUuid, key.songUuid) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val inList: StateFlow<Boolean> = songList.state
        .map { it.contains(key.bundleUuid, key.songUuid) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val songScale: StateFlow<Float> = settingsStore.settings
        .map { it?.songScale ?: 1f }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 1f)

    val showVerseNumbers: StateFlow<Boolean> = settingsStore.settings
        .map { it?.showVerseNumbers ?: true }
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    /** Null means every verse; otherwise the uuids of the verses shown. */
    var selectedVerseIds: Set<String>? by mutableStateOf(null)
        private set

    init {
        viewModelScope.launch {
            val opened = ref.filterNotNull().first()
            if (settingsStore.settings.value?.recordHistory != false) history.recordView(opened)
        }
    }

    fun toggleVerse(verseUuid: String, allVerseUuids: List<String>) {
        val current = selectedVerseIds ?: allVerseUuids.toSet()
        val next = if (verseUuid in current) current - verseUuid else current + verseUuid
        if (next.isEmpty()) return
        selectedVerseIds = if (next.size == allVerseUuids.size && current == allVerseUuids.toSet()) null else next
    }

    fun selectAllVerses() {
        selectedVerseIds = null
    }

    fun toggleInList() {
        val ref = ref.value ?: return
        viewModelScope.launch {
            val entry = SongListEntry(key.bundleUuid, key.songUuid)
            if (songList.state.value.contains(key.bundleUuid, key.songUuid)) {
                songList.dispatch(SongListEvent.Removed(entry))
            } else {
                songList.dispatch(SongListEvent.Added(entry))
            }
        }
    }

    fun nudgeScale(delta: Float) {
        viewModelScope.launch {
            settingsStore.update { it.copy(songScale = (it.songScale + delta).coerceIn(0.7f, 2.2f)) }
        }
    }
}
