package io.github.syedmsidsm.kaagaz.mistakes

/** One hint, worded the same way in both languages. Hindi is what gets spoken. */
data class Hint(val hindi: String, val english: String)

/**
 * The three hints for [method] on [sum], gentlest first: a question about the step, then bundles
 * and loose sticks, then part of the step with the last bit left to the child.
 *
 * Empty when [method] does not go wrong on [sum], and when a hint would state the answer: then the
 * app stays quiet. Wording follows the design canvas; a native speaker has not read it yet.
 */
fun hints(sum: Sum, method: Method): List<Hint> {
    val right = Method.RIGHT.answer(sum) ?: return emptyList()
    val wrong = method.answer(sum) ?: return emptyList()
    if (wrong == right) return emptyList()
    val hints = if (sum.op == Sum.Op.ADD) addHints(sum, method) else subtractHints(sum, method)
    // Up to 10 an answer can't be told apart from a digit of the sum or a bundle of 10.
    val answer = Regex("(?<!\\d)$right(?!\\d)")
    val gives = right > 10 && hints.any { answer.containsMatchIn(it.hindi) || answer.containsMatchIn(it.english) }
    return if (gives) emptyList() else hints
}

// Hindi column names as they stand before में, से and का.
private val HI = listOf("इकाई", "दहाई", "सैकड़े")
private val EN = listOf("ones", "tens", "hundreds")

/**
 * The column (0 = ones) [method] first trips on: where the carry or borrow that goes wrong starts.
 * Null when it does not go wrong on [sum].
 */
fun troubleColumn(sum: Sum, method: Method): Int? {
    val right = Method.RIGHT.answer(sum) ?: return null
    if ((method.answer(sum) ?: return null) == right) return null
    if (sum.op == Sum.Op.ADD) return (0..1).first { digit(sum.top, it) + digit(sum.bottom, it) >= 10 }
    return topRowAt(sum, method).second
}

/** Works the columns correctly until the one [method] trips on: the top row as it then reads, and that column. */
private fun topRowAt(sum: Sum, method: Method): Pair<IntArray, Int> {
    val t = IntArray(3) { digit(sum.top, it) }
    var i = 0
    while (true) {
        val b = digit(sum.bottom, i)
        if (if (method == Method.ZERO_MINUS_N) t[i] == 0 && b > 0 else t[i] < b) return t to i
        if (t[i] < b) {
            var j = i + 1
            while (t[j] == 0) t[j++] = 9
            t[j]--
        }
        i++
    }
}

private fun addHints(sum: Sum, method: Method): List<Hint> {
    // The first column that reaches 10: no carry has come into it.
    val i = troubleColumn(sum, method)!!
    val a = digit(sum.top, i)
    val b = digit(sum.bottom, i)
    val total = a + b
    val kept = total % 10
    val next = "${digit(sum.top, i + 1)} + ${digit(sum.bottom, i + 1)}"
    val ones = i == 0
    val bigger = if (ones) "एक दहाई" else "एक सैकड़ा"
    val biggerEn = if (ones) "a ten" else "a hundred"

    return if (method == Method.FORGOT_CARRY) listOf(
        Hint(
            "${HI[i]} में $a + $b = $total हुआ। $total में $bigger भी है। वह कहाँ ${if (ones) "गई" else "गया"}?",
            "In the ${EN[i]}, $a + $b = $total. There is $biggerEn inside $total too. Where did it go?",
        ),
        if (ones) Hint(
            "$total तीलियों में से 10 का एक बंडल बनाओ और उसे दहाई में रखो।",
            "Make a bundle of 10 from the $total sticks and put it with the tens.",
        ) else Hint(
            "$total दहाइयों में से 10 का एक बड़ा बंडल बनाओ और उसे सैकड़े में रखो।",
            "Make one big bundle out of 10 of the $total tens and put it with the hundreds.",
        ),
        Hint(
            "${HI[i]} में $kept सही है। ${HI[i + 1]} में $next के साथ हासिल का 1 भी जोड़ो।",
            "The $kept in the ${EN[i]} is right. In the ${EN[i + 1]}, add the carried 1 to $next.",
        ),
    ) else listOf(
        Hint(
            "${HI[i]} के खाने में एक ही अंक आता है। $total में से कौन-सा अंक यहाँ लिखोगे?",
            "Only one digit fits in the ${EN[i]} place. Which digit of $total goes there?",
        ),
        if (ones) Hint(
            "$total मतलब 1 दहाई और $kept इकाई। $kept को इकाई में लिखो और 10 का बंडल दहाई में भेजो।",
            "$total means 1 ten and $kept ones. Write the $kept in the ones and send the bundle of 10 to the tens.",
        ) else Hint(
            "$total दहाई मतलब 1 सैकड़ा और $kept दहाई। $kept को दहाई में लिखो और बड़ा बंडल सैकड़े में भेजो।",
            "$total tens means 1 hundred and $kept tens. Write the $kept in the tens and send the big bundle to the hundreds.",
        ),
        Hint(
            "${HI[i]} में $kept लिखो। अब ${HI[i + 1]} में $next + 1 तुम जोड़ो।",
            "Write $kept in the ${EN[i]}. Now you add $next + 1 in the ${EN[i + 1]}.",
        ),
    )
}

