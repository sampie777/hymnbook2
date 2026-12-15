package dev.bellville.hymnbook.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.Check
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
import dev.bellville.hymnbook.designsystem.bodySmall
import dev.bellville.hymnbook.designsystem.caption
import dev.bellville.hymnbook.designsystem.colors
import dev.bellville.hymnbook.designsystem.components.Button
import dev.bellville.hymnbook.designsystem.components.ButtonSize
import dev.bellville.hymnbook.designsystem.components.ButtonVariant
import dev.bellville.hymnbook.designsystem.components.Chip
import dev.bellville.hymnbook.designsystem.components.IconButton
import dev.bellville.hymnbook.designsystem.components.SegmentedControl
import dev.bellville.hymnbook.designsystem.components.Spinner
import dev.bellville.hymnbook.designsystem.components.Surface
import dev.bellville.hymnbook.designsystem.components.TextField
import dev.bellville.hymnbook.designsystem.heading
import dev.bellville.hymnbook.designsystem.text
import dev.bellville.hymnbook.designsystem.textSecondary
import dev.bellville.hymnbook.designsystem.textTertiary
import dev.bellville.hymnbook.designsystem.typography
import dev.bellville.hymnbook.ui.AppViewModel
import dev.bellville.hymnbook.ui.LocalWords
import dev.bellville.hymnbook.ui.Route
import dev.bellville.hymnbook.ui.SearchMode
import dev.bellville.hymnbook.ui.SearchRow
import dev.bellville.hymnbook.ui.SearchViewModel
import dev.bellville.hymnbook.ui.components.EmptyState
import dev.bellville.hymnbook.ui.components.NumberBadge
import dev.bellville.hymnbook.ui.components.ScreenHeader
import dev.bellville.hymnbook.ui.components.ToastHostState
import dev.bellville.hymnbook.ui.components.Card
import dev.bellville.hymnbook.designsystem.eyebrow
import com.composables.icons.lucide.ChevronRight
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import dev.bellville.hymnbook.designsystem.radii
import dev.bellville.hymnbook.designsystem.radiusLarge
import dev.bellville.hymnbook.designsystem.surface
import dev.bellville.hymnbook.ui.components.HighlightedText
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
                        ResultRow(
                            row = row,
                            inList = list.contains(row.ref.bundle.uuid, row.ref.song.uuid),
                            showBundle = catalogue.installed.size > 1,
                            onOpen = { openSong(row) },
                            onToggleList = {
                                val added = !list.contains(row.ref.bundle.uuid, row.ref.song.uuid)
                                if (added) app.addToList(row.ref) else app.removeFromList(row.ref)
                                toast.show(if (added) words.addedToList else words.removedFromList)
                            },
                        )
                    }
                }
            }
        }

        if (search.mode == SearchMode.Number) {
            Keypad(
                onDigit = { search.press(it) },
                onBackspace = { search.backspace() },
                onClear = { search.clear() },
            )
        }
    }
}

@Composable
private fun BundleFilterChips(app: AppViewModel, catalogue: dev.bellville.hymnbook.core.catalogue.CatalogueState, settings: AppSettings, allLabel: String) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Chip(
            text = allLabel,
            selected = settings.selectedBundles.isEmpty(),
            onClick = { app.updateSettings { it.copy(selectedBundles = emptyList()) } },
        )
        catalogue.installed.forEach { bundle ->
            val selected = bundle.uuid in settings.selectedBundles
            Chip(
                text = bundle.abbreviation.ifBlank { bundle.name },
                selected = selected,
                onClick = {
                    app.updateSettings { current ->
                        val now = when {
                            current.selectedBundles.isEmpty() -> listOf(bundle.uuid)
                            selected -> current.selectedBundles - bundle.uuid
                            else -> current.selectedBundles + bundle.uuid
                        }
                        current.copy(selectedBundles = now)
                    }
                },
            )
        }
    }
}

@Composable
private fun ResultRow(
    row: SearchRow,
    inList: Boolean,
    showBundle: Boolean,
    onOpen: () -> Unit,
    onToggleList: () -> Unit,
) {
    Surface(Modifier.fillMaxWidth().clickable(onClick = onOpen)) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.Top) {
            NumberBadge(row.ref.song.number)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                HighlightedText(
                    text = row.ref.song.displayTitle(),
                    highlight = row.highlight,
                    style = Theme[typography][heading],
                    color = Theme[colors][text],
                    maxLines = 2,
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        row.ref.bundle.name,
                        style = Theme[typography][caption],
                        color = Theme[colors][textTertiary],
                        maxLines = 1,
                    )
                    if (row.verseName != null) {
                        Text(
                            " · ${row.verseName}",
                            style = Theme[typography][caption],
                            color = Theme[colors][accentText],
                            maxLines = 1,
                        )
                    }
                    if (row.approximate) {
                        Text(
                            " · ≈",
                            style = Theme[typography][caption],
                            color = Theme[colors][accentText],
                            maxLines = 1,
                        )
                    }
                }
                if (row.snippet != null) {
                    Spacer(Modifier.height(4.dp))
                    HighlightedText(
                        text = row.snippet,
                        highlight = row.highlight,
                        style = Theme[typography][bodySmall],
                        color = Theme[colors][textSecondary],
                        maxLines = 3,
                    )
                }
            }
            IconButton(
                icon = if (inList) Lucide.Check else Lucide.Plus,
                contentDescription = if (inList) "Remove from my list" else "Add to my list",
                onClick = onToggleList,
                tint = if (inList) Theme[colors][accentText] else Theme[colors][textTertiary],
            )
        }
    }
}

@Composable
private fun Keypad(onDigit: (Char) -> Unit, onBackspace: () -> Unit, onClear: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        listOf("123", "456", "789").forEach { line ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                line.forEach { digit ->
                    Button(
                        text = digit.toString(),
                        onClick = { onDigit(digit) },
                        modifier = Modifier.weight(1f),
                        variant = ButtonVariant.Secondary,
                        size = ButtonSize.Medium,
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button("⌫", onClick = onBackspace, modifier = Modifier.weight(1f), variant = ButtonVariant.Ghost, size = ButtonSize.Medium)
            Button("0", onClick = { onDigit('0') }, modifier = Modifier.weight(1f), variant = ButtonVariant.Secondary, size = ButtonSize.Medium)
            Button("Clear", onClick = onClear, modifier = Modifier.weight(1f), variant = ButtonVariant.Ghost, size = ButtonSize.Medium)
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
                UnstyledIcon(Lucide.ChevronRight, contentDescription = null, tint = Theme[colors][textTertiary], modifier = Modifier.padding(start = 6.dp).size(18.dp))
            }
        }
    }
}
