package dev.bellville.hymnbook.core.events

import dev.bellville.hymnbook.core.songs.SongListEntry

/** A bundle as carried in a service QR code: its uuid (what matching uses) and its short name (for people). */
data class QrBundle(val uuid: String, val abbreviation: String = "")

data class QrSong(val bundleUuid: String, val songUuid: String)

/** The decoded content of a service QR code: everything needed to recreate the service on another phone. */
data class QrService(
    val name: String,
    val date: String,
    val time: String? = null,
    val note: String = "",
    val bundles: List<QrBundle> = emptyList(),
    val songs: List<QrSong> = emptyList(),
) {
    fun toEvent(id: String): ServiceEvent = ServiceEvent(
        id = id,
        name = name,
        date = date,
        time = time,
        note = note,
        songs = songs.map { SongListEntry(it.bundleUuid, it.songUuid) }.distinct(),
    )
}

sealed interface QrDecode {
    data class Ok(val service: QrService) : QrDecode
    /** The text is not a Hymnbook service code at all (an ordinary URL, a wifi code, …). */
    data object NotHymnbook : QrDecode
    data class UnsupportedVersion(val version: String) : QrDecode
    data class Corrupt(val reason: String) : QrDecode
}

/**
 * The service QR code schema, `HBK1:` + base45 of a compact binary payload.
 *
 * Layout (all integers are unsigned LEB128 varints):
 *   byte     format (1)
 *   string   service name              (varint length + UTF-8)
 *   string   date                      (ISO yyyy-mm-dd)
 *   varint   time                      (0 = no time, else minutes since midnight + 1)
 *   string   note                      (may be empty)
 *   varint   bundle count, then each:  id (1 byte kind: 0 = 16 raw uuid bytes, 1 = UTF-8 string)
 *                                      + string abbreviation
 *   varint   song count, then each:    varint bundle index + id (same kind + bytes)
 *   2 bytes  checksum (FNV-1a 32 truncated to 16 bits, big-endian)
 *
 * A song is its bundle's uuid plus the song's uuid: both are 128-bit UUIDs, stored as raw 16 bytes
 * (36 characters as text). A bundle's uuid is written once and each hymn carries a one-byte index into
 * that table, so fifteen hymns over one bundle come to about 330 bytes — roughly 500 base45 characters,
 * a QR code around version 14 at error-correction M. base45 uses only the QR alphanumeric alphabet, so
 * the encoder packs two characters per 11 bits instead of one byte per 8.
 */
object ServiceQr {
    const val PREFIX = "HBK1:"
    private const val FORMAT = 1
    private const val MAX_TEXT = 20_000

    /** Encodes [event] for a QR code. [bundleAbbreviation] names each bundle for the import dialog. */
    fun encode(event: ServiceEvent, bundleAbbreviation: (String) -> String = { "" }): String {
        val bundleUuids = event.songs.map { it.bundleUuid }.distinct()
        val bundleIndex = bundleUuids.withIndex().associate { (index, uuid) -> uuid to index }
        val out = ByteWriter()
        out.u8(FORMAT.toByte())
        out.string(event.name)
        out.string(event.date)
        out.varint(timeToMinutes(event.time)?.let { it + 1 } ?: 0)
        out.string(event.note)
        out.varint(bundleUuids.size)
        for (uuid in bundleUuids) {
            out.id(uuid)
            out.string(bundleAbbreviation(uuid))
        }
        out.varint(event.songs.size)
        for (song in event.songs) {
            out.varint(bundleIndex.getValue(song.bundleUuid))
            out.id(song.songUuid)
        }
        val payload = out.bytes()
        val checksum = fnv1a16(payload)
        val withChecksum = payload + byteArrayOf((checksum ushr 8).toByte(), checksum.toByte())
        return PREFIX + Base45.encode(withChecksum)
    }

