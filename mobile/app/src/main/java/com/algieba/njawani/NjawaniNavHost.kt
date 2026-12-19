package com.algieba.njawani

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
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
import com.algieba.njawani.home.ProfileScreen
import kotlinx.serialization.Serializable

@Serializable object Home
@Serializable object Camera
@Serializable object Gallery
@Serializable object Profile
@Serializable data class Photo(val uri: String)

@Composable
fun NjawaniNavHost() {
    val nav = rememberNavController()
    val current = nav.currentBackStackEntryAsState().value?.destination
    // Zero insets: each screen handles the system bars itself (edge to edge).
    Scaffold(contentWindowInsets = WindowInsets(0), bottomBar = {
        // The bar is only on the three main pages.
        val tabs = listOf(
            Triple(Home, R.string.nav_home, Icons.Filled.Home),
            Triple(Gallery, R.string.nav_gallery, null),
            Triple(Profile, R.string.nav_profile, Icons.Filled.AccountCircle),
        )
        if (tabs.any { current?.hasRoute(it.first::class) == true }) {
            NavigationBar {
                tabs.forEach { (route, title, icon) ->
                    NavigationBarItem(
                        selected = current?.hasRoute(route::class) == true,
                        onClick = {
                            if (route == Home) {
                                // Home is the base of the stack: just pop back to it (no state to restore).
                                nav.popBackStack(Home, inclusive = false)
                            } else {
                                nav.navigate(route) {
                                    popUpTo<Home> { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = { if (icon != null) Icon(icon, null) else Icon(painterResource(R.drawable.ic_gallery), null) },
                        label = { Text(stringResource(title)) },
                    )
                }
            }
        }
    }) { padding ->
    NavHost(nav, startDestination = Home, modifier = Modifier.padding(padding)) {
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
            val capture by viewModel.captured.collectAsStateWithLifecycle()
            capture?.let {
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
        composable<Profile> { ProfileScreen() }
        composable<Photo> { entry ->
            PhotoScreen(entry.toRoute<Photo>().uri.toUri(), onBack = { nav.popBackStack() }, onDone = { nav.popBackStack() })
        }
    }
    }
}
