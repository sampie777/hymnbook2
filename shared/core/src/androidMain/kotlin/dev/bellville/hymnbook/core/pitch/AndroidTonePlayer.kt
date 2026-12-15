package dev.bellville.hymnbook.core.pitch

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * A sine-wave pitch pipe on Android's AudioTrack: 16-bit mono at 44.1 kHz, with a short fade in and
 * out so the note does not click. One note at a time; a new note stops the one still sounding.
 */
class AndroidTonePlayer : TonePlayer {
    private val lock = Any()
    private var track: AudioTrack? = null

    override fun playPitch(semitonesFromA4: Int, durationMs: Long) {
        stop()
        val sampleRate = 44_100
        val frequency = pitchFrequencyHz(semitonesFromA4)
        val frames = (sampleRate * durationMs / 1000).coerceAtLeast(1).toInt()
        val fade = min(frames / 4, sampleRate / 25) // 40 ms fade at each end
        val samples = ShortArray(frames) { i ->
            val t = i.toDouble() / sampleRate
            val attack = if (i < fade) i.toDouble() / fade else 1.0
            val release = if (i > frames - fade) (frames - i).toDouble() / fade else 1.0
            val envelope = min(attack, release)
            (sin(2.0 * PI * frequency * t) * envelope * 0.3 * Short.MAX_VALUE).toInt().toShort()
        }
        val created = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setBufferSizeInBytes(samples.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        created.write(samples, 0, samples.size)
        created.play()
        synchronized(lock) { track = created }
        Thread {
            try {
                Thread.sleep(durationMs + 120)
            } catch (_: InterruptedException) {
                // Fall through to release.
            }
            synchronized(lock) {
                if (track === created) {
                    runCatching { created.stop() }
                    runCatching { created.release() }
                    track = null
                }
            }
        }.apply {
            isDaemon = true
            start()
        }
    }

    override fun stop() {
        synchronized(lock) {
            track?.let { running ->
                runCatching { if (running.playState == AudioTrack.PLAYSTATE_PLAYING) running.stop() }
                runCatching { running.release() }
            }
            track = null
        }
    }
}
