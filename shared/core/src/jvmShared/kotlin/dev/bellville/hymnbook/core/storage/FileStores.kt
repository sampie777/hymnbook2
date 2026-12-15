package dev.bellville.hymnbook.core.storage

import dev.bellville.hymnbook.core.model.SongBundle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.io.File

/** A JSON map in one file. Writes go to a temporary file and are renamed over the old one. */
class FileKeyValueStore(
    private val file: File,
    private val json: Json,
) : KeyValueStore {
    private val mutex = Mutex()

    override suspend fun get(key: String): String? = mutex.withLock { readAll()[key] }

    override suspend fun put(key: String, value: String) {
        mutex.withLock {
            val map = readAll().toMutableMap()
            map[key] = value
            withContext(Dispatchers.IO) { writeAll(map) }
        }
    }

    override suspend fun remove(key: String) {
        mutex.withLock {
            val map = readAll().toMutableMap()
            map.remove(key)
            withContext(Dispatchers.IO) { writeAll(map) }
        }
    }

    private suspend fun readAll(): Map<String, String> = withContext(Dispatchers.IO) {
        runCatching {
            if (!file.exists()) emptyMap()
            else json.decodeFromString(MapSerializer, file.readText())
        }.getOrDefault(emptyMap())
    }

    private fun writeAll(map: Map<String, String>) {
        file.parentFile?.mkdirs()
        val tmp = File(file.path + ".tmp")
        tmp.writeText(json.encodeToString(MapSerializer, map))
        if (!tmp.renameTo(file)) {
            file.delete()
            tmp.renameTo(file)
        }
    }

    private companion object {
        val MapSerializer = kotlinx.serialization.builtins.MapSerializer(String.serializer(), String.serializer())
    }
}

/** One JSON file per installed bundle, named by its uuid. */
class FileBundleCache(
    private val dir: File,
    private val json: Json,
) : BundleCache {
    private val mutex = Mutex()

    override suspend fun installed(): List<SongBundle> = mutex.withLock {
        withContext(Dispatchers.IO) {
            dir.listFiles { f -> f.isFile && f.name.endsWith(".json") }
                ?.mapNotNull { f -> runCatching { json.decodeFromString(SongBundle.serializer(), f.readText()) }.getOrNull() }
                ?.sortedBy { it.name.lowercase() }
                .orEmpty()
        }
    }

    override suspend fun save(bundle: SongBundle) {
        mutex.withLock {
            withContext(Dispatchers.IO) {
                dir.mkdirs()
                val target = File(dir, "${bundle.uuid}.json")
                val tmp = File(dir, "${bundle.uuid}.json.tmp")
                tmp.writeText(json.encodeToString(SongBundle.serializer(), bundle))
                if (!tmp.renameTo(target)) {
                    target.delete()
                    tmp.renameTo(target)
                }
            }
        }
    }

    override suspend fun remove(uuid: String) {
        mutex.withLock {
            withContext(Dispatchers.IO) { File(dir, "$uuid.json").delete() }
        }
    }
}
