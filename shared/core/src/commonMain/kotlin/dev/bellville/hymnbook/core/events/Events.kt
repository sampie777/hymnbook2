package dev.bellville.hymnbook.core.events

import dev.bellville.hymnbook.core.model.SongRef
import dev.bellville.hymnbook.core.songs.SongListEntry
import dev.bellville.hymnbook.core.storage.KeyValueStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * A once-off church service the user plans ahead: a name, the day it is (plus an optional time, so a
 * Sunday morning and a Sunday evening service can share a date), an optional note, and the hymns in
 * the order they will be sung.
 */
@Serializable
data class ServiceEvent(
    val id: String,
    val name: String,
    /** ISO local date, yyyy-mm-dd. */
    val date: String,
    /** 24-hour "HH:mm", or null for an untimed event. */
    val time: String? = null,
    val note: String = "",
    val songs: List<SongListEntry> = emptyList(),
) {
    val civilDate: CivilDate? get() = CivilDate.parse(date)

    fun isPast(today: CivilDate): Boolean = civilDate?.let { it < today } ?: false

    fun isToday(today: CivilDate): Boolean = civilDate == today

    fun hasSong(bundleUuid: String, songUuid: String): Boolean =
        songs.any { it.bundleUuid == bundleUuid && it.songUuid == songUuid }

    /** "Today · 09:00", "Tomorrow", "Sun 20 Dec 2026 · 18:30". */
    fun whenLabel(today: CivilDate): String {
        val date = civilDate ?: return date
        val day = relativeDateLabel(date, today)
        return time?.let { "$day · $it" } ?: day
    }
}

/** Events ordered by day, then time (untimed last), then name; ties keep the order they were added. */
fun sortEvents(events: List<ServiceEvent>): List<ServiceEvent> =
    events.sortedWith(
        compareBy(
            { it.date },
            { it.time ?: "99:99" },
            { it.name.lowercase() },
        ),
    )

data class EventsState(val events: List<ServiceEvent> = emptyList()) {
    fun byId(id: String): ServiceEvent? = events.firstOrNull { it.id == id }

    fun upcoming(today: CivilDate): List<ServiceEvent> = events.filter { !it.isPast(today) }

    fun past(today: CivilDate): List<ServiceEvent> = events.filter { it.isPast(today) }
}

sealed interface EventsEvent {
    data class Added(val event: ServiceEvent) : EventsEvent
    data class Updated(val event: ServiceEvent) : EventsEvent
    data class Removed(val eventId: String) : EventsEvent
    data class SongAdded(val eventId: String, val entry: SongListEntry) : EventsEvent
    data class SongRemoved(val eventId: String, val entry: SongListEntry) : EventsEvent
    data class SongMoved(val eventId: String, val index: Int, val delta: Int) : EventsEvent
    data class SongsCleared(val eventId: String) : EventsEvent
    data class BundleRemoved(val bundleUuid: String) : EventsEvent
    data class Restored(val events: List<ServiceEvent>) : EventsEvent
}

/** Pure reducer: the whole service-planning logic is testable with events and an expected state. */
fun EventsState.reduce(event: EventsEvent): EventsState = when (event) {
    is EventsEvent.Added ->
        copy(events = sortEvents(events.filterNot { it.id == event.event.id } + event.event))
    is EventsEvent.Updated ->
        copy(events = sortEvents(events.map { if (it.id == event.event.id) event.event else it }))
    is EventsEvent.Removed -> copy(events = events.filterNot { it.id == event.eventId })
    is EventsEvent.SongAdded -> copy(
        events = events.map { service ->
            if (service.id != event.eventId || service.hasSong(event.entry.bundleUuid, event.entry.songUuid)) service
            else service.copy(songs = service.songs + event.entry)
        },
    )
    is EventsEvent.SongRemoved -> copy(
        events = events.map { service ->
            if (service.id != event.eventId) service
            else service.copy(songs = service.songs.filterNot {
                it.bundleUuid == event.entry.bundleUuid && it.songUuid == event.entry.songUuid
            })
        },
    )
    is EventsEvent.SongMoved -> copy(
        events = events.map { service ->
            if (service.id != event.eventId) service
            else {
                val target = event.index + event.delta
                if (event.index !in service.songs.indices || target !in service.songs.indices) service
                else {
                    val next = service.songs.toMutableList()
                    val item = next.removeAt(event.index)
                    next.add(target, item)
                    service.copy(songs = next)
                }
            }
        },
    )
    is EventsEvent.SongsCleared -> copy(
        events = events.map { service -> if (service.id == event.eventId) service.copy(songs = emptyList()) else service },
    )
    is EventsEvent.BundleRemoved -> copy(
        events = events.map { service ->
            service.copy(songs = service.songs.filterNot { it.bundleUuid == event.bundleUuid })
        },
    )
    is EventsEvent.Restored -> copy(events = sortEvents(event.events))
}

/** Owns the persisted events and exposes them as state. */
class EventsStore(
    private val store: KeyValueStore,
    private val json: Json,
) {
    private val mutex = Mutex()
    private val _state = MutableStateFlow(EventsState())
    val state: StateFlow<EventsState> = _state.asStateFlow()

    suspend fun load() {
        mutex.withLock { _state.value = readStored() }
    }

    suspend fun dispatch(event: EventsEvent) {
        mutex.withLock {
            val next = readStored().reduce(event)
            _state.value = next
            store.put(KEY, json.encodeToString(ListSerializer(ServiceEvent.serializer()), next.events))
        }
    }

    private suspend fun readStored(): EventsState =
        EventsState(
            runCatching {
                store.get(KEY)?.let { json.decodeFromString(ListSerializer(ServiceEvent.serializer()), it) }
            }.getOrNull().let { sortEvents(it.orEmpty()) },
        )

    private companion object {
        const val KEY = "serviceEvents"
    }
}

/** A new event id from the clock, with a suffix if one already has this millisecond. */
fun newEventId(now: Long, taken: Set<String>): String {
    val base = "ev-$now"
    if (base !in taken) return base
    var n = 2
    while ("$base-$n" in taken) n++
    return "$base-$n"
}

/**
 * The hymn list for a service as plain text to share with the organist or song leader:
 * name, date and time, then numbered hymns, then the note if there is one.
 */
fun serviceListText(event: ServiceEvent, songs: List<SongRef>): String = buildString {
    appendLine(event.name)
    val date = event.civilDate
    val whenText = when {
        date != null -> formatLongDate(date) + (event.time?.let { " · $it" } ?: "")
        else -> event.date
    }
    appendLine(whenText)
    if (event.note.isNotBlank()) {
        appendLine()
        appendLine(event.note.trim())
    }
    if (songs.isNotEmpty()) {
        appendLine()
        songs.forEachIndexed { index, ref ->
            append(index + 1)
            append(". ")
            append(ref.song.number?.let { "#$it · ${ref.song.name}" } ?: ref.song.name)
            append(" — ")
            append(ref.bundle.name)
            appendLine()
        }
    }
    appendLine()
    append("— Hymnbook")
}
