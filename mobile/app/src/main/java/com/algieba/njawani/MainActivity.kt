package com.algieba.njawani

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.algieba.njawani.camera.CameraScreen
import com.algieba.njawani.camera.CameraViewModel
import com.algieba.njawani.capture.CapturePreviewScreen
import com.algieba.njawani.ui.theme.NjawaniTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NjawaniTheme {
                // Camera or capture preview until home and navigation arrive in Phase 5.
                val viewModel: CameraViewModel = viewModel()
                val photo by viewModel.captured.collectAsStateWithLifecycle()
                // Hapus and Simpan both return to the camera; Phase 5 sends Simpan to the gallery.
                photo?.let { CapturePreviewScreen(it, viewModel::discardCapture, viewModel::discardCapture) }
                    ?: CameraScreen()
            }
        }
    }
}
