package com.algieba.njawani.write

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sqrt

// Tuned on 87 real finger-written samples (15 words, two writers; docs/plan/write-feature-plan.md §8).
/** Font size the reference is rendered at, in pixels: the unit [SIGMA] is measured in. */
const val REFERENCE_EM = 50f

/** How far a stroke may stray before it counts much less, as a fraction of the font size (em). */
const val SIGMA = 0.09f

/**
 * Score taken off for each separate piece of ink more or fewer than the reference has. Aksara are
 * built from distinct shapes: this catches missing sandhangan, and teaches not to lift the pen
 * where the letter is one stroke.
 */
const val PIECE_PENALTY = 0.02f

const val MIRIP_MIN = 0.40f
const val LUMAYAN_MIN = 0.30f

enum class Rating { MIRIP, LUMAYAN, KURANG }

/** A black-and-white raster: `true` is ink. Row-major, `pixels.size == width * height`. */
class Ink(val width: Int, val height: Int, val pixels: BooleanArray) {
    init {
        require(pixels.size == width * height)
    }

    operator fun get(x: Int, y: Int) = x in 0 until width && y in 0 until height && pixels[y * width + x]

    val isEmpty get() = pixels.none { it }
}

/** Thins the ink to lines one pixel wide (Zhang-Suen), so pen and glyph thickness stop mattering. */
fun Ink.thinned(): Ink {
    val px = pixels.copyOf()
    fun at(x: Int, y: Int) = if (x in 0 until width && y in 0 until height && px[y * width + x]) 1 else 0
    val remove = ArrayList<Int>()
    do {
        var changed = false
        for (step in 0..1) {
            remove.clear()
            for (y in 0 until height) for (x in 0 until width) {
                if (!px[y * width + x]) continue
                // Neighbours clockwise from north: p2..p9.
                val n = intArrayOf(at(x, y - 1), at(x + 1, y - 1), at(x + 1, y), at(x + 1, y + 1),
                    at(x, y + 1), at(x - 1, y + 1), at(x - 1, y), at(x - 1, y - 1))
                val b = n.sum()
                if (b < 2 || b > 6) continue
                if ((0 until 8).count { n[it] == 0 && n[(it + 1) % 8] == 1 } != 1) continue
                val ok = if (step == 0) n[0] * n[2] * n[4] == 0 && n[2] * n[4] * n[6] == 0
                else n[0] * n[2] * n[6] == 0 && n[0] * n[4] * n[6] == 0
                if (ok) remove += y * width + x
            }
            for (i in remove) px[i] = false
            if (remove.isNotEmpty()) changed = true
        }
    } while (changed)
    return Ink(width, height, px)
}

/** Number of separate pieces of ink (pixels touching, diagonals included). */
fun Ink.pieces(): Int {
    val seen = BooleanArray(pixels.size)
    val stack = ArrayDeque<Int>()
    var count = 0
    for (start in pixels.indices) {
        if (!pixels[start] || seen[start]) continue
        count++
        seen[start] = true
        stack.addLast(start)
        while (stack.isNotEmpty()) {
            val i = stack.removeLast()
            val x = i % width; val y = i / width
            for (dy in -1..1) for (dx in -1..1) {
                val j = (y + dy) * width + x + dx
                if (this[x + dx, y + dy] && !seen[j]) { seen[j] = true; stack.addLast(j) }
            }
        }
    }
    return count
}

/** Ink pixel centres as x, y pairs. */
private fun Ink.points(): FloatArray {
    val out = FloatArray(2 * pixels.count { it })
    var k = 0
    for (y in 0 until height) for (x in 0 until width) if (pixels[y * width + x]) {
        out[k++] = x.toFloat(); out[k++] = y.toFloat()
    }
    return out
}

/** Centroid x, y and radius of gyration (root mean square distance from the centroid). */
private fun FloatArray.moments(): FloatArray {
    val n = size / 2
    var cx = 0f; var cy = 0f
    for (i in 0 until n) { cx += this[2 * i]; cy += this[2 * i + 1] }
    cx /= n; cy /= n
    var s = 0f
    for (i in 0 until n) { val dx = this[2 * i] - cx; val dy = this[2 * i + 1] - cy; s += dx * dx + dy * dy }
    return floatArrayOf(cx, cy, sqrt(s / n))
}

/** Mean distance from each point of [from] to the nearest point of [to]. */
private fun meanNearest(from: FloatArray, to: FloatArray): Float {
    var sum = 0.0
    for (i in 0 until from.size / 2) {
        var best = Float.MAX_VALUE
        for (j in 0 until to.size / 2) {
            val dx = from[2 * i] - to[2 * j]; val dy = from[2 * i + 1] - to[2 * j + 1]
            best = min(best, dx * dx + dy * dy)
        }
        sum += sqrt(best)
    }
    return (sum / (from.size / 2)).toFloat()
}

/**
 * How alike a [drawing] is to a [reference] rendered at [REFERENCE_EM], 0 to 1. Both are thinned
 * to lines, the drawing is moved and scaled onto the reference by its centre and spread (so its
 * size, place and stray marks matter little), then compared by the mean distance from each line to
 * the other, in both directions. Distances are in em, so the tolerance is the same for every word.
 * Each piece of ink more or fewer than the reference costs [PIECE_PENALTY].
 * Either may be empty (then 0). Order and direction of strokes are ignored.
 */
fun similarity(reference: Ink, drawing: Ink, sigma: Float = SIGMA * REFERENCE_EM): Float {
    if (reference.isEmpty || drawing.isEmpty) return 0f
    val ref = reference.thinned().points()
    val user = drawing.thinned().points()
    val (rcx, rcy, rg) = ref.moments()
    val (ucx, ucy, ug) = user.moments()
    // One stroke dot or a straight line has no spread in one direction; a lone pixel has none at all.
    val scale = if (ug == 0f) 1f else rg / ug
    for (i in 0 until user.size / 2) {
        user[2 * i] = (user[2 * i] - ucx) * scale + rcx
        user[2 * i + 1] = (user[2 * i + 1] - ucy) * scale + rcy
    }
    val recall = exp(-meanNearest(ref, user) / sigma)
    val precision = exp(-meanNearest(user, ref) / sigma)
    val shape = 2 * recall * precision / (recall + precision)
    return (shape - PIECE_PENALTY * abs(reference.pieces() - drawing.pieces())).coerceAtLeast(0f)
}

fun rate(score: Float) = when {
    score >= MIRIP_MIN -> Rating.MIRIP
    score >= LUMAYAN_MIN -> Rating.LUMAYAN
    else -> Rating.KURANG
}
