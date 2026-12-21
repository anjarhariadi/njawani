package com.algieba.njawani.ml

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.algieba.njawani.data.loadLabels
import com.algieba.njawani.model.Box

/**
 * Runs the real model. `person.jpg` is "Man walking down Rue Coquerez, Lille, 2026" by
 * DimiTalen, CC0 (Wikimedia Commons), scaled to 480x720.
 *
 * Reference from the host (ai-edge-litert, PIL bilinear resize, [-1, 1] input):
 * class 0, score 0.727, box l=0.385 t=0.610 r=0.476 b=0.802.
 */
@RunWith(AndroidJUnit4::class)
class SsdDetectorTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val app = instrumentation.targetContext
    private val detector = SsdDetector(app, loadLabels(app))
    private val photo: Bitmap = instrumentation.context.assets.open("person.jpg").use(BitmapFactory::decodeStream)

    @After
    fun tearDown() = detector.close()

    @Test
    fun readsInputSizeFromModel() {
        assertEquals(384, detector.inputSize)
    }

    @Test
    fun detectsPerson() {
        val top = detector.detect(photo).first()
        assertEquals("manungsa", top.label.latin)
        assertTrue("score ${top.score}", top.score > SCORE_THRESHOLD)
        assertBoxNearReference(top.box)
        assertTrue(detector.lastInferenceMs > 0f)
    }

    @Test
    fun undoesSensorRotation() {
        // A frame whose content is turned 90° counter-clockwise needs 90° clockwise to be upright.
        val sideways = Bitmap.createBitmap(
            photo, 0, 0, photo.width, photo.height, Matrix().apply { postRotate(-90f) }, true,
        )
        val top = detector.detect(sideways, rotationDegrees = 90).first()
        assertEquals("manungsa", top.label.latin)
        assertBoxNearReference(top.box)
    }

    private fun assertBoxNearReference(box: Box) {
        val tolerance = 0.03f // Android and PIL bilinear resizes differ slightly
        assertEquals(0.385f, box.left, tolerance)
        assertEquals(0.610f, box.top, tolerance)
        assertEquals(0.476f, box.right, tolerance)
        assertEquals(0.802f, box.bottom, tolerance)
    }
}
