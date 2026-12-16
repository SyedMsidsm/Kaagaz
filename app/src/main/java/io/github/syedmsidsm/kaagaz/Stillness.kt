package io.github.syedmsidsm.kaagaz

import kotlin.math.abs

private const val MOVED = 6 // average change in grey levels between frames that counts as movement
private const val STILL_MS = 1000L

/** Says when to take the photo by itself: once, after the view has stopped moving. */
class Stillness {
    private var before: IntArray? = null
    private var since = 0L
    private var taken = false

    /** [view] is a coarse grey picture of one camera frame. True when it is time for the photo. */
    fun see(view: IntArray, now: Long): Boolean {
        val last = before
        before = view
        if (last == null || view.indices.sumOf { abs(view[it] - last[it]) } > MOVED * view.size) {
            since = now
            taken = false // something moved, so the page is worth another look
            return false
        }
        if (taken || now - since < STILL_MS) return false
        taken = true
        return true
    }
}
