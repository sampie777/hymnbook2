package dev.bellville.hymnbook.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composeunstyled.theme.ColorScheme
import com.composeunstyled.theme.Theme
import dev.bellville.hymnbook.core.events.QrBundle
import dev.bellville.hymnbook.core.settings.AppSettings
import dev.bellville.hymnbook.designsystem.AccentPalette
import dev.bellville.hymnbook.designsystem.DesignWords
import dev.bellville.hymnbook.designsystem.LocalDesignWords
import dev.bellville.hymnbook.designsystem.PureBlack
import dev.bellville.hymnbook.designsystem.background
import dev.bellville.hymnbook.designsystem.components.Button
import dev.bellville.hymnbook.designsystem.components.ButtonSize
import dev.bellville.hymnbook.designsystem.components.ButtonVariant
import dev.bellville.hymnbook.designsystem.components.Dialog
import dev.bellville.hymnbook.designsystem.colors
import dev.bellville.hymnbook.designsystem.hymnbookTheme
import dev.bellville.hymnbook.ui.components.TabBar
import dev.bellville.hymnbook.ui.components.ToastHost
import dev.bellville.hymnbook.ui.components.rememberToastHost
import dev.bellville.hymnbook.ui.screens.AboutScreen
import dev.bellville.hymnbook.ui.screens.BundlesScreen
import dev.bellville.hymnbook.ui.screens.HistoryScreen
import dev.bellville.hymnbook.ui.screens.MoreScreen
import dev.bellville.hymnbook.ui.screens.PresentationScreen
import dev.bellville.hymnbook.ui.screens.SearchScreen
import dev.bellville.hymnbook.ui.screens.ServiceDetailScreen
import dev.bellville.hymnbook.ui.screens.ServiceEditorScreen
import dev.bellville.hymnbook.ui.screens.ServicePickerScreen
import dev.bellville.hymnbook.ui.screens.ServiceQrScreen
import dev.bellville.hymnbook.ui.screens.ServicesScreen
import dev.bellville.hymnbook.ui.screens.SettingsScreen
import dev.bellville.hymnbook.ui.screens.SongListScreen
import dev.bellville.hymnbook.ui.screens.SongScreen
import org.koin.compose.viewmodel.koinViewModel

/** The app's own version name, shown in Settings and About; null when the platform did not pass one. */
val LocalAppVersion = staticCompositionLocalOf<String?> { null }

/**
 * Root composable shared by every platform host. Koin must be started by the host first
 * (`sharedModules`: platform, core and ui modules). Nothing is drawn until the stored settings are read,
 * so the first frame has the right theme.
 */
@Composable
fun App(appVersion: String? = null) {
    val app: AppViewModel = koinViewModel()
    val settings by app.settings.collectAsStateWithLifecycle()
    val current = settings ?: return

    val dark = when (current.theme) {
        dev.bellville.hymnbook.core.settings.ThemeMode.System -> isSystemInDarkTheme()
        dev.bellville.hymnbook.core.settings.ThemeMode.Light -> false
        dev.bellville.hymnbook.core.settings.ThemeMode.Dark -> true
    }
    val scheme = when {
        !dark -> ColorScheme.Light
        current.pureBlack -> PureBlack
        else -> ColorScheme.Dark
    }
    val density = LocalDensity.current
    val words = LocalWords.current

    hymnbookTheme(AccentPalette.Blue)(scheme) {
        CompositionLocalProvider(
            LocalDensity provides Density(density.density, density.fontScale * current.textScale.scale),
            LocalAppVersion provides appVersion,
            LocalDesignWords provides DesignWords(loading = "Loading…", clear = "Clear", dismiss = "Dismiss", copy = "Copy", copied = "Copied"),
        ) {
            AppContent(app, current, words)
        }
    }
}

