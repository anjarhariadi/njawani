package com.algieba.njawani.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import com.algieba.njawani.model.Label

class LabelsTest {
    // Unit tests run with the module directory as working directory.
    private val labels = File("src/main/assets/labels.csv").inputStream().use(::parseLabels)

    @Test
    fun has90RowsWithIdsInOrder() { // parseLabels checks the order
        assertEquals(90, labels.size)
    }

    @Test
    fun firstRowIsPerson() {
        assertEquals(Label("manungsa", "ꦩꦤꦸꦁꦱ"), labels[0])
    }

    @Test
    fun placeholderRowsKeepIdsAligned() {
        val placeholders = labels.indices.filter { labels[it].latin == "???" }
        assertEquals(listOf(11, 25, 28, 29, 44, 65, 67, 68, 70, 82), placeholders)
    }

    @Test
    fun lastRowIsToothbrush() {
        assertEquals(Label("sikat gigi", "ꦱꦶꦏꦠ꧀ꦒꦶꦒꦶ"), labels[89])
    }
}
