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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.CloudDownload
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Search
import com.composeunstyled.Text
import com.composeunstyled.UnstyledIcon
import com.composeunstyled.theme.Theme
import dev.bellville.hymnbook.core.model.SongRef
import dev.bellville.hymnbook.core.settings.AppSettings
import dev.bellville.hymnbook.core.songs.DailyHymn
import dev.bellville.hymnbook.core.songs.displayTitle
import dev.bellville.hymnbook.core.util.currentTimeMillis
import dev.bellville.hymnbook.designsystem.accentText
import dev.bellville.hymnbook.designsystem.caption
import dev.bellville.hymnbook.designsystem.colors
import dev.bellville.hymnbook.designsystem.components.Button
import dev.bellville.hymnbook.designsystem.components.ButtonSize
import dev.bellville.hymnbook.designsystem.components.IconButton
import dev.bellville.hymnbook.designsystem.components.SegmentedControl
import dev.bellville.hymnbook.designsystem.components.Spinner
import dev.bellville.hymnbook.designsystem.components.Surface
import dev.bellville.hymnbook.designsystem.components.TextField
import dev.bellville.hymnbook.designsystem.eyebrow
import dev.bellville.hymnbook.designsystem.heading
import dev.bellville.hymnbook.designsystem.radii
import dev.bellville.hymnbook.designsystem.radiusLarge
import dev.bellville.hymnbook.designsystem.text
import dev.bellville.hymnbook.designsystem.textTertiary
import dev.bellville.hymnbook.designsystem.typography
import dev.bellville.hymnbook.ui.AppViewModel
import dev.bellville.hymnbook.ui.LocalWords
import dev.bellville.hymnbook.ui.Route
import dev.bellville.hymnbook.ui.SearchMode
import dev.bellville.hymnbook.ui.SearchRow
import dev.bellville.hymnbook.ui.SearchViewModel
import dev.bellville.hymnbook.ui.components.BundleFilterChips
import dev.bellville.hymnbook.ui.components.EmptyState
import dev.bellville.hymnbook.ui.components.HymnResultRow
import dev.bellville.hymnbook.ui.components.NumberBadge
import dev.bellville.hymnbook.ui.components.NumberKeypad
import dev.bellville.hymnbook.ui.components.ScreenHeader
import dev.bellville.hymnbook.ui.components.ToastHostState
import dev.bellville.hymnbook.ui.countLabel

/**
 * The Songs tab: a number keypad and text search over the installed bundles, with the result rows
 * showing which bundle each hymn comes from and (for text searches) the matching verse line.
 */
@Composable
fun SearchScreen(
    app: AppViewModel,
    search: SearchViewModel,
    settings: AppSettings,
    toast: ToastHostState,
) {
    val words = LocalWords.current
    val catalogue by app.catalogueState.collectAsStateWithLifecycle()
    val list by app.songListState.collectAsStateWithLifecycle()
    val results by search.results.collectAsStateWithLifecycle()
    val field = rememberTextFieldState()

    // Field follows the view model (keypad edits, cleared search), and the view model follows the field.
    LaunchedEffect(search.query) {
        if (field.text.toString() != search.query) field.setTextAndPlaceCursorAtEnd(search.query)
    }
    LaunchedEffect(field) {
        snapshotFlow { field.text.toString() }.collect { text ->
            val cleaned = if (search.mode == SearchMode.Number) text.filter { it.isDigit() }.take(4) else text
            if (cleaned != search.query) search.applyQuery(cleaned)
        }
    }

    val openSong: (SearchRow) -> Unit = { row ->
        if (!settings.rememberSearch) search.clear()
        app.navigate(Route.Song(row.ref.bundle.uuid, row.ref.song.uuid, row.highlight))
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        ScreenHeader(
            title = words.songsTitle,
            subtitle = if (catalogue.loading) null else "${countLabel(catalogue.allSongs, "hymn")} · ${countLabel(catalogue.installed.size, "bundle")}",
            trailing = {
                IconButton(Lucide.CloudDownload, words.bundles, onClick = { app.navigate(Route.Bundles) })
            },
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
                BundleFilterChips(app, catalogue, settings, words.allBundles)
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth().padding(top = 6.dp)) {
            when {
                catalogue.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Spinner() }
                catalogue.installed.isEmpty() -> Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    EmptyState(title = words.noBundles, hint = words.noBundlesHint)
                    Button(words.manageBundles, onClick = { app.navigate(Route.Bundles) }, size = ButtonSize.Medium)
                }
                search.query.isBlank() -> Column(Modifier.fillMaxWidth()) {
                    val daily = remember(catalogue.bundles) {
                        if (settings.dailyHymn) DailyHymn.pick(catalogue.installed, currentTimeMillis()) else null
                    }
                    if (daily != null) {
                        DailyHymnCard(daily = daily, onOpen = { app.navigate(Route.Song(daily.bundle.uuid, daily.song.uuid)) })
                    }
                    EmptyState(
                        title = if (search.mode == SearchMode.Number) words.searchHintNumber else words.searchHintText,
                        hint = if (search.mode == SearchMode.Number) words.searchHintNumberHint else words.searchHintTextHint,
                        icon = Lucide.Search,
                    )
                }
                results.rows.isEmpty() -> EmptyState(
                    title = words.noResults,
                    hint = words.noResultsHint,
                    icon = Lucide.Search,
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(results.rows, key = { it.ref.key }) { row ->
                        val inList = list.contains(row.ref.bundle.uuid, row.ref.song.uuid)
                        HymnResultRow(
                            row = row,
                            showBundle = catalogue.installed.size > 1,
                            actionIcon = if (inList) Lucide.Check else Lucide.Plus,
                            actionDescription = if (inList) words.removeFromList else words.addToList,
                            actionTint = if (inList) Theme[colors][accentText] else Theme[colors][textTertiary],
                            onOpen = { openSong(row) },
                            onAction = {
                                if (inList) app.removeFromList(row.ref) else app.addToList(row.ref)
                                toast.show(if (inList) words.removedFromList else words.addedToList)
                            },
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

/** "Today's hymn": one hymn for the day, tappable to open it. */
@Composable
private fun DailyHymnCard(daily: SongRef, onOpen: () -> Unit) {
    val words = LocalWords.current
    val shape = RoundedCornerShape(Theme[radii][radiusLarge])
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Surface(Modifier.fillMaxWidth().clip(shape).clickable(onClick = onOpen)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        words.dailyHymnTitle.uppercase(),
                        style = Theme[typography][eyebrow],
                        color = Theme[colors][accentText],
                        maxLines = 1,
                    )
                    Text(
                        daily.song.displayTitle(),
                        style = Theme[typography][heading],
                        color = Theme[colors][text],
                        maxLines = 2,
                    )
                    Text(
                        daily.bundle.name,
                        style = Theme[typography][caption],
                        color = Theme[colors][textTertiary],
                        maxLines = 1,
                    )
                }
                NumberBadge(daily.song.number)
                UnstyledIcon(
                    Lucide.ChevronRight,
                    contentDescription = null,
                    tint = Theme[colors][textTertiary],
                    modifier = Modifier.padding(start = 6.dp).size(18.dp),
                )
            }
        }
    }
}
