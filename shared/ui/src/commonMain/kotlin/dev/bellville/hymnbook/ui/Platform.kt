package dev.bellville.hymnbook.ui

import androidx.compose.runtime.Composable

/** Keeps the screen from timing out while [on]. No-op on a platform without a screen (the JVM tests). */
@Composable
expect fun KeepScreenOn(on: Boolean)

/** The system back button: closes a pushed page before it leaves the app. No-op on the JVM. */
@Composable
expect fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)
