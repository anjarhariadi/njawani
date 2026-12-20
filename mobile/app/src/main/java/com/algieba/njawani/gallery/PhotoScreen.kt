package com.algieba.njawani.gallery

import android.app.Activity
import android.content.ContentUris
import android.net.Uri
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult
import androidx.compose.foundation.background
import com.algieba.njawani.ui.theme.Red
import com.algieba.njawani.ui.theme.Dark
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.algieba.njawani.R
import com.algieba.njawani.ui.WhiteStatusBarIcons

/** Full-screen view of one saved image, with a confirmed delete. [onDone] is called once it's gone. */
@Composable
fun PhotoScreen(
    uri: Uri,
    onBack: () -> Unit,
    onDone: () -> Unit,
    onWrite: (latin: String, aksara: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    // Images saved before labels were kept have none, so they can't be practised.
    val label = remember(uri) { parseDescription(savedLabel(context, ContentUris.parseId(uri))) }
    var confirming by remember { mutableStateOf(false) }

    // The system's own confirmation, for images this install no longer owns.
    val systemConfirm = rememberLauncherForActivityResult(StartIntentSenderForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            // API 29 only grants access; API 30+ already deleted it.
            if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) deleteImage(context, uri)
            onDone()
        }
    }

    fun delete() {
        try {
            val needsConfirm = deleteImage(context, uri)
            if (needsConfirm == null) onDone() else systemConfirm.launch(IntentSenderRequest.Builder(needsConfirm).build())
        } catch (e: Exception) {
            Log.e("PhotoScreen", "delete failed", e)
            Toast.makeText(context, R.string.photo_delete_failed, Toast.LENGTH_LONG).show()
        }
    }

    WhiteStatusBarIcons()
    Box(modifier.fillMaxSize().background(Dark).systemBarsPadding()) {
        AsyncImage(
            model = uri,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, top = 72.dp, bottom = 120.dp)
                .clip(RoundedCornerShape(24.dp)),
        )
        IconButton(
            onClick = onBack,
            modifier = Modifier.padding(12.dp).background(Color.White.copy(alpha = 0.14f), CircleShape),
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), tint = Color.White)
        }
        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val (latin, aksara) = label
            val hasLabel = latin != null && aksara != null
            if (hasLabel) {
                Button(
                    onClick = { onWrite(latin!!, aksara!!) },
                    modifier = Modifier.weight(1f).height(56.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp),
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.write_start))
                }
            }
            FilledTonalIconButton(onClick = { confirming = true }, modifier = Modifier.size(56.dp)) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.preview_discard), modifier = Modifier.size(28.dp))
            }
        }
    }

    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            text = { Text(stringResource(R.string.photo_delete_confirm)) },
            confirmButton = {
                TextButton(onClick = { confirming = false; delete() }) {
                    Text(stringResource(R.string.preview_discard), color = Red, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirming = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}
