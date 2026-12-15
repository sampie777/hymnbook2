package dev.bellville.hymnbook.core.history

import dev.bellville.hymnbook.core.model.SongRef
import dev.bellville.hymnbook.core.storage.KeyValueStore
import dev.bellville.hymnbook.core.util.currentTimeMillis
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

@Serializable
data class HistoryEntry(
    val bundleUuid: String,
    val songUuid: String,
    val at: Long,
)

data class HistoryState(val entries: List<HistoryEntry> = emptyList()) {
    fun contains(bundleUuid: String, songUuid: String): Boolean =
        entries.any { it.bundleUuid == bundleUuid && it.songUuid == songUuid }
}

sealed interface HistoryEvent {
    data class Viewed(val bundleUuid: String, val songUuid: String, val at: Long) : HistoryEvent
    data object Cleared : HistoryEvent
    data class BundleRemoved(val bundleUuid: String) : HistoryEvent
}

const val HISTORY_LIMIT = 100

/** Pure reducer: newest first, one row per song, capped at [HISTORY_LIMIT]. */
fun HistoryState.reduce(event: HistoryEvent): HistoryState = when (event) {
    is HistoryEvent.Viewed -> {
        val next = listOf(HistoryEntry(event.bundleUuid, event.songUuid, event.at)) +
            entries.filterNot { it.bundleUuid == event.bundleUuid && it.songUuid == event.songUuid }
        copy(entries = next.take(HISTORY_LIMIT))
    }
    HistoryEvent.Cleared -> copy(entries = emptyList())
    is HistoryEvent.BundleRemoved -> copy(entries = entries.filterNot { it.bundleUuid == event.bundleUuid })
}

class HistoryStore(
    private val store: KeyValueStore,
    private val json: Json,
) {
    private val mutex = Mutex()
    private val _state = MutableStateFlow(HistoryState())
    val state: StateFlow<HistoryState> = _state.asStateFlow()

    suspend fun load() {
        mutex.withLock { _state.value = readStored() }
    }

    suspend fun dispatch(event: HistoryEvent) {
        mutex.withLock {
            val next = readStored().reduce(event)
            _state.value = next
            store.put(KEY, json.encodeToString(ListSerializer(HistoryEntry.serializer()), next.entries))
        }
    }

    /** Records that [ref] was opened now, unless the same song was the last one recorded. */
    suspend fun recordView(ref: SongRef, now: Long = currentTimeMillis()) {
        dispatch(HistoryEvent.Viewed(ref.bundle.uuid, ref.song.uuid, now))
    }

    private suspend fun readStored(): HistoryState =
        HistoryState(
            runCatching {
                store.get(KEY)?.let { json.decodeFromString(ListSerializer(HistoryEntry.serializer()), it) }
            }.getOrNull().orEmpty(),
        )

    private companion object {
        const val KEY = "history"
    }
}

/** "just now", "5 min ago", "3 h ago", "2 d ago": enough to read the history list without a date formatter. */
fun relativeTime(at: Long, now: Long = currentTimeMillis()): String {
    val delta = (now - at).coerceAtLeast(0)
    val minutes = delta / 60_000
    return when {
        minutes < 1 -> "just now"
        minutes < 60 -> "$minutes min ago"
        minutes < 60 * 24 -> "${minutes / 60} h ago"
        else -> "${minutes / (60 * 24)} d ago"
    }
}
