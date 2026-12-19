package com.algieba.njawani.detection

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class LabelsTest {
    // Unit tests run with the module directory as working directory.
    private val labels = File("src/main/assets/labels.csv").inputStream().use(::parseLabels)

    @Test
    fun has90RowsWithIdsInOrder() {
        assertEquals(90, labels.size)
        assertEquals((0..89).toList(), labels.map { it.id })
    }

    @Test
    fun firstRowIsPerson() {
        assertEquals(Label(0, "manungsa", "ꦩꦤꦸꦁꦱ"), labels[0])
    }

    @Test
    fun placeholderRowsKeepIdsAligned() {
        val placeholders = labels.filter { it.latin == "???" }.map { it.id }
        assertEquals(listOf(11, 25, 28, 29, 44, 65, 67, 68, 70, 82), placeholders)
    }

    @Test
    fun lastRowIsToothbrush() {
        assertEquals(Label(89, "sikat gigi", "ꦱꦶꦏꦠ꧀ꦒꦶꦒꦶ"), labels[89])
    }
}
