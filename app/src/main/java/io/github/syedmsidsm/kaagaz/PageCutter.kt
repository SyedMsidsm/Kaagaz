package io.github.syedmsidsm.kaagaz

import io.github.syedmsidsm.kaagaz.mistakes.Sum
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** A written sum cut into digit pictures, each 28 x 28 as the digit model expects them. */
class Page(val top: List<FloatArray>, val op: Sum.Op, val bottom: List<FloatArray>, val answer: List<FloatArray>)

private class Blob(val pixels: MutableList<Int>, var left: Int, var right: Int, var top: Int, var bottom: Int) {
    val w get() = right - left + 1
    val h get() = bottom - top + 1
    val midY get() = (top + bottom) / 2

    fun add(other: Blob) {
        pixels += other.pixels
        left = min(left, other.left)
        right = max(right, other.right)
        top = min(top, other.top)
        bottom = max(bottom, other.bottom)
    }
}

/**
 * Cuts a photo of one sum in column form: top number, then sign and bottom number, then the answer.
 * [gray] holds [width] x [height] brightness values from 0 to 255. Null when it is not that layout.
 */
// shortcut: digits must not touch each other or be struck through; handle both once real
// notebook photos show how children write them.
fun cutPage(gray: IntArray, width: Int, height: Int): Page? {
    val ink = dropThinLines(ink(gray, width, height), width, height)
    // Whatever runs off the edge is a line, the next sum or the desk.
    var blobs = blobs(ink, width, height).filter {
        it.pixels.size > 20 && it.left > 0 && it.top > 0 && it.right < width - 1 && it.bottom < height - 1
    }
    if (blobs.isEmpty()) return null
    val size = blobs.map { it.h }.sorted().let { it[it.size * 3 / 4] }
    blobs = blobs.filter { max(it.w, it.h) >= size / 4 }
        .filterNot { it.w > 2.5 * it.h && it.w > 1.5 * size } // the line above the answer

    val (flat, upright) = blobs.partition { it.w > 2 * it.h && it.h < size / 2 }
    val rows = mutableListOf<MutableList<Blob>>()
    for (blob in upright.sortedBy { it.midY }) {
        val row = rows.lastOrNull()
        if (row != null && blob.midY - row.map { it.midY }.average() < 0.6 * size) row += blob
        else rows += mutableListOf(blob)
    }
    for (sign in flat) rows.minByOrNull { row -> abs(row.map { it.midY }.average() - sign.midY) }?.add(sign)
    // Small borrow or carry marks written above the top number are not part of the sum.
    while (rows.size > 3 && rows.first().all { it.h < 0.7 * size }) rows.removeAt(0)
    if (rows.size != 3) return null

    val (top, second, answer) = rows.map { joinPieces(it) }
    if (second.size < 2) return null
    val sign = second.first()
    val op = when {
        sign in flat -> Sum.Op.SUBTRACT
        isPlus(sign, width) -> Sum.Op.ADD
        else -> return null
    }
    val bottom = second.drop(1)
    if (listOf(top, bottom, answer).any { it.size !in 1..3 }) return null
    fun pictures(row: List<Blob>) = row.map { picture(it, width) }
    return Page(pictures(top), op, pictures(bottom), pictures(answer))
}

/** Ink is whatever is clearly darker than the paper around it, so shadows don't count. */
private fun ink(gray: IntArray, width: Int, height: Int): BooleanArray {
    val sum = LongArray((width + 1) * (height + 1))
    for (y in 0 until height) for (x in 0 until width) {
        sum[(y + 1) * (width + 1) + x + 1] = gray[y * width + x] +
            sum[y * (width + 1) + x + 1] + sum[(y + 1) * (width + 1) + x] - sum[y * (width + 1) + x]
    }
    val r = max(width, height) / 16 + 1
    return BooleanArray(width * height) { i ->
        val x = i % width
        val y = i / width
        val x0 = max(0, x - r)
        val x1 = min(width, x + r + 1)
        val y0 = max(0, y - r)
        val y1 = min(height, y + r + 1)
        val total = sum[y1 * (width + 1) + x1] - sum[y0 * (width + 1) + x1] -
            sum[y1 * (width + 1) + x0] + sum[y0 * (width + 1) + x0]
        gray[i] * 100L * (x1 - x0) * (y1 - y0) < total * 70
    }
}

