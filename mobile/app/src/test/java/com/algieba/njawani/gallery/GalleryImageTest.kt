package com.algieba.njawani.gallery

import org.junit.Assert.assertEquals
import org.junit.Test

class GalleryImageTest {
    @Test fun roundTrip() {
        assertEquals("sepeda" to "ꦱꦼꦥꦺꦣ", parseDescription(formatDescription("sepeda", "ꦱꦼꦥꦺꦣ")))
    }

    @Test fun missingOrBlankDescription() {
        assertEquals(null to null, parseDescription(null))
        assertEquals(null to null, parseDescription(""))
    }

    @Test fun latinOnlyOrEdited() {
        assertEquals("sepeda" to null, parseDescription("sepeda"))
        assertEquals("sepeda" to null, parseDescription("sepeda|"))
        assertEquals("a" to "b|c", parseDescription(" a | b|c"))
    }
}
