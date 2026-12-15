package dev.bellville.hymnbook.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Minus
import com.composables.icons.lucide.Plus
import com.composeunstyled.Text
import com.composeunstyled.theme.Theme
import dev.bellville.hymnbook.core.settings.AppSettings
import dev.bellville.hymnbook.core.settings.TextScale
import dev.bellville.hymnbook.core.settings.ThemeMode
import dev.bellville.hymnbook.designsystem.caption
import dev.bellville.hymnbook.designsystem.colors
import dev.bellville.hymnbook.designsystem.components.IconButton
import dev.bellville.hymnbook.designsystem.components.SegmentedControl
import dev.bellville.hymnbook.designsystem.label
import dev.bellville.hymnbook.designsystem.textSecondary
import dev.bellville.hymnbook.designsystem.textTertiary
import dev.bellville.hymnbook.designsystem.typography
import dev.bellville.hymnbook.ui.AppViewModel
import dev.bellville.hymnbook.ui.LocalAppVersion
import dev.bellville.hymnbook.ui.LocalWords
import dev.bellville.hymnbook.ui.components.Card
import dev.bellville.hymnbook.ui.components.RowDivider
import dev.bellville.hymnbook.ui.components.ScreenHeader
import dev.bellville.hymnbook.ui.components.SectionLabel
import dev.bellville.hymnbook.ui.components.SettingBlock
import dev.bellville.hymnbook.ui.components.ToggleRow
import kotlin.math.roundToInt

/** The settings page: appearance, reading, search and history. */
@Composable
fun SettingsScreen(app: AppViewModel, settings: AppSettings) {
    val words = LocalWords.current
    val version = LocalAppVersion.current
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(title = words.settingsTitle, onBack = { app.back() })
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            SectionLabel(words.sectionAppearance)
            Card {
                SettingBlock(title = words.theme) {
                    SegmentedControl(
                        options = listOf(ThemeMode.System, ThemeMode.Light, ThemeMode.Dark),
                        selected = settings.theme,
                        onSelect = { mode -> app.updateSettings { it.copy(theme = mode) } },
                        optionLabel = {
                            when (it) {
                                ThemeMode.System -> words.themeSystem
                                ThemeMode.Light -> words.themeLight
                                ThemeMode.Dark -> words.themeDark
                            }
                        },
                    )
                }
                RowDivider()
                ToggleRow(
                    title = words.pureBlack,
                    hint = words.pureBlackHint,
                    checked = settings.pureBlack,
                    onChange = { on -> app.updateSettings { it.copy(pureBlack = on) } },
                )
                RowDivider()
                SettingBlock(title = words.textSize) {
                    SegmentedControl(
                        options = TextScale.entries,
                        selected = settings.textScale,
                        onSelect = { scale -> app.updateSettings { it.copy(textScale = scale) } },
                        optionLabel = {
                            when (it) {
                                TextScale.Small -> words.textSmall
                                TextScale.Default -> words.textDefault
                                TextScale.Large -> words.textLarge
                                TextScale.Largest -> words.textLargest
                            }
                        },
                    )
                }
            }

            SectionLabel(words.sectionReading)
            Card {
                SettingBlock(title = words.songScale, hint = "${(settings.songScale * 100).roundToInt()}%") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(Lucide.Minus, words.smaller, onClick = { app.updateSettings { it.copy(songScale = (it.songScale - 0.1f).coerceIn(0.7f, 2.2f)) } })
                        Text(
                            "${(settings.songScale * 100).roundToInt()}%",
                            style = Theme[typography][label],
                            color = Theme[colors][textSecondary],
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                        IconButton(Lucide.Plus, words.larger, onClick = { app.updateSettings { it.copy(songScale = (it.songScale + 0.1f).coerceIn(0.7f, 2.2f)) } })
                    }
                }
                RowDivider()
                ToggleRow(
                    title = words.keepAwake,
                    hint = words.keepAwakeHint,
                    checked = settings.keepScreenAwake,
                    onChange = { on -> app.updateSettings { it.copy(keepScreenAwake = on) } },
                )
                RowDivider()
                ToggleRow(
                    title = words.showVerseNumbers,
                    hint = words.showVerseNumbersHint,
                    checked = settings.showVerseNumbers,
                    onChange = { on -> app.updateSettings { it.copy(showVerseNumbers = on) } },
                )
                RowDivider()
                ToggleRow(
                    title = words.dailyHymnSetting,
                    hint = words.dailyHymnSettingHint,
                    checked = settings.dailyHymn,
                    onChange = { on -> app.updateSettings { it.copy(dailyHymn = on) } },
                )
            }

            SectionLabel(words.sectionSearch)
            Card {
                ToggleRow(
                    title = words.searchTitles,
                    checked = settings.searchInTitles,
                    onChange = { on -> app.updateSettings { it.copy(searchInTitles = on) } },
                )
                RowDivider()
                ToggleRow(
                    title = words.searchVerses,
                    checked = settings.searchInVerses,
                    onChange = { on -> app.updateSettings { it.copy(searchInVerses = on) } },
                )
                RowDivider()
                ToggleRow(
                    title = words.rememberSearch,
                    checked = settings.rememberSearch,
                    onChange = { on -> app.updateSettings { it.copy(rememberSearch = on) } },
                )
                RowDivider()
                ToggleRow(
                    title = words.recordHistory,
                    checked = settings.recordHistory,
                    onChange = { on -> app.updateSettings { it.copy(recordHistory = on) } },
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                listOfNotNull(words.appName, version?.let { "version $it" }).joinToString(" · "),
                style = Theme[typography][caption],
                color = Theme[colors][textTertiary],
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Spacer(Modifier.height(20.dp))
        }
    }
}
