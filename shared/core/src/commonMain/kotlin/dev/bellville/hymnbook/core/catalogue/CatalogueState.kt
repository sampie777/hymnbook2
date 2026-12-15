package dev.bellville.hymnbook.core.catalogue

import dev.bellville.hymnbook.core.model.BundleSummary
import dev.bellville.hymnbook.core.model.SongBundle

/**
 * Everything the app knows about the song catalogue: the bundles installed on the device and the
 * catalogue the server lists. Built only through [reduce].
 */
data class CatalogueState(
    val bundles: Map<String, SongBundle> = emptyMap(),
    val remote: List<BundleSummary> = emptyList(),
    val loading: Boolean = true,
    val syncing: Boolean = false,
    val busy: Set<String> = emptySet(),
    val error: String? = null,
    val lastSyncAt: Long? = null,
) {
    val installed: List<SongBundle> get() = bundles.values.sortedBy { it.name.lowercase() }

    val allSongs: Int get() = bundles.values.sumOf { it.songCount }

    fun isInstalled(uuid: String): Boolean = uuid in bundles

    /** An installed bundle whose server hash differs from the copy on disk. */
    fun hasUpdate(summary: BundleSummary): Boolean {
        val local = bundles[summary.uuid] ?: return false
        return local.hash.isNotEmpty() && summary.hash.isNotEmpty() && local.hash != summary.hash
    }

    fun isBusy(uuid: String): Boolean = uuid in busy
}

sealed interface CatalogueEvent {
    data class LocalLoaded(val bundles: List<SongBundle>) : CatalogueEvent
    data object SyncStarted : CatalogueEvent
    data class RemoteLoaded(val summaries: List<BundleSummary>, val at: Long) : CatalogueEvent
    data class SyncFailed(val message: String) : CatalogueEvent
    data class BundleBusy(val uuid: String) : CatalogueEvent
    data class BundleInstalled(val bundle: SongBundle) : CatalogueEvent
    data class BundleRemoved(val uuid: String) : CatalogueEvent
    data class BundleFailed(val uuid: String, val message: String) : CatalogueEvent
    data object ErrorDismissed : CatalogueEvent
}

/** Pure reducer: partial failures never drop what is already installed. */
fun CatalogueState.reduce(event: CatalogueEvent): CatalogueState = when (event) {
    is CatalogueEvent.LocalLoaded -> copy(bundles = event.bundles.associateBy { it.uuid }, loading = false)
    CatalogueEvent.SyncStarted -> copy(syncing = true, error = null)
    is CatalogueEvent.RemoteLoaded -> copy(remote = event.summaries, syncing = false, lastSyncAt = event.at, error = null)
    is CatalogueEvent.SyncFailed -> copy(syncing = false, error = event.message)
    is CatalogueEvent.BundleBusy -> copy(busy = busy + event.uuid, error = null)
    is CatalogueEvent.BundleInstalled ->
        copy(bundles = bundles + (event.bundle.uuid to event.bundle), busy = busy - event.bundle.uuid, error = null)
    is CatalogueEvent.BundleRemoved ->
        copy(bundles = bundles - event.uuid, busy = busy - event.uuid, error = null)
    is CatalogueEvent.BundleFailed ->
        copy(busy = busy - event.uuid, error = event.message)
    CatalogueEvent.ErrorDismissed -> copy(error = null)
}
