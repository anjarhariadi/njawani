package com.algieba.njawani.ml

import com.algieba.njawani.model.Box
import com.algieba.njawani.model.Detection
import com.algieba.njawani.model.Label

/** The original app's threshold, kept for the thesis. */
const val SCORE_THRESHOLD = 0.38f

/**
 * Turns one image's raw SSD outputs into detections, best first. [boxes] rows are
 * `[ymin, xmin, ymax, xmax]`, [classes] are 0-based class ids stored as floats.
 * Drops results below [SCORE_THRESHOLD] and unused (`???`) classes.
 */
fun parseDetections(
    scores: FloatArray,
    boxes: Array<FloatArray>,
    classes: FloatArray,
    count: Int,
    labels: List<Label>,
): List<Detection> =
    (0 until minOf(count, scores.size)).mapNotNull { i ->
        val label = labels.getOrNull(classes[i].toInt())
        if (label == null || label.latin == "???" || scores[i] < SCORE_THRESHOLD) return@mapNotNull null
        val (ymin, xmin, ymax, xmax) = boxes[i].map { it.coerceIn(0f, 1f) }
        Detection(Box(xmin, ymin, xmax, ymax), label, scores[i])
    }.sortedByDescending { it.score }
