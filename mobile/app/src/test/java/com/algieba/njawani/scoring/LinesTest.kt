package com.algieba.njawani.scoring

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LinesTest {
    private val manungsa = "ꦩꦤꦸꦁꦱ"
    private val tasRansel = "ꦠꦱ꧀ꦫꦤ꧀ꦱꦼꦭ꧀"
    private val sarungTanganBisbol = "ꦱꦫꦸꦁꦠꦔꦤ꧀ꦧꦶꦱ꧀ꦧꦺꦴꦭ꧀" // 17 characters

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
    fun canvasGrowsWithTheLinesAndMarkRowsAreNarrower() {
        // A band keeps its height for 1 to 3 lines; more lines share the whole space.
        for (lines in 1..3) assertEquals(100f, bandHeight(300f * canvasFraction(lines), lines), 1e-4f)
        assertEquals(75f, bandHeight(300f * canvasFraction(4), 4), 1e-4f)
        val row = middleRow(100f, 100f)
        assertTrue(row.start - 100f < row.endInclusive - row.start) // upper sub-row < middle
        assertEquals(100f + 100f - row.endInclusive, row.start - 100f, 1e-4f) // symmetric
    }
}
