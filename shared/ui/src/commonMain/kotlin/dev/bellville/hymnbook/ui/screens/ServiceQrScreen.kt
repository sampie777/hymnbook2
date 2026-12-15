package dev.bellville.hymnbook.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Share2
import com.composeunstyled.Text
import com.composeunstyled.theme.Theme
import dev.bellville.hymnbook.core.events.CivilDate
import dev.bellville.hymnbook.core.events.ServiceQr
import dev.bellville.hymnbook.designsystem.bodySmall
import dev.bellville.hymnbook.designsystem.caption
import dev.bellville.hymnbook.designsystem.colors
import dev.bellville.hymnbook.designsystem.components.Button
import dev.bellville.hymnbook.designsystem.components.ButtonSize
import dev.bellville.hymnbook.designsystem.components.ButtonVariant
import dev.bellville.hymnbook.designsystem.heading
import dev.bellville.hymnbook.designsystem.radii
import dev.bellville.hymnbook.designsystem.radiusLarge
import dev.bellville.hymnbook.designsystem.text
import dev.bellville.hymnbook.designsystem.textSecondary
import dev.bellville.hymnbook.designsystem.textTertiary
import dev.bellville.hymnbook.designsystem.typography
import dev.bellville.hymnbook.ui.AppViewModel
import dev.bellville.hymnbook.ui.LocalWords
import dev.bellville.hymnbook.ui.Route
import dev.bellville.hymnbook.ui.components.EmptyState
import dev.bellville.hymnbook.ui.components.ScreenHeader
import dev.bellville.hymnbook.ui.components.ToastHostState
import dev.bellville.hymnbook.ui.countLabel
import dev.bellville.hymnbook.ui.qrPngBytes
import dev.bellville.hymnbook.ui.rememberQrBitmap
import dev.bellville.hymnbook.ui.rememberQrImageExporter

/** A service's hymn list as one QR code that can be saved as an image or shared to another app. */
@Composable
fun ServiceQrScreen(app: AppViewModel, route: Route.ServiceQr, toast: ToastHostState) {
    val words = LocalWords.current
    val state by app.eventsState.collectAsStateWithLifecycle()
    val catalogue by app.catalogueState.collectAsStateWithLifecycle()
    val service = state.byId(route.eventId)

    if (service == null) {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader(title = words.qrTitle, onBack = { app.back() })
            EmptyState(title = words.servicesEmpty, hint = words.servicesEmptyHint)
        }
        return
    }

    val qrText = remember(service, catalogue.bundles) {
        ServiceQr.encode(service) { uuid -> catalogue.bundles[uuid]?.abbreviation.orEmpty() }
    }
    val bitmap = rememberQrBitmap(qrText, 300)
    val exporter = rememberQrImageExporter()
    val fileName = remember(service.name) {
        val slug = service.name.lowercase().map { if (it.isLetterOrDigit()) it else '-' }.joinToString("").trim('-').ifEmpty { "service" }
        "hymnbook-$slug-qr.png"
    }
    val today = remember { CivilDate.today() }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(title = words.qrTitle, subtitle = service.name, onBack = { app.back() })
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(10.dp))
            val shape = RoundedCornerShape(Theme[radii][radiusLarge])
            Box(
                Modifier.fillMaxWidth().widthIn(max = 340.dp).clip(shape).background(Color.White).padding(10.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = "${words.qrDescriptionPrefix} ${service.name}",
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                        contentScale = ContentScale.Fit,
                    )
                } else {
                    Box(Modifier.fillMaxWidth().aspectRatio(1f).padding(16.dp), contentAlignment = Alignment.Center) {
                        Text(
                            words.qrTooLarge,
                            style = Theme[typography][bodySmall],
                            color = Color.Black,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "${service.name} · ${service.whenLabel(today)} · ${countLabel(service.songs.size, "hymn")}",
                style = Theme[typography][heading],
                color = Theme[colors][text],
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                words.qrHint,
                style = Theme[typography][bodySmall],
                color = Theme[colors][textTertiary],
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                text = words.saveImage,
                onClick = {
                    val png = qrPngBytes(qrText, 1024)
                    if (png != null) exporter.save(png, fileName) else toast.show(words.qrTooLarge)
                },
                modifier = Modifier.weight(1f),
                variant = ButtonVariant.Outline,
                size = ButtonSize.Large,
                leadingIcon = Lucide.Download,
            )
            Button(
                text = words.shareImage,
                onClick = {
                    val png = qrPngBytes(qrText, 1024)
                    if (png != null) exporter.share(png, fileName, service.name) else toast.show(words.qrTooLarge)
                },
                modifier = Modifier.weight(1f),
                variant = ButtonVariant.Primary,
                size = ButtonSize.Large,
                leadingIcon = Lucide.Share2,
            )
        }
    }
}
