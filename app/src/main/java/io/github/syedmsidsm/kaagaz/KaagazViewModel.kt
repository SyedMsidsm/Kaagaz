package io.github.syedmsidsm.kaagaz

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import io.github.syedmsidsm.kaagaz.mistakes.Sum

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

    /** Kept here so that closing the X-ray comes back to the same hint. */
    var hintLevel by mutableStateOf(1)
    var showWelcome by mutableStateOf(false)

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
        verdict = judge(typed ?: return, waiting)
        xray = false
        hintLevel = 1
        spokenHint = null
    }

    override fun onCleared() = voice.shutdown()

    /** Back to the main screen with the sum still filled in. */
    fun back() {
        if (xray) xray = false else verdict = null
    }

    fun tryAnother() {
        verdict = null
        waiting = null
        top = ""
        bottom = ""
        answer = ""
    }

    fun tryExample(example: Attempt) {
        waiting = null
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
        fill(sum, again.toString())
        check()
    }

    private fun fill(sum: Sum, written: String) {
        top = sum.top.toString()
        bottom = sum.bottom.toString()
        op = sum.op
        answer = written
    }
}
