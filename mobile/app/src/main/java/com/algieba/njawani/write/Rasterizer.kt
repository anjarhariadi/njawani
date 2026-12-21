package com.algieba.njawani.write

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import com.algieba.njawani.R
import kotlin.math.ceil

/** Text size used to draw the reference. Only the stroke thickness relative to the glyph matters, not this. */
private const val REFERENCE_TEXT_SIZE = 200f

/** Each of the aksara [lines] drawn with the app's aksara font, as ink (one [Ink] per line). */
fun renderReference(context: Context, lines: List<String>): List<Ink> = lines.map { renderLine(context, it) }

private fun renderLine(context: Context, text: String): Ink {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = REFERENCE_TEXT_SIZE
        typeface = ResourcesCompat.getFont(context, R.font.nykngayogyan)
    }
    val metrics = paint.fontMetrics
    val pad = REFERENCE_TEXT_SIZE / 4 // marks can reach past the font's own metrics
    val w = (ceil(paint.measureText(text)) + 2 * pad).toInt().coerceAtLeast(1)
    val h = (ceil(metrics.descent - metrics.ascent) + 2 * pad).toInt().coerceAtLeast(1)
    return draw(w, h) { it.drawText(text, pad, pad - metrics.ascent, paint) }
}

/**
 * The user's [strokes] (point lists in canvas pixels) drawn up to [penWidth] pixels wide, with the
 * same tapered ends as the canvas, on a [width]×[height] canvas.
 */
fun renderStrokes(strokes: List<List<Offset>>, width: Int, height: Int, penWidth: Float): Ink {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    return draw(width.coerceAtLeast(1), height.coerceAtLeast(1)) { canvas ->
        for (points in strokes) {
            val segments = taperedSegments(points, penWidth)
            if (segments.isEmpty()) {
                // A tap (or a stroke that never moved) is a dot.
                paint.style = Paint.Style.FILL
                canvas.drawCircle(points[0].x, points[0].y, penWidth / 2, paint)
            } else {
                paint.style = Paint.Style.STROKE
                for (s in segments) {
                    paint.strokeWidth = s.width
                    canvas.drawLine(s.from.x, s.from.y, s.to.x, s.to.y, paint)
                }
            }
        }
    }
}

/** Runs [block] on a blank canvas and reads back which pixels got more than half covered. */
private fun draw(width: Int, height: Int, block: (Canvas) -> Unit): Ink {
    val bitmap = createBitmap(width, height, Bitmap.Config.ALPHA_8)
    block(Canvas(bitmap))
    val argb = IntArray(width * height)
    bitmap.getPixels(argb, 0, width, 0, 0, width, height)
    bitmap.recycle()
    return Ink(width, height, BooleanArray(argb.size) { (argb[it] ushr 24) > 127 })
}
