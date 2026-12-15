package dev.bellville.hymnbook.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.ChevronUp
import com.composables.icons.lucide.ListChecks
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.X
import com.composeunstyled.Text
import com.composeunstyled.theme.Theme
import dev.bellville.hymnbook.core.model.SongRef
import dev.bellville.hymnbook.core.songs.HymnSearch
import dev.bellville.hymnbook.core.songs.SongListEntry
import dev.bellville.hymnbook.core.songs.displayTitle
import dev.bellville.hymnbook.designsystem.caption
import dev.bellville.hymnbook.designsystem.colors
import dev.bellville.hymnbook.designsystem.components.Button
import dev.bellville.hymnbook.designsystem.components.ButtonSize
import dev.bellville.hymnbook.designsystem.components.ButtonVariant
import dev.bellville.hymnbook.designsystem.components.Dialog
import dev.bellville.hymnbook.designsystem.components.IconButton
import dev.bellville.hymnbook.designsystem.components.Surface
import dev.bellville.hymnbook.designsystem.heading
import dev.bellville.hymnbook.designsystem.text
import dev.bellville.hymnbook.designsystem.textTertiary
import dev.bellville.hymnbook.designsystem.typography
import dev.bellville.hymnbook.ui.AppViewModel
import dev.bellville.hymnbook.ui.LocalWords
import dev.bellville.hymnbook.ui.Route
import dev.bellville.hymnbook.ui.Tab
import dev.bellville.hymnbook.ui.components.EmptyState
import dev.bellville.hymnbook.ui.components.NumberBadge
import dev.bellville.hymnbook.ui.components.ScreenHeader
import dev.bellville.hymnbook.ui.components.ToastHostState
import dev.bellville.hymnbook.ui.countLabel

/** The "My list" tab: hymns the user keeps in order for a service. */
@Composable
fun SongListScreen(app: AppViewModel, toast: ToastHostState) {
    val words = LocalWords.current
    val catalogue by app.catalogueState.collectAsStateWithLifecycle()
    val list by app.songListState.collectAsStateWithLifecycle()
    var confirmClear by remember { mutableStateOf(false) }

    val rows = list.entries.mapIndexed { index, entry -> IndexedEntry(index, entry, HymnSearch.find(catalogue.installed, entry.bundleUuid, entry.songUuid)) }

    if (confirmClear) {
        Dialog(
            visible = true,
            onDismissRequest = { confirmClear = false },
            title = words.clearListQuestion,
            message = words.clearListMessage,
            actions = {
                Button(words.cancel, onClick = { confirmClear = false }, variant = ButtonVariant.Ghost, size = ButtonSize.Small)
                Button(
                    words.clear,
                    onClick = { app.clearList(); confirmClear = false },
                    variant = ButtonVariant.Danger,
                    size = ButtonSize.Small,
                )
            },
        )
    }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            title = words.listTitle,
            subtitle = if (rows.isEmpty()) null else countLabel(rows.size, "hymn"),
            trailing = {
                if (rows.isNotEmpty()) {
                    IconButton(Lucide.Trash2, words.clearAll, onClick = { confirmClear = true })
                }
            },
        )
        if (rows.isEmpty()) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(40.dp))
                EmptyState(title = words.listEmpty, hint = words.listEmptyHint, icon = Lucide.ListChecks)
                Button(words.findHymns, onClick = { app.switchTab(Tab.Songs) }, size = ButtonSize.Medium)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(rows, key = { "${it.index}:${it.entry.bundleUuid}:${it.entry.songUuid}" }) { row ->
                    ListItemRow(
                        row = row,
                        canMoveUp = row.index > 0,
                        canMoveDown = row.index < rows.size - 1,
                        onOpen = { row.ref?.let { app.navigate(Route.Song(it.bundle.uuid, it.song.uuid)) } },
                        onMoveUp = { app.moveListItem(row.index, -1) },
                        onMoveDown = { app.moveListItem(row.index, 1) },
                        onRemove = {
                            if (row.ref != null) app.removeFromList(row.ref) else app.removeListItem(row.entry)
                        },
                    )
                }
            }
        }
    }
}

private data class IndexedEntry(val index: Int, val entry: SongListEntry, val ref: SongRef?)

@Composable
private fun ListItemRow(
    row: IndexedEntry,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onOpen: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
) {
    val words = LocalWords.current
    Surface(Modifier.fillMaxWidth().clickable(enabled = row.ref != null, onClick = onOpen)) {
        Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            NumberBadge(row.ref?.song?.number)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                if (row.ref != null) {
                    Text(row.ref.song.displayTitle(), style = Theme[typography][heading], color = Theme[colors][text], maxLines = 2)
                    Text(row.ref.bundle.name, style = Theme[typography][caption], color = Theme[colors][textTertiary], maxLines = 1)
                } else {
                    Text("Hymn no longer installed", style = Theme[typography][heading], color = Theme[colors][textTertiary], maxLines = 2)
                    Text(words.remove, style = Theme[typography][caption], color = Theme[colors][textTertiary], maxLines = 1)
                }
            }
            IconButton(Lucide.ChevronUp, "Move up", onClick = onMoveUp, enabled = canMoveUp, iconSize = 18.dp)
            IconButton(Lucide.ChevronDown, "Move down", onClick = onMoveDown, enabled = canMoveDown, iconSize = 18.dp)
            IconButton(Lucide.X, words.remove, onClick = onRemove, iconSize = 18.dp)
        }
    }
}
