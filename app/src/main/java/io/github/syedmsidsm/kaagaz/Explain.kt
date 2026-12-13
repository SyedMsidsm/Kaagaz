package io.github.syedmsidsm.kaagaz

import io.github.syedmsidsm.kaagaz.mistakes.Method
import io.github.syedmsidsm.kaagaz.mistakes.Sum
import io.github.syedmsidsm.kaagaz.mistakes.troubleColumn

val Method.title: String
    get() = when (this) {
        Method.RIGHT -> "The right way"
        Method.SMALLER_FROM_LARGER -> "Smaller from larger"
        Method.BORROW_NO_REDUCE -> "Borrow without reducing"
        Method.BORROW_ACROSS_ZERO -> "Borrow across zero"
        Method.ZERO_MINUS_N -> "0 − N = N"
        Method.FORGOT_CARRY -> "Forgot the carry"
        Method.WHOLE_COLUMN -> "Writes the whole column sum"
    }

val Method.addsOnly get() = this == Method.FORGOT_CARRY || this == Method.WHOLE_COLUMN

val columnNames = listOf("ones", "tens", "hundreds")

fun digitAt(n: Int, column: Int): Int {
    var rest = n
    repeat(column) { rest /= 10 }
    return rest % 10
}

/**
 * The one red mark: which digit of the page is circled, in which column, and what the pen writes
 * beside it. [onTop] is the top number's row, otherwise the child's answer.
 */
data class Mark(val onTop: Boolean, val column: Int, val note: String, val width: Int = 1)

data class Explanation(val headline: String, val detail: String, val mark: Mark)

/** What the adult reads about [method] on [sum]. Only call it for a mistake that fits. */
fun explain(sum: Sum, method: Method): Explanation {
    val i = troubleColumn(sum, method)!!
    val top = digitAt(sum.top, i)
    val bottom = digitAt(sum.bottom, i)
    val total = top + bottom
    val col = columnNames[i]
    val next = columnNames[i + 1]
    val n = digitAt(sum.top, i + 1)
    val hundreds = digitAt(sum.top, 2)
    fun lent(column: Int, digit: Int) = Mark(true, column, "this $digit should be ${digit - 1}")
    fun answer(column: Int, width: Int = 1) = Mark(false, column, "look at the ${columnNames[column]}", width)

    return when (method) {
        Method.SMALLER_FROM_LARGER -> Explanation(
            "Takes the smaller digit from the larger",
            "In the $col, $top − $bottom was turned round to $bottom − $top.",
            answer(i),
        )
        Method.BORROW_NO_REDUCE -> if (n == 0) Explanation(
            "Borrowed 10 across a 0, but never reduced the $hundreds",
            "The tens had nothing to give, so the hundreds had to lend first.",
            lent(2, hundreds),
        ) else Explanation(
            "Borrowed 10 for the $col, but never reduced the $n",
            "The $next lent a ten, so $n becomes ${n - 1}.",
            lent(i + 1, n),
        )
        Method.BORROW_ACROSS_ZERO -> Explanation(
            "Borrowed across the 0, but never reduced the $hundreds",
            "The hundreds lent through the 0, so $hundreds becomes ${hundreds - 1}.",
            lent(2, hundreds),
        )
        Method.ZERO_MINUS_N -> Explanation(
            "Wrote the bottom digit under a 0",
            "In the $col, 0 − $bottom is not $bottom. A ten has to be borrowed.",
            answer(i),
        )
        Method.FORGOT_CARRY -> Explanation(
            "Kept the ${total % 10} of $total and dropped the 1",
            "$top + $bottom = $total, so 1 has to be carried to the $next.",
            answer(i + 1),
        )
        Method.WHOLE_COLUMN -> Explanation(
            "Wrote all of $total in the $col place",
            "Only one digit fits in a column. The 1 of $total belongs in the $next.",
            answer(i, width = 2),
        )
        Method.RIGHT -> error("not a mistake")
    }
}
