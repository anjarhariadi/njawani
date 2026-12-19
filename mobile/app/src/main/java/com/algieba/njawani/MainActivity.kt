package com.algieba.njawani

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.algieba.njawani.camera.CameraScreen
import com.algieba.njawani.ui.theme.NjawaniTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NjawaniTheme {
                // Straight to the camera until home and navigation arrive in Phase 5.
                CameraScreen()
            }
        }
    }
}
