package com.algieba.njawani.write

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import com.algieba.njawani.R
import kotlin.math.ceil

/** The reference is drawn at [REFERENCE_EM], the unit the scorer's tolerance is measured in. */
private const val REFERENCE_TEXT_SIZE = REFERENCE_EM

/** Every suku of each of the aksara [lines], drawn with the app's aksara font. */
fun renderReference(context: Context, lines: List<String>): List<List<Reference>> {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = REFERENCE_TEXT_SIZE
        typeface = ResourcesCompat.getFont(context, R.font.nykngayogyan)
    }
    return lines.map { line -> clusters(line).map { reference(paint, it) } }
}

private fun reference(paint: Paint, suku: String): Reference {
    val metrics = paint.fontMetrics
    val pad = REFERENCE_TEXT_SIZE / 4 // marks can reach past the font's own metrics
    val w = (ceil(paint.measureText(suku)) + 2 * pad).toInt().coerceAtLeast(1)
    val h = (ceil(metrics.descent - metrics.ascent) + 2 * pad).toInt().coerceAtLeast(1)
    fun ink(text: String, x: Float) = draw(w, h) { it.drawText(text, x, pad - metrics.ascent, paint) }
    // Taling and dirga mure come after the letter in the text but are drawn before it.
    val before = suku.firstOrNull { it in "\uA9BA\uA9BB" }?.let { paint.measureText(it.toString()) } ?: 0f
    return Reference(suku, ink(suku, pad), ink(suku.take(1), pad + before))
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
