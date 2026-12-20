package com.algieba.njawani.write

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

// Starting guesses: tune on a device with real handwriting (docs/write-feature-plan.md §6).
/** Side of the square grid both drawings are scaled to before comparing. */
const val GRID_SIZE = 64

/** How far (in grid pixels) ink may be from the other drawing and still count as matching. */
const val TOLERANCE = 2

const val MIRIP_MIN = 0.80f
const val LUMAYAN_MIN = 0.62f

enum class Rating { MIRIP, LUMAYAN, KURANG }

/** A black-and-white raster: `true` is ink. Row-major, `pixels.size == width * height`. */
class Ink(val width: Int, val height: Int, val pixels: BooleanArray) {
    init {
        require(pixels.size == width * height)
    }

    operator fun get(x: Int, y: Int) = x in 0 until width && y in 0 until height && pixels[y * width + x]

    val isEmpty get() = pixels.none { it }
}

/**
 * Crops to the ink's bounding box and scales it to fit a [size]×[size] grid, centred. The
 * aspect ratio is kept, so position and size don't matter but a squashed shape stays squashed.
 */
fun Ink.normalized(size: Int = GRID_SIZE): Ink {
    var left = width; var top = height; var right = -1; var bottom = -1
    for (y in 0 until height) for (x in 0 until width) if (pixels[y * width + x]) {
        left = min(left, x); right = max(right, x)
        top = min(top, y); bottom = max(bottom, y)
    }
    if (right < 0) return Ink(size, size, BooleanArray(size * size))

    val w = right - left + 1
    val h = bottom - top + 1
    val scale = size.toFloat() / max(w, h)
    val offX = (size - w * scale) / 2
    val offY = (size - h * scale) / 2
    val out = BooleanArray(size * size)
    for (y in 0 until size) for (x in 0 until size) {
        // The block of source pixels this grid pixel covers (at least one), so thin strokes survive shrinking.
        val sx0 = floor((x - offX) / scale).toInt()
        val sx1 = max(sx0 + 1, ceil((x + 1 - offX) / scale).toInt())
        val sy0 = floor((y - offY) / scale).toInt()
        val sy1 = max(sy0 + 1, ceil((y + 1 - offY) / scale).toInt())
        out[y * size + x] = (max(sy0, 0) until min(sy1, h)).any { sy ->
            (max(sx0, 0) until min(sx1, w)).any { sx -> this[left + sx, top + sy] }
        }
    }
    return Ink(size, size, out)
}

/** Grows the ink by [radius] pixels (a disc). */
fun Ink.dilated(radius: Int): Ink {
    val out = BooleanArray(pixels.size)
    for (y in 0 until height) for (x in 0 until width) if (pixels[y * width + x]) {
        for (dy in -radius..radius) for (dx in -radius..radius) {
            val nx = x + dx
            val ny = y + dy
            if (dx * dx + dy * dy <= radius * radius && nx in 0 until width && ny in 0 until height) {
                out[ny * width + nx] = true
            }
        }
    }
    return Ink(width, height, out)
}

/**
 * How alike two drawings are, 0 to 1: the F-score of how much of [reference] the [drawing]
 * covers (recall) and how much of the drawing lies on the reference (precision), each within
 * [TOLERANCE], each corrected for chance overlap. Either may be empty (then 0). Order and direction of strokes are ignored.
 */
fun similarity(reference: Ink, drawing: Ink, tolerance: Int = TOLERANCE, grid: Int = GRID_SIZE): Float {
    if (reference.isEmpty || drawing.isEmpty) return 0f
    val ref = reference.normalized(grid)
    val draw = drawing.normalized(grid)
    val nearRef = ref.dilated(tolerance)
    val nearDraw = draw.dilated(tolerance)
    val recall = ref.pixels.indices.count { ref.pixels[it] && nearDraw.pixels[it] }.toFloat() / ref.pixels.count { it }
    val precision = draw.pixels.indices.count { draw.pixels[it] && nearRef.pixels[it] }.toFloat() / draw.pixels.count { it }

    // Dense scripts overlap by luck: a scribble that covers most of the box "covers" any word.
    // So each rate is measured above the rate expected by chance, inside the box both drawings span.
    val box = ref.pixels.indices.filter { ref.pixels[it] || draw.pixels[it] }.let { ink ->
        val xs = ink.map { it % grid }; val ys = ink.map { it / grid }
        (ys.min()..ys.max()).flatMap { y -> (xs.min()..xs.max()).map { x -> y * grid + x } }
    }
    fun aboveChance(rate: Float, near: Ink): Float {
        val chance = box.count { near.pixels[it] }.toFloat() / box.size
        return if (chance >= 1f) 0f else ((rate - chance) / (1 - chance)).coerceAtLeast(0f)
    }
    val r = aboveChance(recall, nearDraw)
    val p = aboveChance(precision, nearRef)
    return if (r + p == 0f) 0f else 2 * r * p / (r + p)
}

fun rate(score: Float) = when {
    score >= MIRIP_MIN -> Rating.MIRIP
    score >= LUMAYAN_MIN -> Rating.LUMAYAN
    else -> Rating.KURANG
}
