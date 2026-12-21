package com.algieba.njawani.write

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sqrt

// Tuned on 87 real finger-written samples (15 words, two writers; docs/plan/write-feature-plan.md §9).
/** Font size the reference is rendered at, in pixels. The scorer measures distances in this unit (em). */
const val REFERENCE_EM = 50f

/** How far a stroke may stray before it counts much less, in em. */
const val SIGMA = 0.12f

/**
 * Share of a suku's score lost for each separate piece of ink more or fewer than the reference has.
 * Aksara are built from distinct shapes: this catches missing sandhangan, and teaches not to lift
 * the pen where the letter is one stroke.
 */
const val PIECE_PENALTY = 0.1f

// Scores are relative to neat writing (see Baselines.kt), so 1 is typical neat writing, not a maximum.
const val MIRIP_MIN = 0.80f
const val LUMAYAN_MIN = 0.60f

enum class Rating { MIRIP, LUMAYAN, KURANG }

/** A black-and-white raster: `true` is ink. Row-major, `pixels.size == width * height`. */
class Ink(val width: Int, val height: Int, val pixels: BooleanArray) {
    init {
        require(pixels.size == width * height)
    }

    operator fun get(x: Int, y: Int) = x in 0 until width && y in 0 until height && pixels[y * width + x]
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
fun Ink.pieces(): Int = pieceLabels().max() + 1

/** For each pixel which piece of ink it belongs to, from 0; -1 where there is no ink. */
private fun Ink.pieceLabels(): IntArray {
    val label = IntArray(pixels.size) { -1 }
    val stack = ArrayDeque<Int>()
    var count = 0
    for (start in pixels.indices) {
        if (!pixels[start] || label[start] >= 0) continue
        label[start] = count
        stack.addLast(start)
        while (stack.isNotEmpty()) {
            val i = stack.removeLast()
            val x = i % width; val y = i / width
            for (dy in -1..1) for (dx in -1..1) {
                val j = (y + dy) * width + x + dx
                if (this[x + dx, y + dy] && label[j] < 0) { label[j] = count; stack.addLast(j) }
            }
        }
        count++
    }
    return label
}

/** A piece of ink is part of the base letter when it covers at least this share of it. */
private const val BASE_PIECE = 0.1f

/** Less of the base letter than this found in the suku (cakra changes its place): don't judge the letter. */
private const val BASE_FOUND = 0.9f

/** The pieces of this suku that hold its bare [letter] (same canvas), marks joined to it included; `null` if it isn't clearly there. */
private fun Ink.basePieces(letter: Ink): Ink? {
    val label = pieceLabels()
    val overlap = IntArray(label.max() + 1)
    for (i in pixels.indices) if (pixels[i] && letter.pixels[i]) overlap[label[i]]++
    val size = letter.pixels.count { it }
    val base = overlap.map { it >= BASE_PIECE * size }
    if (size == 0 || overlap.filterIndexed { k, _ -> base[k] }.sum() < BASE_FOUND * size) return null
    return Ink(width, height, BooleanArray(pixels.size) { pixels[it] && base[label[it]] })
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

/** Centre and spread of x, y pairs; [g] is the radius of gyration (root mean square distance from the centre). */
internal class Moments(p: FloatArray) {
    val cx: Float
    val cy: Float
    val sx: Float
    val sy: Float
    val g: Float

    init {
        val n = p.size / 2
        var mx = 0.0; var my = 0.0
        for (i in 0 until n) { mx += p[2 * i]; my += p[2 * i + 1] }
        mx /= n; my /= n
        var xx = 0.0; var yy = 0.0
        for (i in 0 until n) { val dx = p[2 * i] - mx; val dy = p[2 * i + 1] - my; xx += dx * dx; yy += dy * dy }
        cx = mx.toFloat(); cy = my.toFloat()
        sx = sqrt(xx / n).toFloat(); sy = sqrt(yy / n).toFloat()
        g = sqrt((xx + yy) / n).toFloat()
    }
}

/** Neighbours within this distance (em) decide which way a reference line runs at a point. */
private const val DIRECTION_RADIUS = 0.08f

/**
 * One suku ([text]: a letter with its sandhangan and pasangan) to compare with, from its [ink] at
 * [REFERENCE_EM]. [letter] is the bare letter drawn at its place in [ink]; without it the letter isn't checked.
 */
class Reference(val text: String, ink: Ink, letter: Ink? = null) {
    private val line = ink.thinned()
    internal val points = line.points().also { for (i in it.indices) it[i] /= REFERENCE_EM }

    /** For each of [points] whether it belongs to the base letter; `null` when that isn't known. */
    private val inBase = letter?.let { ink.basePieces(it) }?.let { base -> line.pixels.indices.filter { line.pixels[it] }.map { base.pixels[it] } }
    internal val angles = FloatArray(points.size / 2) { angleAt(it) }
    internal val pieces = ink.pieces()
    private val moments = Moments(points)

    /** Direction of the line at point [i] (principal axis of its neighbours); NaN where there are too few. */
    private fun angleAt(i: Int): Float {
        val near = (0 until points.size / 2).filter {
            hypot(points[2 * it] - points[2 * i], points[2 * it + 1] - points[2 * i + 1]) <= DIRECTION_RADIUS
        }
        if (near.size < 3) return Float.NaN
        val mx = near.map { points[2 * it] }.average(); val my = near.map { points[2 * it + 1] }.average()
        var xx = 0.0; var yy = 0.0; var xy = 0.0
        for (k in near) { val dx = points[2 * k] - mx; val dy = points[2 * k + 1] - my; xx += dx * dx; yy += dy * dy; xy += dx * dy }
        return (atan2(2 * xy, xx - yy) / 2).toFloat()
    }

    /** Points of [strokes] moved and scaled onto this suku by centre and spread, with the scale; `null` when there is nothing to scale (a lone dot). */
    private fun align(strokes: List<PenPath>): Pair<FloatArray, Float>? {
        val user = FloatArray(strokes.sumOf { it.points.size })
        var at = 0
        for (s in strokes) {
            s.points.copyInto(user, at)
            at += s.points.size
        }
        if (user.isEmpty() || points.isEmpty()) return null
        val m = Moments(user)
        if (m.g == 0f) return null
        val scale = moments.g / m.g
        // Letters may be written somewhat wider or taller than the font draws them.
        val kx = scale * (moments.sx / max(m.sx, 1e-6f) / scale).coerceIn(0.75f, 1.33f)
        val ky = scale * (moments.sy / max(m.sy, 1e-6f) / scale).coerceIn(0.75f, 1.33f)
        for (i in 0 until user.size / 2) {
            user[2 * i] = (user[2 * i] - m.cx) * kx + moments.cx
            user[2 * i + 1] = (user[2 * i + 1] - m.cy) * ky + moments.cy
        }
        return user to scale
    }

    /**
     * Compares [strokes] with this suku: once aligned they are scored by the mean distance from each
     * line to the other and by how parallel the lines run there, both ways.
     */
    internal fun fit(strokes: List<PenPath>): Fit? {
        val (user, scale) = align(strokes) ?: return null
        val userAngles = FloatArray(user.size / 2)
        var at = 0
        for (s in strokes) {
            s.angles.copyInto(userAngles, at)
            at += s.angles.size
        }
        val recall = Nearest(points, angles, user, userAngles)
        val precision = Nearest(user, userAngles, points, angles)
        val near = harmonic(exp(-recall.distance / SIGMA), exp(-precision.distance / SIGMA))
        val parallel = harmonic(recall.parallel, precision.parallel)
        return Fit(1 / scale, near * (2 * parallel - 1).coerceAtLeast(0f)) // unrelated lines are about 0.64 parallel
    }

    /** The [strokes] that draw the base letter: mostly nearest to that part once aligned. `null` when the letter can't be judged. */
    internal fun baseStrokes(strokes: List<PenPath>): List<PenPath>? {
        if (inBase == null) return null
        val (user, _) = align(strokes) ?: return null
        var at = 0
        return strokes.filter { s ->
            val n = s.angles.size
            val hits = (at until at + n).count { inBase[nearest(user[2 * it], user[2 * it + 1])] }
            at += n
            2 * hits > n
        }.ifEmpty { strokes }
    }

    private fun nearest(x: Float, y: Float) = inBase!!.indices.minBy {
        val dx = points[2 * it] - x; val dy = points[2 * it + 1] - y
        dx * dx + dy * dy
    }
}

/** [size] is the writer's em in canvas pixels, [shape] the likeness from 0 to 1. */
internal class Fit(val size: Float, val shape: Float)

private fun harmonic(a: Float, b: Float) = if (a + b > 0) 2 * a * b / (a + b) else 0f

/** Mean over the points of [from] of the distance to the nearest point of [to], and of |cos| of the angle between the lines there. */
private class Nearest(from: FloatArray, fromAngles: FloatArray, to: FloatArray, toAngles: FloatArray) {
    val distance: Float
    val parallel: Float

    init {
        var sum = 0.0; var cosSum = 0.0; var cosCount = 0
        for (i in fromAngles.indices) {
            var best = Float.MAX_VALUE; var bestAt = 0
            for (j in toAngles.indices) {
                val dx = from[2 * i] - to[2 * j]; val dy = from[2 * i + 1] - to[2 * j + 1]
                val d = dx * dx + dy * dy
                if (d < best) { best = d; bestAt = j }
            }
            sum += sqrt(best)
            val c = abs(cos(fromAngles[i] - toAngles[bestAt]))
            if (!c.isNaN()) { cosSum += c; cosCount++ }
        }
        distance = (sum / fromAngles.size).toFloat()
        parallel = if (cosCount == 0) 0f else (cosSum / cosCount).toFloat()
    }
}

fun rate(score: Float) = when {
    score >= MIRIP_MIN -> Rating.MIRIP
    score >= LUMAYAN_MIN -> Rating.LUMAYAN
    else -> Rating.KURANG
}
