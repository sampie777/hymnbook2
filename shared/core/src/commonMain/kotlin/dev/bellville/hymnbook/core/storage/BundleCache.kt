package dev.bellville.hymnbook.core.storage

import dev.bellville.hymnbook.core.model.SongBundle

/** The installed bundles, one JSON document per bundle. A server-shaped document, cached whole. */
interface BundleCache {
    suspend fun installed(): List<SongBundle>
    suspend fun save(bundle: SongBundle)
    suspend fun remove(uuid: String)
}

/** The bundles that ship inside the APK, so a fresh install has hymns before it has a network. */
interface SeedBundles {
    suspend fun read(): List<SongBundle>
}

class NoSeedBundles : SeedBundles {
    override suspend fun read(): List<SongBundle> = emptyList()
}

/** In-memory cache for tests and previews. */
class InMemoryBundleCache(initial: List<SongBundle> = emptyList()) : BundleCache {
    private val bundles = initial.associateBy { it.uuid }.toMutableMap()

    override suspend fun installed(): List<SongBundle> = bundles.values.sortedBy { it.name.lowercase() }

    override suspend fun save(bundle: SongBundle) {
        bundles[bundle.uuid] = bundle
    }

    override suspend fun remove(uuid: String) {
        bundles.remove(uuid)
    }
}
