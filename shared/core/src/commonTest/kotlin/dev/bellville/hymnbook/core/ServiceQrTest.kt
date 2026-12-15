package dev.bellville.hymnbook.core

import dev.bellville.hymnbook.core.events.QrBundle
import dev.bellville.hymnbook.core.events.QrDecode
import dev.bellville.hymnbook.core.events.QrService
import dev.bellville.hymnbook.core.events.QrSong
import dev.bellville.hymnbook.core.events.ServiceEvent
import dev.bellville.hymnbook.core.events.ServiceQr
import dev.bellville.hymnbook.core.songs.SongListEntry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ServiceQrTest {
    private val bundleA = "f89331fb-f2b5-45ec-bef8-e889700379b4"
    private val bundleB = "ee252843-0ea8-4e4c-93d2-923dc2f7dd88"

    private fun uuid(n: Int) = "6678a2b0-0837-42c6-a0a6-${n.toString(16).padStart(12, '0')}"

    private fun serviceWith(songCount: Int): ServiceEvent {
        val songs = (1..songCount).map { i ->
            SongListEntry(if (i % 5 == 0) bundleB else bundleA, uuid(i))
        }
        return ServiceEvent(
            id = "e1",
            name = "Sunday morning service",
            date = "2026-12-20",
            time = "09:00",
            note = "Led by the youth",
            songs = songs,
        )
    }

    private fun abbreviations(uuid: String): String = when (uuid) {
        bundleA -> "DH"
        bundleB -> "Ps."
        else -> ""
    }

    @Test
    fun `fifteen hymns and the event details fit one QR payload`() {
        val event = serviceWith(15)
        val encoded = ServiceQr.encode(event, ::abbreviations)
        assertTrue(encoded.startsWith("HBK1:"), encoded.take(10))
        // Around 500 characters: a QR version 14-15 code at error correction M, not a dense v40 one.
        assertTrue(encoded.length <= 560, "15 hymns encoded to ${encoded.length} chars")
        assertTrue(encoded.length > 300, "unexpectedly small: ${encoded.length}")
        // Only the QR alphanumeric alphabet (plus the prefix) so the encoder packs it densely.
        assertTrue(Regex("^[A-Z0-9 $%*+\\-./:]+$").matches(encoded), "non-alphanumeric characters in $encoded")

        val decoded = assertIs<QrDecode.Ok>(ServiceQr.decode(encoded))
        assertEquals(event.name, decoded.service.name)
        assertEquals(event.date, decoded.service.date)
        assertEquals(event.time, decoded.service.time)
        assertEquals(event.note, decoded.service.note)
        assertEquals(listOf(QrBundle(bundleA, "DH"), QrBundle(bundleB, "Ps.")), decoded.service.bundles)
        assertEquals(event.songs.map { QrSong(it.bundleUuid, it.songUuid) }, decoded.service.songs)
        // And back to an event that behaves like the original.
        val rebuilt = decoded.service.toEvent("new-id")
        assertEquals(event.songs, rebuilt.songs)
        assertEquals(event.copy(id = "new-id"), rebuilt)
    }

    @Test
    fun `thirty hymns still fit comfortably under a thousand characters`() {
        val encoded = ServiceQr.encode(serviceWith(30), ::abbreviations)
        assertTrue(encoded.length <= 1000, "30 hymns encoded to ${encoded.length} chars")
        assertIs<QrDecode.Ok>(ServiceQr.decode(encoded))
    }

    @Test
    fun `a bundle uuid is stored once however many hymns come from it`() {
        val oneBundle = (1..15).map { SongListEntry(bundleA, uuid(it)) }
        val twoBundles = (1..15).map { SongListEntry(if (it > 10) bundleB else bundleA, uuid(it)) }
        val few = ServiceQr.encode(ServiceEvent("e", "S", "2026-12-20", songs = oneBundle), ::abbreviations)
        val more = ServiceQr.encode(ServiceEvent("e", "S", "2026-12-20", songs = twoBundles), ::abbreviations)
        // 5 extra songs in a second bundle cost 5 * 18 bytes of base45 plus the bundle row: about 150 chars.
        assertTrue(more.length > few.length)
        assertTrue(more.length - few.length < 220, "second bundle cost ${more.length - few.length} chars")
    }

    @Test
    fun `no time and no note round trip, and unicode survives`() {
        val event = ServiceEvent(
            id = "e1",
            name = "Paasfeesdiens – mét liede",
            date = "2026-04-05",
            time = null,
            note = "Ds. Van der Merwe; koor sing",
            songs = listOf(SongListEntry(bundleA, uuid(1))),
        )
        val decoded = assertIs<QrDecode.Ok>(ServiceQr.decode(ServiceQr.encode(event)))
        assertEquals(event.name, decoded.service.name)
        assertEquals(null, decoded.service.time)
        assertEquals(event.note, decoded.service.note)
    }

    @Test
    fun `a service with no hymns still encodes its details`() {
        val event = ServiceEvent(id = "e", name = "Youth service", date = "2026-12-24", time = "18:30")
        val decoded = assertIs<QrDecode.Ok>(ServiceQr.decode(ServiceQr.encode(event)))
        assertEquals("Youth service", decoded.service.name)
        assertEquals("18:30", decoded.service.time)
        assertTrue(decoded.service.songs.isEmpty())
        assertTrue(decoded.service.bundles.isEmpty())
    }

    @Test
    fun `non-uuid identifiers fall back to strings`() {
        val event = ServiceEvent(
            id = "e",
            name = "Custom",
            date = "2026-12-20",
            songs = listOf(SongListEntry("my-bundle", "song-42")),
        )
        val decoded = assertIs<QrDecode.Ok>(ServiceQr.decode(ServiceQr.encode(event) { "Custom bundle" }))
        assertEquals("my-bundle", decoded.service.bundles.single().uuid)
        assertEquals("Custom bundle", decoded.service.bundles.single().abbreviation)
        assertEquals("song-42", decoded.service.songs.single().songUuid)
    }

    @Test
    fun `a damaged code is rejected instead of importing garbage`() {
        val encoded = ServiceQr.encode(serviceWith(15), ::abbreviations)
        // Change one character in the body: the checksum must catch it.
        val body = encoded.removePrefix("HBK1:")
        val flipped = body.mapIndexed { i, c -> if (i == body.length / 2) (if (c == 'A') 'B' else 'A') else c }.joinToString("")
        assertIs<QrDecode.Corrupt>(ServiceQr.decode("HBK1:$flipped"))
        assertIs<QrDecode.Corrupt>(ServiceQr.decode(encoded.dropLast(3)))
        assertIs<QrDecode.Corrupt>(ServiceQr.decode("HBK1:!!!notbase45!!!"))
        assertIs<QrDecode.Corrupt>(ServiceQr.decode("HBK1:A"))
    }

    @Test
    fun `other QR codes are not treated as service codes`() {
        assertIs<QrDecode.NotHymnbook>(ServiceQr.decode("https://example.com"))
        assertIs<QrDecode.NotHymnbook>(ServiceQr.decode("WIFI:S:home;T:WPA;;"))
        val future = assertIs<QrDecode.UnsupportedVersion>(ServiceQr.decode("HBK9:abc"))
        assertEquals("9", future.version)
    }
}
