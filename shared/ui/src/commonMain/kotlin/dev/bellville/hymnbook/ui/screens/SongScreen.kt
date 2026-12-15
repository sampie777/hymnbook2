package dev.bellville.hymnbook.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Copy
import com.composables.icons.lucide.Share2
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Maximize2
import com.composables.icons.lucide.Volume2
import com.composables.icons.lucide.Minus
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.X
import com.composeunstyled.Text
import com.composeunstyled.theme.Theme
import dev.bellville.hymnbook.core.model.Song
import dev.bellville.hymnbook.core.model.SongMetadata
import dev.bellville.hymnbook.core.pitch.PITCH_NOTES
import dev.bellville.hymnbook.core.pitch.pitchNoteIndex
import dev.bellville.hymnbook.core.share.shareableText
import dev.bellville.hymnbook.core.songs.verseSelectionLabel
import dev.bellville.hymnbook.core.songs.verseShortName
import dev.bellville.hymnbook.designsystem.accentText
import dev.bellville.hymnbook.designsystem.body
import dev.bellville.hymnbook.designsystem.caption
import dev.bellville.hymnbook.designsystem.colors
import dev.bellville.hymnbook.designsystem.components.Button
import dev.bellville.hymnbook.designsystem.components.ButtonSize
import dev.bellville.hymnbook.designsystem.components.ButtonVariant
import dev.bellville.hymnbook.designsystem.components.Chip
import dev.bellville.hymnbook.designsystem.components.IconButton
import dev.bellville.hymnbook.designsystem.components.Button as PillButton
import dev.bellville.hymnbook.designsystem.eyebrow
import dev.bellville.hymnbook.designsystem.label
import dev.bellville.hymnbook.designsystem.text
import dev.bellville.hymnbook.designsystem.textSecondary
import dev.bellville.hymnbook.designsystem.textTertiary
import dev.bellville.hymnbook.designsystem.title as titleStyle
import dev.bellville.hymnbook.designsystem.typography
import dev.bellville.hymnbook.ui.AppViewModel
import dev.bellville.hymnbook.ui.KeepScreenOn
import dev.bellville.hymnbook.ui.LocalWords
import dev.bellville.hymnbook.ui.Route
import dev.bellville.hymnbook.ui.SongKey
import dev.bellville.hymnbook.ui.SongViewModel
import dev.bellville.hymnbook.ui.components.EmptyState
import dev.bellville.hymnbook.ui.components.HighlightedText
import dev.bellville.hymnbook.ui.components.ScreenHeader
import dev.bellville.hymnbook.ui.components.ToastHostState
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlin.math.roundToInt

