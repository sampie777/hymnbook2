package dev.bellville.hymnbook.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.CloudDownload
import com.composables.icons.lucide.History
import com.composables.icons.lucide.Info
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Settings
import com.composeunstyled.Text
import com.composeunstyled.theme.Theme
import dev.bellville.hymnbook.designsystem.caption
import dev.bellville.hymnbook.designsystem.colors
import dev.bellville.hymnbook.designsystem.textTertiary
import dev.bellville.hymnbook.designsystem.typography
import dev.bellville.hymnbook.ui.AppViewModel
import dev.bellville.hymnbook.ui.LocalWords
import dev.bellville.hymnbook.ui.Route
import dev.bellville.hymnbook.ui.components.Card
import dev.bellville.hymnbook.ui.components.ListRow
import dev.bellville.hymnbook.ui.components.RowDivider
import dev.bellville.hymnbook.ui.components.ScreenHeader
import dev.bellville.hymnbook.ui.components.SectionLabel
import dev.bellville.hymnbook.ui.components.ToastHostState
import dev.bellville.hymnbook.ui.countLabel

/** The "More" tab: links to the bundle manager, history, settings and about. */
@Composable
fun MoreScreen(app: AppViewModel, toast: ToastHostState) {
    val words = LocalWords.current
    val catalogue by app.catalogueState.collectAsStateWithLifecycle()
    val history by app.historyState.collectAsStateWithLifecycle()
    val list by app.songListState.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(title = words.moreTitle)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SectionLabel(words.sectionLibrary)
            Card {
                ListRow(
                    title = words.bundles,
                    subtitle = "${catalogue.installed.size} installed · ${countLabel(catalogue.allSongs, "hymn")}",
                    icon = Lucide.CloudDownload,
                    onClick = { app.navigate(Route.Bundles) },
                )
                RowDivider()
                ListRow(
                    title = words.history,
                    subtitle = if (history.entries.isEmpty()) words.historySubtitle else countLabel(history.entries.size, "hymn"),
                    icon = Lucide.History,
                    onClick = { app.navigate(Route.History) },
                )
            }
            SectionLabel(words.sectionApp)
            Card {
                ListRow(
                    title = words.settings,
                    subtitle = words.settingsSubtitle,
                    icon = Lucide.Settings,
                    onClick = { app.navigate(Route.Settings) },
                )
                RowDivider()
                ListRow(
                    title = words.about,
                    subtitle = words.aboutSubtitle,
                    icon = Lucide.Info,
                    onClick = { app.navigate(Route.About) },
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                if (list.size > 0) "${countLabel(list.size, "hymn")} on your list" else "Your list is empty.",
                style = Theme[typography][caption],
                color = Theme[colors][textTertiary],
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}
