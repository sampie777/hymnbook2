package dev.bellville.hymnbook.core.di

import dev.bellville.hymnbook.core.AndroidPlatform
import dev.bellville.hymnbook.core.network.createHymnHttpClient
import dev.bellville.hymnbook.core.pitch.AndroidTonePlayer
import dev.bellville.hymnbook.core.pitch.TonePlayer
import dev.bellville.hymnbook.core.share.AndroidQrImageDecoder
import dev.bellville.hymnbook.core.share.AndroidTextSharer
import dev.bellville.hymnbook.core.share.QrImageDecoder
import dev.bellville.hymnbook.core.share.TextSharer
import dev.bellville.hymnbook.core.storage.AssetSeedBundles
import dev.bellville.hymnbook.core.storage.BundleCache
import dev.bellville.hymnbook.core.storage.FileBundleCache
import dev.bellville.hymnbook.core.storage.FileKeyValueStore
import dev.bellville.hymnbook.core.storage.KeyValueStore
import dev.bellville.hymnbook.core.storage.SeedBundles
import org.koin.core.module.Module
import org.koin.dsl.module
import java.io.File

actual val platformModule: Module = module {
    single { createHymnHttpClient(get()) }
    single<KeyValueStore> { FileKeyValueStore(File(AndroidPlatform.filesDir, "settings.json"), get()) }
    single<BundleCache> { FileBundleCache(File(AndroidPlatform.filesDir, "bundles"), get()) }
    single<SeedBundles> { AssetSeedBundles(AndroidPlatform.assets, get()) }
    single<TextSharer> { AndroidTextSharer(AndroidPlatform.context) }
    single<TonePlayer> { AndroidTonePlayer() }
    single<QrImageDecoder> { AndroidQrImageDecoder() }
}