/** One hymn: its title and details, verse picker, text-size controls and the verses themselves. */
@Composable
fun SongScreen(app: AppViewModel, route: Route.Song, toast: ToastHostState) {
    val words = LocalWords.current
    val vm: SongViewModel = koinViewModel(key = "${route.bundleUuid}:${route.songUuid}") {
        parametersOf(SongKey(route.bundleUuid, route.songUuid, route.highlight))
    }
    val ref by vm.ref.collectAsStateWithLifecycle()
    val inList by vm.inList.collectAsStateWithLifecycle()
    val scale by vm.songScale.collectAsStateWithLifecycle()
    val showLabels by vm.showVerseNumbers.collectAsStateWithLifecycle()
    val settings by app.settings.collectAsStateWithLifecycle()
    KeepScreenOn(settings?.keepScreenAwake == true)

    val current = ref
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            title = current?.song?.number?.let { "#$it" } ?: "",
            subtitle = current?.song?.name,
            onBack = { app.back() },
            trailing = {
                if (current != null) {
                    val selectedForShare = vm.selectedVerseIds?.let { ids -> current.song.verses.filter { it.uuid in ids } } ?: current.song.verses
                    val shareText = shareableText(current.bundle.name, current.song, selectedForShare)
                    val clipboard = LocalClipboardManager.current
                    IconButton(
                        icon = Lucide.Copy,
                        contentDescription = words.copyText,
                        onClick = {
                            clipboard.setText(AnnotatedString(shareText))
                            toast.show(words.copied)
                        },
                    )
                    IconButton(
                        icon = Lucide.Share2,
                        contentDescription = words.share,
                        onClick = { app.share(current.song.number?.let { "#$it · ${current.song.name}" } ?: current.song.name, shareText) },
                    )
                    IconButton(
                        icon = Lucide.Maximize2,
                        contentDescription = words.singAlong,
                        onClick = { app.navigate(Route.Present(route.bundleUuid, route.songUuid)) },
                    )
                    IconButton(
                        icon = if (inList) Lucide.Check else Lucide.Plus,
                        contentDescription = if (inList) words.removeFromList else words.addToList,
                        onClick = {
                            vm.toggleInList()
                            toast.show(if (inList) words.removedFromList else words.addedToList)
                        },
                        tint = if (inList) Theme[colors][accentText] else Theme[colors][textSecondary],
                    )
                }
            },
        )

        if (current == null) {
            EmptyState(title = words.notInstalled, hint = words.noBundlesHint)
            return@Column
        }

        val song = current.song
        val verses = song.verses
        val selectedIds = vm.selectedVerseIds
        val selectedVerses = selectedIds?.let { ids -> verses.filter { it.uuid in ids } } ?: verses

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            if (song.number == null) {
                Text(song.name, style = Theme[typography][titleStyle], color = Theme[colors][text])
                Spacer(Modifier.height(4.dp))
            }
            Text(
                current.bundle.name + (current.bundle.abbreviation.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""),
                style = Theme[typography][caption],
                color = Theme[colors][textTertiary],
            )

            val details = song.details()
            if (details.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    details.forEach { (label, value) ->
                        Text(
                            "$label: $value",
                            style = Theme[typography][caption],
                            color = Theme[colors][textSecondary],
                        )
                    }
                }
            }

            if (verses.size > 1) {
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Chip(
                        text = words.allVerses,
                        selected = selectedIds == null,
                        onClick = { vm.selectAllVerses() },
                    )
                    verses.forEach { verse ->
                        Chip(
                            text = verseShortName(verse.name),
                            selected = selectedIds != null && verse.uuid in selectedIds,
                            onClick = { vm.toggleVerse(verse.uuid, verses.map { it.uuid }) },
                        )
                    }
                }
                Text(
                    verseSelectionLabel(verses, if (selectedIds == null) verses else selectedVerses),
                    style = Theme[typography][caption],
                    color = Theme[colors][textTertiary],
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(words.textSizeLabel, style = Theme[typography][caption], color = Theme[colors][textTertiary])
                IconButton(Lucide.Minus, words.smaller, onClick = { vm.nudgeScale(-0.1f) }, iconSize = 18.dp)
                Text(
                    "${(scale * 100).roundToInt()}%",
                    style = Theme[typography][label],
                    color = Theme[colors][textSecondary],
                )
                IconButton(Lucide.Plus, words.larger, onClick = { vm.nudgeScale(0.1f) }, iconSize = 18.dp)
            }

            Spacer(Modifier.height(4.dp))
            PitchPipe(
                selectedNote = settings?.pitchNote ?: "C",
                onSelect = { index -> app.setAndPlayPitch(index) },
                onPlay = { app.playPitch(pitchNoteIndex(settings?.pitchNote ?: "C")) },
            )

            Spacer(Modifier.height(8.dp))
            selectedVerses.forEach { verse ->
                Column(Modifier.padding(bottom = 18.dp)) {
                    if (showLabels && verses.size > 1) {
                        Text(
                            verse.name.uppercase(),
                            style = Theme[typography][eyebrow],
                            color = Theme[colors][accentText],
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                    HighlightedText(
                        text = verse.content,
                        highlight = vm.highlight,
                        style = Theme[typography][body].copy(
                            fontSize = (15f * scale).sp,
                            lineHeight = (23f * scale).sp,
                        ),
                        color = Theme[colors][text],
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
            Button(
                text = if (inList) words.removeFromList else words.addToList,
                onClick = {
                    vm.toggleInList()
                    toast.show(if (inList) words.removedFromList else words.addedToList)
                },
                modifier = Modifier.fillMaxWidth(),
                variant = if (inList) ButtonVariant.Outline else ButtonVariant.Primary,
                size = ButtonSize.Large,
                leadingIcon = if (inList) Lucide.X else Lucide.Plus,
            )
        }
    }
}

/** The title/details lines shown under a hymn's title. */
private fun Song.details(): List<Pair<String, String>> = buildList {
    allAuthors().takeIf { it.isNotEmpty() }?.let { add("Text" to it.joinToString(", ")) }
    metadataValues(SongMetadata.ALTERNATIVE_TITLE).takeIf { it.isNotEmpty() }?.let { add("Also called" to it.joinToString("; ")) }
    metadataValues(SongMetadata.SCRIPTURE_REFERENCE).takeIf { it.isNotEmpty() }?.let { add("Scripture" to it.joinToString("; ")) }
    metadataValues(SongMetadata.TEXT_SOURCE).takeIf { it.isNotEmpty() }?.let { add("Source" to it.joinToString("; ")) }
    metadataValues(SongMetadata.YEAR).takeIf { it.isNotEmpty() }?.let { add("Year" to it.joinToString(", ")) }
    (metadataValues(SongMetadata.COPYRIGHT) + copyright).filter { it.isNotBlank() }.distinct()
        .takeIf { it.isNotEmpty() }?.let { add("Copyright" to it.joinToString("; ")) }
    if (language.isNotBlank()) add("Language" to languageName(language))
}

private fun languageName(code: String): String = when (code.uppercase()) {
    "AF" -> "Afrikaans"
    "NL" -> "Dutch"
    "EN" -> "English"
    "ST" -> "Sesotho"
    "DE" -> "German"
    else -> code
}


/** The pitch pipe: pick a starting note and hear it before the singing starts. */
@Composable
private fun PitchPipe(selectedNote: String, onSelect: (Int) -> Unit, onPlay: () -> Unit) {
    val words = LocalWords.current
    val selectedIndex = pitchNoteIndex(selectedNote)
    Column(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                words.startingNote,
                style = Theme[typography][caption],
                color = Theme[colors][textTertiary],
                modifier = Modifier.weight(1f),
            )
            PillButton(
                text = words.playNote,
                onClick = onPlay,
                size = ButtonSize.Small,
                variant = ButtonVariant.Secondary,
                leadingIcon = Lucide.Volume2,
            )
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            PITCH_NOTES.forEachIndexed { index, note ->
                Chip(
                    text = note,
                    selected = index == selectedIndex,
                    onClick = { onSelect(index) },
                )
            }
        }
    }
}
