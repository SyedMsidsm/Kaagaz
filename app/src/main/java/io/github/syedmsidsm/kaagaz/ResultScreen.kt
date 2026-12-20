package io.github.syedmsidsm.kaagaz

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.syedmsidsm.kaagaz.mistakes.Method
import io.github.syedmsidsm.kaagaz.mistakes.Sum
import io.github.syedmsidsm.kaagaz.mistakes.hints

@Composable
fun ResultScreen(verdict: Verdict, state: KaagazViewModel) {
    val (sum, answer) = verdict.attempt
    Page("$sum = $answer", onBack = state::back) {
        when (verdict) {
            is Verdict.Right -> RightAnswer(verdict.attempt, state)
            is Verdict.Quiet -> StayingQuiet(verdict.attempt)
            is Verdict.Unsure -> NotSureYet(verdict, state::askNext)
            is Verdict.Found -> Found(verdict, state)
        }
        state.stuckOn?.takeIf { verdict !is Verdict.Right }?.let { method ->
            Sheet(edge = Blue) {
                Kind("▶ Watch and learn", Blue)
                Heading("Still stuck after three hints? See a short lesson, then try a new sum.", 17)
                BigButton("देखो और सीखो · Watch the lesson") { state.lesson = method }
            }
        }
        QuietButton("How Kaagaz decided · X-ray", Modifier.fillMaxWidth()) { state.xray = true }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuietButton("Change the sum", Modifier.weight(1f), onClick = state::back)
            QuietButton("Try another", Modifier.weight(1f), BlueWash, state::tryAnother)
        }
    }
}

@Composable
private fun Kind(text: String, color: Color) = Text(text, color = color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)

@Composable
private fun RightAnswer(attempt: Attempt, state: KaagazViewModel) {
    val (sum, answer) = attempt
    Notebook(sum, answer)
    Sheet(edge = Color(0xFFBFDCC9)) {
        Kind("✓ Right", Green)
        Heading("$answer is correct. Every step checks out.")
        val top = digitAt(sum.top, 1)
        val borrowed = sum.op == Sum.Op.SUBTRACT && digitAt(sum.top, 0) < digitAt(sum.bottom, 0) && top > 0
        val praise = "बहुत बढ़िया!" + if (borrowed) " तुमने उधार लेकर $top को ${top - 1} बनाया।" else ""
        Hindi(praise, 18)
        // The praise is written in Hindi only, so it is read in Hindi whatever voice is picked.
        ListenButton(state.voice, Language.HINDI) { state.voice.speak(praise, Language.HINDI) }
    }
}

@Composable
private fun StayingQuiet(attempt: Attempt) {
    Notebook(attempt.sum, attempt.answer)
    Sheet(edge = Color(0xFFD5D9E1)) {
        Kind("◌ Staying quiet", Color(0xFF4A5263))
        Heading("${attempt.answer} isn't right, but Kaagaz isn't sure why")
        Note("It gives a hint only when a known mistake explains the answer. A wrong hint would teach the child the wrong thing, so here a teacher or parent takes over.")
    }
}

