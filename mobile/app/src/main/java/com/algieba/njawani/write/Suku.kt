package com.algieba.njawani.write

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** Most strokes one suku can be written with. More than this per suku is a scribble and scores 0. */
private const val MAX_STROKES = 9

/** How much the size of one suku may differ from the rest of its line (standard deviation of the log ratio). */
private const val SIZE_SPREAD = 0.4f

/** A stroke as evenly spaced points (x, y pairs) and the direction it runs at each; NaN for a dot. */
internal class PenPath(val points: FloatArray, val angles: FloatArray) {
    val middleX = (0 until points.size / 2).let { r -> (r.minOf { points[2 * it] } + r.maxOf { points[2 * it] }) / 2 }
    val meanY = (0 until points.size / 2).map { points[2 * it + 1] }.average().toFloat()

    fun touches(other: PenPath, reach: Float): Boolean {
        for (i in angles.indices) for (j in other.angles.indices) {
            if (hypot(points[2 * i] - other.points[2 * j], points[2 * i + 1] - other.points[2 * j + 1]) <= reach) return true
        }
        return false
    }
}

/** Resamples a stroke to points about [step] apart. */
internal fun penPath(stroke: List<Offset>, step: Float): PenPath {
    val along = FloatArray(stroke.size)
    for (i in 1 until stroke.size) along[i] = along[i - 1] + (stroke[i] - stroke[i - 1]).getDistance()
    val total = along.last()
    if (total < step) return PenPath(floatArrayOf(stroke[0].x, stroke[0].y), floatArrayOf(Float.NaN))
    val n = (total / step).toInt() + 1
    val points = FloatArray(2 * n)
    var k = 1
    for (i in 0 until n) {
        val s = total * i / (n - 1)
        while (k < stroke.lastIndex && along[k] < s) k++
        val length = along[k] - along[k - 1]
        val t = if (length == 0f) 0f else ((s - along[k - 1]) / length).coerceIn(0f, 1f)
        points[2 * i] = stroke[k - 1].x + (stroke[k].x - stroke[k - 1].x) * t
        points[2 * i + 1] = stroke[k - 1].y + (stroke[k].y - stroke[k - 1].y) * t
    }
    val angles = FloatArray(n) {
        val a = max(it - 2, 0); val b = min(it + 2, n - 1)
        atan2(points[2 * b + 1] - points[2 * a + 1], points[2 * b] - points[2 * a])
    }
    return PenPath(points, angles)
}

/** How well one suku was written, relative to typical neat writing of it (about 1). */
data class SukuScore(val text: String, val score: Float, val wrongLetter: Boolean = false)

/** What the dialog shows: suku that look like another letter, and other suku to work on. Both empty for [Rating.MIRIP]. */
data class WriteResult(val rating: Rating, val wrong: List<String>, val weak: List<String>)

/** Most a suku with the wrong letter can score, however neat. */
private const val WRONG_LETTER_SCORE = 0.4f

/**
 * Scores [strokes] (canvas pixels) suku by suku. Each stroke goes to the guide band its middle is
 * in; within a line the strokes, left to right, are shared out over the suku so that they fit best.
 * [recognize] gives the probability of each of [LETTERS] for a [letterImage].
 */
fun scoreWriting(
    lines: List<List<Reference>>, strokes: List<List<Offset>>, canvasHeight: Float, penWidth: Float,
    recognize: (FloatArray) -> FloatArray,
): List<SukuScore> {
    val band = bandHeight(canvasHeight, lines.size)
    val byLine = strokes.map { penPath(it, penWidth / 4) }.groupBy { (it.meanY / band).toInt().coerceIn(0, lines.lastIndex) }
    return lines.flatMapIndexed { i, suku ->
        val paths = byLine[i].orEmpty().sortedBy { it.middleX }
        assign(suku, paths).mapIndexed { k, share ->
            val own = paths.subList(share.from, share.to)
            val pieces = pieces(own, penWidth)
            val kept = (1 - PIECE_PENALTY).pow(abs(suku[k].pieces - pieces))
            val score = share.score * kept / baseline(suku[k].text)
            val wrong = suku[k].baseStrokes(own)?.let { isOtherLetter(suku[k].text[0], recognize(letterImage(it))) } ?: false
            SukuScore(suku[k].text, if (wrong) min(score, WRONG_LETTER_SCORE) else score, wrong)
        }
    }
}

