package com.algieba.njawani.detection

/** The original app's threshold, kept for the thesis. */
const val SCORE_THRESHOLD = 0.38f

/** A rectangle. Detections hold it normalized (0–1) to the upright frame. */
data class Box(val left: Float, val top: Float, val right: Float, val bottom: Float)

data class Detection(val box: Box, val label: Label, val score: Float)

/**
 * Turns one image's raw SSD outputs into detections, best first. [boxes] rows are
 * `[ymin, xmin, ymax, xmax]`, [classes] are 0-based class ids stored as floats.
 * Drops results below [threshold] and unused (`???`) classes.
 */
fun parseDetections(
    scores: FloatArray,
    boxes: Array<FloatArray>,
    classes: FloatArray,
    count: Int,
    labels: List<Label>,
    threshold: Float = SCORE_THRESHOLD,
): List<Detection> =
    (0 until minOf(count, scores.size)).mapNotNull { i ->
        val label = labels.getOrNull(classes[i].toInt())
        if (label == null || label.latin == "???" || scores[i] < threshold) return@mapNotNull null
        val (ymin, xmin, ymax, xmax) = boxes[i].map { it.coerceIn(0f, 1f) }
        Detection(Box(xmin, ymin, xmax, ymax), label, scores[i])
    }.sortedByDescending { it.score }

/**
 * Maps a normalized box to pixels of a view that shows a [frameWidth]×[frameHeight] upright
 * frame scaled to fill the view and centre-cropped (CameraX FILL_CENTER).
 */
fun Box.toView(frameWidth: Int, frameHeight: Int, viewWidth: Float, viewHeight: Float): Box {
    val scale = maxOf(viewWidth / frameWidth, viewHeight / frameHeight)
    val w = frameWidth * scale
    val h = frameHeight * scale
    val dx = (viewWidth - w) / 2
    val dy = (viewHeight - h) / 2
    return Box(left * w + dx, top * h + dy, right * w + dx, bottom * h + dy)
}
