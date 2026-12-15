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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.AudioLines
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.ChevronUp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.QrCode
import com.composables.icons.lucide.Share2
import com.composables.icons.lucide.X
import com.composeunstyled.Text
import com.composeunstyled.theme.Theme
import dev.bellville.hymnbook.core.events.ServiceEvent
import dev.bellville.hymnbook.core.events.formatLongDate
import dev.bellville.hymnbook.core.model.SongRef
import dev.bellville.hymnbook.core.songs.HymnSearch
import dev.bellville.hymnbook.core.songs.SongListEntry
import dev.bellville.hymnbook.core.songs.displayTitle
import dev.bellville.hymnbook.designsystem.accentText
import dev.bellville.hymnbook.designsystem.bodySmall
import dev.bellville.hymnbook.designsystem.caption
import dev.bellville.hymnbook.designsystem.colors
import dev.bellville.hymnbook.designsystem.components.Button
import dev.bellville.hymnbook.designsystem.components.ButtonSize
import dev.bellville.hymnbook.designsystem.components.IconButton
import dev.bellville.hymnbook.designsystem.components.Surface
import dev.bellville.hymnbook.designsystem.heading
import dev.bellville.hymnbook.designsystem.text
import dev.bellville.hymnbook.designsystem.textSecondary
import dev.bellville.hymnbook.designsystem.textTertiary
import dev.bellville.hymnbook.designsystem.typography
import dev.bellville.hymnbook.ui.AppViewModel
import dev.bellville.hymnbook.ui.LocalWords
import dev.bellville.hymnbook.ui.Route
import dev.bellville.hymnbook.ui.components.EmptyState
import dev.bellville.hymnbook.ui.components.NumberBadge
import dev.bellville.hymnbook.ui.components.ScreenHeader
import dev.bellville.hymnbook.ui.components.ToastHostState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** A planned service: its day, time and note, and the ordered hymns in the order they will be sung. */
@Composable
fun ServiceDetailScreen(app: AppViewModel, route: Route.Service, toast: ToastHostState) {
    val words = LocalWords.current
    val state by app.eventsState.collectAsStateWithLifecycle()
    val catalogue by app.catalogueState.collectAsStateWithLifecycle()
    val service = state.byId(route.eventId)

    if (service == null) {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader(title = words.servicesTitle, onBack = { app.back() })
            EmptyState(title = words.servicesEmpty, hint = words.servicesEmptyHint)
        }
        return
    }

    val resolved: List<Pair<SongListEntry, SongRef?>> =
        service.songs.map { entry -> entry to HymnSearch.find(catalogue.installed, entry.bundleUuid, entry.songUuid) }
    val playable = resolved.mapNotNull { it.second }
    val date = service.civilDate
    val whenText = listOfNotNull(date?.let { formatLongDate(it) } ?: service.date, service.time).joinToString(" · ")

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            title = service.name,
            subtitle = whenText,
            onBack = { app.back() },
            trailing = {
                IconButton(
                    icon = Lucide.Share2,
                    contentDescription = words.shareList,
                    onClick = { app.shareService(service, playable) },
                    enabled = playable.isNotEmpty(),
                )
                IconButton(
                    icon = Lucide.Pencil,
                    contentDescription = words.editService,
                    onClick = { app.navigate(Route.ServiceEditor(service.id)) },
                )
            },
        )

        if (service.note.isNotBlank()) {
            Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                Text(
                    service.note.trim(),
                    style = Theme[typography][bodySmall],
                    color = Theme[colors][textSecondary],
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (resolved.isEmpty()) {
                EmptyState(
                    title = words.serviceSongsEmpty,
                    hint = words.serviceSongsEmptyHint,
                    icon = Lucide.AudioLines,
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    itemsIndexed(
                        resolved,
                        key = { _, (entry, _) -> "${entry.bundleUuid}:${entry.songUuid}" },
                    ) { index, (entry, ref) ->
                        ServiceSongRow(
                            ref = ref,
                            canMoveUp = index > 0,
                            canMoveDown = index < resolved.size - 1,
                            onOpen = { ref?.let { app.navigate(Route.Song(it.bundle.uuid, it.song.uuid)) } },
                            onMoveUp = { app.moveServiceSong(service.id, index, -1) },
                            onMoveDown = { app.moveServiceSong(service.id, index, 1) },
                            onRemove = {
                                app.removeSongFromService(service.id, entry)
                                toast.show(words.songRemovedFromService)
                            },
                        )
                    }
                }
            }
        }

        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                text = words.showQrCode,
                onClick = { app.navigate(Route.ServiceQr(service.id)) },
                modifier = Modifier.fillMaxWidth(),
                variant = dev.bellville.hymnbook.designsystem.components.ButtonVariant.Outline,
                size = ButtonSize.Large,
                leadingIcon = Lucide.QrCode,
            )
            Button(
                text = if (resolved.isEmpty()) words.addHymns else words.addMoreHymns,
                onClick = { app.navigate(Route.ServicePicker(service.id)) },
                modifier = Modifier.fillMaxWidth(),
                variant = dev.bellville.hymnbook.designsystem.components.ButtonVariant.Primary,
                size = ButtonSize.Large,
                leadingIcon = Lucide.Plus,
            )
        }
    }
}

@Composable
private fun ServiceSongRow(
    ref: SongRef?,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onOpen: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
) {
    val words = LocalWords.current
    Surface(Modifier.fillMaxWidth().clickable(enabled = ref != null, onClick = onOpen)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NumberBadge(ref?.song?.number)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                if (ref != null) {
                    Text(ref.song.displayTitle(), style = Theme[typography][heading], color = Theme[colors][text], maxLines = 2)
                    Text(ref.bundle.name, style = Theme[typography][caption], color = Theme[colors][textTertiary], maxLines = 1)
                } else {
                    Text("Hymn no longer installed", style = Theme[typography][heading], color = Theme[colors][textTertiary], maxLines = 2)
                }
            }
            IconButton(Lucide.ChevronUp, "Move up", onClick = onMoveUp, enabled = canMoveUp, iconSize = 18.dp)
            IconButton(Lucide.ChevronDown, "Move down", onClick = onMoveDown, enabled = canMoveDown, iconSize = 18.dp)
            IconButton(Lucide.X, words.remove, onClick = onRemove, iconSize = 18.dp)
        }
    }
}
