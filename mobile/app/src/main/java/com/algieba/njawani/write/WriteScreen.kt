package com.algieba.njawani.write

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.algieba.njawani.R
import com.algieba.njawani.ui.theme.AksaraFontFamily

/** Full width of the user's pen (the ends are narrower). Also used when scoring, so tune it with the dilate radius. */
private val PenWidth = 6.dp

private val PenColor = Color(0xFF1C1D31)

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
    val penPx = with(LocalDensity.current) { PenWidth.toPx() }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Reference
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
            Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                }
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        aksara,
                        fontFamily = AksaraFontFamily,
                        fontSize = 56.sp,
                        textAlign = TextAlign.Center,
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
        Canvas(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(16.dp)
                .clip(RoundedCornerShape(24.dp))
                .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), RoundedCornerShape(24.dp))
                .background(Color.White)
                .onSizeChanged(viewModel::onCanvasSize)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        viewModel.startStroke(down.position)
                        drag(down.id) { change ->
                            viewModel.extendStroke(change.position)
                            change.consume()
                        }
                    }
                },
        ) {
            for (points in viewModel.strokes) {
                val segments = taperedSegments(points, penPx)
                if (segments.isEmpty()) {
                    drawCircle(PenColor, radius = penPx / 2, center = points[0])
                } else {
                    for (seg in segments) drawLine(PenColor, seg.from, seg.to, seg.width, StrokeCap.Round)
                }
            }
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
                    onClick = { viewModel.evaluate(context, aksara, penPx) },
                    modifier = Modifier.weight(1f).height(56.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp),
                ) { Text(stringResource(R.string.write_score)) }
            }
        }
    }

    viewModel.rating?.let { rating ->
        AlertDialog(
            onDismissRequest = viewModel::dismissRating,
            title = { Text(stringResource(rating.title()), fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(rating.message())) },
            confirmButton = { TextButton(onClick = onBack) { Text(stringResource(R.string.write_done)) } },
            dismissButton = { TextButton(onClick = viewModel::clear) { Text(stringResource(R.string.write_retry)) } },
        )
    }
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
