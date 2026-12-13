package io.github.syedmsidsm.kaagaz.mistakes

import io.github.syedmsidsm.kaagaz.mistakes.Diagnosis.Ambiguous
import io.github.syedmsidsm.kaagaz.mistakes.Diagnosis.Correct
import io.github.syedmsidsm.kaagaz.mistakes.Diagnosis.OneMistake
import io.github.syedmsidsm.kaagaz.mistakes.Diagnosis.Unknown
import io.github.syedmsidsm.kaagaz.mistakes.Method.BORROW_ACROSS_ZERO
import io.github.syedmsidsm.kaagaz.mistakes.Method.BORROW_NO_REDUCE
import io.github.syedmsidsm.kaagaz.mistakes.Method.FORGOT_CARRY
import io.github.syedmsidsm.kaagaz.mistakes.Method.SMALLER_FROM_LARGER
import io.github.syedmsidsm.kaagaz.mistakes.Method.WHOLE_COLUMN
import io.github.syedmsidsm.kaagaz.mistakes.Method.ZERO_MINUS_N
import org.junit.Assert.assertEquals
import org.junit.Test

class MistakesTest {
    private fun minus(top: Int, bottom: Int) = Sum(top, bottom, Sum.Op.SUBTRACT)
    private fun plus(top: Int, bottom: Int) = Sum(top, bottom, Sum.Op.ADD)

    /** Expected answers in [Method] order; null where the method does not apply. */
    private fun check(sum: Sum, vararg expected: Int?) =
        assertEquals("$sum", expected.toList(), Method.entries.map { it.answer(sum) })

    @Test fun sum53minus17() = check(minus(53, 17), 36, 44, 46, 36, 36, null, null)
    @Test fun sum60minus24() = check(minus(60, 24), 36, 44, 46, 36, 44, null, null)
    @Test fun sum52minus17() = check(minus(52, 17), 35, 45, 45, 35, 35, null, null)
    @Test fun sum403minus127() = check(minus(403, 127), 276, 324, 386, 376, 276, null, null)
    @Test fun sum47plus38() = check(plus(47, 38), 85, null, null, null, null, 75, 715)

    @Test fun forgotCarryKeepsTheLeftmostColumnInFull() {
        check(plus(58, 67), 125, null, null, null, null, 115, 1115)
        check(plus(5, 47), 52, null, null, null, null, 42, 412)
        check(plus(58, 61), 119, null, null, null, null, 119, 119)
    }

    @Test fun diagnoses() {
        val minus53 = minus(53, 17)
        assertEquals(OneMistake(BORROW_NO_REDUCE), diagnose(minus53, 46))
        assertEquals(OneMistake(SMALLER_FROM_LARGER), diagnose(minus53, 44))
        assertEquals(Correct, diagnose(minus53, 36))
        assertEquals(Unknown, diagnose(minus53, 50))
        assertEquals(Ambiguous(listOf(SMALLER_FROM_LARGER, ZERO_MINUS_N)), diagnose(minus(60, 24), 44))
        assertEquals(OneMistake(BORROW_ACROSS_ZERO), diagnose(minus(403, 127), 376))
        assertEquals(OneMistake(FORGOT_CARRY), diagnose(plus(47, 38), 75))
        assertEquals(OneMistake(WHOLE_COLUMN), diagnose(plus(47, 38), 715))
        assertEquals(Ambiguous(listOf(SMALLER_FROM_LARGER, BORROW_NO_REDUCE)), diagnose(minus(52, 17), 45))
    }

    @Test fun sumsOutsideTheRangeAreUnknown() {
        check(minus(17, 53), null, null, null, null, null, null, null)
        assertEquals(Unknown, diagnose(plus(1000, 1), 1001))
    }

    /** All sums up to 999, so also every 2-digit one; runs every method to catch a borrow off the end. */
    @Test fun everyValidSum() {
        for (top in 0..999) for (bottom in 0..999) {
            for (sum in listOf(plus(top, bottom), minus(top, bottom))) {
                if (sum.op == Sum.Op.SUBTRACT && top < bottom) continue
                val right = if (sum.op == Sum.Op.ADD) top + bottom else top - bottom
                Method.entries.forEach { it.answer(sum) }
                assertEquals(right, Method.RIGHT.answer(sum))
                assertEquals(Correct, diagnose(sum, right))
            }
        }
    }
}
