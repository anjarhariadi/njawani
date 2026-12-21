package com.algieba.njawani.ui

import androidx.compose.animation.AnimatedContentTransitionScope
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
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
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
import kotlinx.serialization.Serializable
import com.algieba.njawani.R
import com.algieba.njawani.ui.camera.CameraScreen
import com.algieba.njawani.ui.camera.CameraViewModel
import com.algieba.njawani.ui.capture.CapturePreviewScreen
import com.algieba.njawani.ui.gallery.GalleryScreen
import com.algieba.njawani.ui.gallery.PhotoScreen
import com.algieba.njawani.ui.home.HomeScreen
import com.algieba.njawani.ui.profile.ProfileScreen
import com.algieba.njawani.ui.write.WriteScreen

@Serializable object Home
@Serializable object Camera
@Serializable object Gallery
@Serializable object Profile
@Serializable data class Photo(val uri: String)
@Serializable data class Write(val latin: String, val aksara: String)

private val Start = AnimatedContentTransitionScope.SlideDirection.Start
private val End = AnimatedContentTransitionScope.SlideDirection.End

// Bottom bar order, left to right.
private val tabRoutes = listOf(Home::class, Gallery::class, Profile::class)

private fun NavDestination.tabIndex() = tabRoutes.indexOfFirst { hasRoute(it) }

/** Between two tabs: toward the right tab slides left, toward the left tab slides right. Otherwise [default]. */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.slideDirection(
    default: AnimatedContentTransitionScope.SlideDirection,
): AnimatedContentTransitionScope.SlideDirection {
    val from = initialState.destination.tabIndex()
    val to = targetState.destination.tabIndex()
    return if (from < 0 || to < 0) default else if (to > from) Start else End
}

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
    NavHost(
        nav,
        startDestination = Home,
        modifier = Modifier.padding(padding),
        // Slide instead of the default fade: forward moves left, back moves right; between tabs it follows the tab order.
        enterTransition = { slideIntoContainer(slideDirection(Start)) },
        exitTransition = { slideOutOfContainer(slideDirection(Start)) },
        popEnterTransition = { slideIntoContainer(slideDirection(End)) },
        popExitTransition = { slideOutOfContainer(slideDirection(End)) },
    ) {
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
                    onWrite = { nav.navigate(Write(it.latin, it.aksara)) },
                )
            } ?: CameraScreen()
        }
        composable<Gallery> {
            GalleryScreen(onOpen = { nav.navigate(Photo(it.toString())) })
        }
        composable<Profile> { ProfileScreen() }
        composable<Photo> { entry ->
            PhotoScreen(entry.toRoute<Photo>().uri.toUri(), onBack = { nav.popBackStack() },
                onDone = { nav.popBackStack() },
                onWrite = { nav.navigate(Write(it.latin, it.aksara)) },
            )
        }
        composable<Write> { entry ->
            val route = entry.toRoute<Write>()
            WriteScreen(route.latin, route.aksara, onBack = { nav.popBackStack() })
        }
    }
    }
}
