package dev.bellville.hymnbook.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

// The JVM target exists for headless tests; QR rendering, scanning and image sharing are Android's.

@Composable
actual fun rememberQrBitmap(text: String, sizeDp: Int): ImageBitmap? = null

actual fun qrPngBytes(text: String, sizePx: Int): ByteArray? = null

@Composable
actual fun rememberQrScanner(onResult: (String?) -> Unit): () -> Unit = {}

@Composable
actual fun rememberQrImageExporter(): QrImageExporter = QrImageExporter({ _, _ -> }, { _, _, _ -> })
