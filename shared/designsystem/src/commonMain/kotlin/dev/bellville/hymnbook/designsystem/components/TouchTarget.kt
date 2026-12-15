package dev.bellville.hymnbook.designsystem.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.bellville.hymnbook.designsystem.LocalDesktopLayout

/**
 * The smallest area a control takes taps in, Android's 48dp guideline; on a desktop window, where a
 * mouse points exactly, a tighter 36dp.
 */
val MinTouchTarget: Dp
    @Composable @ReadOnlyComposable
    get() = if (LocalDesktopLayout.current) 36.dp else 48.dp
