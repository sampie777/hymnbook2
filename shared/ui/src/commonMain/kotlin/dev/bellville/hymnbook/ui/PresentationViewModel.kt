package dev.bellville.hymnbook.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.bellville.hymnbook.core.catalogue.CatalogueSession
import dev.bellville.hymnbook.core.model.SongRef
import dev.bellville.hymnbook.core.songs.HymnSearch
import dev.bellville.hymnbook.core.songs.clampVerseIndex
import dev.bellville.hymnbook.core.songs.nextVerseIndex
import dev.bellville.hymnbook.core.songs.previousVerseIndex
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** The sing-along screen: one hymn and the verse currently up on the big type. */
class PresentationViewModel(
    key: SongKey,
    catalogue: CatalogueSession,
) : ViewModel() {

    val ref: StateFlow<SongRef?> = catalogue.state
        .map { HymnSearch.find(it.installed, key.bundleUuid, key.songUuid) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    var index by mutableIntStateOf(0)
        private set

    fun noteCount(count: Int) {
        index = clampVerseIndex(index, count)
    }

    fun next(count: Int) {
        index = nextVerseIndex(index, count)
    }

    fun previous(count: Int) {
        index = previousVerseIndex(index, count)
    }

    fun jumpTo(target: Int, count: Int) {
        index = clampVerseIndex(target, count)
    }
}
