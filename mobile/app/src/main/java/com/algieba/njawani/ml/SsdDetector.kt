package com.algieba.njawani.ml

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.google.ai.edge.litert.support.common.FileUtil
import com.google.ai.edge.litert.support.common.ops.NormalizeOp
import com.google.ai.edge.litert.support.image.ImageProcessor
import com.google.ai.edge.litert.support.image.TensorImage
import com.google.ai.edge.litert.support.image.ops.ResizeOp
import com.google.ai.edge.litert.support.image.ops.Rot90Op
import org.tensorflow.lite.Interpreter
import java.io.Closeable
import kotlin.system.measureNanoTime
import com.algieba.njawani.model.Detection
import com.algieba.njawani.model.Label

private const val MODEL_ASSET = "ssd_mobilenet_v2_384.tflite"

/**
 * SSD MobileNet V2 FPNLite on the LiteRT Interpreter. Not thread-safe: call [detect]
 * from one thread at a time, and [close] when done.
 */
class SsdDetector(
    context: Context,
    private val labels: List<Label>,
) : Closeable {
    private val interpreter = Interpreter(
        FileUtil.loadMappedFile(context, MODEL_ASSET),
        // 2, 4 and 6 threads ran equally fast on the test phone (~106 ms), so use the fewest.
        Interpreter.Options().setNumThreads(2),
    ).apply { allocateTensors() }

    /** Square input side, read from the model (384 for the current file). */
    val inputSize = interpreter.getInputTensor(0).shape()[1]

    // Output shapes are dynamic in the file; they are only valid after allocateTensors().
    private val maxDetections = interpreter.getOutputTensor(0).shape()[1]
    private val scores = arrayOf(FloatArray(maxDetections))
    private val boxes = arrayOf(Array(maxDetections) { FloatArray(4) })
    private val count = FloatArray(1)
    private val classes = arrayOf(FloatArray(maxDetections))
    private val outputs = mapOf<Int, Any>(0 to scores, 1 to boxes, 2 to count, 3 to classes)

    private var processor: ImageProcessor? = null
    private var processorRotation = 0

    /** Duration of the last interpreter run, in milliseconds (excludes preprocessing). */
    var lastInferenceMs = 0f
        private set

    /**
     * Detects objects in an ARGB_8888 [bitmap] that must be rotated clockwise by
     * [rotationDegrees] to be upright (CameraX `ImageInfo.rotationDegrees`). Boxes are
     * normalized to the upright image.
     */
    fun detect(bitmap: Bitmap, rotationDegrees: Int = 0): List<Detection> {
        val input = processorFor(rotationDegrees).process(TensorImage().apply { load(bitmap) })
        val nanos = measureNanoTime {
            interpreter.runForMultipleInputsOutputs(arrayOf(input.buffer), outputs)
        }
        lastInferenceMs = nanos / 1_000_000f
        Log.d(TAG, "inference %.1f ms".format(lastInferenceMs))
        return parseDetections(scores[0], boxes[0], classes[0], count[0].toInt(), labels)
    }

    private fun processorFor(rotationDegrees: Int): ImageProcessor {
        processor?.takeIf { processorRotation == rotationDegrees }?.let { return it }
        return ImageProcessor.Builder()
            // Stretch to the square input without cropping, like the export and the old app.
            // Resizing before rotating gives the same square result and is cheaper.
            .add(ResizeOp(inputSize, inputSize, ResizeOp.ResizeMethod.BILINEAR))
            .add(Rot90Op(-rotationDegrees / 90)) // Rot90Op turns counter-clockwise
            .add(NormalizeOp(127.5f, 127.5f)) // model expects [-1, 1]
            .build()
            .also { processor = it; processorRotation = rotationDegrees }
    }

    override fun close() = interpreter.close()

    private companion object {
        const val TAG = "SsdDetector"
    }
}
