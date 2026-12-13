package io.github.syedmsidsm.kaagaz

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.syedmsidsm.kaagaz.mistakes.Method
import io.github.syedmsidsm.kaagaz.mistakes.Sum

/** Every method worked on the sum, so an adult can see why Kaagaz said what it said. */
@Composable
fun XrayScreen(verdict: Verdict, onClose: () -> Unit) {
    val (sum, answer) = verdict.attempt
    val right = Method.RIGHT.answer(sum)
    Page("How Kaagaz decided", onBack = onClose) {
        Note("Kaagaz works $sum seven ways: the right way and six known mistakes. The ways that give the child's $answer are the suspects.", Ink, 15)

        val shape = RoundedCornerShape(16.dp)
        Column(Modifier.fillMaxWidth().clip(shape).background(Color.White).border(1.dp, CardEdge, shape)) {
            Method.entries.forEach { method ->
                val gives = method.answer(sum)
                val match = method != Method.RIGHT && gives == answer && gives != right
                val why = when {
                    match -> "Matches the child's answer"
                    gives == null -> if (method.addsOnly) "Adding only" else "Taking away only"
                    method != Method.RIGHT && gives == right -> "Same as right on this sum"
                    else -> null
                }
                val color = when {
                    match -> Color(0xFF9E2A22)
                    gives == null -> Muted
                    else -> Ink
                }
                Row(
                    Modifier.fillMaxWidth().background(if (match) Color(0xFFFCEBE8) else Color.Transparent)
                        .padding(horizontal = 16.dp, vertical = 10.dp).semantics(mergeDescendants = true) {},
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text((if (match) "● " else "") + method.title, color = color, fontSize = 15.sp, fontWeight = if (match) FontWeight.SemiBold else FontWeight.Normal)
                        if (why != null) Text(why, color = if (match) color else Muted, fontSize = 13.sp)
                    }
                    Text(gives?.toString() ?: "n/a", color = color, fontFamily = Kalam, fontSize = 21.sp)
                }
            }
        }

        Sheet {
            Heading("Checks before Kaagaz speaks", 15)
            Note(
                when (verdict) {
                    is Verdict.Found -> "✓ Exactly one mistake is left, so a hint is safe to give"
                    is Verdict.Unsure -> "? More than one mistake fits, so no hint yet"
                    is Verdict.Right -> "✓ The answer is right, so there is no mistake to name"
                    is Verdict.Quiet -> "◌ No hint: Kaagaz can't tell why the answer is wrong"
                },
                Ink,
            )
            if (verdict is Verdict.Found) Note("✓ No hint states the answer to ${verdict.hintOn.sum}", Ink)
            Note("Reading the handwriting: typed, or read by one digit model and checked by you. A second reader comes later.")
        }
    }
}
