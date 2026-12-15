package dev.bellville.hymnbook.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.composeunstyled.Text
import com.composeunstyled.theme.Theme
import dev.bellville.hymnbook.core.events.CivilDate
import dev.bellville.hymnbook.core.events.formatLongDate
import dev.bellville.hymnbook.core.events.monthGrid
import dev.bellville.hymnbook.core.events.monthName
import dev.bellville.hymnbook.core.events.normalizeTime
import dev.bellville.hymnbook.core.events.weekdayShort
import dev.bellville.hymnbook.designsystem.accent
import dev.bellville.hymnbook.designsystem.caption
import dev.bellville.hymnbook.designsystem.colors
import dev.bellville.hymnbook.designsystem.components.Button
import dev.bellville.hymnbook.designsystem.components.ButtonSize
import dev.bellville.hymnbook.designsystem.components.ButtonVariant
import dev.bellville.hymnbook.designsystem.components.Dialog
import dev.bellville.hymnbook.designsystem.components.IconButton
import dev.bellville.hymnbook.designsystem.components.TextField
import dev.bellville.hymnbook.designsystem.heading
import dev.bellville.hymnbook.designsystem.label
import dev.bellville.hymnbook.designsystem.onAccent
import dev.bellville.hymnbook.designsystem.text
import dev.bellville.hymnbook.designsystem.textSecondary
import dev.bellville.hymnbook.designsystem.strokeStrong
import dev.bellville.hymnbook.designsystem.textTertiary
import dev.bellville.hymnbook.designsystem.typography
import dev.bellville.hymnbook.ui.AppViewModel
import dev.bellville.hymnbook.ui.LocalWords
import dev.bellville.hymnbook.ui.Route
import dev.bellville.hymnbook.ui.Tab
import dev.bellville.hymnbook.ui.components.Card
import dev.bellville.hymnbook.ui.components.ScreenHeader
import dev.bellville.hymnbook.ui.components.SectionLabel

/**
 * Creating or editing a service: name, the day (a month calendar), an optional time and note. A day
 * can hold several services because each one has its own name and time.
 */
@Composable
fun ServiceEditorScreen(app: AppViewModel, eventId: String?) {
    val words = LocalWords.current
    val state by app.eventsState.collectAsStateWithLifecycle()
    val existing = eventId?.let { state.byId(it) }
    val initialDate = remember(eventId) { existing?.civilDate ?: CivilDate.today() }

    var date by remember(eventId) { mutableStateOf(initialDate) }
    var nameError by remember { mutableStateOf<String?>(null) }
    var timeError by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    val nameField = rememberTextFieldState(existing?.name.orEmpty())
    val timeField = rememberTextFieldState(existing?.time.orEmpty())
    val noteField = rememberTextFieldState(existing?.note.orEmpty())

    if (confirmDelete && existing != null) {
        Dialog(
            visible = true,
            onDismissRequest = { confirmDelete = false },
            title = words.deleteServiceQuestion,
            message = words.deleteServiceMessage,
            actions = {
                Button(words.cancel, onClick = { confirmDelete = false }, variant = ButtonVariant.Ghost, size = ButtonSize.Small)
                Button(
                    words.delete,
                    onClick = {
                        confirmDelete = false
                        app.removeService(existing.id)
                        app.switchTab(Tab.Services)
                    },
                    variant = ButtonVariant.Danger,
                    size = ButtonSize.Small,
                )
            },
        )
    }

    val save = {
        val name = nameField.text.toString().trim()
        val rawTime = timeField.text.toString().trim()
        val time = normalizeTime(rawTime)
        nameError = if (name.isBlank()) words.nameRequired else null
        timeError = if (rawTime.isNotEmpty() && time == null) words.timeInvalid else null
        if (nameError == null && timeError == null) {
            if (existing != null) {
                app.updateService(
                    existing.copy(
                        name = name,
                        date = date.toIso(),
                        time = time,
                        note = noteField.text.toString().trim(),
                    ),
                )
                app.back()
            } else {
                val id = app.createService(name, date.toIso(), time, noteField.text.toString())
                app.replaceRoute(Route.Service(id))
            }
        }
        Unit
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        ScreenHeader(
            title = if (existing == null) words.newService else words.editService,
            onBack = { app.back() },
        )
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextField(
                state = nameField,
                label = words.serviceName,
                placeholder = words.serviceNamePlaceholder,
                error = nameError,
                clearable = true,
            )
            Column {
                Text(
                    words.serviceDate,
                    style = Theme[typography][label],
                    color = Theme[colors][textSecondary],
                    modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
                )
                MonthCalendar(selected = date, today = remember { CivilDate.today() }, onSelect = { date = it })
                Text(
                    formatLongDate(date),
                    style = Theme[typography][heading],
                    color = Theme[colors][text],
                    modifier = Modifier.padding(start = 4.dp, top = 8.dp),
                )
            }
            TextField(
                state = timeField,
                label = words.serviceTime,
                placeholder = words.serviceTimePlaceholder,
                error = timeError,
                clearable = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
            )
            TextField(
                state = noteField,
                label = words.serviceNote,
                placeholder = words.serviceNotePlaceholder,
                singleLine = false,
                maxLines = 4,
            )
            if (existing != null) {
                Button(
                    text = words.delete,
                    onClick = { confirmDelete = true },
                    variant = ButtonVariant.Ghost,
                    size = ButtonSize.Medium,
                )
            }
            Spacer(Modifier.height(4.dp))
        }
        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
            Button(
                text = words.save,
                onClick = save,
                modifier = Modifier.fillMaxWidth(),
                variant = ButtonVariant.Primary,
                size = ButtonSize.Large,
            )
        }
    }
}

