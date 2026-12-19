package com.algieba.njawani.detection

import android.content.Context
import java.io.InputStream

/** One model class. [id] is the model's 0-based class id; unused COCO ids have latin = "???". */
data class Label(val id: Int, val latin: String, val aksara: String)

fun loadLabels(context: Context, asset: String = "labels.csv"): List<Label> =
    context.assets.open(asset).use(::parseLabels)

/** Parses `id,latin,aksara` rows (with header). Fields never contain commas, so no quoting. */
fun parseLabels(input: InputStream): List<Label> =
    input.bufferedReader().lineSequence()
        .drop(1)
        .filter { it.isNotBlank() }
        .mapIndexed { index, line ->
            val (id, latin, aksara) = line.split(',', limit = 3)
            check(id.toInt() == index) { "labels: expected id $index, got $id" }
            Label(index, latin, aksara)
        }
        .toList()
