package io.github.syedmsidsm.kaagaz.mistakes

import kotlin.math.abs

/** The correct way of working a column sum, and the known mistaken ways. */
enum class Method {
    RIGHT,
    SMALLER_FROM_LARGER,
    BORROW_NO_REDUCE,
    BORROW_ACROSS_ZERO,
    ZERO_MINUS_N,
    FORGOT_CARRY,
    WHOLE_COLUMN;

    /** The answer this way of working gives, or null if it does not apply to [sum]. */
    fun answer(sum: Sum): Int? {
        val (top, bottom, op) = sum
        if (top !in 0..999 || bottom !in 0..999) return null
        return when (op) {
            Sum.Op.ADD -> when (this) {
                RIGHT -> top + bottom
                FORGOT_CARRY -> {
                    // The leftmost column has nowhere to carry to, so the child writes it in full.
                    val leftmost = maxOf(top, bottom).toString().lastIndex
                    columns {
                        val total = digit(top, it) + digit(bottom, it)
                        if (it == leftmost) total else total % 10
                    }
                }
                WHOLE_COLUMN -> columns { digit(top, it) + digit(bottom, it) }
                else -> null
            }
            Sum.Op.SUBTRACT ->
                if (top < bottom || this == FORGOT_CARRY || this == WHOLE_COLUMN) null
                else subtract(top, bottom)
        }
    }

    private fun subtract(top: Int, bottom: Int): Int {
        val t = IntArray(3) { digit(top, it) } // changes as columns lend
        return columns { i ->
            val b = digit(bottom, i)
            when {
                this == SMALLER_FROM_LARGER -> abs(t[i] - b)
                t[i] >= b -> t[i] - b
                this == ZERO_MINUS_N && t[i] == 0 -> b
                else -> {
                    if (this != BORROW_NO_REDUCE) lend(t, i + 1)
                    t[i] + 10 - b
                }
            }
        }
    }

    private fun lend(t: IntArray, from: Int) {
        var i = from
        while (t[i] == 0) {
            t[i] = 9
            if (this == BORROW_ACROSS_ZERO) return // forgets to take from the next digit
            i++
        }
        t[i]--
    }
}

internal fun digit(n: Int, column: Int) = when (column) {
    0 -> n % 10
    1 -> n / 10 % 10
    else -> n / 100
}

/** Works the three columns, ones first, writing each result to the left of the last. */
private fun columns(write: (Int) -> Int): Int {
    var written = ""
    for (i in 0..2) written = "${write(i)}$written"
    return written.toInt()
}
