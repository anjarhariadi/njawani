package com.algieba.njawani.ml

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import com.algieba.njawani.model.Box
import com.algieba.njawani.model.Label

class ParseDetectionsTest {
    private val labels = listOf(
        Label("manungsa", "ꦩꦤꦸꦁꦱ"),
        Label("sepeda", "ꦱꦼꦥꦺꦣ"),
        Label("???", "???"),
    )

    private fun parse(scores: FloatArray, classes: FloatArray, count: Int = scores.size) =
        parseDetections(
            scores = scores,
            boxes = Array(scores.size) { floatArrayOf(0.1f, 0.2f, 0.5f, 0.6f) },
            classes = classes,
            count = count,
            labels = labels,
        )

    @Test
    fun mapsYxBoxToLeftTopRightBottom() {
        val d = parse(floatArrayOf(0.9f), floatArrayOf(0f)).single()
        assertEquals(Box(left = 0.2f, top = 0.1f, right = 0.6f, bottom = 0.5f), d.box)
        assertEquals("manungsa", d.label.latin)
        assertEquals(0.9f, d.score)
    }

    @Test
    fun dropsBelowThresholdAndKeepsAtThreshold() {
        val result = parse(floatArrayOf(0.37f, SCORE_THRESHOLD), floatArrayOf(0f, 1f))
        assertEquals(listOf("sepeda"), result.map { it.label.latin })
    }

    @Test
    fun nothingAboveThresholdIsEmpty() {
        assertTrue(parse(floatArrayOf(0.1f), floatArrayOf(0f)).isEmpty())
    }

    @Test
    fun dropsPlaceholderAndOutOfRangeClasses() {
        assertTrue(parse(floatArrayOf(0.9f, 0.9f), floatArrayOf(2f, 99f)).isEmpty())
    }

    @Test
    fun respectsCountAndSortsByScore() {
        val result = parse(floatArrayOf(0.5f, 0.8f, 0.9f), floatArrayOf(0f, 1f, 0f), count = 2)
        assertEquals(listOf(0.8f, 0.5f), result.map { it.score })
    }

    @Test
    fun clampsBoxToUnitRange() {
        val d = parseDetections(
            floatArrayOf(0.9f), arrayOf(floatArrayOf(-0.1f, -0.2f, 1.1f, 1.2f)),
            floatArrayOf(0f), 1, labels,
        ).single()
        assertEquals(Box(0f, 0f, 1f, 1f), d.box)
    }
}
