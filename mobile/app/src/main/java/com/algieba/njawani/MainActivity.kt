package com.algieba.njawani

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import com.algieba.njawani.detection.loadLabels
import com.algieba.njawani.ui.theme.AksaraFontFamily
import com.algieba.njawani.ui.theme.NjawaniTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NjawaniTheme {
                // Placeholder until the home screen (Phase 5).
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val context = LocalContext.current
                    val person = remember { loadLabels(context).first() }
                    Column(
                        modifier = Modifier.fillMaxSize().padding(innerPadding),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("Sugeng Rawuh!", style = MaterialTheme.typography.headlineMedium)
                        Text(person.aksara, fontFamily = AksaraFontFamily, fontSize = 40.sp)
                        Text(person.latin, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
