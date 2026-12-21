package com.algieba.njawani.scoring

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import com.algieba.njawani.ml.LETTERS
import com.algieba.njawani.model.Rating
import com.algieba.njawani.model.WriteResult

class SukuTest {
    // Not real suku, so both use the general baseline.
    private val refU = Reference("u", draw(u, side = 50f, thick = 6f))
    private val refZ = Reference("z", draw(zig, side = 50f, thick = 6f))
    private val pen = 12f

    private fun score(lines: List<List<Reference>>, strokes: List<List<Offset>>, height: Float = 300f) =
        scoreWriting(lines, strokes, height, pen) { error("no letter to check") }

    @Test
    fun eachSukuGetsItsOwnStrokesWhateverTheSpacing() {
        for (gap in listOf(20f, 300f)) {
            val r = score(listOf(listOf(refU, refZ)), strokes(zig, 100f, ox = 120f + gap) + strokes(u, 100f, ox = 20f))
            assertEquals(listOf("u", "z"), r.map { it.text })
            assertTrue("$gap $r", r.all { it.score > 1f })
            assertEquals(WriteResult(Rating.MIRIP, emptyList(), emptyList()), writeResult(r))
        }
    }

    @Test
    fun onlyTheWrongSukuIsPointedOut() {
        val r = score(listOf(listOf(refU, refZ)), strokes(u, 100f) + strokes(plus, 100f, ox = 200f))
        assertEquals(listOf("z"), writeResult(r).weak)
        assertTrue(writeResult(r).rating != Rating.MIRIP)
    }

    @Test
    fun linesAreScoredInTheirOwnBand() {
        val lines = listOf(listOf(refU), listOf(refZ))
        val right = strokes(u, 100f, oy = 50f) + strokes(zig, 100f, oy = 350f)
        assertEquals(Rating.MIRIP, writeResult(score(lines, right, 600f)).rating)
        val sideBySide = strokes(u, 100f, oy = 50f) + strokes(zig, 100f, ox = 200f, oy = 50f)
        val r = score(lines, sideBySide, 600f)
        assertEquals(0f, r[1].score, 0f)
        assertEquals(Rating.KURANG, writeResult(r).rating)
    }

    @Test
    fun extraPieceCostsThePenalty() {
        val whole = strokes(u, 100f)
        // The same path, but the pen is lifted for longer than its width halfway along the bottom.
        val lifted = listOf(
            listOf(Offset(20f, 20f), Offset(20f, 120f), Offset(62f, 120f)),
            listOf(Offset(78f, 120f), Offset(120f, 120f), Offset(120f, 20f)),
        )
        val a = score(listOf(listOf(refU)), whole)[0].score
        val b = score(listOf(listOf(refU)), lifted)[0].score
        assertTrue("$a $b", b < a * (1 - PIECE_PENALTY) * 1.05f && b > a * 0.75f)
    }

    @Test
    fun emptyDotsAndScribblesAreKurangWithoutCrashing() {
        val lines = listOf(listOf(refU, refZ))
        val dot = listOf(Offset(50f, 50f))
        val scribble = List(40) { listOf(Offset(it * 7f, 20f), Offset(300f - it * 5f, 280f)) }
        for (s in listOf(emptyList(), listOf(dot), listOf(dot, dot), scribble)) {
            val r = writeResult(score(lines, s))
            assertEquals(Rating.KURANG, r.rating)
            assertEquals(listOf("u", "z"), r.weak)
        }
    }

    @Test
    fun oneBadSukuPullsTheWordDown() {
        assertEquals(0.375f, wordScore(listOf(1f, 1f, 1f, 0f)), 1e-6f)
        assertEquals(0f, wordScore(emptyList()), 0f)
    }

    @Test
    fun wrongLetterIsNeverMiripAndIsNamedApart() {
        val neat = SukuScore("a", 1.4f)
        assertEquals(WriteResult(Rating.LUMAYAN, listOf("b"), emptyList()), writeResult(listOf(neat, neat, neat, SukuScore("b", 0.4f, true))))
        assertEquals(Rating.KURANG, writeResult(listOf(SukuScore("b", 0.4f, true))).rating)
    }

    @Test
    fun neatWritingOfAnotherLetterIsCapped() {
        // "ꦥ" stands in for a letter: only its place in LETTERS matters here.
        val ink = draw(u, side = 50f, thick = 6f)
        val pa = Reference("ꦥ", ink, ink)
        fun result(seen: Char) = scoreWriting(listOf(listOf(pa)), strokes(u, 100f), 300f, pen) { image ->
            assertEquals(1600, image.size)
            FloatArray(LETTERS.length) { if (LETTERS[it] == seen) 1f else 0f }
        }.single()
        assertEquals(false, result('ꦥ').wrongLetter)
        assertTrue(result('ꦥ').score > 0.8f)
        assertEquals(SukuScore("ꦥ", 0.4f, true), result('ꦱ'))
    }
}
