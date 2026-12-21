package com.algieba.njawani.scoring

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import com.algieba.njawani.model.Rating

class SimilarityTest {
    private val reference = Reference("u", draw(u, side = 50f, thick = 6f))

    private fun shape(ref: Reference, strokes: List<List<Offset>>) =
        ref.fit(strokes.map { penPath(it, 4f) })?.shape ?: 0f

    @Test
    fun sameShapeAtAnyPlaceAndSizeScoresHigh() {
        assertTrue(shape(reference, strokes(u, 100f)) > 0.6f)
        assertEquals(shape(reference, strokes(u, 100f)), shape(reference, strokes(u, 300f, ox = 90f, oy = 40f)), 0.05f)
    }

    @Test
    fun somewhatWiderShapeStillFitsButASquashedOneDoesNot() {
        assertTrue(shape(reference, strokes(u, 125f, 100f)) > 0.6f)
        assertTrue(shape(reference, strokes(u, 400f, 100f)) < 0.4f)
    }

    @Test
    fun otherShapesScoreLow() {
        assertTrue(shape(reference, strokes(plus, 100f)) < 0.2f)
        assertTrue(shape(reference, strokes(zig, 100f)) < 0.3f)
    }

    @Test
    fun loneDotHasNothingToCompare() {
        assertEquals(null, reference.fit(listOf(penPath(strokes(u, 100f)[0].take(1), 4f))))
    }

    @Test
    fun thinningLeavesOnePixelWideLine() {
        val bar = Ink(100, 40, BooleanArray(100 * 40) { it / 100 in 10..29 && it % 100 in 10..89 })
        val line = bar.thinned()
        assertTrue(line.pixels.count { it } in 40..90)
        for (x in 30..70) assertEquals(1, (0 until 40).count { line[x, it] })
    }

    @Test
    fun piecesCountsSeparateShapes() {
        assertEquals(0, Ink(10, 10, BooleanArray(100)).pieces())
        assertEquals(1, draw(u, 100f, 12f).pieces())
        // Diagonal neighbours are one piece.
        assertEquals(1, Ink(3, 3, BooleanArray(9) { it == 0 || it == 4 || it == 8 }).pieces())
        assertEquals(2, Ink(3, 1, booleanArrayOf(true, false, true)).pieces())
    }

    @Test
    fun ratingThresholds() {
        assertEquals(Rating.MIRIP, rate(MIRIP_MIN))
        assertEquals(Rating.LUMAYAN, rate(MIRIP_MIN - 0.01f))
        assertEquals(Rating.LUMAYAN, rate(LUMAYAN_MIN))
        assertEquals(Rating.KURANG, rate(LUMAYAN_MIN - 0.01f))
    }
}
