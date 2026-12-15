package dev.bellville.hymnbook.core

import dev.bellville.hymnbook.core.pitch.PITCH_NOTES
import dev.bellville.hymnbook.core.pitch.pitchFrequencyHz
import dev.bellville.hymnbook.core.pitch.pitchNoteIndex
import dev.bellville.hymnbook.core.pitch.semitonesFromA4
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PitchTest {
    @Test
    fun `A4 is 440 Hz and C4 is 261 point 63 Hz`() {
        assertEquals(440.0, pitchFrequencyHz(semitonesFromA4(9, 4)), 0.0001) // A
        assertEquals(261.6256, pitchFrequencyHz(semitonesFromA4(0, 4)), 0.001) // C
        assertEquals(523.2511, pitchFrequencyHz(semitonesFromA4(0, 5)), 0.001) // C an octave up
        assertEquals(329.6276, pitchFrequencyHz(semitonesFromA4(4, 4)), 0.001) // E
    }

    @Test
    fun `the chromatic scale runs twelve semitones and an octave doubles the pitch`() {
        assertEquals(12, PITCH_NOTES.size)
        for (i in PITCH_NOTES.indices) {
            val low = pitchFrequencyHz(i, 4)
            val high = pitchFrequencyHz(i, 5)
            assertTrue(abs(high / low - 2.0) < 1e-9, "${PITCH_NOTES[i]} octave")
            val next = pitchFrequencyHz((i + 1) % 12, if (i == 11) 5 else 4)
            assertTrue(abs(next / low - 1.059463094) < 1e-6, "${PITCH_NOTES[i]} to next")
        }
    }

    @Test
    fun `a stored note name resolves to its index and unknown names fall back to C`() {
        assertEquals(0, pitchNoteIndex("C"))
        assertEquals(9, pitchNoteIndex("a"))
        assertEquals(0, pitchNoteIndex("H"))
    }
}
