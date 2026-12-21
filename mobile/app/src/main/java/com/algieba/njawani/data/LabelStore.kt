package com.algieba.njawani.data

import android.net.Uri
import android.content.Context
import androidx.core.content.edit
import android.content.ContentUris
import com.algieba.njawani.model.Label

// MediaStore ignores custom metadata on recent Android (DESCRIPTION, TITLE, AUTHOR were all dropped on
// a test device), so the label of each saved image lives here, keyed by its MediaStore id.
// shortcut: lost if app data is cleared or the app is reinstalled, and stale ids are only removed
// when the app deletes the image; move the label into the JPEG's EXIF if that matters.
private fun prefs(context: Context) = context.getSharedPreferences("image_labels", Context.MODE_PRIVATE)

fun saveLabel(context: Context, uri: Uri, label: Label) =
    prefs(context).edit { putString(ContentUris.parseId(uri).toString(), formatDescription(label)) }

fun removeLabel(context: Context, uri: Uri) = prefs(context).edit { remove(ContentUris.parseId(uri).toString()) }

/** The saved label of the image with MediaStore [id], or null. */
fun savedLabel(context: Context, id: Long): Label? = parseDescription(prefs(context).getString(id.toString(), null))

/** What `saveToGallery` stores for each image (see LabelStore). Neither name contains `|`. */
fun formatDescription(label: Label) = "${label.latin}|${label.aksara}"

/** Inverse of [formatDescription]; null when either name is missing. */
fun parseDescription(description: String?): Label? {
    val parts = description?.split('|', limit = 2) ?: return null
    return if (parts.size == 2 && parts.none { it.isBlank() }) Label(parts[0], parts[1]) else null
}
