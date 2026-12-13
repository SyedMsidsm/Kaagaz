package io.github.syedmsidsm.kaagaz.mistakes

/** A column sum a child works on paper: two whole numbers and + or −. */
data class Sum(val top: Int, val bottom: Int, val op: Op) {
    enum class Op(val symbol: String) { ADD("+"), SUBTRACT("−") }

    override fun toString() = "$top ${op.symbol} $bottom"
}
