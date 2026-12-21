package com.algieba.njawani.ui.write

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.algieba.njawani.R
import com.algieba.njawani.model.Rating
import com.algieba.njawani.scoring.breakIntoLines
import com.algieba.njawani.scoring.canvasFraction
import com.algieba.njawani.ui.theme.AksaraFontFamily

/** Practice writing [aksara] (the name of a detected object, [latin] in Latin letters) and rate the result. */
@Composable
fun WriteScreen(
    latin: String,
    aksara: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WriteViewModel = viewModel(),
) {
    val context = LocalContext.current
    val lines = remember(aksara) { breakIntoLines(aksara) }
    val penPx = with(LocalDensity.current) { PenWidth.toPx() }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Reference
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
            Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                }
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    // Exactly the lines that get rated, one per row; several rows need a smaller size.
                    Text(
                        lines.joinToString("\n"),
                        fontFamily = AksaraFontFamily,
                        fontSize = if (lines.size > 1) 34.sp else 56.sp,
                        // Aksara marks reach far above and below the line, so rows need extra room.
                        lineHeight = if (lines.size > 1) 64.sp else TextUnit.Unspecified,
                        textAlign = TextAlign.Center,
                        softWrap = false,
                    )
                    Text(
                        latin.replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        stringResource(R.string.write_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }

        // Drawing canvas
        Box(Modifier.weight(1f).fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
            WritingCanvas(viewModel, lines.size, penPx, Modifier.fillMaxWidth().fillMaxHeight(canvasFraction(lines.size)))
        }

        // Bottom bar
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
            Row(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalIconButton(onClick = viewModel::undo, modifier = Modifier.size(56.dp)) {
                    Icon(painterResource(R.drawable.ic_undo), stringResource(R.string.write_undo), Modifier.size(28.dp))
                }
                FilledTonalIconButton(onClick = viewModel::clear, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Filled.Delete, stringResource(R.string.write_clear), Modifier.size(28.dp))
                }
                Button(
                    onClick = { viewModel.evaluate(context, latin, lines, penPx) },
                    modifier = Modifier.weight(1f).height(56.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp),
                ) { Text(stringResource(R.string.write_score)) }
            }
        }
    }

    viewModel.result?.let { result ->
        AlertDialog(
            onDismissRequest = viewModel::dismissResult,
            title = { Text(stringResource(result.rating.title()), fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(stringResource(result.rating.message()))
                    SukuList(R.string.write_wrong_letter, result.wrong)
                    SukuList(R.string.write_weak, result.weak)
                }
            },
            confirmButton = { TextButton(onClick = onBack) { Text(stringResource(R.string.write_done)) } },
            dismissButton = { TextButton(onClick = viewModel::clear) { Text(stringResource(R.string.write_retry)) } },
        )
    }
}

@Composable
private fun SukuList(@StringRes label: Int, suku: List<String>) {
    if (suku.isEmpty()) return
    Text(stringResource(label), Modifier.padding(top = 16.dp))
    Text(
        suku.joinToString("   "),
        fontFamily = AksaraFontFamily,
        fontSize = 34.sp,
        lineHeight = 64.sp, // room for marks above and pasangan below
        color = MaterialTheme.colorScheme.onSurface,
    )
}

private fun Rating.title() = when (this) {
    Rating.MIRIP -> R.string.write_rating_mirip
    Rating.LUMAYAN -> R.string.write_rating_lumayan
    Rating.KURANG -> R.string.write_rating_kurang
}

private fun Rating.message() = when (this) {
    Rating.MIRIP -> R.string.write_message_mirip
    Rating.LUMAYAN -> R.string.write_message_lumayan
    Rating.KURANG -> R.string.write_message_kurang
}
