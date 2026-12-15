package dev.bellville.hymnbook.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.composeunstyled.Text
import com.composeunstyled.theme.Theme
import dev.bellville.hymnbook.core.catalogue.CatalogueState
import dev.bellville.hymnbook.core.model.SongRef
import dev.bellville.hymnbook.core.settings.AppSettings
import dev.bellville.hymnbook.core.songs.displayTitle
import dev.bellville.hymnbook.designsystem.accentText
import dev.bellville.hymnbook.designsystem.bodySmall
import dev.bellville.hymnbook.designsystem.caption
import dev.bellville.hymnbook.designsystem.colors
import dev.bellville.hymnbook.designsystem.components.Button
import dev.bellville.hymnbook.designsystem.components.ButtonSize
import dev.bellville.hymnbook.designsystem.components.ButtonVariant
import dev.bellville.hymnbook.designsystem.components.Chip
import dev.bellville.hymnbook.designsystem.components.IconButton
import dev.bellville.hymnbook.designsystem.components.Surface
import dev.bellville.hymnbook.designsystem.heading
import dev.bellville.hymnbook.designsystem.text
import dev.bellville.hymnbook.designsystem.textSecondary
import dev.bellville.hymnbook.designsystem.textTertiary
import dev.bellville.hymnbook.designsystem.typography
import dev.bellville.hymnbook.ui.AppViewModel
import dev.bellville.hymnbook.ui.SearchRow

/** The bundle filter chips under the search field: "All" plus one chip per installed bundle. */
@Composable
fun BundleFilterChips(app: AppViewModel, catalogue: CatalogueState, settings: AppSettings, allLabel: String) {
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

/** A search result row: number badge, title, bundle, optional verse snippet, and one action button. */
@Composable
fun HymnResultRow(
    row: SearchRow,
    showBundle: Boolean,
    actionIcon: ImageVector,
    actionDescription: String,
    actionTint: Color,
    onOpen: () -> Unit,
    onAction: () -> Unit,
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
                    if (showBundle) {
                        Text(
                            row.ref.bundle.name,
                            style = Theme[typography][caption],
                            color = Theme[colors][textTertiary],
                            maxLines = 1,
                        )
                    }
                    if (row.verseName != null) {
                        Text(
                            (if (showBundle) " · " else "") + row.verseName,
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
                icon = actionIcon,
                contentDescription = actionDescription,
                onClick = onAction,
                tint = actionTint,
            )
        }
    }
}

/** The number keypad above the tab bar on the Songs and service-picker screens. */
@Composable
fun NumberKeypad(onDigit: (Char) -> Unit, onBackspace: () -> Unit, onClear: () -> Unit) {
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
            Button("⌫", onClick = onBackspace, modifier = Modifier.weight(1f), variant = ButtonVariant.Secondary, size = ButtonSize.Medium)
            Button("0", onClick = { onDigit('0') }, modifier = Modifier.weight(1f), variant = ButtonVariant.Secondary, size = ButtonSize.Medium)
            Button("Clear", onClick = onClear, modifier = Modifier.weight(1f), variant = ButtonVariant.Secondary, size = ButtonSize.Medium)
        }
    }
}