@Composable
private fun AppContent(app: AppViewModel, settings: AppSettings, words: Words) {
    val search: SearchViewModel = koinViewModel()
    val toast = rememberToastHost()
    val route = app.route
    val list by app.songListState.collectAsStateWithLifecycle()

    // System back: closes a pushed page, or returns from a tab to Songs before leaving the app.
    PlatformBackHandler(enabled = route != Route.Tabs(Tab.Songs)) {
        if (route is Route.Tabs) app.switchTab(Tab.Songs) else app.back()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Theme[colors][background])
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        when (route) {
            is Route.Tabs -> Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (route.tab) {
                        Tab.Songs -> SearchScreen(app, search, settings, toast)
                        Tab.List -> SongListScreen(app, toast)
                        Tab.Services -> ServicesScreen(app, toast)
                        Tab.More -> MoreScreen(app, toast)
                    }
                }
                TabBar(selected = route.tab, listCount = list.size, onSelect = app::switchTab)
            }
            is Route.Song -> SongScreen(app, route, toast)
            is Route.Present -> PresentationScreen(app, route)
            is Route.Service -> ServiceDetailScreen(app, route, toast)
            is Route.ServiceEditor -> ServiceEditorScreen(app, route.eventId)
            is Route.ServicePicker -> ServicePickerScreen(app, route, toast)
            is Route.ServiceQr -> ServiceQrScreen(app, route, toast)
            Route.Settings -> SettingsScreen(app, settings)
            Route.Bundles -> BundlesScreen(app, toast)
            Route.History -> HistoryScreen(app)
            Route.About -> AboutScreen(app)
        }
        ToastHost(toast)
        ImportPromptDialog(app)
    }
}

/** The dialog after a scanned or shared QR code: what was imported, or why it could not be read. */
@Composable
private fun ImportPromptDialog(app: AppViewModel) {
    val prompt = app.importPrompt ?: return
    val words = LocalWords.current
    var title = ""
    var message = ""
    var missing: List<QrBundle> = emptyList()
    var eventId: String? = null
    when (prompt) {
        is ImportPrompt.Imported -> {
            title = if (prompt.alreadyExisted) words.importAlreadyTitle else words.importImportedTitle
            missing = prompt.missingBundles
            eventId = prompt.eventId
            message = buildString {
                append(prompt.name)
                append('\n')
                append(countLabel(prompt.hymnCount, "hymn"))
                if (missing.isNotEmpty()) {
                    append("\n\n")
                    append(words.importMissingBundles)
                    append(": ")
                    append(missing.joinToString(", ") { it.abbreviation.ifBlank { it.uuid.take(8) } })
                }
            }
        }
        ImportPrompt.NotAService -> {
            title = words.importNotServiceTitle
            message = words.importNotServiceMessage
        }
        is ImportPrompt.Corrupt -> {
            title = words.importCorruptTitle
            message = words.importCorruptMessage + (prompt.reason?.let { " ($it)" } ?: "")
        }
        ImportPrompt.NoQrInImage -> {
            title = words.importNoQrTitle
            message = words.importNoQrMessage
        }
    }
    Dialog(
        visible = true,
        onDismissRequest = { app.dismissImportPrompt() },
        title = title,
        message = message,
        actions = {
            if (missing.isNotEmpty()) {
                Button(
                    text = words.importDownloadBundles,
                    onClick = { app.downloadMissingBundles(missing) },
                    variant = ButtonVariant.Primary,
                    size = ButtonSize.Small,
                )
            } else if (eventId != null) {
                Button(
                    text = words.importOpen,
                    onClick = {
                        val id = eventId
                        app.dismissImportPrompt()
                        if (id != null) app.navigate(Route.Service(id))
                    },
                    variant = ButtonVariant.Primary,
                    size = ButtonSize.Small,
                )
            }
            Button(
                text = words.importClose,
                onClick = { app.dismissImportPrompt() },
                variant = ButtonVariant.Ghost,
                size = ButtonSize.Small,
            )
        },
    )
}
