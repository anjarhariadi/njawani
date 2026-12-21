package com.algieba.njawani.ui.write

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import java.io.File
import com.algieba.njawani.scoring.canvasFraction
import com.algieba.njawani.ui.theme.AksaraFontFamily
import com.algieba.njawani.ui.theme.NjawaniTheme

/** The 20 nglegena, plus da mahaprana, which labels.csv uses for "dh" (gedhang, wedhus). */
private val PROMPTS = listOf(
    "ha" to "ꦲ", "na" to "ꦤ", "ca" to "ꦕ", "ra" to "ꦫ", "ka" to "ꦏ",
    "da" to "ꦢ", "ta" to "ꦠ", "sa" to "ꦱ", "wa" to "ꦮ", "la" to "ꦭ",
    "pa" to "ꦥ", "dha" to "ꦝ", "ja" to "ꦗ", "ya" to "ꦪ", "nya" to "ꦚ",
    "ma" to "ꦩ", "ga" to "ꦒ", "ba" to "ꦧ", "tha" to "ꦛ", "nga" to "ꦔ",
    "da-mahaprana" to "ꦣ",
)

private const val ROUNDS = 5

/**
 * Debug builds only: records bare letters as training data for the letter recognizer. Fetch with
 * `adb exec-out run-as com.algieba.njawani tar c files/letters | tar x`.
 */
class LetterRecorderActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NjawaniTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    var writer by rememberSaveable { mutableStateOf("") }
                    Box(Modifier.safeDrawingPadding().padding(16.dp)) {
                        if (writer.isEmpty()) WriterScreen { writer = it } else RecordScreen(writer) { writer = "" }
                    }
                }
            }
        }
    }
}

@Composable
private fun WriterScreen(onStart: (String) -> Unit) {
    var code by rememberSaveable { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Rekam Huruf", style = MaterialTheme.typography.headlineSmall)
        Text("${PROMPTS.size} huruf, $ROUNDS putaran. Boleh berhenti kapan saja; kode yang sama melanjutkan rekaman terakhir.")
        OutlinedTextField(
            code,
            // The code is part of the file name.
            onValueChange = { text -> code = text.lowercase().filter { it in 'a'..'z' || it in '0'..'9' } },
            label = { Text("Kode penulis, misalnya a atau b") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(onClick = { onStart(code) }, enabled = code.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("Mulai") }
    }
}

@Composable
private fun RecordScreen(writer: String, onExit: () -> Unit) {
    val context = LocalContext.current
    val viewModel: WriteViewModel = viewModel()
    val penPx = with(LocalDensity.current) { PenWidth.toPx() }
    // The files are the progress, so it survives closing the app.
    var done by remember { mutableIntStateOf(recordings(context, writer).size) }
    val total = PROMPTS.size * ROUNDS

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text("Penulis $writer · $done dari $total")
            TextButton(onClick = { viewModel.clear(); onExit() }) { Text("Ganti penulis") }
        }
        LinearProgressIndicator({ done.toFloat() / total }, Modifier.fillMaxWidth())
        if (done >= total) {
            Text("Selesai, terima kasih!", Modifier.padding(32.dp), style = MaterialTheme.typography.headlineSmall)
        } else {
            val (latin, aksara) = PROMPTS[done % PROMPTS.size]
            Text(aksara, fontFamily = AksaraFontFamily, fontSize = 56.sp)
            Text("$latin · putaran ${done / PROMPTS.size + 1} dari $ROUNDS", style = MaterialTheme.typography.titleMedium)
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                WritingCanvas(viewModel, 1, penPx, Modifier.fillMaxWidth().fillMaxHeight(canvasFraction(1)))
            }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = viewModel::clear, modifier = Modifier.weight(1f)) { Text("Hapus") }
                Button(
                    onClick = {
                        val json = drawingJson(context, latin, listOf(aksara), viewModel.strokes.toList(), viewModel.canvasSize, penPx)
                            .put("writer", writer)
                        File(folder(context), "${System.currentTimeMillis()}_${writer}_$latin.json").writeText(json.toString())
                        viewModel.clear()
                        done++
                    },
                    enabled = viewModel.strokes.isNotEmpty(),
                    modifier = Modifier.weight(2f),
                ) { Text("Simpan, lanjut") }
            }
        }
        // A wrong letter would teach the recognizer the wrong thing.
        TextButton(
            onClick = {
                recordings(context, writer).lastOrNull()?.delete()
                viewModel.clear()
                done = recordings(context, writer).size
            },
            enabled = done > 0,
        ) { Text("Hapus rekaman terakhir dan ulangi") }
    }
}

private fun folder(context: Context) = File(context.filesDir, "letters").apply { mkdirs() }

/** This [writer]'s recordings, oldest first (names start with the time). */
private fun recordings(context: Context, writer: String) =
    folder(context).listFiles().orEmpty().filter { it.name.split('_')[1] == writer }.sortedBy { it.name }
