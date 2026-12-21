package com.algieba.njawani.write

import android.content.Context
import com.google.ai.edge.litert.support.common.FileUtil
import org.tensorflow.lite.Interpreter
import java.io.Closeable
import kotlin.math.exp
import kotlin.math.min

/** Order of the model's outputs: the 20 nglegena, plus da mahaprana, which labels.csv uses for "dh". */
const val LETTERS = "ꦲꦤꦕꦫꦏꦢꦠꦱꦮꦭꦥꦝꦗꦪꦚꦩꦒꦧꦛꦔꦣ"

/** Written almost alike, so either passes for the other. */
private const val ALIKE = "ꦝꦣ"

/** The wanted letter must be at least this likely, as a share of the likeliest letter (write-feature-plan.md §10). */
private const val LETTER_MIN = 0.1f

/** Side of the square image the model takes. */
private const val IMAGE = 40

private const val MODEL_ASSET = "aksara_letters.tflite"

/**
 * Small CNN that tells which bare letter an image shows. Trained on the aksara font and on
 * recorded finger writing. Not thread-safe; [close] when done.
 */
class LetterRecognizer(context: Context) : Closeable {
    private val interpreter = Interpreter(FileUtil.loadMappedFile(context, MODEL_ASSET), Interpreter.Options().setNumThreads(1))

    /** Probability of each of [LETTERS] for a [letterImage]. */
    fun recognize(image: FloatArray): FloatArray {
        val input = Array(1) { Array(IMAGE) { y -> Array(IMAGE) { x -> floatArrayOf(image[y * IMAGE + x]) } } }
        val output = arrayOf(FloatArray(LETTERS.length))
        interpreter.run(input, output)
        return output[0]
    }

    override fun close() = interpreter.close()
}

/** Whether [probabilities] (one per [LETTERS]) say that something else than [letter] was written. */
internal fun isOtherLetter(letter: Char, probabilities: FloatArray): Boolean {
    if (letter !in LETTERS) return false // independent vowels: the model doesn't know them
    val alike = ALIKE.sumOf { probabilities[LETTERS.indexOf(it)].toDouble() }.toFloat()
    val wanted = if (letter in ALIKE) alike else probabilities[LETTERS.indexOf(letter)]
    return wanted < LETTER_MIN * maxOf(probabilities.max(), alike)
}

/**
 * Draws [strokes] the way the model was trained: thin lines, centred, sized by their spread.
 * Row-major, 0 (paper) to 1 (ink).
 */
internal fun letterImage(strokes: List<PenPath>): FloatArray {
    val m = Moments(strokes.map { it.points }.fold(FloatArray(0)) { a, b -> a + b })
    val scale = IMAGE / 5.2f / (if (m.g == 0f) 1f else m.g)
    val ink = FloatArray(IMAGE * IMAGE)
    for (s in strokes) for (i in s.angles.indices) {
        val x = (s.points[2 * i] - m.cx) * scale + IMAGE / 2; val y = (s.points[2 * i + 1] - m.cy) * scale + IMAGE / 2
        if (x >= 0 && y >= 0 && x < IMAGE && y < IMAGE) ink[y.toInt() * IMAGE + x.toInt()] = 1f
    }
    return blur(blur(ink, 1), IMAGE).also { for (i in it.indices) it[i] = min(it[i] * 1.6f, 1f) }
}

private val KERNEL = FloatArray(7) { exp(-(it - 3) * (it - 3) / (2 * 0.7f * 0.7f)) }.let { k -> val sum = k.sum(); FloatArray(7) { k[it] / sum } }

/** Gaussian blur along rows ([step] 1) or columns ([step] [IMAGE]), mirrored at the edges. */
private fun blur(from: FloatArray, step: Int): FloatArray {
    return FloatArray(from.size) { i ->
        val at = i / step % IMAGE
        val start = i - at * step
        var sum = 0f
        for (k in -3..3) {
            val j = at + k
            sum += KERNEL[k + 3] * from[start + step * (if (j < 0) -1 - j else if (j >= IMAGE) 2 * IMAGE - 1 - j else j)]
        }
        sum
    }
}
