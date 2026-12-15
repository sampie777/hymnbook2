package dev.bellville.hymnbook.core

import android.content.Context
import android.content.res.AssetManager
import java.io.File

/**
 * The Android application context, installed once by the Application before Koin starts, so the platform
 * Koin module needs no Context parameter.
 */
object AndroidPlatform {
    private var appContext: Context? = null

    fun install(context: Context) {
        appContext = context.applicationContext
    }

    val context: Context
        get() = requireNotNull(appContext) { "AndroidPlatform.install(context) was not called" }

    val assets: AssetManager get() = context.assets

    val filesDir: File get() = context.filesDir
}
