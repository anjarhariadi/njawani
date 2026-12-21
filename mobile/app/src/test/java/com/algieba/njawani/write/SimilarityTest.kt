package com.algieba.njawani.write

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SimilarityTest {
    private val reference = draw(u, side = 100f, thick = 12f)

    @Test
    fun identicalDrawingIsMirip() {
        val score = similarity(reference, reference)
        assertEquals(1f, score, 1e-6f)
        assertEquals(Rating.MIRIP, rate(score))
    }

    @Test
    fun movedAndScaledDrawingIsStillMirip() {
        val mine = draw(u, side = 220f, thick = 20f, ox = 40f, oy = 50f, w = 400, h = 500)
        assertEquals(Rating.MIRIP, rate(similarity(reference, mine)))
    }

    @Test
    fun emptyDrawingIsKurang() {
        val blank = Ink(100, 100, BooleanArray(100 * 100))
        assertEquals(0f, similarity(reference, blank), 0f)
        assertEquals(Rating.KURANG, rate(similarity(reference, blank)))
    }

    @Test
    fun differentShapeIsKurang() {
        assertEquals(Rating.KURANG, rate(similarity(reference, draw(plus, side = 100f, thick = 12f))))
        assertEquals(Rating.KURANG, rate(similarity(draw(zig, 100f, 12f), reference)))
    }

    @Test
    fun scribbleOverEverythingIsKurang() {
        // Covers all of the reference (recall 1) but almost none of it lies on the reference.
        val filled = Ink(100, 100, BooleanArray(100 * 100) { true })
        assertEquals(Rating.KURANG, rate(similarity(reference, filled)))
    }

    @Test
    fun squashedShapeIsKurang() {
        // Same U, but a quarter as tall: the aspect ratio is kept, so it no longer lines up.
        val flat = Ink(300, 300, BooleanArray(300 * 300) { i ->
            val x = i % 300 + .5f
            val y = i / 300 + .5f
            u.any { distance(x, (y - 20f) * 4f + 20f, it, 100f, 20f, 20f) <= 6f }
        })
        assertEquals(Rating.KURANG, rate(similarity(reference, flat)))
    }

    @Test
    fun thinStrokeSurvivesShrinking() {
        // A 1 px line on a big canvas must not vanish when scaled down to the grid.
        val line = Ink(1000, 1000, BooleanArray(1000 * 1000) { it / 1000 == 500 && it % 1000 in 100..900 })
        assertTrue(line.normalized().pixels.count { it } >= GRID_SIZE / 2)
    }

    @Test
    fun ratingThresholds() {
        assertEquals(Rating.MIRIP, rate(MIRIP_MIN))
        assertEquals(Rating.LUMAYAN, rate(MIRIP_MIN - 0.01f))
        assertEquals(Rating.LUMAYAN, rate(LUMAYAN_MIN))
        assertEquals(Rating.KURANG, rate(LUMAYAN_MIN - 0.01f))
    }
}
