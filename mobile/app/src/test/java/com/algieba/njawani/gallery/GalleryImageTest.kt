package com.algieba.njawani.gallery

import com.algieba.njawani.detection.Label
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GalleryImageTest {
    @Test fun roundTrip() {
        val label = Label("sepeda", "ꦱꦼꦥꦺꦣ")
        assertEquals(label, parseDescription(formatDescription(label)))
    }

    /** Photos already on users' phones have their label stored this way. */
    @Test fun readsStoredFormat() {
        assertEquals(Label("sepeda", "ꦱꦼꦥꦺꦣ"), parseDescription("sepeda|ꦱꦼꦥꦺꦣ"))
    }

    @Test fun missingOrIncomplete() {
        for (text in listOf(null, "", "sepeda", "sepeda|", "|ꦱꦼꦥꦺꦣ")) assertNull(parseDescription(text))
    }
}
