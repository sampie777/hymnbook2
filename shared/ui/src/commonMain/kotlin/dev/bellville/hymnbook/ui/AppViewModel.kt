package dev.bellville.hymnbook.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.bellville.hymnbook.core.catalogue.CatalogueEvent
import dev.bellville.hymnbook.core.catalogue.CatalogueSession
import dev.bellville.hymnbook.core.catalogue.CatalogueState
import dev.bellville.hymnbook.core.events.EventsEvent
import dev.bellville.hymnbook.core.events.EventsState
import dev.bellville.hymnbook.core.events.EventsStore
import dev.bellville.hymnbook.core.events.QrBundle
import dev.bellville.hymnbook.core.events.QrDecode
import dev.bellville.hymnbook.core.events.QrService
import dev.bellville.hymnbook.core.events.ServiceEvent
import dev.bellville.hymnbook.core.events.ServiceQr
import dev.bellville.hymnbook.core.events.newEventId
import dev.bellville.hymnbook.core.events.serviceListText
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
import dev.bellville.hymnbook.core.share.IncomingQrBus
import dev.bellville.hymnbook.core.share.TextSharer
import dev.bellville.hymnbook.core.songs.SongListEntry
import dev.bellville.hymnbook.core.songs.SongListEvent
import dev.bellville.hymnbook.core.songs.SongListStore
import dev.bellville.hymnbook.core.songs.SongListState
import dev.bellville.hymnbook.core.util.currentTimeMillis
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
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
    private val events: EventsStore,
    private val incomingQr: IncomingQrBus,
) : ViewModel() {

    val settings: StateFlow<AppSettings?> = settingsStore.settings
    val catalogueState: StateFlow<CatalogueState> = catalogue.state
    val songListState: StateFlow<SongListState> = songList.state
    val historyState: StateFlow<HistoryState> = history.state
    val eventsState: StateFlow<EventsState> = events.state

    /** A QR import result waiting for the user to confirm; null when no dialog is up. */
    var importPrompt by mutableStateOf<ImportPrompt?>(null)
        private set

    var route: Route by mutableStateOf(Route.Tabs(Tab.Songs))
        private set
    private val backStack = mutableListOf<Route>()

    init {
        viewModelScope.launch {
            settingsStore.load()
            songList.load()
            history.load()
            events.load()
            catalogue.start()
        }
        // An image shared to the app is decoded by the host and offered here.
        viewModelScope.launch {
            incomingQr.pending.filterNotNull().collect { incoming ->
                incomingQr.clear(incoming.id)
                if (incoming.text != null) offerQrText(incoming.text) else importPrompt = ImportPrompt.NoQrInImage
            }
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

    /** Swaps the current page for [to] without keeping the old one on the back stack. */
    fun replaceRoute(to: Route) {
        route = to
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
            events.dispatch(EventsEvent.BundleRemoved(uuid))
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

    /** Creates a service and returns its id so the caller can open it straight away. */
    fun createService(name: String, date: String, time: String?, note: String): String {
        val id = newEventId(currentTimeMillis(), events.state.value.events.map { it.id }.toSet())
        val service = ServiceEvent(id = id, name = name.trim(), date = date, time = time, note = note.trim())
        viewModelScope.launch { events.dispatch(EventsEvent.Added(service)) }
        return id
    }

    fun updateService(service: ServiceEvent) {
        viewModelScope.launch { events.dispatch(EventsEvent.Updated(service)) }
    }

    fun removeService(eventId: String) {
        viewModelScope.launch { events.dispatch(EventsEvent.Removed(eventId)) }
    }

    fun addSongToService(eventId: String, ref: SongRef) {
        viewModelScope.launch {
            events.dispatch(EventsEvent.SongAdded(eventId, SongListEntry(ref.bundle.uuid, ref.song.uuid)))
        }
    }

    fun removeSongFromService(eventId: String, entry: SongListEntry) {
        viewModelScope.launch { events.dispatch(EventsEvent.SongRemoved(eventId, entry)) }
    }

    fun moveServiceSong(eventId: String, index: Int, delta: Int) {
        viewModelScope.launch { events.dispatch(EventsEvent.SongMoved(eventId, index, delta)) }
    }

    fun clearServiceSongs(eventId: String) {
        viewModelScope.launch { events.dispatch(EventsEvent.SongsCleared(eventId)) }
    }

    /** Shares a service's ordered hymn list as text. */
    fun shareService(service: ServiceEvent, songs: List<SongRef>) {
        sharer.share(service.name, serviceListText(service, songs))
    }

    /** Offers scanned or decoded QR text: imports a service, or sets a prompt saying why not. */
    fun offerQrText(text: String?) {
        val body = text?.trim().orEmpty()
        if (body.isEmpty()) return
        when (val decoded = ServiceQr.decode(body)) {
            is QrDecode.Ok -> importQrService(decoded.service)
            QrDecode.NotHymnbook -> importPrompt = ImportPrompt.NotAService
            is QrDecode.UnsupportedVersion -> importPrompt = ImportPrompt.Corrupt("version ${decoded.version}")
            is QrDecode.Corrupt -> importPrompt = ImportPrompt.Corrupt(decoded.reason)
        }
    }

    private fun importQrService(service: QrService) {
        val entries = service.songs.map { SongListEntry(it.bundleUuid, it.songUuid) }.distinct()
        val existing = events.state.value.events.firstOrNull {
            it.name == service.name && it.date == service.date && it.time == service.time && it.songs == entries
        }
        if (existing != null) {
            importPrompt = ImportPrompt.Imported(
                eventId = existing.id,
                name = existing.name,
                hymnCount = existing.songs.size,
                alreadyExisted = true,
                missingBundles = emptyList(),
            )
            return
        }
        val id = newEventId(currentTimeMillis(), events.state.value.events.map { it.id }.toSet())
        val event = service.toEvent(id)
        viewModelScope.launch { events.dispatch(EventsEvent.Added(event)) }
        val knownBundles = service.bundles.associateBy { it.uuid }
        val installed = catalogue.state.value.bundles.keys
        val missing = entries.map { it.bundleUuid }.distinct().filter { it !in installed }
            .map { knownBundles[it] ?: QrBundle(it, "") }
        importPrompt = ImportPrompt.Imported(
            eventId = id,
            name = event.name,
            hymnCount = event.songs.size,
            alreadyExisted = false,
            missingBundles = missing,
        )
    }

    /** Downloads the bundles an imported service needs, then closes the prompt. */
    fun downloadMissingBundles(bundles: List<QrBundle>) {
        bundles.forEach { bundle -> viewModelScope.launch { catalogue.install(bundle.uuid) } }
        importPrompt = null
    }

    fun dismissImportPrompt() {
        importPrompt = null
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
