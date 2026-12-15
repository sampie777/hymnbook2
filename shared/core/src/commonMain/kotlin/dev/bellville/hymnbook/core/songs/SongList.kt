package dev.bellville.hymnbook.core.songs

import dev.bellville.hymnbook.core.storage.KeyValueStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** A song kept on the user's list. The pair is the key: a song uuid only means something in its bundle. */
@Serializable
data class SongListEntry(val bundleUuid: String, val songUuid: String)

data class SongListState(val entries: List<SongListEntry> = emptyList()) {
    fun contains(bundleUuid: String, songUuid: String): Boolean =
        entries.any { it.bundleUuid == bundleUuid && it.songUuid == songUuid }

    val size: Int get() = entries.size
}

sealed interface SongListEvent {
    data class Added(val entry: SongListEntry) : SongListEvent
    data class Removed(val entry: SongListEntry) : SongListEvent
    data class Moved(val index: Int, val delta: Int) : SongListEvent
    data object Cleared : SongListEvent
    data class Restored(val entries: List<SongListEntry>) : SongListEvent
    /** A bundle removed from the device takes its entries off the list. */
    data class BundleRemoved(val bundleUuid: String) : SongListEvent
}

/** Pure reducer: the whole list logic is testable with a list of events and an expected state. */
fun SongListState.reduce(event: SongListEvent): SongListState = when (event) {
    is SongListEvent.Added ->
        if (entries.any { it.bundleUuid == event.entry.bundleUuid && it.songUuid == event.entry.songUuid }) this
        else copy(entries = entries + event.entry)
    is SongListEvent.Removed ->
        copy(entries = entries.filterNot { it.bundleUuid == event.entry.bundleUuid && it.songUuid == event.entry.songUuid })
    is SongListEvent.Moved -> {
        val target = event.index + event.delta
        if (event.index !in entries.indices || target !in entries.indices) this
        else {
            val next = entries.toMutableList()
            val item = next.removeAt(event.index)
            next.add(target, item)
            copy(entries = next)
        }
    }
    SongListEvent.Cleared -> copy(entries = emptyList())
    is SongListEvent.Restored -> copy(entries = event.entries)
    is SongListEvent.BundleRemoved -> copy(entries = entries.filterNot { it.bundleUuid == event.bundleUuid })
}

/** Owns the persisted song list and exposes it as state. */
class SongListStore(
    private val store: KeyValueStore,
    private val json: Json,
) {
    private val mutex = Mutex()
    private val _state = MutableStateFlow(SongListState())
    val state: StateFlow<SongListState> = _state.asStateFlow()

    suspend fun load() {
        mutex.withLock {
            _state.value = readStored()
        }
    }

    suspend fun dispatch(event: SongListEvent) {
        mutex.withLock {
            val next = readStored().reduce(event)
            _state.value = next
            store.put(KEY, json.encodeToString(ListSerializer(SongListEntry.serializer()), next.entries))
        }
    }

    private suspend fun readStored(): SongListState =
        SongListState(
            runCatching {
                store.get(KEY)?.let { json.decodeFromString(ListSerializer(SongListEntry.serializer()), it) }
            }.getOrNull().orEmpty(),
        )

    private companion object {
        const val KEY = "songList"
    }
}
