package io.github.syedmsidsm.kaagaz

import io.github.syedmsidsm.kaagaz.mistakes.Method
import io.github.syedmsidsm.kaagaz.mistakes.Sum
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class JudgeTest {
    private val first = Attempt(Sum(60, 24, Sum.Op.SUBTRACT), 44)
    private val second = Sum(52, 17, Sum.Op.SUBTRACT)
    private val unsure = Verdict.Unsure(first, listOf(Method.SMALLER_FROM_LARGER, Method.ZERO_MINUS_N), second)

    @Test fun aWrongSecondAnswerIsHintedOnTheSecondSum() {
        val answered = Attempt(second, 45)
        assertEquals(Verdict.Found(answered, Method.SMALLER_FROM_LARGER, answered, first), judge(answered, unsure))
    }

    @Test fun aRightSecondAnswerIsHintedOnTheFirstSum() {
        val answered = Attempt(second, 35)
        assertEquals(Verdict.Found(answered, Method.ZERO_MINUS_N, first, first), judge(answered, unsure))
    }

    @Test fun anythingElseOnTheSecondSumStaysQuiet() {
        val answered = Attempt(second, 50)
        assertEquals(Verdict.Quiet(answered), judge(answered, unsure))
    }

    @Test fun aDifferentSumStartsAfresh() {
        val other = Attempt(Sum(53, 17, Sum.Op.SUBTRACT), 46)
        assertEquals(Verdict.Found(other, Method.BORROW_NO_REDUCE, other, null), judge(other, unsure))
    }

    /** Every mistake on a spread of sums can be explained. */
    @Test fun everyMistakeCanBeExplained() {
        for (top in 10..999) for (bottom in 1..999 step 7) for (op in Sum.Op.entries) {
            val sum = Sum(top, bottom, op)
            val right = Method.RIGHT.answer(sum) ?: continue
            for (method in Method.entries) {
                val wrong = method.answer(sum) ?: continue
                if (wrong != right) assertNotNull("$sum $method", explain(sum, method))
            }
        }
    }
}
