package com.algieba.njawani.scoring

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.algieba.njawani.ml.LETTERS

class LettersTest {
    private fun probabilities(vararg p: Pair<Char, Float>) = FloatArray(LETTERS.length).also { for ((c, v) in p) it[LETTERS.indexOf(c)] = v }

    @Test
    fun onlyAClearlyLikelierLetterIsAnError() {
        assertFalse(isOtherLetter('ꦱ', probabilities('ꦱ' to 0.1f, 'ꦥ' to 0.9f)))
        assertTrue(isOtherLetter('ꦱ', probabilities('ꦱ' to 0.05f, 'ꦥ' to 0.9f)))
        assertFalse(isOtherLetter('ꦝ', probabilities('ꦣ' to 0.95f))) // written alike
        assertFalse(isOtherLetter('ꦄ', probabilities('ꦥ' to 1f))) // unknown to the model
    }

    @Test
    fun imageIsTheSameWhereverAndHoweverLargeTheLetterIs() {
        val a = letterImage(strokes(u, 100f).map { penPath(it, 3f) })
        val b = letterImage(strokes(u, 200f, ox = 70f).map { penPath(it, 6f) })
        for (i in a.indices) assertEquals(a[i], b[i], 1e-3f)
        assertTrue(a.max() > 0.5f && a.min() == 0f)
    }

    @Test
    fun marksAreLeftOutOfTheLetter() {
        val letter = draw(u, side = 50f, thick = 6f, oy = 60f)
        val mark = draw(plus, side = 16f, thick = 5f, ox = 37f, oy = 25f)
        val both = Ink(300, 300, BooleanArray(90000) { letter.pixels[it] || mark.pixels[it] })
        val base = strokes(u, 100f, oy = 120f).map { penPath(it, 3f) }
        val drawing = base + strokes(plus, 32f, ox = 54f, oy = 50f).map { penPath(it, 3f) }
        assertEquals(base, Reference("x", both, letter).baseStrokes(drawing))
        // The letter isn't where it should be: no judgement.
        assertNull(Reference("x", both, draw(u, side = 50f, thick = 6f, ox = 150f, oy = 150f)).baseStrokes(drawing))
        assertNull(Reference("x", both).baseStrokes(drawing))
    }
}
