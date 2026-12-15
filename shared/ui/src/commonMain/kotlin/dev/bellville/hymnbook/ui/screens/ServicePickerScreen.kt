package dev.bellville.hymnbook.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Search
import com.composeunstyled.theme.Theme
import dev.bellville.hymnbook.core.events.CivilDate
import dev.bellville.hymnbook.core.songs.SongListEntry
import dev.bellville.hymnbook.designsystem.accentText
import dev.bellville.hymnbook.designsystem.colors
import dev.bellville.hymnbook.designsystem.components.Button
import dev.bellville.hymnbook.designsystem.components.ButtonSize
import dev.bellville.hymnbook.designsystem.components.SegmentedControl
import dev.bellville.hymnbook.designsystem.components.Spinner
import dev.bellville.hymnbook.designsystem.components.TextField
import dev.bellville.hymnbook.designsystem.textTertiary
import dev.bellville.hymnbook.ui.AppViewModel
import dev.bellville.hymnbook.ui.LocalWords
import dev.bellville.hymnbook.ui.Route
import dev.bellville.hymnbook.ui.SearchMode
import dev.bellville.hymnbook.ui.SearchViewModel
import dev.bellville.hymnbook.ui.components.BundleFilterChips
import dev.bellville.hymnbook.ui.components.EmptyState
import dev.bellville.hymnbook.ui.components.HymnResultRow
import dev.bellville.hymnbook.ui.components.NumberKeypad
import dev.bellville.hymnbook.ui.components.ScreenHeader
import dev.bellville.hymnbook.ui.components.ToastHostState
import dev.bellville.hymnbook.ui.countLabel
import org.koin.compose.viewmodel.koinViewModel

/**
 * Pick hymns for a planned service: the same number keypad and text search as the Songs tab, but a
 * tap adds the hymn to the service (or takes it off again once it is there).
 */
@Composable
fun ServicePickerScreen(app: AppViewModel, route: Route.ServicePicker, toast: ToastHostState) {
    val words = LocalWords.current
    val state by app.eventsState.collectAsStateWithLifecycle()
    val catalogue by app.catalogueState.collectAsStateWithLifecycle()
    val settings by app.settings.collectAsStateWithLifecycle()
    val current = settings ?: return
    val service = state.byId(route.eventId)
    // A search view model of its own, so picking for a service leaves the Songs tab's search alone.
    val search: SearchViewModel = koinViewModel(key = "service-picker:${route.eventId}")
    val results by search.results.collectAsStateWithLifecycle()
    val field = rememberTextFieldState()

    LaunchedEffect(search.query) {
        if (field.text.toString() != search.query) field.setTextAndPlaceCursorAtEnd(search.query)
    }
    LaunchedEffect(field) {
        snapshotFlow { field.text.toString() }.collect { text ->
            val cleaned = if (search.mode == SearchMode.Number) text.filter { it.isDigit() }.take(4) else text
            if (cleaned != search.query) search.applyQuery(cleaned)
        }
    }

    val toggle: (dev.bellville.hymnbook.core.model.SongRef) -> Unit = { ref ->
        val inService = service?.hasSong(ref.bundle.uuid, ref.song.uuid) == true
        if (inService) {
            app.removeSongFromService(route.eventId, SongListEntry(ref.bundle.uuid, ref.song.uuid))
            toast.show(words.songRemovedFromService)
        } else {
            app.addSongToService(route.eventId, ref)
            toast.show(words.songAddedToService)
        }
    }

    val today = remember { CivilDate.today() }

    Column(Modifier.fillMaxSize().imePadding()) {
        ScreenHeader(
            title = words.pickerTitle,
            subtitle = service?.let { "${it.name} · ${it.whenLabel(today)} · ${countLabel(it.songs.size, "hymn")}" },
            onBack = { app.back() },
        )
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            SegmentedControl(
                options = listOf(SearchMode.Number, SearchMode.Text),
                selected = search.mode,
                onSelect = { search.chooseMode(it) },
                optionLabel = { if (it == SearchMode.Number) words.searchByNumber else words.searchByText },
            )
            Spacer(Modifier.height(10.dp))
            TextField(
                state = field,
                placeholder = if (search.mode == SearchMode.Number) words.numberPlaceholder else words.textPlaceholder,
                leadingIcon = Lucide.Search,
                clearable = true,
                singleLine = true,
                keyboardOptions = if (search.mode == SearchMode.Number) {
                    KeyboardOptions(keyboardType = KeyboardType.Number)
                } else {
                    KeyboardOptions.Default
                },
            )
            if (catalogue.installed.size > 1) {
                Spacer(Modifier.height(8.dp))
                BundleFilterChips(app, catalogue, current, words.allBundles)
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth().padding(top = 6.dp)) {
            when {
                catalogue.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Spinner() }
                catalogue.installed.isEmpty() -> Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    EmptyState(title = words.noBundles, hint = words.noBundlesHint)
                    Button(words.manageBundles, onClick = { app.navigate(Route.Bundles) }, size = ButtonSize.Medium)
                }
                search.query.isBlank() -> EmptyState(
                    title = if (search.mode == SearchMode.Text) words.searchHintText else words.searchHintNumber,
                    hint = words.pickerEmptyHint,
                    icon = Lucide.Search,
                )
                results.rows.isEmpty() -> EmptyState(title = words.noResults, hint = words.noResultsHint, icon = Lucide.Search)
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(results.rows, key = { it.ref.key }) { row ->
                        val inService = service?.hasSong(row.ref.bundle.uuid, row.ref.song.uuid) == true
                        HymnResultRow(
                            row = row,
                            showBundle = catalogue.installed.size > 1,
                            actionIcon = if (inService) Lucide.Check else Lucide.Plus,
                            actionDescription = if (inService) words.removeFromService else words.addToService,
                            actionTint = if (inService) Theme[colors][accentText] else Theme[colors][textTertiary],
                            onOpen = { toggle(row.ref) },
                            onAction = { toggle(row.ref) },
                        )
                    }
                }
            }
        }

        if (search.mode == SearchMode.Number) {
            NumberKeypad(
                onDigit = { search.press(it) },
                onBackspace = { search.backspace() },
                onClear = { search.clear() },
            )
        }
    }
}
