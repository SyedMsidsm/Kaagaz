package io.github.syedmsidsm.kaagaz

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.syedmsidsm.kaagaz.mistakes.Sum

// The design's colours: a notebook, a blue pen and a red pen.
val Paper = Color(0xFFFAF6EC)
val Ink = Color(0xFF1C2230)
val Muted = Color(0xFF586172)
val Blue = Color(0xFF1F56B8)
val BlueWash = Color(0xFFE7EEF9)
val Red = Color(0xFFC0362C)
val Green = Color(0xFF2B7A4B)
val CardEdge = Color(0xFFE6DFCF)
val FieldEdge = Color(0xFFC9CFDA)
val Rule = Color(0xFFD9E3F0)
val Margin = Color(0xFFEBC2BD)
val Highlight = Color(0xFFFFF4D2)
val HighlightEdge = Color(0xFFEBCB6E)
val HighlightInk = Color(0xFF6B4600)

/** Only for what the child wrote, so it reads as handwriting. */
val Kalam = FontFamily(Font(R.font.kalam_regular), Font(R.font.kalam_bold, FontWeight.Bold))

/** Headings, the name and the main buttons. One variable file, set to the two weights the design uses. */
@OptIn(ExperimentalTextApi::class)
val Baloo = FontFamily(
    listOf(FontWeight.SemiBold, FontWeight.Bold).map {
        Font(R.font.baloo2, it, variationSettings = FontVariation.Settings(FontVariation.weight(it.weight)))
    },
)

@Composable
fun KaagazTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Blue, onPrimary = Color.White, background = Paper, onBackground = Ink,
            surface = Color.White, onSurface = Ink, onSurfaceVariant = Muted, outline = FieldEdge, error = Red,
        ),
        content = content,
    )
}

/** A card of the page: white, or tinted for the hint. */
@Composable
fun Sheet(
    modifier: Modifier = Modifier,
    fill: Color = Color.White,
    edge: Color = CardEdge,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier.fillMaxWidth().clip(shape).background(fill).border(1.dp, edge, shape).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
fun Heading(text: String, size: Int = 22, weight: FontWeight = FontWeight.SemiBold) = Text(
    text,
    Modifier.semantics { heading() },
    fontSize = size.sp, lineHeight = (size * 1.3).sp, fontFamily = Baloo, fontWeight = weight,
)

@Composable
fun Note(text: String, color: Color = Muted, size: Int = 14) =
    Text(text, color = color, fontSize = size.sp, lineHeight = (size * 1.5).sp)

/** Hindi needs tall lines, or the marks above and below the letters collide. */
@Composable
fun Hindi(text: String, size: Int = 20) = Text(
    text,
    fontSize = size.sp,
    fontWeight = FontWeight.Medium,
    style = LocalTextStyle.current.copy(
        lineHeight = 1.65.em,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    ),
)

@Composable
fun BigButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) =
    Button(onClick, modifier.fillMaxWidth().heightIn(min = 52.dp), enabled) {
        Text(text, fontSize = 19.sp, fontFamily = Baloo, fontWeight = FontWeight.SemiBold)
    }

@Composable
fun QuietButton(text: String, modifier: Modifier = Modifier, fill: Color = Color.White, onClick: () -> Unit) =
    Button(
        onClick,
        modifier.heightIn(min = 48.dp),
        colors = ButtonDefaults.buttonColors(containerColor = fill, contentColor = Blue),
        border = BorderStroke(1.dp, FieldEdge),
    ) {
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
    }

/** A pill that can be tapped, for the examples. */
@Composable
fun Chip(text: String, onClick: () -> Unit) {
    Box(
        Modifier.height(44.dp).clip(CircleShape).background(Color.White).border(1.dp, FieldEdge, CircleShape)
            .clickable(onClick = onClick).padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontFamily = Kalam, fontSize = 19.sp)
    }
}

/**
 * The child's sum on ruled paper, digits in their columns. [answer] null leaves the answer row empty.
 * [mark] gets the red pen: one circle per screen, drawn in over 300 ms.
 */
@Composable
fun Notebook(sum: Sum, answer: Int?, modifier: Modifier = Modifier, mark: Mark? = null, small: Boolean = false) {
    val digit = if (small) 17.dp else 30.dp
    val size = if (small) 30.sp else 44.sp
    val line = if (small) 36.dp else 52.dp
    val places = maxOf(sum.top, sum.bottom, answer ?: 0).toString().length
    val ring = remember(sum, answer, mark) { Animatable(0f) }
    LaunchedEffect(sum, answer, mark) { ring.animateTo(1f, tween(300)) }

    @Composable
    fun row(text: String, color: Color, circled: IntRange? = null, sign: String? = null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(sign.orEmpty(), Modifier.width(digit), color = color, fontFamily = Kalam, fontSize = size)
            val cells = text.padStart(places)
            // Columns are counted from the right; a ring over two digits is drawn as one.
            var x = 0
            while (x < cells.length) {
                val column = cells.length - 1 - x
                val ringed = circled != null && column == circled.last
                val wide = if (ringed) circled!!.count() else 1
                Box(
                    Modifier.width(digit * wide).height(line).then(
                        if (!ringed) Modifier else Modifier.drawWithContent {
                            drawContent()
                            drawArc(
                                Red, startAngle = -100f, sweepAngle = 380f * ring.value, useCenter = false,
                                topLeft = Offset(-4f, 2f), size = Size(this.size.width + 8f, this.size.height - 4f),
                                style = Stroke(3.5.dp.toPx(), cap = StrokeCap.Round),
                            )
                        },
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    Row {
                        cells.substring(x, x + wide).forEach {
                            Text(it.toString(), Modifier.width(digit), color = color, fontFamily = Kalam, fontSize = size, textAlign = TextAlign.Center)
                        }
                    }
                }
                x += wide
            }
        }
    }

    val description = "${sum}, " + (answer?.let { "the child wrote $it" } ?: "no answer yet") +
        (mark?.let { ". ${it.note}" }.orEmpty())
    Box(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White)
            .border(1.dp, CardEdge, RoundedCornerShape(16.dp))
            .drawBehind {
                val gap = 40.dp.toPx()
                var y = gap
                while (y < this.size.height) {
                    drawLine(Rule, Offset(0f, y), Offset(this.size.width, y), 1.dp.toPx())
                    y += gap
                }
                if (!small) drawLine(Margin, Offset(44.dp.toPx(), 0f), Offset(44.dp.toPx(), this.size.height), 1.dp.toPx())
            }
            .padding(vertical = if (small) 8.dp else 16.dp)
            .semantics(mergeDescendants = true) { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        fun circled(top: Boolean) = mark?.takeIf { it.onTop == top }?.let { it.column until it.column + it.width }
        Column(horizontalAlignment = Alignment.End) {
            row(sum.top.toString(), Blue, circled(true))
            row(sum.bottom.toString(), Blue, sign = sum.op.symbol)
            Box(Modifier.width(digit * (places + 1)).height(3.dp).background(Ink))
            if (answer != null) row(answer.toString(), Ink, circled(false)) else Box(Modifier.height(line))
        }
        if (mark != null) {
            Text(
                mark.note,
                Modifier.align(Alignment.CenterEnd).width(92.dp).padding(end = 8.dp),
                color = Red, fontFamily = Kalam, fontSize = 17.sp, lineHeight = 21.sp,
            )
        }
    }
}

/** A dot for each hint level, filled up to [level]. */
@Composable
fun Dots(level: Int) = Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
    repeat(3) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(if (it < level) Color(0xFF8A5A00) else Color(0xFFE4C77F)))
    }
}
