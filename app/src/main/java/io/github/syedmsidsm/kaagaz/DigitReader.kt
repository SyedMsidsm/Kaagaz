package io.github.syedmsidsm.kaagaz

import android.content.Context
import io.github.syedmsidsm.kaagaz.mistakes.Sum
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** The numbers in a photo; null where a digit was not clear. */
class Reading(val top: Int?, val op: Sum.Op, val bottom: Int?, val answer: Int?)

/** The number the pictures spell, or null if the model doubts any digit. */
fun numberFrom(probabilities: List<FloatArray>): Int? = probabilities.fold(0) { number, p ->
    val digit = p.indices.maxBy { p[it] }
    if (p[digit] < 0.9f) return null
    number * 10 + digit
}

/** The digit model in assets/digits.tflite, trained by training/train_digits_pen.py. */
class DigitReader(context: Context) : AutoCloseable {
    private val net = Interpreter(
        context.assets.open("digits.tflite").use { it.readBytes() }.let {
            ByteBuffer.allocateDirect(it.size).order(ByteOrder.nativeOrder()).put(it)
        },
    )

    fun read(page: Page) = Reading(number(page.top), page.op, number(page.bottom), number(page.answer))

    private fun number(pictures: List<FloatArray>) = numberFrom(pictures.map(::probabilities))

    private fun probabilities(picture: FloatArray): FloatArray {
        val input = ByteBuffer.allocateDirect(picture.size * 4).order(ByteOrder.nativeOrder())
        input.asFloatBuffer().put(picture)
        val output = arrayOf(FloatArray(10))
        net.run(input, output)
        return output[0]
    }

    override fun close() = net.close()
}
