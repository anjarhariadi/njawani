package com.algieba.njawani.model

enum class Rating { MIRIP, LUMAYAN, KURANG }

/** What the dialog shows: suku that look like another letter, and other suku to work on. Both empty for [Rating.MIRIP]. */
data class WriteResult(val rating: Rating, val wrong: List<String>, val weak: List<String>)
