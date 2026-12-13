package io.github.syedmsidsm.kaagaz

import io.github.syedmsidsm.kaagaz.mistakes.Diagnosis
import io.github.syedmsidsm.kaagaz.mistakes.Method
import io.github.syedmsidsm.kaagaz.mistakes.Sum
import io.github.syedmsidsm.kaagaz.mistakes.diagnose
import io.github.syedmsidsm.kaagaz.mistakes.hints
import io.github.syedmsidsm.kaagaz.mistakes.narrow
import io.github.syedmsidsm.kaagaz.mistakes.separatingSum
import kotlin.random.Random

/** One sum and the answer the child wrote for it. */
data class Attempt(val sum: Sum, val answer: Int)

/** What the result screen says about [attempt], the sum just checked. */
sealed interface Verdict {
    val attempt: Attempt

    data class Right(override val attempt: Attempt) : Verdict

    /** No known mistake explains it, so Kaagaz says nothing to the child. */
    data class Quiet(override val attempt: Attempt) : Verdict

    /** Two or more mistakes explain it: [next] is the sum that tells them apart. */
    data class Unsure(override val attempt: Attempt, val suspects: List<Method>, val next: Sum) : Verdict

    /**
     * One mistake fits. The hint goes on [hintOn], always a sum the child got wrong: after a right
     * answer to the second sum that is the [first] one.
     */
    data class Found(
        override val attempt: Attempt,
        val method: Method,
        val hintOn: Attempt,
        val first: Attempt?,
    ) : Verdict
}

/** [earlier] is the unsettled verdict whose second sum [attempt] may be. */
fun judge(attempt: Attempt, earlier: Verdict.Unsure?, random: Random = Random.Default): Verdict {
    val second = earlier?.takeIf { it.next == attempt.sum }
    val diagnosis = if (second == null) diagnose(attempt.sum, attempt.answer)
    else narrow(second.suspects, attempt.sum, attempt.answer)

    return when (diagnosis) {
        Diagnosis.Correct -> Verdict.Right(attempt)
        Diagnosis.Unknown -> Verdict.Quiet(attempt)
        is Diagnosis.Ambiguous -> separatingSum(attempt.sum, diagnosis.methods, random)
            ?.let { Verdict.Unsure(attempt, diagnosis.methods, it) }
            ?: Verdict.Quiet(attempt)
        is Diagnosis.OneMistake -> {
            val right = attempt.answer == Method.RIGHT.answer(attempt.sum)
            val hintOn = if (right && second != null) second.attempt else attempt
            if (hints(hintOn.sum, diagnosis.method).isEmpty()) Verdict.Quiet(attempt)
            else Verdict.Found(attempt, diagnosis.method, hintOn, second?.attempt)
        }
    }
}
