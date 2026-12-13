package io.github.syedmsidsm.kaagaz

import org.junit.Assert.assertEquals
import org.junit.Test

class SpokenTest {
    @Test fun mathsSignsAreReadAsWords() {
        assertEquals("13 घटा 7 करो", spoken("13 − 7 करो", Language.HINDI))
        assertEquals("7 plus 8 equals 15", spoken("7 + 8 = 15", Language.ENGLISH))
    }
}
