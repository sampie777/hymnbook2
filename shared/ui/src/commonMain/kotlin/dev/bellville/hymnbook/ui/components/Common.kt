package dev.bellville.hymnbook.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composeunstyled.Text
import com.composeunstyled.UnstyledButton
import com.composeunstyled.UnstyledIcon
import com.composeunstyled.theme.Theme
import dev.bellville.hymnbook.designsystem.accent
import dev.bellville.hymnbook.designsystem.accentSoft
import dev.bellville.hymnbook.designsystem.accentText
import dev.bellville.hymnbook.designsystem.body
import dev.bellville.hymnbook.designsystem.dangerSoft
import dev.bellville.hymnbook.designsystem.bodySmall
import dev.bellville.hymnbook.designsystem.caption
import dev.bellville.hymnbook.designsystem.code
import dev.bellville.hymnbook.designsystem.colors
import dev.bellville.hymnbook.designsystem.components.IconButton
import dev.bellville.hymnbook.designsystem.components.MinTouchTarget
import dev.bellville.hymnbook.designsystem.components.Spinner
import dev.bellville.hymnbook.designsystem.components.Surface
import dev.bellville.hymnbook.designsystem.components.Switch
import dev.bellville.hymnbook.designsystem.components.Toast
import dev.bellville.hymnbook.designsystem.eyebrow
import dev.bellville.hymnbook.designsystem.heading
import dev.bellville.hymnbook.designsystem.label
import dev.bellville.hymnbook.designsystem.onAccent
import dev.bellville.hymnbook.designsystem.radii
import dev.bellville.hymnbook.designsystem.radiusSmall
import dev.bellville.hymnbook.designsystem.rememberHoverIndication
import dev.bellville.hymnbook.designsystem.stroke
import dev.bellville.hymnbook.designsystem.surface
import dev.bellville.hymnbook.designsystem.surfaceElevated
import dev.bellville.hymnbook.designsystem.text
import dev.bellville.hymnbook.designsystem.textSecondary
import dev.bellville.hymnbook.designsystem.textTertiary
import dev.bellville.hymnbook.designsystem.title as titleStyle
import dev.bellville.hymnbook.designsystem.typography
import dev.bellville.hymnbook.ui.Tab
import dev.bellville.hymnbook.ui.Words
import dev.bellville.hymnbook.ui.LocalWords
import kotlinx.coroutines.delay
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.AudioLines
import com.composables.icons.lucide.CalendarDays
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Ellipsis
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.ListChecks

/** "HYMNS", the screen's title with an optional back arrow and trailing actions. */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier.fillMaxWidth().padding(start = if (onBack != null) 4.dp else 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(
                icon = Lucide.ArrowLeft,
                contentDescription = LocalWords.current.back,
                onClick = onBack,
            )
        }
        Column(Modifier.weight(1f).padding(start = if (onBack != null) 4.dp else 0.dp)) {
            Text(title, style = Theme[typography][titleStyle], color = Theme[colors][text], maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(subtitle, style = Theme[typography][bodySmall], color = Theme[colors][textTertiary], maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, content = trailing)
    }
}

/** The hymn's number in a soft accent square; a music glyph when the song has no number. */
@Composable
fun NumberBadge(number: Int?, modifier: Modifier = Modifier, size: Int = 40) {
    val shape = RoundedCornerShape(Theme[radii][radiusSmall])
    Box(
        modifier
            .size(size.dp)
            .clip(shape)
            .background(Theme[colors][accentSoft], shape),
        contentAlignment = Alignment.Center,
    ) {
        if (number != null) {
            Text(
                number.toString(),
                style = Theme[typography][code].copy(fontSize = if (number >= 1000) 13.sp else 16.sp, fontWeight = FontWeight.SemiBold),
                color = Theme[colors][accentText],
                maxLines = 1,
            )
        } else {
            UnstyledIcon(Lucide.AudioLines, contentDescription = null, tint = Theme[colors][accentText], modifier = Modifier.size(18.dp))
        }
    }
}

/** Section heading in Kyllene's spaced capitals. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = Theme[typography][eyebrow],
        color = Theme[colors][textTertiary],
        modifier = modifier.padding(top = 16.dp, bottom = 6.dp).semantics { contentDescription = text },
    )
}

/** A plain card around content, Kyllene style: flat fill plus one hairline. */
@Composable
fun Card(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier.fillMaxWidth()) {
        Column(content = content)
    }
}

/** A full-width tappable row inside a card: icon bubble, title, hint, chevron. */
@Composable
fun ListRow(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    showChevron: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier
            .fillMaxWidth()
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .semantics { contentDescription = title }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(36.dp).clip(CircleShape).background(Theme[colors][accentSoft], CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            UnstyledIcon(icon, contentDescription = null, tint = Theme[colors][accentText], modifier = Modifier.size(18.dp))
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(title, style = Theme[typography][heading], color = Theme[colors][text], maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(subtitle, style = Theme[typography][bodySmall], color = Theme[colors][textTertiary], maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        if (trailing != null) {
            trailing()
        } else if (showChevron) {
            UnstyledIcon(Lucide.ChevronRight, contentDescription = null, tint = Theme[colors][textTertiary], modifier = Modifier.size(18.dp))
        }
    }
}

/** A hairline inside a card. */
@Composable
fun RowDivider() {
    Box(Modifier.fillMaxWidth().padding(start = 62.dp).height(1.dp).background(Theme[colors][stroke]))
}

/** A row with a switch; the whole row is the touch target. */
@Composable
fun ToggleRow(
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    hint: String? = null,
    enabled: Boolean = true,
) {
    Row(
        modifier
            .fillMaxWidth()
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = Theme[typography][body], color = if (enabled) Theme[colors][text] else Theme[colors][textTertiary])
            if (hint != null) {
                Text(hint, style = Theme[typography][caption], color = Theme[colors][textTertiary])
            }
        }
        Switch(checked)
    }
}