@Composable
private fun NotSureYet(verdict: Verdict.Unsure, onAsk: () -> Unit) {
    val (sum, answer) = verdict.attempt
    Notebook(sum, answer)
    Kind("? Not sure yet", Blue)
    val count = if (verdict.suspects.size == 2) "Two different mistakes both" else "Several mistakes all"
    Heading("$count give $answer", 23)
    Sheet {
        verdict.suspects.forEachIndexed { i, method ->
            Text("${'A' + i}.  ${method.title}", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }
    Note("Kaagaz gives a hint only when one mistake fits, so it asks for one more sum first.")
    Sheet(edge = Blue) {
        Kind("Next sum for the child", Blue)
        Text(verdict.next.toString(), color = Blue, fontFamily = Kalam, fontSize = 40.sp)
        verdict.suspects.forEachIndexed { i, method ->
            Note("If the child writes ${method.answer(verdict.next)}, it points to ${'A' + i}.", Ink)
        }
        BigButton("Give the child ${verdict.next}", onClick = onAsk)
    }
}

@Composable
private fun Found(verdict: Verdict.Found, state: KaagazViewModel) {
    val level = state.hintLevel
    val (sum, answer) = verdict.hintOn
    val explanation = explain(sum, verdict.method)
    val rightThisTime = verdict.hintOn != verdict.attempt
    val first = verdict.first

    if (rightThisTime) {
        Sheet(edge = Color(0xFFBFDCC9)) {
            Kind("✓ ${verdict.attempt.sum} = ${verdict.attempt.answer} is right", Green)
            Hindi("बहुत बढ़िया!", 18)
            Note("So the $answer on $sum came from one rule. Here is the hint for that sum.")
        }
    } else if (first != null) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Notebook(first.sum, first.answer, Modifier.weight(1f), small = true)
            Notebook(sum, answer, Modifier.weight(1f), small = true)
        }
    }

    if (level == 3) Guide(sum, verdict.method)
    else if (first == null || rightThisTime) Notebook(sum, answer, mark = explanation.mark.takeIf { level == 1 })

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Kind(
            if (first != null) "● Now Kaagaz is sure" else "● Mistake found in the ${columnNames[explanation.mark.column]}",
            Red,
        )
        Heading(explanation.headline, 22)
        if (level == 1) Note(explanation.detail)
    }

    val hint = hints(sum, verdict.method)[level - 1]
    // A child who has just got one right hears that first.
    val praised = rightThisTime && level == 1
    val language = state.language
    val words = when (language) {
        Language.HINDI -> (if (praised) "बहुत बढ़िया! " else "") + hint.hindi
        Language.ENGLISH -> (if (praised) "Very good! " else "") + hint.english
    }
    // Each new hint is read out once by itself.
    val voice = state.voice
    val key = "$sum ${verdict.method} $level"
    LaunchedEffect(key, voice.ready) {
        if (voice.ready && state.spokenHint != key) {
            state.spokenHint = key
            voice.speak(words, language)
        }
    }
    DisposableEffect(key) { onDispose { voice.stop() } }
    Sheet(fill = Highlight, edge = HighlightEdge) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Hint $level of 3" + if (level == 3) ", the last one" else "",
                Modifier.weight(1f), color = HighlightInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            )
            Dots(level)
        }
        if (level == 2) Sticks(sum, verdict.method)
        Hindi(hint.hindi)
        Note(hint.english, Color(0xFF4A4F5C))
        LanguageSwitch(language) { picked ->
            state.language = picked
            voice.stop()
        }
        ListenButton(voice, language) { voice.speak(words, language) }
    }

    if (level < 3) {
        QuietButton("Still stuck? Show hint ${level + 1}", Modifier.fillMaxWidth()) { state.hintLevel++ }
        Note("Kaagaz never says the answer.", size = 12)
    } else {
        Sheet {
            Note("That was the last hint. Kaagaz never writes the answer, so now the child fixes it on paper.", Ink)
            var again by rememberSaveable { mutableStateOf("") }
            NumberField("The child's new answer", again, { again = it }, Modifier.fillMaxWidth(), digits = 6)
            BigButton("Check again", enabled = again.isNotEmpty()) { state.recheck(sum, again.toInt()) }
        }
    }
}

@Composable
private fun LanguageSwitch(chosen: Language, onChoose: (Language) -> Unit) {
    val shape = CircleShape
    Row(Modifier.height(48.dp).clip(shape).border(1.dp, Color(0xFFD8B85E), shape).semantics { contentDescription = "Voice language" }) {
        Language.entries.forEach { language ->
            val on = language == chosen
            Box(
                Modifier.width(96.dp).height(48.dp).background(if (on) HighlightInk else Color.Transparent)
                    .clickable(role = Role.RadioButton) { onChoose(language) }.semantics { selected = on },
                contentAlignment = Alignment.Center,
            ) { Text(language.hindiName, fontSize = 14.sp, color = if (on) Color.White else HighlightInk) }
        }
    }
}

