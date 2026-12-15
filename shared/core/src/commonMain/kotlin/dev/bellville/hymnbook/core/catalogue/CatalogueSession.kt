package dev.bellville.hymnbook.core.catalogue

import dev.bellville.hymnbook.core.network.HymnTransport
import dev.bellville.hymnbook.core.storage.BundleCache
import dev.bellville.hymnbook.core.storage.SeedBundles
import dev.bellville.hymnbook.core.util.currentTimeMillis
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * The one object that owns the live catalogue: it loads the bundles on the device (seeding the ones that
 * ship with the app on first run), asks the server what it offers, and downloads, updates or removes a
 * bundle on request. Screens read [state]; every change is one [CatalogueEvent] folded through
 * [reduce].
 */
class CatalogueSession(
    private val transport: HymnTransport,
    private val cache: BundleCache,
    private val seeds: SeedBundles,
    private val clock: () -> Long = ::currentTimeMillis,
) {
    private val _state = MutableStateFlow(CatalogueState())
    val state: StateFlow<CatalogueState> = _state.asStateFlow()

    fun dispatch(event: CatalogueEvent) {
        _state.update { it.reduce(event) }
    }

    /** Reads what is on disk; ships seeds on first run; then refreshes from the server (best effort). */
    suspend fun start() {
        try {
            var installed = cache.installed()
            if (installed.isEmpty()) {
                seeds.read().forEach { cache.save(it) }
                installed = cache.installed()
            }
            dispatch(CatalogueEvent.LocalLoaded(installed))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            dispatch(CatalogueEvent.LocalLoaded(emptyList()))
        }
        refresh()
    }

    /** Lists the server's bundles and updates any installed bundle whose hash changed. */
    suspend fun refresh() {
        dispatch(CatalogueEvent.SyncStarted)
        try {
            val summaries = transport.listBundles()
            dispatch(CatalogueEvent.RemoteLoaded(summaries, clock()))
            val installed = _state.value.bundles
            for (summary in summaries) {
                val local = installed[summary.uuid] ?: continue
                if (local.hash.isNotEmpty() && summary.hash.isNotEmpty() && local.hash != summary.hash) {
                    download(summary.uuid)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            dispatch(CatalogueEvent.SyncFailed(e.message ?: "Could not reach the hymn server."))
        }
    }

    suspend fun install(uuid: String) = download(uuid)

    suspend fun update(uuid: String) = download(uuid)

    suspend fun remove(uuid: String) {
        dispatch(CatalogueEvent.BundleBusy(uuid))
        try {
            cache.remove(uuid)
            dispatch(CatalogueEvent.BundleRemoved(uuid))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            dispatch(CatalogueEvent.BundleFailed(uuid, e.message ?: "Could not remove the bundle."))
        }
    }

    private suspend fun download(uuid: String) {
        dispatch(CatalogueEvent.BundleBusy(uuid))
        try {
            val bundle = transport.fetchBundle(uuid)
            cache.save(bundle)
            dispatch(CatalogueEvent.BundleInstalled(bundle))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            dispatch(CatalogueEvent.BundleFailed(uuid, e.message ?: "The bundle could not be downloaded."))
        }
    }
}
