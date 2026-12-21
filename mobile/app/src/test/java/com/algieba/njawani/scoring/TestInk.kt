package com.algieba.njawani.scoring

import androidx.compose.ui.geometry.Offset
import kotlin.math.hypot

/** A line segment in unit coordinates (0–1 across the shape). */
internal data class Seg(val x0: Float, val y0: Float, val x1: Float, val y1: Float)

internal val u = listOf(Seg(0f, 0f, 0f, 1f), Seg(0f, 1f, 1f, 1f), Seg(1f, 1f, 1f, 0f))
internal val plus = listOf(Seg(.5f, 0f, .5f, 1f), Seg(0f, .5f, 1f, .5f))
internal val zig = listOf(Seg(0f, 0f, 1f, 0f), Seg(1f, 0f, 0f, 1f), Seg(0f, 1f, 1f, 1f))

internal fun distance(px: Float, py: Float, s: Seg, side: Float, ox: Float, oy: Float): Float {
    val ax = ox + s.x0 * side; val ay = oy + s.y0 * side
    val bx = ox + s.x1 * side; val by = oy + s.y1 * side
    val len2 = (bx - ax) * (bx - ax) + (by - ay) * (by - ay)
    val t = (((px - ax) * (bx - ax) + (py - ay) * (by - ay)) / len2).coerceIn(0f, 1f)
    return hypot(px - (ax + t * (bx - ax)), py - (ay + t * (by - ay)))
}

/** Draws [shape] with a square bounding box of [side] pixels at ([ox], [oy]) on a [w]×[h] canvas. */
internal fun draw(
    shape: List<Seg>, side: Float, thick: Float,
    ox: Float = 20f, oy: Float = 20f, w: Int = 300, h: Int = 300,
) = Ink(w, h, BooleanArray(w * h) { i ->
    shape.any { distance(i % w + .5f, i / w + .5f, it, side, ox, oy) <= thick / 2 }
})

/** The same [shape] as finger strokes, one per run of joined segments, [w]×[h] pixels large. */
internal fun strokes(shape: List<Seg>, w: Float, h: Float = w, ox: Float = 20f, oy: Float = 20f): List<List<Offset>> {
    val out = mutableListOf<MutableList<Offset>>()
    for (s in shape) {
        val a = Offset(ox + s.x0 * w, oy + s.y0 * h); val b = Offset(ox + s.x1 * w, oy + s.y1 * h)
        if (out.lastOrNull()?.last() == a) out.last() += b else out += mutableListOf(a, b)
    }
    return out
}
