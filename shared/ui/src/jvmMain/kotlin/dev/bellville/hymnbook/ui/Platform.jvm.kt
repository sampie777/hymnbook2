package dev.bellville.hymnbook.ui

import androidx.compose.runtime.Composable

@Composable
actual fun KeepScreenOn(on: Boolean) = Unit

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) = Unit
