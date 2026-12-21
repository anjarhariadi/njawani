package com.algieba.njawani.ui.write

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.algieba.njawani.scoring.bandHeight
import com.algieba.njawani.scoring.middleRow

/** Full width of the user's pen (the ends are narrower). The scorer uses it to tell which strokes touch. */
internal val PenWidth = 6.dp

private val PenColor = Color(0xFF1C1D31)

/** The drawing area with its guide bands, one per line. Strokes go to [viewModel]. */
@Composable
internal fun WritingCanvas(viewModel: WriteViewModel, lineCount: Int, penPx: Float, modifier: Modifier = Modifier) {
    val guide = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
    val divider = MaterialTheme.colorScheme.outlineVariant // same as the canvas border
    Canvas(
        modifier
            .clip(RoundedCornerShape(24.dp))
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), RoundedCornerShape(24.dp))
            .background(Color.White)
            .onSizeChanged(viewModel::onCanvasSize)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    viewModel.startStroke(down.position)
                    drag(down.id) { change ->
                        viewModel.extendStroke(change.position)
                        change.consume()
                    }
                }
            },
    ) {
        // Guide: the tinted row is where the aksara go, the white rows above and below are for marks and pasangan.
        val band = bandHeight(size.height, lineCount)
        for (i in 0 until lineCount) {
            val row = middleRow(i * band, band)
            drawRect(guide, Offset(0f, row.start), Size(size.width, row.endInclusive - row.start))
            if (i > 0) drawLine(divider, Offset(0f, i * band), Offset(size.width, i * band), strokeWidth = 1.dp.toPx())
        }
        for (points in viewModel.strokes) {
            val segments = taperedSegments(points, penPx)
            if (segments.isEmpty()) {
                drawCircle(PenColor, radius = penPx / 2, center = points[0])
            } else {
                for (seg in segments) drawLine(PenColor, seg.from, seg.to, seg.width, StrokeCap.Round)
            }
        }
    }
}
