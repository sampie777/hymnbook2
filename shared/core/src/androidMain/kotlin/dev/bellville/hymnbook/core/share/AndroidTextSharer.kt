package dev.bellville.hymnbook.core.share

import android.content.Context
import android.content.Intent

/** Opens the system share sheet over whatever app is in front. Failures (no share target) are ignored. */
class AndroidTextSharer(private val context: Context) : TextSharer {
    override fun share(subject: String, text: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(send, subject).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        runCatching { context.startActivity(chooser) }
    }
}
