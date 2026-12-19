package com.algieba.njawani.capture

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import com.algieba.njawani.R
import com.algieba.njawani.detection.Detection
import com.algieba.njawani.ui.theme.Red

/**
 * Returns a copy of the upright [photo] with [detection]'s box and aksara label drawn on it
 * (the same look as the live overlay). The normalized box maps straight onto the photo,
 * since the analysis frame and the photo show the same 4:3 field of view.
 */
fun renderCapture(context: Context, photo: Bitmap, detection: Detection?): Bitmap {
    val out = createBitmap(photo.width, photo.height)
    val canvas = Canvas(out)
    canvas.drawBitmap(photo, 0f, 0f, null)
    if (detection == null) return out

    val w = out.width.toFloat()
    val h = out.height.toFloat()
    val unit = minOf(w, h) / 100f // sizes scale with the photo, not with pixels
    val box = detection.box
    val rect = RectF(box.left * w, box.top * h, box.right * w, box.bottom * h)
    val corner = 1.5f * unit

    val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Red.toArgb()
        style = Paint.Style.STROKE
        strokeWidth = 0.6f * unit
    }
    canvas.drawRoundRect(rect, corner, corner, boxPaint)

    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 6f * unit
        typeface = ResourcesCompat.getFont(context, R.font.nykngayogyan)
    }
    val padX = 2f * unit
    val padY = 0.8f * unit
    val metrics = textPaint.fontMetrics
    val tagW = textPaint.measureText(detection.label.aksara) + 2 * padX
    val tagH = metrics.descent - metrics.ascent + 2 * padY
    // Centred on the box, above it, kept inside the photo.
    val x = ((rect.left + rect.right) / 2 - tagW / 2).coerceIn(0f, (w - tagW).coerceAtLeast(0f))
    val y = (rect.top - tagH - 0.8f * unit).coerceIn(0f, (h - tagH).coerceAtLeast(0f))
    canvas.drawRoundRect(RectF(x, y, x + tagW, y + tagH), corner, corner, boxPaint.apply { style = Paint.Style.FILL })
    canvas.drawText(detection.label.aksara, x + padX, y + padY - metrics.ascent, textPaint)
    return out
}
