package com.algieba.njawani.capture

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.algieba.njawani.detection.Label
import com.algieba.njawani.gallery.saveLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val FOLDER = "Njawani"

/**
 * Saves [bitmap] as a JPEG in Pictures/Njawani through MediaStore and returns its Uri.
 * [label], the detected object, is remembered with [saveLabel] for the cards.
 * On API 24–28 this needs WRITE_EXTERNAL_STORAGE granted; on 29+ it needs nothing.
 */
suspend fun saveToGallery(context: Context, bitmap: Bitmap, label: Label? = null): Uri = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    val name = "Njawani_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".jpg"
    val values = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, name)
        put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/$FOLDER")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        } else {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), FOLDER)
            dir.mkdirs()
            @Suppress("DEPRECATION") // no RELATIVE_PATH before API 29
            put(MediaStore.MediaColumns.DATA, File(dir, name).absolutePath)
        }
    }
    val uri = checkNotNull(resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)) {
        "MediaStore insert failed"
    }
    try {
        val out = checkNotNull(resolver.openOutputStream(uri)) { "cannot open $uri" }
        out.use { check(bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it)) { "JPEG encode failed" } }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        }
        if (label != null) saveLabel(context, uri, label)
        uri
    } catch (e: Exception) {
        resolver.delete(uri, null, null) // don't leave a broken entry behind
        throw e
    }
}
