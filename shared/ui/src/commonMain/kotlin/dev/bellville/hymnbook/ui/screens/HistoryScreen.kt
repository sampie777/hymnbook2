package dev.bellville.hymnbook.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.History
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Trash2
import com.composeunstyled.Text
import com.composeunstyled.theme.Theme
import dev.bellville.hymnbook.core.history.relativeTime
import dev.bellville.hymnbook.core.model.SongRef
import dev.bellville.hymnbook.core.songs.HymnSearch
import dev.bellville.hymnbook.core.songs.displayTitle
import dev.bellville.hymnbook.core.util.currentTimeMillis
import dev.bellville.hymnbook.designsystem.caption
import dev.bellville.hymnbook.designsystem.colors
import dev.bellville.hymnbook.designsystem.components.IconButton
import dev.bellville.hymnbook.designsystem.components.Surface
import dev.bellville.hymnbook.designsystem.heading
import dev.bellville.hymnbook.designsystem.text
import dev.bellville.hymnbook.designsystem.textTertiary
import dev.bellville.hymnbook.designsystem.typography
import dev.bellville.hymnbook.ui.AppViewModel
import dev.bellville.hymnbook.ui.LocalWords
import dev.bellville.hymnbook.ui.Route
import dev.bellville.hymnbook.ui.components.EmptyState
import dev.bellville.hymnbook.ui.components.NumberBadge
import dev.bellville.hymnbook.ui.components.ScreenHeader
import dev.bellville.hymnbook.ui.countLabel

/** Recently viewed hymns, newest first. */
@Composable
fun HistoryScreen(app: AppViewModel) {
    val words = LocalWords.current
    val catalogue by app.catalogueState.collectAsStateWithLifecycle()
    val history by app.historyState.collectAsStateWithLifecycle()
    val now = remember(history) { currentTimeMillis() }

    val rows = history.entries.mapNotNull { entry ->
        HymnSearch.find(catalogue.installed, entry.bundleUuid, entry.songUuid)?.let { ref -> ref to entry.at }
    }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            title = words.historyTitle,
            subtitle = if (rows.isEmpty()) null else countLabel(rows.size, "hymn"),
            onBack = { app.back() },
            trailing = {
                if (rows.isNotEmpty()) IconButton(Lucide.Trash2, words.clearAll, onClick = { app.clearHistory() })
            },
        )
        if (rows.isEmpty()) {
            EmptyState(title = words.historyEmpty, hint = words.historyEmptyHint, icon = Lucide.History)
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(rows, key = { it.first.key }) { (ref: SongRef, at: Long) ->
                    Surface(
                        Modifier.fillMaxWidth().clickable { app.navigate(Route.Song(ref.bundle.uuid, ref.song.uuid)) },
                    ) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            NumberBadge(ref.song.number)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(ref.song.displayTitle(), style = Theme[typography][heading], color = Theme[colors][text], maxLines = 2)
                                Row {
                                    Text(ref.bundle.name, style = Theme[typography][caption], color = Theme[colors][textTertiary], maxLines = 1)
                                    Text(" · ${relativeTime(at, now)}", style = Theme[typography][caption], color = Theme[colors][textTertiary], maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
