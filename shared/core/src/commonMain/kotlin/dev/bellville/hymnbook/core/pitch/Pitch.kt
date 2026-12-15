package dev.bellville.hymnbook.core.pitch

import kotlin.math.pow

/** Plays a reference tone (a pitch pipe). A platform seam; the JVM and tests get [NoTonePlayer]. */
interface TonePlayer {
    fun playPitch(semitonesFromA4: Int, durationMs: Long = 1_600)
    fun stop()
}

class NoTonePlayer : TonePlayer {
    override fun playPitch(semitonesFromA4: Int, durationMs: Long) = Unit
    override fun stop() = Unit
}

/** The twelve notes of the chromatic scale, starting at C. */
val PITCH_NOTES: List<String> = listOf("C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B")

/** Semitones from A4 (440 Hz) for [noteIndex] in [PITCH_NOTES] at [octave]. C4 is −9, A4 is 0. */
fun semitonesFromA4(noteIndex: Int, octave: Int = 4): Int = 12 * (octave - 4) + (noteIndex - 9)

/** Equal temperament: A4 = 440 Hz, each semitone a factor of 2^(1/12). */
fun pitchFrequencyHz(semitonesFromA4: Int): Double = 440.0 * 2.0.pow(semitonesFromA4 / 12.0)

fun pitchFrequencyHz(noteIndex: Int, octave: Int = 4): Double = pitchFrequencyHz(semitonesFromA4(noteIndex, octave))

/** The note's index in [PITCH_NOTES] for a stored name; unknown names fall back to C. */
fun pitchNoteIndex(note: String): Int = PITCH_NOTES.indexOfFirst { it.equals(note, ignoreCase = true) }.takeIf { it >= 0 } ?: 0
