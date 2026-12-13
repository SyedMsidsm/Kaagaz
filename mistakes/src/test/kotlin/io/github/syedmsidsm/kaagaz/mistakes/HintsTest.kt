package io.github.syedmsidsm.kaagaz.mistakes

import org.junit.Assert.assertEquals
import org.junit.Test

class HintsTest {
    private fun hindi(top: Int, bottom: Int, op: Sum.Op, method: Method) =
        hints(Sum(top, bottom, op), method).map { it.hindi }

    private fun minus(top: Int, bottom: Int, method: Method) = hindi(top, bottom, Sum.Op.SUBTRACT, method)
    private fun plus(method: Method) = hindi(47, 38, Sum.Op.ADD, method)

    /** The six examples on the design canvas, word for word. */
    @Test fun matchTheDesign() {
        assertEquals(
            listOf(
                "इकाई में ऊपर 3 है और नीचे 7। क्या 3 में से 7 निकल सकता है?",
                "3 में से 7 नहीं निकलता, तो दहाई से एक बंडल खोलो। अब इकाई में कितनी तीलियाँ हैं?",
                "अब इकाई में 13 हैं। 13 − 7 करो, फिर दहाई में 4 − 1 करो।",
            ),
            minus(53, 17, Method.SMALLER_FROM_LARGER),
        )
        assertEquals(
            listOf(
                "इकाई में तुमने 10 उधार लिया, बहुत बढ़िया। अब दहाई देखो: जिससे उधार लिया, उसका क्या हुआ?",
                "5 दहाइयों में से एक बंडल खोलकर इकाई को दिया। अब दहाई में कितने बंडल बचे?",
                "दहाई में 5 नहीं, 4 बचे। अब 4 − 1 तुम करो।",
            ),
            minus(53, 17, Method.BORROW_NO_REDUCE),
        )
        assertEquals(
            listOf(
                "दहाई में 0 था, इसलिए तुमने सैकड़े से उधार लिया। सैकड़े के 4 का क्या हुआ?",
                "सैकड़े का एक बड़ा बंडल खोलो, उसमें 10 दहाई हैं। एक दहाई इकाई को दो। अब सैकड़े में कितने बचे?",
                "सैकड़े में 4 नहीं, 3 बचे। अब 3 − 1 तुम करो।",
            ),
            minus(403, 127, Method.BORROW_ACROSS_ZERO),
        )
        assertEquals(
            listOf(
                "इकाई में ऊपर 0 है। क्या 0 में से 4 निकल सकता है?",
                "0 में से 4 नहीं निकलता। दहाई से एक बंडल खोलो, अब इकाई में 10 तीलियाँ हैं। उनमें से 4 हटाओ।",
                "इकाई में 10 − 4 करो। दहाई में अब 6 नहीं, 5 बचे, तो 5 − 2 करो।",
            ),
            minus(60, 24, Method.ZERO_MINUS_N),
        )
        assertEquals(
            listOf(
                "इकाई में 7 + 8 = 15 हुआ। 15 में एक दहाई भी है। वह कहाँ गई?",
                "15 तीलियों में से 10 का एक बंडल बनाओ और उसे दहाई में रखो।",
                "इकाई में 5 सही है। दहाई में 4 + 3 के साथ हासिल का 1 भी जोड़ो।",
            ),
            plus(Method.FORGOT_CARRY),
        )
        assertEquals(
            listOf(
                "इकाई के खाने में एक ही अंक आता है। 15 में से कौन-सा अंक यहाँ लिखोगे?",
                "15 मतलब 1 दहाई और 5 इकाई। 5 को इकाई में लिखो और 10 का बंडल दहाई में भेजो।",
                "इकाई में 5 लिखो। अब दहाई में 4 + 3 + 1 तुम जोड़ो।",
            ),
            plus(Method.WHOLE_COLUMN),
        )
    }

    /** Every mistake on every sum up to 999: three hints, or none because one would state the answer. */
    @Test fun everyMistakeOnEverySum() {
        var spoken = 0
        var quiet = 0
        val examples = mutableListOf<String>()
        for (top in 0..999) for (bottom in 0..999) for (op in Sum.Op.entries) {
            val sum = Sum(top, bottom, op)
            val right = Method.RIGHT.answer(sum) ?: continue
            for (method in Method.entries) {
                val wrong = method.answer(sum) ?: continue
                val hints = hints(sum, method)
                if (wrong == right) {
                    assertEquals("$sum $method", 0, hints.size)
                } else if (hints.isEmpty()) {
                    quiet++
                    if (top < 100 && examples.size < 8) examples += "$sum $method"
                } else {
                    assertEquals("$sum $method", 3, hints.size)
                    spoken++
                }
            }
        }
        println("hints spoken $spoken, quiet $quiet, e.g. $examples")
    }
}
