package dev.bellville.hymnbook.core.settings

import dev.bellville.hymnbook.core.storage.KeyValueStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json

/**
 * The one owner of [AppSettings]. Every mutation re-reads the persisted state under a mutex and writes the
 * transformed value straight back, so two screens writing different settings cannot erase each other's
 * change by saving a stale copy.
 */
class SettingsStore(
    private val store: KeyValueStore,
    private val json: Json,
) {
    private val mutex = Mutex()
    private val _settings = MutableStateFlow<AppSettings?>(null)

    /** Null until [load] has read the stored blob; the app draws nothing until it is non-null. */
    val settings: StateFlow<AppSettings?> = _settings.asStateFlow()

    suspend fun load() {
        mutex.withLock {
            if (_settings.value != null) return
            _settings.value = readStored()
        }
    }

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        mutex.withLock {
            val current = readStored()
            val next = transform(current)
            _settings.value = next
            store.put(KEY, json.encodeToString(AppSettings.serializer(), next))
        }
    }

    private suspend fun readStored(): AppSettings =
        runCatching { store.get(KEY)?.let { json.decodeFromString(AppSettings.serializer(), it) } }.getOrNull()
            ?: AppSettings()

    private companion object {
        const val KEY = "settings"
    }
}
