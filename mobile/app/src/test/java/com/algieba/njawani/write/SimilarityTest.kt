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
    fun thickAndThinPenScoreAlike() {
        // Thinning removes the pen width, so a fat copy is as good as a thin one.
        val thin = similarity(reference, draw(u, side = 100f, thick = 4f))
        val fat = similarity(reference, draw(u, side = 100f, thick = 24f))
        assertEquals(thin, fat, 0.05f)
    }

    @Test
    fun thinningLeavesOnePixelWideLine() {
        val bar = Ink(100, 40, BooleanArray(100 * 40) { it / 100 in 10..29 && it % 100 in 10..89 })
        val line = bar.thinned()
        assertTrue(line.pixels.count { it } in 40..90)
        for (x in 30..70) assertEquals(1, (0 until 40).count { line[x, it] })
    }

    @Test
    fun strayDotBarelyMatters() {
        // The old bounding-box normalization rescaled everything when a dot landed far away.
        val mine = withDot(draw(u, side = 100f, thick = 12f))
        assertEquals(Rating.MIRIP, rate(similarity(reference, mine)))
    }

    @Test
    fun eachExtraOrMissingPieceCostsThePenalty() {
        val dotted = withDot(reference)
        assertEquals(2, dotted.pieces())
        assertEquals(1f, similarity(dotted, dotted), 1e-6f) // same pieces: no penalty
        assertTrue(similarity(reference, dotted) <= 1f - PIECE_PENALTY) // one extra
        assertTrue(similarity(dotted, reference) <= 1f - PIECE_PENALTY) // one missing
        assertTrue(similarity(reference, withDot(dotted, 270)) <= 1f - 2 * PIECE_PENALTY)
    }

    @Test
    fun piecesCountsSeparateShapes() {
        assertEquals(0, Ink(10, 10, BooleanArray(100)).pieces())
        assertEquals(1, reference.pieces())
        // Diagonal neighbours are one piece.
        assertEquals(1, Ink(3, 3, BooleanArray(9) { it == 0 || it == 4 || it == 8 }).pieces())
        assertEquals(2, Ink(3, 1, booleanArrayOf(true, false, true)).pieces())
    }

    private fun withDot(ink: Ink, at: Int = 250) = Ink(ink.width, ink.height, BooleanArray(ink.pixels.size) { i ->
        ink.pixels[i] || (i / ink.width in at..at + 5 && i % ink.width in at..at + 5)
    })

    @Test
    fun ratingThresholds() {
        assertEquals(Rating.MIRIP, rate(MIRIP_MIN))
        assertEquals(Rating.LUMAYAN, rate(MIRIP_MIN - 0.01f))
        assertEquals(Rating.LUMAYAN, rate(LUMAYAN_MIN))
        assertEquals(Rating.KURANG, rate(LUMAYAN_MIN - 0.01f))
    }
}
