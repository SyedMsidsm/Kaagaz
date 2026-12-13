package io.github.syedmsidsm.kaagaz

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private fun says(digit: Int, sure: Float) = FloatArray(10).also { it[digit] = sure }

class DigitReaderTest {
    @Test
    fun joinsDigitsAndRefusesADoubtfulOne() {
        assertEquals(403, numberFrom(listOf(says(4, 0.99f), says(0, 0.95f), says(3, 1f))))
        assertNull(numberFrom(listOf(says(4, 0.99f), says(6, 0.6f))))
    }
}