/** Listen, Stop while speaking, or why the phone cannot speak. */
@Composable
fun ListenButton(voice: Voice, language: Language, onListen: () -> Unit) {
    val missing = voice.ready && !voice.has(language)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = { if (voice.speaking) voice.stop() else onListen() },
            modifier = Modifier.heightIn(min = 48.dp),
            enabled = voice.ready && !missing,
            colors = ButtonDefaults.buttonColors(containerColor = if (voice.speaking) Ink else Blue),
        ) {
            Text(
                when {
                    missing -> "No ${language.englishName} voice"
                    voice.speaking -> "■  रोकें · Stop"
                    else -> "🔊  सुनें · Listen"
                },
                fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
            )
        }
        if (voice.speaking) Note("Speaking in ${language.englishName}…", Color(0xFF4A3200), 13)
    }
    if (missing) {
        val other = if (language == Language.HINDI) "switch the voice to English" else "switch the voice to Hindi"
        Note(
            "This phone has no ${language.englishName} voice, so the hint shows as text. Add one in Settings › Text-to-speech, or $other.",
            Color(0xFF4A3200), 13,
        )
    }
}

/** Hint 3's picture: the child's sum with Kaagaz's grey working for the borrow already done. */
@Composable
private fun Guide(sum: Sum, method: Method) {
    val column = explain(sum, method).mark.column
    val from = digitAt(sum.top, column)
    // Only the plain borrow is drawn: a digit lends one to its neighbour. Other cases are told in words.
    val lends = sum.op == Sum.Op.SUBTRACT && (method == Method.BORROW_NO_REDUCE || method == Method.BORROW_ACROSS_ZERO) && from > 0
    val mark = if (lends) Mark(true, column, "$from − 1 = ${from - 1}") else null
    Notebook(sum, answer = null, mark = mark)
}

/**
 * Bundles of ten and loose sticks, as in Teaching at the Right Level: tens on the left, ones on the
 * right. Drawn only when the trouble is between the ones and the tens.
 */
@Composable
fun Sticks(sum: Sum, method: Method) {
    val adds = sum.op == Sum.Op.ADD
    val ones = digitAt(sum.top, 0)
    val bottom = digitAt(sum.bottom, 0)
    val tens = digitAt(sum.top, 1)
    val total = ones + bottom
    if (adds && total < 10) return
    if (!adds && (tens == 0 || (method != Method.ZERO_MINUS_N && ones >= bottom) || (method == Method.ZERO_MINUS_N && ones != 0))) return

    val caption = if (adds) "10 of the $total sticks make one bundle for the tens" else "Open one bundle: 10 sticks move to the ones"
    Column(
        Modifier.fillMaxWidth().background(Color.White).padding(12.dp).semantics(mergeDescendants = true) { contentDescription = caption },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row {
            Text("दहाई · tens", Modifier.weight(1f), color = Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text("इकाई · ones", Modifier.weight(1f), color = Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        Canvas(Modifier.fillMaxWidth().height(64.dp)) {
            val half = size.width / 2
            val wood = Color(0xFFA86B1F)
            fun stick(x: Float, color: Color) = drawLine(color, Offset(x, 2.dp.toPx()), Offset(x, size.height - 2.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)

            // Tens: the bundles that stay (borrowing), or the one that was just tied (carrying).
            val bundles = if (adds) 1 else tens - 1
            val slot = minOf(30.dp.toPx(), half / (bundles + 1.5f))
            val width = slot * 0.75f
            repeat(bundles) { n ->
                val x = n * slot
                repeat(8) { stick(x + width * it / 7, wood) }
                drawRect(Ink, Offset(x, size.height / 2), Size(width, 7.dp.toPx()))
            }
            if (!adds) {
                drawRoundRect(
                    Color(0xFF9AA3B2), Offset(bundles * slot, 0f), Size(width, size.height), CornerRadius(6.dp.toPx()),
                    style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))),
                )
            }

            // Ones: loose sticks; the ten that moved over are in blue.
            val loose = if (adds) total - 10 else ones
            val moved = if (adds) 0 else 10
            val step = minOf(9.dp.toPx(), (half - 16.dp.toPx()) / (loose + moved + 1))
            repeat(loose) { stick(half + 12.dp.toPx() + it * step, wood) }
            repeat(moved) { stick(half + 12.dp.toPx() + (loose + 1 + it) * step, Blue) }
            drawLine(CardEdge, Offset(half, 0f), Offset(half, size.height), 2.dp.toPx())
        }
        Note(caption, size = 12)
    }
}
