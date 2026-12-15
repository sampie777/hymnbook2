package dev.bellville.hymnbook.ui

import dev.bellville.hymnbook.core.events.QrBundle

/** What the UI shows after a QR code (scanned or shared into the app) was offered to the importer. */
sealed interface ImportPrompt {
    data class Imported(
        val eventId: String,
        val name: String,
        val hymnCount: Int,
        val alreadyExisted: Boolean,
        val missingBundles: List<QrBundle>,
    ) : ImportPrompt

    /** The code was readable but is not a Hymnbook service code. */
    data object NotAService : ImportPrompt

    /** A Hymnbook code from a newer version, or damaged. */
    data class Corrupt(val reason: String?) : ImportPrompt

    /** The shared image had no readable QR code. */
    data object NoQrInImage : ImportPrompt
}
