package com.algieba.njawani.model

/** A rectangle. Detections hold it normalized (0–1) to the upright frame. */
data class Box(val left: Float, val top: Float, val right: Float, val bottom: Float)

data class Detection(val box: Box, val label: Label, val score: Float)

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
