package dev.bellville.hymnbook.core.share

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.google.zxing.BinaryBitmap
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer

/** Decodes a QR code from PNG/JPEG bytes with ZXing. Large photos are scaled down first. */
class AndroidQrImageDecoder : QrImageDecoder {
    override fun decode(bytes: ByteArray): String? {
        if (bytes.isEmpty()) return null
        val original = runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull() ?: return null
        val bitmap = if (maxOf(original.width, original.height) > MAX_EDGE) {
            val scale = MAX_EDGE.toFloat() / maxOf(original.width, original.height)
            runCatching {
                Bitmap.createScaledBitmap(original, (original.width * scale).toInt().coerceAtLeast(1), (original.height * scale).toInt().coerceAtLeast(1), true)
            }.getOrDefault(original)
        } else {
            original
        }
        return decodeBitmap(bitmap) ?: if (bitmap !== original) decodeBitmap(original) else null
    }

    private fun decodeBitmap(bitmap: Bitmap): String? {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return null
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val source = RGBLuminanceSource(width, height, pixels)
        val reader = QRCodeReader()
        return runCatching { reader.decode(BinaryBitmap(HybridBinarizer(source))).text }.getOrNull()
    }

    private companion object {
        const val MAX_EDGE = 1600
    }
}
