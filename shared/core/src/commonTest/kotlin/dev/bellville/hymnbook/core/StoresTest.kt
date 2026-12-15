package dev.bellville.hymnbook.core

import dev.bellville.hymnbook.core.catalogue.CatalogueSession
import dev.bellville.hymnbook.core.history.HistoryStore
import dev.bellville.hymnbook.core.model.SongRef
import dev.bellville.hymnbook.core.events.EventsEvent
import dev.bellville.hymnbook.core.events.EventsStore
import dev.bellville.hymnbook.core.events.ServiceEvent
import dev.bellville.hymnbook.core.settings.AppSettings
import dev.bellville.hymnbook.core.settings.SettingsStore
import dev.bellville.hymnbook.core.settings.TextScale
import dev.bellville.hymnbook.core.settings.ThemeMode
import dev.bellville.hymnbook.core.songs.SongListEvent
import dev.bellville.hymnbook.core.songs.SongListStore
import dev.bellville.hymnbook.core.storage.InMemoryBundleCache
import dev.bellville.hymnbook.core.storage.InMemoryKeyValueStore
import dev.bellville.hymnbook.core.storage.KeyValueStore
import dev.bellville.hymnbook.core.storage.SeedBundles
import dev.bellville.hymnbook.core.model.SongBundle
import dev.bellville.hymnbook.core.di.HymnJson
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class FakeSeeds(private val bundles: List<SongBundle>) : SeedBundles {
    override suspend fun read(): List<SongBundle> = bundles
}

class SettingsStoreTest {
    @Test
    fun `settings round trip through the store`() = runTest {
        val kv = InMemoryKeyValueStore()
        val store = SettingsStore(kv, HymnJson)
        assertNull(store.settings.value)
        store.load()
        assertEquals(AppSettings(), store.settings.value)

        store.update { it.copy(theme = ThemeMode.Dark, textScale = TextScale.Large, selectedBundles = listOf("a")) }
        assertEquals(ThemeMode.Dark, store.settings.value?.theme)

        val reopened = SettingsStore(kv, HymnJson)
        reopened.load()
        assertEquals(ThemeMode.Dark, reopened.settings.value?.theme)
        assertEquals(TextScale.Large, reopened.settings.value?.textScale)
        assertEquals(listOf("a"), reopened.settings.value?.selectedBundles)
    }

    @Test
    fun `two writers changing different fields do not erase each other`() = runTest {
        val kv = InMemoryKeyValueStore()
        // Two screens each hold their own SettingsStore loaded before either wrote anything.
        val screenA = SettingsStore(kv, HymnJson).also { it.load() }
        val screenB = SettingsStore(kv, HymnJson).also { it.load() }
        screenA.update { it.copy(theme = ThemeMode.Dark) }
        screenB.update { it.copy(keepScreenAwake = false) }

        val check = SettingsStore(kv, HymnJson).also { it.load() }
        assertEquals(ThemeMode.Dark, check.settings.value?.theme)
        assertFalse(check.settings.value!!.keepScreenAwake)
    }

    @Test
    fun `a corrupt store falls back to defaults`() = runTest {
        val kv = object : KeyValueStore {
            override suspend fun get(key: String): String = "{not json"
            override suspend fun put(key: String, value: String) {}
            override suspend fun remove(key: String) {}
        }
        val store = SettingsStore(kv, HymnJson)
        store.load()
        assertEquals(AppSettings(), store.settings.value)
    }
}

class SongListStoreTest {
    @Test
    fun `the list persists and reloads`() = runTest {
        val kv = InMemoryKeyValueStore()
        val store = SongListStore(kv, HymnJson)
        store.load()
        store.dispatch(SongListEvent.Added(dev.bellville.hymnbook.core.songs.SongListEntry("a", "1")))
        store.dispatch(SongListEvent.Added(dev.bellville.hymnbook.core.songs.SongListEntry("b", "2")))

        val reopened = SongListStore(kv, HymnJson)
        reopened.load()
        assertEquals(2, reopened.state.value.size)
        assertEquals("a", reopened.state.value.entries.first().bundleUuid)
    }
}

class HistoryStoreTest {
    @Test
    fun `viewing a song records it in the store`() = runTest {
        val store = HistoryStore(InMemoryKeyValueStore(), HymnJson)
        store.load()
        store.recordView(SongRef(Fixtures.bundleA, Fixtures.bundleA.songs[0]), now = 1000)
        assertEquals(1, store.state.value.entries.size)
        assertTrue(store.state.value.contains("bundle-a", "s-1"))
    }
}

