package com.algieba.njawani.write

import android.content.Context
import android.content.pm.ApplicationInfo
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private const val TAG = "WriteViewModel"

/** Holds the user's strokes (canvas pixels) and the last rating; survives rotation. */
class WriteViewModel : ViewModel() {
    /** One list of points per stroke; a one-point stroke is a dot. */
    val strokes = mutableStateListOf<List<Offset>>()

    /** Set after Nilai; `null` while writing or once the dialog is dismissed. */
    var rating by mutableStateOf<Rating?>(null)
        private set

    private var canvasSize = IntSize.Zero

    /**
     * Strokes are in pixels, so a canvas that changes size (rotation) would misplace them.
     * shortcut: the drawing is cleared then, scale it with the canvas if that annoys users.
     */
    fun onCanvasSize(size: IntSize) {
        if (canvasSize != IntSize.Zero && canvasSize != size) strokes.clear()
        canvasSize = size
    }

    fun startStroke(point: Offset) {
        strokes.add(listOf(point))
    }

    fun extendStroke(point: Offset) {
        if (strokes.isNotEmpty()) strokes[strokes.lastIndex] = strokes.last() + point
    }

    fun undo() {
        strokes.removeLastOrNull()
    }

    fun clear() {
        strokes.clear()
        rating = null
    }

    fun dismissRating() {
        rating = null
    }

    /** Scores the drawing against the aksara [lines]. [penWidth] (px) must be the width the canvas draws with. */
    fun evaluate(context: Context, latin: String, lines: List<String>, penWidth: Float) {
        val size = canvasSize
        val drawn = strokes.toList()
        if (size == IntSize.Zero) return
        val app = context.applicationContext
        viewModelScope.launch {
            val score = withContext(Dispatchers.Default) {
                similarityByLine(
                    renderReference(app, lines),
                    renderStrokes(drawn, size.width, size.height, penWidth),
                    bandHeight(size.height.toFloat(), lines.size),
                )
            }
            Log.d(TAG, "score %.3f".format(score)) // for tuning the thresholds on a device
            rating = rate(score)
            if ((app.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
                withContext(Dispatchers.IO) { saveSample(app, latin, lines, drawn, size, penWidth, score) }
            }
        }
    }
}

/**
 * Debug builds only: keeps every rated drawing as JSON in `files/strokes/`, to tune the scorer on
 * real handwriting (docs/plan/write-feature-plan.md §8). Fetch with
 * `adb exec-out run-as com.algieba.njawani tar c files/strokes | tar x`.
 */
private fun saveSample(
    context: Context, latin: String, lines: List<String>, strokes: List<List<Offset>>,
    size: IntSize, penWidth: Float, score: Float,
) {
    val json = JSONObject()
        .put("latin", latin)
        .put("lines", JSONArray(lines))
        .put("width", size.width).put("height", size.height)
        .put("penWidth", penWidth.toDouble())
        .put("density", context.resources.displayMetrics.density.toDouble())
        .put("score", score.toDouble())
        // Each stroke is a flat [x0, y0, x1, y1, …] list in canvas pixels.
        .put("strokes", JSONArray(strokes.map { s -> JSONArray(s.flatMap { listOf(it.x.toDouble(), it.y.toDouble()) }) }))
    val dir = File(context.filesDir, "strokes").apply { mkdirs() }
    File(dir, "${System.currentTimeMillis()}_${latin.replace(' ', '_')}.json").writeText(json.toString())
}

