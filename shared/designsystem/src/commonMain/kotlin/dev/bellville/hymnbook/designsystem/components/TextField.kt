package dev.bellville.hymnbook.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.X
import com.composeunstyled.Text
import com.composeunstyled.TextInput
import com.composeunstyled.UnstyledButton
import com.composeunstyled.UnstyledIcon
import com.composeunstyled.UnstyledTextField
import com.composeunstyled.theme.Theme
import dev.bellville.hymnbook.designsystem.LocalDesktopLayout
import dev.bellville.hymnbook.designsystem.LocalDesignWords
import dev.bellville.hymnbook.designsystem.accent
import dev.bellville.hymnbook.designsystem.accentSoft
import dev.bellville.hymnbook.designsystem.accentText
import dev.bellville.hymnbook.designsystem.body
import dev.bellville.hymnbook.designsystem.caption
import dev.bellville.hymnbook.designsystem.colors
import dev.bellville.hymnbook.designsystem.danger
import dev.bellville.hymnbook.designsystem.dangerSoft
import dev.bellville.hymnbook.designsystem.label as labelStyle
import dev.bellville.hymnbook.designsystem.radii
import dev.bellville.hymnbook.designsystem.radiusMedium
import dev.bellville.hymnbook.designsystem.rememberHoverIndication
import dev.bellville.hymnbook.designsystem.strokeStrong
import dev.bellville.hymnbook.designsystem.surface
import dev.bellville.hymnbook.designsystem.text
import dev.bellville.hymnbook.designsystem.textSecondary
import dev.bellville.hymnbook.designsystem.textTertiary
import dev.bellville.hymnbook.designsystem.typography

/**
 * The one text input: optional label above, optional leading icon, clear button once non-empty,
 * helper/error text below. A focused field wears a soft ring of the accent.
 */
@Composable
fun TextField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    supportingText: String? = null,
    error: String? = null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    leadingIcon: ImageVector? = null,
    clearable: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
    focusRequester: FocusRequester? = null,
) {
    val desktop = LocalDesktopLayout.current
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val radius = Theme[radii][radiusMedium]
    val shape = RoundedCornerShape(radius)
    val borderColor = when {
        error != null -> Theme[colors][danger]
        focused -> Theme[colors][accentText]
        else -> Theme[colors][strokeStrong]
    }
    val focusRing = if (error != null) Theme[colors][dangerSoft] else Theme[colors][accentSoft]

    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (label != null) {
            Text(label, style = Theme[typography][labelStyle], color = Theme[colors][textSecondary], modifier = Modifier.padding(start = 4.dp))
        }
        UnstyledTextField(
            state = state,
            enabled = enabled,
            accessibilityLabel = label,
            textStyle = Theme[typography][body],
            textColor = Theme[colors][text],
            cursorBrush = SolidColor(Theme[colors][accent]),
            // UnstyledTextField defaults to unspecified colors, which hides the selection and its handles.
            selectionColors = LocalTextSelectionColors.current,
            lineLimits = if (singleLine) TextFieldLineLimits.SingleLine else TextFieldLineLimits.MultiLine(maxHeightInLines = maxLines),
            keyboardOptions = keyboardOptions,
            onKeyboardAction = onKeyboardAction,
            interactionSource = interactionSource,
            modifier = Modifier
                .then(focusRequester?.let { Modifier.focusRequester(it) } ?: Modifier)
                .fillMaxWidth()
                .defaultMinSize(minHeight = if (desktop) 40.dp else 52.dp)
                // Focused, a soft 4dp ring of the accent sits round the field, outside its edge.
                .drawBehind {
                    if (focused) {
                        val out = 4.dp.toPx()
                        drawRoundRect(
                            focusRing,
                            topLeft = Offset(-out, -out),
                            size = Size(size.width + out * 2, size.height + out * 2),
                            cornerRadius = CornerRadius(radius.toPx() + out),
                        )
                    }
                }
                .clip(shape)
                .background(Theme[colors][surface], shape)
                .border(1.dp, borderColor, shape)
                .padding(horizontal = 14.dp),
        ) {
            Row(
                Modifier.defaultMinSize(minHeight = if (desktop) 28.dp else 40.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leadingIcon != null) {
                    UnstyledIcon(
                        leadingIcon,
                        contentDescription = null,
                        tint = Theme[colors][textTertiary],
                        modifier = Modifier.padding(end = 10.dp).size(16.dp),
                    )
                }
                TextInput(
                    modifier = Modifier.weight(1f),
                    placeholder = placeholder?.let {
                        { Text(it, style = Theme[typography][body], color = Theme[colors][textTertiary]) }
                    },
                )
                if (clearable && state.text.isNotEmpty()) {
                    UnstyledButton(
                        onClick = { state.clearText() },
                        modifier = Modifier.padding(start = 8.dp).size(28.dp).handCursor().clip(CircleShape),
                        indication = rememberHoverIndication(Theme[colors][textTertiary]),
                    ) {
                        UnstyledIcon(
                            Lucide.X,
                            contentDescription = LocalDesignWords.current.clear,
                            tint = Theme[colors][textTertiary],
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
        val helper = error ?: supportingText
        if (helper != null) {
            Box(Modifier.padding(start = 4.dp)) {
                Text(
                    helper,
                    style = Theme[typography][caption],
                    color = if (error != null) Theme[colors][danger] else Theme[colors][textTertiary],
                )
            }
        }
    }
}
