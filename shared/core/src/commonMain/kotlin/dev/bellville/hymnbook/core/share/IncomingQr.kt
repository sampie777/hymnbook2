package dev.bellville.hymnbook.core.share

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** A QR code read from a shared image, waiting for the UI to offer it. */
data class IncomingQr(
    val id: Long,
    val text: String? = null,
    val error: String? = null,
)

/**
 * Bridges the Android share intent (an image shared to Hymnbook) into the app: the host decodes the
 * image on a worker thread and offers the text here; the UI collects it once and clears it.
 */
class IncomingQrBus {
    private val _pending = MutableStateFlow<IncomingQr?>(null)
    val pending: StateFlow<IncomingQr?> = _pending.asStateFlow()
    private var nextId = 1L

    fun offer(text: String? = null, error: String? = null) {
        _pending.value = IncomingQr(nextId++, text = text, error = error)
    }

    fun clear(id: Long) {
        _pending.update { if (it?.id == id) null else it }
    }
}

/** Reads a QR code out of image bytes (PNG/JPEG). A platform seam: Android decodes with ZXing. */
interface QrImageDecoder {
    fun decode(bytes: ByteArray): String?
}

class NoQrImageDecoder : QrImageDecoder {
    override fun decode(bytes: ByteArray): String? = null
}
