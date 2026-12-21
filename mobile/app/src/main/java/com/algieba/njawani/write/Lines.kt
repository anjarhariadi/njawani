package com.algieba.njawani.write

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

/** Most aksara characters (Unicode code points) on one line; longer words are split evenly over more lines. */
const val MAX_PER_LINE = 8

/**
 * Splits [text] into aksara clusters: a letter with its vowel signs and marks, plus a pasangan
 * (a letter after a pangkon, drawn under the one before it). Lines must never break inside one.
 */
fun clusters(text: String): List<String> {
    val out = mutableListOf<StringBuilder>()
    for (ch in text) {
        val type = Character.getType(ch)
        val isMark = type == Character.NON_SPACING_MARK.toInt() || type == Character.COMBINING_SPACING_MARK.toInt() ||
            type == Character.ENCLOSING_MARK.toInt()
        if (out.isNotEmpty() && (isMark || out.last().last() == PANGKON)) out.last().append(ch) else out += StringBuilder().append(ch)
    }
    return out.map { it.toString() }
}

private const val PANGKON = '꧀'

/** Aksara has no spaces, so long words are cut into as few, evenly long lines as [maxPerLine] allows. */
fun breakIntoLines(text: String, maxPerLine: Int = MAX_PER_LINE): List<String> {
    val total = text.length
    val count = ceil(total.toFloat() / maxPerLine).toInt()
    if (count <= 1) return listOf(text)
    val lines = mutableListOf<StringBuilder>()
    var line = StringBuilder()
    var done = 0
    for (cluster in clusters(text)) {
        // Close the line before this cluster when stopping lands nearer the even split than taking it.
        val ideal = (lines.size + 1) * total.toFloat() / count
        if (lines.size + 1 < count && line.isNotEmpty() && abs(done - ideal) <= abs(done + cluster.length - ideal)) {
            lines += line
            line = StringBuilder()
        }
        line.append(cluster)
        done += cluster.length
    }
    if (line.isNotEmpty()) lines += line
    return lines.map { it.toString() }
}

/** One guide band is this fraction (1/n) of the space for the canvas, unless there are more lines than that. */
const val MIN_BANDS = 3

/** Height of the upper and lower sub-rows (marks and pasangan) relative to the middle one, which is 1. */
const val MARK_ROW = 0.8f

/** How much of the available height the canvas takes: one band per line, so it grows with the word. */
fun canvasFraction(lines: Int) = lines.toFloat() / max(lines, MIN_BANDS)

/** Height of one guide band (a line: marks row, aksara row, pasangan row) on a canvas [canvasHeight] tall. */
fun bandHeight(canvasHeight: Float, lines: Int) = canvasHeight / lines

/** The middle (aksara) sub-row of a band of [bandHeight] starting at [top]: top and bottom y. */
fun middleRow(top: Float, bandHeight: Float): ClosedFloatingPointRange<Float> {
    val mark = bandHeight * MARK_ROW / (2 * MARK_ROW + 1)
    return (top + mark)..(top + bandHeight - mark)
}

/**
 * Cuts [this] drawing into [count] lines at the guide band edges, top to bottom (the last line
 * also takes everything below). A line the user left empty scores 0.
 */
fun Ink.splitIntoLines(count: Int, bandHeight: Float): List<Ink> {
    val edges = listOf(0) + (1 until count).map { (it * bandHeight).roundToInt().coerceIn(0, height) } + height
    return (0 until count).map { i ->
        Ink(width, edges[i + 1] - edges[i], pixels.copyOfRange(edges[i] * width, edges[i + 1] * width))
    }
}

/** Mean similarity of each reference line to the matching guide band of [drawing]. */
fun similarityByLine(references: List<Ink>, drawing: Ink, bandHeight: Float): Float {
    if (references.size == 1) return similarity(references[0], drawing)
    val lines = drawing.splitIntoLines(references.size, bandHeight)
    return references.indices.map { similarity(references[it], lines[it]) }.average().toFloat()
}
