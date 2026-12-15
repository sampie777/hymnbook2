package dev.bellville.hymnbook.core.model

import kotlinx.serialization.Serializable

/**
 * The song models, shaped after the hymnbook server's JSON (jschedule.sajansen.nl).
 * Every field the app does not use is ignored on decode, and every field has a default so a
 * server that omits one (or sends null) still decodes.
 */

@Serializable
data class Verse(
    val name: String = "",
    val content: String = "",
    val language: String = "",
    val index: Int = 0,
    val uuid: String = "",
)

@Serializable
data class SongMetadata(
    val type: String = "",
    val value: String = "",
) {
    companion object {
        const val ALTERNATIVE_TITLE = "AlternativeTitle"
        const val AUTHOR = "Author"
        const val COPYRIGHT = "Copyright"
        const val YEAR = "Year"
        const val TEXT_SOURCE = "TextSource"
        const val SCRIPTURE_REFERENCE = "ScriptureReference"
        const val SUPERSCRIPTION = "Superscription"
    }
}

@Serializable
data class Melody(
    val name: String = "",
    val melody: String = "",
    val uuid: String = "",
)

@Serializable
data class Song(
    val id: Long = 0,
    val uuid: String = "",
    val name: String = "",
    val number: Int? = null,
    val language: String = "",
    val author: String = "",
    val copyright: String = "",
    val verses: List<Verse> = emptyList(),
    val metadata: List<SongMetadata> = emptyList(),
    val abcMelodies: List<Melody> = emptyList(),
    val modifiedAt: String = "",
) {
    fun metadataValues(type: String): List<String> =
        metadata.filter { it.type == type }.map { it.value }.filter { it.isNotBlank() }

    fun allAuthors(): List<String> =
        (metadataValues(SongMetadata.AUTHOR) + author.takeIf { it.isNotBlank() }.orEmpty().let { listOf(it) })
            .filter { it.isNotBlank() }
            .distinct()
}

/** A bundle as the catalogue lists it: no songs, just what the picker and updates need. */
@Serializable
data class BundleSummary(
    val uuid: String = "",
    val abbreviation: String = "",
    val name: String = "",
    val language: String = "",
    val author: String = "",
    val copyright: String = "",
    val size: Int = 0,
    val hash: String = "",
    val visible: Boolean = true,
)

/** An installed (or downloaded) collection of songs. */
@Serializable
data class SongBundle(
    val uuid: String = "",
    val abbreviation: String = "",
    val name: String = "",
    val language: String = "",
    val author: String = "",
    val copyright: String = "",
    val size: Int = 0,
    val hash: String = "",
    val visible: Boolean = true,
    val songs: List<Song> = emptyList(),
) {
    fun summary(): BundleSummary = BundleSummary(
        uuid = uuid,
        abbreviation = abbreviation,
        name = name,
        language = language,
        author = author,
        copyright = copyright,
        size = size,
        hash = hash,
        visible = visible,
    )

    /** Songs the bundle holds; a bundle listed but never downloaded reports the server's count. */
    val songCount: Int get() = if (songs.isNotEmpty()) songs.size else size
}

/** One item of the server's list of bundle hashes, used to see which installed bundles are stale. */
@Serializable
data class BundleUpdate(
    val uuid: String = "",
    val hash: String = "",
)

/** The server wraps every answer as `{"content": ..., "type": "SUCCESS"}`. */
@Serializable
data class ApiEnvelope<T>(
    val content: T? = null,
    val type: String = "",
    val error: String? = null,
)

/** A song together with the bundle it was found in: a song's uuid is only unique inside its bundle. */
data class SongRef(
    val bundle: SongBundle,
    val song: Song,
) {
    val key: String get() = "${bundle.uuid}:${song.uuid}"

    companion object {
        fun keyOf(bundleUuid: String, songUuid: String): String = "$bundleUuid:$songUuid"
    }
}