    fun decode(text: String): QrDecode {
        val trimmed = text.trim()
        if (trimmed.length > MAX_TEXT) return QrDecode.Corrupt("Code is too long")
        val prefix = Regex("^HBK(\\d+):").find(trimmed) ?: return QrDecode.NotHymnbook
        val version = prefix.groupValues[1]
        if (version != "1") return QrDecode.UnsupportedVersion(version)
        val body = trimmed.substring(prefix.value.length)
        val bytes = Base45.decode(body) ?: return QrDecode.Corrupt("Not valid base45 data")
        if (bytes.size < 3) return QrDecode.Corrupt("Payload is too short")
        val payload = bytes.copyOfRange(0, bytes.size - 2)
        val expected = ((bytes[bytes.size - 2].toInt() and 0xFF) shl 8) or (bytes[bytes.size - 1].toInt() and 0xFF)
        if (fnv1a16(payload) != expected) return QrDecode.Corrupt("Checksum mismatch")
        val reader = ByteReader(payload)
        return try {
            val format = reader.u8().toInt() and 0xFF
            if (format != FORMAT) return QrDecode.Corrupt("Unsupported payload format $format")
            val name = reader.string()
            val date = reader.string()
            val timeCode = reader.varint()
            val note = reader.string()
            val bundleCount = reader.varint()
            if (bundleCount > MAX_ITEMS) return QrDecode.Corrupt("Too many bundles")
            val bundles = ArrayList<QrBundle>(bundleCount)
            repeat(bundleCount) {
                val uuid = reader.id()
                val abbreviation = reader.string()
                bundles += QrBundle(uuid, abbreviation)
            }
            val songCount = reader.varint()
            if (songCount > MAX_ITEMS) return QrDecode.Corrupt("Too many hymns")
            val songs = ArrayList<QrSong>(songCount)
            repeat(songCount) {
                val index = reader.varint()
                if (index !in bundles.indices) return QrDecode.Corrupt("Hymn points at a missing bundle")
                songs += QrSong(bundles[index].uuid, reader.id())
            }
            if (!reader.atEnd()) return QrDecode.Corrupt("Unexpected trailing data")
            if (CivilDate.parse(date) == null) return QrDecode.Corrupt("Invalid date")
            val time = when {
                timeCode == 0 -> null
                timeCode - 1 in 0 until 24 * 60 -> minutesToTime(timeCode - 1)
                else -> return QrDecode.Corrupt("Invalid time")
            }
            if (name.isBlank()) return QrDecode.Corrupt("Missing service name")
            QrDecode.Ok(QrService(name = name, date = date, time = time, note = note, bundles = bundles, songs = songs))
        } catch (e: IllegalArgumentException) {
            QrDecode.Corrupt(e.message ?: "Malformed payload")
        } catch (e: IndexOutOfBoundsException) {
            QrDecode.Corrupt("Payload ended early")
        }
    }

    private const val MAX_ITEMS = 500

    private fun timeToMinutes(time: String?): Int? {
        val normalised = time?.let(::normalizeTime) ?: return null
        val (h, m) = normalised.split(':').map { it.toInt() }
        return h * 60 + m
    }

    private fun minutesToTime(total: Int): String =
        (total / 60).toString().padStart(2, '0') + ":" + (total % 60).toString().padStart(2, '0')

    private fun fnv1a16(bytes: ByteArray): Int {
        var hash = -2128831035 // 0x811C9DC5
        for (byte in bytes) {
            hash = hash xor (byte.toInt() and 0xFF)
            hash *= 16777619
        }
        return ((hash ushr 16) xor hash) and 0xFFFF
    }
}

private const val UUID_BYTES = 16
private const val ID_UUID: Byte = 0
private const val ID_STRING: Byte = 1

/** Growable byte buffer with the few primitives the payload needs. */
private class ByteWriter {
    private val out = ArrayList<Byte>(256)

    fun u8(value: Byte) {
        out += value
    }

    fun varint(value: Int) {
        require(value >= 0) { "Negative varint" }
        var v = value
        while (true) {
            if (v < 0x80) {
                out += v.toByte()
                return
            }
            out += ((v and 0x7F) or 0x80).toByte()
            v = v ushr 7
        }
    }

    fun string(value: String) {
        val bytes = value.toByteArray(Charsets.UTF_8)
        varint(bytes.size)
        for (b in bytes) out += b
    }

    fun id(value: String) {
        val uuid = parseUuid(value)
        if (uuid != null) {
            out += ID_UUID
            for (b in uuid) out += b
        } else {
            out += ID_STRING
            string(value)
        }
    }

    fun bytes(): ByteArray = out.toByteArray()
}

