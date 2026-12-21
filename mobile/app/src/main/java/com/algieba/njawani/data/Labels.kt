package com.algieba.njawani.data

import android.content.Context
import java.io.InputStream
import com.algieba.njawani.model.Label

/** One label per model class; the position is the 0-based class id. */
fun loadLabels(context: Context): List<Label> =
    context.assets.open("labels.csv").use(::parseLabels)

/** Parses `id,latin,aksara` rows (with header). Fields never contain commas, so no quoting. */
fun parseLabels(input: InputStream): List<Label> =
    input.bufferedReader().lineSequence()
        .drop(1)
        .filter { it.isNotBlank() }
        .mapIndexed { index, line ->
            val (id, latin, aksara) = line.split(',', limit = 3)
            check(id.toInt() == index) { "labels: expected id $index, got $id" }
            Label(latin, aksara)
        }
        .toList()
