package dev.bellville.hymnbook.core.storage

import android.content.res.AssetManager
import dev.bellville.hymnbook.core.model.SongBundle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/** Reads the seed bundles shipped in the APK's assets/seed directory. */
class AssetSeedBundles(
    private val assets: AssetManager,
    private val json: Json,
) : SeedBundles {
    override suspend fun read(): List<SongBundle> = withContext(Dispatchers.IO) {
        val names = runCatching { assets.list(SEED_DIR)?.filter { it.endsWith(".json") }.orEmpty() }.getOrDefault(emptyList())
        names.mapNotNull { name ->
            runCatching {
                assets.open("$SEED_DIR/$name").bufferedReader().use { reader ->
                    json.decodeFromString(SongBundle.serializer(), reader.readText())
                }
            }.getOrNull()
        }
    }

    private companion object {
        const val SEED_DIR = "seed"
    }
}
