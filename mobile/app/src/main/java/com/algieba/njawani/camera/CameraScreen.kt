package com.algieba.njawani.camera

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.camera.compose.CameraXViewfinder
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.algieba.njawani.R
import com.algieba.njawani.detection.Detection
import com.algieba.njawani.ui.theme.AksaraFontFamily

@Composable
fun CameraScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    fun isGranted() =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    var granted by remember { mutableStateOf(isGranted()) }
    // Set after a denial the system won't ask about again; retrying then opens app settings.
    var blocked by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(RequestPermission()) { ok ->
        granted = ok
        blocked = !ok && activity?.shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) == false
    }
    LaunchedEffect(Unit) { if (!granted) launcher.launch(Manifest.permission.CAMERA) }
    // Picks up a permission granted in system settings.
    LifecycleResumeEffect(Unit) {
        granted = isGranted()
        onPauseOrDispose {}
    }

    if (granted) {
        CameraContent(modifier)
    } else {
        PermissionRationale(modifier) {
            if (blocked) {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                )
            } else {
                launcher.launch(Manifest.permission.CAMERA)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CameraContent(modifier: Modifier, viewModel: CameraViewModel = viewModel()) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current
    val rotation = view.display.rotation
    LaunchedEffect(lifecycleOwner, rotation) { viewModel.bindToCamera(lifecycleOwner, rotation) }

    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    // Portrait: white icons on the orange top bar. Landscape: dark icons, since the right side is the light panel.
    val window = LocalActivity.current?.window
    DisposableEffect(window, landscape) {
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val wasLight = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = landscape
        onDispose { if (wasLight != null) controller.isAppearanceLightStatusBars = wasLight }
    }

    val surfaceRequest by viewModel.surfaceRequest.collectAsStateWithLifecycle()
    val result by viewModel.result.collectAsStateWithLifecycle()
    val detection = result?.detection

    val viewfinder = @Composable { m: Modifier ->
        // Clipped so a box reaching past the preview isn't drawn over the bars.
        Box(m.clipToBounds().background(MaterialTheme.colorScheme.secondary)) {
            surfaceRequest?.let { CameraXViewfinder(it, Modifier.fillMaxSize()) }
            DetectionOverlay(result, Modifier.fillMaxSize())
        }
    }
    if (landscape) {
        // Too little height for two bars: the same pieces go in a side panel.
        Row(modifier.fillMaxSize()) {
            viewfinder(Modifier.weight(1f).fillMaxHeight())
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.width(280.dp).fillMaxHeight(),
            ) {
                Column(
                    Modifier.systemBarsPadding().padding(24.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TitleBlock(MaterialTheme.colorScheme.onSurface)
                    DetectionName(detection, Alignment.CenterHorizontally)
                    ShutterButton(viewModel::capture, enabled = detection != null)
                }
            }
        }
    } else {
        Scaffold(
            modifier = modifier,
            topBar = {
                CenterAlignedTopAppBar(
                    title = { TitleBlock(MaterialTheme.colorScheme.onPrimary) },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary),
                )
            },
            bottomBar = {
                // Fixed 80 dp, so it doesn't change size when the label changes.
                BottomAppBar {
                    DetectionName(detection, Alignment.Start, Modifier.padding(start = 12.dp))
                }
            },
            floatingActionButton = { ShutterButton(viewModel::capture, enabled = detection != null) },
        ) { padding ->
            viewfinder(Modifier.padding(padding).fillMaxSize())
        }
    }
}

/** The hint in aksara Jawa, with its Latin text as a subtitle. */
@Composable
private fun TitleBlock(color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            stringResource(R.string.camera_hint_aksara),
            fontFamily = AksaraFontFamily,
            color = color,
            maxLines = 1,
            // Shrinks on narrow screens instead of wrapping.
            autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = 24.sp),
        )
        Text(
            stringResource(R.string.camera_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = color.copy(alpha = 0.8f),
            textAlign = TextAlign.Center,
        )
    }
}

/** The detected object's aksara and Latin names, or "Tidak ada objek". */
@Composable
private fun DetectionName(detection: Detection?, alignment: Alignment.Horizontal, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = alignment) {
        if (detection != null) {
            Text(detection.label.aksara, fontFamily = AksaraFontFamily, fontSize = 26.sp, maxLines = 1)
            Text(
                detection.label.latin,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        } else {
            Text(
                stringResource(R.string.camera_no_object),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ShutterButton(onClick: () -> Unit, enabled: Boolean) {
    // FloatingActionButton has no `enabled`: dim it and ignore taps while nothing is detected.
    val container = MaterialTheme.colorScheme.primaryContainer
    FloatingActionButton(
        onClick = { if (enabled) onClick() },
        containerColor = if (enabled) container else container.copy(alpha = 0.4f),
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = if (enabled) 1f else 0.4f),
        elevation = if (enabled) FloatingActionButtonDefaults.elevation() else FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
    ) {
        Icon(painterResource(R.drawable.ic_camera), contentDescription = stringResource(R.string.camera_capture))
    }
}

@Composable
private fun PermissionRationale(modifier: Modifier, onRetry: () -> Unit) {
    Column(
        modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(R.string.camera_permission_rationale),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRetry) { Text(stringResource(R.string.camera_permission_allow)) }
    }
}
