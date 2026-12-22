package com.algieba.njawani.ui.capture

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.foundation.Image
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.draw.clip
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import com.algieba.njawani.R
import com.algieba.njawani.model.Label
import com.algieba.njawani.ui.camera.CameraViewModel
import com.algieba.njawani.ui.camera.Capture
import com.algieba.njawani.ui.camera.SaveState
import com.algieba.njawani.ui.components.StatusBarIcons
import com.algieba.njawani.ui.theme.Dark

/** Shows the [capture] (box and label already drawn). Simpan saves it, Hapus discards it. */
@Composable
fun CapturePreviewScreen(
    capture: Capture,
    viewModel: CameraViewModel,
    onSaved: () -> Unit,
    onWrite: (Label) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val saveState = viewModel.saveState
    val idle = saveState == SaveState.IDLE

    LaunchedEffect(saveState) {
        when (saveState) {
            SaveState.SAVED -> {
                Toast.makeText(context, R.string.preview_saved, Toast.LENGTH_SHORT).show()
                onSaved()
            }
            SaveState.FAILED -> {
                Toast.makeText(context, R.string.preview_save_failed, Toast.LENGTH_LONG).show()
                viewModel.saveFailureShown()
            }
            else -> {}
        }
    }

    // Before API 29, writing into Pictures needs the (runtime) storage permission.
    val permission = rememberLauncherForActivityResult(RequestPermission()) { ok ->
        if (ok) viewModel.save() else Toast.makeText(context, R.string.preview_save_failed, Toast.LENGTH_LONG).show()
    }
    val needsPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
        PackageManager.PERMISSION_GRANTED

    BackHandler(onBack = viewModel::discardCapture)

    StatusBarIcons(dark = false)
    Column(modifier.fillMaxSize().background(Dark).systemBarsPadding()) {
        Text(
            stringResource(R.string.preview_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
        )
        Image(
            capture.photo.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(24.dp)),
        )
        // Same bar as PhotoScreen: one primary button that fills the width, the rest as icon buttons.
        Row(
            Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val onSave = { if (needsPermission) permission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE) else viewModel.save() }
            Button(
                onClick = { onWrite(capture.label) },
                enabled = idle,
                modifier = Modifier.weight(1f).height(56.dp),
                contentPadding = PaddingValues(horizontal = 24.dp),
            ) {
                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.write_start))
            }
            FilledTonalIconButton(onClick = onSave, enabled = idle, modifier = Modifier.size(56.dp)) {
                Icon(painterResource(R.drawable.ic_save), contentDescription = stringResource(R.string.preview_save), modifier = Modifier.size(28.dp))
            }
            FilledTonalIconButton(onClick = viewModel::discardCapture, enabled = idle, modifier = Modifier.size(56.dp)) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.preview_discard), modifier = Modifier.size(28.dp))
            }
        }
    }
}
