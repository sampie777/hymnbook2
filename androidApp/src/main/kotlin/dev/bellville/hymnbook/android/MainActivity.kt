package dev.bellville.hymnbook.android

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.bellville.hymnbook.core.share.IncomingQrBus
import dev.bellville.hymnbook.core.share.QrImageDecoder
import dev.bellville.hymnbook.ui.App
import org.koin.core.context.GlobalContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        handleSharedImage(intent)
        val version = runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull()
        setContent {
            App(appVersion = version)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleSharedImage(intent)
    }

    /**
     * An image shared to Hymnbook (from WhatsApp, a gallery, any app) is read here: the QR code is
     * decoded off the main thread and offered to the app, which shows the import dialog.
     */
    private fun handleSharedImage(intent: Intent?) {
        if (intent == null) return
        val action = intent.action
        if (action != Intent.ACTION_SEND && action != Intent.ACTION_SEND_MULTIPLE) return
        val type = intent.type
        if (type == null || !type.startsWith("image/")) return
        val uri = sharedUri(intent) ?: return
        val contentResolver = applicationContext.contentResolver
        Thread {
            val bytes = runCatching { contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            val text = bytes?.let { data ->
                runCatching { GlobalContext.getOrNull()?.get<QrImageDecoder>()?.decode(data) }.getOrNull()
            }
            runOnUiThread {
                val bus = GlobalContext.getOrNull()?.getOrNull<IncomingQrBus>() ?: return@runOnUiThread
                if (text != null) bus.offer(text = text) else bus.offer(error = "No QR code found in the shared image")
            }
        }.start()
    }

    private fun sharedUri(intent: Intent): Uri? = when (intent.action) {
        Intent.ACTION_SEND -> parcelableStream(intent)
        Intent.ACTION_SEND_MULTIPLE -> {
            val list = if (Build.VERSION.SDK_INT >= 33) {
                intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
            }
            list?.firstOrNull()
        }
        else -> null
    }

    private fun parcelableStream(intent: Intent): Uri? =
        if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
}
