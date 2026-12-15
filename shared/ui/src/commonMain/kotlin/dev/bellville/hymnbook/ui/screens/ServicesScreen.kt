package dev.bellville.hymnbook.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.CalendarDays
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.ScanQrCode
import com.composeunstyled.Text
import com.composeunstyled.UnstyledIcon
import com.composeunstyled.theme.Theme
import dev.bellville.hymnbook.core.events.CivilDate
import dev.bellville.hymnbook.core.events.ServiceEvent
import dev.bellville.hymnbook.core.events.relativeDateLabel
import dev.bellville.hymnbook.designsystem.accentText
import dev.bellville.hymnbook.designsystem.caption
import dev.bellville.hymnbook.designsystem.colors
import dev.bellville.hymnbook.designsystem.components.Button
import dev.bellville.hymnbook.designsystem.components.ButtonSize
import dev.bellville.hymnbook.designsystem.components.ButtonVariant
import dev.bellville.hymnbook.designsystem.components.IconButton
import dev.bellville.hymnbook.designsystem.components.Surface
import dev.bellville.hymnbook.designsystem.eyebrow
import dev.bellville.hymnbook.designsystem.heading
import dev.bellville.hymnbook.designsystem.text
import dev.bellville.hymnbook.designsystem.textTertiary
import dev.bellville.hymnbook.designsystem.typography
import dev.bellville.hymnbook.ui.AppViewModel
import dev.bellville.hymnbook.ui.LocalWords
import dev.bellville.hymnbook.ui.Route
import dev.bellville.hymnbook.ui.components.EmptyState
import dev.bellville.hymnbook.ui.components.ScreenHeader
import dev.bellville.hymnbook.ui.components.SectionLabel
import dev.bellville.hymnbook.ui.components.ToastHostState
import dev.bellville.hymnbook.ui.rememberQrScanner
import dev.bellville.hymnbook.ui.countLabel

/**
 * The Services tab: the services planned ahead, split into upcoming (today counts as upcoming) and
 * past. Several services on one day each get their own row, ordered by time and then name.
 */
@Composable
fun ServicesScreen(app: AppViewModel, toast: ToastHostState) {
    val words = LocalWords.current
    val state by app.eventsState.collectAsStateWithLifecycle()
    val scan = rememberQrScanner { text -> if (text != null) app.offerQrText(text) }
    val today = remember(state.events) { CivilDate.today() }
    val upcoming = remember(state, today) { state.upcoming(today) }
    val past = remember(state, today) { state.past(today).reversed() }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            title = words.servicesTitle,
            subtitle = if (state.events.isEmpty()) null else countLabel(state.events.size, "service"),
            trailing = {
                IconButton(Lucide.ScanQrCode, words.scanQr, onClick = { scan() })
                IconButton(Lucide.Plus, words.newService, onClick = { app.navigate(Route.ServiceEditor()) })
            },
        )
        if (state.events.isEmpty()) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(36.dp))
                EmptyState(title = words.servicesEmpty, hint = words.servicesEmptyHint, icon = Lucide.CalendarDays)
                Button(
                    text = words.newService,
                    onClick = { app.navigate(Route.ServiceEditor()) },
                    variant = ButtonVariant.Primary,
                    size = ButtonSize.Medium,
                    leadingIcon = Lucide.Plus,
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    text = words.scanQr,
                    onClick = { scan() },
                    variant = ButtonVariant.Outline,
                    size = ButtonSize.Medium,
                    leadingIcon = Lucide.ScanQrCode,
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (upcoming.isNotEmpty()) {
                    item(key = "upcoming-label") { SectionLabel(words.upcoming) }
                    items(upcoming, key = { it.id }) { service ->
                        ServiceCard(service = service, today = today, past = false, onOpen = { app.navigate(Route.Service(service.id)) })
                    }
                }
                if (past.isNotEmpty()) {
                    item(key = "past-label") { SectionLabel(words.past) }
                    items(past, key = { it.id }) { service ->
                        ServiceCard(service = service, today = today, past = true, onOpen = { app.navigate(Route.Service(service.id)) })
                    }
                }
            }
        }
    }
}

@Composable
private fun ServiceCard(service: ServiceEvent, today: CivilDate, past: Boolean, onOpen: () -> Unit) {
    val date = service.civilDate
    val dayLabel = date?.let { relativeDateLabel(it, today) } ?: service.date
    Surface(Modifier.fillMaxWidth().clickable(onClick = onOpen)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        dayLabel.uppercase(),
                        style = Theme[typography][eyebrow],
                        color = if (past) Theme[colors][textTertiary] else Theme[colors][accentText],
                        maxLines = 1,
                    )
                    if (service.time != null) {
                        Text(
                            " · ${service.time}",
                            style = Theme[typography][caption],
                            color = if (past) Theme[colors][textTertiary] else Theme[colors][accentText],
                            maxLines = 1,
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    service.name,
                    style = Theme[typography][heading],
                    color = if (past) Theme[colors][textTertiary] else Theme[colors][text],
                    maxLines = 2,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    if (service.songs.isEmpty()) "No hymns yet" else countLabel(service.songs.size, "hymn"),
                    style = Theme[typography][caption],
                    color = Theme[colors][textTertiary],
                    maxLines = 1,
                )
            }
            UnstyledIcon(
                Lucide.ChevronRight,
                contentDescription = null,
                tint = Theme[colors][textTertiary],
                modifier = Modifier.padding(start = 8.dp).size(18.dp),
            )
        }
    }
}
