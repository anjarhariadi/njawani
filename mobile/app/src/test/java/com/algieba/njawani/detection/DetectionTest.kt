package com.algieba.njawani.detection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DetectionTest {
    private val labels = listOf(
        Label(0, "manungsa", "ꦩꦤꦸꦁꦱ"),
        Label(1, "sepeda", "ꦱꦼꦥꦺꦣ"),
        Label(2, "???", "???"),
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

    @Test
    fun toViewCropsWiderView() {
        // 3:4 portrait frame in a 300x300 view: scaled to 300x400, 50 px cut top and bottom.
        val box = Box(0f, 0f, 1f, 0.5f).toView(frameWidth = 480, frameHeight = 640, viewWidth = 300f, viewHeight = 300f)
        assertEquals(Box(0f, -50f, 300f, 150f), box)
    }

    @Test
    fun toViewCropsTallerView() {
        // 4:3 landscape frame in a 300x600 view: scaled to 800x600, 250 px cut left and right.
        val box = Box(0.5f, 0f, 1f, 1f).toView(frameWidth = 640, frameHeight = 480, viewWidth = 300f, viewHeight = 600f)
        assertEquals(Box(150f, 0f, 550f, 600f), box)
    }

    @Test
    fun toViewSameAspectIsPlainScale() {
        val box = Box(0.25f, 0.25f, 0.75f, 0.75f).toView(640, 480, 320f, 240f)
        assertEquals(Box(80f, 60f, 240f, 180f), box)
    }
}
