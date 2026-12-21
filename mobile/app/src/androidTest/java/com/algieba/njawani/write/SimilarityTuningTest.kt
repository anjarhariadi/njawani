package com.algieba.njawani.write

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.algieba.njawani.detection.loadLabels
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Not an assertion test: logs (tag `Tuning`) how the score separates a wobbly copy of a word
 * (a stand-in for a good learner) from other words, for several tolerances. Used to pick
 * TOLERANCE and the rating thresholds; real handwriting still has to confirm them.
 */
@RunWith(AndroidJUnit4::class)
class SimilarityTuningTest {
    private val app = InstrumentationRegistry.getInstrumentation().targetContext

    /** A hand-like copy: the glyph bent by a smooth random warp of [amp] (fraction of its size) and thickened by [grow] px. */
    private fun wobble(ink: Ink, amp: Float, grow: Int, rnd: Random): Ink {
        val a = amp * max(ink.width, ink.height)
        val f = max(ink.width, ink.height) * 0.12f
        val p1 = rnd.nextFloat() * 2 * PI.toFloat(); val p2 = rnd.nextFloat() * 2 * PI.toFloat()
        val out = BooleanArray(ink.pixels.size)
        for (y in 0 until ink.height) for (x in 0 until ink.width) {
            val sx = (x + a * sin(y / f + p1)).roundToInt()
            val sy = (y + a * sin(x / f + p2)).roundToInt()
            out[y * ink.width + x] = ink[sx, sy]
        }
        return Ink(ink.width, ink.height, out).let { if (grow > 0) it.dilated(grow) else it }
    }

    private fun pct(v: List<Float>, p: Float) = v.sorted()[((v.size - 1) * p).roundToInt()]

    @Test
    fun logScoreSeparation() {
        val labels = loadLabels(app).filter { it.latin != "???" }.take(40)
        val refs = labels.map { renderReference(app, listOf(it.aksara)).single() }
        val rnd = Random(1)
        val warped = listOf(0.025f, 0.04f, 0.06f).associateWith { amp -> refs.map { wobble(it, amp, 1, rnd) } }
        for (grid in listOf(64, 128, 192)) for (tol in 1..3) {
            val good = warped.map { (amp, list) ->
                val v = refs.indices.map { similarity(refs[it], list[it], tol, grid) }
                "amp$amp p10=%.2f".format(pct(v, .1f))
            }
            val wrong = refs.indices.flatMap { i -> (1..7).map { k -> similarity(refs[i], refs[(i + k * 5) % refs.size], tol, grid) } }
            val filled = refs.map { similarity(it, Ink(300, 300, BooleanArray(300 * 300) { true }), tol, grid) }
            Log.d("Tuning", "grid=$grid tol=$tol GOOD ${good.joinToString(" ")} | WRONG p90=%.2f p99=%.2f | FILLED max=%.2f".format(pct(wrong, .9f), pct(wrong, .99f), filled.max()))
        }
    }
}

