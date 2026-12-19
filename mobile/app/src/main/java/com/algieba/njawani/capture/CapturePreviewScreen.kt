package com.algieba.njawani.capture

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.algieba.njawani.R
import kotlinx.coroutines.launch

private const val TAG = "CapturePreview"

/** Shows the captured [photo] (box and label already drawn). Simpan saves it, Hapus discards it. */
@Composable
fun CapturePreviewScreen(
    photo: android.graphics.Bitmap,
    onDiscard: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }

    fun save() {
        if (saving) return
        saving = true
        scope.launch {
            try {
                saveToGallery(context, photo)
                Toast.makeText(context, R.string.preview_saved, Toast.LENGTH_SHORT).show()
                onSaved()
            } catch (e: Exception) {
                Log.e(TAG, "save failed", e)
                Toast.makeText(context, R.string.preview_save_failed, Toast.LENGTH_LONG).show()
                saving = false
            }
        }
    }

    // Before API 29, writing into Pictures needs the (runtime) storage permission.
    val permission = rememberLauncherForActivityResult(RequestPermission()) { ok ->
        if (ok) save() else Toast.makeText(context, R.string.preview_save_failed, Toast.LENGTH_LONG).show()
    }
    val needsPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
        PackageManager.PERMISSION_GRANTED

    BackHandler(onBack = onDiscard)

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).systemBarsPadding()) {
        Text(
            stringResource(R.string.preview_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(16.dp),
        )
        Image(
            photo.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.weight(1f).fillMaxWidth().background(Color.Black),
        )
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(onClick = onDiscard, enabled = !saving, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.preview_discard))
            }
            Button(
                onClick = { if (needsPermission) permission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE) else save() },
                enabled = !saving,
                modifier = Modifier.weight(1f),
            ) { Text(stringResource(R.string.preview_save)) }
        }
    }
}
