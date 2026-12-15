package dev.bellville.hymnbook.ui

import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import dev.bellville.hymnbook.core.events.QrDecode
import dev.bellville.hymnbook.core.events.ServiceEvent
import dev.bellville.hymnbook.core.events.ServiceQr
import dev.bellville.hymnbook.core.share.AndroidQrImageDecoder
import dev.bellville.hymnbook.core.songs.SongListEntry
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The QR end to end on the host: the 15-hymn payload is drawn to a PNG by the real renderer and read
 * back by the real decoder, and ZXing's chosen QR version is checked to stay small.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class QrRoundTripTest {

    private val bundleA = "f89331fb-f2b5-45ec-bef8-e889700379b4"
    private val bundleB = "ee252843-0ea8-4e4c-93d2-923dc2f7dd88"

    private fun uuid(n: Int) = "6678a2b0-0837-42c6-a0a6-${n.toString(16).padStart(12, '0')}"

    private fun event(songCount: Int) = ServiceEvent(
        id = "e1",
        name = "Sunday morning service",
        date = "2026-12-20",
        time = "09:00",
        note = "Led by the youth",
        songs = (1..songCount).map { i -> SongListEntry(if (i % 5 == 0) bundleB else bundleA, uuid(i)) },
    )

    private fun abbreviation(uuid: String) = when (uuid) {
        bundleA -> "DH"
        bundleB -> "Ps."
        else -> ""
    }

    @Test
    fun fifteenHymnsEncodeToACompactQrAndDecodeBackFromThePng() {
        val original = event(15)
        val encoded = ServiceQr.encode(original, ::abbreviation)

        val matrix = QRCodeWriter().encode(
            encoded,
            BarcodeFormat.QR_CODE,
            1,
            1,
            mapOf(
                EncodeHintType.MARGIN to 0,
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            ),
        )
        val version = (matrix.width - 17) / 4
        println("ServiceQr: ${encoded.length} chars for 15 hymns -> QR version $version (${matrix.width} modules) at M")
        assertTrue(version in 1..20, "QR version $version for ${encoded.length} chars")
        assertTrue(matrix.width <= 97, "matrix is ${matrix.width} modules")

        val png = qrPngBytes(encoded, 1024)
        assertNotNull(png, "the renderer produced a PNG")
        assertTrue(png.size > 1000)
        val read = AndroidQrImageDecoder().decode(png)
        assertEquals(encoded, read, "the decoder reads the exact text back")

        val decoded = assertIs<QrDecode.Ok>(ServiceQr.decode(read!!))
        assertEquals(15, decoded.service.songs.size)
        assertEquals("Sunday morning service", decoded.service.name)
        assertEquals(original.songs, decoded.service.toEvent("x").songs)
    }

    @Test
    fun aLongerListOfFortyHymnsStillFitsOneQrCode() {
        val encoded = ServiceQr.encode(event(40), ::abbreviation)
        val matrix = QRCodeWriter().encode(
            encoded,
            BarcodeFormat.QR_CODE,
            1,
            1,
            mapOf(EncodeHintType.MARGIN to 0, EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M),
        )
        val version = (matrix.width - 17) / 4
        println("ServiceQr: ${encoded.length} chars for 40 hymns -> QR version $version (${matrix.width} modules) at M")
        assertTrue(version <= 40, "40 hymns must still fit a QR code (version $version)")
        val read = AndroidQrImageDecoder().decode(qrPngBytes(encoded, 1200)!!)
        assertEquals(encoded, read)
    }

    @Test
    fun junkImagesDecodeToNothing() {
        assertNull(AndroidQrImageDecoder().decode(ByteArray(0)))
        assertNull(AndroidQrImageDecoder().decode(byteArrayOf(1, 2, 3, 4)))
    }
}
