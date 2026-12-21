package com.algieba.njawani.gallery

import android.net.Uri
import com.algieba.njawani.detection.Label

/** A saved image and the object detected in it ([label] is null when it kept none). */
data class GalleryImage(val uri: Uri, val label: Label?)

/** What `saveToGallery` stores for each image (see LabelStore). Neither name contains `|`. */
fun formatDescription(label: Label) = "${label.latin}|${label.aksara}"

/** Inverse of [formatDescription]; null when either name is missing. */
fun parseDescription(description: String?): Label? {
    val parts = description?.split('|', limit = 2) ?: return null
    return if (parts.size == 2 && parts.none { it.isBlank() }) Label(parts[0], parts[1]) else null
}
