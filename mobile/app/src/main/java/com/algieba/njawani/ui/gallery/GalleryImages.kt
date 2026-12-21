package com.algieba.njawani.ui.gallery

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.launch
import com.algieba.njawani.data.loadGalleryImages
import com.algieba.njawani.model.GalleryImage

/** The saved images, reloaded every time the screen resumes (so it is fresh after save or delete); null until first loaded. */
@Composable
fun rememberGalleryImages(): State<List<GalleryImage>?> {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val images = remember { mutableStateOf<List<GalleryImage>?>(null) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        scope.launch { images.value = loadGalleryImages(context) }
    }
    return images
}
