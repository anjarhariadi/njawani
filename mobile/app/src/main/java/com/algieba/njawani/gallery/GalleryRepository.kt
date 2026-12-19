package com.algieba.njawani.gallery

import android.app.RecoverableSecurityException
import android.content.ContentUris
import android.content.Context
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Images the app saved in Pictures/Njawani, newest first. */
suspend fun loadGalleryImages(context: Context): List<Uri> = withContext(Dispatchers.IO) {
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
            buildList { while (cursor.moveToNext()) add(ContentUris.withAppendedId(collection, cursor.getLong(0))) }
        } ?: emptyList()
    } catch (e: SecurityException) {
        emptyList() // API ≤ 28 without the storage permission: nothing readable yet
    }
}

/** The detected object's Latin name saved with [uri] by `saveToGallery`, or null (older images). */
suspend fun loadLatinName(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    try {
        context.contentResolver.query(uri, arrayOf(MediaStore.Images.Media.DESCRIPTION), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }
    } catch (e: SecurityException) {
        null
    }
}

/**
 * Deletes [uri]. Returns null when it is gone. Returns an [IntentSender] when the system must
 * ask the user first (images the app no longer owns, e.g. after a reinstall): launch it, and on
 * RESULT_OK the image is deleted (API 30+) or [deleteImage] must be called again (API 29).
 */
fun deleteImage(context: Context, uri: Uri): IntentSender? {
    val resolver = context.contentResolver
    return try {
        resolver.delete(uri, null, null)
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
