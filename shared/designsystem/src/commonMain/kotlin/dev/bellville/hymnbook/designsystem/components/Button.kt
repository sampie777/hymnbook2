package dev.bellville.hymnbook.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composeunstyled.ProvideContentColor
import com.composeunstyled.Text
import com.composeunstyled.UnstyledButton
import com.composeunstyled.UnstyledIcon
import com.composeunstyled.theme.Theme
import dev.bellville.hymnbook.designsystem.rememberHoverIndication
import dev.bellville.hymnbook.designsystem.accent
import dev.bellville.hymnbook.designsystem.colors
import dev.bellville.hymnbook.designsystem.danger
import dev.bellville.hymnbook.designsystem.inverse
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import dev.bellville.hymnbook.designsystem.label
import dev.bellville.hymnbook.designsystem.onAccent
import dev.bellville.hymnbook.designsystem.onInverse
import dev.bellville.hymnbook.designsystem.LocalDesktopLayout
import dev.bellville.hymnbook.designsystem.strokeStrong
import dev.bellville.hymnbook.designsystem.surface3
import dev.bellville.hymnbook.designsystem.text as textColor
import dev.bellville.hymnbook.designsystem.typography

/** The pointing hand under the mouse while [enabled], as a link has: what it's over can be clicked. */
fun Modifier.handCursor(enabled: Boolean = true): Modifier = if (enabled) pointerHoverIcon(PointerIcon.Hand) else this

/** [Inverse] is the text color filled in, for a strong action that isn't the screen's one primary, like Run now. */
enum class ButtonVariant { Primary, Secondary, Outline, Ghost, Danger, Inverse }

/** [desktopHeight] is the height under a mouse, where a button needn't be a thumb's size. */
enum class ButtonSize(val height: Dp, val horizontalPadding: Dp, val iconSize: Dp, val fontSize: TextUnit, val desktopHeight: Dp) {
    Small(36.dp, 14.dp, 15.dp, 13.sp, 30.dp),
    Medium(44.dp, 18.dp, 16.dp, 14.sp, 36.dp),
    Large(52.dp, 22.dp, 16.dp, 15.sp, 42.dp),
}

/**
 * The one button: always a pill. Style comes from [variant] and [size]; call sites don't restyle it.
 * A large primary button, the screen's main action, glows in the accent under it.
 */
@Composable
fun Button(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ButtonVariant = ButtonVariant.Primary,
    size: ButtonSize = ButtonSize.Medium,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null,
    /** An icon after the label instead, like the arrow on "Continue". */
    trailingIcon: ImageVector? = null,
    /** Spoken label when it needs to differ from what the button shows. */
    accessibleLabel: String? = null,
) {
    val shape = CircleShape
    val (container, content) = when (variant) {
        ButtonVariant.Primary -> Theme[colors][accent] to Theme[colors][onAccent]
        ButtonVariant.Secondary -> Theme[colors][surface3] to Theme[colors][textColor]
        ButtonVariant.Outline -> Color.Transparent to Theme[colors][textColor]
        ButtonVariant.Ghost -> Color.Transparent to Theme[colors][textColor]
        ButtonVariant.Danger -> Theme[colors][danger] to Color.White
        ButtonVariant.Inverse -> Theme[colors][inverse] to Theme[colors][onInverse]
    }
    val outline = if (variant == ButtonVariant.Outline) {
        Modifier.border(1.dp, Theme[colors][strokeStrong], shape)
    } else {
        Modifier
    }
    val glow = if (variant == ButtonVariant.Primary && size == ButtonSize.Large && enabled) {
        Modifier.glow(shape, Shadow(radius = 18.dp, color = container.copy(alpha = 0.35f), offset = DpOffset(0.dp, 6.dp)))
    } else {
        Modifier
    }
    val main = variant == ButtonVariant.Primary || variant == ButtonVariant.Danger || variant == ButtonVariant.Inverse

    UnstyledButton(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier
            .then(if (accessibleLabel == null) Modifier else Modifier.semantics { contentDescription = accessibleLabel })
            .handCursor(enabled && !loading)
            .defaultMinSize(minHeight = if (LocalDesktopLayout.current) size.desktopHeight else size.height)
            .alpha(if (enabled) 1f else 0.45f)
            .then(glow)
            .then(outline)
            // Clipped after the glow, so the glow spreads past the pill and the press stays inside it.
            .clip(shape)
            .background(container, shape),
        // On a filled pill the keyboard's focus ring is in the text color: the accent would vanish on the accent.
        indication = rememberHoverIndication(content, ring = if (main) content else Theme[colors][accent], shape = shape),
        contentPadding = PaddingValues(horizontal = size.horizontalPadding),
    ) {
        ProvideContentColor(content) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(ButtonIconGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when {
                    loading -> Spinner(Modifier.size(size.iconSize), color = content)
                    leadingIcon != null -> UnstyledIcon(leadingIcon, contentDescription = null, modifier = Modifier.size(size.iconSize), tint = content)
                }
                Text(
                    text,
                    style = Theme[typography][label].copy(
                        fontSize = size.fontSize,
                        fontWeight = if (main) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    // Large text wraps to a second line inside the pill rather than running out of it.
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f, fill = false)
                        .then(if (accessibleLabel == null) Modifier else Modifier.clearAndSetSemantics {}),
                )
                if (trailingIcon != null && !loading) {
                    UnstyledIcon(trailingIcon, contentDescription = null, modifier = Modifier.size(size.iconSize), tint = content)
                }
            }
        }
    }
}

private val ButtonIconGap = 8.dp

/** Width for one line of [text] in a ghost button with a leading icon. */
@Composable
fun ButtonSize.labelledIconWidth(text: String): Dp {
    val measurer = rememberTextMeasurer()
    val style = Theme[typography][label].copy(fontSize = fontSize, fontWeight = FontWeight.Medium)
    return with(LocalDensity.current) {
        (measurer.measure(text, style = style, maxLines = 1, softWrap = false).size.width +
            2 * horizontalPadding.roundToPx() + iconSize.roundToPx() + ButtonIconGap.roundToPx()).toDp()
    }
}
