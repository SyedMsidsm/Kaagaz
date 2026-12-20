package io.github.syedmsidsm.kaagaz.mistakes

import org.junit.Assert.assertNotEquals
import org.junit.Test
import kotlin.random.Random

class TrapSumTest {
    @Test
    fun theRetrySumSetsTheSameTrap() {
        val cases = listOf(
            Sum(42, 17, Sum.Op.SUBTRACT) to Method.SMALLER_FROM_LARGER,
            Sum(61, 24, Sum.Op.SUBTRACT) to Method.BORROW_NO_REDUCE,
            Sum(305, 128, Sum.Op.SUBTRACT) to Method.BORROW_ACROSS_ZERO,
            Sum(50, 26, Sum.Op.SUBTRACT) to Method.ZERO_MINUS_N,
            Sum(36, 28, Sum.Op.ADD) to Method.FORGOT_CARRY,
            Sum(27, 45, Sum.Op.ADD) to Method.WHOLE_COLUMN,
        )
        for ((sum, method) in cases) {
            repeat(20) { seed ->
                val next = trapSum(sum, method, Random(seed))!!
                assertNotEquals(sum, next)
                assertNotEquals("$next $method", Method.RIGHT.answer(next), method.answer(next))
            }
        }
    }
}
