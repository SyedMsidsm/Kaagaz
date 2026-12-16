package io.github.syedmsidsm.kaagaz

import org.junit.Assert.assertEquals
import org.junit.Test

class StillnessTest {
    private fun view(grey: Int) = IntArray(16) { grey }

    @Test
    fun takesOnePhotoAfterASecondOfStillness() {
        val still = Stillness()
        val shots = (0L..3000L step 100).filter { still.see(view(200), it) }
        assertEquals(listOf(1000L), shots)
    }

    @Test
    fun looksAgainOnlyAfterSomethingMoves() {
        val still = Stillness()
        val shots = (0L..5000L step 100).filter { still.see(view(if (it == 2000L) 90 else 200), it) }
        assertEquals(listOf(1000L, 3100L), shots)
    }

    @Test
    fun flickerOfAFewGreyLevelsIsNotMovement() {
        val still = Stillness()
        val shots = (0L..2000L step 100).filter { still.see(view(200 + (it % 200 / 100).toInt() * 3), it) }
        assertEquals(listOf(1000L), shots)
    }
}
