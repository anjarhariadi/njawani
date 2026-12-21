package com.algieba.njawani

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.algieba.njawani.ui.NjawaniNavHost
import com.algieba.njawani.ui.theme.NjawaniTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NjawaniTheme { NjawaniNavHost() }
        }
    }
}
