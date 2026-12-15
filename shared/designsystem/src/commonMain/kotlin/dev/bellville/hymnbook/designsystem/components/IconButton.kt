package dev.bellville.hymnbook.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.composeunstyled.UnstyledButton
import com.composeunstyled.UnstyledIcon
import com.composeunstyled.theme.Theme
import dev.bellville.hymnbook.designsystem.LocalDesktopLayout
import dev.bellville.hymnbook.designsystem.accent
import dev.bellville.hymnbook.designsystem.colors
import dev.bellville.hymnbook.designsystem.radiusMedium
import dev.bellville.hymnbook.designsystem.radii
import dev.bellville.hymnbook.designsystem.rememberHoverIndication
import dev.bellville.hymnbook.designsystem.textSecondary

/** A 48dp square icon-only button for toolbars and rows. [contentDescription] is required for accessibility. */
@Composable
fun IconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = Theme[colors][textSecondary],
    /** Fill behind the icon; transparent for toolbar use, the accent for a primary action. */
    containerColor: Color = Color.Transparent,
    iconSize: Dp = 20.dp,
) {
    val desktop = LocalDesktopLayout.current
    val shape = RoundedCornerShape(if (desktop) 8.dp else Theme[radii][radiusMedium])
    val glyph = if (desktop && iconSize == 20.dp) 18.dp else iconSize
    UnstyledButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .handCursor(enabled)
            .size(MinTouchTarget)
            .clip(shape)
            .background(containerColor)
            .alpha(if (enabled) 1f else 0.45f),
        // On a filled button the focus ring is in the icon's color, which shows on the fill.
        indication = rememberHoverIndication(tint, ring = if (containerColor.alpha > 0f) tint else Theme[colors][accent], shape = shape),
    ) {
        UnstyledIcon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(glyph))
    }
}
