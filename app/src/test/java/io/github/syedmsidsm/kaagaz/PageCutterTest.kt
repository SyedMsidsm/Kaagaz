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
    fun readsALeaningPlus() {
        val page = sum {
            for (y in 0 until 46) rect(138 - y / 2, 146 + y, 8, 1) // upright stroke, top to the right
            rect(108, 168, 40, 5)
        }.cut()!!
        assertEquals(Sum.Op.ADD, page.op)
    }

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
    fun ignoresTheBorrowedOneBesideADigit() {
        // Small and raised, between the 5 and the 3.
        val page = sum { rect(120, 168, 34, 6); rect(225, 32, 6, 28) }.cut()!!
        assertEquals(2, page.top.size)
    }

    @Test
    fun ignoresAMarkJustAboveADigit() {
        val page = sum { rect(120, 168, 34, 6); rect(192, 22, 8, 16) }.cut()!!
        assertEquals(listOf(2, 2), listOf(page.top.size, page.bottom.size))
    }

    @Test
    fun readsTheNumberUnderTheBorrowingMarks() {
        // A full-size digit left of the tens and another before the ones, as in "4 5 13".
        val page = sum { rect(120, 168, 34, 6); digit(130, 40); rect(226, 40, 6, 60) }.cut()!!
        assertEquals(2, page.top.size)
    }

    @Test
    fun keepsAFourDigitAnswer() {
        val page = sum { rect(120, 168, 36, 6); rect(135, 153, 6, 36); digit(60, 260); digit(300, 260) }.cut()!!
        assertEquals(4, page.answer.size)
    }

    @Test
    fun readsPastACarriedDigitOnItsOwnLine() {
        val page = sum { rect(120, 168, 36, 6); rect(135, 153, 6, 36); rect(186, 2, 8, 36) }.cut()!!
        assertEquals(listOf(2, 2, 2), listOf(page.top.size, page.bottom.size, page.answer.size))
    }

    @Test
    fun threeNumbersToAddAreNotRead() {
        val page = Paper().apply {
            for (y in listOf(10, 100, 190, 300)) { digit(180, y); digit(240, y) }
            rect(120, 218, 36, 6)
            rect(135, 203, 6, 36)
            rect(110, 270, 190, 6)
        }.cut()
        assertNull(page)
    }

    @Test
    fun blankPaperIsNotASum() {
        assertNull(Paper().cut())
    }
}