/** A titled row that opens a choice, e.g. a setting with a segmented control under its title. */
@Composable
fun SettingBlock(title: String, modifier: Modifier = Modifier, hint: String? = null, content: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
        Text(title, style = Theme[typography][body], color = Theme[colors][text])
        if (hint != null) {
            Text(hint, style = Theme[typography][caption], color = Theme[colors][textTertiary])
        }
        Spacer(Modifier.height(8.dp))
        content()
    }
}

/** Centred "nothing here yet" card with an optional action button. */
@Composable
fun EmptyState(
    title: String,
    hint: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (icon != null) {
            Box(
                Modifier.size(56.dp).clip(CircleShape).background(Theme[colors][accentSoft], CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                UnstyledIcon(icon, contentDescription = null, tint = Theme[colors][accentText], modifier = Modifier.size(26.dp))
            }
        }
        Text(title, style = Theme[typography][heading], color = Theme[colors][text])
        Text(hint, style = Theme[typography][bodySmall], color = Theme[colors][textTertiary])
    }
}

/** An inline error banner in the danger tint. */
@Composable
fun ErrorBanner(message: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(Theme[radii][radiusSmall])
    Box(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Theme[colors][dangerSoft], shape)
            .border(1.dp, Theme[colors][stroke], shape)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Text(message, style = Theme[typography][bodySmall], color = Theme[colors][textSecondary])
    }
}

/** Text with every occurrence of [highlight] in the accent colour. */
@Composable
fun HighlightedText(
    text: String,
    highlight: String?,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    highlightColor: Color = Theme[colors][accentText],
) {
    val annotated = remember(text, highlight, highlightColor) { markMatches(text, highlight, highlightColor) }
    BasicText(
        text = annotated,
        modifier = modifier,
        style = style.copy(color = color),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

private fun markMatches(text: String, highlight: String?, color: Color): AnnotatedString {
    // Each word of a multi-word query is marked on its own, longest first so "lofsy" wins over "lof".
    val needles = highlight.orEmpty().trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.sortedByDescending { it.length }
    if (needles.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        var from = 0
        while (from < text.length) {
            var at = -1
            var hit: String? = null
            for (needle in needles) {
                val i = text.indexOf(needle, from, ignoreCase = true)
                if (i >= 0 && (at < 0 || i < at)) {
                    at = i
                    hit = needle
                }
            }
            if (at < 0 || hit == null) {
                append(text.substring(from))
                break
            }
            append(text.substring(from, at))
            withStyle(SpanStyle(color = color, fontWeight = FontWeight.SemiBold)) {
                append(text.substring(at, at + hit.length))
            }
            from = at + hit.length
        }
    }
}

/** The bottom tab bar, Kyllene style: surface fill, one top hairline, a mono count on the list tab. */
@Composable
fun TabBar(selected: Tab, listCount: Int, onSelect: (Tab) -> Unit) {
    val words: Words = LocalWords.current
    Column(Modifier.fillMaxWidth().background(Theme[colors][surface])) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Theme[colors][stroke]))
        Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
            TabItem(Tab.Songs, Lucide.AudioLines, words.tabSongs, selected == Tab.Songs, null) { onSelect(Tab.Songs) }
            TabItem(Tab.List, Lucide.ListChecks, words.tabList, selected == Tab.List, listCount.takeIf { it > 0 }) { onSelect(Tab.List) }
            TabItem(Tab.Services, Lucide.CalendarDays, words.tabServices, selected == Tab.Services, null) { onSelect(Tab.Services) }
            TabItem(Tab.More, Lucide.Ellipsis, words.tabMore, selected == Tab.More, null) { onSelect(Tab.More) }
        }
    }
}

@Composable
private fun RowScope.TabItem(tab: Tab, icon: ImageVector, label: String, selected: Boolean, badge: Int?, onClick: () -> Unit) {
    val content = if (selected) Theme[colors][accentText] else Theme[colors][textTertiary]
    Column(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box {
            UnstyledIcon(icon, contentDescription = null, tint = content, modifier = Modifier.size(22.dp))
            if (badge != null) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 12.dp, y = (-6).dp)
                        .background(Theme[colors][accent], CircleShape)
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(badge.toString(), style = Theme[typography][code].copy(fontSize = 10.sp), color = Theme[colors][onAccent], maxLines = 1)
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            style = Theme[typography][caption].copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal),
            color = content,
            maxLines = 1,
        )
    }
}

/** One toast at a time, auto-dismissed after a couple of seconds. */
class ToastHostState {
    var message: String? by mutableStateOf(null)
        private set

    fun show(text: String) {
        message = text
    }

    fun clear() {
        message = null
    }
}

@Composable
fun rememberToastHost(): ToastHostState = remember { ToastHostState() }

@Composable
fun ToastHost(state: ToastHostState) {
    val message = state.message
    if (message != null) {
        LaunchedEffect(message) {
            delay(2_000)
            if (state.message == message) state.clear()
        }
        // Sits above the tab bar and a screen's bottom action row, so a toast never hides a button.
        Box(Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 96.dp), contentAlignment = Alignment.BottomCenter) {
            Toast(message)
        }
    }
}

/** Small helper so a busy download shows a spinner where its button sits. */
@Composable
fun InlineSpinner(modifier: Modifier = Modifier) {
    Spinner(modifier.size(18.dp))
}

/** A plain text card used by the About page. */
@Composable
fun InfoCard(title: String, body: String, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = Theme[typography][heading], color = Theme[colors][text])
            Text(body, style = Theme[typography][bodySmall], color = Theme[colors][textSecondary])
        }
    }
}
