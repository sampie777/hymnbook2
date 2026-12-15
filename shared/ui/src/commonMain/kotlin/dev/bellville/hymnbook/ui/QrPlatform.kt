package dev.bellville.hymnbook.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

/** Renders [text] as a QR code for display, or null when it cannot be encoded. */
@Composable
expect fun rememberQrBitmap(text: String, sizeDp: Int = 280): ImageBitmap?

/** The same QR code as PNG bytes for saving or sharing, or null when it cannot be encoded. */
expect fun qrPngBytes(text: String, sizePx: Int = 1024): ByteArray?

/** Starts the platform's camera QR scanner; the result is the scanned text, or null if cancelled. */
@Composable
expect fun rememberQrScanner(onResult: (String?) -> Unit): () -> Unit

/** Saves PNG bytes through the system file picker, or shares them with another app. */
class QrImageExporter(
    val save: (bytes: ByteArray, fileName: String) -> Unit,
    val share: (bytes: ByteArray, fileName: String, title: String) -> Unit,
)

@Composable
expect fun rememberQrImageExporter(): QrImageExporter
