package dev.bellville.hymnbook.core.di

import dev.bellville.hymnbook.core.network.createHymnHttpClient
import dev.bellville.hymnbook.core.pitch.NoTonePlayer
import dev.bellville.hymnbook.core.pitch.TonePlayer
import dev.bellville.hymnbook.core.share.NoQrImageDecoder
import dev.bellville.hymnbook.core.share.NoTextSharer
import dev.bellville.hymnbook.core.share.QrImageDecoder
import dev.bellville.hymnbook.core.share.TextSharer
import dev.bellville.hymnbook.core.storage.BundleCache
import dev.bellville.hymnbook.core.storage.FileBundleCache
import dev.bellville.hymnbook.core.storage.FileKeyValueStore
import dev.bellville.hymnbook.core.storage.KeyValueStore
import dev.bellville.hymnbook.core.storage.NoSeedBundles
import dev.bellville.hymnbook.core.storage.SeedBundles
import org.koin.core.module.Module
import org.koin.dsl.module
import java.io.File

/**
 * The JVM target exists for headless tests, not for a desktop app: its storage sits in ~/.hymnbook and it
 * ships no seed bundles.
 */
actual val platformModule: Module = module {
    single { createHymnHttpClient(get()) }
    single<KeyValueStore> { FileKeyValueStore(File(System.getProperty("user.home"), ".hymnbook/settings.json"), get()) }
    single<BundleCache> { FileBundleCache(File(System.getProperty("user.home"), ".hymnbook/bundles"), get()) }
    single<SeedBundles> { NoSeedBundles() }
    single<TextSharer> { NoTextSharer() }
    single<TonePlayer> { NoTonePlayer() }
    single<QrImageDecoder> { NoQrImageDecoder() }
}
