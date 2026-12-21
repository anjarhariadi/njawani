package com.algieba.njawani.ml

import android.content.Context
import com.google.ai.edge.litert.support.common.FileUtil
import org.tensorflow.lite.Interpreter
import java.io.Closeable

/** Order of the model's outputs: the 20 nglegena, plus da mahaprana, which labels.csv uses for "dh". */
const val LETTERS = "ꦲꦤꦕꦫꦏꦢꦠꦱꦮꦭꦥꦝꦗꦪꦚꦩꦒꦧꦛꦔꦣ"

/** Side of the square image the model takes. */
internal const val LETTER_IMAGE_SIZE = 40

private const val MODEL_ASSET = "aksara_letters.tflite"

/**
 * Small CNN that tells which bare letter an image shows. Trained on the aksara font and on
 * recorded finger writing. Not thread-safe; [close] when done.
 */
class LetterRecognizer(context: Context) : Closeable {
    private val interpreter = Interpreter(FileUtil.loadMappedFile(context, MODEL_ASSET), Interpreter.Options().setNumThreads(1))

    /** Probability of each of [LETTERS] for a [letterImage]. */
    fun recognize(image: FloatArray): FloatArray {
        val input = Array(1) { Array(LETTER_IMAGE_SIZE) { y -> Array(LETTER_IMAGE_SIZE) { x -> floatArrayOf(image[y * LETTER_IMAGE_SIZE + x]) } } }
        val output = arrayOf(FloatArray(LETTERS.length))
        interpreter.run(input, output)
        return output[0]
    }

    override fun close() = interpreter.close()
}
