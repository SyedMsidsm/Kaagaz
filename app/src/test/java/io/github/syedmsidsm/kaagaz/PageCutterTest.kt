package io.github.syedmsidsm.kaagaz

import io.github.syedmsidsm.kaagaz.mistakes.Sum
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val W = 400
private const val H = 400

private class Paper {
    val gray = IntArray(W * H) { 220 }

    fun rect(x: Int, y: Int, w: Int, h: Int, shade: Int = 40) {
        for (row in y until y + h) for (col in x until x + w) gray[row * W + col] = shade
    }

    /** Stands in for a handwritten digit: a ring, 36 wide and 60 tall. */
    fun digit(x: Int, y: Int) {
        rect(x, y, 36, 6)
        rect(x, y + 54, 36, 6)
        rect(x, y, 6, 60)
        rect(x + 30, y, 6, 60)
    }

    /** A dark notebook rule, two pixels thick, that drops 12 pixels across the page. */
    fun tiltedRule(y: Int) {
        for (x in 0 until W) rect(x, y + x * 12 / W, 1, 2, 90)
    }

    fun cut() = cutPage(gray, W, H)
}

private fun sum(sign: Paper.() -> Unit) = Paper().apply {
    // Notebook rules and a margin, running through the digits.
    for (y in listOf(70, 160, 290)) rect(0, y, W, 2, 120)
    rect(30, 0, 2, H, 120)
    for (y in listOf(20, 115, 215, 340, 370)) tiltedRule(y)
    digit(180, 40); digit(240, 40)
    sign()
    digit(180, 140); digit(240, 140)
    rect(110, 225, 190, 6)
    digit(180, 260); digit(240, 260)
}

class PageCutterTest {
    @Test
    fun cutsASubtractionOnRuledPaper() {
        val page = sum { rect(120, 168, 34, 6) }.cut()!!
        assertEquals(Sum.Op.SUBTRACT, page.op)
        assertEquals(listOf(2, 2, 2), listOf(page.top.size, page.bottom.size, page.answer.size))
        for (digit in page.top + page.bottom + page.answer) {
            assertEquals(784, digit.size)
            assertTrue("strokes are visible", digit.max() > 0.9f)
            assertEquals("border stays empty", 0f, (0..27).sumOf { digit[it].toDouble() }.toFloat())
        }
    }

    @Test
    fun readsAPlusSign() {
        val page = sum { rect(120, 168, 36, 6); rect(135, 153, 6, 36) }.cut()!!
        assertEquals(Sum.Op.ADD, page.op)
    }

    @Test
    fun ignoresABorrowMarkAboveTheTopNumber() {
        val page = sum { rect(120, 168, 34, 6); rect(186, 4, 10, 24) }.cut()!!
        assertEquals(2, page.top.size)
    }

    @Test
    fun blankPaperIsNotASum() {
        assertNull(Paper().cut())
    }
}
