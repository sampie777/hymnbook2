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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.composeunstyled.Text
import com.composeunstyled.theme.Theme
import dev.bellville.hymnbook.designsystem.bodySmall
import dev.bellville.hymnbook.designsystem.caption
import dev.bellville.hymnbook.designsystem.colors
import dev.bellville.hymnbook.designsystem.textSecondary
import dev.bellville.hymnbook.designsystem.textTertiary
import dev.bellville.hymnbook.designsystem.typography
import dev.bellville.hymnbook.ui.AppViewModel
import dev.bellville.hymnbook.ui.LocalAppVersion
import dev.bellville.hymnbook.ui.LocalWords
import dev.bellville.hymnbook.ui.components.InfoCard
import dev.bellville.hymnbook.ui.components.ScreenHeader

/** About the app: version, where the hymns come from, and the licences. */
@Composable
fun AboutScreen(app: AppViewModel) {
    val words = LocalWords.current
    val version = LocalAppVersion.current
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(title = words.aboutTitle, onBack = { app.back() })
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            InfoCard(
                title = words.appName,
                body = buildString {
                    append("A hymn book for Christian believers who want to carry their hymns with them. ")
                    append("Pick the song bundles your church sings and the app keeps them on the device, readable offline.\n\n")
                    if (version != null) append("Version $version\n")
                    append("A Compose Multiplatform rewrite of the Hymnbook app.")
                },
            )
            InfoCard(
                title = "Where the hymns come from",
                body = "Song bundles are served by the public Hymnbook database at jschedule.sajansen.nl, " +
                    "the same backend the original app (by Samuel-Anton Jansen, MIT licence) uses. " +
                    "The app ships three bundles (Die Halleluja, Psalms — Book of Praise 2010 and Skrifberyming) " +
                    "so it works before the first download; the bundle manager fetches the rest and keeps them updated.",
            )
            InfoCard(
                title = "Design and licences",
                body = "The interface uses the Kyllene design system (graphite surfaces, Geist type, one blue accent). " +
                    "Geist is licensed under the SIL Open Font License; the app is MIT licensed, like the original Hymnbook.",
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Not affiliated with any church or publisher. Bundle texts carry their own copyright, shown on each hymn.",
                style = Theme[typography][caption],
                color = Theme[colors][textTertiary],
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Spacer(Modifier.height(20.dp))
        }
    }
}
