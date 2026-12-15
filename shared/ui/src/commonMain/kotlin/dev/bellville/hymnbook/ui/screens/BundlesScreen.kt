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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.CloudOff
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.RefreshCw
import com.composables.icons.lucide.Trash2
import com.composeunstyled.Text
import com.composeunstyled.theme.Theme
import dev.bellville.hymnbook.core.catalogue.CatalogueState
import dev.bellville.hymnbook.core.model.BundleSummary
import dev.bellville.hymnbook.core.model.SongBundle
import dev.bellville.hymnbook.designsystem.bodySmall
import dev.bellville.hymnbook.designsystem.caption
import dev.bellville.hymnbook.designsystem.colors
import dev.bellville.hymnbook.designsystem.components.Button
import dev.bellville.hymnbook.designsystem.components.ButtonSize
import dev.bellville.hymnbook.designsystem.components.ButtonVariant
import dev.bellville.hymnbook.designsystem.components.Dialog
import dev.bellville.hymnbook.designsystem.components.IconButton
import dev.bellville.hymnbook.designsystem.components.Spinner
import dev.bellville.hymnbook.designsystem.heading
import dev.bellville.hymnbook.designsystem.text
import dev.bellville.hymnbook.designsystem.textTertiary
import dev.bellville.hymnbook.designsystem.typography
import dev.bellville.hymnbook.ui.AppViewModel
import dev.bellville.hymnbook.ui.LocalWords
import dev.bellville.hymnbook.ui.components.EmptyState
import dev.bellville.hymnbook.ui.components.ErrorBanner
import dev.bellville.hymnbook.ui.components.RowDivider
import dev.bellville.hymnbook.ui.components.ScreenHeader
import dev.bellville.hymnbook.ui.components.SectionLabel
import dev.bellville.hymnbook.ui.components.ToastHostState
import dev.bellville.hymnbook.ui.countLabel

/** The bundle manager: what is on the device and what the server offers. */
@Composable
fun BundlesScreen(app: AppViewModel, toast: ToastHostState) {
    val words = LocalWords.current
    val catalogue by app.catalogueState.collectAsStateWithLifecycle()
    var confirmRemove by remember { mutableStateOf<BundleSummary?>(null) }

    confirmRemove?.let { bundle ->
        Dialog(
            visible = true,
            onDismissRequest = { confirmRemove = null },
            title = words.removeBundleQuestion,
            message = "${bundle.name}\n\n${words.removeBundleMessage}",
            actions = {
                Button(words.cancel, onClick = { confirmRemove = null }, variant = ButtonVariant.Ghost, size = ButtonSize.Small)
                Button(
                    words.remove,
                    onClick = { app.removeBundle(bundle.uuid); confirmRemove = null },
                    variant = ButtonVariant.Danger,
                    size = ButtonSize.Small,
                )
            },
        )
    }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            title = words.bundlesTitle,
            subtitle = "${catalogue.installed.size} installed · ${countLabel(catalogue.allSongs, "hymn")}",
            onBack = { app.back() },
            trailing = {
                if (catalogue.syncing) {
                    Spinner(Modifier.padding(14.dp))
                } else {
                    IconButton(Lucide.RefreshCw, words.syncNow, onClick = { app.refreshCatalogue() })
                }
            },
        )

        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            catalogue.error?.let { error ->
                Spacer(Modifier.height(6.dp))
                ErrorBanner(error, Modifier.padding(bottom = 4.dp))
            }

            SectionLabel(words.installed)
            if (catalogue.installed.isEmpty()) {
                EmptyState(title = words.noBundles, hint = words.noBundlesHint, icon = Lucide.CloudOff)
            } else {
                catalogue.installed.forEachIndexed { index, bundle ->
                    if (index > 0) RowDivider()
                    InstalledBundleRow(
                        bundle = bundle,
                        state = catalogue,
                        onUpdate = { app.updateBundle(bundle.uuid) },
                        onRemove = { confirmRemove = bundle.summary() },
                    )
                }
            }

            val available = catalogue.remote.filter { it.visible && !catalogue.isInstalled(it.uuid) }
                .sortedBy { it.name.lowercase() }
            Spacer(Modifier.height(14.dp))
            SectionLabel(words.available)
            if (catalogue.syncing && catalogue.remote.isEmpty()) {
                Spacer(Modifier.height(12.dp))
                Spinner(Modifier.padding(start = 4.dp))
            } else if (available.isEmpty()) {
                Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (catalogue.remote.isEmpty()) words.serverEmpty else "All ${catalogue.remote.size} bundles are installed.",
                        style = Theme[typography][bodySmall],
                        color = Theme[colors][textTertiary],
                    )
                    Button(words.tryAgain, onClick = { app.refreshCatalogue() }, variant = ButtonVariant.Outline, size = ButtonSize.Small)
                }
            } else {
                available.forEachIndexed { index, summary ->
                    if (index > 0) RowDivider()
                    AvailableBundleRow(
                        summary = summary,
                        busy = catalogue.isBusy(summary.uuid),
                        onDownload = { app.installBundle(summary.uuid) },
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun InstalledBundleRow(
    bundle: SongBundle,
    state: CatalogueState,
    onUpdate: () -> Unit,
    onRemove: () -> Unit,
) {
    val words = LocalWords.current
    val summary = state.remote.firstOrNull { it.uuid == bundle.uuid }
    val hasUpdate = summary != null && state.hasUpdate(summary)
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(
            "${bundle.name} (${bundle.abbreviation})",
            style = Theme[typography][heading],
            color = Theme[colors][text],
            maxLines = 2,
        )
        Text(
            listOfNotNull(
                languageName(bundle.language),
                countLabel(bundle.songCount, "hymn"),
                bundle.author.takeIf { it.isNotBlank() },
            ).joinToString(" · "),
            style = Theme[typography][caption],
            color = Theme[colors][textTertiary],
        )
        Spacer(Modifier.height(6.dp))
        if (state.isBusy(bundle.uuid)) {
            Spinner(Modifier.padding(6.dp))
        } else {
            androidx.compose.foundation.layout.Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                if (hasUpdate) {
                    Button(words.update, onClick = onUpdate, size = ButtonSize.Small, variant = ButtonVariant.Secondary)
                }
                IconButton(Lucide.Trash2, words.remove, onClick = onRemove, iconSize = 18.dp)
            }
        }
    }
}

@Composable
private fun AvailableBundleRow(summary: BundleSummary, busy: Boolean, onDownload: () -> Unit) {
    val words = LocalWords.current
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(
            "${summary.name} (${summary.abbreviation})",
            style = Theme[typography][heading],
            color = Theme[colors][text],
            maxLines = 2,
        )
        Text(
            listOfNotNull(languageName(summary.language), countLabel(summary.size, "hymn"), summary.author.takeIf { it.isNotBlank() }).joinToString(" · "),
            style = Theme[typography][caption],
            color = Theme[colors][textTertiary],
        )
        Spacer(Modifier.height(6.dp))
        if (busy) {
            Spinner(Modifier.padding(6.dp))
        } else {
            Button(words.download, onClick = onDownload, size = ButtonSize.Small, variant = ButtonVariant.Primary)
        }
    }
}

private fun languageName(code: String): String = when (code.uppercase()) {
    "AF" -> "Afrikaans"
    "NL" -> "Dutch"
    "EN" -> "English"
    "ST" -> "Sesotho"
    "DE" -> "German"
    else -> code
}
