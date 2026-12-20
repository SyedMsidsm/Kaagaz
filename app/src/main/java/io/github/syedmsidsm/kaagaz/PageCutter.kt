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
// shortcut: digits and marks must not touch each other; handle that once real notebook photos
// show how children write them.
fun cutPage(gray: IntArray, width: Int, height: Int): Page? {
    val ink = dropThinLines(eraseRules(ink(gray, width, height), width, height), width, height)
    // Whatever runs off the edge is a line, the next sum or the desk.
    var blobs = blobs(ink, width, height).filter {
        it.pixels.size > 20 && it.left > 0 && it.top > 0 && it.right < width - 1 && it.bottom < height - 1
    }
    if (blobs.isEmpty()) return null
    val size = blobs.map { it.h }.sorted().let { it[it.size * 3 / 4] }
    blobs = blobs.filter { max(it.w, it.h) >= size / 4 }
        .filterNot { it.w > 2.5 * it.h && it.w > 1.5 * size } // the line above the answer

    val (flat, standing) = blobs.partition { it.w > 2 * it.h && it.h < size / 2 }
    // Borrowed and carried digits are written much smaller than the sum itself.
    fun small(blob: Blob) = blob.h < 0.6 * size
    val tall = standing.filterNot(::small)
    // A small one sitting on top of a digit is a mark; drop it before it is joined to that digit.
    val upright = standing.filterNot { mark ->
        small(mark) && tall.any { mark.left <= it.right && it.left <= mark.right && mark.bottom < it.top + size / 4 }
    }
    val rows = mutableListOf<MutableList<Blob>>()
    for (blob in upright.sortedBy { it.midY }) {
        val row = rows.lastOrNull()
        if (row != null && blob.midY - row.map { it.midY }.average() < 0.6 * size) row += blob
        else rows += mutableListOf(blob)
    }
    for (sign in flat) rows.minByOrNull { row -> abs(row.map { it.midY }.average() - sign.midY) }?.add(sign)
    rows.removeAll { row -> row.all(::small) } // marks on a line of their own
    fun midY(row: List<Blob>) = row.map { it.midY }.average()
    val lines = rows.map { joinPieces(it) }
    fun pictures(row: List<Blob>) = row.map { picture(it, width) }
    fun sumAt(start: Int): Page? {
        val (first, second, third) = lines.subList(start, start + 3)
        // Another number close above is a third one to add, which this does not read.
        val above = lines.getOrNull(start - 1)
        if (above != null && above.count { !small(it) } > 1 &&
            midY(first) - midY(above) < 1.5 * (midY(second) - midY(first))
        ) return null
        if (second.size < 2) return null
        val sign = second.first()
        val op = when {
            sign in flat -> Sum.Op.SUBTRACT
            isPlus(sign, width) -> Sum.Op.ADD
            else -> return null
        }
        // Marks beside a digit, such as the borrowed 1 in front of a 3. The plus sign is often small, so it is not filtered.
        val bottom = second.drop(1).filterNot(::small)
        val answer = third.filterNot(::small)
        val top = inColumns(first.filterNot(::small), if (bottom.size > answer.size) bottom else answer)
        // Two three-digit numbers can add up to four digits.
        if (top.size !in 1..3 || bottom.size !in 1..3 || answer.size !in 1..4) return null
        return Page(pictures(top), op, pictures(bottom), pictures(answer))
    }
    // A carried digit or the sum above can add lines, so take the three that read as a sum, nearest the middle.
    return (0..lines.size - 3).sortedBy { abs(midY(lines[it + 1]) - height / 2) }.firstNotNullOfOrNull(::sumAt)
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
 * Takes out long straight strokes: notebook rules, however thick or tilted, and the line above the
 * answer. No digit has one. Where a digit's stroke crosses a rule, the crossing is kept.
 */
private fun eraseRules(ink: BooleanArray, width: Int, height: Int): BooleanArray {
    val half = width / 10
    val slopes = (-16..16).map { it / 80.0 }
    // [from] is where the stretch starts: looking to one side as well finds the pixels near a line's end.
    fun straight(x: Int, y: Int, slope: Double, from: Int): Boolean {
        var seen = 0
        var inked = 0
        for (dx in from..from + 2 * half step 4) {
            val nx = x + dx
            val ny = y + (dx * slope).roundToInt()
            if (nx !in 0 until width || ny !in 1 until height - 1) continue
            seen++
            if (ink[ny * width + nx] || ink[(ny - 1) * width + nx] || ink[(ny + 1) * width + nx]) inked++
        }
        return seen > half / 4 && inked >= seen * 0.92
    }
    val rule = BooleanArray(ink.size) { i ->
        ink[i] && slopes.any { slope -> (-2 * half..0 step half).any { straight(i % width, i / width, slope, it) } }
    }
    val kept = ink.copyOf()
    for (x in 0 until width) {
        var y = 0
        while (y < height) {
            if (!rule[y * width + x]) { y++; continue }
            var end = y
            while (end < height && rule[end * width + x]) end++
            val crossed = y >= 2 && end + 1 < height && ink[(y - 2) * width + x] && ink[(end + 1) * width + x]
            if (!crossed) for (row in y until end) kept[row * width + x] = false
            y = end
        }
    }
    return kept
}

/**
 * Picks the top number's digits out from borrowing marks written beside them, such as "4 5 13" for a
 * struck 53: the digit that stands over each column below is the one that was there first.
 */
// shortcut: a borrowed-from hundreds digit above a shorter sum is dropped too; the user checks the fields.
private fun inColumns(top: List<Blob>, below: List<Blob>): List<Blob> {
    if (below.size < 2 || top.size <= below.size) return top
    fun x(blob: Blob) = (blob.left + blob.right) / 2
    val picked = below.map { column -> top.minBy { abs(x(it) - x(column)) } }.distinct()
    val pitch = x(below[1]) - x(below[0])
    val others = top - picked.toSet()
    // With nothing else squeezed in, a digit further left is just a longer number, as in 103 - 27.
    val longer = others.all { x(it) < x(below[0]) - pitch / 2 }
    return if (longer) others + picked else picked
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

/**
 * A plus is narrow above and below a crossbar near the middle. Handwritten ones lean, so the upright
 * stroke is judged one line at a time and need not be straight up.
 */
private fun isPlus(blob: Blob, width: Int): Boolean {
    if (blob.w >= 2 * blob.h || blob.h > 2.5 * blob.w) return false
    val first = IntArray(blob.h) { width }
    val last = IntArray(blob.h)
    for (i in blob.pixels) {
        val line = i / width - blob.top
        first[line] = min(first[line], i % width)
        last[line] = max(last[line], i % width)
    }
    val across = IntArray(blob.h) { last[it] - first[it] + 1 }
    val bar = across.indices.filter { across[it] > 0.45 * blob.w }
    return across.max() >= 0.8 * blob.w && bar.size <= 0.4 * blob.h &&
        bar.first() > blob.h / 5 && bar.last() < blob.h * 4 / 5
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
