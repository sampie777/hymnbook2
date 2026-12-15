package dev.bellville.hymnbook.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.bellville.hymnbook.core.catalogue.CatalogueEvent
import dev.bellville.hymnbook.core.catalogue.CatalogueSession
import dev.bellville.hymnbook.core.catalogue.CatalogueState
import dev.bellville.hymnbook.core.history.HistoryEvent
import dev.bellville.hymnbook.core.history.HistoryStore
import dev.bellville.hymnbook.core.history.HistoryState
import dev.bellville.hymnbook.core.model.SongRef
import dev.bellville.hymnbook.core.settings.AppSettings
import dev.bellville.hymnbook.core.pitch.PITCH_NOTES
import dev.bellville.hymnbook.core.pitch.TonePlayer
import dev.bellville.hymnbook.core.pitch.pitchNoteIndex
import dev.bellville.hymnbook.core.pitch.semitonesFromA4
import dev.bellville.hymnbook.core.settings.SettingsStore
import dev.bellville.hymnbook.core.share.TextSharer
import dev.bellville.hymnbook.core.songs.SongListEntry
import dev.bellville.hymnbook.core.songs.SongListEvent
import dev.bellville.hymnbook.core.songs.SongListStore
import dev.bellville.hymnbook.core.songs.SongListState
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * The root view model: owns the navigation stack, the settings and the catalogue/list/history stores'
 * state, and is the one place actions that touch several stores run (e.g. removing a bundle also
 * prunes the list and the history).
 */
class AppViewModel(
    private val settingsStore: SettingsStore,
    private val catalogue: CatalogueSession,
    private val songList: SongListStore,
    private val history: HistoryStore,
    private val sharer: TextSharer,
    private val tonePlayer: TonePlayer,
) : ViewModel() {

    val settings: StateFlow<AppSettings?> = settingsStore.settings
    val catalogueState: StateFlow<CatalogueState> = catalogue.state
    val songListState: StateFlow<SongListState> = songList.state
    val historyState: StateFlow<HistoryState> = history.state

    var route: Route by mutableStateOf(Route.Tabs(Tab.Songs))
        private set
    private val backStack = mutableListOf<Route>()

    init {
        viewModelScope.launch {
            settingsStore.load()
            songList.load()
            history.load()
            catalogue.start()
        }
    }

    fun navigate(to: Route) {
        if (to == route) return
        backStack += route
        route = to
    }

    /** Pops one page off the stack; false at a tab, so the system back button can leave the app. */
    fun back(): Boolean {
        val previous = backStack.removeLastOrNull() ?: return false
        route = previous
        return true
    }

    fun switchTab(tab: Tab) {
        backStack.clear()
        route = Route.Tabs(tab)
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { settingsStore.update(transform) }
    }

    /** Grows or shrinks the verse text, clamped to what still fits a phone. */
    fun nudgeSongScale(delta: Float) {
        viewModelScope.launch {
            settingsStore.update { it.copy(songScale = (it.songScale + delta).coerceIn(0.7f, 2.2f)) }
        }
    }

    fun refreshCatalogue() {
        viewModelScope.launch { catalogue.refresh() }
    }

    fun installBundle(uuid: String) {
        viewModelScope.launch { catalogue.install(uuid) }
    }

    fun updateBundle(uuid: String) {
        viewModelScope.launch { catalogue.update(uuid) }
    }

    fun removeBundle(uuid: String) {
        viewModelScope.launch {
            catalogue.remove(uuid)
            songList.dispatch(SongListEvent.BundleRemoved(uuid))
            history.dispatch(HistoryEvent.BundleRemoved(uuid))
        }
    }

    /** Sounds the reference note [noteIndex] in [PITCH_NOTES] for the singer to start from. */
    fun playPitch(noteIndex: Int) {
        tonePlayer.playPitch(semitonesFromA4(noteIndex.coerceIn(0, PITCH_NOTES.lastIndex)))
    }

    /** Picks a starting note, saves it, and plays it once. */
    fun setAndPlayPitch(noteIndex: Int) {
        val index = noteIndex.coerceIn(0, PITCH_NOTES.lastIndex)
        updateSettings { it.copy(pitchNote = PITCH_NOTES[index]) }
        playPitch(index)
    }

    fun stopPitch() {
        tonePlayer.stop()
    }

    /** Hands [text] to the platform's share sheet. */
    fun share(subject: String, text: String) {
        sharer.share(subject, text)
    }

    fun dismissError() {
        catalogue.dispatch(CatalogueEvent.ErrorDismissed)
    }

    fun addToList(ref: SongRef) {
        viewModelScope.launch { songList.dispatch(SongListEvent.Added(SongListEntry(ref.bundle.uuid, ref.song.uuid))) }
    }

    fun removeFromList(ref: SongRef) {
        viewModelScope.launch { songList.dispatch(SongListEvent.Removed(SongListEntry(ref.bundle.uuid, ref.song.uuid))) }
    }

    fun moveListItem(index: Int, delta: Int) {
        viewModelScope.launch { songList.dispatch(SongListEvent.Moved(index, delta)) }
    }

    /** Removes one saved entry, used when the hymn behind it is no longer installed. */
    fun removeListItem(entry: SongListEntry) {
        viewModelScope.launch { songList.dispatch(SongListEvent.Removed(entry)) }
    }

    fun clearList() {
        viewModelScope.launch { songList.dispatch(SongListEvent.Cleared) }
    }

    fun clearHistory() {
        viewModelScope.launch { history.dispatch(HistoryEvent.Cleared) }
    }
}
