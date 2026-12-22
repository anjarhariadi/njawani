package com.algieba.njawani.data

import android.app.RecoverableSecurityException
import android.content.ContentUris
import android.content.Context
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.content.ContentValues
import android.graphics.Bitmap
import android.os.Environment
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.algieba.njawani.model.GalleryImage
import com.algieba.njawani.model.Label

private const val FOLDER = "Njawani"

/** Images the app saved in Pictures/Njawani, newest first, with the label each one kept (see LabelStore). */
suspend fun loadGalleryImages(context: Context): List<GalleryImage> = withContext(Dispatchers.IO) {
    val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    // RELATIVE_PATH only exists from API 29; before that match the file path.
    @Suppress("DEPRECATION")
    val (column, pattern) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        MediaStore.MediaColumns.RELATIVE_PATH to "Pictures/Njawani/%"
    } else {
        MediaStore.MediaColumns.DATA to "%/Pictures/Njawani/%"
    }
    try {
        context.contentResolver.query(
            collection,
            arrayOf(MediaStore.Images.Media._ID),
            "$column LIKE ?",
            arrayOf(pattern),
            "${MediaStore.Images.Media.DATE_ADDED} DESC, ${MediaStore.Images.Media._ID} DESC",
        )?.use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(0)
                    add(GalleryImage(ContentUris.withAppendedId(collection, id), savedLabel(context, id)))
                }
            }
        } ?: emptyList()
    } catch (e: SecurityException) {
        emptyList() // API ≤ 28 without the storage permission: nothing readable yet
    }
}

/**
 * Deletes [uri]. Returns null when it is gone. Returns an [IntentSender] when the system must
 * ask the user first (images the app no longer owns, e.g. after a reinstall): launch it, and on
 * RESULT_OK the image is deleted (API 30+) or [deleteImage] must be called again (API 29).
 */
suspend fun deleteImage(context: Context, uri: Uri): IntentSender? = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    try {
        resolver.delete(uri, null, null)
        removeLabel(context, uri)
        null
    } catch (e: SecurityException) {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R ->
                MediaStore.createDeleteRequest(resolver, listOf(uri)).intentSender
            Build.VERSION.SDK_INT == Build.VERSION_CODES.Q && e is RecoverableSecurityException ->
                e.userAction.actionIntent.intentSender
            else -> throw e
        }
    }
}

/**
 * Saves [bitmap] as a JPEG in Pictures/Njawani through MediaStore and returns its Uri.
 * [label], the detected object, is remembered with [saveLabel] for the cards.
 * On API 24–28 this needs WRITE_EXTERNAL_STORAGE granted; on 29+ it needs nothing.
 */
suspend fun saveToGallery(context: Context, bitmap: Bitmap, label: Label): Uri = withContext(Dispatchers.IO) {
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
        saveLabel(context, uri, label)
        uri
    } catch (e: Exception) {
        resolver.delete(uri, null, null) // don't leave a broken entry behind
        throw e
    }
}
