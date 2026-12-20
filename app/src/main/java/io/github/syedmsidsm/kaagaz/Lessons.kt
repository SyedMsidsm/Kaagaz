package io.github.syedmsidsm.kaagaz

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import io.github.syedmsidsm.kaagaz.mistakes.Method
import io.github.syedmsidsm.kaagaz.mistakes.Sum

/** A worked example on a sum of its own, so it never shows the answer to the child's sum. */
private class Lesson(val title: String, val example: Sum, val steps: List<Pair<String, String>>)

private fun lessonFor(method: Method): Lesson = when (method) {
    Method.SMALLER_FROM_LARGER -> Lesson(
        "छोटे में से बड़ा नहीं घटता · Open a bundle first",
        Sum(42, 17, Sum.Op.SUBTRACT),
        listOf(
            "इकाई में 2 में से 7 नहीं निकलता।" to "In the ones, you can't take 7 from 2.",
            "दहाई से एक बंडल खोलो। इकाई में 12 तीलियाँ हो गईं, दहाई में 3 बंडल बचे।" to "Open one ten. The ones have 12 now, the tens have 3.",
            "12 − 7 = 5, और 3 − 1 = 2। उत्तर 25।" to "12 − 7 = 5 and 3 − 1 = 2. The answer is 25.",
        ),
    )
    Method.BORROW_NO_REDUCE -> Lesson(
        "उधार लिया, तो घटाना याद रखो · Reduce the digit you borrow from",
        Sum(61, 24, Sum.Op.SUBTRACT),
        listOf(
            "इकाई में 1 में से 4 नहीं निकलता, तो दहाई से एक बंडल लो।" to "You can't take 4 from 1, so borrow one ten.",
            "अब दहाई में 6 नहीं, 5 बंडल हैं। 6 को काटकर 5 लिखो।" to "The tens have 5 now, not 6. Cross out 6 and write 5.",
            "11 − 4 = 7, और 5 − 2 = 3। उत्तर 37।" to "11 − 4 = 7 and 5 − 2 = 3. The answer is 37.",
        ),
    )
    Method.BORROW_ACROSS_ZERO -> Lesson(
        "बीच में 0 हो तो · Borrowing across a zero",
        Sum(305, 128, Sum.Op.SUBTRACT),
        listOf(
            "इकाई को उधार चाहिए, पर दहाई में 0 है। पहले सैकड़े से एक लो: 3 बन गया 2, दहाई में 10।" to "The ones need a ten but there are none, so open a hundred first: 3 becomes 2 and the tens have 10.",
            "अब दहाई से एक इकाई को दो: दहाई में 9, इकाई में 15।" to "Now give one ten to the ones: 9 tens and 15 ones.",
            "15 − 8 = 7, 9 − 2 = 7, 2 − 1 = 1। उत्तर 177।" to "15 − 8 = 7, 9 − 2 = 7, 2 − 1 = 1. The answer is 177.",
        ),
    )
    Method.ZERO_MINUS_N -> Lesson(
        "0 में से घटाना · Taking away from zero",
        Sum(50, 26, Sum.Op.SUBTRACT),
        listOf(
            "इकाई में 0 है। 0 में से 6 नहीं निकलता, और उत्तर 6 भी नहीं होता।" to "You can't take 6 from 0, and the answer is not 6.",
            "दहाई से एक बंडल खोलो: इकाई में 10, दहाई में 4।" to "Open one ten: 10 ones and 4 tens.",
            "10 − 6 = 4, और 4 − 2 = 2। उत्तर 24।" to "10 − 6 = 4 and 4 − 2 = 2. The answer is 24.",
        ),
    )
    Method.FORGOT_CARRY -> Lesson(
        "हासिल जोड़ना मत भूलो · Don't forget the carry",
        Sum(36, 28, Sum.Op.ADD),
        listOf(
            "इकाई: 6 + 8 = 14। 4 लिखो।" to "Ones: 6 + 8 = 14. Write 4.",
            "10 तीलियों का बंडल दहाई में जाता है। दहाई के ऊपर छोटा 1 लिखो।" to "The bundle of 10 moves to the tens. Write a small 1 above them.",
            "दहाई: 3 + 2 + 1 = 6। उत्तर 64।" to "Tens: 3 + 2 + 1 = 6. The answer is 64.",
        ),
    )
    Method.WHOLE_COLUMN -> Lesson(
        "एक खाने में एक अंक · One digit in each place",
        Sum(27, 45, Sum.Op.ADD),
        listOf(
            "इकाई: 7 + 5 = 12। इकाई के खाने में सिर्फ़ 2 लिखो।" to "Ones: 7 + 5 = 12. Write only the 2 in the ones place.",
            "12 में जो 10 है, वह एक बंडल बनकर दहाई में जाता है।" to "The 10 inside 12 becomes one bundle in the tens.",
            "दहाई: 2 + 4 + 1 = 7। उत्तर 72।" to "Tens: 2 + 4 + 1 = 7. The answer is 72.",
        ),
    )
    Method.RIGHT -> error("No lesson for a right answer")
}

/**
 * Online videos for a mistake, as title and address, opened in YouTube or DIKSHA. Each one is watched
 * by a person before it goes in this list. The button shows only for a mistake that has one.
 */
private val carrying = listOf(
    "वीडियो 1 · DRS Primary Vidhyakul" to "https://www.youtube.com/watch?v=D95TZn5iD8w",
    "वीडियो 2 · Dilshad Fast Classes" to "https://www.youtube.com/watch?v=LVOZ771GJRw",
)

// Borrowing and zero have none yet: no video found so far crosses out the digit it borrows from.
private val videos = mapOf(Method.FORGOT_CARRY to carrying, Method.WHOLE_COLUMN to carrying)

@Composable
fun LessonScreen(method: Method, state: KaagazViewModel) {
    val lesson = lessonFor(method)
    val context = LocalContext.current
    DisposableEffect(method) { onDispose { state.voice.stop() } }
    Page("Watch and learn", onBack = state::back) {
        Heading(lesson.title, 20)
        Notebook(lesson.example, Method.RIGHT.answer(lesson.example))
        Sticks(lesson.example, method)
        lesson.steps.forEachIndexed { i, (hindi, english) ->
            Sheet {
                Hindi("${i + 1}. $hindi", 18)
                Note(english)
            }
        }
        val words = lesson.steps.joinToString(" ") { it.first }
        ListenButton(state.voice, Language.HINDI) { state.voice.speak(words, Language.HINDI) }
        videos[method].orEmpty().forEach { (title, address) ->
            QuietButton("▶  $title (needs data)", Modifier.fillMaxWidth()) {
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, address.toUri()))
                } catch (_: ActivityNotFoundException) {
                    // Nothing on the phone opens links; the lesson above still works.
                }
            }
        }
        BigButton("फिर कोशिश करो · Try again") { state.tryAgain(method) }
    }
}
