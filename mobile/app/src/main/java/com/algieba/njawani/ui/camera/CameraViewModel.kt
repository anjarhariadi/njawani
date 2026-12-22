package com.algieba.njawani.ui.camera

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Matrix
import android.util.Log
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.lifecycle.AndroidViewModel
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.viewModelScope
import com.algieba.njawani.data.saveToGallery
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.Executors
import com.algieba.njawani.data.loadLabels
import com.algieba.njawani.ml.SsdDetector
import com.algieba.njawani.model.Detection
import com.algieba.njawani.model.Label
import com.algieba.njawani.ui.capture.renderCapture

/** The latest analysis result. [frameWidth]×[frameHeight] is the upright analysis frame. */
data class FrameResult(val detection: Detection?, val frameWidth: Int, val frameHeight: Int)

class CameraViewModel(application: Application) : AndroidViewModel(application) {
    private val analysisExecutor = Executors.newSingleThreadExecutor()

    // Created on the analysis thread on first use, so loading the model never blocks the UI.
    private val detectorLazy = lazy { SsdDetector(application, loadLabels(application)) }
    private val detector by detectorLazy

    private val _surfaceRequest = MutableStateFlow<SurfaceRequest?>(null)
    val surfaceRequest: StateFlow<SurfaceRequest?> = _surfaceRequest.asStateFlow()

    private val _result = MutableStateFlow<FrameResult?>(null)
    val result: StateFlow<FrameResult?> = _result.asStateFlow()

    // Same 4:3 ratio for every use case, so analysis coordinates line up with the preview.
    private val ratio4by3 = AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY

    private val preview = Preview.Builder()
        .setResolutionSelector(ResolutionSelector.Builder().setAspectRatioStrategy(ratio4by3).build())
        .build()
        .apply { setSurfaceProvider { _surfaceRequest.value = it } }

    private val analysis = ImageAnalysis.Builder()
        .setResolutionSelector(
            ResolutionSelector.Builder()
                .setAspectRatioStrategy(ratio4by3)
                // The model input is 384², so a small frame is enough and keeps toBitmap() cheap.
                .setResolutionStrategy(
                    ResolutionStrategy(Size(640, 480), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER),
                )
                .build(),
        )
        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
        .build()
        .apply { setAnalyzer(analysisExecutor, ::analyze) }

    private val imageCapture: ImageCapture = ImageCapture.Builder()
        .setResolutionSelector(
            ResolutionSelector.Builder()
                .setAspectRatioStrategy(ratio4by3)
                // shortcut: capped at ~5 MP instead of the sensor maximum (50 MP would be ~200 MB as a Bitmap); raise if sharper saved photos are wanted.
                .setResolutionStrategy(
                    ResolutionStrategy(Size(2560, 1920), ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER),
                )
                .build(),
        )
        .build()

    private val _captured = MutableStateFlow<Capture?>(null)

    /** The last captured photo with the box and label drawn on it, until [discardCapture]. */
    val captured: StateFlow<Capture?> = _captured.asStateFlow()

    @Volatile
    private var capturing = false

    /** Takes a photo of the detected object, recording the detection shown at this moment. Does nothing when none is shown. */
    fun capture() {
        if (capturing) return
        val detection = _result.value?.detection ?: return // nothing detected: nothing to photograph
        capturing = true
        // Callback runs off the main thread: decoding and drawing a 5 MP photo is slow.
        imageCapture.takePicture(Dispatchers.Default.asExecutor(), object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                try {
                    val degrees = image.imageInfo.rotationDegrees
                    val raw = image.use { it.toBitmap() }
                    val upright = if (degrees == 0) raw else Bitmap.createBitmap(
                        raw, 0, 0, raw.width, raw.height, Matrix().apply { postRotate(degrees.toFloat()) }, true,
                    )
                    _captured.value = Capture(renderCapture(getApplication(), upright, detection), detection.label)
                } catch (e: Exception) {
                    Log.e(TAG, "capture failed", e)
                } finally {
                    capturing = false
                }
            }

            override fun onError(exception: ImageCaptureException) {
                Log.e(TAG, "capture failed", exception)
                capturing = false
            }
        })
    }

    /** Progress of saving the captured photo. */
    var saveState by mutableStateOf(SaveState.IDLE)
        private set

    /** Saves the captured photo to the gallery. Needs the storage permission before API 29. */
    fun save() {
        val capture = _captured.value ?: return
        if (saveState != SaveState.IDLE) return
        saveState = SaveState.SAVING
        viewModelScope.launch {
            saveState = try {
                saveToGallery(getApplication(), capture.photo, capture.label)
                SaveState.SAVED
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "save failed", e)
                SaveState.FAILED
            }
        }
    }

    fun saveFailureShown() {
        saveState = SaveState.IDLE
    }

    /** Back to the camera. Ignored while saving, so the result can't land on the next photo. */
    fun discardCapture() {
        if (saveState == SaveState.IDLE) _captured.value = null
    }

    private fun analyze(image: ImageProxy) = image.use {
        val rotation = it.imageInfo.rotationDegrees
        // shortcut: toBitmap() allocates one bitmap per frame (~1.2 MB at 640x480); reuse one if GC shows up in profiling.
        val detection = detector.detect(it.toBitmap(), rotation).firstOrNull()
        val sideways = rotation % 180 != 0
        // Emits null detections too, so the label clears when the object leaves the frame.
        _result.value = FrameResult(
            detection,
            frameWidth = if (sideways) it.height else it.width,
            frameHeight = if (sideways) it.width else it.height,
        )
    }

    /**
     * Binds the camera to [lifecycleOwner] until the calling coroutine is cancelled.
     * [displayRotation] is a `Surface.ROTATION_*` value; rebind when it changes.
     */
    suspend fun bindToCamera(lifecycleOwner: LifecycleOwner, displayRotation: Int) {
        val provider = ProcessCameraProvider.awaitInstance(getApplication())
        preview.targetRotation = displayRotation
        analysis.targetRotation = displayRotation
        imageCapture.targetRotation = displayRotation
        provider.bindToLifecycle(
            lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis, imageCapture,
        )
        try {
            awaitCancellation()
        } finally {
            provider.unbind(preview, analysis, imageCapture)
            _result.value = null
        }
    }

    override fun onCleared() {
        analysis.clearAnalyzer()
        // Runs after any frame still being analyzed, on the thread that owns the detector.
        analysisExecutor.execute { if (detectorLazy.isInitialized()) detector.close() }
        analysisExecutor.shutdown()
    }

    private companion object {
        const val TAG = "CameraViewModel"
    }
}

/** [SAVED] is final: the app then leaves the camera. */
enum class SaveState { IDLE, SAVING, SAVED, FAILED }

/** A captured photo (box and label drawn on it) and what was detected in it. */
class Capture(val photo: Bitmap, val label: Label)
