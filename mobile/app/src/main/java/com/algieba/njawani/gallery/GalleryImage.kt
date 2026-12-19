package com.algieba.njawani.gallery

import android.net.Uri

/** A saved image and the object detected in it ([latin] and [aksara] are null when it kept no label). */
data class GalleryImage(val uri: Uri, val latin: String?, val aksara: String?)

/** What `saveToGallery` stores for each image (see LabelStore). Neither name contains `|`. */
fun formatDescription(latin: String, aksara: String) = "$latin|$aksara"

/** Inverse of [formatDescription]; tolerates a missing or edited description. */
fun parseDescription(description: String?): Pair<String?, String?> {
    val parts = description?.split('|', limit = 2)?.map { it.trim().ifEmpty { null } } ?: return null to null
    return parts[0] to parts.getOrNull(1)
}
