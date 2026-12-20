package io.github.syedmsidsm.kaagaz

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import io.github.syedmsidsm.kaagaz.mistakes.Method
import io.github.syedmsidsm.kaagaz.mistakes.Sum
import io.github.syedmsidsm.kaagaz.mistakes.trapSum

/** What is typed and what is on screen. Survives rotation. */
class KaagazViewModel(application: Application) : AndroidViewModel(application) {
    val voice = Voice(application)
    var language by mutableStateOf(Language.HINDI)

    /** The hint already read out by itself, so that rotating or coming back does not repeat it. */
    var spokenHint: String? = null

    var top by mutableStateOf("")
    var bottom by mutableStateOf("")
    var answer by mutableStateOf("")
    var op by mutableStateOf(Sum.Op.SUBTRACT)

    /** The result on screen, or null on the main screen. */
    var verdict by mutableStateOf<Verdict?>(null)
        private set

    /** The unsettled result whose second sum is being typed. */
    var waiting by mutableStateOf<Verdict.Unsure?>(null)
        private set

    var xray by mutableStateOf(false)

    /** The hinted mistake, once the child is still wrong after the last hint. */
    var stuckOn by mutableStateOf<Method?>(null)
        private set

    /** The lesson on screen, if any. */
    var lesson by mutableStateOf<Method?>(null)

    /** Kept here so that closing the X-ray comes back to the same hint. */
    var hintLevel by mutableStateOf(1)
    var showWelcome by mutableStateOf(false)

    var camera by mutableStateOf(false)

    /** What to tell the user about numbers that came from a photo. */
    var photoNote by mutableStateOf<String?>(null)
        private set

    private val readerLazy = lazy { DigitReader(application) }
    val reader by readerLazy

    val tooBig: Boolean
        get() = op == Sum.Op.SUBTRACT && (bottom.toIntOrNull() ?: 0) > (top.toIntOrNull() ?: Int.MAX_VALUE)

    val typedSum: Sum?
        get() {
            val t = top.toIntOrNull() ?: return null
            val b = bottom.toIntOrNull() ?: return null
            return if (tooBig) null else Sum(t, b, op)
        }

    val typed: Attempt?
        get() = Attempt(typedSum ?: return null, answer.toIntOrNull() ?: return null)

    fun check() {
        stuckOn = null
        verdict = judge(typed ?: return, waiting)
        xray = false
        hintLevel = 1
        spokenHint = null
        photoNote = null
    }

    /** Fills the fields from a photo; a number with a doubtful digit is left blank. Never checks by itself. */
    fun fromPhoto(reading: Reading) {
        top = reading.top?.toString() ?: ""
        bottom = reading.bottom?.toString() ?: ""
        answer = reading.answer?.toString() ?: ""
        op = reading.op
        photoNote = if (listOf(reading.top, reading.bottom, reading.answer).contains(null)) {
            "Some digits were unclear, so those boxes are empty. Type them, and check the others."
        } else {
            "Read from the photo. Check the numbers, then tap Check."
        }
        camera = false
    }

    override fun onCleared() {
        voice.shutdown()
        if (readerLazy.isInitialized()) reader.close()
    }

    /** Back to the main screen with the sum still filled in. */
    fun back() {
        when {
            lesson != null -> lesson = null
            xray -> xray = false
            else -> verdict = null
        }
    }

    fun tryAnother() {
        verdict = null
        stuckOn = null
        waiting = null
        top = ""
        bottom = ""
        answer = ""
        photoNote = null
    }

    fun tryExample(example: Attempt) {
        waiting = null
        photoNote = null
        fill(example.sum, example.answer.toString())
        check()
    }

    fun tryFirstExample() = tryExample(Attempt(Sum(53, 17, Sum.Op.SUBTRACT), 46))

    fun askNext() {
        val unsure = verdict as? Verdict.Unsure ?: return
        waiting = unsure
        fill(unsure.next, "")
        verdict = null
    }

    /** The child's second try at the sum that was hinted. */
    fun recheck(sum: Sum, again: Int) {
        waiting = null
        val hinted = (verdict as? Verdict.Found)?.method
        fill(sum, again.toString())
        check()
        if (verdict !is Verdict.Right) stuckOn = hinted
    }

    /** After a lesson: a new sum with the same trap, to be worked on paper. */
    fun tryAgain(method: Method) {
        val old = typedSum ?: return
        val next = trapSum(old, method) ?: return
        lesson = null
        tryAnother()
        fill(next, "")
        photoNote = "New sum for the child: $next. Work it on paper, then type or photograph the answer."
    }

    private fun fill(sum: Sum, written: String) {
        top = sum.top.toString()
        bottom = sum.bottom.toString()
        op = sum.op
        answer = written
    }
}
