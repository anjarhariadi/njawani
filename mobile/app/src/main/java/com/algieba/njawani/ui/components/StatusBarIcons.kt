package com.algieba.njawani.ui.components

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/** Makes the status bar icons [dark] or white while this screen is shown, and restores them on leaving. */
@Composable
fun StatusBarIcons(dark: Boolean) {
    val view = LocalView.current
    val window = LocalActivity.current?.window
    DisposableEffect(window, dark) {
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val wasLight = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = dark
        onDispose { if (wasLight != null) controller.isAppearanceLightStatusBars = wasLight }
    }
}