private fun subtractHints(sum: Sum, method: Method): List<Hint> {
    val (t, i) = topRowAt(sum, method)
    // Borrowing across a 0 goes wrong only when the ones borrow and the tens have nothing to give.
    val top = t[i]
    val bottom = digit(sum.bottom, i)
    val n = t[i + 1] // what the next column has to lend
    val h = t[2]
    val nBottom = digit(sum.bottom, i + 1)
    val more = top + 10
    val col = HI[i]
    val colEn = EN[i]
    val next = HI[i + 1]
    val nextEn = EN[i + 1]
    // The next column is offered as the last bit only when it needs no borrowing of its own.
    val finishes = n > 1 && n - 1 >= nBottom // never ask a child to work 0 − 0

    val openHundred = Hint(
        "सैकड़े का एक बड़ा बंडल खोलो, उसमें 10 दहाई हैं। एक दहाई इकाई को दो। अब सैकड़े में कितने बचे?",
        "Open one big hundreds bundle: it holds 10 tens. Give one ten to the ones. How many hundreds are left?",
    )

    return when (method) {
        Method.SMALLER_FROM_LARGER -> listOf(
            Hint(
                "$col में ऊपर $top है और नीचे $bottom। क्या $top में से $bottom निकल सकता है?",
                "In the $colEn, $top is on top and $bottom below. Can you take $bottom away from $top?",
            ),
            if (n > 0) Hint(
                "$top में से $bottom नहीं निकलता, तो $next से एक बंडल खोलो। अब $col में ${if (i == 0) "कितनी तीलियाँ" else "कितने बंडल"} हैं?",
                "You can't take $bottom from $top, so open one bundle from the $nextEn. How many ${if (i == 0) "sticks" else "bundles"} are in the $colEn now?",
            ) else Hint(
                "दहाई में 0 है, तो पहले सैकड़े का एक बड़ा बंडल खोलो। फिर एक दहाई इकाई को दो। अब इकाई में कितनी तीलियाँ हैं?",
                "The tens have 0, so first open one big hundreds bundle. Then give one ten to the ones. How many sticks are in the ones now?",
            ),
            if (n == 0) Hint(
                "अब इकाई में $more हैं। $more − $bottom करो। याद रखो, सैकड़े में ${h - 1} बचे और दहाई में 9।",
                "The ones have $more now. Do $more − $bottom. Remember, the hundreds have ${h - 1} left and the tens have 9.",
            ) else if (finishes) Hint(
                "अब $col में $more हैं। $more − $bottom करो, फिर $next में ${n - 1} − $nBottom करो।",
                "The $colEn have $more now. Do $more − $bottom, then ${n - 1} − $nBottom in the $nextEn.",
            ) else Hint(
                "अब $col में $more हैं। $more − $bottom करो। याद रखो, $next में ${n - 1} बचे।",
                "The $colEn have $more now. Do $more − $bottom. Remember, the $nextEn have ${n - 1} left.",
            ),
        )

        Method.BORROW_NO_REDUCE -> if (n == 0) listOf(
            Hint(
                "इकाई में तुमने 10 उधार लिया, बहुत बढ़िया। दहाई में तो 0 था, फिर वह 10 कहाँ से आया?",
                "You borrowed 10 in the ones, very good. But the tens had 0, so where did that 10 come from?",
            ),
            openHundred,
            Hint(
                "सैकड़े में $h नहीं, ${h - 1} बचे, और दहाई में 9। अब आगे तुम करो।",
                "The hundreds have ${h - 1} left, not $h, and the tens have 9. Now you carry on.",
            ),
        ) else listOf(
            Hint(
                "$col में तुमने 10 उधार लिया, बहुत बढ़िया। अब $next देखो: जिससे उधार लिया, उसका क्या हुआ?",
                "You borrowed 10 in the $colEn, very good. Now look at the $nextEn: what happened to the digit you borrowed from?",
            ),
            if (i == 0) Hint(
                "$n ${if (n == 1) "दहाई" else "दहाइयों"} में से एक बंडल खोलकर इकाई को दिया। अब दहाई में कितने बंडल बचे?",
                "One of the $n tens bundles was opened and given to the ones. How many bundles are left in the tens?",
            ) else Hint(
                "$n ${if (n == 1) "सैकड़े" else "सैकड़ों"} में से एक बड़ा बंडल खोलकर दहाई को दिया। अब सैकड़े में कितने बंडल बचे?",
                "One of the $n hundreds bundles was opened and given to the tens. How many bundles are left in the hundreds?",
            ),
            Hint(
                "$next में $n नहीं, ${n - 1} बचे। अब ${if (finishes) "${n - 1} − $nBottom" else "आगे"} तुम करो।",
                "The $nextEn have ${n - 1} left, not $n. Now you ${if (finishes) "do ${n - 1} − $nBottom" else "carry on"}.",
            ),
        )

        Method.BORROW_ACROSS_ZERO -> listOf(
            Hint(
                "दहाई में 0 था, इसलिए तुमने सैकड़े से उधार लिया। सैकड़े के $h का क्या हुआ?",
                "The tens had 0, so you borrowed from the hundreds. What happened to the $h in the hundreds?",
            ),
            openHundred,
            Hint(
                "सैकड़े में $h नहीं, ${h - 1} बचे। अब ${h - 1} − ${digit(sum.bottom, 2)} तुम करो।",
                "The hundreds have ${h - 1} left, not $h. Now you do ${h - 1} − ${digit(sum.bottom, 2)}.",
            ),
        )

        else -> listOf( // ZERO_MINUS_N
            Hint(
                "$col में ऊपर 0 है। क्या 0 में से $bottom निकल सकता है?",
                "In the $colEn, the top digit is 0. Can you take $bottom away from 0?",
            ),
            if (n > 0) Hint(
                "0 में से $bottom नहीं निकलता। $next से एक बंडल खोलो, अब $col में 10 ${if (i == 0) "तीलियाँ" else "बंडल"} हैं। उनमें से $bottom हटाओ।",
                "You can't take $bottom from 0. Open one bundle from the $nextEn: now the $colEn have 10 ${if (i == 0) "sticks" else "bundles"}. Take $bottom of them away.",
            ) else Hint(
                "दहाई में भी 0 है। सैकड़े का एक बड़ा बंडल खोलो, फिर एक दहाई इकाई को दो। अब 10 तीलियों में से $bottom हटाओ।",
                "The tens have 0 too. Open one big hundreds bundle, then give one ten to the ones. Now take $bottom away from the 10 sticks.",
            ),
            if (n == 0) Hint(
                "इकाई में 10 − $bottom करो। सैकड़े में अब ${h - 1} बचे और दहाई में 9।",
                "In the ones, do 10 − $bottom. The hundreds have ${h - 1} left now and the tens have 9.",
            ) else if (finishes) Hint(
                "$col में 10 − $bottom करो। $next में अब $n नहीं, ${n - 1} बचे, तो ${n - 1} − $nBottom करो।",
                "In the $colEn, do 10 − $bottom. The $nextEn have ${n - 1} now, not $n, so do ${n - 1} − $nBottom.",
            ) else Hint(
                "$col में 10 − $bottom करो। $next में अब $n नहीं, ${n - 1} बचे।",
                "In the $colEn, do 10 − $bottom. The $nextEn have ${n - 1} now, not $n.",
            ),
        )
    }
}
