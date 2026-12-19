package com.algieba.njawani

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.algieba.njawani.camera.CameraScreen
import com.algieba.njawani.camera.CameraViewModel
import com.algieba.njawani.capture.CapturePreviewScreen
import com.algieba.njawani.gallery.GalleryScreen
import com.algieba.njawani.gallery.PhotoScreen
import com.algieba.njawani.home.HomeScreen
import kotlinx.serialization.Serializable

@Serializable object Home
@Serializable object Camera
@Serializable object Gallery
@Serializable data class Photo(val uri: String)

@Composable
fun NjawaniNavHost() {
    val nav = rememberNavController()
    NavHost(nav, startDestination = Home) {
        composable<Home> {
            HomeScreen(
                onCamera = { nav.navigate(Camera) },
                onGallery = { nav.navigate(Gallery) },
                onOpen = { nav.navigate(Photo(it.toString())) },
            )
        }
        composable<Camera> {
            // Scoped to this destination: the model is released when the camera is left.
            val viewModel: CameraViewModel = viewModel()
            val photo by viewModel.captured.collectAsStateWithLifecycle()
            photo?.let {
                CapturePreviewScreen(
                    it,
                    onDiscard = viewModel::discardCapture,
                    // Back from the gallery then goes home, not to the camera.
                    onSaved = { nav.navigate(Gallery) { popUpTo<Home>() } },
                )
            } ?: CameraScreen()
        }
        composable<Gallery> {
            GalleryScreen(onOpen = { nav.navigate(Photo(it.toString())) })
        }
        composable<Photo> { entry ->
            PhotoScreen(entry.toRoute<Photo>().uri.toUri(), onBack = { nav.popBackStack() }, onDone = { nav.popBackStack() })
        }
    }
}