/** A month grid, weeks starting Monday, tapped to pick a day. */
@Composable
private fun MonthCalendar(selected: CivilDate, today: CivilDate, onSelect: (CivilDate) -> Unit) {
    val words = LocalWords.current
    var monthAnchor by remember { mutableStateOf(CivilDate(selected.year, selected.month, 1)) }
    Card {
        Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    icon = Lucide.ChevronLeft,
                    contentDescription = "Previous month",
                    onClick = { monthAnchor = CivilDate.fromDays(monthAnchor.toDays() - 1).let { CivilDate(it.year, it.month, 1) } },
                )
                Text(
                    "${monthName(monthAnchor.month)} ${monthAnchor.year}",
                    style = Theme[typography][heading],
                    color = Theme[colors][text],
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    icon = Lucide.ChevronRight,
                    contentDescription = "Next month",
                    onClick = { monthAnchor = CivilDate.fromDays(monthAnchor.toDays() + 32).let { CivilDate(it.year, it.month, 1) } },
                )
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                for (weekday in 0..6) {
                    Text(
                        weekdayShort(weekday).take(1),
                        style = Theme[typography][caption],
                        color = Theme[colors][textTertiary],
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            monthGrid(monthAnchor.year, monthAnchor.month).chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth()) {
                    week.forEach { day ->
                        Box(
                            Modifier.weight(1f).aspectRatio(1f).padding(2.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (day != null) {
                                val date = CivilDate(monthAnchor.year, monthAnchor.month, day)
                                val isSelected = date == selected
                                val isToday = date == today
                                val shape = CircleShape
                                Box(
                                    Modifier
                                        .fillMaxSize()
                                        .clip(shape)
                                        .then(
                                            if (isSelected) Modifier.background(Theme[colors][accent], shape)
                                            else if (isToday) Modifier.border(1.dp, Theme[colors][strokeStrong], shape)
                                            else Modifier,
                                        )
                                        .clickable(onClickLabel = words.dateLabel) { onSelect(date) }
                                        .semantics { contentDescription = formatLongDate(date) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        day.toString(),
                                        style = Theme[typography][label].copy(
                                            fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Normal,
                                        ),
                                        color = if (isSelected) Theme[colors][onAccent] else Theme[colors][text],
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