/**
 * Keeps only what has a 3 x 3 patch of ink in it or beside it. Notebook rules are one or two pixels
 * thick and pen strokes are thicker, so this drops the rules however the page is tilted.
 */
private fun dropThinLines(ink: BooleanArray, width: Int, height: Int): BooleanArray {
    val solid = BooleanArray(ink.size)
    for (y in 1 until height - 1) for (x in 1 until width - 1) {
        solid[y * width + x] = (-1..1).all { dy -> (-1..1).all { dx -> ink[(y + dy) * width + x + dx] } }
    }
    val kept = BooleanArray(ink.size)
    for (i in solid.indices) {
        if (!solid[i]) continue
        for (dy in -1..1) for (dx in -1..1) kept[i + dy * width + dx] = true
    }
    return kept
}

private fun blobs(ink: BooleanArray, width: Int, height: Int): List<Blob> {
    val seen = BooleanArray(ink.size)
    val found = mutableListOf<Blob>()
    val stack = ArrayDeque<Int>()
    for (start in ink.indices) {
        if (!ink[start] || seen[start]) continue
        val blob = Blob(mutableListOf(), width, 0, height, 0)
        seen[start] = true
        stack.add(start)
        while (stack.isNotEmpty()) {
            val i = stack.removeLast()
            val x = i % width
            val y = i / width
            blob.pixels += i
            blob.left = min(blob.left, x)
            blob.right = max(blob.right, x)
            blob.top = min(blob.top, y)
            blob.bottom = max(blob.bottom, y)
            for (ny in max(0, y - 1)..min(height - 1, y + 1)) {
                for (nx in max(0, x - 1)..min(width - 1, x + 1)) {
                    val n = ny * width + nx
                    if (ink[n] && !seen[n]) {
                        seen[n] = true
                        stack.add(n)
                    }
                }
            }
        }
        found += blob
    }
    return found
}

/** Left to right, joining pieces of one digit (the loose top of a 5) that sit above each other. */
private fun joinPieces(row: List<Blob>): List<Blob> {
    val digits = mutableListOf<Blob>()
    for (blob in row.sortedBy { it.left }) {
        val last = digits.lastOrNull()
        val overlap = if (last == null) 0 else min(last.right, blob.right) - blob.left + 1
        if (last != null && overlap > min(last.w, blob.w) / 2) last.add(blob) else digits += blob
    }
    return digits
}

/** A plus keeps nearly all its ink on the two middle bands. */
private fun isPlus(blob: Blob, width: Int): Boolean {
    val onCross = blob.pixels.count {
        abs(it % width - (blob.left + blob.right) / 2) <= blob.w / 6 || abs(it / width - blob.midY) <= blob.h / 6
    }
    return blob.w < 2 * blob.h && blob.h < 2 * blob.w && onCross > blob.pixels.size * 0.9
}

/** Like MNIST: the longer side scaled to 20 pixels, centre of the ink in the middle of 28 x 28. */
private fun picture(blob: Blob, width: Int): FloatArray {
    val scale = 20.0 / max(blob.w, blob.h)
    val cx = blob.pixels.sumOf { it % width }.toDouble() / blob.pixels.size
    val cy = blob.pixels.sumOf { it / width }.toDouble() / blob.pixels.size
    val out = FloatArray(28 * 28)
    // Each ink pixel is a small square; add the area it covers in every output pixel.
    for (i in blob.pixels) {
        val x0 = (i % width - cx) * scale + 14
        val y0 = (i / width - cy) * scale + 14
        for (y in y0.toInt()..(y0 + scale).toInt()) for (x in x0.toInt()..(x0 + scale).toInt()) {
            val area = (min(x0 + scale, x + 1.0) - max(x0, x.toDouble())) *
                (min(y0 + scale, y + 1.0) - max(y0, y.toDouble()))
            if (area > 0 && x in 0..27 && y in 0..27) out[y * 28 + x] += area.toFloat()
        }
    }
    // Pen strokes are thinner than MNIST's once shrunk, so darken them.
    for (i in out.indices) out[i] = min(1f, (out[i] * 180).roundToInt() / 100f)
    return out
}
