package dev.bellville.hymnbook.core.di

import dev.bellville.hymnbook.core.catalogue.CatalogueSession
import dev.bellville.hymnbook.core.events.EventsStore
import dev.bellville.hymnbook.core.history.HistoryStore
import dev.bellville.hymnbook.core.network.HymnApi
import dev.bellville.hymnbook.core.network.HymnTransport
import dev.bellville.hymnbook.core.settings.SettingsStore
import dev.bellville.hymnbook.core.share.IncomingQrBus
import dev.bellville.hymnbook.core.songs.SongListStore
import kotlinx.serialization.json.Json
import org.koin.core.module.Module
import org.koin.dsl.module

/** The JSON everything speaks: tolerant of fields this version does not know and of nulls for defaults. */
val HymnJson: Json = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    explicitNulls = false
    encodeDefaults = true
    isLenient = true
}

/** The shared graph. The platform half is [platformModule]: HTTP engine, files and bundled seeds. */
val coreModule: Module = module {
    single<Json> { HymnJson }
    single<HymnTransport> { HymnApi(get()) }
    single { SettingsStore(get(), get()) }
    single { SongListStore(get(), get()) }
    single { HistoryStore(get(), get()) }
    single { EventsStore(get(), get()) }
    single { IncomingQrBus() }
    single { CatalogueSession(get(), get(), get()) }
}

expect val platformModule: Module
