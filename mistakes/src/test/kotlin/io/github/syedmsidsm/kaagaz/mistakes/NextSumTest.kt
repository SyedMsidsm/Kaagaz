package io.github.syedmsidsm.kaagaz.mistakes

import io.github.syedmsidsm.kaagaz.mistakes.Method.SMALLER_FROM_LARGER
import io.github.syedmsidsm.kaagaz.mistakes.Method.ZERO_MINUS_N
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class NextSumTest {
    @Test fun theSecondSumSettlesSixtyMinusTwentyFour() {
        val suspects = listOf(SMALLER_FROM_LARGER, ZERO_MINUS_N)
        val next = Sum(52, 17, Sum.Op.SUBTRACT)
        assertEquals(Diagnosis.OneMistake(SMALLER_FROM_LARGER), narrow(suspects, next, 45))
        assertEquals(Diagnosis.CheckAgain(ZERO_MINUS_N), narrow(suspects, next, 35))
        assertEquals(Diagnosis.Unknown, narrow(suspects, next, 44))
        assertEquals(Diagnosis.Correct, narrow(listOf(SMALLER_FROM_LARGER), next, 35))
    }

    @Test fun aRightAnswerIsNamedOnlyIfTheMistakeShowsAgain() {
        val asked = Sum(52, 17, Sum.Op.SUBTRACT)
        val third = separatingSum(asked, listOf(ZERO_MINUS_N, Method.RIGHT), Random(1))!!
        val wrong = ZERO_MINUS_N.answer(third)!!
        val right = Method.RIGHT.answer(third)!!
        assertNotEquals(right, wrong)
        assertEquals(Diagnosis.OneMistake(ZERO_MINUS_N), narrow(listOf(ZERO_MINUS_N), third, wrong))
        assertEquals(Diagnosis.Correct, narrow(listOf(ZERO_MINUS_N), third, right))
    }

    /** One case for each set of mistakes that some 2 or 3-digit sum leaves tied. */
    @Test fun everyTieGetsASeparatingSum() {
        val ties = mutableMapOf<Pair<Sum.Op, List<Method>>, Sum>()
        for (top in 10..999) for (bottom in 10..999) for (op in Sum.Op.entries) {
            val asked = Sum(top, bottom, op)
            for (method in Method.entries) {
                val answer = method.answer(asked) ?: continue
                val found = diagnose(asked, answer)
                if (found is Diagnosis.Ambiguous) ties.putIfAbsent(op to found.methods, asked)
            }
        }
        for ((key, asked) in ties) {
            val suspects = key.second
            val next = separatingSum(asked, suspects, Random(1))
            assertNotNull("$suspects from $asked", next)
            next!!
            assertEquals(asked.op, next.op)
            assertEquals(asked.top.toString().length, next.top.toString().length)
            assertEquals(asked.bottom.toString().length, next.bottom.toString().length)
            assertEquals("$next", suspects.size, suspects.map { it.answer(next) }.toSet().size)
        }
        println("${ties.size} ties separated")
    }
}
