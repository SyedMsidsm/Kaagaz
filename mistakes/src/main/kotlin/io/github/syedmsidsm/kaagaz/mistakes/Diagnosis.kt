package io.github.syedmsidsm.kaagaz.mistakes

sealed interface Diagnosis {
    data object Correct : Diagnosis
    data class OneMistake(val method: Method) : Diagnosis
    data class Ambiguous(val methods: List<Method>) : Diagnosis
    data object Unknown : Diagnosis

    /**
     * The child answered right, which among the suspects only [method] would. Praise them, then ask
     * a sum from `separatingSum(sum, listOf(method, Method.RIGHT))` and name it only if it shows again.
     */
    data class CheckAgain(val method: Method) : Diagnosis
}

/** Which way of working explains [childAnswer] to [sum]. */
fun diagnose(sum: Sum, childAnswer: Int): Diagnosis {
    // Checked first, so a mistake that happens to give the right answer never matches.
    if (childAnswer == Method.RIGHT.answer(sum)) return Diagnosis.Correct
    val fits = Method.entries.filter { it.answer(sum) == childAnswer }
    return when (fits.size) {
        0 -> Diagnosis.Unknown
        1 -> Diagnosis.OneMistake(fits.single())
        else -> Diagnosis.Ambiguous(fits)
    }
}
