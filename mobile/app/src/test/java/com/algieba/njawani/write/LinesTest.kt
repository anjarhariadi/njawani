package com.algieba.njawani.write

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LinesTest {
    private val manungsa = "ꦩꦤꦸꦁꦱ"
    private val tasRansel = "ꦠꦱ꧀ꦫꦤ꧀ꦱꦼꦭ꧀"
    private val sarungTanganBisbol = "ꦱꦫꦸꦁꦠꦔꦤ꧀ꦧꦶꦱ꧀ꦧꦺꦴꦭ꧀" // 17 characters

    private fun both(a: Ink, b: Ink) = Ink(a.width, a.height, BooleanArray(a.pixels.size) { a.pixels[it] || b.pixels[it] })

    @Test
    fun clustersKeepVowelSignsAndPasanganWithTheirLetter() {
        assertEquals(listOf("ꦩ", "ꦤꦸꦁ", "ꦱ"), clusters(manungsa))
        // sa + pangkon + ra is one written unit (ra as pasangan), and so is na + pangkon + sa + e.
        assertEquals(listOf("ꦠ", "ꦱ꧀ꦫ", "ꦤ꧀ꦱꦼ", "ꦭ꧀"), clusters(tasRansel))
    }

    @Test
    fun shortWordStaysOnOneLine() {
        assertEquals(listOf(manungsa), breakIntoLines(manungsa))
    }

    @Test
    fun longWordIsSplitEvenlyWithoutBreakingAUnit() {
        val lines = breakIntoLines(sarungTanganBisbol)
        assertEquals(3, lines.size)
        assertEquals(sarungTanganBisbol, lines.joinToString(""))
        assertTrue(lines.all { it.length in 4..8 })
        // Only the last line may end in a pangkon: elsewhere it would split a pasangan from its letter.
        assertTrue(lines.dropLast(1).none { it.endsWith("꧀") })
    }

    @Test
    fun nineCharactersAlreadyNeedTwoLines() {
        assertEquals(2, breakIntoLines("ꦱꦫꦸꦁꦠꦔꦤ꧀ꦧꦶ").size)
    }

    @Test
    fun drawingIsCutAtTheGuideBandsNoMatterHowCloseTheLinesAre() {
        // Bands are 200 px tall; the lines are only ~20 px apart but sit on either side of the edge at 200.
        val top = draw(u, 70f, 12f, oy = 115f, h = 600)
        val bottom = draw(zig, 70f, 12f, oy = 215f, h = 600)
        val (a, b) = both(top, bottom).splitIntoLines(2, 200f)
        assertEquals(600, a.height + b.height)
        assertEquals(1f, similarity(top, a), 1e-6f)
        assertEquals(1f, similarity(bottom, b), 1e-6f)
    }

    @Test
    fun missingLinesAreEmpty() {
        val bands = draw(u, 100f, 12f, h = 600).splitIntoLines(3, 200f)
        assertEquals(3, bands.size)
        assertTrue(bands[1].isEmpty && bands[2].isEmpty)
        assertTrue(Ink(10, 600, BooleanArray(6000)).splitIntoLines(2, 200f).all { it.isEmpty })
    }

    @Test
    fun canvasGrowsWithTheLinesAndMarkRowsAreNarrower() {
        // A band keeps its height for 1 to 3 lines; more lines share the whole space.
        for (lines in 1..3) assertEquals(100f, bandHeight(300f * canvasFraction(lines), lines), 1e-4f)
        assertEquals(75f, bandHeight(300f * canvasFraction(4), 4), 1e-4f)
        val row = middleRow(100f, 100f)
        assertTrue(row.start - 100f < row.endInclusive - row.start) // upper sub-row < middle
        assertEquals(100f + 100f - row.endInclusive, row.start - 100f, 1e-4f) // symmetric
    }

    @Test
    fun twoLinesAtAnyScaleAndSpacingAreMirip() {
        val refs = listOf(draw(u, 100f, 12f), draw(zig, 100f, 12f))
        val mine = both(draw(u, 160f, 14f, oy = 30f, h = 800, w = 400), draw(zig, 160f, 14f, oy = 420f, h = 800, w = 400))
        assertEquals(Rating.MIRIP, rate(similarityByLine(refs, mine, 400f)))
    }

    @Test
    fun writingTwoLinesOnOneLineIsKurang() {
        val refs = listOf(draw(u, 100f, 12f), draw(zig, 100f, 12f))
        val sideBySide = both(draw(u, 100f, 12f, ox = 20f, w = 400, h = 600), draw(zig, 100f, 12f, ox = 200f, w = 400, h = 600))
        assertEquals(Rating.KURANG, rate(similarityByLine(refs, sideBySide, 200f)))
    }

    @Test
    fun oneLineReferenceBehavesAsBefore() {
        val ref = draw(u, 100f, 12f)
        assertEquals(similarity(ref, ref), similarityByLine(listOf(ref), ref, 100f), 0f)
    }
}