private class ByteReader(private val bytes: ByteArray) {
    private var pos = 0

    fun atEnd(): Boolean = pos == bytes.size

    fun u8(): Byte {
        require(pos < bytes.size) { "Payload ended early" }
        return bytes[pos++]
    }

    fun varint(): Int {
        var result = 0
        var shift = 0
        while (true) {
            require(shift <= 28) { "Varint too long" }
            val b = u8().toInt() and 0xFF
            result = result or ((b and 0x7F) shl shift)
            if (b and 0x80 == 0) return result
            shift += 7
        }
    }

    fun string(): String {
        val length = varint()
        require(length <= bytes.size - pos) { "Length runs past the payload" }
        val text = bytes.decodeToString(pos, pos + length)
        pos += length
        return text
    }

    fun id(): String {
        return when (u8()) {
            ID_UUID -> {
                require(pos + UUID_BYTES <= bytes.size) { "Payload ended early" }
                val uuid = bytes.copyOfRange(pos, pos + UUID_BYTES)
                pos += UUID_BYTES
                formatUuid(uuid)
            }
            ID_STRING -> string()
            else -> throw IllegalArgumentException("Unknown id kind")
        }
    }
}

private fun parseUuid(text: String): ByteArray? {
    val hex = text.replace("-", "")
    if (hex.length != 32) return null
    val out = ByteArray(16)
    for (i in 0 until 16) {
        val hi = hexDigit(hex[i * 2])
        val lo = hexDigit(hex[i * 2 + 1])
        if (hi < 0 || lo < 0) return null
        out[i] = ((hi shl 4) or lo).toByte()
    }
    return out
}

private fun hexDigit(c: Char): Int = when (c) {
    in '0'..'9' -> c - '0'
    in 'a'..'f' -> c - 'a' + 10
    in 'A'..'F' -> c - 'A' + 10
    else -> -1
}

private fun formatUuid(bytes: ByteArray): String {
    val digits = "0123456789abcdef"
    val hex = buildString(32) {
        for (b in bytes) {
            val v = b.toInt() and 0xFF
            append(digits[v ushr 4])
            append(digits[v and 0x0F])
        }
    }
    return "${hex.substring(0, 8)}-${hex.substring(8, 12)}-${hex.substring(12, 16)}-${hex.substring(16, 20)}-${hex.substring(20)}"
}

/** base45 (RFC 9285): the QR alphanumeric alphabet, two bytes packed into three characters. */
object Base45 {
    private const val ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ \$%*+-./:"
    private val index = IntArray(128) { -1 }.apply {
        ALPHABET.forEachIndexed { i, c -> this[c.code] = i }
    }

    fun encode(bytes: ByteArray): String = buildString((bytes.size / 2) * 3 + 2) {
        var i = 0
        while (i + 1 < bytes.size) {
            val value = ((bytes[i].toInt() and 0xFF) shl 8) or (bytes[i + 1].toInt() and 0xFF)
            append(ALPHABET[value % 45])
            append(ALPHABET[(value / 45) % 45])
            append(ALPHABET[value / 2025])
            i += 2
        }
        if (i < bytes.size) {
            val value = bytes[i].toInt() and 0xFF
            append(ALPHABET[value % 45])
            append(ALPHABET[value / 45])
        }
    }

    fun decode(text: String): ByteArray? {
        if (text.length % 3 == 1) return null
        val out = ArrayList<Byte>(text.length / 3 * 2 + 1)
        var i = 0
        while (i < text.length) {
            val remaining = text.length - i
            if (remaining >= 3) {
                val c = charValue(text[i]) ?: return null
                val d = charValue(text[i + 1]) ?: return null
                val e = charValue(text[i + 2]) ?: return null
                val value = c + d * 45 + e * 2025
                if (value >= 65536) return null
                out += (value ushr 8).toByte()
                out += (value and 0xFF).toByte()
                i += 3
            } else {
                val c = charValue(text[i]) ?: return null
                val d = charValue(text[i + 1]) ?: return null
                val value = c + d * 45
                if (value >= 256) return null
                out += value.toByte()
                i += 2
            }
        }
        return out.toByteArray()
    }

    private fun charValue(c: Char): Int? = if (c.code < 128) index[c.code].takeIf { it >= 0 } else null
}
