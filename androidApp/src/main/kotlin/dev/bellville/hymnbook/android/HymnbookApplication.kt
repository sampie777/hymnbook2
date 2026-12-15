package dev.bellville.hymnbook.android

import android.app.Application
import dev.bellville.hymnbook.core.AndroidPlatform
import dev.bellville.hymnbook.ui.di.sharedModules
import org.koin.core.context.startKoin

/** Installs the Android platform (files dir, assets) on Koin, then starts the shared graph. */
class HymnbookApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AndroidPlatform.install(this)
        startKoin {
            modules(sharedModules)
        }
    }
}
