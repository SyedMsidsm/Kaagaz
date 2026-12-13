package io.github.syedmsidsm.kaagaz

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.syedmsidsm.kaagaz.mistakes.Sum

/** A scrolling page under a header with a title and the Offline chip. */
@Composable
fun Page(
    title: String,
    onBack: (() -> Unit)? = null,
    onAbout: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) RoundButton("←", "Back", onBack)
            Box(Modifier.weight(1f).padding(start = if (onBack == null) 12.dp else 4.dp)) {
                Heading(title, if (onBack == null) 26 else 22, if (onBack == null) FontWeight.Bold else FontWeight.SemiBold)
            }
            Box(Modifier.clip(CircleShape).background(BlueWash).padding(horizontal = 12.dp, vertical = 6.dp)) {
                Text("✈ Offline", color = Blue, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
            if (onAbout != null) RoundButton("ⓘ", "About this preview", onAbout)
        }
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content,
        )
    }
}

@Composable
private fun RoundButton(sign: String, label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Text(sign, fontSize = 22.sp, color = Ink) }
}

@Composable
fun NumberField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    digits: Int = 3,
    error: Boolean = false,
    onDone: (() -> Unit)? = null,
) {
    OutlinedTextField(
        value,
        { typed -> onChange(typed.filter { it in '0'..'9' }.take(digits)) },
        modifier,
        label = { Text(label, maxLines = 1) },
        isError = error,
        singleLine = true,
        shape = RoundedCornerShape(10.dp),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = if (onDone == null) ImeAction.Next else ImeAction.Done,
        ),
        keyboardActions = if (onDone == null) KeyboardActions.Default else KeyboardActions(onDone = { onDone() }),
    )
}

// What a child might write, from the design.
private val examples = listOf(
    Triple(53, 17, 46), Triple(53, 17, 44), Triple(60, 24, 44), Triple(403, 127, 376),
    Triple(47, 38, 75), Triple(47, 38, 715), Triple(53, 17, 36),
).map { (top, bottom, answer) ->
    Attempt(Sum(top, bottom, if (top == 47) Sum.Op.ADD else Sum.Op.SUBTRACT), answer)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MainScreen(state: KaagazViewModel) {
    val attempt = state.typed
    val waiting = state.waiting
    Page("Kaagaz  कागज़", onAbout = { state.showWelcome = true }) {
        val shown = attempt?.sum ?: state.typedSum ?: Sum(53, 17, Sum.Op.SUBTRACT)
        Notebook(shown, attempt?.answer)

        BigButton("📷  Read from the notebook") { state.camera = true }
        state.photoNote?.let { Note(it, Blue) }

        Sheet {
            if (waiting != null && state.typedSum == waiting.next) Note("The second sum, to tell the two mistakes apart. What did the child write?", Blue)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                NumberField("Top", state.top, { state.top = it }, Modifier.weight(1f))
                OpSwitch(state.op) { state.op = it }
                NumberField("Bottom", state.bottom, { state.bottom = it }, Modifier.weight(1f), error = state.tooBig)
            }
            if (state.tooBig) {
                Note("${state.bottom} is bigger than ${state.top}. Put the bigger number on top: this preview checks answers of 0 or more.", Red, 13)
            }
            NumberField("The child's answer", state.answer, { state.answer = it }, Modifier.fillMaxWidth(), digits = 6, onDone = state::check)
            BigButton("Check the answer", enabled = attempt != null, onClick = state::check)
        }

        Note("Or try one a child might write")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            examples.forEach { Chip("${it.sum} = ${it.answer}") { state.tryExample(it) } }
        }
        Note("Camera reading is new and can get digits wrong, so check them before tapping Check.", size = 12)
    }
}

@Composable
private fun OpSwitch(op: Sum.Op, onChange: (Sum.Op) -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Row(Modifier.width(96.dp).height(56.dp).clip(shape).border(1.dp, FieldEdge, shape)) {
        Sum.Op.entries.forEach { choice ->
            val on = choice == op
            Box(
                Modifier.weight(1f).height(56.dp).background(if (on) Blue else Color.White)
                    .clickable(role = Role.RadioButton) { onChange(choice) }
                    .semantics {
                        selected = on
                        contentDescription = if (choice == Sum.Op.ADD) "Plus" else "Minus"
                    },
                contentAlignment = Alignment.Center,
            ) { Text(choice.symbol, fontSize = 22.sp, color = if (on) Color.White else Muted) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Welcome(onExample: () -> Unit, onClose: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onClose,
        containerColor = Color.White,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("कागज़ means paper", color = Blue, fontFamily = Kalam, fontSize = 18.sp)
            Heading("A maths tutor that finds the wrong step", 26, FontWeight.Bold)
            Note("Type or photograph a sum and the answer a child wrote. Kaagaz works out which step went wrong and says one hint in Hindi, without giving the answer.", Ink, 15)
            Note("✈  Works in airplane mode. This app has no internet permission, so nothing typed or photographed leaves the phone.", Ink)
            Note("📷  This is a preview. Camera reading can get digits wrong, so check them. A Kannada voice comes later.", Ink)
            BigButton("Try 53 − 17 = 46", onClick = onExample)
            TextButton(onClose, Modifier.fillMaxWidth()) { Text("Type my own sum", fontWeight = FontWeight.SemiBold) }
        }
    }
}
