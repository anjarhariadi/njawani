package com.algieba.njawani.write

import androidx.compose.ui.geometry.Offset
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

// Looks only; tune by eye. The ends narrow like a brush stroke, closer to the aksara font.
/** Width at the very ends of a stroke, as a fraction of the full width. */
const val TAPER_MIN = 0.2f

/** Length over which the ends narrow, in pen widths (shorter strokes narrow over half their length). */
const val TAPER_LENGTH = 3f

/** One piece of a stroke: a round-capped line [width] pixels wide. */
data class PenSegment(val from: Offset, val to: Offset, val width: Float)

/**
 * Cuts a stroke through [points] into short [PenSegment]s that are [maxWidth] wide in the middle and
 * narrow toward both ends. Empty when the points don't move (a dot: draw a circle instead).
 * The canvas and the scorer both draw these, so what the user sees is what gets rated.
 */
fun taperedSegments(points: List<Offset>, maxWidth: Float): List<PenSegment> {
    if (points.size < 2) return emptyList()
    // Resample so segments are short, which keeps the width change smooth even for fast, sparse input.
    val step = maxWidth / 3
    val path = mutableListOf(points[0])
    for (i in 1 until points.size) {
        val a = points[i - 1]; val b = points[i]
        val n = ceil(hypot(b.x - a.x, b.y - a.y) / step).toInt()
        for (k in 1..n) path += Offset(a.x + (b.x - a.x) * k / n, a.y + (b.y - a.y) * k / n)
    }
    val along = FloatArray(path.size)
    for (i in 1 until path.size) along[i] = along[i - 1] + hypot(path[i].x - path[i - 1].x, path[i].y - path[i - 1].y)
    val total = along.last()
    if (total == 0f) return emptyList()

    val taper = min(total / 2, TAPER_LENGTH * maxWidth)
    fun widthAt(s: Float): Float {
        val t = (min(s, total - s) / taper).coerceIn(0f, 1f)
        return maxWidth * (TAPER_MIN + (1 - TAPER_MIN) * t * t * (3 - 2 * t)) // smoothstep
    }
    return (1 until path.size).filter { path[it] != path[it - 1] }.map {
        PenSegment(path[it - 1], path[it], widthAt((along[it - 1] + along[it]) / 2))
    }
}
