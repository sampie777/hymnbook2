package dev.bellville.hymnbook.designsystem

import androidx.compose.animation.core.tween
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.composeunstyled.theme.ColorScheme
import com.composeunstyled.theme.buildThemeV2

/*
 * The Kyllene look, carried across as the hymnbook's own design system: graphite surfaces that step up
 * in lightness instead of casting shadows, one blue accent, generous radii and Geist type.
 */

// Body text sits a hair tighter than the default, as the design's -0.005em does.
// Content: every string takes its base direction from its own first strong character, so Arabic reads
// right to left — ordered and start-aligned — while English sentences are untouched.
private val baseText = TextStyle(fontFamily = Geist, letterSpacing = (-0.005).em, textDirection = TextDirection.Content)

/** Dark with true black backgrounds, for OLED screens. */
val PureBlack = ColorScheme("pure_black")

/**
 * The app theme in Herald blue. Light/dark follow the system unless a [ColorScheme] is passed:
 * `HymnbookTheme(ColorScheme.Dark) { ... }`, or [PureBlack].
 */
val HymnbookTheme = buildHymnbookTheme(AccentPalette.Blue)

private val accentThemes = AccentPalette.all.associateWith { if (it == AccentPalette.Blue) HymnbookTheme else buildHymnbookTheme(it) }

/** The app theme with the [accent] picked in Settings. */
fun hymnbookTheme(accent: AccentPalette) = accentThemes.getValue(accent)

private fun buildHymnbookTheme(palette: AccentPalette) = buildThemeV2 {
    name = "HymnbookTheme" + palette.name.takeIf { palette != AccentPalette.Blue }.orEmpty()
    colorSchemeTransitionSpec = tween(180)

    properties[radii] = mapOf(
        radiusXSmall to 6.dp,
        radiusSmall to 10.dp,
        radiusMedium to 14.dp,
        radiusLarge to 20.dp,
        radiusXLarge to 26.dp,
        radiusFull to 999.dp,
    )

    // Hierarchy comes from size and color steps, so only 400, 500 and 600 are used.
    properties[typography] = mapOf(
        display to baseText.copy(fontSize = 32.sp, lineHeight = 35.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.03).em),
        title to baseText.copy(fontSize = 22.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.02).em),
        heading to baseText.copy(fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.01).em),
        body to baseText.copy(fontSize = 15.sp, lineHeight = 22.5.sp),
        bodySmall to baseText.copy(fontSize = 13.5.sp, lineHeight = 19.5.sp),
        label to baseText.copy(fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium),
        caption to baseText.copy(fontSize = 12.sp, lineHeight = 16.sp),
        code to TextStyle(fontFamily = GeistMono, fontSize = 12.5.sp, lineHeight = 19.5.sp, textDirection = TextDirection.Ltr),
        eyebrow to baseText.copy(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.08.em),
        wordmark to baseText.copy(fontSize = 56.sp, lineHeight = 52.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.08.em),
    )

    // Selection keeps a stronger tint than accent soft, which is too faint behind selected text.
    colorScheme(ColorScheme.Light) {
        properties[colors] = lightColors(palette.light)
        defaultContentColor = Palette.LightText
        defaultIndication = rememberHoverIndication(Palette.LightText, palette.light.accent)
        defaultTextSelectionColors = TextSelectionColors(palette.light.accent, palette.light.accent.copy(alpha = 0.25f))
    }

    colorScheme(ColorScheme.Dark) {
        properties[colors] = darkColors(palette.dark)
        defaultContentColor = Palette.Text
        defaultIndication = rememberHoverIndication(Palette.Text, palette.dark.accent)
        defaultTextSelectionColors = TextSelectionColors(palette.dark.text, palette.dark.text.copy(alpha = 0.35f))
    }

    colorScheme(PureBlack) {
        properties[colors] = pureBlackColors(palette.black)
        defaultContentColor = Palette.Text
        defaultIndication = rememberHoverIndication(Palette.Text, palette.black.accent)
        defaultTextSelectionColors = TextSelectionColors(palette.black.text, palette.black.text.copy(alpha = 0.35f))
    }

    defaultTextStyle = baseText.copy(fontSize = 15.sp, lineHeight = 22.5.sp)
}
