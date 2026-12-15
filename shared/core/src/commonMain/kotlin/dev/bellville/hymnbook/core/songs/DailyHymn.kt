package dev.bellville.hymnbook.core.songs

import dev.bellville.hymnbook.core.model.SongBundle
import dev.bellville.hymnbook.core.model.SongRef

/**
 * One hymn for the day, picked from everything installed. The same day gives the same hymn on every
 * device (the pick is a pure function of the UTC day and the sorted song list), and it changes when
 * the day does.
 */
object DailyHymn {
    private const val DAY_MILLIS = 86_400_000L
    private const val MIX = 2_654_435_761L

    fun epochDay(now: Long): Long = now.floorDiv(DAY_MILLIS)

    fun pick(bundles: Collection<SongBundle>, now: Long): SongRef? {
        val songs = HymnSearch.all(bundles)
        if (songs.isEmpty()) return null
        val mixed = epochDay(now) * MIX
        val size = songs.size.toLong()
        val index = (((mixed % size) + size) % size).toInt()
        return songs[index]
    }
}
