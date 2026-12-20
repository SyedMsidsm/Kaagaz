package io.github.syedmsidsm.kaagaz.mistakes

import kotlin.random.Random

/**
 * A new sum, shaped like [asked] (same sign and digit counts), on which every one of [suspects]
 * gives a different answer. Null when there is none.
 *
 * A sum where all of them go wrong is better evidence, so one where a suspect happens to be
 * right is used only when nothing else separates them.
 */
fun separatingSum(asked: Sum, suspects: List<Method>, random: Random = Random.Default): Sum? {
    // The design's own second sum (after 60 − 24) goes first, so the app agrees with the README.
    val designed = Sum(52, 17, Sum.Op.SUBTRACT)
    if (asked.op == designed.op && asked != designed && asked.top in 10..99 && asked.bottom in 10..99) {
        val answers = suspects.map { it.answer(designed) }
        if (answers.toSet().size == answers.size) return designed
    }

    var fallback: Sum? = null
    val bottoms = sameLength(asked.bottom).shuffled(random)
    for (top in sameLength(asked.top).shuffled(random)) {
        for (bottom in bottoms) {
            val sum = Sum(top, bottom, asked.op)
            val right = Method.RIGHT.answer(sum)
            if (sum == asked || right == null) continue
            val answers = suspects.map { it.answer(sum) }
            if (null in answers || answers.toSet().size < answers.size) continue
            if (right !in answers) return sum
            if (fallback == null) fallback = sum
        }
    }
    return fallback
}

/** A new sum, shaped like [asked], on which [method] goes wrong again: the retry after a lesson. */
fun trapSum(asked: Sum, method: Method, random: Random = Random.Default): Sum? {
    val bottoms = sameLength(asked.bottom).shuffled(random)
    return sameLength(asked.top).shuffled(random).asSequence()
        .flatMap { top -> bottoms.asSequence().map { Sum(top, it, asked.op) } }
        .firstOrNull { it != asked && hints(it, method).isNotEmpty() }
}

/**
 * What [childAnswer] to the separating sum says about the [suspects] from the first sum.
 * A suspect may give the right answer here (0 − N = N on 52 − 17), and then a right answer points to it:
 * the app praises the child and gives that hint on the first sum, the one they got wrong.
 */
fun narrow(suspects: List<Method>, sum: Sum, childAnswer: Int): Diagnosis {
    val fits = suspects.filter { it.answer(sum) == childAnswer }
    return when {
        fits.size == 1 -> Diagnosis.OneMistake(fits.single())
        fits.size > 1 -> Diagnosis.Ambiguous(fits)
        childAnswer == Method.RIGHT.answer(sum) -> Diagnosis.Correct
        else -> Diagnosis.Unknown
    }
}

private fun sameLength(n: Int): List<Int> = when {
    n < 10 -> (0..9).toList()
    n < 100 -> (10..99).toList()
    else -> (100..999).toList()
}
