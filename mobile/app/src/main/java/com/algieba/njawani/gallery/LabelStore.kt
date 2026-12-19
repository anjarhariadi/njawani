package com.algieba.njawani.gallery

import android.content.Context
import android.net.Uri
import androidx.core.content.edit
import android.content.ContentUris
import com.algieba.njawani.detection.Label

// MediaStore ignores custom metadata on recent Android (DESCRIPTION, TITLE, AUTHOR were all dropped on
// a test device), so the label of each saved image lives here, keyed by its MediaStore id.
// shortcut: lost if app data is cleared or the app is reinstalled, and stale ids are only removed
// when the app deletes the image; move the label into the JPEG's EXIF if that matters.
private fun prefs(context: Context) = context.getSharedPreferences("image_labels", Context.MODE_PRIVATE)

fun saveLabel(context: Context, uri: Uri, label: Label) =
    prefs(context).edit { putString(ContentUris.parseId(uri).toString(), formatDescription(label.latin, label.aksara)) }

fun removeLabel(context: Context, uri: Uri) = prefs(context).edit { remove(ContentUris.parseId(uri).toString()) }

/** The saved description for the image with MediaStore [id], or null. */
fun savedLabel(context: Context, id: Long): String? = prefs(context).getString(id.toString(), null)
