package com.algieba.njawani.model

import org.junit.Assert.assertEquals
import org.junit.Test

class BoxTest {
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