/** Halfway between the average and the worst suku, so one bad suku can't hide in a long word. */
fun wordScore(scores: List<Float>): Float = if (scores.isEmpty()) 0f else (scores.average().toFloat() + scores.min()) / 2

fun writeResult(scores: List<SukuScore>): WriteResult {
    val wrong = scores.filter { it.wrongLetter }.map { it.text }.distinct()
    val rating = rate(wordScore(scores.map { it.score })).let { if (it == Rating.MIRIP && wrong.isNotEmpty()) Rating.LUMAYAN else it }
    // Below Mirip there is always a suku to point at: a wrong letter, or the worst one, which is under MIRIP_MIN.
    val weak = if (rating == Rating.MIRIP) emptyList() else scores.filter { !it.wrongLetter && it.score < MIRIP_MIN }.map { it.text }.distinct()
    return WriteResult(rating, wrong, weak - wrong.toSet())
}

/** Number of separate shapes the [paths] make: strokes closer than the pen width touch. */
private fun pieces(paths: List<PenPath>, penWidth: Float): Int {
    val left = paths.toMutableList()
    var count = 0
    while (left.isNotEmpty()) {
        count++
        val group = ArrayDeque(listOf(left.removeAt(0)))
        while (group.isNotEmpty()) {
            val path = group.removeFirst()
            val (near, far) = left.partition { it.touches(path, penWidth) }
            left.clear(); left += far
            group += near
        }
    }
    return count
}

/** Strokes [from] until [to] of a line, given to one suku. */
private class Share(val from: Int, val to: Int, val score: Float, val fit: Fit?)

/** Splits [paths] into one consecutive run per suku, for the highest total score. */
private fun assign(suku: List<Reference>, paths: List<PenPath>): List<Share> {
    if (paths.size > MAX_STROKES * suku.size) return suku.map { Share(0, 0, 0f, null) }
    val fits = HashMap<Triple<Int, Int, Int>, Fit?>()
    fun best(size: Float?): List<Share> {
        // total[k][b]: best score of the first k suku written with the first b strokes; -1 is impossible.
        val total = Array(suku.size + 1) { FloatArray(paths.size + 1) { -1f } }
        val last = Array(suku.size + 1) { arrayOfNulls<Share>(paths.size + 1) }
        total[0][0] = 0f
        for (k in 1..suku.size) for (b in 0..paths.size) for (a in max(0, b - MAX_STROKES)..b) {
            if (total[k - 1][a] < 0) continue
            val fit = if (a == b) null else fits.getOrPut(Triple(k, a, b)) { suku[k - 1].fit(paths.subList(a, b)) }
            var score = fit?.shape ?: 0f
            if (fit != null && size != null) score *= exp(-(ln(fit.size / size) / SIZE_SPREAD).pow(2) / 2)
            if (total[k - 1][a] + score > total[k][b]) {
                total[k][b] = total[k - 1][a] + score
                last[k][b] = Share(a, b, score, fit)
            }
        }
        val shares = ArrayDeque<Share>()
        var b = paths.size
        for (k in suku.size downTo 1) last[k][b]!!.let { shares.addFirst(it); b = it.from }
        return shares
    }
    // First guess, then again knowing how large this line is written: a lone mark must not pass for a letter.
    val first = best(null)
    val sizes = first.mapNotNull { it.fit?.size }.sorted()
    if (sizes.isEmpty()) return first
    return best((sizes[(sizes.size - 1) / 2] + sizes[sizes.size / 2]) / 2)
}
