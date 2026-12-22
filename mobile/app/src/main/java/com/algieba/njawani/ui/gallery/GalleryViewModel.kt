package com.algieba.njawani.ui.gallery

import android.app.Application
import android.content.ContentUris
import android.content.IntentSender
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.algieba.njawani.data.deleteImage
import com.algieba.njawani.data.loadGalleryImages
import com.algieba.njawani.data.savedLabel
import com.algieba.njawani.model.GalleryImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** How a delete ended, for the screen to act on. */
sealed interface DeleteResult {
    data object Deleted : DeleteResult
    data object Failed : DeleteResult

    /** The system must ask the user first: launch [sender]. */
    class NeedsConfirmation(val sender: IntentSender) : DeleteResult
}

/** Saved photos, for Home, the gallery and the single photo screen (each has its own instance). */
class GalleryViewModel(application: Application) : AndroidViewModel(application) {
    /** Newest first; null until first loaded. */
    var images by mutableStateOf<List<GalleryImage>?>(null)
        private set

    /** Set when [delete] ends, until [deleteResultHandled]. */
    var deleteResult by mutableStateOf<DeleteResult?>(null)
        private set

    private var deleting: Job? = null

    /** Call on every resume, so the list is fresh after a save or delete. */
    fun load() {
        viewModelScope.launch { images = loadGalleryImages(getApplication()) }
    }

    /** What was detected in the photo at [uri]; null for photos saved without one. */
    fun label(uri: Uri) = savedLabel(getApplication(), ContentUris.parseId(uri))

    fun delete(uri: Uri) {
        if (deleting?.isActive == true) return
        deleting = viewModelScope.launch {
            deleteResult = try {
                deleteImage(getApplication(), uri)?.let { DeleteResult.NeedsConfirmation(it) } ?: DeleteResult.Deleted
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "delete failed", e)
                DeleteResult.Failed
            }
        }
    }

    fun deleteResultHandled() {
        deleteResult = null
    }

    private companion object {
        const val TAG = "GalleryViewModel"
    }
}
