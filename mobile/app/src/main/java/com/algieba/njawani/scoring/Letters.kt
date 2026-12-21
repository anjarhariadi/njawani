package com.algieba.njawani.scoring

import kotlin.math.exp
import kotlin.math.min
import com.algieba.njawani.ml.LETTERS
import com.algieba.njawani.ml.LETTER_IMAGE_SIZE

/** Written almost alike, so either passes for the other. */
private const val ALIKE = "ꦝꦣ"

/** The wanted letter must be at least this likely, as a share of the likeliest letter (write-feature-plan.md §10). */
private const val LETTER_MIN = 0.1f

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
    val scale = LETTER_IMAGE_SIZE / 5.2f / (if (m.g == 0f) 1f else m.g)
    val ink = FloatArray(LETTER_IMAGE_SIZE * LETTER_IMAGE_SIZE)
    for (s in strokes) for (i in s.angles.indices) {
        val x = (s.points[2 * i] - m.cx) * scale + LETTER_IMAGE_SIZE / 2; val y = (s.points[2 * i + 1] - m.cy) * scale + LETTER_IMAGE_SIZE / 2
        if (x >= 0 && y >= 0 && x < LETTER_IMAGE_SIZE && y < LETTER_IMAGE_SIZE) ink[y.toInt() * LETTER_IMAGE_SIZE + x.toInt()] = 1f
    }
    return blur(blur(ink, 1), LETTER_IMAGE_SIZE).also { for (i in it.indices) it[i] = min(it[i] * 1.6f, 1f) }
}

private val KERNEL = FloatArray(7) { exp(-(it - 3) * (it - 3) / (2 * 0.7f * 0.7f)) }.let { k -> val sum = k.sum(); FloatArray(7) { k[it] / sum } }

/** Gaussian blur along rows ([step] 1) or columns ([step] [LETTER_IMAGE_SIZE]), mirrored at the edges. */
private fun blur(from: FloatArray, step: Int): FloatArray {
    return FloatArray(from.size) { i ->
        val at = i / step % LETTER_IMAGE_SIZE
        val start = i - at * step
        var sum = 0f
        for (k in -3..3) {
            val j = at + k
            sum += KERNEL[k + 3] * from[start + step * (if (j < 0) -1 - j else if (j >= LETTER_IMAGE_SIZE) 2 * LETTER_IMAGE_SIZE - 1 - j else j)]
        }
        sum
    }
}
