package com.algieba.njawani.camera

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algieba.njawani.detection.toView
import com.algieba.njawani.ui.theme.AksaraFontFamily
import com.algieba.njawani.ui.theme.Red

/** Draws the detection box and its aksara label. Must be laid out exactly over the viewfinder. */
@Composable
fun DetectionOverlay(result: FrameResult?, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val color = Red // the old app's box color
    val style = TextStyle(fontFamily = AksaraFontFamily, fontSize = 28.sp, color = Color.White)
    Canvas(modifier) {
        val detection = result?.detection ?: return@Canvas
        val box = detection.box.toView(result.frameWidth, result.frameHeight, size.width, size.height)
        val corner = CornerRadius(8.dp.toPx())
        drawRoundRect(
            color,
            topLeft = Offset(box.left, box.top),
            size = Size(box.right - box.left, box.bottom - box.top),
            cornerRadius = corner,
            style = Stroke(3.dp.toPx()),
        )
        val text = measurer.measure(detection.label.aksara, style)
        val padX = 12.dp.toPx()
        val padY = 4.dp.toPx()
        val w = text.size.width + 2 * padX
        val h = text.size.height + 2 * padY
        // Centred on the box, above it, kept on screen.
        val x = ((box.left + box.right) / 2 - w / 2).coerceIn(0f, (size.width - w).coerceAtLeast(0f))
        val y = (box.top - h - 4.dp.toPx()).coerceIn(0f, (size.height - h).coerceAtLeast(0f))
        drawRoundRect(color, Offset(x, y), Size(w, h), corner)
        drawText(text, topLeft = Offset(x + padX, y + padY))
    }
}
