package dev.bellville.hymnbook.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Minus
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.X
import com.composeunstyled.Text
import com.composeunstyled.theme.Theme
import dev.bellville.hymnbook.core.songs.verseShortName
import dev.bellville.hymnbook.designsystem.accentText
import dev.bellville.hymnbook.designsystem.body
import dev.bellville.hymnbook.designsystem.caption
import dev.bellville.hymnbook.designsystem.text
import dev.bellville.hymnbook.designsystem.textTertiary
import dev.bellville.hymnbook.designsystem.colors
import dev.bellville.hymnbook.designsystem.components.Button
import dev.bellville.hymnbook.designsystem.components.ButtonSize
import dev.bellville.hymnbook.designsystem.components.ButtonVariant
import dev.bellville.hymnbook.designsystem.components.Chip
import dev.bellville.hymnbook.designsystem.components.IconButton
import dev.bellville.hymnbook.designsystem.eyebrow
import dev.bellville.hymnbook.designsystem.title as titleStyle
import dev.bellville.hymnbook.designsystem.typography
import dev.bellville.hymnbook.ui.AppViewModel
import dev.bellville.hymnbook.ui.KeepScreenOn
import dev.bellville.hymnbook.ui.LocalWords
import dev.bellville.hymnbook.ui.PresentationViewModel
import dev.bellville.hymnbook.ui.Route
import dev.bellville.hymnbook.ui.SongKey
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlin.math.roundToInt

/**
 * Sing-along: the hymn one large verse at a time, on a big type that fills the screen. Tap the verse or
 * "Next" to move on, "Previous" to go back; the screen stays awake while it is open.
 */
@Composable
fun PresentationScreen(app: AppViewModel, route: Route.Present) {
    val words = LocalWords.current
    val vm: PresentationViewModel = koinViewModel(key = "present:${route.bundleUuid}:${route.songUuid}") {
        parametersOf(SongKey(route.bundleUuid, route.songUuid))
    }
    val ref by vm.ref.collectAsStateWithLifecycle()
    val settings by app.settings.collectAsStateWithLifecycle()
    val scale = settings?.songScale ?: 1f
    KeepScreenOn(true)

    val current = ref
    val verses = current?.song?.verses.orEmpty()
    LaunchedEffect(verses.size) { vm.noteCount(verses.size) }
    val index = vm.index.coerceIn(0, (verses.size - 1).coerceAtLeast(0))

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(Lucide.X, words.close, onClick = { app.back() })
            Column(Modifier.weight(1f).padding(horizontal = 4.dp)) {
                Text(
                    current?.song?.let { it.number?.let { n -> "#$n · ${it.name}" } ?: it.name } ?: "",
                    style = Theme[typography][titleStyle],
                    color = Theme[colors][text],
                    maxLines = 1,
                )
                if (verses.isNotEmpty()) {
                    Text(
                        "${index + 1} / ${verses.size}",
                        style = Theme[typography][caption],
                        color = Theme[colors][accentText],
                        maxLines = 1,
                    )
                }
            }
            IconButton(Lucide.Minus, words.smaller, onClick = { app.nudgeSongScale(-0.1f) }, iconSize = 18.dp)
            Text("${(scale * 100).roundToInt()}%", style = Theme[typography][caption], color = Theme[colors][accentText])
            IconButton(Lucide.Plus, words.larger, onClick = { app.nudgeSongScale(0.1f) }, iconSize = 18.dp)
        }

        if (current == null || verses.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(words.notInstalled, style = Theme[typography][body], color = Theme[colors][textTertiary])
            }
            return@Column
        }

        val verse = verses[index]
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clickable(onClickLabel = words.next) { vm.next(verses.size) },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                if (verses.size > 1) {
                    Text(
                        verse.name.uppercase(),
                        style = Theme[typography][eyebrow],
                        color = Theme[colors][accentText],
                        modifier = Modifier.padding(bottom = 14.dp),
                    )
                }
                Text(
                    verse.content,
                    style = Theme[typography][body].copy(
                        fontSize = (26f * scale).sp,
                        lineHeight = (39f * scale).sp,
                    ),
                    color = Theme[colors][text],
                    textAlign = TextAlign.Center,
                )
            }
        }

        if (verses.size > 1) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            ) {
                verses.forEachIndexed { i, v ->
                    Chip(
                        text = verseShortName(v.name),
                        selected = i == index,
                        onClick = { vm.jumpTo(i, verses.size) },
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                text = words.previous,
                onClick = { vm.previous(verses.size) },
                modifier = Modifier.weight(1f),
                variant = ButtonVariant.Outline,
                size = ButtonSize.Large,
                enabled = index > 0,
            )
            if (index < verses.size - 1) {
                Button(
                    text = words.next,
                    onClick = { vm.next(verses.size) },
                    modifier = Modifier.weight(1f),
                    variant = ButtonVariant.Primary,
                    size = ButtonSize.Large,
                )
            } else {
                Button(
                    text = words.done,
                    onClick = { app.back() },
                    modifier = Modifier.weight(1f),
                    variant = ButtonVariant.Primary,
                    size = ButtonSize.Large,
                )
            }
        }
    }
}