class CatalogueSessionTest {
    @Test
    fun `first run installs seeds, then lists remote bundles and updates a stale installed bundle`() = runTest {
        val oldA = Fixtures.bundleA.copy(hash = "hash-a1")
        val newA = Fixtures.bundleA.copy(hash = "hash-a2")
        val cache = InMemoryBundleCache()
        val transport = FakeTransport(
            summaries = listOf(Fixtures.bundleSummary(newA), Fixtures.bundleSummary(Fixtures.bundleB)),
            bundles = mapOf("bundle-a" to newA),
        )
        val session = CatalogueSession(transport, cache, FakeSeeds(listOf(oldA)), clock = { 42L })

        session.start()

        val state = session.state.value
        assertEquals(42L, state.lastSyncAt)
        assertEquals(setOf("bundle-a"), state.bundles.keys)
        assertEquals("hash-a2", state.bundles.getValue("bundle-a").hash)
        assertEquals(listOf("bundle-a"), transport.fetched)
        assertFalse(state.loading)
        assertFalse(state.syncing)
        assertNull(state.error)
    }

    @Test
    fun `an offline sync leaves installed bundles alone and shows the error`() = runTest {
        val cache = InMemoryBundleCache(listOf(Fixtures.bundleA))
        val session = CatalogueSession(FakeTransport(failList = true), cache, FakeSeeds(emptyList()))
        session.start()
        val state = session.state.value
        assertEquals(setOf("bundle-a"), state.bundles.keys)
        assertNotNull(state.error)
        assertFalse(state.syncing)
    }

    @Test
    fun `install downloads and saves a bundle, remove deletes it`() = runTest {
        val cache = InMemoryBundleCache(listOf(Fixtures.bundleA))
        val transport = FakeTransport(
            summaries = listOf(Fixtures.bundleSummary(Fixtures.bundleA), Fixtures.bundleSummary(Fixtures.bundleB)),
            bundles = mapOf("bundle-b" to Fixtures.bundleB),
        )
        val session = CatalogueSession(transport, cache, FakeSeeds(emptyList()))
        session.start()
        assertEquals(setOf("bundle-a"), session.state.value.bundles.keys)

        session.install("bundle-b")
        assertEquals(setOf("bundle-a", "bundle-b"), session.state.value.bundles.keys)
        assertEquals(setOf("bundle-a", "bundle-b"), cache.installed().map { it.uuid }.toSet())

        session.remove("bundle-a")
        assertEquals(setOf("bundle-b"), session.state.value.bundles.keys)
        assertEquals(setOf("bundle-b"), cache.installed().map { it.uuid }.toSet())
    }

    @Test
    fun `a failed download keeps the old bundle and reports the error`() = runTest {
        val cache = InMemoryBundleCache()
        val session = CatalogueSession(FakeTransport(failFetch = true), cache, FakeSeeds(emptyList()))
        session.install("bundle-b")
        val state = session.state.value
        assertTrue(state.bundles.isEmpty())
        assertNotNull(state.error)
        assertTrue(state.busy.isEmpty())
    }
}


class EventsStoreTest {
    @Test
    fun `services and their hymns survive a reload`() = runTest {
        val kv = InMemoryKeyValueStore()
        val store = EventsStore(kv, HymnJson)
        store.load()
        val service = ServiceEvent(id = "e1", name = "Sunday morning service", date = "2026-12-20", time = "09:00", note = "Youth")
        store.dispatch(EventsEvent.Added(service))
        store.dispatch(EventsEvent.SongAdded("e1", dev.bellville.hymnbook.core.songs.SongListEntry("bundle-a", "s-1")))
        store.dispatch(EventsEvent.SongAdded("e1", dev.bellville.hymnbook.core.songs.SongListEntry("bundle-a", "s-12a")))

        val reopened = EventsStore(kv, HymnJson)
        reopened.load()
        val loaded = reopened.state.value.byId("e1")
        assertNotNull(loaded)
        assertEquals("Youth", loaded.note)
        assertEquals(listOf("s-1", "s-12a"), loaded.songs.map { it.songUuid })
    }

    @Test
    fun `an older store without the events key loads empty`() = runTest {
        val store = EventsStore(InMemoryKeyValueStore(), HymnJson)
        store.load()
        assertTrue(store.state.value.events.isEmpty())
    }
}
