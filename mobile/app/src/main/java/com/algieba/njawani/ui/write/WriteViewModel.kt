package com.algieba.njawani.ui.write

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
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import com.algieba.njawani.ml.LetterRecognizer
import com.algieba.njawani.model.WriteResult
import com.algieba.njawani.scoring.SukuScore
import com.algieba.njawani.scoring.renderReference
import com.algieba.njawani.scoring.scoreWriting
import com.algieba.njawani.scoring.wordScore
import com.algieba.njawani.scoring.writeResult

private const val TAG = "WriteViewModel"

/** Holds the user's strokes (canvas pixels) and the last result; survives rotation. */
class WriteViewModel : ViewModel() {
    /** One list of points per stroke; a one-point stroke is a dot. */
    val strokes = mutableStateListOf<List<Offset>>()

    /** Set after Nilai; `null` while writing or once the dialog is dismissed. */
    var result by mutableStateOf<WriteResult?>(null)
        private set

    /** The running evaluation; cancelled when the drawing changes, so no result shows for an old drawing. */
    private var scoring: Job? = null

    var canvasSize = IntSize.Zero
        private set

    /**
     * Strokes are in pixels, so a canvas that changes size (rotation) would misplace them.
     * shortcut: the drawing is cleared then, scale it with the canvas if that annoys users.
     */
    fun onCanvasSize(size: IntSize) {
        if (canvasSize != IntSize.Zero && canvasSize != size) {
            scoring?.cancel()
            strokes.clear()
        }
        canvasSize = size
    }

    fun startStroke(point: Offset) {
        scoring?.cancel()
        strokes.add(listOf(point))
    }

    fun extendStroke(point: Offset) {
        if (strokes.isNotEmpty()) strokes[strokes.lastIndex] = strokes.last() + point
    }

    fun undo() {
        scoring?.cancel()
        strokes.removeLastOrNull()
    }

    fun clear() {
        scoring?.cancel()
        strokes.clear()
        result = null
    }

    fun dismissResult() {
        result = null
    }

    /** Scores the drawing against the aksara [lines]. [penWidth] (px) must be the width the canvas draws with. */
    fun evaluate(context: Context, latin: String, lines: List<String>, penWidth: Float) {
        val size = canvasSize
        val drawn = strokes.toList()
        if (size == IntSize.Zero || scoring?.isActive == true) return
        val app = context.applicationContext
        scoring = viewModelScope.launch {
            val scores = withContext(Dispatchers.Default) {
                LetterRecognizer(app).use { scoreWriting(renderReference(app, lines), drawn, size.height.toFloat(), penWidth, it::recognize) }
            }
            val score = wordScore(scores.map { it.score })
            Log.d(TAG, "score %.3f %s".format(score, scores)) // for tuning the thresholds on a device
            result = writeResult(scores)
            if ((app.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
                withContext(Dispatchers.IO) { saveSample(app, latin, lines, drawn, size, penWidth, score, scores) }
            }
        }
    }
}

/**
 * Debug builds only: keeps every rated drawing as JSON in `files/strokes/`, to tune the scorer on
 * real handwriting (docs/plan/write-feature-plan.md §9). Fetch with
 * `adb exec-out run-as com.algieba.njawani tar c files/strokes | tar x`.
 */
private fun saveSample(
    context: Context, latin: String, lines: List<String>, strokes: List<List<Offset>>,
    size: IntSize, penWidth: Float, score: Float, scores: List<SukuScore>,
) {
    val json = drawingJson(context, latin, lines, strokes, size, penWidth)
        .put("score", score.toDouble())
        .put("suku", JSONArray(scores.map { JSONArray(listOf(it.text, it.score.toDouble(), it.wrongLetter)) }))
    val dir = File(context.filesDir, "strokes").apply { mkdirs() }
    File(dir, "${System.currentTimeMillis()}_${latin.replace(' ', '_')}.json").writeText(json.toString())
}

/** A drawing and what it depicts, in the format the experiment scripts read. */
internal fun drawingJson(
    context: Context, latin: String, lines: List<String>, strokes: List<List<Offset>>, size: IntSize, penWidth: Float,
): JSONObject = JSONObject()
    .put("latin", latin)
    .put("lines", JSONArray(lines))
    .put("width", size.width).put("height", size.height)
    .put("penWidth", penWidth.toDouble())
    .put("density", context.resources.displayMetrics.density.toDouble())
    // Each stroke is a flat [x0, y0, x1, y1, …] list in canvas pixels.
    .put("strokes", JSONArray(strokes.map { s -> JSONArray(s.flatMap { listOf(it.x.toDouble(), it.y.toDouble()) }) }))
